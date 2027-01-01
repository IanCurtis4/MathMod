package com.mathmod.drawing;

import com.mathmod.drawing.ChalkFunction.Ask;
import com.mathmod.drawing.ChalkFunction.Choice;
import com.mathmod.drawing.ChalkFunction.Slot;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.CircleReading.Notice;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.Lessons;
import com.mathmod.tables.Prices;
import com.mathmod.tables.PropertyTable;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every function that the window can build has a drawing, and the reader gets the same function back from it. */
class ChalkFunctionTest {
    private static final Answer USUAL = new Answer.Usual();
    /** Every number of dots has the same place on the floor, so the longest lists only try the ends. */
    private static final List<Integer> ENDS = List.of(1, 8);

    private static Answer symbol(Sign sign, int dots) {
        return new Answer.Symbol(sign, dots);
    }

    private static Answer symbol(Sign sign) {
        return symbol(sign, 0);
    }

    private static ChalkFunction function(Phrase... phrases) {
        return new ChalkFunction(List.of(phrases), List.of(), 0.0D, 0.0D, Optional.empty());
    }

    private static Phrase phrase(Kind kind, Sign becomes, Answer... answers) {
        return new Phrase(kind, Spot.CENTER, List.of(answers), becomes);
    }

    private static List<Answer> dotted(List<Integer> dots, Sign... signs) {
        List<Answer> answers = new ArrayList<>();
        for (Sign sign : signs) {
            dots.forEach(many -> answers.add(symbol(sign, many)));
        }
        return answers;
    }

    private static List<Answer> with(List<Answer> answers, Answer... more) {
        List<Answer> all = new ArrayList<>(answers);
        all.addAll(Arrays.asList(more));
        return all;
    }

    /** The measures that stand on a corner, or around the Anchor when they become something. */
    private static List<Phrase> measures(Sign becomes) {
        List<Phrase> all = new ArrayList<>();
        for (Sign what : List.of(Sign.CREATURES, Sign.FOES, Sign.ORE)) {
            for (Answer measure : List.of(USUAL, symbol(Sign.COUNT), symbol(Sign.SPEED), symbol(Sign.PLACE))) {
                for (Answer together : List.of(USUAL, symbol(Sign.JOIN), symbol(Sign.SPLIT))) {
                    for (Answer many : with(dotted(ENDS, Sign.COUNT, Sign.AMOUNT), USUAL)) {
                        for (Answer times : with(dotted(ENDS, Sign.AMOUNT), USUAL)) {
                            all.add(phrase(Kind.MEASURE, becomes, symbol(what), measure, together, many, times));
                        }
                    }
                }
            }
        }
        return all;
    }

    private static boolean measures(Phrase phrase) {
        Sign measure = phrase.measure();
        return !(measure == Sign.SPEED && phrase.who() == Sign.ORE) && !(measure == Sign.PLACE && phrase.together() == Sign.JOIN)
                && !(measure == Sign.COUNT && phrase.together() == Sign.SPLIT) && (phrase.becomes() != Sign.FLAG || measure == Sign.PLACE)
                && (phrase.becomes() != Sign.NOTE || measure == Sign.COUNT) && (phrase.becomes() != null || measure != Sign.PLACE)
                && (phrase.becomes() != Sign.FLAG && phrase.becomes() != Sign.NOTE || phrase.answer(Question.TIMES) instanceof Answer.Usual);
    }

    /** Each function of one phrase, whether the reader takes it or not. */
    private static List<Phrase> phrases() {
        List<Phrase> all = new ArrayList<>();
        List<Integer> dots = List.of(1, 2, 3, 4, 5, 6, 7, 8);
        List<Answer> gathered = new ArrayList<>();
        for (int from = 0; from <= 4; from++) {
            for (int to = 0; to <= 4; to++) {
                for (int many : List.of(0, 1, 8)) {
                    gathered.add(new Answer.Gathered(many, from, to));
                }
            }
        }
        for (Sign who : List.of(Sign.SELF, Sign.FLAG, Sign.SEALED)) {
            for (Answer far : with(dotted(dots, Sign.GAZE), symbol(Sign.GAZE))) {
                all.add(phrase(Kind.CARRY, null, symbol(who), far));
            }
        }
        gathered.forEach(hours -> all.add(phrase(Kind.CARRY, null, symbol(Sign.SELF), hours)));
        List<Answer> much = with(dotted(dots, Sign.IMPULSE, Sign.AMOUNT), USUAL, symbol(Sign.IMPULSE));
        much.addAll(gathered);
        measures((Sign) null).forEach(measure -> much.add(new Answer.Inner(measure)));
        for (Sign who : List.of(Sign.SELF, Sign.CREATURES, Sign.FOES)) {
            for (Answer where : List.of(USUAL, symbol(Sign.UP), symbol(Sign.GAZE, 0), symbol(Sign.GAZE, 4), symbol(Sign.AHEAD), symbol(Sign.STEP), new Answer.Symbol(Sign.TOWARD, 0, "casa"))) {
                much.forEach(how -> all.add(phrase(Kind.PUSH, null, symbol(who), where, how)));
            }
            for (Sign state : Sign.values()) {
                for (Answer.Symbol given : state == Sign.PROPERTY ? PropertyTable.all().stream().map(property -> new Answer.Symbol(state, 0, property.id())).toList()
                        : state.group() == Sign.Group.STATE ? List.of(new Answer.Symbol(state, 0)) : List.<Answer.Symbol>of()) {
                    for (Answer level : with(dotted(dots, Sign.AMOUNT, Sign.IMPULSE), USUAL)) {
                        for (Answer time : with(dotted(dots, Sign.AMOUNT, Sign.TIME), USUAL)) {
                            all.add(phrase(Kind.KEEP, null, symbol(who), given, level, time));
                        }
                    }
                }
            }
        }
        for (Sign becomes : List.of(Sign.SIGNAL, Sign.FLAG, Sign.NOTE)) {
            all.addAll(measures(becomes));
        }
        for (String block : List.of("minecraft:barrel", "#c:chests", "")) {
            for (Sign state : List.of(Sign.SEALED, Sign.SWIFTNESS)) {
                for (Answer more : List.of(USUAL, symbol(Sign.AMOUNT, 4))) {
                    all.add(phrase(Kind.KEEP, null, new Answer.Symbol(Sign.BLOCK, 0, block), symbol(state), more, USUAL));
                    all.add(phrase(Kind.KEEP, null, new Answer.Symbol(Sign.BLOCK, 0, block), symbol(state), USUAL, more));
                }
            }
        }
        return all;
    }

    /** What the reader refuses in one phrase, told again without a drawing. */
    private static boolean allowed(Phrase phrase) {
        return switch (phrase.kind()) {
            case CARRY -> !(phrase.answer(Question.HOW_FAR) instanceof Answer.Gathered hours) || hours.from() >= 1 && hours.to() <= 3 && hours.from() < hours.to();
            case PUSH -> switch (phrase.answer(Question.HOW_MUCH)) {
                case Answer.Gathered wave -> wave.from() < wave.to();
                case Answer.Inner inner -> measures(inner.phrase());
                default -> true;
            };
            case KEEP -> phrase.who() == Sign.BLOCK || phrase.state() == Sign.SEALED ? phrase.who() == Sign.BLOCK && phrase.state() == Sign.SEALED && !phrase.whoMark().matter().isEmpty()
                    && phrase.answer(Question.LEVEL) instanceof Answer.Usual && phrase.answer(Question.HOW_LONG) instanceof Answer.Usual : phrase.given().known() && !(phrase.given().harms() && phrase.who() == Sign.SELF) && !(phrase.state().needsSelf() && phrase.who() != Sign.SELF)
                    && (phrase.given().hasLevel() || phrase.answer(Question.LEVEL) instanceof Answer.Usual)
                    && (phrase.given().lasts() || phrase.answer(Question.HOW_LONG) instanceof Answer.Usual);
            case MEASURE -> measures(phrase);
        };
    }

    @Test
    void everyPhraseIsReadBackFromItsDrawing() {
        int read = 0;
        for (Phrase phrase : phrases()) {
            ChalkFunction function = new ChalkFunction(List.of(phrase), steps(phrase) ? List.of(new Frame(6, 1)) : List.of(),
                    0.0D, 0.0D, phrase.becomes() == Sign.NOTE ? Optional.of(new Notice(0)) : Optional.empty());
            assertEquals(allowed(phrase), function.fits(), () -> "" + function);
            read += function.fits() ? 1 : 0;
        }
        assertTrue(read > 5_000, "functions: " + read);
    }

    /** One of each form that a phrase has on the floor. */
    private static List<Phrase> forms() {
        Phrase count = phrase(Kind.MEASURE, null, symbol(Sign.FOES), symbol(Sign.COUNT), symbol(Sign.JOIN), symbol(Sign.COUNT, 8), symbol(Sign.AMOUNT, 2));
        return List.of(phrase(Kind.CARRY, null, symbol(Sign.SELF), symbol(Sign.GAZE, 8)),
                phrase(Kind.CARRY, null, symbol(Sign.SELF), new Answer.Gathered(8, 1, 3)),
                phrase(Kind.CARRY, null, symbol(Sign.SEALED), symbol(Sign.GAZE, 8)),
                phrase(Kind.PUSH, null, symbol(Sign.CREATURES), symbol(Sign.STEP), symbol(Sign.IMPULSE, 7)),
                phrase(Kind.PUSH, null, symbol(Sign.FOES), symbol(Sign.AHEAD), new Answer.Gathered(8, 0, 4)),
                phrase(Kind.PUSH, null, symbol(Sign.FOES), symbol(Sign.GAZE, 0), new Answer.Inner(count)),
                phrase(Kind.KEEP, null, symbol(Sign.SELF), symbol(Sign.SWIFTNESS), symbol(Sign.AMOUNT, 4), symbol(Sign.TIME, 4)),
                phrase(Kind.KEEP, null, new Answer.Symbol(Sign.BLOCK, 0, "minecraft:barrel"), symbol(Sign.SEALED), USUAL, USUAL),
                phrase(Kind.MEASURE, Sign.SIGNAL, symbol(Sign.CREATURES), symbol(Sign.COUNT), USUAL, symbol(Sign.COUNT, 8), symbol(Sign.AMOUNT, 2)),
                phrase(Kind.MEASURE, Sign.FLAG, symbol(Sign.ORE), symbol(Sign.PLACE), symbol(Sign.SPLIT), symbol(Sign.COUNT, 8), USUAL),
                phrase(Kind.MEASURE, Sign.NOTE, symbol(Sign.FOES), symbol(Sign.COUNT), symbol(Sign.JOIN), symbol(Sign.COUNT, 8), USUAL));
    }

    private static boolean steps(Phrase phrase) {
        return phrase.kind() == Kind.PUSH && phrase.where() == Sign.STEP;
    }

    private static List<List<Frame>> frames(Phrase phrase) {
        List<List<Frame>> frames = new ArrayList<>();
        if (!steps(phrase)) {
            frames.add(List.of());
        }
        if (phrase.kind() == Kind.PUSH) {
            Shape.ALL.forEach(shape -> frames.add(List.of(new Frame(shape.corners(), shape.step()))));
        }
        return frames;
    }

    @Test
    void everyCircleFrameAndNoticeIsReadBackWithEveryForm() {
        for (Phrase phrase : forms()) {
            for (List<Frame> frames : frames(phrase)) {
                for (int until = 0; until <= ChalkDrawing.UNITS; until++) {
                    for (int from = 0; from < Math.max(1, until); from++) {
                        for (int delay = phrase.becomes() == Sign.NOTE ? 0 : -1; delay <= (phrase.becomes() == null || phrase.becomes() == Sign.NOTE ? 8 : -1); delay += delay == 1 ? 7 : 1) {
                            ChalkFunction function = new ChalkFunction(List.of(phrase), frames, until, from, delay < 0 ? Optional.empty() : Optional.of(new Notice(delay)));
                            // A star around a symbol in the middle is its name, as in a network, and turns nothing.
                            boolean named = delay >= 0 && frames.stream().anyMatch(frame -> frame.step() > 1);
                            assertEquals(!named, function.fits(), () -> function + "\n" + CircleReading.of(function.drawing()));
                        }
                    }
                }
            }
        }
    }

    @Test
    void symbolsStandClearOfEachOtherAndOnPlacesWhereAHandCanPutThem() {
        for (Phrase phrase : forms()) {
            for (List<Frame> frames : frames(phrase)) {
                for (int until = 0; until <= ChalkDrawing.UNITS; until++) {
                    ChalkFunction function = new ChalkFunction(List.of(phrase), frames, until, 0.0D, phrase.becomes() == Sign.NOTE ? Optional.of(new Notice(4)) : Optional.empty());
                    ChalkDrawing drawing = function.drawing();
                    assertTrue(drawing.strokes().size() + 8 <= ChalkDrawing.MAX_STROKES, "room for more: " + function);
                    for (Mark mark : drawing.marks()) {
                        assertTrue(drawing.markSpots().stream().anyMatch(mark.spot()::same), () -> mark + " of " + function);
                        for (Mark other : drawing.marks()) {
                            boolean turns = mark.sign().group() == Sign.Group.TURN || other.sign().group() == Sign.Group.TURN;
                            assertTrue(mark == other || mark.spot().distanceTo(other.spot()) >= (turns ? 1.2D : 1.99D), () -> mark + " and " + other + " of " + function);
                        }
                    }
                }
            }
        }
    }

    /** As a player who tries every choice of every slot. */
    @Test
    void everyChoiceOfTheWindowIsReadBack() {
        Set<ChalkFunction> seen = new LinkedHashSet<>(List.of(ChalkFunction.FIRST));
        Deque<ChalkFunction> left = new ArrayDeque<>(seen);
        Set<String> offered = new LinkedHashSet<>();
        while (!left.isEmpty() && seen.size() < 1_200) {
            ChalkFunction function = left.poll();
            for (Slot slot : function.slots()) {
                List<Choice> choices = function.choices(slot, List.of("casa", "mina"));
                assertEquals(slot.ask() == Ask.MORE ? 0 : 1, choices.stream().filter(Choice::chosen).count(), () -> slot + " of " + function + ": " + choices);
                for (Choice choice : choices) {
                    assertTrue(choice.then().fits(), () -> choice + " of " + function);
                    assertTrue(!choice.chosen() || choice.then().equals(function), () -> choice + " changes " + function);
                    offered.add(slot.ask() + " " + slot.question() + " " + choice.sign() + " " + choice.kind() + " " + choice.none());
                    if (slot.ask() != Ask.UNTIL && slot.ask() != Ask.FROM && slot.ask() != Ask.FRAME && slot.ask() != Ask.CHANCE && slot.ask() != Ask.CHOICE
                            // The readings are all alike, so one of them is enough to go on from.
                            && (choice.sign() == null || !choice.sign().ofPlace() && !choice.sign().ofShape() && choice.sign() != Sign.SUM || choice.sign() == Sign.HEAT) && seen.add(choice.then())) {
                        left.add(choice.then());
                    }
                }
                for (Choice amount : function.amounts(slot)) {
                    assertTrue(amount.then().fits(), () -> amount + " of " + function);
                }
            }
        }
        for (Kind kind : Kind.values()) {
            assertTrue(offered.contains("VERB null null " + kind + " false"), kind + " is offered");
            for (Question question : kind.questions()) {
                assertTrue(offered.stream().anyMatch(any -> any.startsWith("CORNER " + question + " ")), question + " is asked");
            }
        }
        for (Sign sign : Sign.values()) {
            boolean circle = !sign.ofNetwork() && sign != Sign.ROLL && sign != Sign.CHAMBER || sign == Sign.NOTE || sign == Sign.BLOCK || sign == Sign.SUM || sign.ofPlace();
            if (sign == Sign.CIPHER || sign.group() == Sign.Group.PART) {
                // Only the nodes of a piece take a part. A Cipher is not here either, because it needs a player who knows one.
                continue;
            }
            if (sign == Sign.REBOUND) {
                // It belongs to a stroke, and no function asks for it.
                continue;
            }
            if (sign == Sign.REFINE) {
                // It comes with the chord and with the sum.
                continue;
            }
            assertEquals(circle, offered.stream().anyMatch(any -> any.contains(" " + sign + " ")), sign + " can be chosen");
        }
    }

    /** The window goes from any square to the seal and back, because one of the two symbols alone says nothing. */
    @Test
    void theSealAndItsBlockAreChosenTogether() {
        ChalkFunction swift = ChalkFunction.FIRST.choices(new Slot(Ask.VERB, 0, false, null)).stream().filter(choice -> choice.kind() == Kind.KEEP).findFirst().orElseThrow().then();
        Slot state = new Slot(Ask.CORNER, 0, false, Question.STATE);
        List<String> blocks = List.of("minecraft:barrel", "#c:chests");
        ChalkFunction seals = swift.choices(state, List.of(), List.of(), blocks).stream().filter(choice -> choice.sign() == Sign.SEALED).findFirst().orElseThrow().then();
        assertTrue(seals.phrases().getFirst().sealsBlocks() && seals.phrases().getFirst().whoMark().matter().equals("minecraft:barrel"), "" + seals);
        Slot who = seals.slots().stream().filter(slot -> slot.question() == Question.WHO).findFirst().orElseThrow();
        List<Choice> known = seals.choices(who, List.of(), List.of(), blocks);
        assertEquals(blocks, known.stream().map(Choice::matter).toList(), "only blocks are sealed");
        ChalkFunction chests = known.getLast().then();
        assertEquals(Optional.of(chests), ChalkFunction.of(chests.drawing()), "the chalk says the group too");
        assertEquals("#c:chests", chests.choices(who).stream().filter(Choice::chosen).findFirst().orElseThrow().matter(), "what is there stays in the window");
        assertTrue(seals.slots().stream().anyMatch(slot -> slot.ask() == Ask.UNTIL) && seals.slots().stream().noneMatch(slot -> slot.ask() == Ask.MORE || slot.ask() == Ask.CALL), "" + seals.slots());
        ChalkFunction back = seals.choices(state).stream().filter(choice -> choice.sign() == Sign.SWIFTNESS).findFirst().orElseThrow().then();
        assertTrue(back.fits() && back.phrases().getFirst().who() != Sign.BLOCK, "" + back);
    }

    @Test
    void aPointOfThePlaceIsOfferedByItsName() {
        ChalkFunction first = ChalkFunction.FIRST;
        Slot where = first.slots().stream().filter(slot -> slot.ask() == Ask.CORNER && slot.question() == Question.WHERE).findFirst().orElseThrow();
        assertTrue(first.choices(where).stream().noneMatch(choice -> choice.sign() == Sign.TOWARD), "a place that knows nothing offers nothing");
        List<Choice> known = first.choices(where, List.of("casa", "mina")).stream().filter(choice -> choice.sign() == Sign.TOWARD).toList();
        assertEquals(List.of("casa", "mina"), known.stream().map(Choice::matter).toList());
        ChalkFunction home = known.getFirst().then();
        assertEquals(List.of("casa"), home.points());
        assertEquals(Optional.of(home), ChalkFunction.of(home.drawing()), "the chalk says the name too");
        assertTrue(!home.isSaidBy(known.getLast().then().drawing()), "another name is another function");
        // The place forgot the name: it stays in the window, so that the player sees what is missing.
        List<Choice> forgotten = home.choices(where, List.of()).stream().filter(choice -> choice.sign() == Sign.TOWARD).toList();
        assertEquals(1, forgotten.size());
        assertTrue(forgotten.getFirst().chosen() && forgotten.getFirst().then().equals(home));
    }

    @Test
    void phrasesJoinInOneDrawing() {
        List<Phrase> joining = forms().stream().filter(phrase -> phrase.kind() == Kind.PUSH || phrase.kind() == Kind.KEEP && !phrase.sealsBlocks()).toList();
        int fits = 0;
        for (Phrase one : joining) {
            for (Phrase other : joining) {
                for (int until = 0; until <= ChalkDrawing.UNITS; until++) {
                    ChalkFunction function = new ChalkFunction(List.of(one, other), steps(one) || steps(other) ? List.of(new Frame(6, 1)) : List.of(), until, 0.0D, Optional.empty());
                    boolean simple = List.of(one, other).stream().flatMap(phrase -> phrase.answers().stream()).noneMatch(answer -> answer instanceof Answer.Gathered || answer instanceof Answer.Inner);
                    assertTrue(!simple || function.fits(), () -> "" + function);
                    fits += function.fits() ? 1 : 0;
                }
            }
        }
        assertTrue(fits > 50, "joined: " + fits);
    }

    /** The lessons that are drawn by hand say the same in the window. */
    @Test
    void theWindowBuildsEveryLessonOfTheCircles() {
        List<Lesson> lessons = Lessons.ALL.stream().filter(lesson -> lesson.group() == Lesson.Group.CIRCLES).toList();
        assertFalse(lessons.isEmpty());
        for (Lesson lesson : lessons) {
            ChalkDrawing drawn = lesson.steps().getLast().after();
            ChalkFunction function = ChalkFunction.of(drawn).orElse(null);
            if (function == null) {
                // The lesson has other Anchors around this one.
                continue;
            }
            assertTrue(function.fits(), lesson.id());
            assertTrue(reached(function), lesson.id() + " is reached by choices: " + function);
        }
    }

    /** Goes from the first function to another one by choices alone. */
    private static boolean reached(ChalkFunction wanted) {
        ChalkFunction now = ChalkFunction.FIRST;
        for (int tries = 0; tries < 12 && !now.equals(wanted); tries++) {
            for (Slot slot : now.slots()) {
                ChalkFunction before = now;
                now = Stream.concat(before.choices(slot, List.of(), List.of(), List.of("minecraft:chest", "minecraft:barrel")).stream(), before.amounts(slot).stream()).map(Choice::then)
                        .min(Comparator.comparingInt(then -> away(then, wanted))).filter(then -> away(then, wanted) < away(before, wanted)).orElse(before);
                if (now != before) {
                    break;
                }
            }
        }
        return now.equals(wanted);
    }

    private static int away(ChalkFunction one, ChalkFunction other) {
        int away = (one.until() == other.until() ? 0 : 1) + (one.from() == other.from() ? 0 : 1) + (one.frames().equals(other.frames()) ? 0 : 1)
                + (one.notice().equals(other.notice()) ? 0 : 1) + (one.luck().equals(other.luck()) ? 0 : 1);
        if (one.phrases().size() != other.phrases().size() || one.phrases().getFirst().kind() != other.phrases().getFirst().kind()) {
            return away + 100;
        }
        for (int i = 0; i < one.phrases().size(); i++) {
            Phrase mine = one.phrases().get(i);
            Phrase theirs = other.phrases().get(i);
            away += mine.becomes() == theirs.becomes() ? 0 : 3;
            for (int corner = 0; corner < mine.answers().size(); corner++) {
                Answer left = mine.answers().get(corner);
                Answer right = theirs.answers().get(corner);
                away += left.equals(right) ? 0 : left instanceof Answer.Symbol a && right instanceof Answer.Symbol b && a.sign() == b.sign() ? 1 : 3;
            }
        }
        return away;
    }

    @Test
    void anEmptyCornerIsAnArgument() {
        ChalkFunction push = ChalkFunction.FIRST;
        assertEquals(List.of(Question.HOW_MUCH), push.gaps().stream().map(Slot::question).toList());
        Slot much = push.gaps().getFirst();
        ChalkFunction closed = push.choices(much).stream().filter(choice -> choice.sign() == Sign.IMPULSE).findFirst().orElseThrow().then();
        assertTrue(closed.gaps().isEmpty());
        assertEquals(8, closed.amounts(much).size());
        assertTrue(push.slots().stream().noneMatch(slot -> slot.ask() == Ask.UNTIL), "whoever starts it needs no circle");
    }

    /** What the hand drew stays where it is, and only what changed is planned. */
    @Test
    void aFunctionIsWrittenOverWhatIsThere() {
        ChalkDrawing floor = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(5.0D, 0.0D), false).drawing()
                .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, 4.0D), false, ChalkColor.WHITE).drawing();
        Spot who = new Spot(0.0D, 4.0D);
        Spot where = Spot.CENTER.at(4.0D, Math.PI * 5.0D / 3.0D);
        floor = floor.mark(new Mark(who, Sign.FOES, 0)).drawing().mark(new Mark(where, Sign.UP, 0)).drawing();
        ChalkFunction function = ChalkFunction.of(floor).orElseThrow();
        assertEquals(floor, function.over(floor), "nothing to do");
        assertTrue(ChalkPlan.toward(floor, function.over(floor)).isEmpty());

        ChalkFunction stronger = function.with(function.gaps().getFirst(), symbol(Sign.IMPULSE, 6));
        ChalkPlan plan = ChalkPlan.toward(floor, stronger.over(floor));
        assertEquals(1, plan.marks().size());
        assertTrue(plan.strokes().isEmpty() && ChalkPlan.leftover(floor, stronger.over(floor)).isEmpty());
        assertTrue(stronger.isSaidBy(plan.traced(floor)));

        ChalkFunction wider = new ChalkFunction(function.phrases(), List.of(), 8.0D, 0.0D, Optional.empty());
        plan = ChalkPlan.toward(floor, wider.over(floor));
        assertEquals(Optional.of(new ChalkPlan.Resize(5.0D, 8.0D)), plan.circle());
        assertTrue(wider.isSaidBy(plan.traced(floor)));

        ChalkFunction emptied = stronger.with(new Slot(Ask.CORNER, 0, false, Question.WHERE), USUAL);
        assertEquals(List.of(new Mark(where, Sign.UP, 0)), ChalkPlan.leftover(floor, emptied.over(floor)).marks(), "chalk is never taken off by itself");
    }

    /** From any drawing of the window to any other: either all of it can be traced, or the window says what is in the way. */
    @Test
    void theGuideLeadsFromOneFunctionToAnother() {
        List<ChalkFunction> functions = new ArrayList<>();
        for (Phrase phrase : forms()) {
            for (int until : List.of(0, 3, 6)) {
                functions.add(new ChalkFunction(List.of(phrase), steps(phrase) ? List.of(new Frame(6, 1)) : List.of(), until, 0.0D,
                        phrase.becomes() == Sign.NOTE ? Optional.of(new Notice(4)) : Optional.empty()));
            }
        }
        for (ChalkFunction one : functions) {
            ChalkDrawing floor = one.drawing();
            ChalkPlan whole = ChalkPlan.toward(ChalkDrawing.EMPTY, floor);
            assertEquals(floor, whole.traced(ChalkDrawing.EMPTY));
            assertEquals(floor.strokes().stream().mapToInt(Stroke::chalk).sum() + floor.marks().size() * Prices.BLOCKS_PER_SYMBOL.count(), whole.chalk());
            for (ChalkFunction other : functions) {
                ChalkDrawing target = other.over(floor);
                assertTrue(other.isSaidBy(target), () -> other + " over " + one);
                if (ChalkPlan.leftover(floor, target).isEmpty()) {
                    assertTrue(other.isSaidBy(ChalkPlan.toward(floor, target).traced(floor)), () -> other + " traced over " + one);
                }
            }
        }
    }

    @Test
    void aWholeGuideIsTracedPieceByPiece() {
        ChalkDrawing target = function(phrase(Kind.PUSH, null, symbol(Sign.SELF), symbol(Sign.UP), symbol(Sign.IMPULSE, 2))).drawing();
        ChalkPlan plan = ChalkPlan.toward(ChalkDrawing.EMPTY, target);
        ChalkDrawing floor = ChalkDrawing.EMPTY;
        assertEquals(plan, plan.kept(floor), "a guide on an empty floor stays");
        while (!plan.isEmpty()) {
            ChalkPlan before = plan;
            floor = plan.whole() ? ChalkPlan.drawn(floor, plan.strokes().getFirst(), ChalkColor.WHITE).drawing() : floor.mark(plan.marks().getFirst()).drawing();
            plan = plan.kept(floor);
            assertEquals(before.strokes().size() + before.marks().size() - 1, plan.strokes().size() + plan.marks().size());
        }
        assertEquals(target, floor);
    }

    @Test
    void whatIsNotAboutCreaturesIsNoFunctionOfTheWindow() {
        assertTrue(ChalkFunction.of(ChalkDrawing.EMPTY).isEmpty());
        ChalkDrawing roll = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(3.0D, 0.0D), false).drawing().mark(new Mark(Spot.CENTER, Sign.ROLL, 0)).drawing();
        assertTrue(ChalkFunction.of(roll).isEmpty());
        Spot north = new Spot(0.0D, -2.0D);
        Spot south = new Spot(0.0D, 2.0D);
        ChalkDrawing network = ChalkDrawing.EMPTY.line(north, south, false).drawing().mark(new Mark(north, Sign.ANYTHING, 0)).drawing().mark(new Mark(south, Sign.HERE, 0)).drawing();
        assertTrue(NetworkReading.of(network).speaks() && ChalkFunction.of(network).isEmpty());
    }
}
