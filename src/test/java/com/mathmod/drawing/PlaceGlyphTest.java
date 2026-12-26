package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceGlyphTest {
    @Test
    void aNameIsAShortLabelThatCanBeSeen() {
        assertEquals("casa", PlaceGlyph.clean("  casa\n"));
        assertEquals("", PlaceGlyph.clean(" \t "));
        assertEquals("4casa", PlaceGlyph.clean("\u00A74casa"));
        assertEquals("casa", PlaceGlyph.clean("ca\u200Bsa"));
        assertEquals("a".repeat(PlaceGlyph.MOST_LETTERS), PlaceGlyph.clean("a".repeat(40)));
        String face = "\uD83D\uDE00";
        assertEquals("a".repeat(PlaceGlyph.MOST_LETTERS - 1), PlaceGlyph.clean("a".repeat(PlaceGlyph.MOST_LETTERS - 1) + face), "no letter is cut in half");
        for (String name : List.of("casa da ana", "a".repeat(17) + " b", "Mina 2")) {
            assertEquals(PlaceGlyph.clean(name), PlaceGlyph.clean(PlaceGlyph.clean(name)), "a clean name stays as it is");
        }
        assertTrue(PlaceGlyph.same("Casa", "cASA") && !PlaceGlyph.same("casa", "caso"));
    }

    @Test
    void aNameAlwaysGivesTheSameSymbolAndOthersGiveOthers() {
        Set<List<PlaceGlyph.Row>> symbols = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            List<PlaceGlyph.Row> rows = PlaceGlyph.rows("ponto " + i);
            assertEquals(rows, PlaceGlyph.rows("PONTO " + i));
            boolean[][] chalk = new boolean[PlaceGlyph.SIZE][PlaceGlyph.SIZE];
            rows.forEach(row -> {
                for (int x = row.x(); x < row.x() + row.length(); x++) {
                    chalk[row.y()][x] = true;
                }
            });
            for (boolean[] row : chalk) {
                for (int x = 0; x < PlaceGlyph.SIZE; x++) {
                    assertEquals(row[x], row[PlaceGlyph.SIZE - 1 - x], "the two sides are the same");
                }
            }
            assertTrue(!rows.isEmpty());
            symbols.add(rows);
        }
        assertEquals(200, symbols.size(), "two hundred names, two hundred symbols");
    }
}
