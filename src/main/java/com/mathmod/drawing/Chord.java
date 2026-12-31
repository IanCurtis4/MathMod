package com.mathmod.drawing;

import java.util.Optional;

/**
 * A straight line between two places of a path, which gives the direction from one to the other. The path is a circle or a polygon
 * around the Anchor. How large it is does not matter, because everything is said in shares of one turn along it.
 *
 * @param corners of the polygon, or 0 for a circle
 * @param first   the angle of its first corner, clockwise from north. 0 for a circle
 * @param from    where it starts, from the first corner, or from north on a circle
 * @param step    how far along the path it ends, clockwise, or the other way when it is less than 0
 * @param each    true when each one starts from its own place, which is where the way out from the Anchor to it meets the path
 * @param refined true when its end goes to its start in halves, so that the direction is that of the path itself
 */
public record Chord(int corners, double first, double from, double step, boolean each, boolean refined) {
    private static final double TURN = Math.PI * 2.0D;
    /** One degree. Both sides of a place may be that far from what they go to. */
    private static final double STILL = Math.PI / 180.0D;
    /** Two drawings of one chord may differ by less than this. */
    private static final double GRAIN = 1.0E6D;
    /** What the window offers: a quarter of the outer circle, from north. */
    static final double USUAL_STEP = 0.25D;

    /** On a line of blocks that goes out of the circle, which has a way of its own. */
    public static final Chord LINE = new Chord(0, 0.0D, 0.0D, 0.0D, true, true);

    public Chord {
        first = grain(first);
        // On its own place it starts anywhere, so where it was drawn says nothing.
        from = each ? 0.0D : grain(from) % 1.0D;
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
        if (!path.on(radius, start).same(from) || !path.on(radius, end).same(to)) {
            return Optional.empty();
        }
        double step = end - start;
        // The shorter way. Half of it is as long both ways, and goes clockwise.
        step = step > 0.5D + Spot.SAME ? step - 1.0D : step <= -0.5D + Spot.SAME ? step + 1.0D : step;
        return Optional.of(new Chord(corners, first, start, step, each, refined));
    }

    /** The same one after so many quarters of a turn, clockwise. One where each starts from its own place on a circle looks the same. */
    Chord turned(int quarters) {
        return isLine() ? this : corners == 0 ? new Chord(0, 0.0D, from + quarters / 4.0D, step, each, refined)
                : new Chord(corners, (first + quarters * TURN / 4.0D) % TURN, from, step, each, refined);
    }

    public boolean isLine() {
        return step == 0.0D;
    }

    /** True for one that can be drawn. */
    public boolean valid() {
        return (corners == 0 ? first == 0.0D : corners >= 3 && corners <= 12 && first >= 0.0D && first < TURN) && from >= 0.0D && Math.abs(step) >= 0.01D && Math.abs(step) <= 0.5D + Spot.SAME;
    }

    /** The place on a path of this size. */
    public Spot on(double radius, double share) {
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
