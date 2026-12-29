package com.mathmod.ritual;

import com.mathmod.alloy.AlloyContent;
import com.mathmod.alloy.AlloyWords;
import com.mathmod.alloy.Mixture;
import com.mathmod.alloy.Sheets;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.Mark;
import com.mathmod.errand.ErrandPost;
import com.mathmod.errand.ItemPlace;
import com.mathmod.errand.ItemStore;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatVerb;
import com.mathmod.great.GreatWords;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * What the corners of a crucible say.
 *
 * @param couldBeCrystal true when the disc has the order of a crystal, even if nothing pays for it
 * @param needs   how much of each material goes into eight ingots
 * @param store   where the materials come from and the alloy goes
 * @param heat    where the fuel or the energy is
 * @param room    the most ingots at once, in eights
 * @param pace    from 0 to 8, how much of the crucible is filled. Without it, all of it
 * @param goal    how many ingots the store is to have. Without it, one filling
 * @param cistern the one on the corner of the order
 */
record MeltPlan(boolean couldBeCrystal, AlloyContent alloy, List<Need> needs, ItemStore store, ItemStore heat, int room, OptionalInt pace, OptionalInt goal, Optional<BlockPos> cistern) {
    static final String KEY = GreatWords.KEY + "melting.";

    /** @param mark names it in words */
    record Need(Mark mark, int eighths, Predicate<ItemStack> what) {
    }

    /** Either a plan, or why there is none. */
    record Found(@Nullable MeltPlan plan, @Nullable ProgramExecutionResult refusal) {
        private static Found refused(String key) {
            return new Found(null, ProgramExecutionResult.failure(KEY + key));
        }
    }

    static Found read(ServerLevel level, RuneAnchorBlockEntity middle) {
        GreatFigure figure = middle.great().orElseThrow();
        GreatReading reading = GreatFigures.read(level, middle.getBlockPos(), figure);
        ProgramExecutionResult ready = GreatWords.touch(reading, figure, GreatWords.Upright.of(middle));
        if (!ready.success()) {
            return new Found(null, ready);
        }
        AlloyDisc disc = null;
        ItemStore store = ItemStore.EMPTY;
        ItemStore heat = ItemStore.EMPTY;
        OptionalInt pace = OptionalInt.empty();
        OptionalInt goal = OptionalInt.empty();
        Optional<BlockPos> cistern = Optional.empty();
        for (GreatReading.Corner corner : reading.corners()) {
            BlockPos pos = GreatFigures.place(middle.getBlockPos(), figure, corner.index());
            RuneAnchorBlockEntity drawn = corner.given().isPresent() && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor ? anchor : null;
            switch (corner.question()) {
                case OF_WHAT -> disc = drawn == null ? null : drawn.alloy().orElse(null);
                case MELTS_INTO -> {
                    if (drawn == null) {
                        return Found.refused("needs_store");
                    }
                    store = store(level, drawn);
                }
                case HEAT -> heat = drawn == null ? ItemStore.EMPTY : store(level, drawn);
                case ORDER -> cistern = corner.given().map(any -> pos);
                case AT_ONCE, UNTIL -> {
                    OptionalInt dots = drawn == null ? OptionalInt.empty() : WardPlan.choir(level, drawn) ? OptionalInt.empty() : WardPlan.dots(level, drawn);
                    if (drawn != null && dots.isEmpty()) {
                        return Found.refused("needs_number");
                    }
                    if (corner.question() == GreatVerb.Question.AT_ONCE) {
                        pace = dots;
                    } else {
                        goal = dots;
                    }
                }
                // Other figures ask the others.
                default -> {
                    return Found.refused("needs_store");
                }
            }
        }
        if (store.open(level).isEmpty()) {
            return Found.refused("needs_chest");
        }
        if (disc == null) {
            return Found.refused("needs_disc");
        }
        Sheets.Found mixed = Sheets.mix(disc);
        if (mixed.mixture().isEmpty()) {
            return new Found(null, AlloyWords.refusal(mixed));
        }
        int room = room(middle.profile().orElseThrow());
        if (room < 1) {
            return Found.refused("too_small");
        }
        Mixture mixture = mixed.mixture().get();
        return new Found(new MeltPlan(mixture.crystal(), AlloyContent.of(disc, mixture, cistern.isPresent()), needs(disc, mixture), store, heat.places().isEmpty() ? store : heat, room, pace, goal, cistern), null);
    }

    /** The solid that the arc makes when it turns, in fillings of eight. */
    private static int room(GreatProfile profile) {
        return (int) Math.min(Integer.MAX_VALUE, profile.volume() / Ranges.MELT_BLOCKS.now() / Mixture.EIGHTHS);
    }

    /** The items of a Chamber, or what touches the Anchor. */
    private static ItemStore store(ServerLevel level, RuneAnchorBlockEntity drawn) {
        BlockPos pos = drawn.getBlockPos();
        return drawn.isChamber() ? new ItemStore(List.of(new ItemPlace(pos, null))) : ItemStore.of(level, ItemPlace.around(pos).stream()
                .filter(place -> level.isLoaded(place.pos()) && !(level.getBlockEntity(place.pos()) instanceof RuneAnchorBlockEntity) && place.holds(level)).toList());
    }

    /** One for each material, even if it has two slices. What has a name or a spell of its own is not melted. */
    private static List<Need> needs(AlloyDisc disc, Mixture mixture) {
        Map<String, List<Mark>> marks = new LinkedHashMap<>();
        IntStream.range(0, disc.parts().size()).forEach(i -> marks.computeIfAbsent(mixture.parts().get(i).kind(), any -> new ArrayList<>()).add(disc.parts().get(i).mark()));
        Map<String, Integer> kinds = mixture.kinds();
        return marks.entrySet().stream().map(kind -> {
            Predicate<ItemStack> what = kind.getValue().stream().map(ErrandPost::matter).reduce(Predicate::or).orElseThrow();
            return new Need(kind.getValue().getFirst(), kinds.get(kind.getKey()), stack -> stack.getComponentsPatch().isEmpty() && what.test(stack));
        }).toList();
    }

    /** Fillings of eight at once, or 0 for a crucible that rests. */
    int fills() {
        return pace.isPresent() ? Math.ceilDiv(pace.getAsInt() * room, Mark.MOST_DOTS) : room;
    }

    /** How many ingots the store is to have. */
    OptionalInt ingots() {
        return goal.isPresent() ? OptionalInt.of(goal.getAsInt() * Ranges.MELT_GOAL.count()) : goal;
    }

    static int order(AlloyContent alloy) {
        return (alloy.crystal() ? Prices.MELT_CRYSTAL : Prices.MELT_GLASS).count();
    }

    /** Who pays for the order. Only the corner knows how to keep a crystal in order, and any Cistern near is enough for glass. */
    Optional<RemainderCisternBlockEntity> payer(ServerLevel level, BlockPos middle, AlloyContent melted) {
        int needed = order(melted);
        Optional<RemainderCisternBlockEntity> corner = cistern.filter(level::isLoaded).map(level::getBlockEntity)
                .filter(RemainderCisternBlockEntity.class::isInstance).map(RemainderCisternBlockEntity.class::cast).filter(store -> store.amount() >= needed);
        return corner.isPresent() || melted.crystal() ? corner : RemainderCisternBlockEntity.nearest(level, middle, null, near -> near.amount() >= needed);
    }
}
