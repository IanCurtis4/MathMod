package com.mathmod.ritual;

import com.mathmod.structure.Cell;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The needle of a Gnomon near an Anchor. Its shadow answers for the ritual, so it needs the open sky. */
public record Needle(Cell cell, boolean covered) implements Testimony {
    /** The nearest one under the open sky, or else the nearest one. @param gnomons those of the structure, true for a covered one */
    static Optional<Needle> best(Map<Cell, Boolean> gnomons) {
        return Ritual.GNOMON.groups(gnomons.keySet()).stream().map(group -> group.iterator().next())
                .map(cell -> new Needle(cell, gnomons.get(cell))).min(BEST);
    }

    @Override
    public List<Cell> cells() {
        return List.of(cell);
    }

    @Override
    public List<Cell> wrong() {
        return covered ? cells() : List.of();
    }

    /** From the floor of the Anchor to the tip. */
    int height() {
        return cell.y() + 1;
    }
}
