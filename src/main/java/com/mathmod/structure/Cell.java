package com.mathmod.structure;

import java.util.List;

/** A block of a structure, counted from its core. North is negative z. */
public record Cell(int x, int y, int z) {
    /** A quarter turn around the core, clockwise from above. */
    public Cell turned() {
        return new Cell(-z, y, x);
    }

    /** The image in a mirror that stands on the core and runs from north to south. */
    public Cell mirrored() {
        return new Cell(-x, y, z);
    }

    List<Cell> sides() {
        return List.of(new Cell(x + 1, y, z), new Cell(x - 1, y, z), new Cell(x, y + 1, z),
                new Cell(x, y - 1, z), new Cell(x, y, z + 1), new Cell(x, y, z - 1));
    }

    public int distanceSquared() {
        return x * x + y * y + z * z;
    }
}
