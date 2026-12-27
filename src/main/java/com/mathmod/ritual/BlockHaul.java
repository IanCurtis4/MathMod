package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.errand.Carrier;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.errand.ItemPlace;
import com.mathmod.errand.ItemStore;
import com.mathmod.errand.NetworkWords;
import com.mathmod.item.Matters;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.terrain.Harvest;
import com.mathmod.terrain.LongDig;
import com.mathmod.terrain.TerrainRefusal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.items.IItemHandler;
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
 * Takes blocks to a chest: a line or a triangle whose first corner names some blocks. It takes those that somebody could see from
 * some side, near the Anchor, and a second line may leave something in their place. Like a {@linkplain GreatDrill drill}, the first
 * touch only shows what it would do and the second one starts it, and it works through {@link LongDig} in the name of who touched it.
 *
 * <p>It never says that something is hidden in the ground. What comes to light when a block is gone counts from then on, so a vein
 * is followed when nothing is left in its place.
 */
public final class BlockHaul {
    static final String KEY = "ritual.mathmod.block_haul.";
    private static final String LOOK = KEY + "look";
    /** Without a circle, as far as with the smallest one. */
    private static final double USUAL_CIRCLE = 1.0D;
    /** Blocks that a first touch marks, and trips that the screen shows. */
    private static final int MOST_MARKED = 128;
    private static final int MOST_TRIPS = 8;

    /**
     * What the drawing says.
     *
     * @param block which blocks
     * @param here  true for the chests that touch the Anchor, false for the network
     * @param reach in blocks
     * @param item  what stands in the place of some of them afterwards, or {@code null} for a hole
     * @param where in the place of which ones, or {@code null}
     */
    private record Plan(Mark block, boolean here, double reach, int pace, @Nullable BlockItem item, @Nullable Mark where) {
        /** Without how fast it goes, which may change at any time. */
        private Plan still() {
            return new Plan(block, here, reach, 0, item, where);
        }

        private boolean fills(BlockState state) {
            return item != null && Matters.block(where).test(state);
        }

        private Optional<LongDig.Filling> filling(BlockState state) {
            return fills(state) ? Optional.of(new LongDig.Filling(new ItemStack(item), item.getBlock().defaultBlockState())) : Optional.empty();
        }

        private int points() {
            return item == null ? Prices.HAUL_POINTS.count() : Prices.HAUL_FILLING_POINTS.count();
        }

        /** The most Remainder that so many blocks cost. */
        private int price(int blocks) {
            return points() * Math.ceilDiv(blocks, Prices.HAUL_BLOCKS.count());
        }
    }

    /** What touches the Anchor and opens to a hopper, or the store of its network. */
    private record Chests(BlockPos anchor, boolean here) implements LongDig.Store {
        @Override
        public List<IItemHandler> open(ServerLevel level) {
            // The offerings of another Anchor are no chest.
            return here ? ItemStore.of(level, ItemPlace.around(anchor).stream().filter(place -> level.isLoaded(place.pos())
                            && (!(level.getBlockEntity(place.pos()) instanceof RuneAnchorBlockEntity other) || other.isChamber())).toList()).open(level)
                    : NetworkCenters.of(level, anchor).filter(NetworkCenter::works).map(center -> center.store().open(level)).orElse(List.of());
        }

        @Override
        public Component missing(ServerLevel level) {
            return Component.translatable(missingKey());
        }

        private String missingKey() {
            return KEY + (here ? "needs_chest" : "needs_network");
        }

        @Override
        public TerrainRefusal full() {
            return TerrainRefusal.at(TerrainRefusal.Why.ALL_FULL, anchor);
        }
    }

    private final LongDig dig = new LongDig();

    // Not saved, because it is found again.
    /** The drawing with which it began, or the one that was there when the world was loaded. */
    @Nullable
    private Plan plan;
    /** Those that it goes to now. When it is through with them it looks again. */
    @Nullable
    private List<BlockPos> places;
    /** True until the first beat with whoever started it. */
    private boolean away = true;
    /** What it had taken when it looked the last time. */
    private int before;
    /** Who was shown what, and when. */
    @Nullable
    private UUID asked;
    @Nullable
    private Plan shown;
    private long askedAt;

    /** True while it works, or waits for something. */
    public boolean digs() {
        return dig.digs();
    }

    /** What it did up to now. */
    LongDig dig() {
        return dig;
    }

    public boolean shines() {
        return RitualSwitch.BLOCK_HAUL.on() && digs() && !away && dig.waits().isEmpty();
    }

    /** True after a first touch. Its warning is in the chat, so the last line has to be there too, and not over it. */
    public static boolean shows(ProgramExecutionResult result) {
        return result.messageKey().equals(LOOK);
    }

    /** Empty when the drawing takes no blocks. */
    private static Optional<Plan> read(ServerLevel level, RuneAnchorBlockEntity anchor) {
        NetworkReading network = anchor.network();
        return anchor.hasProgram() ? Optional.empty() : network.harvest().map(harvest -> {
            double reach = (network.until() > 0.0D ? network.until() : USUAL_CIRCLE) * KeptCircle.REACH * DimensionConstantsServices.forLevel(level).rangeScale();
            Errand filling = network.filling().orElse(null);
            BlockItem item = filling != null && Matters.shown(filling.what()).stream().findFirst().orElse(null) instanceof BlockItem block ? block : null;
            return new Plan(plain(harvest.what()), harvest.place() == Sign.HERE, Math.min(reach, Ranges.HAUL_REACH.now()), NetworkWords.pace(harvest), item,
                    item == null ? null : plain(filling.block().orElseThrow()));
        });
    }

    /** The same symbol anywhere. */
    private static Mark plain(Mark mark) {
        return new Mark(Spot.CENTER, mark.sign(), 0, mark.matter());
    }

    /** Blocks in the ground that somebody could see, the nearest first. Without those that carry the chalk of this drawing. */
    private static List<BlockPos> find(ServerLevel level, RuneAnchorBlockEntity anchor, Plan plan) {
        BlockPos pos = anchor.getBlockPos();
        Set<BlockPos> floor = new HashSet<>(Set.of(pos.below()));
        Stream.concat(anchor.drawing().strokes().stream().map(DrawnPixels::cells), anchor.drawing().marks().stream().map(DrawnPixels::cells))
                .forEach(cells -> cells.forEach(cell -> floor.add(pos.offset(cell.x(), -1, cell.z()))));
        Predicate<BlockState> wanted = Matters.block(plan.block());
        return BlockPlaces.find(level, pos, state -> !state.isAir() && wanted.test(state), plan.reach()).stream()
                .filter(place -> !floor.contains(place) && Direction.Plane.HORIZONTAL.stream().allMatch(side -> level.hasChunkAt(place.relative(side)))
                        && Harvest.shows(level, place) && !level.getBlockState(place.above()).is(ModBlocks.CHALK_GLYPH.get())
                        // What is there already is nothing to do.
                        && plan.filling(level.getBlockState(place)).filter(filling -> filling.state().equals(level.getBlockState(place))).isEmpty()).toList();
    }

    /** Shows what it would do, starts it, or stops it. Anybody may stop it, but only a person starts it. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity anchor, @Nullable ServerPlayer toucher) {
        BlockPos pos = anchor.getBlockPos();
        if (digs()) {
            int taken = dig.taken();
            stop(level, pos);
            return new ProgramExecutionResult(true, KEY + "stopped", List.of(taken), Map.of(), Map.of());
        }
        if (toucher == null || toucher instanceof FakePlayer) {
            return ProgramExecutionResult.failure(KEY + "in_person");
        }
        if (!toucher.getAbilities().mayBuild || !level.mayInteract(toucher, pos)) {
            return ProgramExecutionResult.failure(KEY + "may_not_build");
        }
        Plan now = read(level, anchor).orElse(null);
        if (now == null) {
            return ProgramExecutionResult.failure(KEY + "nothing");
        }
        Optional<ProgramExecutionResult> lacks = lacks(level, anchor, now);
        if (lacks.isPresent()) {
            return lacks.get();
        }
        List<BlockPos> found = find(level, anchor, now);
        if (found.isEmpty()) {
            return new ProgramExecutionResult(false, KEY + "none", List.of(Math.round(now.reach())), Map.of(), Map.of());
        }
        long since = level.getGameTime() - askedAt;
        if (!toucher.getUUID().equals(asked) || !now.still().equals(shown) || since > GreatDrill.ASKED || since < 0L) {
            asked = toucher.getUUID();
            shown = now.still();
            askedAt = level.getGameTime();
            lines(level, pos, now, found).forEach(toucher::sendSystemMessage);
            found.stream().limit(MOST_MARKED).forEach(place -> level.sendParticles(toucher, ParticleTypes.WAX_ON, true,
                    place.getX() + 0.5D, place.getY() + 0.5D, place.getZ() + 0.5D, 4, 0.4D, 0.4D, 0.4D, 0.0D));
            return ProgramExecutionResult.success(LOOK);
        }
        return since < GreatDrill.READ ? ProgramExecutionResult.success(LOOK) : start(level, anchor, toucher, now);
    }

    /** Why it could not even begin, or nothing. */
    private static Optional<ProgramExecutionResult> lacks(ServerLevel level, RuneAnchorBlockEntity anchor, Plan now) {
        BlockPos pos = anchor.getBlockPos();
        Chests chests = new Chests(pos, now.here());
        if (chests.open(level).isEmpty()) {
            return Optional.of(ProgramExecutionResult.failure(chests.missingKey()));
        }
        if (anchor.network().filling().isPresent() && (now.item() == null || !Harvest.leaves(level, pos, now.item().getBlock().defaultBlockState()))) {
            return Optional.of(ProgramExecutionResult.failure(KEY + "no_filling"));
        }
        return Optional.empty();
    }

    /** For somebody who already saw what it would do. */
    ProgramExecutionResult start(ServerLevel level, RuneAnchorBlockEntity anchor, ServerPlayer toucher) {
        Plan now = read(level, anchor).orElseThrow();
        return lacks(level, anchor, now).orElseGet(() -> start(level, anchor, toucher, now));
    }

    private ProgramExecutionResult start(ServerLevel level, RuneAnchorBlockEntity anchor, ServerPlayer toucher, Plan now) {
        asked = null;
        plan = now;
        places = null;
        away = false;
        dig.begin();
        dig.start(toucher);
        level.playSound(null, anchor.getBlockPos(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
        return ProgramExecutionResult.success(KEY + "started");
    }

    private void stop(ServerLevel level, BlockPos pos) {
        dig.stop();
        plan = null;
        places = null;
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.5F);
    }

    /** Once a second. @return true when something changed that has to be saved */
    public boolean beat(ServerLevel level, RuneAnchorBlockEntity anchor) {
        if (!digs() || !RitualSwitch.BLOCK_HAUL.on()) {
            return false;
        }
        BlockPos pos = anchor.getBlockPos();
        ServerPlayer player = dig.hand(level).orElse(null);
        Plan now = read(level, anchor).orElse(null);
        if (now == null || plan != null && !now.still().equals(plan.still())) {
            // Whoever started it was shown another drawing.
            if (player != null) {
                player.displayClientMessage(Component.translatable(KEY + "broken", dig.taken()), false);
            }
            stop(level, pos);
            return true;
        }
        plan = now;
        away = player == null;
        if (away) {
            places = null;
            return false;
        }
        if (places == null) {
            places = find(level, anchor, now);
            before = dig.taken();
        }
        boolean save = dig.beat(level, pos, new LongDig.Order(places, Ranges.CARVED_HARDNESS.now(), new Chests(pos, now.here()), new CirclePrice(now.points(), Map.of(), Map.of(), Map.of()),
                Prices.HAUL_BLOCKS.count(), Matters.block(now.block()), now.pace(), LongDig.AROUND_ALL, now::filling, true));
        if (dig.ended() && dig.taken() == before) {
            // Nothing new came to light.
            player.displayClientMessage(Component.translatable(KEY + (dig.left() == 0 ? "done" : "done_left"), dig.taken(), dig.left()), false);
            stop(level, pos);
            return true;
        }
        if (dig.ended()) {
            places = null;
        }
        return save;
    }

    // ---- what it shows

    /** All that somebody has to know before it starts. */
    private static List<Component> lines(ServerLevel level, BlockPos pos, Plan now, List<BlockPos> found) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "found", NetworkWords.matter(now.block()), found.size(), Math.round(now.reach())));
        if (now.item() != null) {
            long holes = found.stream().filter(place -> now.fills(level.getBlockState(place))).count();
            int there = Carrier.count(new Chests(pos, now.here()).open(level), stack -> stack.is((Item) now.item()));
            lines.add(Component.translatable(KEY + "filling", NetworkWords.matter(now.where()), now.item().getDescription(), holes, there));
        }
        lines.add(Component.translatable(KEY + "price", now.price(found.size()), now.points(), Prices.HAUL_BLOCKS.count()));
        lines.add(Component.translatable(KEY + (now.here() ? "to_chest" : "to_network")));
        lines.add(Component.translatable(KEY + (now.item() == null ? "warning" : "warning_filling")));
        return lines;
    }

    /** How it goes, for a player who inspects it. */
    public List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        List<Component> lines = new ArrayList<>();
        Plan now = read(level, anchor).orElse(null);
        line().ifPresent(lines::add);
        if (now == null) {
            return lines;
        }
        if (digs()) {
            lines.add(Component.translatable(KEY + "progress", dig.taken(), dig.left()));
        } else {
            lacks(level, anchor, now).map(ProgramMessageComponents::executionResult).ifPresent(lines::add);
            List<BlockPos> found = find(level, anchor, now);
            lines.addAll(found.isEmpty() ? List.of(Component.translatable(KEY + "none", Math.round(now.reach()))) : lines(level, anchor.getBlockPos(), now, found));
        }
        lines.add(Component.translatable(KEY + "hands"));
        return lines;
    }

    /** One line about how it goes, or nothing while it stands still. */
    public Optional<Component> line() {
        return !digs() || !RitualSwitch.BLOCK_HAUL.on() ? Optional.empty() : Optional.of(away ? Component.translatable(KEY + "state.sleeps")
                : dig.waits().<Component>map(why -> Component.translatable(KEY + "state.waits", why)).orElseGet(() -> Component.translatable(KEY + "state.digs", plan == null ? 0 : plan.pace())));
    }

    public Mood mood() {
        return !digs() || away || !RitualSwitch.BLOCK_HAUL.on() ? Mood.WAITS : dig.waits().isPresent() ? Mood.STOPPED : Mood.WORKS;
    }

    /** The mood of each symbol, and in the middle how many blocks it took. */
    List<Gauge> gauges(RuneAnchorBlockEntity anchor) {
        if (!digs()) {
            return List.of();
        }
        List<Gauge> gauges = new ArrayList<>(List.of(Gauge.of(Spot.CENTER, mood(), Gauge.Kind.TAKEN, dig.taken())));
        anchor.said().marks().forEach(mark -> gauges.add(Gauge.state(mark.spot(), mood())));
        return gauges;
    }

    /** What it would take now, and where that goes. */
    Effect effect(ServerLevel level, RuneAnchorBlockEntity anchor) {
        Plan now = read(level, anchor).orElse(null);
        if (now == null) {
            return Effect.NONE;
        }
        BlockPos pos = anchor.getBlockPos();
        List<BlockPos> found = find(level, anchor, now);
        List<BlockPos> chests = now.here() ? ItemPlace.around(pos).stream().filter(place -> place.holds(level) && !(level.getBlockEntity(place.pos()) instanceof RuneAnchorBlockEntity)).map(ItemPlace::pos).toList()
                : NetworkCenters.of(level, pos).map(center -> center.store().places().stream().map(ItemPlace::pos).distinct().toList()).orElse(List.of());
        List<Effect.Site> sites = new ArrayList<>(found.stream().limit(MOST_MARKED - 1L).map(place -> new Effect.Site(place, false)).toList());
        List<Effect.Trip> trips = new ArrayList<>();
        if (!chests.isEmpty()) {
            sites.addFirst(new Effect.Site(chests.getFirst(), true));
            for (BlockPos place : found.stream().limit(MOST_TRIPS).toList()) {
                BlockState state = level.getBlockState(place);
                trips.add(new Effect.Trip(place, chests.getFirst(), item(state.getBlock().asItem()), false));
                now.filling(state).ifPresent(filling -> trips.add(new Effect.Trip(chests.getFirst(), place, item(filling.item().getItem()), false)));
            }
        }
        return new Effect(Effect.Act.CARRY, now.reach(), 0.0D, List.of(), sites, trips, lacks(level, anchor, now).map(ProgramMessageComponents::executionResult)
                .or(() -> found.isEmpty() ? Optional.of(Component.translatable(KEY + "none", Math.round(now.reach()))) : Optional.empty()));
    }

    private static Mark item(Item item) {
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
        away = true;
    }
}
