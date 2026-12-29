package com.mathmod.great;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The solid that an outline leaves behind while it goes along a {@link Motion}, in the size of the drawing. To know whether a place
 * is inside, the motion is taken back, once for each turn, and the outline answers for the place that is left.
 */
public final class Swept {
    /** Looks at a whole turn for its size, and for its surface. */
    private static final int LOOKS = 8;
    private static final int PIECES = 24;
    private static final double AROUND = Math.PI * 2.0D;
    private static final double SAME = 1.0E-6D;
    /** Blocks outside of a piece at which another turn is looked for. */
    private static final double BESIDE = 0.05D;
    /** Side of the squares that an end is measured with. */
    private static final double END = 0.25D;
    private static final int KEPT = 64;
    private static final Map<Key, Swept> KNOWN = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Swept> eldest) {
            return size() > KEPT;
        }
    });

    private record Key(Outline outline, Motion motion) {
    }

    private final Outline outline;
    private final Motion motion;
    private final double[] pivot;
    private final double nearest;
    private final double widest;
    private final double lowest;
    private final double highest;
    private final double extent;
    private final Map<List<Double>, Double> surfaces = Collections.synchronizedMap(new LinkedHashMap<>());

    private Swept(Outline drawn, Motion motion) {
        // Beside the axis its inner side is a side like all others.
        this.outline = motion.away() != 0 || motion.twist() != 0 ? drawn.closed() : drawn;
        this.motion = motion;
        this.pivot = drawn.pivot();
        double near = Double.MAX_VALUE;
        double wide = 0.0D;
        double low = Double.MAX_VALUE;
        double high = -Double.MAX_VALUE;
        double far = 0.0D;
        for (int look = 0; look <= motion.turns() * LOOKS; look++) {
            for (int cut = 0; cut <= outline.pieces(); cut++) {
                double[] place = moved(outline.at(cut, 0.0D), (double) look / LOOKS);
                near = Math.min(near, place[0]);
                wide = Math.max(wide, place[0]);
                low = Math.min(low, place[1]);
                high = Math.max(high, place[1]);
                far = Math.max(far, Math.hypot(place[0], place[1] - drawn.middle()));
            }
        }
        nearest = near;
        widest = wide;
        lowest = low;
        highest = high;
        extent = far;
    }

    static Swept of(Outline outline, Motion motion) {
        return KNOWN.computeIfAbsent(new Key(outline, motion), key -> new Swept(outline, motion));
    }

    /** False when some of it would go through the axis. */
    boolean fits() {
        return nearest > -SAME;
    }

    public Outline outline() {
        return outline;
    }

    /** The place that shows the way of the whole outline: its middle, or its outer side when the middle is on the axis. */
    public double[] farthest() {
        return pivot[0] > 0.0D ? pivot.clone() : new double[]{outline.widest(), outline.middle()};
    }

    double widest() {
        return widest;
    }

    /** Blocks from the middle that it grows from to its farthest place. */
    double extent() {
        return extent;
    }

    /** Where a place of the outline is after so many turns, as across and up. */
    public double[] moved(double[] place, double turned) {
        return turned(place[0] - pivot[0], place[1] - pivot[1], motion.twist(turned), pivot[0] + motion.away(turned), pivot[1] + motion.up(turned));
    }

    private double[] back(double across, double up, double turned) {
        return turned(across - pivot[0] - motion.away(turned), up - pivot[1] - motion.up(turned), -motion.twist(turned), pivot[0], pivot[1]);
    }

    private static double[] turned(double x, double y, double angle, double toX, double toY) {
        if (angle == 0.0D) {
            return new double[]{x + toX, y + toY};
        }
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new double[]{x * cos - y * sin + toX, x * sin + y * cos + toY};
    }

    /**
     * Blocks from a place to the solid, less than 0 inside.
     *
     * @param from   the axis, in blocks
     * @param around the axis, in radians, as for the starts of its arms
     */
    double away(double from, double around, double up, List<Double> starts) {
        double least = Double.MAX_VALUE;
        for (double start : starts) {
            double share = (around - start) / AROUND;
            share -= Math.floor(share);
            for (int turn = -1; turn <= motion.turns(); turn++) {
                double turned = share + turn;
                double near = Math.clamp(turned, 0.0D, motion.turns());
                double past = Math.abs(turned - near) * AROUND * from;
                if (past >= least) {
                    continue;
                }
                double[] place = back(from, up, near);
                double way = AROUND * from;
                // Along a slope the shell is nearer than the outline beside it.
                double away = outline.away(place[0], place[1]) * way / Math.max(SAME, Math.sqrt(way * way + motion.away() * motion.away() + motion.up() * motion.up()));
                double end = Math.min(turned, motion.turns() - turned) * way;
                least = Math.min(least, turned == near ? Math.max(away, -end) : Math.hypot(past, Math.max(0.0D, away)));
            }
        }
        return least;
    }

    /** False for a place that is too far away to touch it. */
    boolean near(double from, double up, double slack) {
        return from <= widest + slack && up >= lowest - slack && up <= highest + slack;
    }

    /** Of the whole solid, without what one turn covers of another. */
    double surface(List<Double> starts) {
        return surfaces.computeIfAbsent(starts, this::measured);
    }

    private double measured(List<Double> starts) {
        double surface = 0.0D;
        for (int arm = 0; arm < starts.size(); arm++) {
            double start = starts.get(arm);
            for (int look = 0; look < motion.turns() * PIECES; look++) {
                double from = (double) look / PIECES;
                double to = (look + 1.0D) / PIECES;
                double middle = (from + to) / 2.0D;
                for (int cut = 0; cut < outline.pieces(); cut++) {
                    double[] one = outline.at(cut, 0.0D);
                    double[] other = outline.at(cut + 1, 0.0D);
                    double area = area(on(one, from), on(other, to), on(other, from), on(one, to));
                    double[] out = outline.out(cut);
                    double[] beside = moved(new double[]{(one[0] + other[0]) / 2.0D + out[0] * BESIDE, (one[1] + other[1]) / 2.0D + out[1] * BESIDE}, middle);
                    double[] within = moved(new double[]{(one[0] + other[0]) / 2.0D - out[0] * BESIDE, (one[1] + other[1]) / 2.0D - out[1] * BESIDE}, middle);
                    double around = start + middle * AROUND;
                    if (area > SAME && away(Math.max(0.0D, beside[0]), around, beside[1], starts) > 0.0D
                            && !counted(Math.max(0.0D, within[0]), around, within[1], starts, arm, look / PIECES)) {
                        surface += area;
                    }
                }
            }
        }
        for (double start : starts) {
            surface += end(start, 0.0D, -1.0D, starts) + end(start, motion.turns(), 1.0D, starts);
        }
        return surface;
    }

    /** True when an earlier turn has its wall in the same place, and so was counted for it. */
    private boolean counted(double from, double around, double up, List<Double> starts, int arm, int turn) {
        for (int other = 0; other <= arm; other++) {
            double share = (around - starts.get(other)) / AROUND;
            share -= Math.floor(share);
            for (int before = 0; before < (other == arm ? turn : motion.turns()); before++) {
                double[] place = back(from, up, share + before);
                if (outline.holds(place[0], place[1])) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The part of one end of an arm that no turn covers. @param way 1 for its last end, and -1 for its first */
    private double end(double start, double turned, double way, List<Double> starts) {
        double surface = 0.0D;
        double right = outline.widest();
        for (double across = right - END / 2.0D; across > 0.0D; across -= END) {
            for (double up = outline.lowest() + END / 2.0D; up < outline.highest(); up += END) {
                if (outline.holds(across, up)) {
                    double[] place = moved(new double[]{across, up}, turned);
                    double around = start + turned * AROUND + way * BESIDE / Math.max(BESIDE, place[0]);
                    surface += away(Math.max(0.0D, place[0]), around, place[1], starts) > 0.0D ? END * END : 0.0D;
                }
            }
        }
        return surface;
    }

    private double[] on(double[] place, double turned) {
        double[] moved = moved(place, turned);
        return new double[]{moved[0] * Math.cos(turned * AROUND), moved[1], moved[0] * Math.sin(turned * AROUND)};
    }

    /** Of four corners, by the two lines between those that are opposite. */
    private static double area(double[] a, double[] c, double[] b, double[] d) {
        double[] one = {c[0] - a[0], c[1] - a[1], c[2] - a[2]};
        double[] other = {d[0] - b[0], d[1] - b[1], d[2] - b[2]};
        double x = one[1] * other[2] - one[2] * other[1];
        double y = one[2] * other[0] - one[0] * other[2];
        double z = one[0] * other[1] - one[1] * other[0];
        return Math.sqrt(x * x + y * y + z * z) / 2.0D;
    }
}
