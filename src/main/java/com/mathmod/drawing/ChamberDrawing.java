package com.mathmod.drawing;

/** The drawing of a Chamber: one circle around the Anchor, and the symbol of the Chamber in its middle. What stands over it says how large it is. */
public final class ChamberDrawing {
    private ChamberDrawing() {
    }

    public static boolean is(ChalkDrawing drawing) {
        return RollDrawing.holds(drawing, Sign.CHAMBER);
    }
}
