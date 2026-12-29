package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.figure.OverheadWords;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.solid.Itself;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.terrain.Harvest;
import com.mathmod.terrain.LongDig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * A work on blocks near an Anchor that somebody starts by hand. Like a {@linkplain GreatDrill drill}, the first touch only shows
 * what it would do and the second one starts it, and it works through {@link LongDig} in the name of who touched it. It is only about
 * blocks that somebody could see from some side, and it never says that something is hidden in the ground.
 *
 * @param <P> what its drawing says
 */
public abstract sealed class GroundWork<P extends GroundWork.Plan> permits BlockHaul, BlockTurn {
    private static final String LOOK = "look";
    /** Without a circle, as far as with the smallest one. */
    private static final double USUAL_CIRCLE = 1.0D;
    /** Blocks that a first touch marks, and trips that the screen shows. */
    static final int MOST_MARKED = 128;
    static final int MOST_TRIPS = 8;

    /** What a drawing says. */
    interface Plan {
        /** In blocks. */
        double reach();

        /** Blocks in one second. */
        int pace();

        /** Without how fast it goes, which may change at any time. */
        Plan still();
    }

    /** The start of its texts. */
    private final String key;
    private final RitualSwitch gate;
    private final LongDig dig = new LongDig();

    // Not saved, because it is found again.
    /** The drawing with which it began, or the one that was there when the world was loaded. */
    @Nullable
    private P plan;
    /** Those that it goes to now. */
    @Nullable
    private List<BlockPos> places;
    /** True until the first beat with whoever started it. */
    private boolean away = true;
    /** What it had done when it looked the last time. */
    private int before;
    /** What it needs before it can even look for blocks. */
    @Nullable
    private Component stuck;
    /** Who was shown what, and when. */
    @Nullable
    private UUID asked;
    @Nullable
    private Plan shown;
    /** The parts of itself that it works in, as they were shown or when it began. */
    private Optional<Itself> parts = Optional.empty();
    private long askedAt;

    GroundWork(String key, RitualSwitch gate) {
        this.key = key;
        this.gate = gate;
    }

    // ---- what each work says for itself

    /** Empty when the drawing is about something else. */
    abstract Optional<P> read(ServerLevel level, RuneAnchorBlockEntity anchor);

    /** The blocks that it is about. */
    abstract Predicate<BlockState> wanted(ServerLevel level, RuneAnchorBlockEntity anchor, P plan);

    /** Why it could not even begin, or nothing. */
    abstract Optional<ProgramExecutionResult> lacks(ServerLevel level, RuneAnchorBlockEntity anchor, P plan);

    /** What keeps it from looking for blocks while it works. All that {@link LongDig} sees by itself is none of this. */
    Optional<Component> stuck(ServerLevel level, RuneAnchorBlockEntity anchor, P plan) {
        return Optional.empty();
    }

    abstract LongDig.Order order(ServerLevel level, RuneAnchorBlockEntity anchor, P plan, List<BlockPos> places);

    /** True when what comes to light at the end of its places counts too. */
    abstract boolean looksAgain();

    /** All that somebody has to know before it starts. */
    abstract List<Component> lines(ServerLevel level, RuneAnchorBlockEntity anchor, P plan, List<BlockPos> found);

    abstract Gauge.Kind counts();

    /** What it would do now. */
    abstract Effect effect(ServerLevel level, RuneAnchorBlockEntity anchor);

    // ---- how it goes

    /** True while it works, or waits for something. */
    public boolean digs() {
        return dig.digs();
    }

    /** What it did up to now. */
    LongDig dig() {
        return dig;
    }

    Optional<Component> waits() {
        return Optional.ofNullable(stuck).or(dig::waits);
    }

    public boolean shines() {
        return gate.on() && digs() && !away && waits().isEmpty();
    }

    /** True after a first touch. Its warning is in the chat, so the last line has to be there too, and not over it. */
    public static boolean shows(ProgramExecutionResult result) {
        return result.messageKey().equals(BlockHaul.KEY + LOOK) || result.messageKey().equals(BlockTurn.KEY + LOOK);
    }

    static double reach(ServerLevel level, NetworkReading network, double most) {
        return Math.min((network.until() > 0.0D ? network.until() : USUAL_CIRCLE) * KeptCircle.REACH * DimensionConstantsServices.forLevel(level).rangeScale(), most);
    }

    /** The same symbol anywhere. */
    static Mark plain(Mark mark) {
        return new Mark(Spot.CENTER, mark.sign(), 0, mark.matter());
    }

    /** Blocks that somebody could see, the nearest first. Without those that carry the chalk of this drawing. */
    final List<BlockPos> find(ServerLevel level, RuneAnchorBlockEntity anchor, P plan) {
        BlockPos pos = anchor.getBlockPos();
        Set<BlockPos> floor = new HashSet<>(Set.of(pos.below()));
        Stream.concat(anchor.drawing().strokes().stream().map(DrawnPixels::cells), anchor.drawing().marks().stream().map(DrawnPixels::cells))
                .forEach(cells -> cells.forEach(cell -> floor.add(pos.offset(cell.x(), -1, cell.z()))));
        Predicate<BlockState> wanted = wanted(level, anchor, plan);
        Predicate<BlockState> right = state -> !state.isAir() && wanted.test(state);
        Itself itself = anchor.itself().orElse(null);
        int side = itself == null ? 0 : itself.side(plan.reach());
        return (itself == null ? BlockPlaces.find(level, pos, right, plan.reach())
                : BlockPlaces.find(level, pos, right, plan.reach(), at -> itself.holds(at.getX() - pos.getX(), at.getY() - pos.getY(), at.getZ() - pos.getZ(), side))).stream()
                .filter(place -> !floor.contains(place) && Direction.Plane.HORIZONTAL.stream().allMatch(way -> level.hasChunkAt(place.relative(way)))
                        && Harvest.shows(level, place) && !level.getBlockState(place.above()).is(ModBlocks.CHALK_GLYPH.get())).toList();
    }

    /** Shows what it would do, starts it, or stops it. Anybody may stop it, but only a person starts it. */
    public final ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity anchor, @Nullable ServerPlayer toucher) {
        BlockPos pos = anchor.getBlockPos();
        if (digs()) {
            int taken = dig.taken();
            stop(level, pos);
            return new ProgramExecutionResult(true, key + "stopped", List.of(taken), Map.of(), Map.of());
        }
        if (toucher == null || toucher instanceof FakePlayer) {
            return ProgramExecutionResult.failure(key + "in_person");
        }
        if (!toucher.getAbilities().mayBuild || !level.mayInteract(toucher, pos)) {
            return ProgramExecutionResult.failure(key + "may_not_build");
        }
        P now = read(level, anchor).orElse(null);
        if (now == null) {
            return ProgramExecutionResult.failure(key + "nothing");
        }
        Optional<ProgramExecutionResult> lacks = lacks(level, anchor, now);
        if (lacks.isPresent()) {
            return lacks.get();
        }
        List<BlockPos> found = find(level, anchor, now);
        if (found.isEmpty()) {
            return new ProgramExecutionResult(false, key + "none", List.of(Math.round(now.reach())), Map.of(), Map.of());
        }
        long since = level.getGameTime() - askedAt;
        if (!toucher.getUUID().equals(asked) || !now.still().equals(shown) || !anchor.itself().equals(parts) || since > GreatDrill.ASKED || since < 0L) {
            asked = toucher.getUUID();
            shown = now.still();
            parts = anchor.itself();
            itself(anchor).ifPresent(toucher::sendSystemMessage);
            askedAt = level.getGameTime();
            lines(level, anchor, now, found).forEach(toucher::sendSystemMessage);
            found.stream().limit(MOST_MARKED).forEach(place -> level.sendParticles(toucher, ParticleTypes.WAX_ON, true,
                    place.getX() + 0.5D, place.getY() + 0.5D, place.getZ() + 0.5D, 4, 0.4D, 0.4D, 0.4D, 0.0D));
            return ProgramExecutionResult.success(key + LOOK);
        }
        return since < GreatDrill.READ ? ProgramExecutionResult.success(key + LOOK) : start(level, anchor, toucher, now);
    }

    /** For somebody who already saw what it would do. */
    final ProgramExecutionResult start(ServerLevel level, RuneAnchorBlockEntity anchor, ServerPlayer toucher) {
        P now = read(level, anchor).orElseThrow();
        return lacks(level, anchor, now).orElseGet(() -> start(level, anchor, toucher, now));
    }

    private ProgramExecutionResult start(ServerLevel level, RuneAnchorBlockEntity anchor, ServerPlayer toucher, P now) {
        asked = null;
        plan = now;
        parts = anchor.itself();
        places = null;
        stuck = null;
        away = false;
        dig.begin();
        dig.start(toucher);
        level.playSound(null, anchor.getBlockPos(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
        return ProgramExecutionResult.success(key + "started");
    }

    private void stop(ServerLevel level, BlockPos pos) {
        dig.stop();
        plan = null;
        places = null;
        stuck = null;
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.5F);
    }

    /** Once a second. @return true when something changed that has to be saved */
    public final boolean beat(ServerLevel level, RuneAnchorBlockEntity anchor) {
        if (!digs() || !gate.on()) {
            return false;
        }
        BlockPos pos = anchor.getBlockPos();
        ServerPlayer player = dig.hand(level).orElse(null);
        P now = read(level, anchor).orElse(null);
        if (now == null || plan != null && (!now.still().equals(plan.still()) || !anchor.itself().equals(parts))) {
            // Whoever started it was shown another drawing.
            if (player != null) {
                player.displayClientMessage(Component.translatable(key + "broken", dig.taken()), false);
            }
            stop(level, pos);
            return true;
        }
        plan = now;
        parts = anchor.itself();
        away = player == null;
        if (away) {
            places = null;
            return false;
        }
        Component old = stuck;
        stuck = stuck(level, anchor, now).orElse(null);
        if (stuck != null) {
            if (!stuck.equals(old)) {
                player.displayClientMessage(stuck, true);
            }
            return false;
        }
        if (places == null) {
            places = find(level, anchor, now);
            before = dig.taken();
        }
        boolean save = dig.beat(level, pos, order(level, anchor, now, places));
        if (dig.ended() && (!looksAgain() || dig.taken() == before)) {
            // Nothing new came to light.
            player.displayClientMessage(Component.translatable(key + (dig.left() == 0 ? "done" : "done_left"), dig.taken(), dig.left()), false);
            stop(level, pos);
            return true;
        }
        if (dig.ended()) {
            places = null;
        }
        return save;
    }

    // ---- what it shows

    /** How it goes, for a player who inspects it. */
    public final List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        List<Component> lines = new ArrayList<>();
        P now = read(level, anchor).orElse(null);
        line().ifPresent(lines::add);
        itself(anchor).ifPresent(lines::add);
        if (now == null) {
            return lines;
        }
        if (digs()) {
            lines.add(Component.translatable(key + "progress", dig.taken(), dig.left()));
        } else {
            lacks(level, anchor, now).map(ProgramMessageComponents::executionResult).ifPresent(lines::add);
            List<BlockPos> found = find(level, anchor, now);
            lines.addAll(found.isEmpty() ? List.of(Component.translatable(key + "none", Math.round(now.reach()))) : lines(level, anchor, now, found));
        }
        lines.add(Component.translatable(key + "hands"));
        return lines;
    }

    private static Optional<Component> itself(RuneAnchorBlockEntity anchor) {
        return anchor.solid().filter(form -> form.itself().isPresent()).map(OverheadWords::line);
    }

    /** One line about how it goes, or nothing while it stands still. */
    public final Optional<Component> line() {
        return !digs() || !gate.on() ? Optional.empty() : Optional.of(away ? Component.translatable(key + "state.sleeps")
                : waits().<Component>map(why -> Component.translatable(key + "state.waits", why)).orElseGet(() -> Component.translatable(key + "state.digs", plan == null ? 0 : plan.pace())));
    }

    public final Mood mood() {
        return !digs() || away || !gate.on() ? Mood.WAITS : waits().isPresent() ? Mood.STOPPED : Mood.WORKS;
    }

    /** The mood of each symbol, and in the middle how many blocks it did. */
    final List<Gauge> gauges(RuneAnchorBlockEntity anchor) {
        if (!digs()) {
            return List.of();
        }
        List<Gauge> gauges = new ArrayList<>(List.of(Gauge.of(Spot.CENTER, mood(), counts(), dig.taken())));
        anchor.said().marks().forEach(mark -> gauges.add(Gauge.state(mark.spot(), mood())));
        return gauges;
    }

    /** Why nothing would happen now. */
    final Optional<Component> note(ServerLevel level, RuneAnchorBlockEntity anchor, P now, List<BlockPos> found) {
        return lacks(level, anchor, now).map(ProgramMessageComponents::executionResult)
                .or(() -> found.isEmpty() ? Optional.of(Component.translatable(key + "none", Math.round(now.reach()))) : Optional.empty());
    }

    static Mark item(Item item) {
        return new Mark(Spot.CENTER, Sign.MATTER, 0, item.builtInRegistryHolder().key().location().toString());
    }

    // ---- saving

    /** Empty while there is nothing to remember. */
    public Optional<CompoundTag> save() {
        return digs() || dig.paid() > 0 ? Optional.of(dig.save()) : Optional.empty();
    }

    public void load(CompoundTag tag) {
        dig.load(tag);
        plan = null;
        places = null;
        stuck = null;
        away = true;
    }
}
