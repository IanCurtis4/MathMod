package com.mathmod.drawing;

import com.mathmod.tables.Ranges;

/**
 * What goes from high to low, on one of the scales of a place: heat, or order. What falls carries its disorder down with it, and
 * the rest of it is free to work. An engine, a circle and whatever comes later all count it here.
 *
 * @param high the higher end
 * @param low  the lower end
 */
public record Fall(int high, int low) {
    public Fall {
        if (low < 0 || high < low) {
            throw new IllegalArgumentException("a fall goes down from " + high + " to " + low);
        }
    }

    /** Between two places, whichever of them is the higher one. */
    public static Fall between(int one, int other) {
        return new Fall(Math.max(one, other), Math.min(one, other));
    }

    /** The part of an amount that is free to work: 1 - low / high of it. */
    public long share(long amount) {
        return high == 0 ? 0L : amount * (high - low) / high;
    }

    /** From 0 to 100, without what is left of one. */
    public int percent() {
        return (int) share(100L);
    }

    /** The dots that it adds to a magic on its way. */
    public int support() {
        return percent() >= Ranges.FALL_TWO.count() ? 2 : percent() >= Ranges.FALL_ONE.count() ? 1 : 0;
    }
}
