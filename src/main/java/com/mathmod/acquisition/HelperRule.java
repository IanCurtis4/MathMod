package com.mathmod.acquisition;

/** For whom what saves work after somebody has done it by hand works: a Plotter now, and what comes later. */
public enum HelperRule {
    EARNED, NEVER, FREE;

    public static final HelperRule USUAL = EARNED;

    /** @param earned true for somebody who has the epiphany that the helper asks for */
    public boolean allows(boolean earned) {
        return this == FREE || this == EARNED && earned;
    }
}
