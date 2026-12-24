package com.mathmod.ritual;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SunlightTest {
    @Test
    void theDayGoesFromTheEastToTheWest() {
        assertEquals(0.25D, Sunlight.turn(0.0D), 1.0E-9D, "the game counts from noon");
        assertEquals(0.0D, Sunlight.turn(0.75D), 1.0E-9D);
        assertEquals(0.75D, Sunlight.turn(0.5D), 1.0E-9D);
        assertTrue(Sunlight.shines(0.01D) && Sunlight.shines(0.49D));
        assertFalse(Sunlight.shines(0.0D) || Sunlight.shines(0.5D) || Sunlight.shines(0.75D));
    }

    @Test
    void theShadowFallsAwayFromTheSun() {
        assertEquals(-1.0D, Sunlight.shadow(0.125D), 1.0E-9D, "halfway up in the east, it is as long as the needle and points west");
        assertEquals(0.0D, Sunlight.shadow(0.25D), 1.0E-9D);
        assertEquals(1.0D, Sunlight.shadow(0.375D), 1.0E-9D);
    }

    @Test
    void anHourIsMeasuredAsTheSunGoesBy() {
        assertTrue(Sunlight.reaches(Double.NaN, 0.25D, 2), "it stands there at the first look");
        assertFalse(Sunlight.reaches(Double.NaN, 0.3D, 2), "it may have been there, but nobody looked");
        assertTrue(Sunlight.reaches(0.235D, 0.265D, 2), "a faster sun may skip the place itself");
        assertFalse(Sunlight.reaches(0.1D, 0.3D, 2), "but a leap over the morning measures nothing");
        assertFalse(Sunlight.reaches(0.2D, 0.23D, 2));
        assertFalse(Sunlight.reaches(0.9D, 0.02D, 1), "a new day");
        assertFalse(Sunlight.reaches(Double.NaN, 0.625D, 1), "the moon does not count");
    }
}
