package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What can be measured along a {@link Curve}. Many places of it are kept to find the right part at once, and then the rule of
 * the curve gives the exact answer there. A share is a part of its length, from 0 to 1.
 */
public final class CurveTrace {
    /** Rounds of halving, down to the limit of the numbers. */
    private static final int ROUNDS = 45;
    /** Blocks that somebody may be beside the curve and still be on that piece of it, and the slowest step that says a direction. */
    private static final double ASTRAY = 1.0D;
    private static final double STANDS = 0.01D;
    private static final double TURN = Math.PI * 2.0D;
    /** How many curves, and how many pairs of strokes, are remembered. */
    private static final int KNOWN = 256;
    private static final int KNOWN_PAIRS = 2048;
    private static final Map<Curve, CurveTrace> TRACES = latest(KNOWN);
    private static final Map<Pair, List<Spot>> CROSSINGS = latest(KNOWN_PAIRS);

    private record Pair(Curve curve, Stroke other) {
    }

    private final Curve curve;
    /** In how many pieces it was looked at. */
    private final int parts;
    private final Spot[] spots;
    /** Blocks along it up to each of the places. */
    private final double[] lengths;
    private final double widest;
    private final double extent;
    /** The angle from the Anchor to each of the places, which goes on past a full turn, or {@code null} when it is not a reach. */
    private final double[] angles;
    private final double nearest;
    private final double farthest;

    private CurveTrace(Curve curve) {
        this.curve = curve;
        this.parts = curve.parts();
        this.spots = new Spot[parts + 1];
        this.lengths = new double[parts + 1];
        double widest = 0.0D;
        double extent = 0.0D;
        double nearest = Double.POSITIVE_INFINITY;
        double farthest = 0.0D;
        for (int i = 0; i <= parts; i++) {
            spots[i] = curve.at((double) i / parts);
            double away = spots[i].distanceTo(Spot.CENTER);
            extent = Math.max(extent, Math.max(Math.abs(spots[i].x()), Math.abs(spots[i].z())));
            nearest = Math.min(nearest, away);
            farthest = Math.max(farthest, away);
            if (i > 0) {
                double part = spots[i - 1].distanceTo(spots[i]);
                lengths[i] = lengths[i - 1] + part;
                // A part bends, so it is a little longer than it is from end to end.
                widest = Math.max(widest, part * 1.01D);
            }
        }
        this.widest = widest;
        this.extent = extent;
        this.nearest = nearest;
        this.farthest = farthest;
        this.angles = angles();
    }

    static CurveTrace of(Curve curve) {
        synchronized (TRACES) {
            return TRACES.computeIfAbsent(curve, CurveTrace::new);
        }
    }

    private static <K, V> Map<K, V> latest(int most) {
        return new LinkedHashMap<>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > most;
            }
        };
    }

    /**
     * The one rule for what can say how far: every way out from the Anchor meets the curve exactly once. All others are only
     * paths. Another rule for a curve that is met more often would go here and into {@link #reach}.
     */
    private double[] angles() {
        if (!curve.closed() || nearest < ChalkDrawing.MIN_SIZE) {
            return null;
        }
        double[] angles = new double[parts + 1];
        angles[0] = Spot.CENTER.angleTo(spots[0]);
        for (int i = 1; i <= parts; i++) {
            angles[i] = angles[i - 1] + Math.IEEEremainder(Spot.CENTER.angleTo(spots[i]) - angles[i - 1], TURN);
        }
        double way = Math.signum(angles[parts] - angles[0]);
        for (int i = 1; i <= parts; i++) {
            if ((angles[i] - angles[i - 1]) * way <= 0.0D) {
                return null;
            }
        }
        return Math.abs(Math.abs(angles[parts] - angles[0]) - TURN) < 1.0E-6D ? angles : null;
    }

    /** True when it says how far magic goes, in each direction. */
    public boolean reaches() {
        return angles != null;
    }

    /** Blocks from the Anchor to the curve in a direction, clockwise from north. Only for one that {@linkplain #reaches() reaches}. */
    public double reach(double angle) {
        boolean clockwise = angles[parts] > angles[0];
        double first = clockwise ? angles[0] : angles[parts];
        double goal = first + ((angle - first) % TURN + TURN) % TURN;
        int low = 0;
        int high = parts;
        while (high - low > 1) {
            int middle = (low + high) / 2;
            if (angles[middle] <= goal == clockwise) {
                low = middle;
            } else {
                high = middle;
            }
        }
        double from = (double) low / parts;
        double to = (double) high / parts;
        for (int i = 0; i < ROUNDS; i++) {
            double middle = (from + to) / 2.0D;
            double at = angles[low] + Math.IEEEremainder(Spot.CENTER.angleTo(curve.at(middle)) - angles[low], TURN);
            if (at <= goal == clockwise) {
                from = middle;
            } else {
                to = middle;
            }
        }
        return curve.at(from).distanceTo(Spot.CENTER);
    }

    /** Blocks from the Anchor to its nearest place. */
    public double nearest() {
        return nearest;
    }

    public double farthest() {
        return farthest;
    }

    /** Blocks from the Anchor to its farthest place along either axis. */
    public double extent() {
        return extent;
    }

    public double length() {
        return lengths[parts];
    }

    /** The place at a share of its length. A closed one goes around, and the others stop at their ends. */
    public Spot on(double share) {
        return curve.at(moment(share));
    }

    /** The moment at which it has come that far. */
    public double moment(double share) {
        double goal = (curve.closed() ? share - Math.floor(share) : Math.max(0.0D, Math.min(1.0D, share))) * length();
        int low = 0;
        int high = parts;
        while (high - low > 1) {
            int middle = (low + high) / 2;
            if (lengths[middle] <= goal) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return (low + (goal - lengths[low]) / (lengths[high] - lengths[low])) / parts;
    }

    /** The share of its length where it comes nearest to a spot. */
    public double share(Spot spot) {
        double moment = nearest(spot) * parts;
        int part = Math.min(parts - 1, (int) moment);
        double share = (lengths[part] + (lengths[part + 1] - lengths[part]) * (moment - part)) / length();
        return curve.closed() && share >= 1.0D ? 0.0D : share;
    }

    /**
     * The same for somebody who moves. Where the curve crosses itself two places are as near, and the one that goes on ahead counts.
     *
     * @param going any length, and nothing for somebody who stands
     * @param way   less than 0 when the curve is followed against its own direction
     */
    public double share(Spot spot, Spot going, double way) {
        double speed = going.distanceTo(Spot.CENTER);
        if (reaches() || !curve.closed() || speed < STANDS) {
            return share(spot);
        }
        double least = distanceTo(spot);
        int best = -1;
        double lowest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < parts; i++) {
            double away = spots[i].distanceTo(spot);
            if (away > least + ASTRAY) {
                continue;
            }
            Spot next = spots[i + 1];
            double ahead = ((next.x() - spots[i].x()) * going.x() + (next.z() - spots[i].z()) * going.z()) * Math.signum(way) / (Math.max(1.0E-9D, next.distanceTo(spots[i])) * speed);
            double cost = away + ASTRAY * (1.0D - ahead);
            if (cost < lowest) {
                lowest = cost;
                best = i;
            }
        }
        // From there down to the nearest place of the same piece.
        for (int step : new int[]{1, -1}) {
            for (int i = 0; i < parts && spots[Math.floorMod(best + step, parts)].distanceTo(spot) < spots[best].distanceTo(spot); i++) {
                best = Math.floorMod(best + step, parts);
            }
        }
        return lengths[best] / length();
    }

    /** The moment at which it is nearest to a spot. */
    private double nearest(Spot spot) {
        int best = 0;
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i <= parts; ) {
            double away = spots[i].distanceTo(spot);
            if (away < least) {
                least = away;
                best = i;
            }
            // Nothing that is nearer can come sooner than this.
            i += Math.max(1, (int) ((away - least) / widest));
        }
        double from = (best - 1.0D) / parts;
        double to = (best + 1.0D) / parts;
        if (!curve.closed()) {
            from = Math.max(0.0D, from);
            to = Math.min(1.0D, to);
        }
        for (int i = 0; i < ROUNDS; i++) {
            double one = from + (to - from) / 3.0D;
            double other = to - (to - from) / 3.0D;
            if (curve.at(one).distanceTo(spot) < curve.at(other).distanceTo(spot)) {
                to = other;
            } else {
                from = one;
            }
        }
        double moment = (from + to) / 2.0D;
        return curve.at(moment).distanceTo(spot) <= least ? curve.closed() ? moment - Math.floor(moment) : moment : (double) best / parts;
    }

    public double distanceTo(Spot spot) {
        return curve.at(nearest(spot)).distanceTo(spot);
    }

    /** Places along it that are as far from each other, from end to end. */
    List<Spot> along(double step) {
        int steps = (int) Math.ceil(length() / step);
        List<Spot> places = new ArrayList<>();
        for (int i = 0; i < (curve.closed() ? steps : steps + 1); i++) {
            places.add(on((double) i / steps));
        }
        return places;
    }

    /** Where another stroke crosses or touches it. */
    List<Spot> crossings(Stroke other) {
        Pair pair = new Pair(curve, switch (other) {
            case Stroke.Line line -> new Stroke.Line(line.from(), line.to(), line.guide());
            case Stroke.Circle circle -> new Stroke.Circle(circle.center(), circle.radius(), false);
            case Stroke.Bend bend -> new Stroke.Bend(bend.curve(), false);
        });
        synchronized (CROSSINGS) {
            List<Spot> known = CROSSINGS.get(pair);
            if (known != null) {
                return known;
            }
        }
        List<Spot> found = List.copyOf(other instanceof Stroke.Bend bend ? bends(bend.curve()) : sides(other));
        synchronized (CROSSINGS) {
            CROSSINGS.put(pair, found);
        }
        return found;
    }

    /**
     * Where a straight way meets it first.
     *
     * @param part  how much of the way is gone by then
     * @param along the direction of the curve there
     */
    record Met(double part, double along) {
    }

    /** Nothing of this is remembered, because something that moves asks every time for another way. */
    Optional<Met> first(Spot from, Spot to) {
        double left = Math.min(from.x(), to.x());
        double right = Math.max(from.x(), to.x());
        double high = Math.min(from.z(), to.z());
        double low = Math.max(from.z(), to.z());
        Met first = null;
        for (int i = 0; i < parts; i++) {
            Spot a = spots[i];
            Spot b = spots[i + 1];
            if (Math.max(a.x(), b.x()) < left || Math.min(a.x(), b.x()) > right || Math.max(a.z(), b.z()) < high || Math.min(a.z(), b.z()) > low) {
                continue;
            }
            double part = Rebound.crossing(from, to, a, b).orElse(2.0D);
            if (part <= 1.0D && (first == null || part < first.part)) {
                // Between the directions at both ends of the part, by where it is met.
                double share = (i + a.distanceTo(from.toward(to, part)) / a.distanceTo(b)) / parts;
                double near = 0.5D / parts;
                double start = curve.closed() ? share - near : Math.max(0.0D, share - near);
                double end = curve.closed() ? share + near : Math.min(1.0D, share + near);
                first = new Met(part, curve.at(start).angleTo(curve.at(end)));
            }
        }
        return Optional.ofNullable(first);
    }

    /** Less than 0 on one side of a stroke, and more on the other. */
    private static double side(Stroke stroke, Spot spot) {
        return switch (stroke) {
            case Stroke.Circle circle -> spot.distanceTo(circle.center()) - circle.radius();
            case Stroke.Line line -> ((line.to().x() - line.from().x()) * (spot.z() - line.from().z())
                    - (line.to().z() - line.from().z()) * (spot.x() - line.from().x())) / line.length();
            case Stroke.Bend bend -> throw new IllegalArgumentException("A curve may have no sides");
        };
    }

    private List<Spot> sides(Stroke other) {
        List<Spot> found = new ArrayList<>();
        double[] sides = new double[parts + 1];
        for (int i = 0; i <= parts; i++) {
            sides[i] = side(other, spots[i]);
        }
        double none = Spot.SAME * 1.0E-3D;
        for (int i = 0; i <= parts; i++) {
            double here = sides[i];
            // A closed one has the same place at both ends.
            double before = i > 0 ? sides[i - 1] : curve.closed() ? sides[parts - 1] : Double.POSITIVE_INFINITY;
            double after = i < parts ? sides[i + 1] : curve.closed() ? sides[1] : Double.POSITIVE_INFINITY;
            if (Math.abs(here) < none) {
                add(found, other, spots[i]);
            } else if (i < parts && Math.abs(after) >= none && here * after < 0.0D) {
                double from = (double) i / parts;
                double to = (i + 1.0D) / parts;
                for (int round = 0; round < ROUNDS; round++) {
                    double middle = (from + to) / 2.0D;
                    if (side(other, curve.at(middle)) < 0.0D == here < 0.0D) {
                        from = middle;
                    } else {
                        to = middle;
                    }
                }
                add(found, other, curve.at(from));
            } else if (Math.abs(here) <= widest && Math.abs(here) <= Math.abs(before) && Math.abs(here) <= Math.abs(after) && before * here > 0.0D && here * after > 0.0D
                    && Double.isFinite(before) && Double.isFinite(after)) {
                // It may only touch here, without going to the other side, or cross twice within one part.
                double from = (i - 1.0D) / parts;
                double to = (i + 1.0D) / parts;
                double sign = Math.signum(here);
                for (int round = 0; round < ROUNDS; round++) {
                    double one = from + (to - from) / 3.0D;
                    double two = to - (to - from) / 3.0D;
                    if (side(other, curve.at(one)) * sign < side(other, curve.at(two)) * sign) {
                        to = two;
                    } else {
                        from = one;
                    }
                }
                Spot touch = curve.at((from + to) / 2.0D);
                if (Math.abs(side(other, touch)) < Spot.SAME) {
                    add(found, other, touch);
                }
            }
        }
        return found;
    }

    private static void add(List<Spot> found, Stroke other, Spot spot) {
        if ((!(other instanceof Stroke.Line line) || line.holds(line.share(spot))) && found.stream().noneMatch(spot::same)) {
            found.add(spot);
        }
    }

    /** The parts that cross, and from there the exact place by the method of Newton. */
    private List<Spot> bends(Curve other) {
        List<Spot> found = new ArrayList<>();
        if (curve.same(other)) {
            return found;
        }
        CurveTrace trace = other.trace();
        for (int i = 0; i < parts; i++) {
            Spot a = spots[i];
            Spot b = spots[i + 1];
            for (int j = 0; j < trace.parts; j++) {
                Spot c = trace.spots[j];
                Spot d = trace.spots[j + 1];
                if (Math.max(a.x(), b.x()) < Math.min(c.x(), d.x()) || Math.max(c.x(), d.x()) < Math.min(a.x(), b.x())
                        || Math.max(a.z(), b.z()) < Math.min(c.z(), d.z()) || Math.max(c.z(), d.z()) < Math.min(a.z(), b.z())) {
                    continue;
                }
                for (Spot near : Stroke.crossings(new Stroke.Line(a, b, false), new Stroke.Line(c, d, false))) {
                    Spot exact = meeting(other, (i + 0.5D) / parts, (j + 0.5D) / trace.parts);
                    if (exact.distanceTo(near) < Math.max(widest, trace.widest) && found.stream().noneMatch(exact::same)) {
                        found.add(exact);
                    }
                }
            }
        }
        return found;
    }

    private Spot meeting(Curve other, double here, double there) {
        double tiny = 1.0E-6D;
        for (int round = 0; round < 12; round++) {
            Spot one = curve.at(here);
            Spot two = other.at(there);
            Spot oneOn = curve.at(here + tiny);
            Spot twoOn = other.at(there + tiny);
            double ax = (oneOn.x() - one.x()) / tiny;
            double az = (oneOn.z() - one.z()) / tiny;
            double bx = (twoOn.x() - two.x()) / tiny;
            double bz = (twoOn.z() - two.z()) / tiny;
            double x = two.x() - one.x();
            double z = two.z() - one.z();
            double area = bx * az - ax * bz;
            if (Math.abs(area) < 1.0E-12D) {
                break;
            }
            here += (bx * z - x * bz) / area;
            there += (ax * z - az * x) / area;
        }
        return curve.at(here);
    }
}
