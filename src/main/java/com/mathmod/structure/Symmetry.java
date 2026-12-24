package com.mathmod.structure;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * What can be done to a structure around its core without changing it. On a grid of blocks nothing turns by less than a
 * quarter, so quarter turns with mirrors are the most that can be asked.
 */
public enum Symmetry {
    NONE,
    HALF_TURN,
    /** East and west alike, as the way of the sun is. */
    MIRROR,
    QUARTER_TURNS,
    QUARTER_TURNS_AND_MIRRORS;

    /** The cells that must hold the same block as this one, itself first. */
    public Set<Cell> images(Cell cell) {
        Set<Cell> images = new LinkedHashSet<>();
        images.add(cell);
        if (this == HALF_TURN) {
            images.add(cell.turned().turned());
        } else if (this == MIRROR) {
            images.add(cell.mirrored());
        } else if (this != NONE) {
            Cell image = cell;
            for (int turn = 0; turn < 4; turn++) {
                images.add(image);
                if (this == QUARTER_TURNS_AND_MIRRORS) {
                    images.add(image.mirrored());
                }
                image = image.turned();
            }
        }
        return images;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Symmetry fromId(String id) {
        for (Symmetry symmetry : values()) {
            if (symmetry.id().equals(id)) {
                return symmetry;
            }
        }
        throw new IllegalArgumentException("unknown symmetry " + id);
    }
}
