package com.mathmod.drawing;

import com.mathmod.guide.Lessons;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurveTest {
    private static final Spot WEST = new Spot(-3.0D, 0.0D);
    private static final Spot EAST = new Spot(3.0D, 0.0D);
    private static final Curve.Ellipse ELLIPSE = Curve.Ellipse.through(WEST, EAST, new Spot(0.0D, -4.0D));

    private static ChalkDrawing with(Curve... curves) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY;
        for (Curve curve : curves) {
            ChalkDrawing.Drawn drawn = drawing.curve(curve, false, ChalkColor.WHITE, false);
            assertNull(drawn.problem());
            drawing = drawn.drawing();
        }
        return drawing;
    }

    private static ChalkDrawing push(ChalkDrawing around, Sign where) {
        ChalkDrawing drawing = around.figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.CREATURES, where, Sign.IMPULSE};
        for (int i = 0; i < 3; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / 3.0D), signs[i], 0)).drawing();
        }
        return drawing;
    }

    @Test
    void theStringIsAlwaysAsLong() {
        assertEquals(10.0D, ELLIPSE.string(), 1.0E-9D);
        assertEquals(4.0D, ELLIPSE.halfWidth(), 1.0E-9D);
        for (int i = 0; i < 50; i++) {
            Spot spot = ELLIPSE.at(i / 50.0D);
            assertEquals(10.0D, spot.distanceTo(WEST) + spot.distanceTo(EAST), 1.0E-9D);
        }
        // Ramanujan's second formula is exact far past this here.
        assertEquals(28.361668D, ELLIPSE.trace().length(), 1.0E-3D);
    }

    @Test
    void itSaysHowFarInEachDirection() {
        CurveTrace trace = ELLIPSE.trace();
        assertTrue(trace.reaches());
        for (int i = 0; i < 36; i++) {
            double angle = i * Math.PI / 18.0D;
            double reach = 1.0D / Math.hypot(Math.sin(angle) / 5.0D, Math.cos(angle) / 4.0D);
            assertEquals(reach, trace.reach(angle), 1.0E-6D);
        }
        assertEquals(4.0D, trace.nearest(), 1.0E-6D);
        assertEquals(5.0D, trace.farthest(), 1.0E-6D);
    }

    @Test
    void oneThatIsNotAroundTheAnchorIsOnlyAPath() {
        Curve aside = Curve.Ellipse.through(new Spot(2.0D, 0.0D), new Spot(5.0D, 0.0D), new Spot(3.0D, 2.0D));
        assertFalse(aside.trace().reaches());
        CircleReading reading = CircleReading.of(push(with(aside), Sign.UP));
        assertTrue(reading.found() && reading.outline().isEmpty() && reading.until() == 0.0D, () -> reading.toString());
        // With the Anchor for a nail it is around it, and no longer as far on both sides.
        Curve nailed = Curve.Ellipse.through(Spot.CENTER, EAST, new Spot(4.0D, 0.0D));
        assertEquals(4.0D, nailed.trace().reach(Math.PI / 2.0D), 1.0E-6D);
        assertEquals(1.0D, nailed.trace().reach(-Math.PI / 2.0D), 1.0E-6D);
    }

    @Test
    void theOuterAndTheInnerOneAreRead() {
        CircleReading alone = CircleReading.of(push(with(ELLIPSE), Sign.UP));
        assertTrue(alone.found() && alone.outline().outer().same(ELLIPSE) && alone.outline().inner() == null);
        assertEquals(5.0D, alone.until(), 1.0E-6D);
        assertEquals(0.0D, alone.from());
        assertTrue(alone.outline().holds(4.9D, 0.0D, 0.0D) && !alone.outline().holds(0.0D, 0.0D, 4.1D));
        CircleReading both = CircleReading.of(push(with(ELLIPSE).circle(Spot.CENTER, new Spot(0.0D, -7.0D), false).drawing(), Sign.UP));
        assertTrue(both.found() && both.outline().inner().same(ELLIPSE) && both.outline().outer() == null);
        assertEquals(7.0D, both.until(), 1.0E-6D);
        assertEquals(4.0D, both.from(), 1.0E-6D);
        assertTrue(both.outline().holds(0.0D, 0.0D, 4.1D) && !both.outline().holds(4.9D, 0.0D, 0.0D));
    }

    @Test
    void aTextSaysTheSameCurve() {
        assertTrue(Curve.read(ELLIPSE.text()).orElseThrow().equals(ELLIPSE));
        assertEquals(ELLIPSE, Curve.Ellipse.through(EAST, WEST, new Spot(0.0D, 4.0D)), "the first nail makes no difference");
        for (String wrong : List.of("", "ellipse", "ellipse 0 0 1 0", "ellipse 0 0 1 0 NaN", "ellipse 0 0 1 0 1e9", "ellipse 0 0 3 0 2", "circle 0 0 1 0 5", "ellipse a b c d e")) {
            assertTrue(Curve.read(wrong).isEmpty(), wrong);
        }
    }

    @Test
    void crossingsAreExactAndBecomeSpots() {
        ChalkDrawing drawing = with(ELLIPSE).line(new Spot(-8.0D, 0.0D), new Spot(8.0D, 0.0D), false).drawing();
        assertTrue(ChalkDrawing.nearest(drawing.spots(), new Spot(5.02D, 0.0D), 0.1D).orElseThrow().same(new Spot(5.0D, 0.0D)));
        ChalkDrawing round = with(ELLIPSE).circle(Spot.CENTER, new Spot(0.0D, -4.5D), false).drawing();
        long on = round.spots().stream().filter(spot -> Math.abs(spot.distanceTo(Spot.CENTER) - 4.5D) < 1.0E-5D && ELLIPSE.trace().distanceTo(spot) < 1.0E-5D).count();
        assertEquals(4, on);
        Curve other = Curve.Ellipse.through(new Spot(0.0D, -3.0D), new Spot(0.0D, 3.0D), new Spot(4.0D, 0.0D));
        List<Spot> shared = ELLIPSE.trace().crossings(new Stroke.Bend(other, false));
        assertEquals(4, shared.size(), shared::toString);
        shared.forEach(spot -> assertEquals(Math.abs(spot.x()), Math.abs(spot.z()), 1.0E-5D));
    }

    @Test
    void theSameCurveTwiceIsRefused() {
        assertEquals(ChalkDrawing.Problem.ALREADY_THERE, with(ELLIPSE).curve(ELLIPSE, false, ChalkColor.WHITE, false).problem());
        assertEquals(ChalkDrawing.Problem.TOO_SMALL, ChalkDrawing.EMPTY.curve(Curve.Ellipse.through(WEST, EAST, new Spot(1.0D, 0.0D)), false, ChalkColor.WHITE, false).problem());
        assertEquals(ChalkDrawing.Problem.TOO_FAR, ChalkDrawing.EMPTY.curve(Curve.Ellipse.through(WEST, EAST, new Spot(8.6D, 0.0D)), false, ChalkColor.WHITE, false).problem());
    }

    @Test
    void aRefinedChordStaysOnTheCurve() {
        CircleReading reading = CircleReading.of(Lessons.of("bend").steps().getLast().after());
        Chord chord = reading.phrases().getFirst().chord().orElseThrow();
        assertTrue(chord.each() && chord.refined() && chord.curve().same(ELLIPSE));
        Spot at = new Spot(0.0D, -4.0D);
        double went = 0.0D;
        double farthest = 0.0D;
        for (int i = 0; i < 2000; i++) {
            at = at.at(0.05D, chord.direction(at).orElseThrow());
            went += 0.05D;
            farthest = Math.max(farthest, ELLIPSE.trace().distanceTo(at));
        }
        assertTrue(farthest < 0.3D, "it left the curve by " + farthest);
        assertTrue(went > 3 * ELLIPSE.trace().length());
    }

    @Test
    void aParabolaIsAsFarFromTheNailAsFromTheLine() {
        Spot foot = new Spot(0.0D, -4.0D);
        Curve curve = Curve.Parabola.until(Spot.CENTER, foot, new Spot(5.0D, 3.0D));
        for (Spot spot : curve.trace().along(0.25D)) {
            assertEquals(spot.distanceTo(Spot.CENTER), spot.z() + 4.0D, 1.0E-9D, spot::toString);
        }
        assertTrue(Math.abs(Math.abs(curve.at(0.0D).x()) - 5.0D) < 1.0E-9D && Math.abs(curve.at(0.0D).x() + curve.at(1.0D).x()) < 1.0E-9D, "as far to both sides");
        Curve whole = Curve.Parabola.until(Spot.CENTER, foot, new Spot(0.0D, 2.0D));
        assertTrue(whole.trace().extent() > 7.99D && whole.trace().extent() <= 8.0D + 1.0E-9D, "on to the edge of the drawing: " + whole.trace().extent());
        assertEquals(ChalkDrawing.Problem.TOO_SMALL, ChalkDrawing.EMPTY.curve(Curve.Parabola.until(foot, foot, new Spot(5.0D, 3.0D)), false, ChalkColor.WHITE, false).problem());
    }

    @Test
    void aHyperbolaKeepsTheDifference() {
        for (Spot through : List.of(new Spot(0.0D, -2.0D), new Spot(0.0D, 2.0D), new Spot(2.0D, -4.0D), new Spot(-5.0D, -1.0D))) {
            Spot high = new Spot(0.0D, -4.0D);
            Spot low = new Spot(0.0D, 4.0D);
            Curve.Hyperbola curve = Curve.Hyperbola.through(high, low, through);
            double more = Math.abs(high.distanceTo(through) - low.distanceTo(through));
            assertEquals(curve, Curve.Hyperbola.through(low, high, through));
            assertTrue(curve.trace().distanceTo(through) < 1.0E-6D, through::toString);
            for (Spot spot : curve.trace().along(0.25D)) {
                assertEquals(more, spot.distanceTo(curve.far()) - spot.distanceTo(curve.near()), 1.0E-9D);
            }
        }
        for (Spot even : List.of(new Spot(3.0D, 0.0D), new Spot(0.0D, -6.0D))) {
            assertEquals(ChalkDrawing.Problem.TOO_SMALL, ChalkDrawing.EMPTY.curve(Curve.Hyperbola.through(new Spot(0.0D, -4.0D), new Spot(0.0D, 4.0D), even), false, ChalkColor.WHITE, false).problem());
        }
    }

    @Test
    void openCurvesAreReadTurnedAndOnlyPaths() {
        Curve parabola = Curve.Parabola.until(Spot.CENTER, new Spot(0.0D, -4.0D), new Spot(5.0D, 3.0D));
        Curve hyperbola = Curve.Hyperbola.through(new Spot(0.0D, -4.0D), new Spot(0.0D, 4.0D), new Spot(0.0D, -2.0D));
        for (Curve curve : List.of(parabola, hyperbola)) {
            assertEquals(curve, Curve.read(curve.text()).orElseThrow());
            assertFalse(curve.trace().reaches());
            assertTrue(curve.turned(1).turned(3).same(curve));
            assertTrue(curve.turned(1).trace().distanceTo(new Spot(-curve.at(0.2D).z(), curve.at(0.2D).x())) < 1.0E-6D);
        }
        for (String wrong : List.of("parabola 0 0 0 0 5", "parabola 0 0 0 -4 0", "parabola 0 0 0 -4", "hyperbola 0 -4 0 4 9 3", "hyperbola 0 -4 0 4 4", "hyperbola 0 -4 0 4 4 NaN")) {
            assertTrue(Curve.read(wrong).isEmpty(), wrong);
        }
    }

    @Test
    void whoeverFollowsAnOpenCurveStopsAtItsEnd() {
        Curve curve = Curve.Parabola.until(Spot.CENTER, new Spot(0.0D, -4.0D), new Spot(5.0D, 3.0D));
        Chord chord = Chord.between(curve, curve.at(0.0D), curve.at(1.0D), true, true).orElseThrow();
        assertTrue(chord.valid());
        Spot at = curve.at(0.1D);
        int steps = 0;
        while (chord.direction(at).isPresent() && steps++ < 2000) {
            at = at.at(0.05D, chord.direction(at).orElseThrow());
            assertTrue(curve.trace().distanceTo(at) < 0.3D, at::toString);
        }
        assertTrue(at.distanceTo(curve.at(1.0D)) < 0.3D, "it ends where the curve ends: " + at);
        assertEquals(1.0D, Chord.between(curve, curve.at(1.0D), curve.at(0.0D), false, false).orElseThrow().from(), 1.0E-6D);
    }

    @Test
    void theLessonFindsPlacesOfTheParabolaFirst() {
        for (String id : List.of("parabola", "hyperbola")) {
            ChalkDrawing done = Lessons.of(id).steps().getLast().after();
            Curve curve = DrawnFigures.curves(done).getFirst();
            List<Spot> places = id.equals("parabola") ? List.of(new Spot(0.0D, -2.0D), new Spot(4.0D, 0.0D), new Spot(-4.0D, 0.0D), new Spot(Math.sqrt(32.0D), 2.0D))
                    : List.of(new Spot(0.0D, -2.0D), new Spot(Math.sqrt(15.0D), -3.0D), new Spot(6.0D, -4.0D));
            places.forEach(place -> assertTrue(curve.trace().distanceTo(place) < 1.0E-5D, id + place));
            assertEquals(id, Lessons.like("", done).id());
        }
    }

    @Test
    void theWindowDoesNotLoseACurve() {
        assertTrue(ChalkFunction.of(push(with(ELLIPSE), Sign.UP)).isEmpty());
        assertTrue(ChalkFunction.of(push(ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -5.0D), false).drawing(), Sign.UP)).isPresent());
    }
}
