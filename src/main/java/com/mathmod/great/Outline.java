package com.mathmod.great;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One side of an outline that a player puts together from straight lines and arcs. It starts on the axis over an Anchor, goes from
 * corner to corner, and comes back to the axis higher up. The other side is the same one in a mirror. While it is open, a level line
 * closes it, so it is a whole outline after every corner.
 *
 * <p>One that starts beside the axis never comes to it. It closes with a straight line to where it started, and makes a ring.
 */
public final class Outline {
    public static final int MOST_CORNERS = 9;
    /** The highest block over the Anchor. */
    public static final int HIGHEST = GreatProfile.MAX_TALL + 1;
    /** Pieces of a side for each block of it. */
    private static final double PIECES = 2.0D;
    /** The way out of a sharp corner is at most this much longer than out of a side. */
    private static final double SHARPEST = 2.0D;
    /** An arc may leave the blocks of its corners by this much. */
    private static final double PAST = 0.5D;
    private static final double SAME = 1.0E-6D;

    /**
     * @param across blocks from the axis
     * @param up     blocks over the Anchor
     * @param bend   half blocks from the middle of a straight side to the middle of the side that ends here. More than 0 bends it out
     */
    public record Corner(int across, int up, int bend) {
    }

    private final List<Corner> corners;
    private final boolean open;
    /** True when it comes back to where it started, and not to the axis. */
    private final boolean loop;
    /** -1 for a loop that goes around the other way, whose way out is on its other side. */
    private final double way;
    /** Along the whole side, about half a block from one to the next. */
    private final List<double[]> points = new ArrayList<>();
    /** For each corner after the first one, how many points come before it. */
    private final List<Integer> ends = new ArrayList<>();

    /** @param open true while the last side is only the level line that closes it */
    public Outline(List<Corner> corners, boolean open) {
        this.corners = List.copyOf(corners);
        this.open = open;
        List<Corner> all = whole();
        points.add(new double[]{all.getFirst().across(), all.getFirst().up()});
        for (int i = 1; i < all.size(); i++) {
            side(all.get(i - 1), all.get(i));
            ends.add(points.size() - 1);
        }
        loop = corners.getFirst().across() > 0 || all.size() > 2 && !open && at(all.getFirst(), all.getLast().across(), all.getLast().up());
        way = loop && turned() < 0.0D ? -1.0D : 1.0D;
    }

    private static boolean at(Corner corner, int across, int up) {
        return corner.across() == across && corner.up() == up;
    }

    /** A circle beside the axis. @param open while only its middle is known */
    public static Outline ring(int across, int up, int radius, boolean open) {
        return new Outline(List.of(new Corner(across, up - radius, 0), new Corner(across, up + radius, 2 * radius), new Corner(across, up - radius, 2 * radius)), open);
    }

    /** Half of a circle around the axis. */
    static Outline ball(int radius) {
        return new Outline(List.of(new Corner(0, 1, 0), new Corner(0, 1 + 2 * radius, 2 * radius)), false);
    }

    /** The first corner of one that stays beside the axis. */
    static Outline beside(int across, int up) {
        return new Outline(List.of(new Corner(across, up, 0)), true);
    }

    /** The same with the axis as one more side. */
    Outline closed() {
        List<Corner> all = whole();
        if (!loop) {
            all.add(new Corner(all.getFirst().across(), all.getFirst().up(), 0));
        }
        return loop ? this : new Outline(all, false);
    }

    public boolean loop() {
        return loop;
    }

    /** True for a circle beside the axis that still has to get its size. */
    public boolean waits() {
        return open && corners.size() > 2 && corners.getFirst().across() > 0 && at(corners.getFirst(), corners.getLast().across(), corners.getLast().up());
    }

    /** What it turns around when it twists, as across and up. */
    double[] pivot() {
        double nearest = points.stream().mapToDouble(point -> point[0]).min().orElseThrow();
        return new double[]{loop && corners.getFirst().across() > 0 ? (nearest + widest()) / 2.0D : 0.0D, (lowest() + highest()) / 2.0D};
    }

    /** From the axis along the floor to under a place, and up to it. A place on the axis is where the outline starts. */
    public static Outline first(int across, int up) {
        if (across == 0) {
            return new Outline(List.of(new Corner(0, up, 0)), true);
        }
        List<Corner> corners = new ArrayList<>(List.of(new Corner(0, 1, 0), new Corner(across, 1, 0)));
        if (up > 1) {
            corners.add(new Corner(across, up, 0));
        }
        return new Outline(corners, true);
    }

    static Outline box(int side, int tall) {
        return first(side, tall + 1);
    }

    /** With one more corner, or without the last one when that is the same. */
    public Optional<Outline> with(int across, int up) {
        Corner last = corners.getLast();
        List<Corner> next = new ArrayList<>(corners);
        if (last.across() == across && last.up() == up) {
            next.removeLast();
            return next.isEmpty() ? Optional.empty() : Optional.of(new Outline(next, true));
        }
        boolean beside = corners.getFirst().across() > 0;
        next.add(new Corner(beside ? Math.max(1, across) : across, up, 0));
        return Optional.of(new Outline(next, beside ? !(corners.size() > 2 && at(corners.getFirst(), across, up)) : across > 0)).filter(Outline::fits);
    }

    /** The side nearest to a place becomes the arc through it. */
    Optional<Outline> bent(double across, double up) {
        List<Corner> all = whole();
        int nearest = -1;
        double least = Double.MAX_VALUE;
        for (int i = 1; i < all.size(); i++) {
            double[] from = {all.get(i - 1).across(), all.get(i - 1).up()};
            double[] to = {all.get(i).across(), all.get(i).up()};
            double[] near = nearest(from, to, across, up);
            double far = Math.hypot(near[0] - across, near[1] - up);
            if (far < least) {
                least = far;
                nearest = i;
            }
        }
        if (nearest < 0) {
            return Optional.empty();
        }
        Corner from = all.get(nearest - 1);
        Corner to = all.get(nearest);
        double half = Math.hypot(to.across() - from.across(), to.up() - from.up()) / 2.0D;
        double x = (to.across() - from.across()) / (2.0D * half);
        double y = (to.up() - from.up()) / (2.0D * half);
        double toX = across - (from.across() + to.across()) / 2.0D;
        double toY = up - (from.up() + to.up()) / 2.0D;
        double along = toX * x + toY * y;
        double out = toX * y - toY * x;
        double rise = 0.0D;
        if (Math.abs(out) > SAME) {
            double middle = (along * along + out * out - half * half) / (2.0D * out);
            rise = Math.clamp(middle + Math.signum(out) * Math.hypot(half, middle), -half, half);
        }
        int bend = (int) (rise * 2.0D < 0.0D ? Math.ceil(rise * 2.0D - 0.5D) : Math.floor(rise * 2.0D + 0.5D));
        if (Math.abs(bend) > 2.0D * half) {
            bend -= Integer.signum(bend);
        }
        all.set(nearest, new Corner(to.across(), to.up(), bend));
        return Optional.of(new Outline(all, false)).filter(Outline::fits);
    }

    private List<Corner> whole() {
        List<Corner> all = new ArrayList<>(corners);
        Corner first = corners.getFirst();
        Corner last = corners.getLast();
        if (open && first.across() > 0 && corners.size() > 2 && !at(first, last.across(), last.up())) {
            all.add(new Corner(first.across(), first.up(), 0));
        } else if (open && first.across() == 0 && last.across() > 0) {
            all.add(new Corner(0, last.up(), 0));
        }
        return all;
    }

    private void side(Corner from, Corner to) {
        double chord = Math.hypot(to.across() - from.across(), to.up() - from.up());
        if (chord == 0.0D) {
            return;
        }
        double rise = to.bend() / 2.0D;
        double x = (to.across() - from.across()) / chord;
        double y = (to.up() - from.up()) / chord;
        // Of a circle through both ends and the middle of the arc.
        double radius = rise == 0.0D ? 0.0D : (chord * chord / 4.0D + rise * rise) / (2.0D * Math.abs(rise));
        double wide = rise == 0.0D ? 0.0D : 2.0D * Math.asin(Math.min(1.0D, chord / 2.0D / radius));
        int pieces = Math.max(1, (int) Math.ceil(PIECES * (rise == 0.0D ? chord : radius * wide) - SAME));
        for (int i = 1; i < pieces; i++) {
            double share = (double) i / pieces;
            double along = chord * share;
            double out = 0.0D;
            if (rise != 0.0D) {
                double angle = wide * (share - 0.5D);
                along = chord / 2.0D + Math.sin(angle) * radius;
                out = Math.signum(rise) * (Math.cos(angle) * radius - radius + Math.abs(rise));
            }
            points.add(new double[]{from.across() + x * along + y * out, from.up() + y * along - x * out});
        }
        points.add(new double[]{to.across(), to.up()});
    }

    public List<Corner> corners() {
        return corners;
    }

    /** True while another corner can follow. */
    public boolean open() {
        return open;
    }

    /** False for one that leaves its place over the Anchor or has too many corners. */
    public boolean fits() {
        if (corners.isEmpty() || corners.size() > MOST_CORNERS || !open && corners.getLast().across() != corners.getFirst().across()) {
            return false;
        }
        for (int i = 0; i < corners.size(); i++) {
            Corner corner = corners.get(i);
            // Between its ends an outline is beside the axis and never on it.
            if (corner.across() < 0 || corner.across() > GreatProfile.MAX_RADIUS || corner.up() < 1 || corner.up() > HIGHEST
                    || corner.across() == 0 && i > 0 && (open || i < corners.size() - 1 || corners.getFirst().across() > 0)) {
                return false;
            }
        }
        for (int i = 1; i < points.size() - 1; i++) {
            double[] point = points.get(i);
            if (point[0] < SAME || point[0] > GreatProfile.MAX_RADIUS + PAST || point[1] < 1.0D - PAST || point[1] > HIGHEST + PAST) {
                return false;
            }
        }
        return true;
    }

    private boolean crosses() {
        for (int i = 0; i + 1 < points.size(); i++) {
            for (int j = i + 2; j + 1 < points.size(); j++) {
                // Both ends of a loop are the same place.
                if (!(loop && i == 0 && j + 2 == points.size()) && meet(points.get(i), points.get(i + 1), points.get(j), points.get(j + 1))) {
                    return true;
                }
            }
            // The next piece must not go back along this one.
            if (i + 2 < points.size() && side(points.get(i), points.get(i + 1), points.get(i + 2)) == 0
                    && (points.get(i + 1)[0] - points.get(i)[0]) * (points.get(i + 2)[0] - points.get(i + 1)[0])
                    + (points.get(i + 1)[1] - points.get(i)[1]) * (points.get(i + 2)[1] - points.get(i + 1)[1]) < 0.0D) {
                return true;
            }
        }
        return false;
    }

    private static boolean meet(double[] a, double[] b, double[] c, double[] d) {
        return side(a, b, c) * side(a, b, d) <= 0 && side(c, d, a) * side(c, d, b) <= 0
                && Math.max(a[0], b[0]) >= Math.min(c[0], d[0]) - SAME && Math.max(c[0], d[0]) >= Math.min(a[0], b[0]) - SAME
                && Math.max(a[1], b[1]) >= Math.min(c[1], d[1]) - SAME && Math.max(c[1], d[1]) >= Math.min(a[1], b[1]) - SAME;
    }

    private static int side(double[] from, double[] to, double[] point) {
        double turn = (to[0] - from[0]) * (point[1] - from[1]) - (to[1] - from[1]) * (point[0] - from[0]);
        return Math.abs(turn) < SAME ? 0 : turn > 0.0D ? 1 : -1;
    }

    // ---- what it measures

    /** False while it closes nothing in, as a first corner on the floor, or crosses itself. Such a guide only waits for its next corner. */
    public boolean closes() {
        return volume() >= 1.0D && !crosses();
    }

    public double length() {
        double length = 0.0D;
        for (int i = 1; i < points.size(); i++) {
            length += Math.hypot(points.get(i)[0] - points.get(i - 1)[0], points.get(i)[1] - points.get(i - 1)[1]);
        }
        return length;
    }

    /** Of the solid that it makes around the axis: the sum of its slices, each one a cone without its tip. */
    public double volume() {
        return loop ? Math.abs(turned()) : turned();
    }

    /** More than 0 when it goes around against the clock, seen with the axis to the left. */
    private double turned() {
        double volume = 0.0D;
        for (int i = 1; i < points.size(); i++) {
            double one = points.get(i - 1)[0];
            double other = points.get(i)[0];
            volume += Math.PI / 3.0D * (one * one + one * other + other * other) * (points.get(i)[1] - points.get(i - 1)[1]);
        }
        return volume;
    }

    public double surface() {
        double surface = 0.0D;
        for (int i = 1; i < points.size(); i++) {
            double[] one = points.get(i - 1);
            double[] other = points.get(i);
            surface += Math.PI * (one[0] + other[0]) * Math.hypot(other[0] - one[0], other[1] - one[1]);
        }
        return surface;
    }

    /** Of the outline itself, without turning. */
    double area() {
        double area = 0.0D;
        for (int i = 0; i < points.size(); i++) {
            double[] one = points.get(i);
            double[] other = points.get((i + 1) % points.size());
            area += (one[0] * other[1] - other[0] * one[1]) / 2.0D;
        }
        return Math.abs(area);
    }

    public double widest() {
        return points.stream().mapToDouble(point -> point[0]).max().orElseThrow();
    }

    public double lowest() {
        return points.stream().mapToDouble(point -> point[1]).min().orElseThrow();
    }

    public double highest() {
        return points.stream().mapToDouble(point -> point[1]).max().orElseThrow();
    }

    /** The height at which it is widest, or the middle of a side that is as wide all along. The solid grows from there. */
    public double middle() {
        double widest = widest() - SAME;
        return (points.stream().filter(point -> point[0] >= widest).mapToDouble(point -> point[1]).min().orElseThrow()
                + points.stream().filter(point -> point[0] >= widest).mapToDouble(point -> point[1]).max().orElseThrow()) / 2.0D;
    }

    /** Blocks from its middle to the farthest place of it. */
    public double extent() {
        double middle = middle();
        return points.stream().mapToDouble(point -> Math.hypot(point[0], point[1] - middle)).max().orElseThrow();
    }

    /** Blocks from the axis to the outer side at a height, or a negative number past its top and bottom. */
    public double width(double up) {
        double width = -1.0D;
        for (int i = 1; i < points.size(); i++) {
            double[] one = points.get(i - 1);
            double[] other = points.get(i);
            if (up < Math.min(one[1], other[1]) - SAME || up > Math.max(one[1], other[1]) + SAME) {
                continue;
            }
            double share = one[1] == other[1] ? one[0] > other[0] ? 0.0D : 1.0D : Math.clamp((up - one[1]) / (other[1] - one[1]), 0.0D, 1.0D);
            width = Math.max(width, one[0] + (other[0] - one[0]) * share);
        }
        return width;
    }

    // ---- a place beside it

    /** @param across from the axis, as for all that follow. Less than 0 is past it, where only what goes along a motion looks */
    public boolean holds(double across, double up) {
        if (across < 0.0D && !loop) {
            return false;
        }
        boolean inside = false;
        // The axis itself is never crossed on the way out, away from it.
        for (int i = 1; i < points.size(); i++) {
            double[] one = points.get(i - 1);
            double[] other = points.get(i);
            if (one[1] > up != other[1] > up && across < one[0] + (up - one[1]) / (other[1] - one[1]) * (other[0] - one[0])) {
                inside = !inside;
            }
        }
        return inside;
    }

    /** Blocks from a place to it, less than 0 inside. */
    public double away(double across, double up) {
        double[] near = near(across, up);
        double away = Math.hypot(near[0] - across, near[1] - up);
        return holds(across, up) ? -away : away;
    }

    /** The way that leaves it the fastest from a place, one block long. @param across from the axis, never less than 0 */
    public double[] outward(double across, double up) {
        double[] near = near(across, up);
        double x = across - near[0];
        double y = up - near[1];
        double far = Math.hypot(x, y);
        if (far < SAME) {
            return new double[]{near[2], near[3]};
        }
        double way = holds(across, up) ? -1.0D : 1.0D;
        return new double[]{way * x / far, way * y / far};
    }

    /** The nearest place of it, and the way out there. */
    private double[] near(double across, double up) {
        double[] nearest = {points.getFirst()[0], points.getFirst()[1], 0.0D, 1.0D};
        double least = Double.MAX_VALUE;
        for (int i = 1; i < points.size(); i++) {
            double[] one = points.get(i - 1);
            double[] other = points.get(i);
            double[] place = nearest(one, other, across, up);
            double far = Math.hypot(place[0] - across, place[1] - up);
            if (far < least) {
                least = far;
                double[] out = out(i - 1);
                nearest = new double[]{place[0], place[1], out[0], out[1]};
            }
        }
        return nearest;
    }

    private static double[] nearest(double[] from, double[] to, double across, double up) {
        double x = to[0] - from[0];
        double y = to[1] - from[1];
        double length = x * x + y * y;
        double share = length == 0.0D ? 0.0D : Math.clamp(((across - from[0]) * x + (up - from[1]) * y) / length, 0.0D, 1.0D);
        return new double[]{from[0] + x * share, from[1] + y * share};
    }

    // ---- the way along it

    /** Pieces from its lowest end to its highest one. */
    public int pieces() {
        return points.size() - 1;
    }

    /** The way out of a piece. */
    double[] out(int piece) {
        double[] one = points.get(piece);
        double[] other = points.get(piece + 1);
        double length = Math.hypot(other[0] - one[0], other[1] - one[1]);
        return new double[]{way * (other[1] - one[1]) / length, way * (one[0] - other[0]) / length};
    }

    /** The place of a cut between two pieces. @param out blocks that the place is outside of the outline */
    public double[] at(int cut, double out) {
        double[] point = points.get(cut);
        // On the axis the next piece is the one in the mirror.
        double[] before = cut > 0 ? out(cut - 1) : loop ? out(pieces() - 1) : out(0);
        double[] after = cut < pieces() ? out(cut) : loop ? out(0) : out(cut - 1);
        boolean mirror = !loop && (cut == 0 || cut == pieces());
        double x = mirror ? 0.0D : before[0] + after[0];
        double y = before[1] + after[1];
        double both = 1.0D + (mirror ? before[1] * before[1] - before[0] * before[0] : before[0] * after[0] + before[1] * after[1]);
        double size = Math.hypot(x, y);
        if (size < SAME) {
            return new double[]{point[0] + before[0] * out, point[1] + before[1] * out};
        }
        double way = Math.min(SHARPEST, size / Math.max(SAME, both)) / size;
        return new double[]{point[0] + x * way * out, point[1] + y * way * out};
    }

    /** A place for a share of the way. Every side has the same part of it, so that corners are never cut off. */
    public double[] along(double share) {
        double way = Math.clamp(share, 0.0D, 1.0D) * ends.size();
        int side = Math.min(ends.size() - 1, (int) way);
        int from = side == 0 ? 0 : ends.get(side - 1);
        double cut = from + (way - side) * (ends.get(side) - from);
        int before = Math.min(pieces() - 1, (int) cut);
        double[] one = points.get(before);
        double[] other = points.get(before + 1);
        return new double[]{one[0] + (other[0] - one[0]) * (cut - before), one[1] + (other[1] - one[1]) * (cut - before)};
    }

    public int sides() {
        return ends.size();
    }

    /** The blocks that it goes through, from its lowest end. Two that only meet at a corner of another one need no third. */
    public List<GreatProfile.Cell> cells() {
        List<GreatProfile.Cell> cells = new ArrayList<>();
        int fine = 10;
        for (int i = 0; i <= pieces() * fine; i++) {
            double[] one = points.get(Math.min(i / fine, Math.max(0, pieces() - 1)));
            double[] other = points.get(Math.min(i / fine + 1, pieces()));
            double share = i == pieces() * fine ? 1.0D : i % fine / (double) fine;
            GreatProfile.Cell cell = new GreatProfile.Cell((int) Math.floor(one[0] + (other[0] - one[0]) * share + 0.5D), (int) Math.floor(one[1] + (other[1] - one[1]) * share + 0.5D));
            if (cells.isEmpty() || !cells.getLast().equals(cell)) {
                cells.add(cell);
            }
        }
        for (int i = cells.size() - 2; i > 0; i--) {
            GreatProfile.Cell cell = cells.get(i);
            if (touch(cells.get(i - 1), cells.get(i + 1)) && corners.stream().noneMatch(corner -> corner.across() == cell.across() && corner.up() == cell.up())) {
                cells.remove(i);
            }
        }
        return cells.stream().distinct().toList();
    }

    private static boolean touch(GreatProfile.Cell one, GreatProfile.Cell other) {
        return Math.abs(one.across() - other.across()) <= 1 && Math.abs(one.up() - other.up()) <= 1;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Outline outline && outline.open == open && outline.corners.equals(corners);
    }

    @Override
    public int hashCode() {
        return corners.hashCode() * 2 + (open ? 1 : 0);
    }

    @Override
    public String toString() {
        return corners + (open ? " open" : "");
    }
}
