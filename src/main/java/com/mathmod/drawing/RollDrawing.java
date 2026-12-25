package com.mathmod.drawing;

/** The drawing on which people sign: one circle around the Anchor, and the symbol of the Roll in its middle. */
public final class RollDrawing {
    private RollDrawing() {
    }

    public static boolean is(ChalkDrawing drawing) {
        return holds(drawing, Sign.ROLL);
    }

    /** True when there is a circle with that symbol in its middle, and nothing else but guides. */
    static boolean holds(ChalkDrawing drawing, Sign sign) {
        return drawing.marks().size() == 1 && drawing.marks().getFirst().sign() == sign && drawing.marks().getFirst().spot().same(Spot.CENTER)
                && drawing.strokes().stream().filter(stroke -> !stroke.guide()).count() == 1L && DrawnFigures.circles(drawing, Spot.CENTER).size() == 1;
    }
}
