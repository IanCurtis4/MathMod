package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.errand.BlockBench;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.errand.ItemPlace;
import com.mathmod.errand.ItemStore;
import com.mathmod.errand.NetworkWords;
import com.mathmod.item.Matters;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.terrain.Harvest;
import com.mathmod.terrain.LongDig;
import com.mathmod.terrain.TerrainRefusal;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Turns blocks into others where they stand: a hexagon that is made of blocks and not of items. A bench beside the Anchor knows the
 * recipe, and only recipes of the game count, so nothing comes from nothing. A furnace burns its own fuel for it, and what a recipe
 * makes beside the one block that stands there goes to a chest.
 *
 * <p>It does the blocks that were in sight when it started and then it ends. Glass lets more sand be seen, and nobody asked for that.
 */
public final class BlockTurn extends GroundWork<BlockTurn.Plan> {
    static final String KEY = "ritual.mathmod.block_turn.";
    private static final String HEAT_TAG = "heat";

    /**
     * What the drawing says.
     *
     * @param block which blocks
     * @param made  what they become, or {@code null} for something that is no block
     */
    record Plan(Mark block, @Nullable BlockItem made, double reach, int pace) implements GroundWork.Plan {
        @Override
        public Plan still() {
            return new Plan(block, made, reach, 0);
        }
    }

    /** Where goes what is left over: what touches the Anchor and opens to a hopper, or else the network. Never into a furnace. */
    private record Leftovers(BlockPos anchor) implements LongDig.Store {
        @Override
        public List<IItemHandler> open(ServerLevel level) {
            List<IItemHandler> near = ItemStore.of(level, ItemPlace.around(anchor).stream().filter(place -> level.isLoaded(place.pos())
                    && !(level.getBlockEntity(place.pos()) instanceof AbstractFurnaceBlockEntity)
                    && (!(level.getBlockEntity(place.pos()) instanceof RuneAnchorBlockEntity other) || other.isChamber())).toList()).open(level);
            return !near.isEmpty() ? near : NetworkCenters.of(level, anchor).filter(NetworkCenter::works).map(center -> center.store().open(level)).orElse(List.of());
        }

        @Override
        public Component missing(ServerLevel level) {
            return Component.translatable(KEY + "needs_chest");
        }

        @Override
        public TerrainRefusal full() {
            return TerrainRefusal.at(TerrainRefusal.Why.ALL_FULL, anchor);
        }
    }

    /** Ticks of fire that came out of the fuel and are not used yet. */
    private int heat;

    public BlockTurn() {
        super(KEY, RitualSwitch.BLOCK_TURN);
    }

    @Override
    Optional<Plan> read(ServerLevel level, RuneAnchorBlockEntity anchor) {
        NetworkReading network = anchor.network();
        return anchor.hasProgram() ? Optional.empty() : network.turning().map(turning -> new Plan(plain(turning.from().orElseThrow()),
                Matters.shown(turning.what()).stream().findFirst().orElse(null) instanceof BlockItem item ? item : null,
                reach(level, network, Ranges.TURN_REACH.now()), NetworkWords.pace(turning)));
    }

    /** Where its bench may stand. */
    private static List<ItemPlace> benches(ServerLevel level, RuneAnchorBlockEntity anchor) {
        Errand turning = anchor.network().turning().orElseThrow();
        return BlockPlaces.of(level, anchor.getBlockPos(), turning, ItemPlace.around(anchor.getBlockPos()), anchor.network().until());
    }

    private static Optional<BlockBench> bench(ServerLevel level, RuneAnchorBlockEntity anchor, Plan now) {
        return now.made() == null ? Optional.empty() : BlockBench.of(level, benches(level, anchor), now.block(), now.made());
    }

    @Override
    Predicate<BlockState> wanted(ServerLevel level, RuneAnchorBlockEntity anchor, Plan plan) {
        Predicate<BlockState> right = Matters.block(plan.block());
        return bench(level, anchor, plan).map(bench -> right.and(state -> bench.turn(state).isPresent())).orElse(right);
    }

    @Override
    Optional<ProgramExecutionResult> lacks(ServerLevel level, RuneAnchorBlockEntity anchor, Plan now) {
        String why = now.made() == null || !Harvest.leaves(level, anchor.getBlockPos(), now.made().getBlock().defaultBlockState()) ? "no_block"
                : bench(level, anchor, now).isPresent() ? null
                : BlockBench.any(level, benches(level, anchor)) ? "no_recipe" : "needs_bench";
        return Optional.ofNullable(why).map(end -> ProgramExecutionResult.failure(KEY + end));
    }

    @Override
    Optional<Component> stuck(ServerLevel level, RuneAnchorBlockEntity anchor, Plan plan) {
        return lacks(level, anchor, plan).map(ProgramMessageComponents::executionResult);
    }

    @Override
    LongDig.Order order(ServerLevel level, RuneAnchorBlockEntity anchor, Plan now, List<BlockPos> places) {
        BlockBench bench = bench(level, anchor, now).orElseThrow();
        Predicate<BlockState> right = Matters.block(now.block());
        return new LongDig.Order(places, Ranges.CARVED_HARDNESS.now(), new Leftovers(anchor.getBlockPos()), new CirclePrice(Prices.TURN_POINTS.count(), Map.of(), Map.of(), Map.of()),
                Prices.TURN_BLOCKS.count(), state -> right.test(state) && bench.turn(state).isPresent(), now.pace(), LongDig.AROUND_ALL,
                state -> bench.turn(state).map(turned -> LongDig.Filling.turned(turned.after(), turned.left())), true, new Fire(bench));
    }

    /** The fuel of a furnace. It is burned piece by piece, and what is left of a piece is for the next blocks. */
    private final class Fire implements LongDig.Toll {
        private final BlockBench bench;

        private Fire(BlockBench bench) {
            this.bench = bench;
        }

        private int needs(BlockState block) {
            return bench.turn(block).map(BlockBench.Turned::heat).orElse(0);
        }

        @Override
        public Optional<Component> lacks(ServerLevel level, BlockState block) {
            return heat + bench.fuel() >= needs(block) ? Optional.empty() : Optional.of(Component.translatable(KEY + "needs_fuel"));
        }

        @Override
        public void spend(BlockState block) {
            int needs = needs(block);
            while (heat < needs) {
                int more = bench.burn();
                if (more <= 0) {
                    // The rest was a bucket, or somebody took the fuel in this moment.
                    heat = needs;
                } else {
                    heat += more;
                }
            }
            heat -= needs;
        }
    }

    @Override
    boolean looksAgain() {
        return false;
    }

    @Override
    Gauge.Kind counts() {
        return Gauge.Kind.TURNED;
    }

    @Override
    List<Component> lines(ServerLevel level, RuneAnchorBlockEntity anchor, Plan now, List<BlockPos> found) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "found", NetworkWords.matter(now.block()), found.size(), Math.round(now.reach())));
        BlockBench bench = bench(level, anchor, now).orElse(null);
        if (bench == null) {
            return lines;
        }
        List<BlockBench.Turned> all = found.stream().map(place -> bench.turn(level.getBlockState(place))).flatMap(Optional::stream).toList();
        lines.add(Component.translatable(KEY + "becomes", now.made().getDescription(), level.getBlockState(bench.pos()).getBlock().getName()));
        int points = Prices.TURN_POINTS.count();
        lines.add(Component.translatable(KEY + "price", points * Math.ceilDiv(found.size(), Prices.TURN_BLOCKS.count()), points, Prices.TURN_BLOCKS.count()));
        int fire = all.stream().mapToInt(BlockBench.Turned::heat).max().orElse(0);
        if (fire > 0) {
            lines.add(Component.translatable(KEY + "fire", (heat + bench.fuel()) / fire));
        }
        int left = all.stream().mapToInt(turned -> turned.left().getCount()).sum();
        if (left > 0) {
            lines.add(Component.translatable(KEY + "left", now.made().getDescription(), left));
        }
        lines.add(Component.translatable(KEY + "warning"));
        return lines;
    }

    /** The blocks, and the bench that knows what becomes of them. */
    @Override
    Effect effect(ServerLevel level, RuneAnchorBlockEntity anchor) {
        Plan now = read(level, anchor).orElse(null);
        if (now == null) {
            return Effect.NONE;
        }
        List<BlockPos> found = find(level, anchor, now);
        Optional<BlockPos> bench = bench(level, anchor, now).map(BlockBench::pos);
        List<Effect.Site> sites = Stream.concat(bench.stream().map(pos -> new Effect.Site(pos, true)),
                found.stream().limit(MOST_MARKED - 1L).map(place -> new Effect.Site(place, false))).toList();
        List<Effect.Trip> trips = bench.stream().flatMap(pos -> found.stream().limit(MOST_TRIPS).map(place -> new Effect.Trip(pos, place, item(now.made()), false))).toList();
        return new Effect(Effect.Act.TURN, now.reach(), 0.0D, List.of(), sites, trips, note(level, anchor, now, found));
    }

    @Override
    public Optional<CompoundTag> save() {
        return super.save().or(() -> heat > 0 ? Optional.of(dig().save()) : Optional.empty()).map(tag -> {
            tag.putInt(HEAT_TAG, heat);
            return tag;
        });
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        heat = Math.max(0, tag.getInt(HEAT_TAG));
    }
}
