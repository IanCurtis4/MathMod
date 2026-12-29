package com.mathmod.great;

import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Shape;
import com.mathmod.great.GreatProfile.Cell;
import com.mathmod.great.GreatProfile.Drawn;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutlineTest {
    private static final GreatFigure FLOOR = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(20, 0));
    private static final Outline CONE = Outline.first(5, 1).with(0, 7).orElseThrow();

    /** As a player ten blocks to the south, who looks at a place over the Anchor. @param up blocks over the lowest place */
    private static GreatProfile corner(GreatProfile before, double across, double up) {
        return GreatProfile.aimedCorner(before, false, 0.0D, 1.0D, 10.0D, across, up, -10.0D, 40.0D).orElseThrow();
    }

    private static GreatProfile bend(GreatProfile before, double across, double up) {
        return GreatProfile.aimedBend(before, 0.0D, 1.0D, 10.0D, across, up, -10.0D, 40.0D).orElseThrow();
    }

    @Test
    void twoCornersMakeACone() {
        GreatProfile first = corner(null, 5.0D, 0.0D);
        assertFalse(first.closes(), "a line on the floor closes nothing in");
        GreatProfile cone = corner(first, 0.2D, 6.0D);
        assertEquals(GreatProfile.free(true, CONE), cone);
        assertTrue(cone.closes() && !cone.free().open());
        assertEquals(Math.PI * 25.0D * 6.0D / 3.0D, cone.volume(), 1.0E-6D);
        assertEquals(Math.PI * 25.0D + Math.PI * 5.0D * Math.hypot(5.0D, 6.0D), cone.surface(), 1.0E-6D);
        assertTrue(cone.cells().containsAll(List.of(new Cell(0, 1), new Cell(5, 1), new Cell(-5, 1), new Cell(0, 7))));
        assertEquals(cone.cells().size(), Set.copyOf(cone.cells()).size());
        assertEquals(Drawn.FIRST, cone.ready(cone.cells(Drawn.FIRST)));
        assertEquals(7, cone.top());
        // The next corner starts another outline.
        assertEquals(GreatProfile.box(true, 3, 6), corner(cone, 3.0D, 6.0D));
    }

    @Test
    void aRectangleGoesOnAndTheSameCornerAgainTakesItBack() {
        GreatProfile box = corner(null, 3.0D, 6.0D);
        assertEquals(GreatProfile.box(true, 3, 6), box);
        GreatProfile pencil = corner(box, 0.0D, 9.0D);
        assertEquals(Math.PI * 9.0D * 7.0D, pencil.volume(), 1.0E-6D);
        assertEquals(box, corner(corner(box, 5.0D, 7.0D), 5.0D, 7.0D));
        // A cap that is wider than its stem crosses itself only until it is closed.
        GreatProfile cap = corner(corner(null, 2.0D, 5.0D), 6.0D, 5.0D);
        assertFalse(cap.closes());
        assertTrue(corner(cap, 0.0D, 9.0D).closes());
        assertFalse(corner(corner(corner(null, 5.0D, 2.0D), 2.0D, 6.0D), 6.0D, 1.0D).closes(), "it crosses itself");
    }

    @Test
    void theCompassBendsASideIntoAnArc() {
        // From the floor to ten blocks over it, and out to the side by half of that: a ball.
        Outline axis = new Outline(List.of(new Outline.Corner(0, 1, 0), new Outline.Corner(0, 11, 10)), false);
        assertTrue(axis.fits() && axis.closes());
        assertEquals(4.0D / 3.0D * Math.PI * 125.0D, axis.volume(), 5.0D);
        assertEquals(4.0D * Math.PI * 25.0D, axis.surface(), 3.0D);
        assertEquals(6.0D, axis.middle(), 0.3D);

        // The slope over a column becomes a dome.
        GreatProfile roof = corner(GreatProfile.box(true, 4, 6), 0.0D, 10.0D);
        GreatProfile dome = bend(roof, 2.83D, 8.83D);
        assertEquals(new Outline.Corner(0, 11, 2), dome.free().corners().getLast(), "a quarter of a circle goes out by 1.17 blocks");
        assertTrue(dome.closes() && dome.volume() > roof.volume());
        assertEquals(roof, bend(dome, 2.0D, 8.0D), "through the middle of the straight line it is straight again");
        GreatProfile hollow = bend(GreatProfile.free(true, CONE), 1.5D, 3.0D);
        assertTrue(hollow.volume() < GreatProfile.free(true, CONE).volume(), "and the other way it bends in");
    }

    @Test
    void theShellOfAConeStandsOnTheGround() {
        GreatShell shell = GreatShell.of(GreatProfile.free(true, CONE), FLOOR);
        assertEquals(100.0D, shell.widest(), 1.0E-9D);
        // Its bottom is three blocks under the floor, and its tip a hundred and twenty over that.
        assertTrue(shell.holds(0.0D, 0.4D, 2.0D) && shell.holds(90.0D, 0.4D, 0.0D) && !shell.holds(99.0D, 0.4D, 0.0D));
        assertTrue(shell.holds(0.0D, 110.0D, 0.0D) && !shell.holds(60.0D, 60.0D, 0.0D) && !shell.holds(0.0D, 120.0D, 0.0D));
        assertFalse(shell.touches(0.0D, 0.4D, 30.0D, 1.5D), "nobody is pushed by the floor");
        double side = shell.width(0.4D, shell.reach());
        assertTrue(side > 96.5D && side < 98.0D, "at the feet: " + side);
        assertTrue(shell.touches(side, 0.4D, 0.0D, 1.5D) && !shell.touches(side - 5.0D, 0.4D, 0.0D, 1.5D));
        double slope = Math.hypot(5.0D, 6.0D);
        assertArrayEquals(new double[]{0.0D, 5.0D / slope, 6.0D / slope}, shell.outward(0.0D, 0.4D, side + 1.0D), 1.0E-6D);
        assertArrayEquals(new double[]{0.0D, 5.0D / slope, 6.0D / slope}, shell.outward(0.0D, 0.4D, side - 1.0D), 1.0E-6D);
        assertEquals(GreatProfile.free(true, CONE).surface() * 400.0D / (4.0D * Math.PI * 625.0D), shell.perHour(25.0D), 1.0E-9D);
    }

    @Test
    void aShellNeverGoesFartherThanAnyOther() {
        GreatShell shell = GreatShell.of(GreatProfile.free(true, Outline.first(3, 1).with(0, 17).orElseThrow()), FLOOR);
        assertEquals(com.mathmod.tables.Ranges.GREAT_REACH.count(), shell.along(1.0D, 0.0D, shell.reach())[1] - shell.along(0.0D, 0.0D, shell.reach())[1], 1.0E-6D);
    }

    @Test
    void aCutIsOutsideByWhatIsAskedFor() {
        GreatProfile cone = GreatProfile.free(true, CONE);
        for (int cut = 0; cut <= cone.cuts(); cut++) {
            double[] on = cone.at(cut, 0.0D);
            double[] out = cone.at(cut, 0.25D);
            assertEquals(0.0D, cone.away(on[0], on[1]), 1.0E-6D);
            assertTrue(cone.away(out[0], out[1]) > 0.2D, "cut " + cut + ": " + cone.away(out[0], out[1]));
        }
    }
}
