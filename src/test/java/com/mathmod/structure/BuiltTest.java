package com.mathmod.structure;

import com.mathmod.structure.Built.Mismatch;
import com.mathmod.structure.Built.Part;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuiltTest {
    private static final Part STONE = new Part("minecraft:stone_bricks", 1.0D);
    private static final Part GLASS = new Part("minecraft:glass", 0.5D);

    @Test
    void fourQuarterTurnsComeBack() {
        Cell cell = new Cell(3, 1, -2);

        assertEquals(new Cell(2, 1, 3), cell.turned());
        assertEquals(cell, cell.turned().turned().turned().turned());
        assertEquals(4, Symmetry.QUARTER_TURNS.images(cell).size());
        assertEquals(8, Symmetry.QUARTER_TURNS_AND_MIRRORS.images(cell).size());
        assertEquals(4, Symmetry.QUARTER_TURNS_AND_MIRRORS.images(new Cell(3, 0, 3)).size());
        assertEquals(Set.of(new Cell(0, 2, 0)), Symmetry.QUARTER_TURNS_AND_MIRRORS.images(new Cell(0, 2, 0)));
        assertEquals(Set.of(cell, new Cell(-3, 1, 2)), Symmetry.HALF_TURN.images(cell));
        assertEquals(Set.of(cell, new Cell(-3, 1, -2)), Symmetry.MIRROR.images(cell), "the sun goes from east to west");
    }

    @Test
    void aPinwheelTurnsButHasNoMirror() {
        Built pinwheel = around(new Cell(3, 0, 3), STONE, new Cell(3, 0, 2), GLASS);

        assertEquals(List.of(), pinwheel.mismatches(Symmetry.QUARTER_TURNS));
        assertEquals(4, pinwheel.mismatches(Symmetry.QUARTER_TURNS_AND_MIRRORS).size());
        assertEquals(6.0D, pinwheel.mass());
    }

    @Test
    void theOddBlockIsTheOneToChange() {
        Map<Cell, Part> parts = new HashMap<>(around(new Cell(3, 0, 3), STONE).parts());
        parts.put(new Cell(3, 0, 3), GLASS);
        assertEquals(List.of(new Mismatch(new Cell(3, 0, 3), "minecraft:stone_bricks", "minecraft:glass")),
                new Built(parts).mismatches(Symmetry.QUARTER_TURNS));

        parts.remove(new Cell(3, 0, 3));
        assertEquals(List.of(new Mismatch(new Cell(3, 0, 3), "minecraft:stone_bricks", null)),
                new Built(parts).mismatches(Symmetry.QUARTER_TURNS));
    }

    @Test
    void aLooseBlockIsTheOneToTakeAway() {
        Map<Cell, Part> parts = new HashMap<>(around(new Cell(3, 0, 3), STONE).parts());
        parts.put(new Cell(1, 0, 0), GLASS);

        assertEquals(List.of(new Mismatch(new Cell(1, 0, 0), null, "minecraft:glass")),
                new Built(parts).mismatches(Symmetry.QUARTER_TURNS));
    }

    @Test
    void theNearestMismatchComesFirst() {
        Built two = new Built(Map.of(new Cell(4, 0, 0), STONE, new Cell(-1, 1, 0), STONE));

        List<Mismatch> found = two.mismatches(Symmetry.QUARTER_TURNS);
        assertEquals(new Cell(-1, 1, 0), found.getFirst().cell());
        assertTrue(two.mismatches(Symmetry.NONE).isEmpty());
    }

    @Test
    void whatHangsFromTheRoofDoesNotCount() {
        Map<Cell, Part> parts = new HashMap<>(around(new Cell(3, 0, 3), STONE, new Cell(3, 1, 3), STONE).parts());
        parts.put(new Cell(1, 3, 0), GLASS);
        parts.put(new Cell(0, 1, 0), GLASS);

        Built standing = new Built(parts).standing();
        assertEquals(9, standing.parts().size());
        assertTrue(!standing.parts().containsKey(new Cell(1, 3, 0)), "nothing carries it");
        assertTrue(standing.parts().containsKey(new Cell(0, 1, 0)), "the core carries it");
        assertEquals(List.of(), standing.mismatches(Symmetry.QUARTER_TURNS_AND_MIRRORS));
    }

    private static Built around(Object... cellsAndParts) {
        Map<Cell, Part> parts = new HashMap<>();
        for (int i = 0; i < cellsAndParts.length; i += 2) {
            for (Cell image : Symmetry.QUARTER_TURNS.images((Cell) cellsAndParts[i])) {
                parts.put(image, (Part) cellsAndParts[i + 1]);
            }
        }
        return new Built(parts);
    }
}
