package com.mathmod.drawing;

import com.mathmod.guide.Lessons;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FallLineTest {
    private static final Spot HOT = new Spot(5.0D, -4.0D);
    private static final Spot COLD = new Spot(5.0D, 4.0D);

    @Test
    void whatFallsIsFree() {
        // One coal in an engine, beside the air, water, ice and blue ice.
        assertEquals(21_333L, new Fall(6, 4).share(64_000L));
        assertEquals(32_000L, new Fall(6, 3).share(64_000L));
        assertEquals(42_666L, new Fall(6, 2).share(64_000L));
        assertEquals(53_333L, new Fall(6, 1).share(64_000L));
        assertEquals(0L, new Fall(0, 0).share(64_000L));
        assertEquals(new Fall(7, 2), Fall.between(2, 7));
        assertEquals(0, new Fall(7, 4).support(), "lava in the air");
        assertEquals(1, new Fall(6, 3).support(), "half of it is enough");
        assertEquals(1, new Fall(7, 2).support());
        assertEquals(2, new Fall(4, 1).support(), "three quarters");
        assertEquals(2, new Fall(7, 1).support());
    }

    @Test
    void aLineStandsBesideTheMagic() {
        ChalkDrawing push = push();
        ChalkDrawing both = line(push, HOT, COLD, Sign.HEAT);
        assertEquals(new FallLine(Sign.HEAT, HOT, COLD), FallLine.in(both).line().orElseThrow());
        assertEquals(CircleReading.of(push), CircleReading.of(both), "the magic says the same");
        assertTrue(!NetworkReading.of(both).speaks());
        assertEquals(ChalkFunction.of(push), ChalkFunction.of(both), "a copy leaves the line behind");
        assertTrue(ChalkPlan.leftover(both, push).isEmpty(), "and the window does not mind it");
        // Two pieces are one line.
        ChalkDrawing pieces = push.line(HOT, new Spot(5.0D, 0.0D), false).drawing().line(new Spot(5.0D, 0.0D), COLD, false).drawing();
        assertEquals(FallLine.in(both).line(), FallLine.in(marked(pieces, HOT, COLD, Sign.HEAT)).line());
        assertEquals(CircleReading.of(push), CircleReading.of(line(push, HOT, COLD, Sign.ORDER)));
    }

    @Test
    void itHelpsWithoutAPrice() {
        CircleReading said = CircleReading.of(push());
        CircleReading helped = said.supported(2);
        assertEquals(6, helped.phrases().getFirst().dots(Phrase.Question.HOW_MUCH, 4));
        assertEquals(said, helped.plain(), "what is paid for");
        assertEquals(8, said.supported(2).phrases().getFirst().dots(Phrase.Question.HOW_MUCH, 4) + 2);
        assertEquals(8, CircleReading.of(push(7)).supported(2).phrases().getFirst().dots(Phrase.Question.HOW_MUCH, 4), "never past the last dot");
        assertEquals(said, said.supported(0));
    }

    @Test
    void whatIsWrongIsSaid() {
        assertEquals(CircleReading.Problem.FALL_SIGN, CircleReading.of(line(push(), HOT, COLD, Sign.LIGHT)).trouble().problem());
        assertEquals(CircleReading.Problem.FALL_AWAY, CircleReading.of(line(push(), new Spot(7.0D, -4.0D), new Spot(7.0D, 4.0D), Sign.HEAT)).trouble().problem());
        assertEquals(CircleReading.Problem.TWO_FALLS, CircleReading.of(line(line(push(), HOT, COLD, Sign.HEAT), new Spot(-5.0D, -4.0D), new Spot(-5.0D, 4.0D), Sign.HEAT)).trouble().problem());
        assertEquals(CircleReading.Problem.FALL_ALONE, CircleReading.of(line(ChalkDrawing.EMPTY, HOT, COLD, Sign.HEAT)).trouble().problem());
        // The side of a figure that reads the place on two corners is no such line.
        ChalkDrawing state = ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.CREATURES, Sign.SWIFTNESS, Sign.HEAT, Sign.HEAT};
        for (int i = 0; i < signs.length; i++) {
            state = state.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * i / 2.0D), signs[i], 0)).drawing();
        }
        assertTrue(FallLine.in(state).lines().isEmpty() && CircleReading.of(state).found(), "" + CircleReading.of(state));
    }

    @Test
    void anEngineTakesItsColdFromThere() {
        ChalkDrawing engine = Lessons.of("engine").steps().getLast().after();
        NetworkReading alone = NetworkReading.of(engine);
        assertTrue(alone.found(), "" + alone);
        // Across a side of the hexagon, and away from its symbols.
        ChalkDrawing cooled = null;
        for (int degrees = 0; degrees < 360 && cooled == null; degrees += 15) {
            Spot in = Spot.CENTER.at(1.2D, Math.toRadians(degrees));
            Spot out = Spot.CENTER.at(6.5D, Math.toRadians(degrees));
            ChalkDrawing tried = line(engine, in, out, Sign.HEAT);
            cooled = FallLine.in(tried).line().isPresent() ? tried : null;
        }
        assertEquals(alone, NetworkReading.of(cooled));
        assertNotEquals(alone, NetworkReading.of(exchanged(cooled, Sign.ORDER)));
        assertEquals(NetworkReading.Problem.FALL_IDLE, NetworkReading.of(exchanged(cooled, Sign.ORDER)).trouble().problem());
    }

    @Test
    void whatFallsNeedsNoCold() {
        ChalkDrawing height = Lessons.of("height").steps().getLast().after();
        NetworkReading alone = NetworkReading.of(height);
        assertTrue(alone.found() && alone.errands().getFirst().drops() && alone.turning().isEmpty(), "" + alone);
        ChalkDrawing lined = FallLine.with(height, new FallLine(Sign.HEAT, new Spot(-6.0D, 0.0D), new Spot(6.0D, 0.0D))).orElse(null);
        lined = lined == null ? line(height, Spot.CENTER.at(1.2D, 0.0D), Spot.CENTER.at(6.5D, 0.0D), Sign.HEAT) : lined;
        assertEquals(NetworkReading.Problem.FALL_IDLE, NetworkReading.of(lined).trouble().problem());
    }

    /** Spark goes in where a place is asked, and comes out where none is. */
    @Test
    void aPlaceTurnsEnergyIntoMatter() {
        ChalkDrawing matter = Lessons.of("matter").steps().getLast().after();
        NetworkReading makes = NetworkReading.of(matter);
        assertTrue(makes.found() && makes.errands().getFirst().condenses() && !makes.errands().getFirst().burns(), "" + makes);
        for (Mark mark : matter.marks()) {
            matter = mark.sign() == Sign.HERE ? matter.without(mark) : matter;
        }
        NetworkReading burns = NetworkReading.of(matter);
        assertTrue(burns.found() && burns.errands().getFirst().burns() && !burns.errands().getFirst().condenses(), "" + burns);
    }

    private static ChalkDrawing exchanged(ChalkDrawing drawing, Sign sign) {
        for (Mark mark : drawing.marks()) {
            drawing = mark.sign() == Sign.HEAT ? drawing.mark(new Mark(mark.spot(), sign, 0)).drawing() : drawing;
        }
        return drawing;
    }

    private static ChalkDrawing push() {
        return push(4);
    }

    private static ChalkDrawing push(int dots) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -5.0D), false).drawing()
                .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.CREATURES, Sign.UP, Sign.IMPULSE};
        for (int i = 0; i < signs.length; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / 3.0D), signs[i], i == 2 ? dots : 0)).drawing();
        }
        return drawing;
    }

    private static ChalkDrawing line(ChalkDrawing drawing, Spot from, Spot to, Sign sign) {
        return marked(drawing.line(from, to, false).drawing(), from, to, sign);
    }

    private static ChalkDrawing marked(ChalkDrawing drawing, Spot from, Spot to, Sign sign) {
        return drawing.mark(new Mark(from, sign, 0)).drawing().mark(new Mark(to, sign, 0)).drawing();
    }

    @Test
    void theWindowFindsRoomForALine() {
        for (ChalkFunction function : List.of(ChalkFunction.FIRST, ChalkFunction.of(push()).orElseThrow())) {
            ChalkDrawing alone = function.drawing();
            ChalkDrawing drawn = FallLine.beside(alone, Sign.ORDER).orElseThrow();
            assertEquals(Sign.ORDER, FallLine.in(drawn).line().orElseThrow().sign());
            assertEquals(CircleReading.of(alone), CircleReading.of(drawn));
            assertEquals(alone, FallLine.in(drawn).rest());
        }
    }
}
