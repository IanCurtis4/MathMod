package com.mathmod.drawing;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * A straight line between two places of a path, which gives the direction from one to the other. The path is a circle or a polygon
 * around the Anchor, whose size does not matter, or a curve anywhere. Everything is said in shares of its whole length.
 *
 * @param corners of the polygon, or 0 for a circle
 * @param first   the angle of its first corner, clockwise from north. 0 for a circle
 * @param from    where it starts, from the first corner, or from north on a circle
 * @param step    how far along the path it ends, clockwise, or the other way when it is less than 0
 * @param each    true when each one starts from its own place, which is where the way out from the Anchor to it meets the path
 *                On a curve it is the place of it that is nearest
 * @param refined true when its end goes to its start in halves, so that the direction is that of the path itself
 * @param curve   the path when it is a curve, or {@code null}
 */
public record Chord(int corners, double first, double from, double step, boolean each, boolean refined, Curve curve) {
    /** How far ahead of its own place somebody looks on a curve, in blocks. Farther than this cuts the bends, and nearer makes them sway. */
    private static final double AHEAD = 1.0D;
    private static final double TURN = Math.PI * 2.0D;
    /** One degree. Both sides of a place may be that far from what they go to. */
    private static final double STILL = Math.PI / 180.0D;
    /** Two drawings of one chord may differ by less than this. */
    private static final double GRAIN = 1.0E6D;
    /** What the window offers: a quarter of the outer circle, from north. */
    static final double USUAL_STEP = 0.25D;

    /** On a line of blocks that goes out of the circle, which has a way of its own. */
    public static final Chord LINE = new Chord(0, 0.0D, 0.0D, 0.0D, true, true);

    public Chord(int corners, double first, double from, double step, boolean each, boolean refined) {
        this(corners, first, from, step, each, refined, null);
    }

    public Chord {
        first = grain(first);
        // On its own place it starts anywhere, so where it was drawn says nothing.
        from = each ? 0.0D : curve != null && !curve.closed() ? grain(from) : grain(from) % 1.0D;
        step = grain(step);
    }

    /** The path itself where it goes in this direction. */
    public static Chord toward(double angle) {
        double from = angle / TURN - 0.25D;
        return new Chord(0, 0.0D, from - Math.floor(from), USUAL_STEP, false, true);
    }

    private static double grain(double value) {
        // Adding 0 makes one zero of both.
        return Math.round(value * GRAIN) / GRAIN + 0.0D;
    }

    /** @return the chord between two places of a path, or nothing when one of them is not on it */
    static Optional<Chord> between(int corners, double first, double radius, Spot from, Spot to, boolean each, boolean refined) {
        Chord path = new Chord(corners, first, 0.0D, USUAL_STEP, each, refined);
        double start = path.along(Spot.CENTER.angleTo(from));
        double end = path.along(Spot.CENTER.angleTo(to));
        return path.on(radius, start).same(from) && path.on(radius, end).same(to) ? Optional.of(path.between(start, end, true)) : Optional.empty();
    }

    /** The same on a curve. */
    static Optional<Chord> between(Curve curve, Spot from, Spot to, boolean each, boolean refined) {
        CurveTrace trace = curve.trace();
        return trace.distanceTo(from) < Spot.SAME && trace.distanceTo(to) < Spot.SAME
                ? Optional.of(new Chord(0, 0.0D, 0.0D, USUAL_STEP, each, refined, curve).between(trace.share(from), trace.share(to), curve.closed())) : Optional.empty();
    }

    private Chord between(double start, double end, boolean closed) {
        double step = end - start;
        if (!closed) {
            return new Chord(corners, first, start, step, each, refined, curve);
        }
        // The shorter way. Half of it is as long both ways, and goes clockwise.
        step = step > 0.5D + Spot.SAME ? step - 1.0D : step <= -0.5D + Spot.SAME ? step + 1.0D : step;
        return new Chord(corners, first, start, step, each, refined, curve);
    }

    /** The same one after so many quarters of a turn, clockwise. One where each starts from its own place on a circle looks the same. */
    Chord turned(int quarters) {
        return isLine() ? this : curve != null ? new Chord(0, 0.0D, from, step, each, refined, curve.turned(quarters)) : corners == 0 ? new Chord(0, 0.0D, from + quarters / 4.0D, step, each, refined)
                : new Chord(corners, (first + quarters * TURN / 4.0D) % TURN, from, step, each, refined);
    }

    public boolean isLine() {
        return step == 0.0D;
    }

    /** True for one that can be drawn. */
    public boolean valid() {
        return (curve != null ? corners == 0 && first == 0.0D && curve.drawable() : corners == 0 ? first == 0.0D : corners >= 3 && corners <= 12 && first >= 0.0D && first < TURN) && from >= 0.0D && Math.abs(step) >= 0.01D && Math.abs(step) <= (curve != null && !curve.closed() ? 1.0D : 0.5D) + Spot.SAME;
    }

    /** The place on a path of this size. */
    public Spot on(double radius, double share) {
        if (curve != null) {
            return curve.trace().on(share);
        }
        double turns = share - Math.floor(share);
        if (corners == 0) {
            return Spot.CENTER.at(radius, turns * TURN);
        }
        int side = Math.min(corners - 1, (int) (turns * corners));
        return corner(radius, side).toward(corner(radius, side + 1), turns * corners - side);
    }

    private Spot corner(double radius, int index) {
        return Spot.CENTER.at(radius, first + TURN * index / corners);
    }

    /** Where the way out from the Anchor at an angle meets the path. */
    public double along(double angle) {
        double turned = ((angle - first) % TURN + TURN) % TURN;
        if (corners == 0) {
            return turned / TURN;
        }
        double side = TURN / corners;
        int index = Math.min(corners - 1, (int) (turned / side));
        double half = side / 2.0D;
        // From the middle of a side, which stands at a right angle to the way out.
        double share = 0.5D + Math.tan(turned - index * side - half) / (2.0D * Math.tan(half));
        return (index + share) / corners;
    }

    /** The direction as an angle, clockwise from north. Nothing where the path has a corner, and it is refined. */
    public Optional<Double> direction() {
        return direction(from);
    }

    /**
     * Where to for somebody at a place, when {@link #each} starts from its own. Around the Anchor only the side of it counts. On a
     * curve everybody goes from where they stand to a place ahead on it, so nobody is left beside it.
     */
    public Optional<Double> direction(Spot place) {
        return direction(place, Spot.CENTER);
    }

    /** @param going where that one goes now, as a step from the middle. It only counts where a curve crosses itself */
    public Optional<Double> direction(Spot place, Spot going) {
        if (curve == null) {
            return place.same(Spot.CENTER) ? Optional.empty() : direction(along(Spot.CENTER.angleTo(place)));
        }
        CurveTrace trace = curve.trace();
        double here = trace.share(place, going, step);
        if (!refined) {
            return toward(place, trace.on(here + step));
        }
        // Before a sharp point the place ahead may lie right beside this one, on the way back, and then the next one counts.
        return Stream.of(1.0D, 1.5D, 2.0D).map(far -> toward(place, trace.on(here + Math.copySign(Math.min(0.5D, far * AHEAD / trace.length()), step)))).flatMap(Optional::stream).findFirst();
    }

    private static Optional<Double> toward(Spot place, Spot goal) {
        return goal.distanceTo(place) < ChalkDrawing.MIN_SIZE ? Optional.empty() : Optional.of(place.angleTo(goal));
    }

    /** The same for one that starts somewhere else. */
    public Optional<Double> direction(double start) {
        if (isLine()) {
            return Optional.empty();
        }
        if (!refined) {
            return straight(start, step);
        }
        Optional<Double> ahead = Refining.of(cut -> straight(start, cut), step, Chord::apart, STILL);
        Optional<Double> behind = Refining.of(cut -> straight(start - cut, cut), step, Chord::apart, STILL);
        // Halfway between both, which no longer leans to the inside of a curve.
        return ahead.isEmpty() || behind.isEmpty() || apart(ahead.get(), behind.get()) > 2.0D * STILL ? Optional.empty()
                : Optional.of(ahead.get() + Math.IEEEremainder(behind.get() - ahead.get(), TURN) / 2.0D);
    }

    private Optional<Double> straight(double start, double cut) {
        Spot one = on(1.0D, start);
        Spot other = on(1.0D, start + cut);
        return one.same(other) ? Optional.empty() : Optional.of(one.angleTo(other));
    }

    private static double apart(double one, double other) {
        return Math.abs(Math.IEEEremainder(one - other, TURN));
    }
}
