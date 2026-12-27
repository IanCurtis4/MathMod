package com.mathmod.great;

import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The outline of chalk that stands over an Anchor, on blocks. When it turns around the upright line through the Anchor, it makes
 * a solid: a circle makes a ball, and a rectangle makes a column or a disc. Over a great figure it is always a circle, and the
 * shell where the ritual holds is a larger one. Over a great triangle it is the tip of a drill: a small circle at the end of an arm
 * that leaves the axis. Both sides are the same, so one of them is enough. A pole on the axis, with the same small circle on top, is
 * the tip of the other drill, and stands only as a whole.
 *
 * @param alongX true for the plane from west to east, false for the one from north to south
 * @param radius in whole blocks, so that the lowest and the highest of its blocks are exactly over the Anchor. For a rectangle,
 *               blocks from the axis to its sides. For a tip, blocks from the axis to its middle, which are the Step of the drill
 * @param tall   blocks from the bottom of a rectangle to its top, or 0 for a circle, or {@link #TIP}, or {@link #POLE}
 * @param drawn  which part of it is chalk on one arc of blocks
 */
public record GreatProfile(boolean alongX, int radius, int tall, Drawn drawn) {
    public static final int MIN_RADIUS = 3;
    public static final int MAX_RADIUS = 8;
    /** The smallest rectangle: blocks from the axis to a side, and also from the bottom to the top. */
    public static final int MIN_SIDE = 2;
    public static final int MAX_TALL = 16;
    /** Stands for the height of a drill tip, which is always the same. */
    public static final int TIP = -1;
    /** Stands for the height of a pole, which is always the same too. */
    public static final int POLE = -2;
    /** The Step of a drill: blocks from one turn of its gallery to the next. */
    public static final int MIN_STEP = 6;
    public static final int MAX_STEP = 12;
    /** Blocks from the axis to the farthest block of any outline. */
    public static final int MOST_ACROSS = MAX_STEP + 1;
    /** How many times the figure on the floor a drill reaches. */
    private static final int DRILL_REACH = 4;
    /** Blocks from the Anchor up to the middle of the small circle on a pole. */
    private static final int POLE_HEIGHT = 7;
    /** Pieces of half a block from the Anchor up to that circle. */
    private static final int POLE_CUTS = 2 * POLE_HEIGHT - 3;
    /** Nearer to the axis than this, somebody who aims means a pole. */
    private static final double POLE_AIM = 3.0D;
    /** Pieces around the small circle of a tip. */
    private static final int TIP_CUTS = 12;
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

    /** A new circle, which is only a guide. */
    public GreatProfile(boolean alongX, int radius) {
        this(alongX, radius, Drawn.NOTHING);
    }

    public GreatProfile(boolean alongX, int radius, Drawn drawn) {
        this(alongX, radius, 0, drawn);
    }

    /** A new rectangle, which is only a guide. */
    public static GreatProfile box(boolean alongX, int side, int tall) {
        return new GreatProfile(alongX, side, tall, Drawn.NOTHING);
    }

    /** The tip of a drill, which is only a guide. */
    public static GreatProfile tip(boolean alongX, int step) {
        return new GreatProfile(alongX, step, TIP, Drawn.NOTHING);
    }

    /** The tip of the drill that goes down, which is only a guide. Its Step is the height of a sheet. */
    public static GreatProfile pole(boolean alongX) {
        return new GreatProfile(alongX, Descent.SHEET, POLE, Drawn.NOTHING);
    }

    public static boolean fits(int radius, int tall) {
        if (tall == POLE) {
            return radius == Descent.SHEET;
        }
        if (tall == TIP) {
            return radius >= MIN_STEP && radius <= MAX_STEP;
        }
        return radius <= MAX_RADIUS && (tall == 0 ? radius >= MIN_RADIUS : radius >= MIN_SIDE && tall >= MIN_SIDE && tall <= MAX_TALL);
    }

    public boolean round() {
        return tall == 0;
    }

    public boolean drills() {
        return tall == TIP;
    }

    /** True for the tip of the drill that goes down. */
    public boolean dives() {
        return tall == POLE;
    }

    /** Blocks from the Anchor up to the middle of the outline, and of the shell. For a pole, to the middle of its circle. */
    public double height() {
        return dives() ? POLE_HEIGHT : 1.0D + slices() / 2.0D;
    }

    /** Blocks from the Anchor up to the highest one of the outline. */
    public int top() {
        return slices() + 1;
    }

    // ---- the solid that it makes when it turns

    /** Layers of one block, from the bottom to the top. */
    public int slices() {
        return round() ? 2 * radius : drills() ? 2 : dives() ? POLE_HEIGHT : tall;
    }

    public double volume() {
        return round() ? 4.0D / 3.0D * Math.PI * radius * radius * radius : Math.PI * radius * radius * tall;
    }

    public double surface() {
        return round() ? 4.0D * Math.PI * radius * radius : 2.0D * Math.PI * radius * (radius + tall);
    }

    /** Blocks from the axis to the solid at a height over the Anchor, or a negative number past its top and bottom. */
    public double width(double up) {
        double from = Math.abs(up - height());
        return from > slices() / 2.0D ? -1.0D : round() ? Math.sqrt(radius * radius - from * from) : radius;
    }

    // ---- the way around the outline

    /** Pieces of about half a block that it is cut into. A cut always falls on the lowest and the highest place, and on each edge. */
    public int cuts() {
        return round() ? 4 * (int) Math.ceil(Math.PI * radius) : drills() ? 2 * (TIP_CUTS + 2 * (radius - 1)) : dives() ? POLE_CUTS + TIP_CUTS : 8 * radius + 4 * tall;
    }

    /**
     * The place of a cut, as blocks across and up.
     *
     * @param cut from 0 at the lowest place, going first to the east or the south
     * @param out blocks that the place is outside of the outline
     */
    public double[] at(int cut, double out) {
        if (round()) {
            double angle = Math.PI * 2.0D * cut / cuts();
            return new double[]{Math.sin(angle) * (radius + out), height() - Math.cos(angle) * (radius + out)};
        }
        if (dives()) {
            // Up the pole, and then once around the small circle.
            double angle = Math.PI * 2.0D * (cut - POLE_CUTS) / TIP_CUTS;
            return cut < POLE_CUTS ? new double[]{out, 0.5D + cut / 2.0D} : new double[]{Math.sin(angle) * (1.0D + out), POLE_HEIGHT - Math.cos(angle) * (1.0D + out)};
        }
        int half = cuts() / 2;
        if (drills()) {
            // Around the small circle, and then along the arm to the axis. The other side goes back in a mirror.
            int way = cut > half ? 2 * half - cut : cut;
            double angle = Math.PI + Math.PI * 2.0D * way / TIP_CUTS;
            double across = way < TIP_CUTS ? radius + Math.cos(angle) * (1.0D + out) : radius - 1.0D - (way - TIP_CUTS) / 2.0D;
            return new double[]{cut > half ? -across : across, height() + (way < TIP_CUTS ? Math.sin(angle) * (1.0D + out) : out)};
        }
        int here = Math.floorMod(cut, 2 * half);
        // The other side is the same one in a mirror.
        int way = here > half ? 2 * half - here : here;
        double across = Math.min(radius, Math.min(way, half - way) / 2.0D);
        double up = 1.0D + Math.clamp((way - 2 * radius) / 2.0D, 0.0D, tall);
        double wider = across == radius ? across + out : across;
        double higher = up == 1.0D ? up - out : up == 1.0D + tall ? up + out : up;
        return new double[]{here > half ? -wider : wider, higher};
    }

    /** The way out between a cut and the next one, one block long, as across and up. */
    public double[] outward(int cut) {
        double[] from = at(cut, 0.0D);
        double[] to = at(cut + 1, 0.0D);
        double across = to[0] - from[0];
        double up = to[1] - from[1];
        double length = Math.hypot(across, up);
        return new double[]{up / length, -across / length};
    }

    /** Blocks from a place to the outline, less than 0 inside of it. */
    public double away(double across, double up) {
        if (drills()) {
            double side = Math.abs(across);
            return Math.min(Math.abs(Math.hypot(side - radius, up - height()) - 1.0D), Math.hypot(Math.max(0.0D, side - radius + 1.0D), up - height()));
        }
        if (dives()) {
            return Math.min(Math.abs(Math.hypot(across, up - POLE_HEIGHT) - 1.0D), Math.hypot(across, Math.max(0.0D, up - POLE_HEIGHT + 1.0D)));
        }
        return round() ? Math.hypot(across, up - height()) - radius : Math.max(Math.abs(across) - radius, Math.abs(up - height()) - tall / 2.0D);
    }

    /** How far the shell goes in the world: once more than the figure on the floor is wide, for each block of this circle. For a drill, how far it goes. */
    public double reach(GreatFigure figure) {
        return drills() || dives() ? DRILL_REACH * figure.radius() : Math.min(Ranges.GREAT_REACH.count(), radius * figure.radius());
    }

    public boolean stands() {
        return drawn != Drawn.NOTHING;
    }

    public GreatProfile with(Drawn next) {
        return new GreatProfile(alongX, radius, tall, next);
    }

    /** The blocks that the whole outline goes through, from the lowest one up. */
    public List<Cell> cells() {
        Stream<Cell> cells = round() ? DrawnPixels.cells(new Stroke.Circle(Spot.CENTER, radius, false)).stream().map(cell -> new Cell(cell.x(), radius + 1 - cell.z()))
                : drills() ? tipCells() : dives() ? poleCells() : IntStream.rangeClosed(-radius, radius).boxed().flatMap(across -> IntStream.rangeClosed(1, top())
                        .filter(up -> Math.abs(across) == radius || up == 1 || up == top()).mapToObj(up -> new Cell(across, up)));
        return cells
                .sorted(Comparator.comparingInt(Cell::up).thenComparingInt(Cell::across)).toList();
    }

    /** An arm to each side, with eight blocks around its end. */
    private Stream<Cell> tipCells() {
        int middle = (int) height();
        return Stream.concat(IntStream.rangeClosed(2 - radius, radius - 2).mapToObj(across -> new Cell(across, middle)),
                Stream.of(-radius, radius).flatMap(end -> IntStream.rangeClosed(end - 1, end + 1).boxed().flatMap(across -> IntStream.rangeClosed(middle - 1, middle + 1)
                        .filter(up -> across != end.intValue() || up != middle).mapToObj(up -> new Cell(across, up)))));
    }

    /** A pole, with eight blocks around its end. */
    private static Stream<Cell> poleCells() {
        return Stream.concat(IntStream.rangeClosed(1, POLE_HEIGHT - 2).mapToObj(up -> new Cell(0, up)),
                IntStream.rangeClosed(-1, 1).boxed().flatMap(across -> IntStream.rangeClosed(POLE_HEIGHT - 1, POLE_HEIGHT + 1)
                        .filter(up -> across != 0 || up != POLE_HEIGHT).mapToObj(up -> new Cell(across, up))));
    }

    /** The blocks of a part of the circle. A pole has no halves. */
    public List<Cell> cells(Drawn part) {
        return dives() ? part.holds(new Cell(0, 0)) ? cells() : List.of() : cells().stream().filter(part::holds).toList();
    }

    /** Pieces of chalk for a part of it. */
    public int chalk(Drawn part) {
        if (dives()) {
            return part == Drawn.NOTHING ? 0 : (int) Math.ceil((POLE_HEIGHT - 1.5D + Math.PI * 2.0D) / Prices.BLOCKS_PER_CHALK.now());
        }
        double length = (round() ? new Stroke.Circle(Spot.CENTER, radius, false).length() : drills() ? 2.0D * (radius - 1.0D + Math.PI * 2.0D) : 4.0D * radius + 2.0D * tall) * (part == Drawn.ALL ? 1.0D : 0.5D);
        return part == Drawn.NOTHING ? 0 : (int) Math.ceil(length / Prices.BLOCKS_PER_CHALK.now());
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
        Aim aim = aim(x, y, z, lookX, lookY, lookZ, far);
        if (aim == null) {
            return Optional.empty();
        }
        double radius = (aim.across * aim.across + aim.up * aim.up) / (2.0D * aim.up);
        return radius > Ranges.ARC_MOST.count() + SLACK ? Optional.empty()
                : Optional.of(new GreatProfile(aim.alongX, (int) Math.clamp(Math.round(radius), Ranges.ARC_LEAST.count(), Ranges.ARC_MOST.count())));
    }

    /** The same for a rectangle with its upper corner at that place. */
    public static Optional<GreatProfile> aimedBox(double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        Aim aim = aim(x, y, z, lookX, lookY, lookZ, far);
        return aim == null || Math.abs(aim.across) > MAX_RADIUS + SLACK || aim.up > MAX_TALL + SLACK ? Optional.empty()
                : Optional.of(box(aim.alongX, (int) Math.clamp(Math.round(Math.abs(aim.across)), MIN_SIDE, MAX_RADIUS), (int) Math.clamp(Math.round(aim.up), MIN_SIDE, MAX_TALL)));
    }

    /** The same for the tip of a drill, whose arm ends there. Near the axis it is a pole. */
    public static Optional<GreatProfile> aimedTip(double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        Aim aim = aim(x, y, z, lookX, lookY, lookZ, far);
        return aim == null || Math.abs(aim.across) > MAX_STEP + SLACK ? Optional.empty()
                : Math.abs(aim.across) < POLE_AIM ? Optional.of(pole(aim.alongX))
                : Optional.of(tip(aim.alongX, (int) Math.clamp(Math.round(Math.abs(aim.across)), MIN_STEP, MAX_STEP)));
    }

    /** @param up over the lowest place of an outline, which is one block over the Anchor */
    private record Aim(boolean alongX, double across, double up) {
    }

    private static Aim aim(double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        boolean alongX = Math.abs(lookZ) >= Math.abs(lookX);
        double toward = alongX ? lookZ : lookX;
        double share = -(alongX ? z : x) / toward;
        if (toward == 0.0D || share <= 0.0D || share * Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ) > far) {
            return null;
        }
        double across = alongX ? x + lookX * share : z + lookZ * share;
        double up = y + lookY * share - 1.0D;
        return up < LOWEST_AIM ? null : new Aim(alongX, across, up);
    }
}
