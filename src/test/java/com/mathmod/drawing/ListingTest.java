package com.mathmod.drawing;

import java.util.Optional;
import com.mathmod.cipher.Gap;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.Cipher;
import com.mathmod.drawing.Errand.Result;
import com.mathmod.drawing.Listing.Bead;
import com.mathmod.drawing.Listing.Function;
import com.mathmod.drawing.Listing.Stage;
import com.mathmod.drawing.NetworkReading.Problem;
import com.mathmod.guide.Lessons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ListingTest {
    private static final Spot START = new Spot(0.0D, -8.0D);
    private ChalkDrawing drawing;

    /** A list of everything that becomes a signal. It still needs something that makes one value of it. */
    @BeforeEach
    void line() {
        drawing = ChalkDrawing.EMPTY;
        draw(drawing.line(START, Spot.CENTER, false));
        mark(START, Sign.ANYTHING, 0);
        mark(Spot.CENTER, Sign.SIGNAL, 0);
    }

    @Test
    void theLessonFindsWhatIsMissingMost() {
        ChalkDrawing taught = Lessons.of("list").steps().getLast().after();
        Listing list = NetworkReading.of(taught).list().orElseThrow();
        assertEquals(List.of(new Stage.Each(Function.MISSING, 8, false), new Stage.RollUp(Function.GREATEST, 0, false)), list.stages());
        assertEquals(new Result.Signal(), list.result());
        assertEquals(List.of(List.of(8, 5, 2), List.of(0, 3, 6), List.of(6)), run(list, 8, 5, 2).beads());
        assertEquals(6, run(list, 8, 5, 2).value());
        assertEquals(6, run(list, 8, 5, 2).steps());
        assertEquals(List.of("network.list", "network.each", "network.roll_up"), Formula.of(taught).clauses().stream().map(Formula.Clause::kind).toList());
        assertEquals(Sign.SIGNAL, Formula.of(taught).middle().orElseThrow().sign());
    }

    @Test
    void theLessonOfThePeopleKeepsTheLeast() {
        ChalkDrawing taught = Lessons.of("people").steps().getLast().after();
        Listing list = NetworkReading.of(taught).list().orElseThrow();
        assertEquals(Sign.ROLL, list.source().sign());
        assertEquals(List.of(new Stage.RollUp(Function.LEAST, 8, false)), list.stages());
    }

    /** Nothing is not 0, and only the symbol says so. */
    @Test
    void anEmptyListAnswersNothingOnlyWithItsSymbol() {
        for (int dots : new int[]{-1, 0, 5}) {
            for (Sign end : List.of(Sign.LEAST, Sign.GREATEST, Sign.ANYTHING)) {
                line();
                sieve(-6.0D, Sign.AMOUNT, 3, "");
                if (end == Sign.ANYTHING) {
                    cut(-4.0D, true);
                } else {
                    rolls(-4.0D, true, end, Sign.COIL, 0);
                }
                rolls(-2.0D, false, Sign.SUM, Sign.AMOUNT, 1);
                if (dots >= 0) {
                    mark(new Spot(0.0D, -1.0D), Sign.MAYBE, dots);
                }
                Listing list = read();
                assertEquals(3, list.stages().size());
                Listing.Run empty = run(list, 1, 2);
                assertEquals(dots == 0, empty.nothing());
                assertEquals(dots >= 0 ? dots : end == Sign.LEAST ? 8 : 1, empty.value());
                assertEquals(4, empty.beads().size());
                Listing.Run zero = run(list, 1, 3);
                assertFalse(zero.nothing());
                assertEquals(4, zero.value());
            }
        }
    }

    @Test
    void theAnswerWithoutBeadsStandsOnTheLine() {
        rolls(-5.0D, true, Sign.LEAST, Sign.COIL, 0);
        // Where the circle touches the line is a spot too.
        mark(new Spot(0.0D, -5.0D), Sign.MAYBE, 2);
        assertEquals(2, read().otherwise().orElseThrow());
        assertEquals(List.of("network.list", "network.roll_up", "network.otherwise"), Formula.of(drawing).clauses().stream().map(Formula.Clause::kind).toList());
        mark(new Spot(0.0D, -2.0D), Sign.MAYBE, 0);
        assertEquals(Problem.LOOSE_SIGN, trouble());
        drawing = ChalkDrawing.EMPTY;
        draw(drawing.circle(Spot.CENTER, new Spot(3.0D, 0.0D), false));
        mark(new Spot(3.0D, 0.0D), Sign.MAYBE, 0);
        assertEquals(Problem.NO_LIST, trouble());
    }

    /** A property on the line is asked of each creature, whatever it was worth before. */
    @Test
    void aPropertyOnTheLineIsReadOfEachCreature() {
        people(Sign.FOES);
        Spot on = new Spot(0.0D, -5.0D);
        draw(drawing.mark(new Mark(on, Sign.PROPERTY, 0, "mathmod:fire")));
        rolls(-2.0D, false, Sign.GREATEST, Sign.COIL, 0);
        Listing list = read();
        assertEquals(List.of(new Stage.Reads("mathmod:fire"), new Stage.RollUp(Function.GREATEST, 0, false)), list.stages());
        assertEquals("network.reads", Formula.of(drawing).clauses().get(1).kind());
        List<Bead> beads = List.of(new Bead("ann", 2), new Bead("bob", 8), new Bead("cy", 6));
        Listing.Run run = list.run(beads, (what, thing) -> true, (copy, value) -> value, (property, thing) -> property.equals("mathmod:fire") && thing.equals("cy") ? 40 : 1);
        assertEquals(List.of(List.of(2, 8, 6), List.of(1, 1, 8), List.of(8)), run.beads());

        drawing = drawing.without(drawing.markAt(on, Spot.SAME).orElseThrow());
        ChalkDrawing without = drawing;
        for (String gone : List.of("pack:gone", "mathmod:crop")) {
            drawing = without;
            draw(drawing.mark(new Mark(on, Sign.PROPERTY, 0, gone)));
            assertEquals(Problem.UNKNOWN_PROPERTY, trouble(), gone);
        }
        drawing = without;
        draw(drawing.mark(new Mark(on, Sign.PROPERTY, 0, "mathmod:fire")));
        people(Sign.ANYTHING);
        assertEquals(Problem.READS_CREATURES, trouble());
        drawing = without;
        draw(drawing.mark(new Mark(new Spot(3.0D, -5.0D), Sign.PROPERTY, 0, "mathmod:fire")));
        assertEquals(Problem.LOOSE_SIGN, trouble());
    }

    /** Half a list says what comes next, and not that nobody can read its symbol. */
    @Test
    void aLineWithoutASymbolOnTheAnchorAsksForIt() {
        for (Sign sign : List.of(Sign.ROLL, Sign.CREATURES, Sign.ANYTHING)) {
            drawing = ChalkDrawing.EMPTY;
            draw(drawing.line(START, Spot.CENTER, false));
            mark(START, sign, 0);
            assertEquals(Problem.NO_LIST_RESULT, trouble());
        }
        draw(drawing.line(new Spot(4.0D, 0.0D), new Spot(4.0D, 3.0D), false));
        assertEquals(Problem.NO_LIST_RESULT, trouble());
    }

    @Test
    void aRollWithMoreThanItsCircleSaysSo() {
        drawing = ChalkDrawing.EMPTY;
        draw(drawing.circle(Spot.CENTER, new Spot(3.0D, 0.0D), false));
        mark(Spot.CENTER, Sign.ROLL, 0);
        assertNull(CircleReading.of(drawing).trouble());
        draw(drawing.line(new Spot(3.0D, 0.0D), new Spot(5.0D, 0.0D), false));
        assertEquals(CircleReading.Problem.ROLL_ALONE, CircleReading.of(drawing).trouble().problem());
    }

    @Test
    void whatTheBeadsMeetFirstIsDoneFirst() {
        sieve(-6.0D, Sign.AMOUNT, 3, "");
        rolls(-4.0D, true, Sign.MISSING, Sign.AMOUNT, 8);
        rolls(-2.0D, false, Sign.SUM, Sign.COIL, 0);
        assertEquals(List.of(List.of(1, 3, 7), List.of(3, 7), List.of(5, 1), List.of(6)), run(read(), 1, 3, 7).beads());
        line();
        sieve(-3.0D, Sign.AMOUNT, 3, "");
        rolls(-6.0D, true, Sign.MISSING, Sign.AMOUNT, 8);
        rolls(-1.5D, false, Sign.SUM, Sign.COIL, 0);
        assertEquals(List.of(List.of(1, 3, 7), List.of(7, 5, 1), List.of(7, 5), List.of(8)), run(read(), 1, 3, 7).beads());
    }

    /** The bead fills the gap, so the place of the gap says which question it answers. */
    @Test
    void theGapMayBeEitherQuestion() {
        rolls(-5.0D, true, Sign.MISSING, Sign.AMOUNT, 3);
        cut(-2.0D, true);
        assertEquals(new Stage.Each(Function.MISSING, 3, false), read().stages().getFirst());
        assertEquals(List.of(0, 1), run(read(), 5, 2).beads().get(1));
        line();
        rolls(-5.0D, true, Sign.MISSING, Sign.AMOUNT, 3, true);
        cut(-2.0D, true);
        assertEquals(new Stage.Each(Function.MISSING, 3, true), read().stages().getFirst());
        assertEquals(List.of(2, 0), run(read(), 5, 2).beads().get(1));
    }

    @Test
    void bothSidesOfTheLineReadTheSame() {
        for (boolean east : new boolean[]{true, false}) {
            line();
            rolls(-5.0D, east, Sign.MISSING, Sign.AMOUNT, 5);
            cut(-2.0D, true);
            assertEquals(new Stage.Each(Function.MISSING, 5, false), read().stages().getFirst(), "east: " + east);
        }
    }

    @Test
    void aCutGivesTheFirstOrTheRest() {
        cut(-4.0D, true);
        assertEquals(List.of(new Stage.First()), read().stages());
        assertEquals(4, run(read(), 4, 2, 6).value());
        assertEquals(0, run(read()).value(), "the first of nothing is the usual value");
        cut(-6.0D, false);
        assertEquals(List.of(new Stage.Rest(), new Stage.First()), read().stages());
        assertEquals(2, run(read(), 4, 2, 6).value());
        assertEquals(0, run(read(), 4).value());
    }

    @Test
    void anEmptyListRollsUpToItsStart() {
        for (Function function : Function.values()) {
            line();
            rolls(-4.0D, true, function.sign(), Sign.COIL, 0);
            assertEquals(function.start(), run(read()).value());
            assertEquals(5, run(read(), function == Function.MISSING ? 3 : 5).value(), function + " of one bead");
        }
        line();
        rolls(-4.0D, true, Sign.GREATEST, Sign.COIL, 4);
        assertEquals(4, run(read(), 1, 2).value(), "the dots of the coil are where it starts");
    }

    @Test
    void aSieveMayAskForAnItem() {
        sieve(-6.0D, Sign.MATTER, 0, "#c:ores");
        cut(-2.0D, true);
        Listing.Run run = read().run(List.of(new Bead("stone", 8), new Bead("ore", 3)), (what, thing) -> what.matter().equals("#c:ores") && thing.equals("ore"));
        assertEquals(3, run.value());
        mark(START, Sign.FOES, 0);
        assertEquals(Problem.NO_SIEVE, trouble());
    }

    @Test
    void aListAlwaysEnds() {
        rolls(-4.0D, true, Sign.SUM, Sign.COIL, 0);
        Listing.Run run = read().run(IntStream.range(0, 1000).mapToObj(i -> new Bead(i, 1)).toList(), (what, thing) -> true);
        assertEquals(Listing.MOST_BEADS, run.beads().getFirst().size());
        assertEquals(8, run.value());
        assertEquals(64, run.steps());
        line();
        for (int i = 0; i < 9; i++) {
            cut(-7.5D + i * 0.75D, i == 8);
        }
        assertEquals(Problem.TOO_MANY_STAGES, trouble());
    }

    @Test
    void whatCannotBeReadSaysWhy() {
        assertEquals(Problem.NOT_ROLLED, trouble());
        cut(-4.0D, true);
        assertNull(NetworkReading.of(drawing).trouble());
        cut(-2.0D, false);
        assertEquals(Problem.ONE_VALUE, trouble());
        line();
        draw(drawing.line(new Spot(-1.0D, -4.0D), new Spot(1.0D, -5.0D), false));
        assertEquals(Problem.OFF_THE_LINE, trouble());
        line();
        draw(drawing.circle(new Spot(3.0D, -4.0D), new Spot(1.0D, -4.0D), false));
        assertEquals(Problem.OFF_THE_LINE, trouble());
        line();
        draw(drawing.circle(new Spot(2.0D, -4.0D), new Spot(0.0D, -4.0D), false));
        assertEquals(Problem.NO_FUNCTION, trouble());
        mark(new Spot(2.0D, -4.0D), Sign.SUM, 0);
        assertEquals(Problem.NO_GAP, trouble());
        mark(new Spot(2.0D, -6.0D), Sign.GAP, 0);
        mark(new Spot(4.0D, -4.0D), Sign.GAP, 0);
        assertEquals(Problem.NO_GAP, trouble());
        line();
        draw(drawing.circle(new Spot(0.0D, -4.0D), new Spot(0.0D, -5.0D), false));
        assertEquals(Problem.NO_SIEVE, trouble());
        mark(new Spot(0.0D, -4.0D), Sign.AMOUNT, 2);
        draw(drawing.line(new Spot(0.0D, -4.0D), new Spot(2.0D, -4.0D), false));
        assertEquals(Problem.TWO_AT_ONCE, trouble());
        line();
        mark(Spot.CENTER, Sign.UP, 0);
        cut(-4.0D, true);
        assertFalse(NetworkReading.of(drawing).found());
        drawing = ChalkDrawing.EMPTY;
        draw(drawing.line(START, Spot.CENTER, false));
        mark(START, Sign.GAP, 0);
        assertEquals(Problem.NO_LIST, trouble());
    }

    @Test
    void aNameMayTakeTheValue() {
        cut(-6.0D, true);
        mark(Spot.CENTER, Sign.TIME, 0);
        draw(drawing.figure(new Shape(5, 2), Spot.CENTER, new Spot(0.0D, -2.0D), false, ChalkColor.WHITE));
        assertEquals(new Result.Named(new Seal(new Shape(5, 2), Sign.TIME, "")), read().result());
    }

    /** Every spot of these drawings has to be one that a player can find. */
    @Test
    void onlyOneLineIsTheList() {
        cut(-4.0D, true);
        draw(drawing.line(new Spot(8.0D, 0.0D), Spot.CENTER, false));
        mark(new Spot(8.0D, 0.0D), Sign.FOES, 0);
        assertEquals(Problem.TWO_STARTS, trouble());
        assertTrue(Listing.startsAt(drawing, START));
        assertFalse(Listing.startsAt(drawing, new Spot(0.0D, -4.0D)));
    }

    // ---- drawing

    /** Two near count twice: each bead says how many times. */
    private static Cipher counts(List<Gap> gaps) {
        return new Cipher("count", "Contar", "", Optional.empty(), gaps, new ChalkFunction(List.of(new Phrase(Phrase.Kind.MEASURE, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0),
                new Phrase.Answer.Symbol(Sign.COUNT, 0), new Phrase.Answer.Usual(), new Phrase.Answer.Usual(), new Phrase.Answer.Usual()), Sign.SIGNAL)), List.of(), 6.0D, 0.0D, Optional.empty()));
    }

    private static Gap times() {
        return Gap.of(counts(List.of()).function()).stream().filter(gap -> gap.question() == Phrase.Question.TIMES).findFirst().orElseThrow();
    }

    private void through(double z, String copy) {
        Spot middle = new Spot(1.5D, z);
        draw(drawing.circle(middle, new Spot(0.0D, z), false));
        draw(drawing.mark(new Mark(middle, Sign.CIPHER, 0, copy)));
    }

    /** A Cipher with one open number is a function, and each bead fills it. */
    @Test
    void aCipherTakesEachBead() {
        Cipher cipher = counts(List.of(times()));
        String copy = CipherText.open(cipher);
        assertTrue(CipherText.function(copy).isPresent());
        assertTrue(CipherText.read(copy).isEmpty(), "elsewhere a copy has no gaps");
        assertTrue(CipherText.function(CipherText.of(cipher)).isEmpty(), "without a gap there is nothing to fill");
        through(-5.0D, copy);
        assertEquals(Problem.ONLY_GAP, trouble());
        mark(new Spot(3.0D, -5.0D), Sign.GAP, 0);
        assertTrue(Listing.rollsAt(drawing, new Spot(1.5D, -5.0D)));
        assertFalse(Listing.rollsAt(drawing, Spot.CENTER) || Listing.rollsAt(drawing, new Spot(3.0D, -5.0D)));
        assertEquals(Problem.NOT_ROLLED, trouble());
        rolls(-2.0D, false, Sign.GREATEST, Sign.COIL, 0);
        Listing list = read();
        assertEquals(List.of(new Stage.Through(copy), new Stage.RollUp(Function.GREATEST, 0, false)), list.stages());
        List<Bead> beads = IntStream.of(0, 1, 3, 5).mapToObj(value -> new Bead(value, value)).toList();
        Listing.Run run = list.run(beads, (what, thing) -> true, (text, value) -> CipherText.function(text).orElseThrow()
                .of(value, filled -> Math.min(8, 2 * filled.function().phrases().getFirst().dots(Phrase.Question.TIMES, 1))), (property, thing) -> 0);
        assertEquals(List.of(List.of(0, 1, 3, 5), List.of(0, 2, 6, 8), List.of(8)), run.beads());
        assertEquals("network.through", Formula.of(drawing).clauses().get(1).kind());
    }

    private static Cipher acts(Sign verb, boolean open) {
        boolean push = verb.group() == Sign.Group.WHERE;
        List<Phrase.Answer> answers = push ? List.of(new Phrase.Answer.Symbol(Sign.FOES, 0), new Phrase.Answer.Symbol(verb, 0), new Phrase.Answer.Usual())
                : List.of(new Phrase.Answer.Symbol(verb.needsSelf() ? Sign.SELF : Sign.CREATURES, 0), new Phrase.Answer.Symbol(verb, 0), new Phrase.Answer.Usual(), new Phrase.Answer.Usual());
        ChalkFunction function = new ChalkFunction(List.of(new Phrase(push ? Phrase.Kind.PUSH : Phrase.Kind.KEEP, Spot.CENTER, answers, null)), List.of(), 0.0D, 0.0D, Optional.empty());
        List<Gap> gaps = Gap.of(function).stream().filter(gap -> open && gap.question() == (push ? Phrase.Question.HOW_MUCH : Phrase.Question.LEVEL)).toList();
        return new Cipher("acts", "Age", "", Optional.empty(), gaps, function);
    }

    private void people(Sign who) {
        drawing = drawing.without(drawing.markAt(START, Spot.SAME).orElseThrow());
        mark(START, who, 0);
    }

    @Test
    void aCipherThatActsIsTheLastOnALineOfCreatures() {
        people(Sign.ROLL);
        rolls(-5.0D, false, Sign.MISSING, Sign.AMOUNT, 8);
        through(-2.0D, CipherText.open(acts(Sign.HEAL, true)));
        assertEquals(Problem.ONLY_GAP, trouble());
        mark(new Spot(3.0D, -2.0D), Sign.GAP, 0);
        Listing list = read();
        assertEquals(CipherText.open(acts(Sign.HEAL, true)), list.act().orElseThrow());
        assertEquals("network.act", Formula.of(drawing).clauses().get(2).kind());
        List<Bead> beads = List.of(new Bead("ann", 2), new Bead("bob", 8), new Bead("cy", 6));
        assertEquals(List.of(new Bead("ann", 6), new Bead("bob", 0), new Bead("cy", 2)), list.arriving(beads, (what, thing) -> true, (copy, value) -> value, (property, thing) -> 0));
    }

    @Test
    void whatCannotActSaysWhy() {
        ChalkDrawing empty = drawing;
        through(-2.0D, CipherText.open(acts(Sign.AWAY, false)));
        assertEquals(Problem.NOT_LIVING, trouble(), "items are not pushed");
        people(Sign.FOES);
        assertTrue(read().act().isPresent(), "without a gap there is nothing to draw");
        mark(new Spot(3.0D, -2.0D), Sign.GAP, 0);
        assertEquals(Problem.GAPLESS, trouble());
        drawing = empty;
        people(Sign.FOES);
        through(-5.0D, CipherText.open(acts(Sign.AWAY, false)));
        rolls(-2.0D, false, Sign.GREATEST, Sign.COIL, 0);
        assertEquals(Problem.ACT_LAST, trouble());
        drawing = empty;
        people(Sign.FOES);
        rolls(-5.0D, false, Sign.GREATEST, Sign.COIL, 0);
        through(-2.0D, CipherText.open(acts(Sign.AWAY, false)));
        assertEquals(Problem.NOT_LIVING, trouble(), "one number is nobody");
        drawing = empty;
        people(Sign.ROLL);
        through(-2.0D, CipherText.open(acts(Sign.WITHERING, false)));
        assertEquals(Problem.HARMS_PEOPLE, trouble());
        drawing = empty;
        people(Sign.CREATURES);
        through(-2.0D, CipherText.open(acts(Sign.PARSIMONY, false)));
        assertEquals(Problem.ONLY_PEOPLE, trouble());
        assertFalse(acts(Sign.RESISTANCE, false).actsOnEach(), "defensive alchemy stands alone");
        assertFalse(counts(List.of(times())).actsOnEach());
    }

    @Test
    void aCipherAfterOneValueIsLikeAnyFunction() {
        rolls(-5.0D, false, Sign.GREATEST, Sign.COIL, 0);
        through(-2.0D, CipherText.open(counts(List.of(times()))));
        mark(new Spot(3.0D, -2.0D), Sign.GAP, 0);
        assertEquals(2, read().stages().size());
    }

    private void draw(ChalkDrawing.Drawn drawn) {
        assertNull(drawn.problem());
        drawing = drawn.drawing();
    }

    private void mark(Spot spot, Sign sign, int dots) {
        draw(drawing.mark(new Mark(spot, sign, dots)));
    }

    private void sieve(double z, Sign sign, int dots, String matter) {
        Spot middle = new Spot(0.0D, z);
        draw(drawing.circle(middle, new Spot(0.0D, z + 0.75D), false));
        draw(drawing.mark(new Mark(middle, sign, dots, matter)));
    }

    private void rolls(double z, boolean east, Sign function, Sign held, int dots) {
        rolls(z, east, function, held, dots, false);
    }

    /** The two questions are a quarter and half of a turn clockwise from the line. */
    private void rolls(double z, boolean east, Sign function, Sign held, int dots, boolean gapFirst) {
        double side = east ? 1.5D : -1.5D;
        Spot middle = new Spot(side, z);
        Spot first = new Spot(side, z - side);
        Spot second = new Spot(side * 2.0D, z);
        draw(drawing.circle(middle, new Spot(0.0D, z), false));
        mark(middle, function, 0);
        mark(gapFirst ? second : first, held, dots);
        mark(gapFirst ? first : second, Sign.GAP, 0);
    }

    private void cut(double z, boolean whole) {
        draw(drawing.line(new Spot(whole ? -0.5D : 0.0D, z), new Spot(0.5D, z), false));
    }

    private Listing read() {
        NetworkReading reading = NetworkReading.of(drawing);
        assertNull(reading.trouble());
        return reading.list().orElseThrow();
    }

    private Problem trouble() {
        return NetworkReading.of(drawing).trouble().problem();
    }

    private static Listing.Run run(Listing list, int... values) {
        return list.run(IntStream.of(values).mapToObj(value -> new Bead(value, value)).toList(), (what, thing) -> true);
    }
}
