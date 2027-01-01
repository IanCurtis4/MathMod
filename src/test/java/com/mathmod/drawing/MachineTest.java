package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MachineTest {
    private static Machine machine(String text) {
        Machine machine = Machine.read(text).orElseThrow();
        assertEquals(text, machine.text());
        return machine;
    }

    private static Stroke stroke(String text) {
        return machine(text).stroke(false, ChalkColor.WHITE, false).orElseThrow();
    }

    private static Curve curve(String text) {
        Curve curve = assertInstanceOf(Stroke.Bend.class, stroke(text)).curve();
        assertEquals(curve, Curve.read(curve.text()).orElseThrow());
        return curve;
    }

    private static void near(double x, double z, Spot spot) {
        assertTrue(spot.distanceTo(new Spot(x, z)) < 1.0E-6D, () -> spot + " is not at " + x + " " + z);
    }

    @Test
    void aRollerThatNobodyPushesGoesStraight() {
        Stroke.Line line = assertInstanceOf(Stroke.Line.class, stroke("both e=p8"));
        near(-8, 0, line.from());
        near(8, 0, line.to());
        line = assertInstanceOf(Stroke.Line.class, stroke("ahead n=p3 e=p4"));
        near(0, 0, line.from());
        near(4, -3, line.to());
        assertInstanceOf(Stroke.Line.class, stroke("both e=p-8"));
    }

    @Test
    void aRollerThatAnotherOnePushesDrawsTheSameAsTheString() {
        Curve curve = curve("both n=p0,p4 e=p8");
        for (double crank : new double[]{-1, -0.5, 0, 0.3, 1}) {
            near(8 * crank, -4 * crank * crank, curve.at((crank + 1) / 2));
        }
        // z = -x^2 / 16 has its nail 4 blocks before its lowest place, and the line as far behind it.
        Curve string = new Curve.Parabola(new Spot(0, -4), new Spot(0, 4), 8);
        for (int i = 0; i <= 20; i++) {
            assertTrue(string.trace().distanceTo(curve.at(i / 20.0D)) < 1.0E-6D);
        }
        assertFalse(curve.closed());
    }

    @Test
    void aRollerThatItsOwnWayPushesGrows() {
        Curve curve = curve("both n=t8 e=p8");
        near(-8, 4 - 4 * Math.exp(-2), curve.at(0));
        // It leaves the drawing where it is 8 blocks away, and the curve ends there.
        Spot end = curve.at(1);
        assertEquals(-8, end.z(), 1.0E-5D);
        assertEquals(8 * Math.log(3) / 2, end.x(), 1.0E-5D);
    }

    @Test
    void oneHoleSeenFromTwoSidesIsACircle() {
        Stroke.Circle circle = assertInstanceOf(Stroke.Circle.class, stroke("both n=w5e e=w5e"));
        assertEquals(5, circle.radius(), 1.0E-9D);
        assertTrue(circle.center().same(Spot.CENTER));
        // Twice as fast is the same circle.
        assertEquals(5, assertInstanceOf(Stroke.Circle.class, stroke("both n=w5e,p2 e=w5e,p2")).radius(), 1.0E-9D);
        Curve oval = curve("both n=w3e e=w6e");
        assertTrue(oval.closed());
        assertTrue(oval.trace().reaches());
        assertEquals(6, oval.trace().reach(Math.PI / 2), 1.0E-6D);
        assertEquals(3, oval.trace().reach(0), 1.0E-6D);
    }

    @Test
    void aHoleOnItsWayAheadIsAWave() {
        Curve wave = curve("both n=w3e,p2 e=p8");
        for (double crank : new double[]{-1, -0.75, 0, 0.25, 0.9}) {
            near(8 * crank, 3 * Math.sin(2 * Math.PI * crank), wave.at((crank + 1) / 2));
        }
        assertFalse(wave.trace().reaches());
    }

    @Test
    void twoWheelsThatTurnUnlikeCloseAKnot() {
        Curve knot = curve("both n=w6e,p2 e=w6n,p3");
        assertTrue(knot.closed());
        assertFalse(knot.trace().reaches());
        assertTrue(knot.at(0).distanceTo(knot.at(1)) < 1.0E-6D);
        // What only goes there and back is drawn once.
        assertInstanceOf(Stroke.Line.class, stroke("both e=w6e"));
        Curve arc = curve("both n=w6n,p2 e=w6e");
        assertFalse(arc.closed());
        assertEquals(12, Math.abs(arc.at(0).x() - arc.at(1).x()), 1.0E-6D);
    }

    @Test
    void anArmThatTurnsMakesASpiral() {
        Curve spiral = curve("ahead e=p8 u=p4");
        for (double moment : new double[]{0, 0.1, 0.5, 1}) {
            near(8 * moment * Math.cos(4 * Math.PI * moment), 8 * moment * Math.sin(4 * Math.PI * moment), spiral.at(moment));
        }
    }

    @Test
    void aCutEdgeDrawsTheGraphOfItsCipher() {
        Curve graph = curve("both n=c012343210 e=p8");
        for (int block = -8; block <= 8; block++) {
            near(block, -new int[]{0, 1, 2, 3, 4, 3, 2, 1, 0}[Math.abs(block)], graph.at((block + 8) / 16.0D));
        }
        // And it can push the roller of a plate, or be turned by one.
        curve("both n=p0,c012343210 e=p8");
        curve("both n=c012343210,w8e e=p8");
    }

    @Test
    void aTurnedMachineDrawsTheTurnedCurve() {
        for (String text : List.of("both n=w3e,p2 e=p8", "ahead e=p8 u=p4", "both s=t2 w=p5", "both n=w6e,p2 e=w6n,p3", "ahead e=p3 u=w2e")) {
            Curve curve = curve(text);
            for (int quarters = 1; quarters < 4; quarters++) {
                Curve turned = curve.turned(quarters);
                Spot from = curve.at(0.3);
                for (int i = 0; i < quarters; i++) {
                    from = new Spot(-from.z(), from.x());
                }
                Spot goal = from;
                // A closed one may start somewhere else.
                assertTrue(turned.trace().distanceTo(goal) < 1.0E-5D, text);
                assertEquals(curve.trace().length(), turned.trace().length(), 1.0E-5D);
            }
            assertTrue(curve.same(curve.turned(4)));
            assertFalse(curve.same(curve.turned(1)), text);
        }
    }

    @Test
    void nothingIsDrawnWhenTheChalkStandsStillOrIsOutside() {
        for (String text : List.of("both", "both e=p0", "both u=p3", "both e=w0e", "both e=w6e w=w6w", "both e=p8 u=t8,t8")) {
            assertTrue(machine(text).stroke(false, ChalkColor.WHITE, false).isEmpty(), text);
        }
        for (String wrong : List.of("", "side e=p8", "both e=p9", "both e=p8 e=p8", "both x=p8", "both e=", "both e=c123", "both e=w3", "both e=p1,p1,p1,p1,p1,p1,p1,p1,p1")) {
            assertTrue(Machine.read(wrong).isEmpty(), wrong);
            assertTrue(Curve.read("traced " + wrong).isEmpty(), wrong);
        }
    }

    @Test
    void everyMachineHasAWayThatCanBeMeasured() {
        for (String row : List.of("p8", "p-3", "t4", "t-4", "p0,w6n", "w4s,w3e", "w5n,p0,p6", "p2,t1,p3", "c888000888", "t1,t1,t1,t1")) {
            for (String up : List.of("", " u=p1", " u=w1n", " u=t1")) {
                Stroke stroke = machine("both e=" + row + " s=p2" + up).stroke(false, ChalkColor.WHITE, false).orElse(null);
                if (stroke instanceof Stroke.Bend bend) {
                    double length = bend.length();
                    assertTrue(Double.isFinite(length) && length > 0, row + up);
                    assertTrue(bend.curve().trace().extent() <= ChalkDrawing.UNITS + 1.0E-4D, row + up);
                    assertTrue(bend.distanceTo(bend.curve().trace().on(0.4)) < 1.0E-4D, row + up);
                    DrawnPixels.cells(stroke);
                }
            }
        }
    }
}
