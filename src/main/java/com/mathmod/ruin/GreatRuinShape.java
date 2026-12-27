package com.mathmod.ruin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Where a giant ruin has a block, counted from its middle and its floor. A column is worked out by itself, so a chunk only
 * asks for its own ones, and the answer is the same in whatever order they are made.
 */
public final class GreatRuinShape {
    /** No part of a shape is over this much of the middle, so that the floor with the chalk fits under it. */
    public static final int COURT = 9;
    /** Safety, not balance: the most blocks that one chunk may get, whatever a file says. The rest of that chunk stays open. */
    public static final int MOST_IN_CHUNK = 12_000;

    public enum Part { NONE, WALL, ACCENT }

    /** A whole turn has this many arcs of the Meridians, two in each plane. */
    private static final int ARCS = 12;
    /** Blocks from one floor of the Towers to the next. */
    private static final int STOREY = 8;
    /** A heap is less steep than this many blocks for each block up. */
    private static final double HEAP = 1.6D;
    private static final double QUARTER = Math.PI / 2.0D;

    private record Cell(int x, int y, int z) {
    }

    private final GreatRuin ruin;
    private final int radius;
    private final int height;
    private final int thickness;
    private final double standing;
    /** Which arcs are whole, for the Meridians. */
    private final boolean[] whole = new boolean[ARCS];
    /** What fell from the upper half of the Hourglass. */
    private final Set<Cell> heap = new HashSet<>();
    private final int reach;

    public GreatRuinShape(GreatRuin ruin, GreatRuinRule rule) {
        this.ruin = ruin;
        radius = rule.radius();
        height = rule.height();
        thickness = rule.thickness();
        standing = rule.standing() / 100.0D;
        if (ruin == GreatRuin.MERIDIANS) {
            List<Integer> arcs = new ArrayList<>();
            for (int arc = 0; arc < ARCS; arc++) {
                arcs.add(arc);
            }
            arcs.sort(Comparator.comparingDouble(arc -> noise(arc, 7, 1)));
            arcs.subList(0, (int) Math.round(ARCS * standing)).forEach(arc -> whole[arc] = true);
        }
        reach = ruin == GreatRuin.HOURGLASS ? fall() : radius;
    }

    /** From the middle to the farthest block, along each axis. */
    public int reach() {
        return reach;
    }

    /** From the middle to where the ground has to carry it. */
    public int foot() {
        return radius;
    }

    public int height() {
        return height;
    }

    /** @param out gets one part for each block up, and has at least {@link #height} places. False for an empty column */
    public boolean column(int x, int z, Part[] out) {
        Arrays.fill(out, 0, height, Part.NONE);
        if (Math.max(Math.abs(x), Math.abs(z)) > reach) {
            return false;
        }
        double far = Math.hypot(x, z);
        double turn = Math.atan2(z, x);
        boolean some = false;
        for (int y = 0; y < height; y++) {
            out[y] = switch (ruin) {
                case DOME -> dome(x, y, z, far, turn);
                case MERIDIANS -> far > radius + 1 ? Part.NONE : meridians(x, y, z, far, turn);
                case SUM -> sum(x, y, z);
                case TOWERS -> towers(x, y, z);
                case HOURGLASS -> hourglass(x, y, z, far, turn);
            };
            some |= out[y] != Part.NONE;
        }
        return some;
    }

    // ---- the five of them

    private Part dome(int x, int y, int z, double far, double turn) {
        int drum = height - radius;
        double from = y < drum ? far : Math.hypot(far, y - drum + 0.5D);
        if (from > radius + 0.5D || from <= radius + 0.5D - thickness) {
            return Part.NONE;
        }
        if (y < 6 && Math.min(Math.abs(x), Math.abs(z)) <= (y < 5 ? 2 : 1)) {
            return Part.NONE;
        }
        // The top stays, for a roof over the chalk.
        double gap = (1.0D - standing) * Math.PI + (coarse(x, y, z) - 0.5D) * 0.3D;
        if (standing < 1.0D && far > COURT + 2 && y >= 1 + 4.0D * coarse(x, 0, z) && between(turn, QUARTER / 2.0D) < gap) {
            return Part.NONE;
        }
        boolean rib = far * Math.sin(between(turn, Math.round(turn / (QUARTER / 2.0D)) * QUARTER / 2.0D)) < 1.0D;
        return y == 0 || y == drum - 1 || y >= drum && rib ? Part.ACCENT : Part.WALL;
    }

    private Part meridians(int x, int y, int z, double far, double turn) {
        double from = Math.hypot(far, y + 0.5D);
        if (from > radius + 0.5D || from <= radius + 0.5D - thickness) {
            return Part.NONE;
        }
        double each = Math.PI * 2.0D / ARCS;
        int arc = Math.floorMod((int) Math.round(turn / each), ARCS);
        double rise = Math.atan2(y + 0.5D, far) / QUARTER;
        if (Math.abs(far * Math.sin(turn - arc * each)) <= thickness / 2.0D) {
            if (!whole[arc] && rise > 0.2D + 0.4D * noise(arc, 3, 5) + 0.03D * coarse(x, y, z)) {
                return Part.NONE;
            }
            // A line at every 15 degrees, as on an instrument.
            double line = rise * 6.0D;
            return Math.abs(line - Math.round(line)) * QUARTER / 6.0D * radius < 0.8D ? Part.ACCENT : Part.WALL;
        }
        int low = Math.floorMod((int) Math.floor(turn / each), ARCS);
        return Math.abs(y - radius / 2) <= 1 && whole[low] && whole[(low + 1) % ARCS] ? Part.ACCENT : Part.NONE;
    }

    private Part sum(int x, int y, int z) {
        int side = 2 * radius;
        int base = 0;
        while (y >= base + side) {
            base += side;
            side /= 2;
        }
        int half = side / 2;
        int west = side == 1 ? x : x + half;
        int north = side == 1 ? z : z + half;
        int up = y - base;
        if (west < 0 || north < 0 || west >= side || north >= side) {
            return Part.NONE;
        }
        int deep = side >= 16 ? thickness : side >= 8 ? 1 : side;
        int beside = Math.min(west, side - 1 - west);
        int along = Math.min(north, side - 1 - north);
        // The first one has no floor of its own, and each other one stands on the roof of the one before.
        int over = base == 0 ? side - 1 - up : Math.min(up, side - 1 - up);
        int faces = (beside < deep ? 1 : 0) + (along < deep ? 1 : 0) + (over < deep ? 1 : 0);
        if (faces == 0) {
            return Part.NONE;
        }
        if (side >= 8 && over >= deep && faces == 1) {
            // A door in each side of the first one, and windows higher up.
            int across = (beside < deep ? along : beside);
            if (across >= side / 4 && up < side * 5 / 8 && (base == 0 || up >= side / 4)) {
                return Part.NONE;
            }
        }
        if (side >= 16 && standing < 1.0D && y >= 1 + 3.0D * coarse(x, 0, z)
                && (west + north + 1.0D) / half - 2.0D > 2.0D * standing + (coarse(x, y, z) - 0.5D) * 0.2D) {
            return Part.NONE;
        }
        return faces > 1 ? Part.ACCENT : Part.WALL;
    }

    private Part towers(int x, int y, int z) {
        int wide = (radius - COURT - 1) / 2;
        int middle = radius - wide;
        int storey = y % STOREY;
        boolean east = x > 0;
        // The west tower is whole. The east one ends between two floors.
        double top = height * standing + 3.0D * coarse(x, 0, z);
        double far = Math.hypot(Math.abs(x) - middle, z);
        if (far <= wide + 0.5D) {
            if (east && y >= top) {
                return Part.NONE;
            }
            if (far <= wide + 0.5D - thickness) {
                return storey == STOREY - 1 && y < height - 1 && far > 1.5D ? Part.WALL : Part.NONE;
            }
            boolean inward = Math.abs(x) < middle;
            if (Math.abs(z) <= 1 && inward && (y < 4 || y >= STOREY && storey < 3) || z == 0 && !inward && storey > 2 && storey < 6) {
                return Part.NONE;
            }
            if (y == height - 1 && Math.floorMod(x + z, 2) == 0) {
                return Part.NONE;
            }
            return storey == STOREY - 1 ? Part.ACCENT : Part.WALL;
        }
        // From each floor to the same one of the other tower.
        if (storey == STOREY - 1 && y < height - 1 && Math.abs(z) <= 1 && Math.abs(x) < middle && (y < height * standing || x <= -2 + 3.0D * coarse(y, 0, z))) {
            return z == 0 ? Part.ACCENT : Part.WALL;
        }
        return Part.NONE;
    }

    private Part hourglass(int x, int y, int z, double far, double turn) {
        if (heap.contains(new Cell(x, y, z))) {
            return Part.ACCENT;
        }
        return lost(x, y, z, far, turn) ? Part.NONE : bulbs(x, y, z, far);
    }

    /** Both halves as they were, one the mirror of the other. */
    private Part bulbs(int x, int y, int z, double far) {
        double middle = height / 2.0D;
        double wide = Math.max(2.0D, radius * Math.abs(y + 0.5D - middle) / (middle - 0.5D));
        if (far > wide + 0.5D || wide > 2.0D && far <= wide + 0.5D - thickness) {
            return Part.NONE;
        }
        if (y < 5 && Math.min(Math.abs(x), Math.abs(z)) <= (y < 4 ? 2 : 1)) {
            return Part.NONE;
        }
        return y == 0 || y == height - 1 || Math.abs(y + 0.5D - middle) < 1.0D ? Part.ACCENT : Part.WALL;
    }

    private boolean lost(int x, int y, int z, double far, double turn) {
        return standing < 1.0D && y > height / 2 + 3 && between(turn, 0.0D) < (1.0D - standing) * Math.PI + (coarse(x, y, z) - 0.5D) * 0.3D && bulbs(x, y, z, far) != Part.NONE;
    }

    /** Heaps up as many blocks as are gone from the upper half, beside the lower one. @return how far that goes */
    private int fall() {
        int gone = 0;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = height / 2; y < height; y++) {
                    if (lost(x, y, z, Math.hypot(x, z), Math.atan2(z, x))) {
                        gone++;
                    }
                }
            }
        }
        if (gone == 0) {
            return radius;
        }
        int wide = (int) Math.ceil(Math.cbrt(gone * 3.0D * HEAP / Math.PI)) + 1;
        int middle = radius + wide + 1;
        List<Cell> places = new ArrayList<>();
        for (int x = -wide; x <= wide; x++) {
            for (int z = -wide; z <= wide; z++) {
                for (int y = 0; y <= wide; y++) {
                    places.add(new Cell(x, y, z));
                }
            }
        }
        places.sort(Comparator.<Cell>comparingDouble(cell -> Math.hypot(cell.x, cell.z) + HEAP * cell.y).thenComparingInt(Cell::y).thenComparingInt(Cell::x).thenComparingInt(Cell::z));
        places.subList(0, gone).forEach(cell -> heap.add(new Cell(cell.x + middle, cell.y, cell.z)));
        return middle + wide;
    }

    // ---- numbers

    /** The angle between two directions, never more than half a turn. */
    private static double between(double turn, double other) {
        return Math.abs(Math.IEEEremainder(turn - other, Math.PI * 2.0D));
    }

    /** The same for three blocks each way, so that an edge is ragged and not dust. */
    private static double coarse(int x, int y, int z) {
        return noise(Math.floorDiv(x, 3), Math.floorDiv(y, 3), Math.floorDiv(z, 3));
    }

    /** From 0 to 1, always the same for one place. */
    static double noise(int x, int y, int z) {
        long mixed = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        mixed = (mixed ^ mixed >>> 29) * 0xBF58476D1CE4E5B9L;
        mixed ^= mixed >>> 32;
        return (mixed & 0xFFFFFF) / (double) 0x1000000;
    }
}
