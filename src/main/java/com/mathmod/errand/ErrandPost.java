package com.mathmod.errand;

import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Errand.Amount;
import com.mathmod.drawing.Errand.Answer;
import com.mathmod.drawing.Errand.Kind;
import com.mathmod.drawing.Errand.Question;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.program.ItemSelectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/**
 * One errand in the world.
 *
 * @param pos    the Anchor or the sheet that says it
 * @param index  which of the errands of its drawing it is
 * @param places what it means by "here"
 * @param weight how many times the price of a chalk circle each item costs
 */
public record ErrandPost(BlockPos pos, int index, Errand errand, List<ItemPlace> places, int weight) {
    /** The most that one errand carries in one beat. */
    public static final int MOST_ITEMS = 64;
    private static final int STACK = 64;

    public PostId id() {
        return new PostId(pos, index);
    }

    /** True for what networks can already do: carry, move, stock and count items. */
    public static boolean runs(Errand errand) {
        return ofItems(errand.what()) && errand.kind() != Kind.MAKE
                && errand.answers().stream().allMatch(answer -> !(answer instanceof Answer.Inner inner) || runs(inner.count()));
    }

    static boolean ofItems(Mark what) {
        return what.sign() == Sign.MATTER || what.sign() == Sign.ANYTHING;
    }

    /** True when a value from elsewhere says how many. */
    public static boolean ruled(Errand errand) {
        return errand.kind().questions().contains(Question.HOW_MANY)
                && (errand.answer(Question.HOW_MANY) instanceof Answer.Named || errand.answer(Question.HOW_MANY) instanceof Answer.Inner);
    }

    /** How many beats pass between two times that it is done. Each dot is one, and without any there is no wait. */
    public static int period(Errand errand) {
        return errand.kind() == Kind.STOCK && errand.answer(Question.HOW_OFTEN) instanceof Answer.Symbol symbol
                ? Math.max(1, symbol.mark().dots()) : 1;
    }

    /** An id or a group that no pack knows any more matches nothing. */
    public static Predicate<ItemStack> matter(Mark what) {
        if (what.sign() == Sign.ANYTHING) {
            return stack -> true;
        }
        if (what.group()) {
            return ResourceLocation.tryParse(what.matter().substring(1)) == null ? stack -> false
                    : stack -> ItemSelectors.matches(stack, what.matter());
        }
        return item(what) == null ? stack -> false : stack -> stack.is(item(what));
    }

    /** The one item that a symbol names, or {@code null}. */
    private static Item item(Mark what) {
        ResourceLocation id = ResourceLocation.tryParse(what.matter());
        return what.sign() == Sign.MATTER && !what.group() && id != null
                ? BuiltInRegistries.ITEM.getOptional(id).orElse(null) : null;
    }

    /**
     * How many items an errand speaks of. A stack is as large as the item allows, and 64 for a group.
     *
     * @param room the most that its place could hold, only asked for eighths of the room
     */
    public static int amount(Errand errand, Question question, IntSupplier room) {
        Amount amount = errand.amount(question);
        int stack = stack(errand.what());
        return Math.max(1, switch (amount.unit()) {
            case EIGHTHS_OF_A_STACK -> amount.dots() * stack / Mark.MOST_DOTS;
            case STACKS -> amount.dots() * stack;
            case EIGHTHS_OF_THE_ROOM -> (int) ((long) amount.dots() * room.getAsInt() / Mark.MOST_DOTS);
        });
    }

    static int stack(Mark what) {
        Item item = item(what);
        return item == null ? STACK : item.getDefaultMaxStackSize();
    }

    /**
     * @param store  the inventories of the network, and which places they are
     * @param values what the names of the network are worth
     */
    public ErrandReport run(Level level, ItemStore store, NetworkValues values, IntUnaryOperator afford, Consumer<ItemStack> lost) {
        if (!runs(errand)) {
            return ErrandReport.of(State.NOT_YET);
        }
        List<ItemPlace> free = places.stream().filter(place -> !store.has(level, place)).toList();
        List<IItemHandler> here = ItemPlace.open(level, free);
        if (here.isEmpty()) {
            return ErrandReport.of(free.size() < places.size() ? State.IN_STORE : State.NO_INVENTORY);
        }
        int ruled = Judgement.YES;
        if (ruled(errand)) {
            OptionalInt value = errand.answer(Question.HOW_MANY) instanceof Answer.Named named ? values.named(named.seal())
                    : OptionalInt.of(LogicPost.count(level, ((Answer.Inner) errand.answer(Question.HOW_MANY)).count(), places, store, () -> ItemStock.of(store.open(level))).number());
            if (value.isEmpty() || value.getAsInt() == 0) {
                return ErrandReport.of(value.isEmpty() ? State.NO_VALUE : State.HELD);
            }
            ruled = value.getAsInt();
        }
        int share = ruled;
        IntSupplier wanted = () -> ruled(errand) ? Math.max(1, share * stack(errand.what()) / Judgement.YES)
                : amount(errand, Question.HOW_MANY, () -> ItemPlace.room(here));
        List<IItemHandler> there = store.open(level);
        Predicate<ItemStack> what = matter(errand.what());
        int most = MOST_ITEMS;
        if (errand.kind() == Kind.MOVE) {
            most = Math.min(most, wanted.getAsInt());
        } else if (errand.kind() == Kind.STOCK) {
            int has = Carrier.count(here, what);
            int wants = wanted.getAsInt();
            if (has >= wants) {
                return new ErrandReport(State.ENOUGH, has);
            }
            most = Math.min(most, wants - has);
        }
        boolean out = errand.place() == Sign.HERE;
        Carrier.Load load = out ? Carrier.carry(there, here, what, most, afford, lost) : Carrier.carry(here, there, what, most, afford, lost);
        return load.moved() > 0 ? new ErrandReport(State.CARRIED, load.moved())
                : ErrandReport.of(!load.found() ? out ? State.NOTHING_THERE : State.NOTHING_HERE : load.fits() ? State.UNPAID : State.NO_ROOM);
    }
}
