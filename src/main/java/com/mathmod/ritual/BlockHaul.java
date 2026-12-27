package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.Carrier;
import com.mathmod.errand.ItemPlace;
import com.mathmod.errand.ItemStore;
import com.mathmod.errand.NetworkWords;
import com.mathmod.item.Matters;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.terrain.Harvest;
import com.mathmod.terrain.LongDig;
import com.mathmod.terrain.TerrainRefusal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Takes blocks to a chest: a line or a triangle whose first corner names some blocks. A second line may leave something in their
 * place. What comes to light when a block is gone counts from then on, so a vein is followed when nothing is left in its place.
 */
public final class BlockHaul extends GroundWork<BlockHaul.Plan> {
    static final String KEY = "ritual.mathmod.block_haul.";

    /**
     * What the drawing says.
     *
     * @param block which blocks
     * @param here  true for the chests that touch the Anchor, false for the network
     * @param reach in blocks
     * @param item  what stands in the place of some of them afterwards, or {@code null} for a hole
     * @param where in the place of which ones, or {@code null}
     */
    record Plan(Mark block, boolean here, double reach, int pace, @Nullable BlockItem item, @Nullable Mark where) implements GroundWork.Plan {
        @Override
        public Plan still() {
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

    public BlockHaul() {
        super(KEY, RitualSwitch.BLOCK_HAUL);
    }

    @Override
    Optional<Plan> read(ServerLevel level, RuneAnchorBlockEntity anchor) {
        NetworkReading network = anchor.network();
        return anchor.hasProgram() ? Optional.empty() : network.harvest().map(harvest -> {
            Errand filling = network.filling().orElse(null);
            BlockItem item = filling != null && Matters.shown(filling.what()).stream().findFirst().orElse(null) instanceof BlockItem block ? block : null;
            return new Plan(plain(harvest.what()), harvest.place() == Sign.HERE, reach(level, network, Ranges.HAUL_REACH.now()), NetworkWords.pace(harvest), item,
                    item == null ? null : plain(filling.block().orElseThrow()));
        });
    }

    @Override
    Predicate<BlockState> wanted(ServerLevel level, RuneAnchorBlockEntity anchor, Plan plan) {
        // What is there already is nothing to do.
        return Matters.block(plan.block()).and(state -> plan.filling(state).filter(filling -> filling.state().equals(state)).isEmpty());
    }

    @Override
    Optional<ProgramExecutionResult> lacks(ServerLevel level, RuneAnchorBlockEntity anchor, Plan now) {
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

    @Override
    LongDig.Order order(ServerLevel level, RuneAnchorBlockEntity anchor, Plan now, List<BlockPos> places) {
        return new LongDig.Order(places, Ranges.CARVED_HARDNESS.now(), new Chests(anchor.getBlockPos(), now.here()), new CirclePrice(now.points(), Map.of(), Map.of(), Map.of()),
                Prices.HAUL_BLOCKS.count(), Matters.block(now.block()), now.pace(), LongDig.AROUND_ALL, now::filling, true, LongDig.Toll.NONE);
    }

    @Override
    boolean looksAgain() {
        return true;
    }

    @Override
    Gauge.Kind counts() {
        return Gauge.Kind.TAKEN;
    }

    @Override
    List<Component> lines(ServerLevel level, RuneAnchorBlockEntity anchor, Plan now, List<BlockPos> found) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "found", NetworkWords.matter(now.block()), found.size(), Math.round(now.reach())));
        if (now.item() != null) {
            long holes = found.stream().filter(place -> now.fills(level.getBlockState(place))).count();
            int there = Carrier.count(new Chests(anchor.getBlockPos(), now.here()).open(level), stack -> stack.is((Item) now.item()));
            lines.add(Component.translatable(KEY + "filling", NetworkWords.matter(now.where()), now.item().getDescription(), holes, there));
        }
        lines.add(Component.translatable(KEY + "price", now.price(found.size()), now.points(), Prices.HAUL_BLOCKS.count()));
        lines.add(Component.translatable(KEY + (now.here() ? "to_chest" : "to_network")));
        lines.add(Component.translatable(KEY + (now.item() == null ? "warning" : "warning_filling")));
        return lines;
    }

    /** What it would take now, and where that goes. */
    @Override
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
        return new Effect(Effect.Act.CARRY, now.reach(), 0.0D, List.of(), sites, trips, note(level, anchor, now, found));
    }
}
