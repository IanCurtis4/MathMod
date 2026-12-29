package com.mathmod.solid;

/**
 * Turns whole blocks around an upright axis, by any angle, so that no two of them ever get to the same place. A quarter of a turn
 * is exact. What is left of the angle is three slides, one after the other, each by whole blocks: a row slides along itself and
 * stays a row. So nothing is lost and nothing overlaps, and each block is less than two blocks from where the true turn has it.
 */
public final class Shears {
    private static final double QUARTER = 90.0D;

    /** A place on a floor, counted from the axis. East and south are more. */
    public record Cell(int x, int z) {
    }

    private Shears() {
    }

    /** The whole quarters nearest to that angle, from 0 to 3. A block itself can only be turned by these. */
    public static int quarters(double degrees) {
        return Math.floorMod((int) Math.ceil(degrees / QUARTER - 0.5D), 4);
    }

    /** @param degrees with the clock, as somebody sees it who looks down */
    public static Cell turn(int x, int z, double degrees) {
        int cx = x;
        int cz = z;
        for (int i = 0; i < quarters(degrees); i++) {
            int before = cx;
            cx = -cz;
            cz = before;
        }
        double rest = Math.toRadians(degrees - Math.ceil(degrees / QUARTER - 0.5D) * QUARTER);
        if (Math.abs(rest) < 1.0E-9D) {
            return new Cell(cx, cz);
        }
        double slope = -Math.tan(rest / 2.0D);
        cx += (int) Math.rint(slope * cz);
        cz += (int) Math.rint(Math.sin(rest) * cx);
        cx += (int) Math.rint(slope * cz);
        return new Cell(cx, cz);
    }
}
