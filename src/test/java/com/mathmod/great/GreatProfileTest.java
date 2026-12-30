package com.mathmod.great;

import com.mathmod.drawing.Shape;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.great.GreatProfile.Cell;
import com.mathmod.great.GreatProfile.Drawn;
import com.mathmod.tables.Ranges;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GreatProfileTest {
    private static final GreatFigure FLOOR = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(20, 0));

    @Test
    void aCircleGoesThroughEightBlocksForEachBlockOfItsRadius() {
        for (int radius = GreatProfile.MIN_RADIUS; radius <= GreatProfile.MAX_RADIUS; radius++) {
            GreatProfile profile = new GreatProfile(true, radius);
            assertEquals(radius * 8, profile.cells().size(), "radius " + radius);
            assertEquals(radius * 4 + 1, profile.cells(Drawn.FIRST).size(), "radius " + radius);
            assertEquals(radius * 4 + 1, profile.cells(Drawn.SECOND).size(), "radius " + radius);
            assertTrue(profile.cells().containsAll(List.of(new Cell(0, 1), new Cell(0, radius * 2 + 1))), "radius " + radius);
            assertEquals(1, profile.cells().getFirst().up());
            assertEquals(radius * 2 + 1, profile.cells().getLast().up());
        }
    }

    @Test
    void halfOfTheBlocksIsEnough() {
        GreatProfile profile = new GreatProfile(true, 5);
        List<Cell> standing = new ArrayList<>(profile.cells(Drawn.SECOND));
        assertEquals(Drawn.SECOND, profile.ready(standing));
        assertTrue(profile.missing(standing).isEmpty());
        standing.remove(3);
        assertEquals(Drawn.NOTHING, profile.ready(standing));
        assertEquals(1, profile.missing(standing).size());
        assertEquals(Drawn.ALL, profile.ready(profile.cells()));
        assertEquals(32, profile.chalk(Drawn.ALL));
        assertEquals(16, profile.chalk(Drawn.SECOND));
    }

    @Test
    void theCircleGoesThroughThePlaceThatIsLookedAt() {
        // From the south, a little above the floor, up to the top of a circle of 5.
        assertEquals(new GreatProfile(true, 5), GreatProfile.aimed(0.0D, 1.0D, 10.0D, 0.0D, 10.0D, -10.0D, 32.0D).orElseThrow());
        // From the west, to its widest place.
        assertEquals(new GreatProfile(false, 5), GreatProfile.aimed(-10.0D, 1.0D, 0.0D, 10.0D, 5.0D, 5.0D, 32.0D).orElseThrow());
        assertTrue(GreatProfile.aimed(0.0D, 1.0D, 10.0D, 0.0D, 0.0D, 10.0D, 32.0D).isEmpty(), "behind the back");
        assertTrue(GreatProfile.aimed(0.0D, 1.0D, 10.0D, 0.0D, -1.0D, -10.0D, 32.0D).isEmpty(), "at the Anchor");
        assertTrue(GreatProfile.aimed(0.0D, 1.0D, 10.0D, 10.0D, 1.0D, -10.0D, 32.0D).isEmpty(), "far to the side");
        assertTrue(GreatProfile.aimed(0.0D, 1.0D, 40.0D, 0.0D, 10.0D, -40.0D, 32.0D).isEmpty(), "too far away");
    }

    @Test
    void theFigureOnTheFloorSaysHowManyTimesItGrows() {
        assertEquals(100.0D, new GreatProfile(true, 5).reach(FLOOR), 1.0E-9D);
        assertEquals(Ranges.GREAT_REACH.count(), new GreatProfile(true, 8).reach(FLOOR), 1.0E-9D);
    }

    @Test
    void theShellTurnsFirstAndGrowsThen() {
        GreatShell whole = GreatShell.of(new GreatProfile(true, 5, Drawn.ALL), FLOOR);
        GreatShell half = GreatShell.of(new GreatProfile(true, 5, Drawn.FIRST), FLOOR);
        assertEquals(half.turning(), whole.turning() * 2);
        assertEquals(new GreatShell.Moment(0.0D, 5.0D), whole.at(0.0D));
        assertFalse(whole.at(whole.turning() - 1.0D).closed());
        assertEquals(new GreatShell.Moment(1.0D, 5.0D), whole.at(whole.turning()));
        assertEquals(new GreatShell.Moment(1.0D, 100.0D), whole.at(whole.forming() + 20.0D));
        assertTrue(whole.holds(99.0D, 6.0D, 0.0D));
        assertFalse(whole.holds(99.0D, 40.0D, 0.0D));
        assertEquals(80.0D, whole.width(66.0D, 100.0D), 1.0E-9D);
        assertTrue(whole.width(200.0D, 100.0D) < 0.0D);
    }

    @Test
    void everyBlockIsNamedOnce() {
        List<Cell> cells = new GreatProfile(true, 7).cells();
        assertEquals(cells.size(), Set.copyOf(cells).size());
    }

    @Test
    void aPoleIsAimedAtOverTheAnchorAndAnArmBesideIt() {
        // From ten blocks to the north, at eye height.
        for (double across : new double[]{-2.5D, 0.0D, 2.5D}) {
            assertEquals(GreatProfile.pole(true), GreatProfile.aimedTip(0.0D, 1.0D, -10.0D, across, 5.0D, 10.0D, 40.0D).orElseThrow(), "at " + across);
        }
        for (double across : new double[]{-3.5D, 3.5D, 6.0D}) {
            assertEquals(GreatProfile.tip(true, 6), GreatProfile.aimedTip(0.0D, 1.0D, -10.0D, across, 5.0D, 10.0D, 40.0D).orElseThrow(), "at " + across);
        }
        assertEquals(GreatProfile.tip(true, 9), GreatProfile.aimedTip(0.0D, 1.0D, -10.0D, 9.0D, 5.0D, 10.0D, 40.0D).orElseThrow());
    }

    @Test
    void aPoleStandsAsAWhole() {
        GreatProfile pole = GreatProfile.pole(false);
        assertEquals(13, pole.cells().size());
        assertTrue(pole.cells().containsAll(List.of(new Cell(0, 1), new Cell(0, 5), new Cell(0, 6), new Cell(1, 7), new Cell(0, 8))));
        assertFalse(pole.cells().contains(new Cell(0, 7)), "the ring is open");
        assertEquals(8, pole.top());
        for (Drawn part : List.of(Drawn.FIRST, Drawn.SECOND, Drawn.ALL)) {
            assertEquals(pole.cells(), pole.cells(part));
        }
        assertTrue(pole.cells(Drawn.NOTHING).isEmpty());
        assertEquals(Drawn.ALL, pole.ready(pole.cells()));
        List<Cell> standing = new ArrayList<>(pole.cells());
        standing.removeFirst();
        assertEquals(Drawn.NOTHING, pole.ready(standing));
        assertEquals(1, pole.missing(standing).size());
        assertEquals(12, pole.chalk(Drawn.ALL));
        assertEquals(80.0D, pole.reach(FLOOR));
        assertTrue(GreatProfile.fits(pole.radius(), pole.tall()));
        assertFalse(GreatProfile.fits(9, GreatProfile.POLE));
        for (int cut = 0; cut <= pole.cuts(); cut++) {
            double[] at = pole.at(cut, 0.0D);
            assertEquals(0.0D, pole.away(at[0], at[1]), 1.0E-9D, "cut " + cut);
            assertTrue(cut == pole.cuts() || Math.abs(Math.hypot(pole.at(cut + 1, 0.0D)[0] - at[0], pole.at(cut + 1, 0.0D)[1] - at[1]) - 0.5D) < 0.05D, "cut " + cut);
        }
    }
}
