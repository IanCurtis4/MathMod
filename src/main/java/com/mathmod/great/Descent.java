package com.mathmod.great;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The way of the drill of Riemann: a line that turns around the axis and goes down as it turns. After a whole turn it is not where
 * it was, but one sheet lower, like the sheets of a logarithm around its branch point. It leaves the rock under the figure alone.
 *
 * @param start blocks from the axis to the near end of the line
 * @param reach the same for the far end
 */
public record Descent(double start, double reach) {
    /** Blocks from one sheet to the next, and so also the height of each. */
    public static final int SHEET = 8;
    /** The most sheets of one bet. */
    public static final int MOST_SHEETS = 6;
    /** The rule that both drills go by: this one only goes down. */
    private static final Motion MOTION = new Motion(1, 0, -SHEET, 0);

    /**
     * Blocks over each other, counted from the Anchor.
     *
     * @param share how much of a turn is behind the line when it comes to them, from 0 to 1
     */
    public record Column(int x, int z, double share) {
        /** The highest block of a sheet here, over the Anchor, and so less than 0. The lowest one is {@link #SHEET} - 1 under it. */
        public int top(int sheet) {
            return -1 - (int) Math.floor(-MOTION.up(sheet + share));
        }
    }

    public static Descent of(Gallery gallery) {
        return new Descent(gallery.start(), gallery.reach());
    }

    /** Blocks from the Anchor down to the line, in the middle of its sheet, after so many turns. */
    public static double depth(double turns) {
        return 0.5D - MOTION.up(turns + 0.5D);
    }

    /** How many sheets start above the lowest block of a world. @param under blocks from the Anchor down to that one */
    public static int sheets(int under) {
        return Math.clamp((under + SHEET - 1) / SHEET, 0, MOST_SHEETS);
    }

    /** All columns of one turn, in the order in which the line comes to them: from the east to the south. */
    public List<Column> columns() {
        List<Column> columns = new ArrayList<>();
        int far = (int) Math.floor(reach);
        for (int x = -far; x <= far; x++) {
            for (int z = -far; z <= far; z++) {
                double away = Math.hypot(x, z);
                if (away >= start && away <= reach) {
                    double share = Math.atan2(z, x) / (Math.PI * 2.0D);
                    columns.add(new Column(x, z, share < 0.0D ? share + 1.0D : share));
                }
            }
        }
        columns.sort(Comparator.comparingDouble(Column::share).thenComparingDouble(column -> Math.hypot(column.x(), column.z())));
        return List.copyOf(columns);
    }
}
