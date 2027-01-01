package com.mathmod.structure;

import com.mathmod.solid.Node;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Three rows of bars that leave one Anchor: to a side, to the front and up. Together they say how large the room between them is,
 * and where in it a place is. The same way in both directions, or a fourth row, is no corner.
 *
 * @param side  bars to the east, or as a negative number to the west
 * @param front bars to the south, or as a negative number to the north
 * @param up    bars straight up
 * @param whole false when a row goes on where nobody can look now
 */
public record AxisRows(int side, int front, int up, boolean whole) {
    /** Shorter rows are somebody's pile of bars. */
    public static final int LEAST = 3;
    /** From a row on the floor to the first place that does not touch it, which keeps the work and the rows apart. */
    public static final int APART = 2;

    public enum Seen { BAR, OTHER, UNKNOWN }

    @FunctionalInterface
    public interface Look {
        Seen at(int x, int y, int z);
    }

    public enum Axis { SIDE, FRONT, UP }

    /**
     * Why a work does not fit between the rows.
     *
     * @param needs bars that the row should have, or 0 when the work is behind the row or touches it
     */
    public record Fault(Axis axis, int needs, int has) {
    }

    /** @param most bars of a row that count */
    public static Optional<AxisRows> read(Look look, int most) {
        boolean[] unknown = new boolean[1];
        int east = row(look, 1, 0, 0, most, unknown);
        int west = row(look, -1, 0, 0, most, unknown);
        int south = row(look, 0, 0, 1, most, unknown);
        int north = row(look, 0, 0, -1, most, unknown);
        int up = row(look, 0, 1, 0, most, unknown);
        // The row up is loaded with the Anchor, so that an Anchor without one is no corner, whatever lies beside it.
        if (up < LEAST) {
            return Optional.empty();
        }
        if (unknown[0]) {
            return Optional.of(new AxisRows(east - west, south - north, up, false));
        }
        return Math.min(east, west) > 0 || Math.min(south, north) > 0 || Math.max(east, west) < LEAST || Math.max(south, north) < LEAST
                ? Optional.empty() : Optional.of(new AxisRows(east - west, south - north, up, true));
    }

    private static int row(Look look, int x, int y, int z, int most, boolean[] unknown) {
        for (int i = 1; i <= most; i++) {
            Seen seen = look.at(x * i, y * i, z * i);
            if (seen != Seen.BAR) {
                unknown[0] |= seen == Seen.UNKNOWN;
                return i - 1;
            }
        }
        return most;
    }

    /** True for the place of one of its bars, counted from the Anchor. */
    public boolean holds(Node bar) {
        return bar.y() == 0 && bar.z() == 0 && within(bar.x(), side) || bar.y() == 0 && bar.x() == 0 && within(bar.z(), front) || bar.x() == 0 && bar.z() == 0 && within(bar.y(), up);
    }

    private static boolean within(int place, int row) {
        return place * Integer.signum(row) > 0 && Math.abs(place) <= Math.abs(row);
    }

    public int length(Axis axis) {
        return Math.abs(switch (axis) {
            case SIDE -> side;
            case FRONT -> front;
            case UP -> up;
        });
    }

    private int along(Axis axis, Node place) {
        return switch (axis) {
            case SIDE -> place.x() * Integer.signum(side);
            case FRONT -> place.z() * Integer.signum(front);
            case UP -> place.y();
        };
    }

    /** @param places of the whole work, counted from the Anchor */
    public Optional<Fault> fault(Collection<Node> places) {
        for (Axis axis : Axis.values()) {
            if (places.stream().anyMatch(place -> along(axis, place) < (axis == Axis.UP ? 1 : APART))) {
                return Optional.of(new Fault(axis, 0, length(axis)));
            }
        }
        return List.of(Axis.values()).stream().map(axis -> new Fault(axis, places.stream().mapToInt(place -> along(axis, place)).max().orElse(0), length(axis)))
                .filter(fault -> fault.needs() > fault.has()).findFirst();
    }
}
