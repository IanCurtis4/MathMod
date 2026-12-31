package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * Not all of those that a circle finds, but only some.
 *
 * @param most how many at once, at least 1
 * @param turn how many took their turn before these, or {@link #NEAREST} for the nearest ones
 */
public record Few(int most, long turn) {
    public static final long NEAREST = -1L;

    /** @param found the nearest first. @param name what keeps the order while they walk around */
    public <T, N extends Comparable<? super N>> List<T> of(List<T> found, Function<T, N> name) {
        if (found.size() <= most) {
            return found;
        }
        if (turn == NEAREST) {
            return List.copyOf(found.subList(0, most));
        }
        List<T> line = new ArrayList<>(found);
        line.sort(Comparator.comparing(name));
        List<T> now = new ArrayList<>();
        for (int i = 0; i < most; i++) {
            now.add(line.get((int) Math.floorMod(turn * most + i, (long) line.size())));
        }
        return now;
    }
}
