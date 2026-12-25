package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChamberDrawingTest {
    @Test
    void oneCircleWithItsSymbolInTheMiddle() {
        ChalkDrawing circle = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(3.0D, 0.0D), false).drawing();
        ChalkDrawing chamber = circle.mark(new Mark(Spot.CENTER, Sign.CHAMBER, 0)).drawing();
        assertTrue(ChamberDrawing.is(chamber));
        assertFalse(RollDrawing.is(chamber));
        assertNull(CircleReading.of(chamber).trouble());
        assertFalse(CircleReading.of(chamber).found());

        assertFalse(ChamberDrawing.is(circle));
        assertFalse(ChamberDrawing.is(circle.mark(new Mark(Spot.CENTER, Sign.ROLL, 0)).drawing()));
        ChalkDrawing two = chamber.circle(Spot.CENTER, new Spot(5.0D, 0.0D), false).drawing();
        assertFalse(ChamberDrawing.is(two));
        assertNotNull(CircleReading.of(two).trouble(), "anywhere else the symbol says nothing");
    }
}
