package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.errand.Senses;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.mathmod.tables.TurnedOffRunes;

/**
 * An Anchor beside a Gnomon under the open sky. It marks where the shadow ends at the two hours of its line. Between them the
 * sun makes a known part of a turn, so the whole turn is the line as many times as that part fits in it. A touch then carries
 * the player that far, over the horizon.
 */
public final class EratosthenesGnomon {
    private static final String KEY = Ritual.GNOMON.key();
    private static final String HOURS_TAG = "hours";
    /** Beats between two looks at the structure. */
    private static final int LOOK_BEATS = 5;
    /** How far a player may go from where they touched the Anchor while the way is being found. */
    static final double WAIT_DISTANCE = 4.0D;
    static final int WAIT_TICKS = 300;
    /** Where a traveler may land: blocks to each side of the end of the way. */
    private static final int LANDING = 8;
    private static final double NOTICE_DISTANCE = 16.0D;
    private static final double DIAL_SIZE = 1.1D;
    private static final double DIAL_HEIGHT = 1.7D;
    /** Light enough for a dark floor, and dark enough for a light one. */
    private static final ParticleOptions SHADE = new DustParticleOptions(new Vector3f(0.36F, 0.29F, 0.62F), 1.2F);
    /** These two stay where they are put. */
    private static final ParticleOptions DIAL_LINE = ParticleTypes.SCRAPE;
    private static final ParticleOptions MEASURED = ParticleTypes.WAX_ON;

    /** The hours that were measured here, one bit for each eighth of a turn. They stay, whatever the circle says later. */
    private int hours;

    // Not saved.
    private int beats;
    private double sun = Double.NaN;
    private RitualAltar altar;
    private boolean ready;
    private Trip trip;

    /**
     * Somebody who waits for the other end to be there.
     *
     * @param from where they stood
     * @param goal the block at the end of the way, at any height
     */
    private record Trip(UUID traveler, Vec3 from, BlockPos goal, long distance, long until) {
    }

    /** True while everything stands and both hours are measured. */
    public boolean shines() {
        return ready && RitualSwitch.GNOMON.on();
    }

    private boolean measured(int hour) {
        return (hours & 1 << hour) != 0;
    }

    /** Those of its hours that were measured here. */
    List<Integer> measured(SunLine line) {
        return line.hours().stream().filter(this::measured).toList();
    }

    public boolean knows(SunLine line) {
        return line.hours().stream().allMatch(this::measured);
    }

    /** Starts a trip to where the player looks. A refusal costs nothing. */
    public ProgramExecutionResult touch(ServerLevel level, BlockPos anchor, SunLine line, RitualAltar altar, @Nullable ServerPlayer toucher) {
        if (!altar.complete()) {
            return failure("incomplete");
        }
        Optional<ProgramExecutionResult> refusal = ProgramExecutor.refusal(line.reading(), level);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        if (!sunMoves(level)) {
            return failure("no_sun");
        }
        if (!knows(line)) {
            if (toucher != null) {
                dial(toucher, anchor, line);
            }
            return failure(Senses.rainsAt(level, anchor) ? "rain" : "waits", missing(line));
        }
        if (toucher == null) {
            return ProgramExecutionResult.failure("block.mathmod.rune_anchor.circle.needs_player");
        }
        RitualEpiphany.reach(toucher, anchor, Ritual.GNOMON);
        double reach = reach(level, line);
        double yaw = Math.toRadians(toucher.getYRot());
        BlockPos goal = BlockPos.containing(Vec3.atCenterOf(anchor).add(-Math.sin(yaw) * reach, 0.0D, Math.cos(yaw) * reach));
        if (!level.getWorldBorder().isWithinBounds(goal)) {
            return failure("border", Math.round(reach));
        }
        if (!creative(toucher)) {
            Optional<ProgramExecutionResult> unpaid = CirclePayment.refusal(level, anchor, price(line));
            if (unpaid.isPresent()) {
                return unpaid.get();
            }
        }
        this.altar = altar;
        trip = new Trip(toucher.getUUID(), toucher.position(), goal, Math.round(reach), level.getGameTime() + WAIT_TICKS);
        return go(level, anchor, line, toucher).orElseGet(() -> {
            level.playSound(null, anchor, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.8F, 1.0F);
            return new ProgramExecutionResult(true, KEY + "leaves", List.of(way(anchor, goal, trip.distance())), Map.of(), Map.of());
        });
    }

    /** Ends the trip when the other end is there. Empty while the world is still being read, or made. */
    private Optional<ProgramExecutionResult> go(ServerLevel level, BlockPos anchor, SunLine line, ServerPlayer player) {
        if (!there(level, trip.goal())) {
            if (level.getGameTime() <= trip.until()) {
                // It holds for longer than one beat, and lets go by itself.
                level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(trip.goal()), 1, trip.goal());
                return Optional.empty();
            }
            return end(failure("lost", trip.distance()));
        }
        Optional<Vec3> landing = landing(level, player, trip.goal());
        if (landing.isEmpty()) {
            return end(failure("no_room", trip.distance()));
        }
        ProgramExecutionResult result = creative(player)
                ? new ProgramExecutionResult(true, KEY + "traveled", List.of(trip.distance()), Map.of(), Map.of())
                : CirclePayment.depart(level, anchor, price(line));
        if (result.success() && CirclePayment.draw(level, line.reading()).isEmpty()) {
            return end(CirclePayment.missed(line.reading(), result));
        }
        if (result.success()) {
            Journey.carry(level, player, landing.get());
        }
        return end(result);
    }

    private Optional<ProgramExecutionResult> end(ProgramExecutionResult result) {
        trip = null;
        return Optional.of(result);
    }

    static boolean there(ServerLevel level, BlockPos goal) {
        for (int x = SectionPos.blockToSectionCoord(goal.getX() - LANDING); x <= SectionPos.blockToSectionCoord(goal.getX() + LANDING); x++) {
            for (int z = SectionPos.blockToSectionCoord(goal.getZ() - LANDING); z <= SectionPos.blockToSectionCoord(goal.getZ() + LANDING); z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The ground under the sky that is nearest to the end of the way, or else open water. */
    static Optional<Vec3> landing(ServerLevel level, ServerPlayer player, BlockPos goal) {
        List<BlockPos> tops = BlockPos.betweenClosedStream(goal.offset(-LANDING, 0, -LANDING), goal.offset(LANDING, 0, LANDING))
                .map(pos -> level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos))
                .sorted(Comparator.comparingInt((BlockPos pos) -> Mth.square(pos.getX() - goal.getX()) + Mth.square(pos.getZ() - goal.getZ()))
                        .thenComparing(Comparator.naturalOrder())).toList();
        return tops.stream().flatMap(top -> Journey.safe(level, player, top).stream()).findFirst()
                .or(() -> tops.stream().filter(top -> level.getFluidState(top.below()).is(FluidTags.WATER)).map(Vec3::atBottomCenterOf)
                        .filter(place -> Journey.fits(level, player, place)).findFirst());
    }

    /** @return true when there is something new to save */
    public boolean beat(ServerLevel level, BlockPos anchor, RuneAnchorBlockEntity block) {
        if (!RitualSwitch.GNOMON.on()) {
            // Nobody has paid for a trip that did not end.
            trip = null;
            return false;
        }
        return beat(level, anchor, block, turn(level));
    }

    /** @param now where the sun stands */
    boolean beat(ServerLevel level, BlockPos anchor, RuneAnchorBlockEntity block, double now) {
        SunLine line = SunLine.of(block.circle()).orElse(null);
        if (line == null) {
            forget();
            return false;
        }
        if (beats++ % LOOK_BEATS == 0 && RitualAltar.loaded(level, anchor)) {
            altar = block.altar(level).filter(RitualAltar::complete).filter(standing -> sunMoves(level)).orElse(null);
        }
        // Whoever takes the sun around does not measure it.
        boolean news = altar != null && !SunCourse.runs(level.getServer()) && !Senses.rainsAt(level, anchor) && measure(level, anchor, line, now);
        sun = now;
        ready = altar != null && knows(line);
        if (altar != null) {
            shade(level, anchor, line, altar.rule().radius());
        }
        if (trip != null) {
            follow(level, anchor, line);
        }
        return news;
    }

    private boolean measure(ServerLevel level, BlockPos anchor, SunLine line, double now) {
        boolean news = false;
        for (int hour : line.hours()) {
            if (!measured(hour) && Sunlight.reaches(sun, now, hour)) {
                hours |= 1 << hour;
                news = true;
                boolean both = knows(line);
                level.playSound(null, anchor, both ? SoundEvents.BEACON_ACTIVATE : SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.0F);
                Component notice = Component.translatable(KEY + (both ? "measured_both" : "measured"), hour(hour));
                level.players().stream().filter(player -> player.position().closerThan(Vec3.atCenterOf(anchor), NOTICE_DISTANCE))
                        .forEach(player -> player.displayClientMessage(notice, true));
            }
        }
        return news;
    }

    /** Whoever walks away from the Anchor does not go, and pays nothing. */
    private void follow(ServerLevel level, BlockPos anchor, SunLine line) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(trip.traveler());
        if (player == null || !player.isAlive() || player.serverLevel() != level) {
            trip = null;
            return;
        }
        if (altar == null || !player.position().closerThan(trip.from(), WAIT_DISTANCE)) {
            trip = null;
            player.displayClientMessage(Component.translatable(KEY + "stayed"), true);
            return;
        }
        Optional<ProgramExecutionResult> off = TurnedOffRunes.refusal(line.reading());
        if (off.isPresent()) {
            trip = null;
            player.displayClientMessage(ProgramMessageComponents.executionResult(off.get()), true);
            return;
        }
        Vec3 way = Vec3.atCenterOf(trip.goal()).subtract(Vec3.atCenterOf(anchor)).multiply(1.0D, 0.0D, 1.0D).normalize();
        go(level, anchor, line, player).ifPresentOrElse(
                result -> player.displayClientMessage(ProgramMessageComponents.executionResult(result), true),
                () -> level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 0, way.x, 0.0D, way.z, 0.4D));
    }

    /** One that measured both hours of this circle long ago. */
    public static CompoundTag alreadyMeasured(CircleReading circle) {
        EratosthenesGnomon gnomon = new EratosthenesGnomon();
        SunLine.of(circle).orElseThrow().hours().forEach(hour -> gnomon.hours |= 1 << hour);
        return gnomon.save();
    }

    /** The Anchor says something else now. What was measured stays. */
    public void forget() {
        beats = 0;
        sun = Double.NaN;
        altar = null;
        ready = false;
        trip = null;
    }

    // ---- what it shows

    /** The shadow of the needle on the floor while the sun shines, and where it ended at the hours that were measured. */
    private void shade(ServerLevel level, BlockPos anchor, SunLine line, int radius) {
        if (!(altar.testimony() instanceof Needle needle)) {
            return;
        }
        Vec3 foot = Vec3.atBottomCenterOf(anchor.offset(needle.cell().x(), 0, needle.cell().z())).add(0.0D, 0.08D, 0.0D);
        if (!ready && Sunlight.shines(sun) && !Senses.rainsAt(level, anchor)) {
            double end = Mth.clamp(Sunlight.shadow(sun) * needle.height(), -radius, radius);
            int steps = Mth.ceil(Math.abs(end) / 0.12D);
            for (int step = 0; step <= steps; step++) {
                level.sendParticles(SHADE, foot.x + (steps == 0 ? 0.0D : end * step / steps), foot.y, foot.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        for (int hour : line.hours()) {
            if (measured(hour)) {
                double end = Mth.clamp(Sunlight.shadow(hour / (double) SunLine.TURN) * needle.height(), -radius, radius);
                // Without a shadow, the mark lies at the foot of what holds the needle, on the side of the Anchor.
                double beside = Math.abs(end) > 0.5D ? 0.0D : needle.cell().z() > 0 ? -0.7D : 0.7D;
                level.sendParticles(MEASURED, foot.x + end, foot.y, foot.z + beside, 3, 0.05D, 0.0D, 0.05D, 0.0D);
            }
        }
    }

    /** Half a turn over the Anchor, as the sun goes: the two hours, the part between them, and the sun itself. */
    private void dial(ServerPlayer player, BlockPos anchor, SunLine line) {
        Vec3 middle = Vec3.atBottomCenterOf(anchor).add(0.0D, DIAL_HEIGHT, 0.0D);
        for (int step = 0; step <= 32; step++) {
            double turn = step / 64.0D;
            boolean part = turn * SunLine.TURN >= line.from() && turn * SunLine.TURN <= line.to();
            dot(player, part ? MEASURED : DIAL_LINE, on(middle, turn, DIAL_SIZE));
        }
        for (int hour : line.hours()) {
            for (int step = 0; step < 8; step++) {
                dot(player, measured(hour) ? MEASURED : DIAL_LINE, on(middle, hour / (double) SunLine.TURN, DIAL_SIZE * step / 8.0D));
            }
        }
        double now = turn(player.serverLevel());
        if (Sunlight.shines(now)) {
            dot(player, ParticleTypes.END_ROD, on(middle, now, DIAL_SIZE + 0.2D));
        }
    }

    private static Vec3 on(Vec3 middle, double turn, double size) {
        double angle = turn * Math.PI * 2.0D;
        return middle.add(Math.cos(angle) * size, Math.sin(angle) * size, 0.0D);
    }

    private static void dot(ServerPlayer player, ParticleOptions particle, Vec3 at) {
        player.serverLevel().sendParticles(player, particle, true, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    /** What the Gnomon measures, for a player who inspects its Anchor. */
    public List<Component> describe(ServerPlayer player, RuneAnchorBlockEntity anchor, SunLine line) {
        ServerLevel level = player.serverLevel();
        Optional<RitualAltar> standing = anchor.altar(level);
        if (standing.isEmpty()) {
            return List.of();
        }
        if (!standing.get().complete()) {
            return List.of(Component.translatable(KEY + "not_ready"));
        }
        if (!sunMoves(level)) {
            return List.of(Component.translatable(KEY + "no_sun"));
        }
        dial(player, anchor.getBlockPos(), line);
        return List.of(Component.translatable(KEY + "reach", line.parts(), Math.round(reach(level, line))),
                knows(line) ? Component.translatable(KEY + "ready") : Component.translatable(KEY + "measures", missing(line)));
    }

    private Component missing(SunLine line) {
        MutableComponent list = Component.empty();
        line.hours().stream().filter(hour -> !measured(hour)).forEach(hour -> {
            if (!list.getSiblings().isEmpty()) {
                list.append(", ");
            }
            list.append(hour(hour));
        });
        return list;
    }

    private static Component hour(int hour) {
        return Component.translatable("block.mathmod.rune_anchor.circle.hour." + hour);
    }

    private static Component way(BlockPos anchor, BlockPos goal, long distance) {
        return Journey.way(goal.getX() - anchor.getX(), goal.getZ() - anchor.getZ(), distance);
    }

    private static ProgramExecutionResult failure(String message, Object... arguments) {
        return ProgramExecutionResult.failure(KEY + message, arguments);
    }

    // ---- numbers

    /** The line, as many times as its part of a turn fits in the whole one. Its pearl is given once. */
    public static CirclePrice price(SunLine line) {
        return CirclePayment.price(line.reading(), whole -> whole.times(line.parts()));
    }

    static double reach(ServerLevel level, SunLine line) {
        return line.reach(DimensionConstantsServices.forLevel(level).rangeScale());
    }

    static boolean sunMoves(ServerLevel level) {
        return level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime();
    }

    private static double turn(ServerLevel level) {
        return Sunlight.turn(level.getTimeOfDay(1.0F));
    }

    private static boolean creative(ServerPlayer player) {
        return player.getAbilities().instabuild;
    }

    // ---- saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(HOURS_TAG, hours);
        return tag;
    }

    public void load(CompoundTag tag) {
        hours = tag.getInt(HOURS_TAG);
    }
}
