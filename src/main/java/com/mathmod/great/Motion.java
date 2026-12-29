package com.mathmod.great;

/**
 * Where an outline goes while it turns around the axis. A circle beside the axis that turns and goes up is a helix, and one that
 * turns and goes away is a spiral. Both drills are the same rule: one goes away from the axis, and the other goes down.
 *
 * @param turns how often it goes around
 * @param away  blocks farther from the axis after each turn
 * @param up    blocks higher after each turn
 * @param twist eighths of a turn around its own middle, for each turn around the axis
 */
public record Motion(int turns, int away, int up, int twist) {
    public static final int MOST_TURNS = 8;
    /** The most blocks to each side in one turn. */
    public static final int MOST_STEP = 8;
    public static final int EIGHTHS = 8;
    /** Once around, back to where it was. */
    public static final Motion NONE = new Motion(1, 0, 0, 0);

    public boolean moves() {
        return away != 0 || up != 0 || twist != 0;
    }

    public boolean fits() {
        return turns >= 1 && turns <= MOST_TURNS && Math.abs(away) <= MOST_STEP && Math.abs(up) <= MOST_STEP && twist >= 0 && twist < EIGHTHS && (moves() || equals(NONE));
    }

    /** Blocks farther from the axis after so many turns. */
    public double away(double turned) {
        return away * turned;
    }

    /** Blocks higher after so many turns. */
    public double up(double turned) {
        return up * turned;
    }

    /** Radians around its own middle after so many turns. */
    public double twist(double turned) {
        return Math.PI * 2.0D * twist / EIGHTHS * turned;
    }

    /** The same place asked for once more is one more turn, and after the last one it starts again. */
    Motion to(int nextAway, int nextUp) {
        if (moves() && nextAway == away && nextUp == up) {
            return new Motion(turns % MOST_TURNS + 1, away, up, twist);
        }
        Motion next = new Motion(1, nextAway, nextUp, twist);
        return next.moves() ? next : NONE;
    }

    Motion twisted() {
        Motion next = new Motion(turns, away, up, (twist + 1) % EIGHTHS);
        return next.moves() ? next : NONE;
    }
}
