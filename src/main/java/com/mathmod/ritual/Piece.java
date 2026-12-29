package com.mathmod.ritual;

import com.mathmod.drawing.Slice;
import com.mathmod.solid.Itself;
import com.mathmod.structure.Cell;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The solid that a Lathe turns, slice by slice: at each height, the drawn slice as large as the mould is wide there. The
 * drawing says how many times larger than the mould it gets, by how far its corners are from the Anchor.
 *
 * @param mould  half of its outline: x counts away from the axis, y up from the lowest slice, and z is 0
 * @param itself {@code null} for the whole solid. Otherwise only the parts of it that a piece in the air says are put up, in a
 *               cube that stands on the lowest slice
 */
public record Piece(Slice slice, Set<Cell> mould, @Nullable Itself itself) {
    /** Farthest block from the Anchor, and the most slices. */
    public static final int MAX_RADIUS = 32;
    public static final int MAX_HEIGHT = 64;
    /**
     * Places that lie on an edge count as outside of it, in spite of rounding. A circle would otherwise get a single block on
     * each of its four sides.
     */
    private static final double EDGE = 1.0E-6D;

    /**
     * @param x     blocks to the east of the axis
     * @param z     blocks to the south of it
     * @param mould the block of the mould that it is made of
     */
    public record Part(int x, int z, Cell mould) {
    }

    public Piece {
        mould = Set.copyOf(mould);
    }

    public Piece(Slice slice, Set<Cell> mould) {
        this(slice, mould, null);
    }

    /** The side of the cube for the parts: the largest that fits in the solid and can be cut without a rest. 0 without them. */
    public int side() {
        if (itself == null) {
            return 0;
        }
        int least = Integer.MAX_VALUE;
        if (!itself.flat().get(0) || !itself.flat().get(2)) {
            int reach = (int) Math.floor(radius());
            int widest = mould.stream().mapToInt(Cell::x).max().orElseThrow();
            int far = 0;
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) > far && away(x, z) <= widest) {
                        far = Math.max(Math.abs(x), Math.abs(z));
                    }
                }
            }
            least = 2 * far + 1;
        }
        return itself.whole(itself.flat().get(1) ? least : Math.min(least, height()));
    }

    private int away(int x, int z) {
        return (int) Math.floor(slice.reach(x, z) + 0.5D + EDGE);
    }

    public double times() {
        return slice.radius();
    }

    /** From the axis to the farthest corner, in blocks. */
    public double radius() {
        return times() * (mould.stream().mapToInt(Cell::x).max().orElseThrow() + 0.5D);
    }

    public int height() {
        return (int) Math.ceil((mould.stream().mapToInt(Cell::y).max().orElseThrow() + 1) * times() - 0.5D);
    }

    public boolean fits() {
        return radius() <= MAX_RADIUS && height() <= MAX_HEIGHT;
    }

    /** The layer of the mould that a slice comes from. */
    public int layer(int y) {
        return (int) Math.floor((y + 0.5D) / times() + EDGE);
    }

    /** The block of the mould that a place is made of. Empty for a place that is not a part of the solid. */
    public Optional<Cell> at(int x, int y, int z) {
        Cell cell = new Cell(away(x, z), layer(y), 0);
        return mould.contains(cell) && !hollow(x, z) ? Optional.of(cell) : Optional.empty();
    }

    private boolean hollow(int x, int z) {
        return !slice.hole().isEmpty() && slice.hollow(x, z, radius() / times());
    }

    /** The blocks of one slice, clockwise from north, as it is turned. */
    public List<Part> parts(int y) {
        int reach = (int) Math.floor(radius());
        List<Part> parts = new ArrayList<>();
        int side = side();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                int east = x;
                int south = z;
                at(x, y, z).filter(cell -> itself == null || itself.holds(east, y - side / 2, south, side)).ifPresent(cell -> parts.add(new Part(east, south, cell)));
            }
        }
        parts.sort(Comparator.<Part>comparingDouble(part -> turn(part.x(), part.z())).thenComparingInt(part -> part.x() * part.x() + part.z() * part.z()));
        return List.copyOf(parts);
    }

    /** The edge of a slice in one direction, in blocks from the axis. 0 for an empty slice. */
    public double edge(int y, double angle) {
        int layer = layer(y);
        double width = mould.stream().filter(cell -> cell.y() == layer).mapToInt(Cell::x).max().orElse(-1) + 0.5D;
        return width < 0.0D ? 0.0D : width / slice.reach(Math.sin(angle), -Math.cos(angle));
    }

    /** Clockwise from north, from 0 to a full turn. */
    private static double turn(int x, int z) {
        double angle = Math.atan2(x, -z);
        return angle < 0.0D ? angle + Math.PI * 2.0D : angle;
    }
}
