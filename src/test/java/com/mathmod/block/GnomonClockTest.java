package com.mathmod.block;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GnomonClockTest {
    @Test
    void rateGoesFromTwoAndAHalfToTenPerHour() {
        assertEquals(2.5D, GnomonClock.unitsPerHour(0));
        assertEquals(10.0D, GnomonClock.unitsPerHour(15));
        assertEquals(10.0D, GnomonClock.unitsPerHour(1_000));
    }

    @Test
    void oneUnitTakesSixMinutesAtFullStrength() {
        GnomonClock clock = GnomonClock.empty().work(0L, 15);
        for (long now = 20L; now < 7_200L; now += 20L) {
            clock = clock.work(now, 15);
        }
        assertFalse(clock.unitReady());
        clock = clock.work(7_200L, 15);
        assertTrue(clock.unitReady());
        assertEquals(0, clock.unitTaken().progress());
    }

    @Test
    void longGapsRepeatedInstantsAndTimeGoingBackGiveNothingExtra() {
        GnomonClock clock = GnomonClock.empty().work(1_000L, 15);
        assertEquals(0, clock.progress());
        assertEquals(clock, clock.work(1_000L, 15));
        assertEquals(2_000, clock.work(1_000_000L, 15).progress());
        assertEquals(0, clock.work(10L, 15).progress());
    }

    @Test
    void onlyOneUnitCanWait() {
        GnomonClock clock = new GnomonClock(GnomonClock.VERSION, Integer.MAX_VALUE, 0L);
        assertEquals(GnomonClock.POINTS_PER_UNIT, clock.progress());
        assertEquals(100, clock.percent());
        assertFalse(clock.unitTaken().unitReady());
    }
}
