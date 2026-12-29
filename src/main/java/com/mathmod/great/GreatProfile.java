package com.mathmod.great;

import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The outline of chalk that stands over an Anchor, on blocks. When it turns around the upright line through the Anchor, it makes
 * a solid: a circle makes a ball, and a rectangle makes a column or a disc. Over a great figure it is always a circle, and the
 * shell where the ritual holds is a larger one. Over a great triangle it is the tip of a drill: a small circle at the end of an arm
 * that leaves the axis. Over a Ward or a Chamber it can also be an {@link Outline} of straight lines and arcs. Both sides are the same, so one of them is enough. A pole on the axis, with the same small circle on top, is
 * the tip of the other drill, and stands only as a whole.
 *
 * @param alongX true for the plane from west to east, false for the one from north to south
 * @param radius in whole blocks, so that the lowest and the highest of its blocks are exactly over the Anchor. For a rectangle,
 *               blocks from the axis to its sides. For a tip, blocks from the axis to its middle, which are the Step of the drill
 * @param tall   blocks from the bottom of a rectangle to its top, or 0 for a circle, or {@link #TIP}, or {@link #POLE}, or {@link #FREE}
 * @param drawn  which part of it is chalk on one arc of blocks
 * @param free   the lines and arcs of a free outline, or {@code null}
 * @param motion where it goes while it turns
 */
public record GreatProfile(boolean alongX, int radius, int tall, Drawn drawn, @Nullable Outline free, Motion motion) {
    public static final int MIN_RADIUS = 3;
    public static final int MAX_RADIUS = 8;
    /** The smallest rectangle: blocks from the axis to a side, and also from the bottom to the top. */
    public static final int MIN_SIDE = 2;
    public static final int MAX_TALL = 16;
    /** Stands for the height of a drill tip, which is always the same. */
    public static final int TIP = -1;
    /** Stands for the height of a pole, which is always the same too. */
    public static final int POLE = -2;
    /** Stands for the height of a free outline, which knows its own. */
    public static final int FREE = -3;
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
    /** The same for a corner, which may be right over the Anchor. */
    private static final double LOWEST_CORNER = -0.5D;
    /** A circle this much larger than the largest one is still meant as that one. */
    private static final double SLACK = 4.0D;

    private static final Map<Integer, Outline> BALLS = new ConcurrentHashMap<>();
    private static final Map<Integer, Outline> BOXES = new ConcurrentHashMap<>();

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

    public GreatProfile(boolean alongX, int radius, int tall, Drawn drawn) {
        this(alongX, radius, tall, drawn, null);
    }

    public GreatProfile(boolean alongX, int radius, int tall, Drawn drawn, @Nullable Outline free) {
        this(alongX, radius, tall, drawn, free, Motion.NONE);
    }

    /** A free outline, which is only a guide. */
    public static GreatProfile free(boolean alongX, Outline outline) {
        return new GreatProfile(alongX, Math.max(1, (int) Math.round(outline.widest())), FREE, Drawn.NOTHING, outline);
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

    /** The lines of a rectangle or of a free outline. The others go by their own rules. */
    public Optional<Outline> outline() {
        return free != null ? Optional.of(free) : tall > 0 ? Optional.of(BOXES.computeIfAbsent(radius * (MAX_TALL + 1) + tall, any -> Outline.box(radius, tall))) : Optional.empty();
    }

    /** Its lines, with those of a circle. Only the tips of drills have none. */
    private Optional<Outline> lines() {
        return round() ? Optional.of(BALLS.computeIfAbsent(radius, Outline::ball)) : outline();
    }

    /** What it leaves behind when it does more than to turn once. */
    public Optional<Swept> swept() {
        return motion.moves() ? lines().map(lines -> Swept.of(lines, motion)) : Optional.empty();
    }

    /** The height that its shell grows from, over the Anchor. */
    double middle() {
        return lines().orElseThrow().middle();
    }

    public GreatProfile moving(Motion next) {
        return new GreatProfile(alongX, radius, tall, drawn, free, next);
    }

    /** Without what its blocks do not need to know. */
    public GreatProfile still() {
        return moving(Motion.NONE);
    }

    /** False for a guide that closes nothing in yet, or crosses itself. */
    public boolean closes() {
        return free == null || free.closes();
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
        return free != null ? (free.lowest() + free.highest()) / 2.0D : dives() ? POLE_HEIGHT : 1.0D + slices() / 2.0D;
    }

    /** Blocks from the Anchor up to the highest one of the outline. */
    public int top() {
        return free != null ? (int) Math.floor(free.highest() + 0.5D) : slices() + 1;
    }

    // ---- the solid that it makes when it turns

    /** Layers of one block, from the bottom to the top. */
    public int slices() {
        return free != null ? Math.max(1, (int) Math.round(free.highest() - free.lowest())) : round() ? 2 * radius : drills() ? 2 : dives() ? POLE_HEIGHT : tall;
    }

    public double volume() {
        return free != null ? Math.max(0.0D, free.volume()) : round() ? 4.0D / 3.0D * Math.PI * radius * radius * radius : Math.PI * radius * radius * tall;
    }

    public double surface() {
        return free != null ? free.surface() : round() ? 4.0D * Math.PI * radius * radius : 2.0D * Math.PI * radius * (radius + tall);
    }

    /** Blocks from the axis to the solid at a height over the Anchor, or a negative number past its top and bottom. */
    public double width(double up) {
        if (free != null) {
            return free.width(up);
        }
        double from = Math.abs(up - height());
        return from > slices() / 2.0D ? -1.0D : round() ? Math.sqrt(radius * radius - from * from) : radius;
    }

    // ---- the way around the outline

    /** Pieces of about half a block that it is cut into. A cut always falls on the lowest and the highest place, and on each edge. */
    public int cuts() {
        return free != null ? 2 * free.pieces() + (free.loop() ? 2 : 0) : round() ? 4 * (int) Math.ceil(Math.PI * radius) : drills() ? 2 * (TIP_CUTS + 2 * (radius - 1)) : dives() ? POLE_CUTS + TIP_CUTS : 8 * radius + 4 * tall;
    }

    /** True between the last cut of one ring and the first one of the other, where nothing is drawn. */
    public boolean gap(int cut) {
        return free != null && free.loop() && Math.floorMod(cut, free.pieces() + 1) == free.pieces();
    }

    /**
     * The place of a cut, as blocks across and up.
     *
     * @param cut from 0 at the lowest place, going first to the east or the south
     * @param out blocks that the place is outside of the outline
     */
    public double[] at(int cut, double out) {
        if (free != null) {
            int here = Math.floorMod(cut, cuts());
            boolean mirror = here > free.pieces();
            double[] place = free.at(mirror ? cuts() - here - (free.loop() ? 1 : 0) : here, out);
            return new double[]{mirror ? -place[0] : place[0], place[1]};
        }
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
        if (free != null) {
            return free.away(Math.abs(across), up);
        }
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
        if (swept().isPresent()) {
            return radius * Math.min(figure.radius(), Ranges.GREAT_REACH.count() / swept().get().extent());
        }
        if (outline().isPresent()) {
            return radius * Math.min(figure.radius(), Ranges.GREAT_REACH.count() / outline().get().extent());
        }
        return drills() || dives() ? DRILL_REACH * figure.radius() : Math.min(Ranges.GREAT_REACH.count(), radius * figure.radius());
    }

    public boolean stands() {
        return drawn != Drawn.NOTHING;
    }

    public GreatProfile with(Drawn next) {
        return new GreatProfile(alongX, radius, tall, next, free, motion);
    }

    /** The blocks that the whole outline goes through, from the lowest one up. */
    public List<Cell> cells() {
        Stream<Cell> cells = free != null ? free.cells().stream().flatMap(cell -> Stream.of(cell, new Cell(-cell.across(), cell.up()))).distinct() : round() ? DrawnPixels.cells(new Stroke.Circle(Spot.CENTER, radius, false)).stream().map(cell -> new Cell(cell.x(), radius + 1 - cell.z()))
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
        double length = (free != null ? 2.0D * free.length() : round() ? new Stroke.Circle(Spot.CENTER, radius, false).length() : drills() ? 2.0D * (radius - 1.0D + Math.PI * 2.0D) : 4.0D * radius + 2.0D * tall) * (part == Drawn.ALL ? 1.0D : 0.5D);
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

    /**
     * The same for a ruler, which puts one corner after the other. The first one gives a rectangle under it, and each one more goes
     * on from there. The outline ends on the axis.
     *
     * @param beside true to start one that stays beside the axis
     */
    public static Optional<GreatProfile> aimedCorner(@Nullable GreatProfile before, boolean beside, double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        Outline open = before == null ? null : before.outline().filter(outline -> outline.open() && !outline.waits()).orElse(null);
        Aim aim = aim(open == null ? plane(lookX, lookZ) : before.alongX, LOWEST_CORNER, x, y, z, lookX, lookY, lookZ, far);
        if (aim == null || Math.abs(aim.across) > MAX_RADIUS + SLACK || aim.up > MAX_TALL + SLACK) {
            return Optional.empty();
        }
        int across = (int) Math.min(Math.round(Math.abs(aim.across)), MAX_RADIUS);
        int up = (int) Math.clamp(Math.round(aim.up), 0, MAX_TALL);
        if (open != null) {
            return open.with(across, up + 1).map(next -> of(aim.alongX, next));
        }
        if (beside) {
            return Optional.of(free(aim.alongX, Outline.beside(Math.max(1, across), up + 1)));
        }
        int side = across == 0 ? 0 : Math.max(MIN_SIDE, across);
        return Optional.of(of(aim.alongX, Outline.first(side, up + 1)));
    }

    /** The same for a compass over such an outline: the side nearest to that place becomes the arc through it. */
    public static Optional<GreatProfile> aimedBend(GreatProfile before, double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        Aim aim = aim(before.alongX, LOWEST_CORNER, x, y, z, lookX, lookY, lookZ, far);
        return aim == null || Math.abs(aim.across) > MAX_RADIUS + SLACK || aim.up > MAX_TALL + SLACK ? Optional.empty()
                : before.outline().flatMap(outline -> outline.bent(Math.abs(aim.across), aim.up + 1.0D)).map(next -> of(aim.alongX, next).moving(before.motion));
    }

    /** The same for a compass that draws a circle beside the axis: first its middle, and then a place on it. */
    public static Optional<GreatProfile> aimedRing(@Nullable GreatProfile before, double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        Outline waits = before == null ? null : before.outline().filter(Outline::waits).orElse(null);
        Aim aim = aim(waits == null ? plane(lookX, lookZ) : before.alongX, LOWEST_CORNER, x, y, z, lookX, lookY, lookZ, far);
        if (aim == null || Math.abs(aim.across) > MAX_RADIUS + SLACK || aim.up > MAX_TALL + SLACK) {
            return Optional.empty();
        }
        if (waits == null) {
            return Optional.of(free(aim.alongX, Outline.ring((int) Math.clamp(Math.round(Math.abs(aim.across)), 2, MAX_RADIUS - 1), (int) Math.clamp(Math.round(aim.up) + 1, 2, MAX_TALL), 1, true)));
        }
        int across = waits.corners().getFirst().across();
        int up = waits.corners().getFirst().up() + 1;
        // It leaves a block free around the axis.
        int most = Math.min(Math.min(across - 1, MAX_RADIUS - across), Math.min(up - 1, MAX_TALL + 1 - up));
        int size = (int) Math.clamp(Math.round(Math.hypot(Math.abs(aim.across) - across, aim.up + 1.0D - up)), 1, most);
        return Optional.of(free(aim.alongX, Outline.ring(across, up, size, false)));
    }

    /**
     * The same for a set square, which says where the outline is after one turn: at that place, with its middle. The same place
     * again is one more turn.
     *
     * @param twists true to turn it by one more eighth around its own middle instead
     */
    public static Optional<GreatProfile> aimedMotion(GreatProfile before, boolean twists, double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        Outline lines = before.lines().filter(any -> before.closes()).orElse(null);
        Aim aim = lines == null ? null : aim(before.alongX, LOWEST_CORNER, x, y, z, lookX, lookY, lookZ, far);
        if (aim == null) {
            return Optional.empty();
        }
        double[] pivot = lines.pivot();
        int away = (int) Math.round(Math.abs(aim.across) - pivot[0]);
        int up = (int) Math.round(aim.up + 1.0D - pivot[1]);
        if (!twists && (Math.abs(away) > Motion.MOST_STEP || Math.abs(up) > Motion.MOST_STEP)) {
            return Optional.empty();
        }
        return Optional.of(before.moving(twists ? before.motion.twisted() : before.motion.to(away, up)));
    }

    /** False for a motion that takes some of the outline through the axis. */
    public boolean passes() {
        return swept().map(Swept::fits).orElse(true);
    }

    /** A rectangle that a ruler can still go on with stays a rectangle. */
    private static GreatProfile of(boolean alongX, Outline outline) {
        Outline.Corner last = outline.corners().getLast();
        return outline.corners().size() == 3 && last.up() > MIN_SIDE && last.across() >= MIN_SIDE && outline.equals(Outline.box(last.across(), last.up() - 1))
                ? box(alongX, last.across(), last.up() - 1) : free(alongX, outline);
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

    private static boolean plane(double lookX, double lookZ) {
        return Math.abs(lookZ) >= Math.abs(lookX);
    }

    private static Aim aim(double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        return aim(plane(lookX, lookZ), LOWEST_AIM, x, y, z, lookX, lookY, lookZ, far);
    }

    private static Aim aim(boolean alongX, double lowest, double x, double y, double z, double lookX, double lookY, double lookZ, double far) {
        double toward = alongX ? lookZ : lookX;
        double share = -(alongX ? z : x) / toward;
        if (toward == 0.0D || share <= 0.0D || share * Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ) > far) {
            return null;
        }
        double across = alongX ? x + lookX * share : z + lookZ * share;
        double up = y + lookY * share - 1.0D;
        return up < lowest ? null : new Aim(alongX, across, up);
    }
}
