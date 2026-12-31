package com.mathmod.errand;

import com.google.common.base.Suppliers;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.DrawnFigures;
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
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;

import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * One errand in the world.
 *
 * @param pos    the Anchor or the sheet that says it
 * @param index  which of the errands of its drawing it is
 * @param places what it means by "here"
 * @param sheet  true for one on a sheet, which costs more than chalk
 */
public record ErrandPost(BlockPos pos, int index, Errand errand, List<ItemPlace> places, boolean sheet) {
    /** The most that one errand carries in one beat. */
    public static final int MOST_ITEMS = 64;
    private static final int STACK = 64;
    /** How long one dot of heat keeps a furnace hot. */
    private static final int TICKS_PER_DOT = 200;
    /** Redstone stays this long after the last beat that said it, so it does not blink between two. */
    public static final int SIGNAL_TICKS = 50;

    public PostId id() {
        return new PostId(pos, index);
    }

    /** True when a value from elsewhere says an amount. */
    public static boolean ruled(Errand errand, Question question) {
        return errand.answer(question) instanceof Answer.Named || errand.answer(question) instanceof Answer.Inner;
    }

    /** The symbol whose dots a player may change at a board: how many, or how fast for a line, which has no amount. */
    public static Optional<Mark> dial(Errand errand) {
        Answer answer = switch (errand.kind()) {
            case MOVE, STOCK -> errand.answer(Question.HOW_MANY);
            case MAKE -> errand.answer(Question.UNTIL);
            case CARRY -> errand.pace();
            case COUNT, PART -> new Answer.Usual();
        };
        return answer instanceof Answer.Symbol symbol ? Optional.of(symbol.mark()) : Optional.empty();
    }

    /** What the dots of a {@link #dial} say now. Without any they stand for the usual amount. */
    public static int dots(Mark dial) {
        return dial.dots() == 0 ? Errand.USUAL_DOTS : dial.dots();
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

    /** The liquids that a symbol names. What is no liquid has only one kind, which is always right. */
    static Predicate<FluidStack> fluid(Mark what) {
        ResourceLocation id = ResourceLocation.tryParse(what.matter());
        return what.matter().isEmpty() ? stack -> true
                : stack -> !stack.isEmpty() && BuiltInRegistries.FLUID.getKey(stack.getFluid()).equals(id);
    }

    /** The one item that a symbol names, or {@code null}. */
    private static Item item(Mark what) {
        ResourceLocation id = ResourceLocation.tryParse(what.matter());
        return what.sign() == Sign.MATTER && !what.group() && id != null
                ? BuiltInRegistries.ITEM.getOptional(id).orElse(null) : null;
    }

    /**
     * How many items an errand speaks of, or how much of a {@link Substance}. A stack is as large as the item allows, and 64
     * for a group.
     *
     * @param room the most that its place could hold, only asked for eighths of the room
     */
    public static int amount(Errand errand, Question question, LongSupplier room) {
        Amount amount = errand.amount(question);
        int stack = stack(errand.what());
        return Math.max(1, switch (amount.unit()) {
            case EIGHTHS_OF_A_STACK -> amount.dots() * stack / Mark.MOST_DOTS;
            case STACKS -> amount.dots() * stack;
            case EIGHTHS_OF_THE_ROOM -> (int) Math.min(Integer.MAX_VALUE, amount.dots() * room.getAsLong() / Mark.MOST_DOTS);
        });
    }

    public static int stack(Mark what) {
        Substance substance = Substance.of(what);
        if (substance != null) {
            return substance.stack();
        }
        Item item = item(what);
        return item == null ? STACK : item.getDefaultMaxStackSize();
    }

    /** The most that a figure carries of this at one time. */
    static int most(Mark what) {
        Substance substance = Substance.of(what);
        return substance == null ? MOST_ITEMS : substance.stack();
    }

    /** Beats from one time to the next. */
    public int period() {
        return errand.kind() == Kind.PART ? Ranges.DISC_SECONDS.count() : errand.period();
    }

    /** What each item costs here. Haste and sheets make it more. */
    public int price() {
        return (errand.times() > 1 ? Prices.HASTE_TIMES.count() : 1) * (sheet ? Prices.SHEET_TIMES.count() : 1);
    }

    /** How much order a square adds. @param value what a corner says that something else rules */
    static int orderKept(Errand errand, int value) {
        return ruled(errand, Question.HOW_MANY) ? value : errand.answer(Question.HOW_MANY) instanceof Answer.Usual ? Ranges.ORDER_KEPT.count() : errand.amount(Question.HOW_MANY).dots();
    }

    /** Remainder for a minute of so much order. The second dot is harder than the first one. */
    static int orderPrice(int dots) {
        return Prices.ORDER_KEPT.count() * dots * dots;
    }

    /** How far its circle goes, or a few blocks without one. */
    private double reach(ServerLevel level) {
        double until = level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor
                ? DrawnFigures.circles(anchor.said(), Spot.CENTER).stream().mapToDouble(Stroke.Circle::radius).max().orElse(0.0D) : 0.0D;
        return until == 0.0D ? BlockPlaces.USUAL_REACH : until;
    }

    /** A sheet works for as long as redstone reaches it. An Anchor counts the beats that its last call left. */
    private boolean called(ServerLevel level) {
        return sheet ? level.hasNeighborSignal(pos) : level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor && anchor.answersCall(index);
    }

    /**
     * Everything that it does on one beat.
     *
     * @param store   the inventories of the network, and which places they are
     * @param values  what the names of the network are worth
     * @param ordered how many more a player asked for, of what it makes
     */
    public ErrandReport run(ServerLevel level, ItemStore store, NetworkValues values, int ordered, Purse purse, Consumer<ItemStack> lost) {
        if (errand.waits() && !called(level)) {
            return ErrandReport.of(State.UNCALLED);
        }
        int pace = Judgement.YES;
        if (errand.pace() instanceof Answer.Named named) {
            OptionalInt value = values.named(named.seal());
            if (value.isEmpty() || value.getAsInt() == 0 && !errand.writes()) {
                return ErrandReport.of(value.isEmpty() ? silence(values, errand.pace()) : State.HELD);
            }
            pace = value.getAsInt();
        }
        if (errand.kind() == Kind.PART) {
            return new Refiner(level, store, purse, lost, sheet ? Prices.SHEET_TIMES.count() : 1).part(errand);
        }
        if (errand.shines()) {
            return Beam.run(level, pos, errand, sheet, store);
        }
        if (errand.keepsOrder()) {
            OptionalInt value = ruler(level, store, values, Question.HOW_MANY);
            if (value.isEmpty() || value.getAsInt() == 0) {
                return ErrandReport.of(value.isEmpty() ? silence(values, errand.answer(Question.HOW_MANY)) : State.HELD);
            }
            int dots = orderKept(errand, value.getAsInt());
            int minute = orderPrice(dots) * (sheet ? Prices.SHEET_TIMES.count() : 1);
            return Orders.keep(level, pos, dots, reach(level), minute, purse) ? new ErrandReport(State.ORDERED, dots) : new ErrandReport(State.NO_REMAINDER, minute);
        }
        if (errand.heats()) {
            OptionalInt value = ruler(level, store, values, Question.HOW_MANY);
            if (value.isEmpty() || value.getAsInt() == 0) {
                return ErrandReport.of(value.isEmpty() ? silence(values, errand.answer(Question.HOW_MANY)) : State.HELD);
            }
            // A dot is as much as cooks one thing, so eight are a piece of coal.
            int ticks = errand.answer(Question.HOW_MANY) instanceof Answer.Usual ? 0
                    : (ruled(errand, Question.HOW_MANY) ? value.getAsInt() : errand.amount(Question.HOW_MANY).dots()) * TICKS_PER_DOT;
            return Heater.heat(level, pos, places, store, ticks);
        }
        if (errand.burns()) {
            return burn(level, store, values, pace, purse, lost);
        }
        if (errand.writes()) {
            return write(level, store, values, pace);
        }
        if (errand.gathers()) {
            return gather(level, store, values, purse, lost);
        }
        if (errand.kind() == Kind.STOCK && errand.block().isPresent() && !places.isEmpty()) {
            return stockEach(level, store, values, pace, purse, lost);
        }
        ErrandReport all = null;
        for (int time = 0; time < errand.times(); time++) {
            ErrandReport one = once(level, store, values, ordered - (all == null ? 0 : all.number()), pace, purse, lost);
            if (one.state() != State.CARRIED && one.state() != State.MADE) {
                return all == null ? one : all;
            }
            all = all == null ? one : new ErrandReport(one.state(), all.number() + one.number());
        }
        return all;
    }

    /**
     * Where an errand works.
     *
     * @param here  the blocks that it is about, the first that matters first
     * @param comes what these blocks get from the network
     * @param goes  what the network gets from them
     */
    public record Route(List<BlockPos> here, List<Mark> comes, List<Mark> goes) {
    }

    /** The blocks that {@link #run} would work with now, and what would go between them and the network. */
    public Route route(Level level, ItemStore store) {
        List<ItemPlace> near = places.stream().filter(place -> level.isLoaded(place.pos())).toList();
        if (errand.writes()) {
            return new Route(errand.what().sign() == Sign.WORKING ? near.stream().map(ItemPlace::pos).filter(place -> BlockWork.obeys(level, place)).toList()
                    : List.of(), List.of(), List.of());
        }
        if (errand.kind() == Kind.PART) {
            return new Route(List.of(pos), List.of(errand.what()), Refiner.results(level, store, errand.what()));
        }
        if (errand.shines() || errand.heats()) {
            Mark spark = new Mark(Spot.CENTER, Sign.SPARK, 0);
            return new Route(errand.shines() ? List.of(pos) : near.stream().map(ItemPlace::pos)
                    .filter(place -> level.getBlockState(place).getBlock() instanceof AbstractFurnaceBlock).toList(), List.of(spark), List.of());
        }
        if (errand.keepsOrder()) {
            return new Route(List.of(pos), List.of(), List.of());
        }
        if (errand.condenses()) {
            return new Route(List.of(pos), errand.from().stream().toList(), List.of(errand.what()));
        }
        if (errand.burns()) {
            return new Route(List.of(pos), errand.from().map(from -> errand.drops() ? new Mark(from.spot(), Sign.MATTER, 0, from.matter()) : from).stream().toList(), List.of(errand.what()));
        }
        if (errand.kind() == Kind.MAKE) {
            Item made = item(errand.what());
            Mark from = errand.answer(Question.FROM) instanceof Answer.Symbol symbol ? symbol.mark() : null;
            return made == null ? new Route(List.of(), List.of(), List.of()) : Maker.route(level, store, errand.what(), made, from, near);
        }
        if (errand.gathers()) {
            return new Route(List.of(pos), List.of(), List.of(errand.what()));
        }
        Substance substance = Substance.of(errand.what());
        List<BlockPos> here = near.stream().filter(place -> !store.has(level, place) && !(substance == null ? place.open(level)
                : ItemPlace.vessels(level, List.of(place), substance)).isEmpty()).map(ItemPlace::pos).toList();
        List<Mark> what = List.of(errand.what());
        return errand.place() == Sign.HERE ? new Route(here, what, List.of()) : new Route(here, List.of(), what);
    }

    /** What lies in its circle goes to the network. */
    private ErrandReport gather(ServerLevel level, ItemStore store, NetworkValues values, Purse purse, Consumer<ItemStack> lost) {
        OptionalInt value = ruler(level, store, values, Question.HOW_MANY);
        if (value.isEmpty() || value.getAsInt() == 0) {
            return ErrandReport.of(value.isEmpty() ? silence(values, errand.answer(Question.HOW_MANY)) : State.HELD);
        }
        LooseItems loose = LooseItems.around(level, pos, matter(errand.what()), values.senses());
        int wanted = ruled(errand, Question.HOW_MANY) ? share(value.getAsInt()) : amount(errand, Question.HOW_MANY, () -> loose.room());
        Carrier.Load load = Carrier.carry(List.of(loose), store.open(level), matter(errand.what()), Math.min(MOST_ITEMS, wanted), purse::afford, lost);
        purse.spend(load.moved());
        loose.tell(level);
        return load.moved() > 0 ? new ErrandReport(State.CARRIED, load.moved())
                : ErrandReport.of(load.found() ? load.fits() ? State.UNPAID : State.NO_ROOM : loose.kept() ? State.NOT_SIGNED : State.NOTHING_LOOSE);
    }

    /** Redstone, or what a block does. It costs nothing, because nothing is carried. */
    private ErrandReport write(ServerLevel level, ItemStore store, NetworkValues values, int pace) {
        OptionalInt said = errand.kind() == Kind.CARRY ? OptionalInt.of(Judgement.YES)
                : ruled(errand, Question.HOW_MANY) ? ruler(level, store, values, Question.HOW_MANY)
                : OptionalInt.of(errand.amount(Question.HOW_MANY).dots());
        if (said.isEmpty()) {
            return ErrandReport.of(silence(values, errand.answer(Question.HOW_MANY)));
        }
        int value = Math.min(pace, said.getAsInt());
        if (errand.what().sign() == Sign.WORKING) {
            List<BlockPos> obey = places.stream().map(ItemPlace::pos).filter(near -> level.isLoaded(near) && BlockWork.obeys(level, near)).toList();
            obey.forEach(near -> BlockWork.change(level, near, value));
            return obey.isEmpty() ? ErrandReport.of(State.NO_STATE) : new ErrandReport(State.VALUE, value);
        }
        if (level.getBlockEntity(pos) instanceof RedstoneSpeaker speaker) {
            speaker.speak(level, BlockWork.power(value), SIGNAL_TICKS * errand.period());
        }
        return new ErrandReport(State.VALUE, value);
    }

    /** Blocks that have a name are filled one by one, so that each has its own number, until this beat carried enough. */
    private ErrandReport stockEach(ServerLevel level, ItemStore store, NetworkValues values, int pace, Purse purse, Consumer<ItemStack> lost) {
        int left = most(errand.what()) * errand.times();
        int moved = 0;
        ErrandReport worst = null;
        for (ItemPlace place : places) {
            ErrandReport one = new ErrandPost(pos, index, errand, List.of(place), sheet).once(level, store, values, 0, pace, purse, lost);
            if (one.state() == State.CARRIED) {
                moved += one.number();
                if (moved >= left) {
                    break;
                }
            } else if (worst == null || one.state().mood().compareTo(worst.state().mood()) > 0) {
                worst = one;
            }
        }
        return moved > 0 ? new ErrandReport(State.CARRIED, moved) : worst;
    }

    /** @param pace how many eighths of the usual flow, at least 1 */
    private ErrandReport once(ServerLevel level, ItemStore store, NetworkValues values, int ordered, int pace, Purse purse, Consumer<ItemStack> lost) {
        if (errand.kind() == Kind.MAKE) {
            return make(level, store, values, ordered, pace, purse, lost);
        }
        Substance substance = Substance.of(errand.what());
        List<ItemPlace> free = places.stream().filter(place -> !store.has(level, place)).toList();
        List<IItemHandler> here = substance == null ? ItemPlace.open(level, free) : List.of();
        List<Vessel> vessels = substance == null ? List.of() : ItemPlace.vessels(level, free, substance);
        if (here.isEmpty() && vessels.isEmpty()) {
            return ErrandReport.of(free.size() < places.size() ? State.IN_STORE : State.NO_INVENTORY);
        }
        boolean ruled = errand.kind() != Kind.CARRY && ruled(errand, Question.HOW_MANY);
        OptionalInt value = ruled ? ruler(level, store, values, Question.HOW_MANY) : OptionalInt.of(Judgement.YES);
        if (value.isEmpty() || value.getAsInt() == 0) {
            return ErrandReport.of(value.isEmpty() ? silence(values, errand.answer(Question.HOW_MANY)) : State.HELD);
        }
        IntSupplier wanted = () -> ruled ? share(value.getAsInt())
                : amount(errand, Question.HOW_MANY, () -> substance == null ? ItemPlace.room(here) : Pourer.room(vessels));
        int most = most(errand.what());
        if (errand.kind() == Kind.MOVE) {
            most = Math.min(most, wanted.getAsInt());
        } else if (errand.kind() == Kind.STOCK) {
            int has = substance == null ? Carrier.count(here, matter(errand.what()))
                    : (int) Math.min(Integer.MAX_VALUE, Pourer.count(vessels, fluid(errand.what())));
            int wants = wanted.getAsInt();
            if (has >= wants) {
                return new ErrandReport(State.ENOUGH, has);
            }
            most = Math.min(most, wants - has);
        }
        if (pace < Judgement.YES) {
            // A slower flow, and not a smaller stock.
            most = Math.max(1, Math.min(most, share(most(errand.what()), pace)));
        }
        boolean out = errand.place() == Sign.HERE;
        Carrier.Load load;
        if (substance == null) {
            List<IItemHandler> there = store.open(level);
            load = Carrier.carry(out ? there : here, out ? here : there, matter(errand.what()), most, purse::afford, lost);
            purse.spend(load.moved());
        } else {
            List<Vessel> there = store.vessels(level, substance);
            int each = substance.perItem();
            load = Pourer.carry(out ? there : vessels, out ? vessels : there, fluid(errand.what()), most,
                    amount -> (int) Math.min(amount, (long) purse.afford(Math.ceilDiv(amount, each)) * each));
            purse.spend(Math.ceilDiv(load.moved(), each));
        }
        return load.moved() > 0 ? new ErrandReport(State.CARRIED, load.moved())
                : ErrandReport.of(!load.found() ? out ? State.NOTHING_THERE : State.NOTHING_HERE : load.fits() ? State.UNPAID : State.NO_ROOM);
    }

    /** An engine. Haste makes it burn more for the same energy, as it makes everything else cost more. */
    private ErrandReport burn(Level level, ItemStore store, NetworkValues values, int pace, Purse purse, Consumer<ItemStack> lost) {
        List<Long> amounts = new ArrayList<>();
        for (Question question : List.of(Question.AT_ONCE, Question.UNTIL)) {
            OptionalInt value = ruler(level, store, values, question);
            if (value.isEmpty() || value.getAsInt() == 0) {
                return ErrandReport.of(value.isEmpty() ? silence(values, errand.answer(question)) : State.HELD);
            }
            long room = Pourer.room(store.vessels(level, Substance.SPARK));
            long all = question == Question.AT_ONCE ? Ranges.ENGINE_PACE.count() : room;
            amounts.add(ruled(errand, question) ? Math.max(1L, all * value.getAsInt() / Judgement.YES)
                    : errand.answer(question) instanceof Answer.Usual ? all : question == Question.AT_ONCE ? Math.min(all, amount(errand, question, () -> room)) : amount(errand, question, () -> room));
        }
        int most = (int) Math.clamp(amounts.getFirst() * pace / Judgement.YES * errand.times(), 1L, Integer.MAX_VALUE);
        return HeatEngine.run(level, pos, store, errand, most, amounts.getLast(), errand.times() > 1 ? Prices.HASTE_TIMES.count() : 1, purse, lost);
    }

    private ErrandReport make(Level level, ItemStore store, NetworkValues values, int ordered, int pace, Purse purse, Consumer<ItemStack> lost) {
        Item made = item(errand.what());
        if (made == null) {
            return ErrandReport.of(State.NO_RECIPE);
        }
        List<Integer> amounts = new ArrayList<>();
        for (Question question : List.of(Question.AT_ONCE, Question.UNTIL)) {
            OptionalInt value = ruler(level, store, values, question);
            if (value.isEmpty() || value.getAsInt() == 0) {
                return ErrandReport.of(value.isEmpty() ? silence(values, errand.answer(question)) : State.HELD);
            }
            amounts.add(ruled(errand, question) ? share(value.getAsInt()) : amount(errand, question, () -> ItemPlace.room(store.open(level))));
        }
        if (errand.condenses()) {
            int most = (int) Math.clamp((long) Ranges.ENGINE_PACE.count() * pace / Judgement.YES * errand.times(), 1L, Integer.MAX_VALUE);
            return level instanceof ServerLevel server ? MatterEngine.make(server, pos, store, made, most, amounts.getLast(), errand.times() > 1 ? Prices.HASTE_TIMES.count() : 1, purse)
                    : ErrandReport.of(State.WAITS);
        }
        Mark from = errand.answer(Question.FROM) instanceof Answer.Symbol symbol ? symbol.mark() : null;
        Amount each = errand.amount(Question.OF_EACH);
        int ofEach = from == null ? 0 : Math.max(1, each.unit() == Errand.Unit.STACKS ? each.dots() * stack(from) : each.dots() * stack(from) / Mark.MOST_DOTS);
        return new Maker(level, store, made, from, Math.max(1, share(amounts.getFirst(), pace)), ofEach, amounts.getLast(), ordered, purse, lost).make(places);
    }

    /** Why a name has no value: its list has nothing on it, or nobody says it. */
    private static State silence(NetworkValues values, Answer answer) {
        return answer instanceof Answer.Named named && values.nothing(named.seal()) ? State.NOTHING : State.NO_VALUE;
    }

    /** The value that says an amount: 8 when it is written there, and nothing for a name without one. */
    private OptionalInt ruler(Level level, ItemStore store, NetworkValues values, Question question) {
        return switch (errand.answer(question)) {
            case Answer.Named named -> values.named(named.seal());
            case Answer.Inner inner -> OptionalInt.of(LogicPost.count(level, inner.count(), pos, places, store, Suppliers.memoize(() -> ItemStock.of(store.open(level))), values.senses()).number());
            default -> OptionalInt.of(Judgement.YES);
        };
    }

    /** So many eighths of a stack. */
    private int share(int value) {
        return Math.max(1, share(stack(errand.what()), value));
    }

    private static int share(int amount, int value) {
        return (int) ((long) amount * value / Judgement.YES);
    }
}
