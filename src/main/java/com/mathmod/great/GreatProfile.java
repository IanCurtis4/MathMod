package com.mathmod.great;

import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The circle of chalk that stands over the middle of a great figure, on blocks. When it turns around the upright line through
 * the Anchor, it makes the shell where the ritual holds.
 *
 * @param alongX true for the plane from west to east, false for the one from north to south
 * @param radius in whole blocks, so that the lowest and the highest of its blocks are exactly over the Anchor
 * @param drawn  which part of it is chalk on one arc of blocks
 */
public record GreatProfile(boolean alongX, int radius, Drawn drawn) {
    public static final int MIN_RADIUS = 3;
    public static final int MAX_RADIUS = 8;
    /** Blocks from the middle that no shell goes past. */
    public static final int MAX_REACH = 128;
    /** The lowest place over the Anchor that a circle can be aimed at. */
    private static final double LOWEST_AIM = 0.5D;
    /** A circle this much larger than the largest one is still meant as that one. */
    private static final double SLACK = 4.0D;

    public enum Drawn {
        /** Only a golden guide. */
        NOTHING,
        /** From the lowest block to the highest, on the west or north side. */
        FIRST,
        /** The other side: east or south. */
        SECOND,
        ALL;

        boolean holds(Cell cell) {
            return switch (this) {
                case NOTHING -> false;
                case FIRST -> cell.across() <= 0;
                case SECOND -> cell.across() >= 0;
                case ALL -> true;
            };
        }
    }

    /**
     * A block in the plane of the circle.
     *
     * @param across from the Anchor to the east or the south
     * @param up     over the Anchor
     */
    public record Cell(int across, int up) {
    }

    /** A new one, which is only a guide. */
    public GreatProfile(boolean alongX, int radius) {
        this(alongX, radius, Drawn.NOTHING);
    }

    public static boolean fits(int radius) {
        return radius >= MIN_RADIUS && radius <= MAX_RADIUS;
    }

    /** Blocks from the Anchor up to the middle of the circle, and of the shell. */
    public int height() {
        return radius + 1;
    }

    /** How far the shell goes in the world: once more than the figure on the floor is wide, for each block of this circle. */
    public double reach(GreatFigure figure) {
        return Math.min(MAX_REACH, radius * figure.radius());
    }

    public boolean stands() {
        return drawn != Drawn.NOTHING;
    }

    public GreatProfile with(Drawn next) {
        return new GreatProfile(alongX, radius, next);
    }

    /** The blocks that the whole circle goes through, from the lowest one up. */
    public List<Cell> cells() {
        return DrawnPixels.cells(new Stroke.Circle(Spot.CENTER, radius, false)).stream().map(cell -> new Cell(cell.x(), height() - cell.z()))
                .sorted(Comparator.comparingInt(Cell::up).thenComparingInt(Cell::across)).toList();
    }

    /** The blocks of a part of the circle. */
    public List<Cell> cells(Drawn part) {
        return cells().stream().filter(part::holds).toList();
    }

    /** Pieces of chalk for a part of it. */
    public int chalk(Drawn part) {
        double length = new Stroke.Circle(Spot.CENTER, radius, false).length() * (part == Drawn.ALL ? 1.0D : 0.5D);
        return part == Drawn.NOTHING ? 0 : (int) Math.ceil(length / Stroke.BLOCKS_PER_CHALK);
    }

    /** The largest part whose blocks all stand, or nothing. */
    public Drawn ready(List<Cell> standing) {
        return Stream.of(Drawn.ALL, Drawn.FIRST, Drawn.SECOND).filter(part -> standing.containsAll(cells(part))).findFirst().orElse(Drawn.NOTHING);
    }

    /** The blocks that are still missing on the side that lacks the fewest. */
    public List<Cell> missing(List<Cell> standing) {
        return Stream.of(Drawn.FIRST, Drawn.SECOND).map(part -> cells(part).stream().filter(cell -> !standing.contains(cell)).toList())
                .min(Comparator.comparingInt(List::size)).orElseThrow();
    }

    /**
     * The circle through the place that somebody looks at, in the plane that faces them more.
     *
     * @param x     the eyes, counted from the middle of the Anchor, as {@code y} and {@code z}
     * @param lookX the way they look, as {@code lookY} and {@code lookZ}
     * @param far   blocks from the eyes at which the plane still counts
     */
    public static Optional<GreatProfile> aimed(double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        boolean alongX = Math.abs(lookZ) >= Math.abs(lookX);
        double toward = alongX ? lookZ : lookX;
        double share = -(alongX ? z : x) / toward;
        if (toward == 0.0D || share <= 0.0D || share * Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ) > far) {
            return Optional.empty();
        }
        double across = alongX ? x + lookX * share : z + lookZ * share;
        // The lowest place of the circle is one block over the Anchor.
        double up = y + lookY * share - 1.0D;
        if (up < LOWEST_AIM) {
            return Optional.empty();
        }
        double radius = (across * across + up * up) / (2.0D * up);
        return radius > MAX_RADIUS + SLACK ? Optional.empty()
                : Optional.of(new GreatProfile(alongX, (int) Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, Math.round(radius)))));
    }
}
