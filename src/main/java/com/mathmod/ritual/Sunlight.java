package com.mathmod.ritual;

/** Where the sun stands and shadows fall. Turns count from the sunrise in the east: a quarter is noon, and half is the sunset. */
final class Sunlight {
    /** How near to an hour the sun has to be. About nine seconds to each side. */
    private static final double NEAR = 1.0D / 128.0D;
    /** The longest leap between two looks that still counts as the sun going by. */
    private static final double LEAP = 1.0D / 16.0D;

    private Sunlight() {
    }

    /** @param sinceNoon the part of a turn that the sky made since noon, as the game counts it */
    static double turn(double sinceNoon) {
        double turn = sinceNoon + 0.25D;
        return turn - Math.floor(turn);
    }

    static boolean shines(double turn) {
        return turn > 0.0D && turn < 0.5D;
    }

    /** How far to the east the shadow of a needle ends, for each block of its height. */
    static double shadow(double turn) {
        return -1.0D / Math.tan(turn * Math.PI * 2.0D);
    }

    /** True when the sun stands at this eighth of a turn, or went by since the last look. @param before not a number without one */
    static boolean reaches(double before, double now, int eighth) {
        double hour = eighth / (double) SunLine.TURN;
        return Math.abs(now - hour) <= NEAR || before < hour && hour <= now && now - before <= LEAP;
    }
}
