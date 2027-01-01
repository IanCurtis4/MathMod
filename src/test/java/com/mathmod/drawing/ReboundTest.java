package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReboundTest {
    private static final Spot BEHIND = new Spot(0.0D, -4.0D);
    private static final Spot VERTEX = new Spot(0.0D, -2.0D);
    private static final Curve PARABOLA = Curve.Parabola.until(Spot.CENTER, BEHIND, new Spot(Math.sqrt(32.0D), 2.0D));
    private static final Curve ELLIPSE = Curve.Ellipse.through(new Spot(-3.0D, 0.0D), new Spot(3.0D, 0.0D), BEHIND);

    private static ChalkDrawing with(ChalkDrawing drawing, Curve curve, Spot sign) {
        return drawing.curve(curve, false, ChalkColor.WHITE, false).drawing().mark(new Mark(sign, Sign.REBOUND, 0)).drawing();
    }

    /** How far from a spot a way goes by. */
    private static double misses(Spot from, double way, Spot goal) {
        return Math.abs(Math.sin(from.angleTo(goal) - way)) * from.distanceTo(goal);
    }

    @Test
    void aStraightLineTurnsLikeAWall() {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.line(new Spot(-3.0D, -3.0D), new Spot(3.0D, 3.0D), false).drawing().mark(new Mark(new Spot(3.0D, 3.0D), Sign.REBOUND, 0)).drawing();
        Rebound rebound = Rebound.in(drawing);
        Rebound.Hit hit = rebound.next(new Spot(1.0D, 4.0D), new Spot(1.0D, 0.0D), 0L).orElseThrow();
        assertTrue(hit.spot().distanceTo(new Spot(1.0D, 1.0D)) < 1.0E-9D);
        assertEquals(0.75D, hit.part(), 1.0E-9D);
        // North becomes west.
        assertEquals(-1.0D, Math.sin(hit.leaves(0.0D)), 1.0E-9D);
        assertTrue(rebound.next(new Spot(1.0D, 4.0D), new Spot(1.0D, 0.0D), 1L).isEmpty(), "once in a trip");
        assertTrue(rebound.next(new Spot(4.0D, 6.0D), new Spot(4.0D, 2.0D), 0L).isEmpty(), "past its end");
    }

    @Test
    void aParabolaGathersWhatComesStraight() {
        Rebound rebound = Rebound.in(with(ChalkDrawing.EMPTY, PARABOLA, VERTEX));
        for (double x = -5.5D; x <= 5.5D; x += 0.25D) {
            Rebound.Hit hit = rebound.next(new Spot(x, 6.0D), new Spot(x, -6.0D), 0L).orElseThrow();
            assertTrue(misses(hit.spot(), hit.leaves(0.0D), Spot.CENTER) < 0.02D, x + " misses by " + misses(hit.spot(), hit.leaves(0.0D), Spot.CENTER));
        }
    }

    @Test
    void anEllipseTakesEverythingFromOneNailToTheOther() {
        Rebound rebound = Rebound.in(with(ChalkDrawing.EMPTY, ELLIPSE, BEHIND));
        for (int i = 0; i < 60; i++) {
            double way = Math.PI * 2.0D * i / 60.0D;
            Spot nail = new Spot(-3.0D, 0.0D);
            Rebound.Hit hit = rebound.next(nail, nail.at(12.0D, way), 0L).orElseThrow();
            assertTrue(misses(hit.spot(), hit.leaves(way), new Spot(3.0D, 0.0D)) < 0.03D, way + " misses");
        }
    }

    @Test
    void aCircleSendsBackWhatComesFromItsMiddle() {
        Rebound rebound = Rebound.in(ChalkDrawing.EMPTY.circle(Spot.CENTER, BEHIND, false).drawing().mark(new Mark(BEHIND, Sign.REBOUND, 0)).drawing());
        Rebound.Hit hit = rebound.next(Spot.CENTER, new Spot(6.0D, 6.0D), 0L).orElseThrow();
        assertEquals(4.0D, hit.spot().distanceTo(Spot.CENTER), 1.0E-9D);
        assertTrue(misses(hit.spot(), hit.leaves(Spot.CENTER.angleTo(new Spot(6.0D, 6.0D))), Spot.CENTER) < 1.0E-9D);
    }

    @Test
    void aHyperbolaSendsItOnBehindTheParabola() {
        Spot through = new Spot(Math.sqrt(4.0D - 0.390625D), 0.625D);
        assertEquals(5.0D, through.distanceTo(BEHIND), 1.0E-9D);
        Curve hyperbola = Curve.Hyperbola.through(Spot.CENTER, BEHIND, through);
        Rebound rebound = Rebound.in(with(with(ChalkDrawing.EMPTY, PARABOLA, VERTEX), hyperbola, through));
        assertEquals(2, rebound.walls().size());
        for (double x : new double[]{-5.0D, -4.0D, -3.0D, -2.25D, 2.25D, 3.0D, 4.0D, 5.0D}) {
            Rebound.Hit first = rebound.next(new Spot(x, 6.0D), new Spot(x, -6.0D), 0L).orElseThrow();
            double way = first.leaves(0.0D);
            long met = 1L << first.wall();
            Rebound.Hit second = rebound.next(first.spot(), first.spot().at(12.0D, way), met).orElseThrow();
            assertTrue(first.wall() != second.wall());
            double out = second.leaves(way);
            assertTrue(misses(second.spot(), out, BEHIND) < 0.05D, x + " misses by " + misses(second.spot(), out, BEHIND));
            assertTrue(Math.cos(out - second.spot().angleTo(BEHIND)) > 0.0D, "toward it and not away");
            assertTrue(rebound.next(second.spot(), second.spot().at(12.0D, out), met | 1L << second.wall()).isEmpty(), "it goes out through the parabola");
        }
    }

    @Test
    void theSymbolChangesNothingElse() {
        ChalkDrawing push = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -5.0D), false).drawing()
                .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.CREATURES, Sign.UP, Sign.IMPULSE};
        for (int i = 0; i < 3; i++) {
            push = push.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / 3.0D), signs[i], 0)).drawing();
        }
        assertSame(push, Rebound.in(push).rest());
        ChalkDrawing turns = push.mark(new Mark(new Spot(0.0D, -5.0D), Sign.REBOUND, 0)).drawing();
        assertEquals(push, Rebound.in(turns).rest());
        assertTrue(CircleReading.of(turns).found());
        assertEquals(CircleReading.of(push), CircleReading.of(turns));
        assertEquals(NetworkReading.of(push), NetworkReading.of(turns));
        ChalkDrawing alone = with(ChalkDrawing.EMPTY, PARABOLA, VERTEX);
        assertFalse(CircleReading.of(alone).speaks());
        assertFalse(NetworkReading.of(alone).speaks());
    }
}
