package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RollingTest {
    private static Spot east(double blocks) {
        return new Spot(blocks, 0.0D);
    }

    private static ChalkDrawing ring(double radius) {
        return ChalkDrawing.EMPTY.circle(Spot.CENTER, east(radius), true).drawing();
    }

    private static Stroke draws(double ring, double wheel, double hole) {
        Rolling.Laid laid = Rolling.lay(ring(ring), east(ring), east(wheel));
        assertNull(laid.problem());
        return laid.rolling().stroke(east(hole), false, ChalkColor.WHITE, false).orElseThrow();
    }

    private static Curve curve(Stroke stroke) {
        return ((Stroke.Bend) stroke).curve();
    }

    @Test
    void eightAndThreeMeetAfterThreeLaps() {
        Rolling rolling = Rolling.lay(ring(8.0D), east(8.0D), east(5.0D)).rolling();
        assertEquals(List.of(3, 8), List.of(rolling.laps(), rolling.parts()));
        assertTrue(rolling.inside());
        Curve.Wheels star = (Curve.Wheels) curve(draws(8.0D, 5.0D, 7.0D));
        assertEquals(List.of(3, 8), List.of(star.laps(), star.points()));
        for (int i = 0; i < 8; i++) {
            assertTrue(star.trace().distanceTo(Spot.CENTER.at(7.0D, Math.PI / 4.0D * i)) < Spot.SAME, "a point for each part of the ring");
        }
        assertFalse(star.trace().reaches());
        assertTrue(star.at(1.0D).same(star.at(0.0D)));
    }

    /** The teeth never slip: the rim goes as far along the ring as along the wheel. */
    @Test
    void theChalkStandsStillWhereItTouchesTheRing() {
        for (double middle : new double[]{5.0D, 11.0D}) {
            Rolling rolling = Rolling.lay(ring(8.0D), east(8.0D), east(middle)).rolling();
            Spot hole = east(8.0D);
            double tiny = 1.0E-5D;
            assertTrue(rolling.chalk(hole, tiny).distanceTo(rolling.chalk(hole, 0.0D)) < 1.0E-6D);
            for (int i = 0; i < 20; i++) {
                assertEquals(rolling.radius(), rolling.wheel(i / 20.0D).distanceTo(rolling.chalk(hole, i / 20.0D)), 1.0E-9D);
                assertEquals(middle, rolling.wheel(i / 20.0D).distanceTo(Spot.CENTER), 1.0E-9D);
            }
        }
    }

    @Test
    void halfARingDrawsTheEllipseOfTheString() {
        Curve ellipse = curve(draws(8.0D, 4.0D, 6.0D));
        assertInstanceOf(Curve.Ellipse.class, ellipse);
        // From the middle six blocks one way and two the other.
        double nail = Math.sqrt(32.0D);
        assertTrue(ellipse.same(Curve.Ellipse.through(east(-nail), east(nail), new Spot(0.0D, 2.0D))));
        Rolling rolling = Rolling.lay(ring(8.0D), east(8.0D), east(4.0D)).rolling();
        Spot aside = new Spot(3.0D, 2.0D);
        Curve turned = curve(rolling.stroke(aside, false, ChalkColor.WHITE, false).orElseThrow());
        for (int i = 0; i < 30; i++) {
            assertTrue(turned.trace().distanceTo(rolling.chalk(aside, i / 30.0D)) < Spot.SAME, "also with a hole beside the line");
        }
    }

    @Test
    void atTheRimOfThatWheelTheChalkGoesStraight() {
        Stroke.Line line = (Stroke.Line) draws(8.0D, 4.0D, 8.0D);
        assertEquals(16.0D, line.length(), 1.0E-9D);
        assertInstanceOf(Stroke.Circle.class, draws(8.0D, 5.0D, 5.0D));
    }

    /** Two equal wheels, and then a three-pointed one inside. Both go around the Anchor once. */
    @Test
    void oneLapAroundTheAnchorSaysHowFar() {
        Curve heart = curve(draws(2.0D, 4.0D, 2.0D));
        assertTrue(heart.trace().reaches());
        assertEquals(6.0D, heart.trace().farthest(), 1.0E-6D);
        assertEquals(2.0D, heart.trace().nearest(), 1.0E-6D);
        assertEquals(8.0D * 4.0D, heart.trace().length(), 1.0E-2D, "a cardioid is as long as sixteen radii of its wheels");
        Curve three = curve(draws(6.0D, 4.0D, 6.0D));
        assertTrue(three.trace().reaches());
        assertEquals(3, ((Curve.Wheels) three).points());
    }

    @Test
    void whatDoesNotFitSaysWhy() {
        ChalkDrawing ring = ring(8.0D);
        assertEquals(Rolling.Problem.NO_RING, Rolling.lay(ring, east(7.0D), east(5.0D)).problem());
        assertEquals(Rolling.Problem.OFF_LINE, Rolling.lay(ring, east(8.0D), new Spot(0.0D, 5.0D)).problem());
        assertEquals(Rolling.Problem.OFF_LINE, Rolling.lay(ring, east(8.0D), Spot.CENTER).problem());
        assertEquals(Rolling.Problem.OFF_LINE, Rolling.lay(ring, east(8.0D), east(-3.0D)).problem());
        assertEquals(Rolling.Problem.NO_TEETH, Rolling.lay(ring, east(8.0D), east(8.0D - Math.sqrt(2.0D))).problem());
        assertTrue(Rolling.lay(ring, east(8.0D), east(5.0D)).rolling().stroke(east(1.0D), false, ChalkColor.WHITE, false).isEmpty(), "no hole beside the wheel");
    }

    /** A wheel of three in a ring of eight and one of five draw the same one at the rim. */
    @Test
    void theShapeCountsAndNotTheWheel() {
        Curve one = curve(draws(8.0D, 5.0D, 8.0D));
        Curve other = curve(draws(8.0D, 3.0D, 8.0D));
        assertTrue(one.same(other) && other.same(one));
        assertFalse(one.same(curve(draws(8.0D, 5.0D, 7.0D))));
        Rolling later = Rolling.lay(ring(8.0D), new Spot(0.0D, 8.0D), new Spot(0.0D, 5.0D)).rolling();
        assertTrue(one.same(curve(later.stroke(new Spot(0.0D, 8.0D), false, ChalkColor.WHITE, false).orElseThrow())), "started at another tooth");
        for (int quarters = 0; quarters < 4; quarters++) {
            assertTrue(one.same(one.turned(quarters)), "eight points look the same after a quarter");
        }
        Curve heart = curve(draws(2.0D, 4.0D, 2.0D));
        assertFalse(heart.same(heart.turned(1)));
        assertTrue(heart.same(heart.turned(1).turned(3)));
    }

    @Test
    void itIsReadFromItsText() {
        Curve star = curve(draws(8.0D, 5.0D, 7.0D));
        assertEquals(star, Curve.read(star.text()).orElseThrow());
        for (String wrong : List.of("wheels", "wheels 0 0", "wheels 0 0 3 5 0", "wheels 0 0 3 5 0 3 1 0", "wheels 0 0 3 5 0 99 1 0", "wheels 0 0 0 5 0 1 1 0", "wheels 0 0 3 5 0 1 NaN 0")) {
            assertTrue(Curve.read(wrong).isEmpty(), wrong);
        }
    }

    /** Every wheel with whole blocks, in a ring that fills the floor. */
    @Test
    void everyWheelOnWholeBlocksFitsAndIsPaintedInTime() {
        long start = System.nanoTime();
        Set<String> seen = new HashSet<>();
        for (int middle = 1; middle < 8; middle++) {
            for (int hole = middle; hole <= 8; hole++) {
                Stroke stroke = draws(8.0D, middle, hole);
                ChalkDrawing.Drawn drawn = ring(8.0D).stroke(stroke);
                assertNull(drawn.problem(), () -> "" + stroke);
                assertFalse(DrawnPixels.chalk(drawn.drawing()).isEmpty());
                assertFalse(drawn.drawing().spots().isEmpty());
                seen.add(stroke.toString());
            }
        }
        double each = (System.nanoTime() - start) / 1.0E6D / seen.size();
        assertTrue(each < 150.0D, () -> "milliseconds for each: " + each);
        System.out.println("Wheel curves, milliseconds for each: " + each);
    }

    /** Somebody who walks over a crossing goes on, also when the other way is a little nearer. */
    @Test
    void whoWalksGoesStraightOnWhereItCrosses() {
        Curve star = curve(draws(8.0D, 5.0D, 7.0D));
        Chord path = new Chord(0, 0.0D, 0.0D, 0.25D, true, true, star);
        CurveTrace trace = star.trace();
        Spot place = star.at(0.02D);
        Spot going = Spot.CENTER;
        double went = 0.0D;
        double last = trace.share(place);
        double step = 0.15D;
        for (int i = 0; i < trace.length() / step * 1.1D; i++) {
            double angle = path.direction(place, going).orElseThrow();
            // It slides a little, as on a floor, so it is never quite on the line.
            going = new Spot(going.x() * 0.5D + Math.sin(angle) * step * 0.5D, going.z() * 0.5D - Math.cos(angle) * step * 0.5D);
            place = new Spot(place.x() + going.x(), place.z() + going.z());
            double share = trace.share(place, going, 1.0D);
            double part = Math.IEEEremainder(share - last, 1.0D);
            assertTrue(Math.abs(part) < 0.03D, "never to another piece: " + part);
            went += part;
            last = share;
            assertTrue(trace.distanceTo(place) < 0.6D);
        }
        assertTrue(went > 0.95D, "all of it: " + went);
    }
}
