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

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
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

    /** True for what networks can already do: carry, move, stock, count and make items. */
    public static boolean runs(Errand errand) {
        return ofItems(errand.what())
                && errand.answers().stream().allMatch(answer -> !(answer instanceof Answer.Inner inner) || runs(inner.count()));
    }

    static boolean ofItems(Mark what) {
        return what.sign() == Sign.MATTER || what.sign() == Sign.ANYTHING;
    }

    /** True when a value from elsewhere says an amount. */
    public static boolean ruled(Errand errand, Question question) {
        return errand.answer(question) instanceof Answer.Named || errand.answer(question) instanceof Answer.Inner;
    }

    /** The amount that a player may change at a board, or {@code null}. */
    public static Question amount(Errand errand) {
        return switch (errand.kind()) {
            case MOVE, STOCK -> Question.HOW_MANY;
            case MAKE -> Question.UNTIL;
            case CARRY, COUNT -> null;
        };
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

    public static int stack(Mark what) {
        Item item = item(what);
        return item == null ? STACK : item.getDefaultMaxStackSize();
    }

    /**
     * @param store  the inventories of the network, and which places they are
     * @param values  what the names of the network are worth
     * @param ordered how many more a player asked for, of what it makes
     */
    public ErrandReport run(Level level, ItemStore store, NetworkValues values, int ordered, Purse purse, Consumer<ItemStack> lost) {
        if (!runs(errand)) {
            return ErrandReport.of(State.NOT_YET);
        }
        if (errand.kind() == Kind.MAKE) {
            return make(level, store, values, ordered, purse, lost);
        }
        List<ItemPlace> free = places.stream().filter(place -> !store.has(level, place)).toList();
        List<IItemHandler> here = ItemPlace.open(level, free);
        if (here.isEmpty()) {
            return ErrandReport.of(free.size() < places.size() ? State.IN_STORE : State.NO_INVENTORY);
        }
        boolean ruled = errand.kind() != Kind.CARRY && ruled(errand, Question.HOW_MANY);
        OptionalInt value = ruled ? ruler(level, store, values, Question.HOW_MANY) : OptionalInt.of(Judgement.YES);
        if (value.isEmpty() || value.getAsInt() == 0) {
            return ErrandReport.of(value.isEmpty() ? State.NO_VALUE : State.HELD);
        }
        IntSupplier wanted = () -> ruled ? share(value.getAsInt()) : amount(errand, Question.HOW_MANY, () -> ItemPlace.room(here));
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
        Carrier.Load load = out ? Carrier.carry(there, here, what, most, purse::afford, lost) : Carrier.carry(here, there, what, most, purse::afford, lost);
        purse.spend(load.moved());
        return load.moved() > 0 ? new ErrandReport(State.CARRIED, load.moved())
                : ErrandReport.of(!load.found() ? out ? State.NOTHING_THERE : State.NOTHING_HERE : load.fits() ? State.UNPAID : State.NO_ROOM);
    }

    private ErrandReport make(Level level, ItemStore store, NetworkValues values, int ordered, Purse purse, Consumer<ItemStack> lost) {
        Item made = item(errand.what());
        if (made == null) {
            return ErrandReport.of(State.NO_RECIPE);
        }
        List<Integer> amounts = new ArrayList<>();
        for (Question question : List.of(Question.AT_ONCE, Question.UNTIL)) {
            OptionalInt value = ruler(level, store, values, question);
            if (value.isEmpty() || value.getAsInt() == 0) {
                return ErrandReport.of(value.isEmpty() ? State.NO_VALUE : State.HELD);
            }
            amounts.add(ruled(errand, question) ? share(value.getAsInt()) : amount(errand, question, () -> ItemPlace.room(store.open(level))));
        }
        Mark from = errand.answer(Question.FROM) instanceof Answer.Symbol symbol ? symbol.mark() : null;
        Amount each = errand.amount(Question.OF_EACH);
        int ofEach = from == null ? 0 : Math.max(1, each.unit() == Errand.Unit.STACKS ? each.dots() * stack(from) : each.dots() * stack(from) / Mark.MOST_DOTS);
        return new Maker(level, store, made, from, amounts.getFirst(), ofEach, amounts.getLast(), ordered, purse, lost).make(places);
    }

    /** The value that says an amount: 8 when it is written there, and nothing for a name without one. */
    private OptionalInt ruler(Level level, ItemStore store, NetworkValues values, Question question) {
        return switch (errand.answer(question)) {
            case Answer.Named named -> values.named(named.seal());
            case Answer.Inner inner -> OptionalInt.of(LogicPost.count(level, inner.count(), places, store, () -> ItemStock.of(store.open(level))).number());
            default -> OptionalInt.of(Judgement.YES);
        };
    }

    /** So many eighths of a stack. */
    private int share(int value) {
        return Math.max(1, value * stack(errand.what()) / Judgement.YES);
    }
}
