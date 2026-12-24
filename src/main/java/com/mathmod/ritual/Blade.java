package com.mathmod.ritual;

import com.mathmod.structure.Cell;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** The stonecutter of a Lathe. Where it stands, a drawing without symbols is a slice to turn. */
public record Blade(Cell cell) implements Testimony {
    /** The nearest of the stonecutters in the structure. */
    static Optional<Blade> best(Set<Cell> stonecutters) {
        return stonecutters.stream().map(Blade::new).min(BEST);
    }

    @Override
    public List<Cell> cells() {
        return List.of(cell);
    }

    @Override
    public List<Cell> wrong() {
        return List.of();
    }
}
