package com.mathmod.great;

import com.mathmod.great.Descent.Column;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DescentTest {
    private static final Descent DESCENT = new Descent(16.0D, 48.0D);

    @Test
    void aTurnComesToEveryColumnOnceAndLeavesTheFigureAlone() {
        List<Column> columns = DESCENT.columns();
        Set<List<Integer>> seen = new HashSet<>();
        double before = 0.0D;
        for (Column column : columns) {
            double away = Math.hypot(column.x(), column.z());
            assertTrue(away >= 16.0D && away <= 48.0D, column.toString());
            assertTrue(seen.add(List.of(column.x(), column.z())), column.toString());
            assertTrue(column.share() >= before && column.share() < 1.0D, "in the order of the turn: " + column);
            before = column.share();
        }
        assertEquals(Math.PI * (48.0D * 48.0D - 16.0D * 16.0D), columns.size(), 60.0D);
        assertEquals(columns, DESCENT.columns(), "always the same way");
    }

    @Test
    void aSheetStartsWhereTheOneBeforeEnded() {
        for (Column column : DESCENT.columns()) {
            assertTrue(column.top(0) <= -1 && column.top(0) >= -Descent.SHEET, "all of the first sheet is under the Anchor: " + column);
            for (int sheet = 1; sheet < Descent.MOST_SHEETS; sheet++) {
                assertEquals(column.top(sheet - 1) - Descent.SHEET, column.top(sheet), "nothing is left out, and nothing comes twice");
            }
        }
        assertEquals(-1, new Column(20, 0, 0.0D).top(0));
        assertEquals(-5, new Column(-20, 0, 0.5D).top(0));
        assertEquals(Descent.depth(1.0D) + Descent.SHEET, Descent.depth(2.0D), "after a turn it is one sheet lower");
    }

    @Test
    void theBottomOfTheWorldEndsTheSheets() {
        assertEquals(0, Descent.sheets(0));
        assertEquals(1, Descent.sheets(1));
        assertEquals(1, Descent.sheets(8));
        assertEquals(2, Descent.sheets(9));
        assertEquals(Descent.MOST_SHEETS, Descent.sheets(127));
        assertEquals(0, Descent.sheets(-3));
    }
}
