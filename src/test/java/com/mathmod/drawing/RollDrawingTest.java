package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RollDrawingTest {
    private static final Mark ROLL = new Mark(Spot.CENTER, Sign.ROLL, 0);

    @Test
    void oneCircleWithItsSymbolInTheMiddle() {
        ChalkDrawing circle = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(3.0D, 0.0D), false).drawing();
        ChalkDrawing roll = circle.mark(ROLL).drawing();
        assertTrue(RollDrawing.is(roll));
        assertNull(CircleReading.of(roll).trouble());
        assertFalse(CircleReading.of(roll).found());
        assertTrue(RollDrawing.is(roll.line(Spot.CENTER, new Spot(3.0D, 0.0D), true).drawing()), "guides do not count");

        assertFalse(RollDrawing.is(circle));
        assertFalse(RollDrawing.is(circle.mark(new Mark(Spot.CENTER, Sign.SELF, 0)).drawing()));
        ChalkDrawing two = roll.circle(Spot.CENTER, new Spot(5.0D, 0.0D), false).drawing();
        assertFalse(RollDrawing.is(two));
        assertNotNull(CircleReading.of(two).trouble(), "anywhere else the symbol says nothing");
    }
}
