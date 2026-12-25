package com.mathmod.drawing;

/** The drawing on which people sign: one circle around the Anchor, and the symbol of the Roll in its middle. */
public final class RollDrawing {
    private RollDrawing() {
    }

    /** True when there is that and nothing else but guides. */
    public static boolean is(ChalkDrawing drawing) {
        return drawing.marks().size() == 1 && drawing.marks().getFirst().sign() == Sign.ROLL && drawing.marks().getFirst().spot().same(Spot.CENTER)
                && drawing.strokes().stream().filter(stroke -> !stroke.guide()).count() == 1L && DrawnFigures.circles(drawing, Spot.CENTER).size() == 1;
    }
}
