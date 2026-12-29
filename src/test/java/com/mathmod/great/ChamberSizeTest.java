package com.mathmod.great;

import com.mathmod.block.RemainderSettings;
import com.mathmod.great.GreatProfile.Cell;
import com.mathmod.great.GreatProfile.Drawn;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChamberSizeTest {
    private static final GreatProfile COLUMN = GreatProfile.box(true, 2, 16);

    /** The table of the proposal. */
    @Test
    void volumeIsRoomSlicesAreKindsAndTheShellIsThePrice() {
        assertSize(new GreatProfile(true, 4), 463_000, 64, 4.0D);
        assertSize(new GreatProfile(true, 8), 3_705_000, 128, 16.1D);
        assertSize(COLUMN, 347_000, 128, 4.5D);
        assertSize(GreatProfile.box(true, 8, 2), 694_000, 16, 10.1D);
    }

    private static void assertSize(GreatProfile profile, int items, int kinds, double perHour) {
        ChamberSize size = RemainderSettings.DEFAULT.chamber(profile);
        assertEquals(items, size.items(), 1_000.0D);
        assertEquals(kinds, size.kinds());
        assertEquals(perHour, size.perHour(), 0.05D);
        assertTrue(size.holds(size.items(), size.kinds()));
        assertFalse(size.holds(size.items() + 1, 1));
        assertFalse(size.holds(1, size.kinds() + 1));
    }

    @Test
    void aRectangleGoesThroughTheBlocksOfItsSides() {
        List<Cell> cells = COLUMN.cells();
        assertEquals(5 * 17 - 3 * 15, cells.size());
        assertTrue(cells.containsAll(List.of(new Cell(0, 1), new Cell(-2, 1), new Cell(2, 17), new Cell(2, 9))));
        assertFalse(cells.contains(new Cell(1, 9)));
        List<Cell> half = COLUMN.cells(Drawn.FIRST);
        assertEquals(3 + 15 + 3, half.size());
        assertEquals(Drawn.FIRST, COLUMN.ready(half));
        assertEquals(9.0D, COLUMN.height());
        assertEquals(17, COLUMN.top());
    }

    @Test
    void theWayAroundARectangleHasSharpEdges() {
        assertEquals(8 * 2 + 4 * 16, COLUMN.cuts());
        assertPlace(0.0D, 1.0D, COLUMN.at(0, 0.0D));
        assertPlace(2.0D, 1.0D, COLUMN.at(4, 0.0D));
        assertPlace(2.0D, 17.0D, COLUMN.at(36, 0.0D));
        assertPlace(0.0D, 17.0D, COLUMN.at(40, 0.0D));
        assertPlace(-2.0D, 17.0D, COLUMN.at(44, 0.0D));
        assertPlace(-2.0D, 1.0D, COLUMN.at(76, 0.0D));
        assertPlace(2.25D, 0.75D, COLUMN.at(4, 0.25D));
        assertPlace(-2.25D, 17.25D, COLUMN.at(44, 0.25D));
        assertPlace(0.0D, -1.0D, COLUMN.outward(1));
        assertPlace(1.0D, 0.0D, COLUMN.outward(20));
        assertPlace(-1.0D, 0.0D, COLUMN.outward(60));
    }

    /** The same way around serves a circle. */
    @Test
    void aCircleStartsAtItsLowestPlaceToo() {
        GreatProfile circle = new GreatProfile(true, 3);
        assertPlace(0.0D, 1.0D, circle.at(0, 0.0D));
        assertPlace(3.0D, 4.0D, circle.at(circle.cuts() / 4, 0.0D));
        assertPlace(0.0D, 7.25D, circle.at(circle.cuts() / 2, 0.25D));
        assertEquals(0.0D, circle.away(3.0D, 4.0D), 1.0E-9D);
        assertEquals(1.0D, COLUMN.away(3.0D, 9.0D), 1.0E-9D);
        assertEquals(-2.0D, COLUMN.away(0.0D, 9.0D), 1.0E-9D);
    }

    @Test
    void theAimIsTheUpperCornerOfTheRectangle() {
        // From ten blocks to the south, at a place two blocks to the east and sixteen over the lowest one.
        assertEquals(COLUMN, GreatProfile.aimedCorner(null, false, 0.0D, 1.0D, 10.0D, 2.0D, 16.0D, -10.0D, 32.0D).orElseThrow());
        assertEquals(COLUMN, GreatProfile.aimedCorner(null, false, 0.0D, 1.0D, 10.0D, -2.0D, 16.0D, -10.0D, 32.0D).orElseThrow());
        assertTrue(GreatProfile.aimedCorner(null, false, 0.0D, 1.0D, 10.0D, 12.0D, 4.0D, -10.0D, 32.0D).isEmpty());
        assertFalse(GreatProfile.fits(1, 4));
        assertFalse(GreatProfile.fits(8, 17));
        assertFalse(GreatProfile.fits(2, 0));
    }

    @Test
    void theSolidOfAChamberDoesNotGrow() {
        GreatShell solid = GreatShell.solid(COLUMN.with(Drawn.FIRST));
        assertTrue(solid.solid());
        assertFalse(new GreatShell(new GreatProfile(true, 5), 100.0D).solid());
        assertEquals(2.0D, COLUMN.width(9.0D));
        assertTrue(COLUMN.width(17.5D) < 0.0D);
        assertEquals(3.0D, new GreatProfile(true, 5).width(10.0D), 1.0E-9D);
    }

    private static void assertPlace(double across, double up, double[] place) {
        assertEquals(across, place[0], 1.0E-9D);
        assertEquals(up, place[1], 1.0E-9D);
    }
}
