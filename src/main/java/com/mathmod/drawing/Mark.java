package com.mathmod.drawing;

/**
 * A symbol on a spot of a drawing.
 *
 * @param dots how much, in eighths of the most there can be. None means the usual amount
 */
public record Mark(Spot spot, Sign sign, int dots) {
    public static final int MOST_DOTS = 8;

    public Mark {
        dots = sign.measured() ? Math.clamp(dots, sign.fewestDots(), MOST_DOTS) : 0;
    }
}
