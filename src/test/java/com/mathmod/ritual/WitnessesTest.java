package com.mathmod.ritual;

import com.mathmod.ritual.Witnesses.Held;
import com.mathmod.structure.Cell;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WitnessesTest {
    private static final Held QUARTZ = new Held("quartz", 2);
    private static final Held LAPIS = new Held("lapis", 2);
    private static final Held MATRIX = new Held("homuncular_matrix", 3);

    @Test
    void fourOfOneKindAgree() {
        assertTrue(Witnesses.best(around(new Cell(3, 0, 1), QUARTZ, QUARTZ, QUARTZ, QUARTZ), 2, Ritual.CORRESPONDENCE).orElseThrow().agree());
    }

    @Test
    void theOddOneIsNamed() {
        Cell cell = new Cell(3, 0, 1);

        for (Held odd : List.of(LAPIS, MATRIX, Held.NOTHING)) {
            assertEquals(List.of(cell.turned()), Witnesses.best(around(cell, QUARTZ, odd, QUARTZ, QUARTZ), 2, Ritual.CORRESPONDENCE).orElseThrow().wrong());
        }
    }

    @Test
    void aWeakCatalystIsNoWitness() {
        assertEquals(4, wrong(around(new Cell(2, 0, 2), QUARTZ, QUARTZ, QUARTZ, QUARTZ), 3));
        assertEquals(3, wrong(around(new Cell(2, 0, 2), QUARTZ, QUARTZ, QUARTZ, MATRIX), 3));
        assertEquals(4, wrong(around(new Cell(2, 0, 2), Held.NOTHING, Held.NOTHING, Held.NOTHING, Held.NOTHING), 1));
    }

    @Test
    void pedestalsThatDoNotTurnIntoEachOtherAreNoAltar() {
        Map<Cell, Held> three = around(new Cell(3, 0, 1), QUARTZ, QUARTZ, QUARTZ, QUARTZ);
        three.remove(new Cell(3, 0, 1));
        assertEquals(Optional.empty(), Witnesses.best(three, 2, Ritual.CORRESPONDENCE));

        three.put(new Cell(3, 1, 1), QUARTZ);
        assertEquals(Optional.empty(), Witnesses.best(three, 2, Ritual.CORRESPONDENCE), "another height");
        assertEquals(Optional.empty(), Witnesses.best(Map.of(new Cell(0, 2, 0), QUARTZ), 2, Ritual.CORRESPONDENCE), "above the Anchor");
    }

    @Test
    void theFourThatLackTheLeastCount() {
        Map<Cell, Held> pedestals = around(new Cell(2, 0, 0), QUARTZ, LAPIS, Held.NOTHING, QUARTZ);
        pedestals.putAll(around(new Cell(4, 0, 4), LAPIS, LAPIS, LAPIS, LAPIS));

        Witnesses best = Witnesses.best(pedestals, 2, Ritual.CORRESPONDENCE).orElseThrow();
        assertTrue(best.agree());
        assertTrue(best.cells().contains(new Cell(4, 0, 4)));
        assertFalse(best.cells().contains(new Cell(2, 0, 0)));
    }

    @Test
    void theLineNeedsTwoFaceToFace() {
        Map<Cell, Held> pedestals = new HashMap<>(Map.of(new Cell(2, 0, 1), QUARTZ, new Cell(-2, 0, 1), QUARTZ));
        assertEquals(Optional.empty(), Witnesses.best(pedestals, 1, Ritual.TRIANGULATION), "side by side is not half a turn");

        pedestals.put(new Cell(-2, 0, -1), LAPIS);
        Witnesses two = Witnesses.best(pedestals, 1, Ritual.TRIANGULATION).orElseThrow();
        assertEquals(2, two.cells().size());
        assertEquals(1, two.wrong().size());

        pedestals.put(new Cell(-2, 0, -1), QUARTZ);
        assertEquals("quartz", Witnesses.best(pedestals, 1, Ritual.TRIANGULATION).orElseThrow().item());
    }

    private static int wrong(Map<Cell, Held> pedestals, int tier) {
        return Witnesses.best(pedestals, tier, Ritual.CORRESPONDENCE).orElseThrow().wrong().size();
    }

    /** One pedestal for each quarter turn from the first cell. */
    private static Map<Cell, Held> around(Cell first, Held... held) {
        Map<Cell, Held> pedestals = new HashMap<>();
        for (Held one : held) {
            pedestals.put(first, one);
            first = first.turned();
        }
        return pedestals;
    }
}
