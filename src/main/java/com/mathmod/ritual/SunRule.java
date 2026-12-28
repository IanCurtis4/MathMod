package com.mathmod.ritual;

/** How many of those under the sun must agree before somebody takes it to another hour. */
public enum SunRule {
    AS_SLEEPING, EVERYBODY, ANYONE;

    /** The hour is of everybody, and the game has a rule for that already. */
    public static final SunRule USUAL = AS_SLEEPING;

    /**
     * @param people   how many live under the sun now
     * @param sleeping the part of them that must sleep to skip a night, in hundredths
     */
    public int needed(int people, int sleeping) {
        return switch (this) {
            case AS_SLEEPING -> Math.max(1, Math.ceilDiv(people * sleeping, 100));
            case EVERYBODY -> Math.max(1, people);
            case ANYONE -> 1;
        };
    }
}
