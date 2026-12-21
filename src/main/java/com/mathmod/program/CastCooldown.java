package com.mathmod.program;

/** B1: pause after a successful talisman cast. Larger proofs take longer to recover from. */
public final class CastCooldown {
    private static final int BASE_TICKS = 10;
    private static final int TICKS_PER_COMPLEXITY = 2;

    private CastCooldown() {
    }

    /** @param complexity validated rune budget of the proof */
    public static int ticks(int complexity) {
        return BASE_TICKS + TICKS_PER_COMPLEXITY * Math.max(0, complexity);
    }

    public static double seconds(int complexity) {
        return ticks(complexity) / 20.0D;
    }
}
