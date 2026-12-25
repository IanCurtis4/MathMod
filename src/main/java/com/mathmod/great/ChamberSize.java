package com.mathmod.great;

/**
 * What the solid of a Chamber is worth: its volume is room, its slices are kinds, and its shell is the price.
 *
 * @param items   that it keeps in all
 * @param kinds   of items that it keeps. Items with other data, such as another name, are another kind
 * @param perHour units of Remainder
 */
public record ChamberSize(int items, int kinds, double perHour) {
    public static ChamberSize of(GreatProfile profile, int itemsPerBlock, int kindsPerSlice, double surfaceForOne) {
        return new ChamberSize((int) Math.min(Integer.MAX_VALUE, profile.volume() * itemsPerBlock), profile.slices() * kindsPerSlice, profile.surface() / surfaceForOne);
    }

    /** True for one that has room for what another one keeps. */
    public boolean holds(int count, int used) {
        return count <= items && used <= kinds;
    }
}
