package com.mathmod.drawing;

import com.mathmod.guide.Lessons;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LuckTest {
    private static final Spot NORTH = new Spot(0.0D, -6.0D);
    private static final Spot EAST = new Spot(6.0D, 0.0D);

    @Test
    void aLineOnTheCircleSaysHowOftenItActs() {
        ChalkDrawing sure = push();
        CircleReading said = CircleReading.of(line(sure, NORTH, 1, EAST, 4));
        assertTrue(said.found(), "" + said);
        assertEquals(CircleReading.of(sure), said.with(Luck.NONE), "the magic says the same");
        assertEquals(new Luck.Odds(1L, 4L), said.luck().odds(0, 1));
        assertEquals(said, CircleReading.of(line(sure, NORTH, 4, EAST, 1)), "the smaller number is always out of the larger one");
        assertEquals(said.luck(), CircleReading.of(line(sure, new Spot(-4.0D, -1.0D), 1, new Spot(-1.0D, 0.0D), 4)).luck(), "with one figure it may touch that one");
        assertTrue(said.drawn(0.1D).isPresent() && said.drawn(0.9D).isEmpty() || said.drawn(0.1D).isEmpty() && said.drawn(0.9D).isPresent(), "" + said.luck());
        assertTrue(said.drawn(0.1D).or(() -> said.drawn(0.9D)).orElseThrow().luck().sure(), "what came out is no lot any more");
    }

    @Test
    void twoLinesMultiply() {
        ChalkDrawing twice = line(line(push(), NORTH, 1, EAST, 8), new Spot(0.0D, 6.0D), 1, new Spot(-6.0D, 0.0D), 8);
        CircleReading said = CircleReading.of(twice);
        assertTrue(said.found(), "" + said);
        assertEquals(new Luck.Odds(1L, 64L), said.luck().odds(0, 1));
        assertEquals(1.0D / 64.0D, acts(said), 1.0E-9D);
    }

    @Test
    void aLineAcrossTwoFiguresChooses() {
        ChalkFunction both = two();
        ChalkFunction one = both.choices(slot(both, ChalkFunction.Ask.CHOICE)).stream().filter(choice -> "5:3".equals(choice.matter())).findFirst().orElseThrow().then();
        CircleReading said = CircleReading.of(one.drawing());
        assertTrue(said.found() && said.phrases().size() == 2, "" + said);
        assertEquals(new Luck.Odds(5L, 8L), said.luck().odds(0, 2));
        assertEquals(new Luck.Odds(3L, 8L), said.luck().odds(1, 2));
        List<Luck.Outcome> outcomes = said.luck().outcomes(2);
        assertTrue(outcomes.stream().noneMatch(outcome -> outcome.odds() > 0.0D && outcome.has(0) == outcome.has(1)), "always one of them, and never both: " + outcomes);
        assertEquals(Optional.of(one), ChalkFunction.of(one.drawing()));
        // Only what is about one of them keeps its chance.
        CircleReading second = said.keeping(phrase -> phrase.where() == Sign.AWAY).orElseThrow();
        assertEquals(3.0D / 8.0D, acts(second), 1.0E-9D);
    }

    @Test
    void whatIsWrongIsSaid() {
        assertEquals(CircleReading.Problem.LUCK_LINE, CircleReading.of(push().mark(new Mark(NORTH, Sign.LUCK, 1)).drawing()).trouble().problem());
        assertEquals(CircleReading.Problem.LUCK_AWAY, CircleReading.of(line(push(), new Spot(6.0D, -6.0D), 1, new Spot(6.0D, 6.0D), 4)).trouble().problem());
        ChalkDrawing night = Lessons.of("center").steps().getLast().after();
        assertEquals(NetworkReading.Problem.LUCK_ALONE, NetworkReading.of(line(night, NORTH, 1, EAST, 4)).trouble().problem());
    }

    @Test
    void anErrandOfANetworkTakesAChance() {
        ChalkDrawing carries = Lessons.of("carry").steps().getLast().after();
        NetworkReading sure = NetworkReading.of(carries);
        assertTrue(sure.found() && sure.luck().sure(), "" + sure);
        Stroke.Line way = carries.strokes().stream().filter(Stroke.Line.class::isInstance).map(Stroke.Line.class::cast).findFirst().orElseThrow();
        NetworkReading said = null;
        // Somewhere across the line, clear of its symbols.
        for (int x = -6; x <= 6 && (said == null || !said.found()); x++) {
            for (int z = -6; z <= 6 && (said == null || !said.found()); z++) {
                Spot from = new Spot(x, z);
                Spot to = new Spot(-x, -z);
                if (from.distanceTo(to) > 3.0D && way.distanceTo(from) > 1.0D && carries.marks().stream().allMatch(mark -> mark.spot().distanceTo(from) >= 2.0D && mark.spot().distanceTo(to) >= 2.0D)) {
                    said = NetworkReading.of(line(carries, from, 3, to, 8));
                }
            }
        }
        assertTrue(said != null && said.found(), "" + said);
        assertEquals(sure.errands(), said.errands());
        assertEquals(new Luck.Odds(3L, 8L), said.luck().odds(0, said.errands().size()));
    }

    @Test
    void theLessonEndsWithOneInFour() {
        ChalkDrawing drawing = Lessons.of("luck").steps().getLast().after();
        CircleReading said = CircleReading.of(drawing);
        assertEquals(new Luck.Odds(1L, 4L), said.luck().odds(0, 1), "" + said);
        assertEquals("luck", Lessons.like("", drawing).id());
        assertTrue(Pieces.of(ChalkFunction.of(drawing).orElseThrow()).contains(Pieces.of(Sign.LUCK)));
        assertFalse(Pieces.of(ChalkFunction.of(push()).orElseThrow()).contains(Pieces.of(Sign.LUCK)));
    }

    /** The line finds a place in whatever the window says, and stays there while something else changes. */
    @Test
    void everyChoiceAroundItKeepsIt() {
        for (ChalkFunction start : List.of(ChalkFunction.of(push()).orElseThrow(), two())) {
            for (ChalkFunction.Slot ask : start.slots().stream().filter(slot -> slot.ask() == ChalkFunction.Ask.CHANCE || slot.ask() == ChalkFunction.Ask.CHOICE).toList()) {
                assertTrue(start.choices(ask).size() >= 10, "all of them have room: " + start.choices(ask));
                ChalkFunction lucky = start.choices(ask).getLast().then();
                for (ChalkFunction.Slot slot : lucky.slots()) {
                    for (ChalkFunction.Choice choice : lucky.choices(slot)) {
                        assertEquals(Optional.of(choice.then()), ChalkFunction.of(choice.then().drawing()), "" + choice);
                        assertTrue(slot.ask() == ask.ask() || slot.ask() == ChalkFunction.Ask.VERB || !choice.then().luck().sure(), choice + " of " + lucky);
                    }
                }
            }
        }
    }

    /** The window looks at every choice of every slot each time that something changes. */
    @Test
    void theWindowDoesNotWaitForIt() {
        ChalkFunction two = two();
        for (ChalkFunction function : List.of(two, two.choices(slot(two, ChalkFunction.Ask.CHOICE)).getLast().then())) {
            long start = System.nanoTime();
            function.slots().forEach(function::choices);
            long took = (System.nanoTime() - start) / 1_000_000L;
            System.out.println("LUCKTIME " + took);
            assertTrue(took < 2_000L, "it took " + took + " ms");
        }
    }

    private static double acts(CircleReading said) {
        return said.luck().outcomes(said.phrases().size()).stream().filter(outcome -> said.having(outcome).isPresent()).mapToDouble(Luck.Outcome::odds).sum();
    }

    private static ChalkFunction.Slot slot(ChalkFunction function, ChalkFunction.Ask ask) {
        return function.slots().stream().filter(slot -> slot.ask() == ask).findFirst().orElseThrow();
    }

    /** Up, or away. */
    private static ChalkFunction two() {
        ChalkFunction up = ChalkFunction.of(push()).orElseThrow();
        ChalkFunction two = up.choices(slot(up, ChalkFunction.Ask.MORE)).stream().filter(choice -> choice.kind() == Phrase.Kind.PUSH).findFirst().orElseThrow().then();
        ChalkFunction.Slot way = two.slots().stream().filter(slot -> slot.phrase() == 1 && slot.question() == Phrase.Question.WHERE).findFirst().orElseThrow();
        return two.with(way, new Phrase.Answer.Symbol(Sign.AWAY, 0));
    }

    private static ChalkDrawing push() {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -5.0D), false).drawing()
                .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.CREATURES, Sign.UP, Sign.IMPULSE};
        for (int i = 0; i < signs.length; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / 3.0D), signs[i], i == 2 ? 4 : 0)).drawing();
        }
        return drawing;
    }

    private static ChalkDrawing line(ChalkDrawing drawing, Spot from, int fromDots, Spot to, int toDots) {
        return drawing.line(from, to, false).drawing().mark(new Mark(from, Sign.LUCK, fromDots)).drawing().mark(new Mark(to, Sign.LUCK, toDots)).drawing();
    }
}
