package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A regular figure without a place or a size: corners on a circle, each joined to the one {@code step} places ahead.
 */
public record Shape(int corners, int step) {
    /** Every one that ruler and compass can make, up to twelve corners. Polygons go before stars. */
    public static final List<Shape> ALL = all();

    private static List<Shape> all() {
        List<Shape> all = new ArrayList<>();
        for (int step = 1; step * 2 < DrawnFigures.CORNERS.getLast(); step++) {
            for (int corners : DrawnFigures.CORNERS) {
                // A step that divides the corners closes early: that star is made of smaller figures.
                if (step * 2 < corners && gcd(corners, step) == 1) {
                    all.add(new Shape(corners, step));
                }
            }
        }
        return List.copyOf(all);
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    public String id() {
        return corners + "_" + step;
    }

    public static Optional<Shape> fromId(String id) {
        return ALL.stream().filter(shape -> shape.id().equals(id)).findFirst();
    }
}
