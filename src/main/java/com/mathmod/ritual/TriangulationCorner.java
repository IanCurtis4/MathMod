package com.mathmod.ritual;

import com.mathmod.drawing.Luck;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.ritual.Survey.Corner;
import com.mathmod.seal.SealHaul;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.terrain.TerrainRefusal;
import com.mathmod.program.ProgramMessageComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * An Anchor as a corner of a triangle. It is marked once, for the price of its line. When two more corners close a triangle
 * with it, a touch carries the player to the one that they look at, for the points of the line alone.
 */
public final class TriangulationCorner {
    private static final String KEY = Ritual.TRIANGULATION.key();
    public static final String PAID_TAG = "paid";
    /** Beats between two looks at the structure. */
    private static final int LOOK_BEATS = 5;
    /** Where a traveler may land: blocks to each side of the Anchor, and layers below and above it. */
    private static final int LANDING = 4;
    private static final int LANDING_HEIGHT = 2;
    /** The same for sealed blocks, which come from the whole circle. The neighbours of each one have to be there too. */
    private static final int HAUL = ChalkDrawing.UNITS + 1;
    /** Corners that are named, and that light points the way to. */
    private static final int NAMED = 4;
    private static final double MAP_SIZE = 1.6D;
    private static final double MAP_HEIGHT = 2.2D;
    private static final double MAP_STEP = 0.1D;
    /** It stays where it is put, so that the line is a line. */
    private static final ParticleOptions MAP_LINE = ParticleTypes.SCRAPE;

    /** True once the line was paid for. It stays when the corner leaves the net, and goes with the line. */
    private boolean paid;

    // Not saved.
    private int beats;
    private int seenVersion = -1;
    private List<Corner> neighbors = List.of();

    /** True when marking this corner again costs nothing. */
    public boolean paid() {
        return paid;
    }

    public boolean marked(ServerLevel level, BlockPos anchor) {
        return TriangulationNet.of(level).at(anchor).isPresent();
    }

    /** True while a triangle is closed here. */
    public boolean shines(ServerLevel level, BlockPos anchor) {
        return RitualSwitch.TRIANGULATION.on() && !neighbors(level, anchor).isEmpty();
    }

    /** The corners that can be reached from here, the nearest first. */
    List<Corner> neighbors(ServerLevel level, BlockPos anchor) {
        TriangulationNet net = TriangulationNet.of(level);
        if (seenVersion != net.version()) {
            neighbors = net.at(anchor).map(corner -> Survey.neighbors(corner, net.corners())).orElse(List.of());
            seenVersion = net.version();
        }
        return neighbors;
    }

    /** Marks the corner or, from then on, carries the player from it. A refusal costs nothing. */
    public ProgramExecutionResult touch(ServerLevel level, BlockPos anchor, SightLine line, RitualAltar altar, @Nullable ServerPlayer toucher) {
        if (!altar.complete()) {
            return ProgramExecutionResult.failure(KEY + "incomplete");
        }
        Optional<ProgramExecutionResult> refusal = ProgramExecutor.refusal(line.reading(), level);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        boolean seals = SealHaul.says(line.reading());
        if (toucher == null || seals && AutomaticMagic.is(toucher)) {
            return ProgramExecutionResult.failure("block.mathmod.rune_anchor.circle." + (seals ? "sealed_in_person" : "needs_player"));
        }
        TriangulationNet net = TriangulationNet.of(level);
        Corner here = corner(level, anchor, line, altar);
        if (net.at(anchor).isEmpty()) {
            return mark(level, anchor, line, here, toucher);
        }
        net.put(anchor, here);
        return travel(level, anchor, line, here, toucher);
    }

    private static Corner corner(ServerLevel level, BlockPos anchor, SightLine line, RitualAltar altar) {
        return new Corner(anchor.getX(), anchor.getY(), anchor.getZ(), reach(level, line), witness(altar));
    }

    static String witness(RitualAltar altar) {
        return altar.testimony() instanceof Witnesses witnesses ? witnesses.item() : "";
    }

    /** What still stands around an Anchor of the net. Empty when it is no corner any more. */
    private static Optional<RitualAltar> standing(ServerLevel level, RuneAnchorBlockEntity anchor) {
        return anchor.altar(level).filter(altar -> altar.ritual() == Ritual.TRIANGULATION && altar.complete());
    }

    private ProgramExecutionResult mark(ServerLevel level, BlockPos anchor, SightLine line, Corner here, ServerPlayer player) {
        ProgramExecutionResult result = creative(player) ? ProgramExecutionResult.success(KEY + "marked")
                : paid ? ProgramExecutionResult.success(KEY + "marked_again")
                : CirclePayment.mark(level, anchor, CirclePayment.price(line.reading().with(Luck.NONE)));
        if (result.success()) {
            paid |= !creative(player);
            TriangulationNet.of(level).put(anchor, here);
            boolean closed = !neighbors(level, anchor).isEmpty();
            sound(level, anchor, closed ? SoundEvents.BEACON_ACTIVATE : SoundEvents.AMETHYST_BLOCK_RESONATE);
            map(player, here, neighbors);
        }
        return result;
    }

    private ProgramExecutionResult travel(ServerLevel level, BlockPos anchor, SightLine line, Corner here, ServerPlayer player) {
        boolean seals = SealHaul.says(line.reading());
        List<Corner> others = neighbors(level, anchor);
        if (others.isEmpty()) {
            return gap(level, here);
        }
        Corner goal = Survey.toward(here, others, player.getYRot()).orElse(null);
        if (goal == null) {
            map(player, here, others);
            return ProgramExecutionResult.failure(KEY + "look");
        }
        BlockPos there = new BlockPos(goal.x(), goal.y(), goal.z());
        int distance = (int) Math.round(here.distanceTo(goal));
        load(level, there, seals ? HAUL : LANDING * 2);
        if (!(level.getBlockEntity(there) instanceof RuneAnchorBlockEntity other)
                || standing(level, other).filter(altar -> witness(altar).equals(goal.witness())).isEmpty()) {
            TriangulationNet.of(level).remove(there);
            return failure("broken_there", distance);
        }
        if (seals) {
            ProgramExecutionResult result = haul(level, anchor, there, line, player);
            if (result.success()) {
                AnchorCircle.glow(level, there, other.drawing());
            }
            return result;
        }
        Optional<Vec3> landing = landing(level, player, anchor, there);
        if (landing.isEmpty()) {
            return failure("no_room", distance);
        }
        ProgramExecutionResult result = creative(player) ? new ProgramExecutionResult(true, KEY + "traveled", List.of(distance), Map.of(), Map.of())
                : CirclePayment.travel(level, anchor, CirclePayment.price(line.reading()));
        if (result.success() && CirclePayment.draw(level, line.reading()).isEmpty()) {
            return CirclePayment.missed(line.reading(), result);
        }
        if (result.success()) {
            Journey.carry(level, player, landing.get());
            AnchorCircle.glow(level, there, other.drawing());
        }
        return result;
    }

    /**
     * Brings somebody back to the corner where their sheet was folded, as far as its line goes. The corner must still stand.
     *
     * @param line what the line said there
     */
    public static ProgramExecutionResult back(ServerPlayer player, GlobalPos home, SightLine line) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != home.dimension()) {
            return ProgramExecutionResult.failure("fold.mathmod.home.elsewhere", ProgramMessageComponents.dimension(home.dimension().location().toString()));
        }
        BlockPos there = home.pos();
        long distance = Math.round(Math.sqrt(there.distSqr(player.blockPosition())));
        long reach = Math.round(reach(level, line));
        if (distance > reach) {
            return ProgramExecutionResult.failure("fold.mathmod.home.far", distance, reach);
        }
        load(level, there, LANDING * 2);
        if (!(level.getBlockEntity(there) instanceof RuneAnchorBlockEntity corner) || TriangulationNet.of(level).at(there).isEmpty() || standing(level, corner).isEmpty()) {
            return ProgramExecutionResult.failure("fold.mathmod.home.fell");
        }
        Optional<Vec3> landing = landing(level, player, player.blockPosition(), there);
        if (landing.isEmpty()) {
            return failure("no_room", distance);
        }
        if (CirclePayment.draw(level, line.reading()).isEmpty()) {
            return CirclePayment.missed(line.reading(), ProgramExecutionResult.success(""));
        }
        Journey.carry(level, player, landing.get());
        AnchorCircle.glow(level, there, corner.drawing());
        return new ProgramExecutionResult(true, "fold.mathmod.home.back", List.of(distance), Map.of(), Map.of());
    }

    /** The sealed blocks go to the same places around the other Anchor, and whoever sends them stays. */
    private static ProgramExecutionResult haul(ServerLevel level, BlockPos anchor, BlockPos there, SightLine line, ServerPlayer player) {
        List<BlockPos> blocks = SealHaul.around(level, anchor, line.reading());
        if (blocks.isEmpty()) {
            return ProgramExecutionResult.failure("block.mathmod.rune_anchor.circle.no_sealed");
        }
        CirclePrice price = CirclePayment.price(line.reading(), whole -> SealHaul.price(CirclePayment.again(whole), blocks));
        Map<BlockPos, BlockPos> ways = SealHaul.across(blocks, anchor, there);
        Optional<ProgramExecutionResult> no = SealHaul.refusal(level, player, ways).map(TriangulationCorner::refused)
                .or(() -> creative(player) ? Optional.empty() : CirclePayment.refusal(level, anchor, price))
                .or(() -> CirclePayment.draw(level, line.reading()).isPresent() ? Optional.empty()
                        : Optional.of(CirclePayment.missed(line.reading(), creative(player) ? ProgramExecutionResult.success("") : CirclePayment.carry(level, anchor, price))))
                // Another mod may still forbid it while they go, so it is paid once they are there.
                .or(() -> SealHaul.carry(level, player, ways).map(TriangulationCorner::refused));
        return no.orElseGet(() -> creative(player) ? ProgramExecutionResult.success("block.mathmod.rune_anchor.circle.carried") : CirclePayment.carry(level, anchor, price));
    }

    private static ProgramExecutionResult refused(TerrainRefusal why) {
        return ProgramExecutionResult.failure(why.messageKey(), why.messageArguments());
    }

    /** Loads the other corner for the moment of the trip, as a portal does. */
    private static void load(ServerLevel level, BlockPos anchor, int reach) {
        for (int x = SectionPos.blockToSectionCoord(anchor.getX() - reach); x <= SectionPos.blockToSectionCoord(anchor.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(anchor.getZ() - reach); z <= SectionPos.blockToSectionCoord(anchor.getZ() + reach); z++) {
                level.getChunk(x, z);
            }
        }
    }

    /** The place that is to the other Anchor what the place of the player is to this one, or else the free one nearest to it. */
    static Optional<Vec3> landing(ServerLevel level, ServerPlayer player, BlockPos from, BlockPos to) {
        Vec3 same = player.position().add(Vec3.atLowerCornerOf(to.subtract(from)));
        Vec3 floor = Journey.safe(level, player, BlockPos.containing(same)).orElse(null);
        if (floor != null && Journey.fits(level, player, new Vec3(same.x, floor.y, same.z))) {
            return Optional.of(new Vec3(same.x, floor.y, same.z));
        }
        return BlockPos.betweenClosedStream(to.offset(-LANDING, -LANDING_HEIGHT, -LANDING), to.offset(LANDING, LANDING_HEIGHT, LANDING))
                .map(BlockPos::immutable)
                .sorted(Comparator.<BlockPos>comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(same)).thenComparing(Comparator.naturalOrder()))
                .flatMap(pos -> Journey.safe(level, player, pos).stream())
                .findFirst();
    }

    /** The line says something else now, so the corner is no corner any more. */
    public void forget(ServerLevel level, BlockPos anchor) {
        leave(level, anchor);
        paid = false;
    }

    private static void leave(ServerLevel level, BlockPos anchor) {
        if (TriangulationNet.of(level).remove(anchor)) {
            sound(level, anchor, SoundEvents.BEACON_DEACTIVATE);
        }
    }

    public void beat(ServerLevel level, BlockPos anchor, RuneAnchorBlockEntity block) {
        if (!RitualSwitch.TRIANGULATION.on() || !marked(level, anchor)) {
            return;
        }
        if (beats++ % LOOK_BEATS == 0 && RitualAltar.loaded(level, anchor)) {
            Optional<RitualAltar> altar = standing(level, block);
            if (altar.isEmpty()) {
                leave(level, anchor);
                return;
            }
            // Other witnesses move the corner to another net.
            TriangulationNet.of(level).put(anchor, corner(level, anchor, new SightLine(block.circle()), altar.get()));
        }
        point(level, anchor, neighbors(level, anchor));
    }

    /** Light that leaves the Anchor for the nearest of these corners. */
    static void point(ServerLevel level, BlockPos anchor, List<Corner> corners) {
        Vec3 heart = Vec3.atCenterOf(anchor).add(0.0D, 0.75D, 0.0D);
        for (Corner corner : named(corners)) {
            Vec3 way = way(anchor, corner);
            for (int step = 0; step < 4; step++) {
                Vec3 at = heart.add(way.scale(0.4D * step));
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 0, way.x, 0.0D, way.z, 0.12D);
            }
        }
    }

    static List<Corner> named(List<Corner> corners) {
        return corners.subList(0, Math.min(NAMED, corners.size()));
    }

    private static Vec3 way(BlockPos anchor, Corner to) {
        return new Vec3(to.x() - anchor.getX(), 0.0D, to.z() - anchor.getZ()).normalize();
    }

    // ---- what it says

    /** What this corner is, for a player who inspects its Anchor. */
    public List<Component> describe(ServerPlayer player, BlockPos anchor, SightLine line) {
        ServerLevel level = player.serverLevel();
        Optional<RitualAltar> altar = RitualAltar.read(level, anchor, line.reading());
        Corner here = TriangulationNet.of(level).at(anchor).orElse(null);
        List<Component> lines = new ArrayList<>();
        long reach = Math.round(reach(level, line));
        if (here != null) {
            List<Corner> others = neighbors(level, anchor);
            if (others.isEmpty()) {
                lines.add(Component.translatable(KEY + "waits", reach));
                ProgramExecutionResult gap = gap(level, here);
                lines.add(Component.translatable(gap.messageKey(), gap.messageArguments().toArray()));
            } else {
                map(player, here, others);
                lines.add(Component.translatable(KEY + "closed", list(here, named(others))));
            }
            return lines;
        }
        if (altar.isPresent()) {
            if (paid) {
                lines.add(Component.translatable(KEY + "left"));
            }
            lines.add(altar.get().complete() ? Component.translatable(KEY + "ready", reach) : Component.translatable(KEY + "not_ready"));
        }
        return lines;
    }

    /** "96 to the northeast, 110 to the east". */
    static Component list(Corner here, List<Corner> corners) {
        MutableComponent list = Component.empty();
        for (Corner corner : corners) {
            if (!list.getSiblings().isEmpty()) {
                list.append(", ");
            }
            list.append(Journey.way(corner.x() - here.x(), corner.z() - here.z(), Math.round(here.distanceTo(corner))));
        }
        return list;
    }

    /** What keeps a corner out of a triangle. */
    static ProgramExecutionResult gap(ServerLevel level, Corner here) {
        Survey.Gap gap = Survey.gap(here, TriangulationNet.of(level).corners());
        return switch (gap.problem()) {
            case ALONE -> failure("alone", gap.value());
            case TOO_FAR -> failure("too_far", gap.value());
            case TOO_THIN -> failure("too_thin", gap.value(), Survey.LEAST_ANGLE);
        };
    }

    private static ProgramExecutionResult failure(String message, Object... arguments) {
        return ProgramExecutionResult.failure(KEY + message, arguments);
    }

    /** The triangles around this corner, small, over its Anchor. Their sides point where the real ones do. */
    static void map(ServerPlayer player, Corner here, List<Corner> others) {
        Vec3 middle = new Vec3(here.x() + 0.5D, here.y() + MAP_HEIGHT, here.z() + 0.5D);
        double scale = MAP_SIZE / others.stream().mapToDouble(here::distanceTo).max().orElse(1.0D);
        for (int i = 0; i < others.size(); i++) {
            Vec3 one = place(middle, here, others.get(i), scale);
            line(player, middle, one);
            dot(player, one);
            for (int j = i + 1; j < others.size(); j++) {
                if (Survey.closes(here, others.get(i), others.get(j))) {
                    line(player, one, place(middle, here, others.get(j), scale));
                }
            }
        }
        dot(player, middle);
    }

    private static Vec3 place(Vec3 middle, Corner here, Corner corner, double scale) {
        return middle.add((corner.x() - here.x()) * scale, 0.0D, (corner.z() - here.z()) * scale);
    }

    private static void line(ServerPlayer player, Vec3 from, Vec3 to) {
        int steps = Mth.ceil(from.distanceTo(to) / MAP_STEP);
        for (int step = 0; step <= steps; step++) {
            Vec3 at = from.lerp(to, (double) step / steps);
            player.serverLevel().sendParticles(player, MAP_LINE, true, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void dot(ServerPlayer player, Vec3 at) {
        player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    private static void sound(ServerLevel level, BlockPos anchor, SoundEvent sound) {
        level.playSound(null, anchor, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    static double reach(ServerLevel level, SightLine line) {
        return line.reach(DimensionConstantsServices.forLevel(level).rangeScale());
    }

    private static boolean creative(ServerPlayer player) {
        return player.getAbilities().instabuild;
    }

    // ---- saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(PAID_TAG, paid);
        return tag;
    }

    public void load(CompoundTag tag) {
        paid = tag.getBoolean(PAID_TAG);
    }
}
