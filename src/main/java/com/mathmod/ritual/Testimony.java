package com.mathmod.ritual;

import com.mathmod.structure.Cell;

import java.util.Comparator;
import java.util.List;

/** What answers for a ritual: blocks around its Anchor that turn into each other, and must agree. */
public sealed interface Testimony permits Witnesses, Voices, Needle, Blade {
    /** Those that lack the least first, then the nearest ones. */
    Comparator<Testimony> BEST = Comparator.<Testimony>comparingInt(testimony -> testimony.wrong().size())
            .thenComparingInt(testimony -> testimony.cells().getFirst().distanceSquared())
            .thenComparingInt(testimony -> testimony.cells().getFirst().y())
            .thenComparingInt(testimony -> testimony.cells().getFirst().x())
            .thenComparingInt(testimony -> testimony.cells().getFirst().z());

    List<Cell> cells();

    /** Those that something has to change on. */
    List<Cell> wrong();

    default boolean agree() {
        return wrong().isEmpty();
    }
}
