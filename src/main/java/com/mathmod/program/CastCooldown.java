package com.mathmod.program;

import com.mathmod.tables.Prices;

/** B1: pause after a successful talisman cast. Larger proofs take longer to recover from. */
public final class CastCooldown {
    private CastCooldown() {
    }

    /** @param complexity validated rune budget of the proof */
    public static int ticks(int complexity) {
        return Prices.COOLDOWN_TICKS.count() + Prices.COOLDOWN_TICKS_PER_COMPLEXITY.count() * Math.max(0, complexity);
    }

    public static double seconds(int complexity) {
        return ticks(complexity) / 20.0D;
    }
}
