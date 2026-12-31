package com.mathmod.drawing;

import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * What a corner asks the place: how it is at the Anchor, or the sum of how it is along a whole line. The line is cut into slices.
 * Each one counts what the place is like in its middle times how wide it is, and the slices are cut in half until the sum hardly
 * changes. The sum has no piece of its own: it is a reading, a line and a limit.
 *
 * @param what the symbol of the reading
 * @param from the end of the line with that symbol, from the Anchor. The Anchor itself for a reading of one place
 * @param to   the other end, where the limit stands
 */
public record PlaceRead(Sign what, Spot from, Spot to) {
    /** Two drawings of one line may differ by less than this. */
    private static final double GRAIN = 1.0E6D;
    /** So much of a sum is one dot, so that a line of this many blocks says the same as one place does, when all of it is alike. */
    public static final int DOT = 8;
    /** A quarter of a dot. */
    private static final double STILL = DOT / 4.0D;
    private static final double TURN = Math.PI * 2.0D;
    private static final double ONE_DEGREE = TURN / 360.0D;
    /** What grows less than this in one block does not grow. */
    private static final double FLAT = 5.0E-4D;

    public PlaceRead {
        from = grain(from);
        to = grain(to);
    }

    /** The same line after so many quarters of a turn around the Anchor, clockwise. */
    PlaceRead turned(int quarters) {
        return new PlaceRead(what, turned(from, quarters), turned(to, quarters));
    }

    private static Spot turned(Spot spot, int quarters) {
        return quarters <= 0 ? spot : turned(new Spot(-spot.z(), spot.x()), quarters - 1);
    }

    /** At the Anchor. */
    public PlaceRead(Sign what) {
        this(what, Spot.CENTER, Spot.CENTER);
    }

    private static Spot grain(Spot spot) {
        // Adding 0 makes one zero of both.
        return new Spot(Math.round(spot.x() * GRAIN) / GRAIN + 0.0D, Math.round(spot.z() * GRAIN) / GRAIN + 0.0D);
    }

    /** True for a whole line. */
    public boolean sums() {
        return !from.same(to);
    }

    /** True for one that can be drawn. */
    public boolean valid() {
        return what.ofPlace() && sums() && from.within(ChalkDrawing.REACH) && to.within(ChalkDrawing.REACH);
    }

    public double length() {
        return from.distanceTo(to);
    }

    /**
     * The sum along the line, or nothing when it never settles. No slice is wider than a block, because a wider one could step
     * over what stands there.
     */
    public Optional<Double> sum(ToDoubleFunction<Spot> value) {
        return Refining.of(width -> Optional.of(slices(value, (int) Math.round(length() / width))), length() / Math.ceil(length()), (one, other) -> Math.abs(one - other), STILL);
    }

    /**
     * The way in which a reading grows the most, from the start of the line, as an angle clockwise from north. The line only says how
     * far to look at first: the look is cut in half until the way hardly changes. Nothing on a top, in a hollow and where all is alike.
     */
    public Optional<Double> climb(ToDoubleFunction<Spot> value) {
        return Refining.of(step -> {
            double east = (value.applyAsDouble(new Spot(from.x() + step, from.z())) - value.applyAsDouble(new Spot(from.x() - step, from.z()))) / (2.0D * step);
            double south = (value.applyAsDouble(new Spot(from.x(), from.z() + step)) - value.applyAsDouble(new Spot(from.x(), from.z() - step))) / (2.0D * step);
            return Math.hypot(east, south) < FLAT ? Optional.empty() : Optional.of(((Math.atan2(east, -south) % TURN) + TURN) % TURN);
        }, length(), (one, other) -> Math.abs(Math.IEEEremainder(one - other, TURN)), ONE_DEGREE);
    }

    private double slices(ToDoubleFunction<Spot> value, int many) {
        double sum = 0.0D;
        for (int i = 0; i < many; i++) {
            sum += value.applyAsDouble(from.toward(to, (i + 0.5D) / many));
        }
        return sum * length() / many;
    }

    /** A sum as dots. */
    public static int dots(double sum) {
        return (int) Math.clamp(Math.round(sum / DOT), 0L, Mark.MOST_DOTS);
    }
}
