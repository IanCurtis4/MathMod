package com.mathmod.errand;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Entropy;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Errand.Question;
import com.mathmod.drawing.Errand.Result;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Judgement.Source;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.ErrandReport.State;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A count, a judgement or a list in the world. It moves nothing and costs nothing: once a beat it says a value from 0 to 8.
 *
 * @param count     the one that is not {@code null} is what it says
 * @param places    what it means by "here"
 * @param area      where a list looks for living things
 * @param sheet     true on a sheet, false on the floor around an Anchor
 */
public record LogicPost(PostId id, @Nullable Errand count, @Nullable Judgement judgement, @Nullable Listing list, List<ItemPlace> places, boolean sheet, @Nullable Beads.Area area) {
    /**
     * What it said on one beat.
     *
     * @param conditions the value of each circle of a judgement, in order
     * @param results    what each symbol is worth. A list without an answer has none
     * @param beads      what was on a list, at its start and after each stage
     */
    public record Thought(ErrandReport report, List<Integer> conditions, Map<Result, Integer> results, List<List<Integer>> beads) {
        public Thought {
            conditions = List.copyOf(conditions);
        }

        Thought(ErrandReport report, List<Integer> conditions, Map<Result, Integer> results) {
            this(report, conditions, results, List.of());
        }
    }

    public static LogicPost of(PostId id, Errand count, List<ItemPlace> places, boolean sheet) {
        return new LogicPost(id, count, null, null, places, sheet, null);
    }

    public static LogicPost of(PostId id, Judgement judgement, List<ItemPlace> places) {
        return new LogicPost(id, null, judgement, null, places, false, null);
    }

    public static LogicPost of(PostId id, Listing list, Beads.Area area) {
        return new LogicPost(id, null, null, list, List.of(), false, area);
    }

    public BlockPos pos() {
        return id.pos();
    }

    /** Each different thing that it gives a value to, in the order of the drawing. */
    public List<Result> results() {
        return count != null ? List.of(count.result()) : list != null ? List.of(list.result())
                : judgement.outcomes().stream().map(Judgement.Outcome::result).distinct().toList();
    }

    /**
     * @param stock  what the store has, only asked for when something counts it
     * @param values what the last beat said
     * @param wire   the value that the chalk brings to a circle, by the number of the condition
     */
    Thought think(Level level, ItemStore store, Supplier<ItemStock> stock, NetworkValues values, IntUnaryOperator wire) {
        if (count != null) {
            ErrandReport report = count(level, count, pos(), places, store, stock, values.senses());
            return new Thought(report, List.of(), Map.of(count.result(), report.number()));
        }
        if (list != null) {
            Listing.Run run = Beads.run(level, list, pos(), area, stock);
            if (list.act().isPresent()) {
                // It only acts when something starts it. In between it tells how many it changed the last time.
                int changed = level.getBlockEntity(pos()) instanceof RuneAnchorBlockEntity anchor ? anchor.changed() : 0;
                return new Thought(new ErrandReport(State.VALUE, changed), List.of(), Map.of(list.result(), changed), run.beads());
            }
            return new Thought(run.nothing() ? ErrandReport.of(State.NOTHING) : new ErrandReport(State.VALUE, run.value()), List.of(),
                    run.nothing() ? Map.of() : Map.of(list.result(), run.value()), run.beads());
        }
        List<Integer> conditions = new ArrayList<>();
        for (int i = 0; i < judgement.conditions().size(); i++) {
            conditions.add(switch (judgement.conditions().get(i).source()) {
                case Source.Wire ignored -> wire.applyAsInt(i);
                case Source.Named named -> values.named(named.seal()).orElse(0);
                case Source.Stored stored -> Judgement.value(store.count(level, stored.what(), stock), goal(stored));
            });
        }
        Map<Result, Integer> judged = judgement.judge(conditions);
        return new Thought(new ErrandReport(State.VALUE, judged.values().stream().mapToInt(Integer::intValue).max().orElse(0)), conditions, judged);
    }

    /** How much of it makes a full yes. */
    static int goal(Source.Stored stored) {
        return Math.max(1, stored.stacks() * ErrandPost.stack(stored.what()));
    }

    /** What a pentagon measures now. The report has the value, or the reason why there is none. @param pos the drawing that asks */
    static ErrandReport count(Level level, Errand count, BlockPos pos, List<ItemPlace> places, ItemStore store, Supplier<ItemStock> stock, Senses senses) {
        int times = times(count);
        if (count.ofLiving() || count.readsPlace()) {
            return senses.feel((ServerLevel) level, count, pos, times);
        }
        List<ItemPlace> loaded = places.stream().filter(place -> level.isLoaded(place.pos())).toList();
        if (count.measure() == Sign.WORKING) {
            OptionalInt works = loaded.stream().map(place -> BlockWork.works(level, place.pos())).filter(OptionalInt::isPresent).mapToInt(OptionalInt::getAsInt).max();
            return works.isEmpty() ? ErrandReport.of(State.NO_MACHINE) : new ErrandReport(State.VALUE, Math.min(Judgement.YES, works.getAsInt() * times));
        }
        if (count.what().sign() == Sign.SIGNAL) {
            int signal = loaded.stream().mapToInt(place -> BlockWork.redstone(level, place)).max().orElse(0);
            return new ErrandReport(State.VALUE, Math.min(Judgement.YES, signal * times));
        }
        boolean here = count.place() == Sign.HERE;
        Substance substance = Substance.of(count.what());
        if (substance != null) {
            List<Vessel> vessels = here ? ItemPlace.vessels(level, places, substance) : store.vessels(level, substance);
            if (vessels.isEmpty() && here) {
                return ErrandReport.of(State.NO_INVENTORY);
            }
            long amount = Pourer.count(vessels, ErrandPost.fluid(count.what())) * times;
            long goal = count.measure() == Sign.FULL ? Math.max(1L, Pourer.room(vessels)) : ErrandPost.amount(count, Question.UNTIL, () -> Pourer.room(vessels));
            return new ErrandReport(State.VALUE, Judgement.value(amount, goal));
        }
        List<IItemHandler> inventories = here ? ItemPlace.open(level, places) : store.open(level);
        if (inventories.isEmpty() && here) {
            return ErrandReport.of(State.NO_INVENTORY);
        }
        Predicate<ItemStack> what = ErrandPost.matter(count.what());
        if (count.measure() == Sign.ENTROPY) {
            // A scratch or a name makes no other matter.
            Map<Item, Long> kinds = new HashMap<>();
            (here ? ItemStock.of(inventories) : stock.get()).kinds().forEach((kind, number) -> {
                if (what.test(kind)) {
                    kinds.merge(kind.getItem(), (long) number, Long::sum);
                }
            });
            return new ErrandReport(State.VALUE, Math.min(Judgement.YES, Entropy.of(kinds.values()) * times));
        }
        if (count.measure() == Sign.FULL) {
            return new ErrandReport(State.VALUE, fullness(inventories, what, times));
        }
        long items = here ? Carrier.count(inventories, what) : stock.get().count(what);
        return new ErrandReport(State.VALUE, Judgement.value(items * times,
                        ErrandPost.amount(count, Question.UNTIL, () -> ItemPlace.room(inventories))));
    }

    /** What a pentagon counted, as a number, for a sign. */
    static long number(Level level, Errand count, List<ItemPlace> places, ItemStore store, Supplier<ItemStock> stock) {
        if (count.place() == Sign.NETWORK) {
            return store.count(level, count.what(), stock);
        }
        Substance substance = Substance.of(count.what());
        return substance == null ? Carrier.count(ItemPlace.open(level, places), ErrandPost.matter(count.what()))
                : Pourer.count(ItemPlace.vessels(level, places, substance), ErrandPost.fluid(count.what()));
    }

    /** Dots of the last corner of a pentagon. Without any, once. */
    static int times(Errand count) {
        return count.answer(Question.TIMES) instanceof Errand.Answer.Symbol symbol ? Math.max(1, symbol.mark().dots()) : 1;
    }

    /** Eighths of the room that these items take. A sword fills its slot, and so do 16 pearls. */
    private static int fullness(List<IItemHandler> places, Predicate<ItemStack> what, int times) {
        double full = 0.0D;
        int slots = 0;
        for (IItemHandler place : places) {
            slots += place.getSlots();
            for (int slot = 0; slot < place.getSlots(); slot++) {
                ItemStack stack = place.getStackInSlot(slot);
                if (!stack.isEmpty() && what.test(stack)) {
                    full += Math.min(1.0D, (double) stack.getCount() / Math.min(stack.getMaxStackSize(), place.getSlotLimit(slot)));
                }
            }
        }
        double share = slots == 0 ? 0.0D : full * times / slots;
        return share >= 1.0D ? Judgement.YES : Math.min(Judgement.YES - 1, (int) (share * Mark.MOST_DOTS));
    }
}
