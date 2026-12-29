package com.mathmod.great;

import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Shape;
import com.mathmod.great.GreatProfile.Cell;
import com.mathmod.great.GreatProfile.Drawn;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotionTest {
    private static final GreatFigure FLOOR = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(10, 0));
    /** A circle of radius 1, five blocks from the axis and three over the Anchor. */
    private static final GreatProfile RING = GreatProfile.free(true, Outline.ring(5, 3, 1, false));
    private static final double AROUND = Math.PI * 2.0D;

    private static GreatProfile ring(GreatProfile before, double across, double up) {
        return GreatProfile.aimedRing(before, 0.0D, 1.0D, 10.0D, across, up, -10.0D, 40.0D).orElseThrow();
    }

    /** @param up blocks over the Anchor */
    private static GreatProfile moved(GreatProfile before, boolean twists, double across, double up) {
        return GreatProfile.aimedMotion(before, twists, 0.0D, 1.0D, 10.0D, across, up - 1.0D, -10.0D, 40.0D).orElseThrow();
    }

    @Test
    void aCircleBesideTheAxisIsARing() {
        GreatProfile waits = ring(null, -5.0D, 2.0D);
        assertTrue(waits.free().waits() && waits.free().open());
        GreatProfile ring = ring(waits, -6.0D, 2.0D);
        assertEquals(RING, ring);
        assertTrue(ring.closes() && ring.free().loop() && ring.free().fits());
        assertEquals(2.0D * Math.PI * Math.PI * 5.0D, ring.volume(), 5.0D);
        assertEquals(4.0D * Math.PI * Math.PI * 5.0D, ring.surface(), 6.0D);
        assertTrue(ring.away(5.0D, 3.0D) < 0.0D && ring.away(-5.0D, 3.0D) < 0.0D && ring.away(0.0D, 3.0D) > 3.0D);
        assertEquals(2, ring(waits, -7.4D, 2.0D).free().corners().get(1).bend() / 2, "as large as it can be");
        assertTrue(ring.cells(Drawn.FIRST).stream().allMatch(cell -> cell.across() < 0) && ring.cells().contains(new Cell(6, 3)));
        for (int cut = 0; cut < ring.cuts(); cut++) {
            double[] from = ring.at(cut, 0.0D);
            double[] to = ring.at(cut + 1, 0.0D);
            assertEquals(ring.gap(cut), Math.hypot(from[0] - to[0], from[1] - to[1]) > 2.0D, "cut " + cut);
            double[] out = ring.at(cut, 0.25D);
            assertTrue(ring.away(out[0], out[1]) > 0.15D, "cut " + cut);
        }
    }

    @Test
    void aRulerDrawsBesideTheAxisToo() {
        GreatProfile corner = null;
        for (double[] place : new double[][]{{-3.0D, 0.0D}, {-3.0D, 4.0D}, {-6.0D, 4.0D}}) {
            corner = GreatProfile.aimedCorner(corner, corner == null, 0.0D, 1.0D, 10.0D, place[0], place[1], -10.0D, 40.0D).orElseThrow();
        }
        assertTrue(corner.closes() && corner.free().open());
        // It goes around with the clock, and its way out is still out.
        double[] out = corner.free().outward(4.0D, 6.0D);
        assertTrue(out[1] > 0.99D);
        corner = GreatProfile.aimedCorner(corner, false, 0.0D, 1.0D, 10.0D, -3.0D, 0.0D, -10.0D, 40.0D).orElseThrow();
        assertTrue(corner.closes() && !corner.free().open() && corner.free().loop());
        assertEquals(6.0D, corner.free().area(), 1.0E-9D);
    }

    @Test
    void theSamePlaceAgainIsOneMoreTurn() {
        GreatProfile once = moved(RING, false, 5.0D, 7.0D);
        assertEquals(new Motion(1, 0, 4, 0), once.motion());
        GreatProfile thrice = moved(moved(once, false, 5.0D, 7.0D), false, -5.0D, 7.0D);
        assertEquals(new Motion(3, 0, 4, 0), thrice.motion());
        assertEquals(new Motion(3, 0, 4, 1), moved(thrice, true, 0.0D, 9.0D).motion());
        assertEquals(new Motion(1, 2, 0, 0), moved(thrice, false, 7.0D, 3.0D).motion(), "another place starts again");
        assertEquals(Motion.NONE, moved(once, false, 5.0D, 3.0D).motion(), "and where it is already, it only turns");
        assertFalse(RING.moving(new Motion(3, -2, 0, 0)).passes(), "never through the axis");
        assertTrue(RING.moving(new Motion(3, -1, 0, 0)).passes());
    }

    @Test
    void aHelixIsWhereItsMiddleGoes() {
        GreatShell helix = new GreatShell(RING.moving(new Motion(3, 0, 4, 0)).with(Drawn.SECOND), 6.0D);
        for (double turned = 0.0D; turned <= 3.0D; turned += 0.125D) {
            double x = Math.cos(turned * AROUND) * 5.0D;
            double z = Math.sin(turned * AROUND) * 5.0D;
            assertTrue(helix.holds(x, 3.0D + 4.0D * turned, z), "after " + turned);
            assertTrue(turned == 2.5D || turned < 2.5D == helix.holds(-x, 5.0D + 4.0D * turned, -z), "half a turn later it is 2 higher");
            assertFalse(helix.holds(x, 5.0D + 4.0D * turned, z) && turned < 2.9D && turned > 0.1D, "between two turns there is air: " + turned);
        }
        assertFalse(helix.holds(5.0D, 3.0D, -0.6D) || helix.holds(5.0D, 15.0D, 0.6D), "it has two ends");
        double[] out = helix.outward(0.0D, 4.0D, 5.0D + 0.9D);
        assertTrue(out[2] > 0.9D && Math.abs(out[0]) < 0.3D, "out is away from the tube");
        double[] in = helix.outward(0.0D, 4.0D, 5.0D - 0.9D);
        assertTrue(in[2] < -0.9D, "and on its inner side, toward the axis");
        // A tube around a way of three turns, and its two ends.
        double way = 3.0D * Math.hypot(AROUND * 5.0D, 4.0D);
        assertEquals(way * AROUND + AROUND, helix.perHour(1.0D) * 4.0D * Math.PI, way * 0.2D);
        GreatShell both = new GreatShell(RING.moving(new Motion(3, 0, 4, 0)).with(Drawn.ALL), 6.0D);
        assertEquals(2.0D, both.perHour(1.0D) / helix.perHour(1.0D), 0.05D, "two arms make two of them");
        assertTrue(both.holds(-5.0D, 3.0D, 0.0D) && !helix.holds(-5.0D, 3.0D, 0.0D));
    }

    @Test
    void turnsThatCoverEachOtherCostOnce() {
        GreatProfile screw = GreatProfile.box(true, 4, 8).with(Drawn.SECOND);
        double still = GreatShell.solid(screw).perHour(1.0D);
        double risen = GreatShell.solid(screw.moving(new Motion(4, 0, 1, 0))).perHour(1.0D);
        // Four blocks higher and not four times as much.
        assertTrue(risen > still && risen < still * 2.0D, still + " and " + risen);
    }

    @Test
    void itNeverGoesFartherThanAnyOther() {
        GreatShell shell = GreatShell.of(RING.moving(new Motion(8, 0, 8, 0)), FLOOR);
        assertTrue(shell.along(0.5D, 8.0D, shell.reach())[1] <= com.mathmod.tables.Ranges.GREAT_REACH.count() + 1.0D);
        assertEquals(6.0D * 10.0D, GreatShell.of(RING.moving(new Motion(1, 0, 4, 0)), FLOOR).widest(), 0.5D);
    }

    @Test
    void bothDrillsGoByTheSameRule() {
        Gallery gallery = new Gallery(16.0D, 40.0D, 4.0D, 0.0D);
        Motion spiral = new Motion(6, 4, 0, 0);
        for (double turned = 0.0D; turned < 6.0D; turned += 0.3D) {
            assertEquals(16.0D + spiral.away(turned), gallery.away(turned * AROUND), 1.0E-9D);
            assertEquals(4.5D + 8.0D * turned, Descent.depth(turned), 1.0E-9D);
        }
        assertEquals(List.of(-1, -9), List.of(new Descent.Column(5, 0, 0.0D).top(0), new Descent.Column(5, 0, 0.0D).top(1)));
    }
}
