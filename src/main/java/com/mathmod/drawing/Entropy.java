package com.mathmod.drawing;

import java.util.Collection;

/** How mixed things are. It is a measure of matter, and nothing is paid with it. */
public final class Entropy {
    public static final int MOST = 8;
    /** Eight kinds in equal parts are three questions with two answers each, and that is a full 8. */
    private static final double FULL = 3.0D;

    private Entropy() {
    }

    /**
     * The entropy of Shannon, so that 8 kinds in equal parts are 8. One kind alone is 0, and any mixture is at least 1.
     *
     * @param counts how much there is of each kind
     */
    public static int of(Collection<Long> counts) {
        double all = counts.stream().mapToLong(Long::longValue).sum();
        if (counts.stream().filter(count -> count > 0L).count() < 2) {
            return 0;
        }
        double bits = -counts.stream().filter(count -> count > 0L).mapToDouble(count -> count / all * Math.log(count / all) / Math.log(2.0D)).sum();
        return (int) Math.clamp(bits * MOST / FULL + Spot.SAME, 1.0D, MOST);
    }
}
