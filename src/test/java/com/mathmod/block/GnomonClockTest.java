package com.mathmod.block;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GnomonClockTest {
    private static final int FULL = RemainderSettings.DEFAULT.pointsPerTick(15);

    @Test
    void oneUnitTakesSixMinutesAtFullStrength() {
        GnomonClock clock = GnomonClock.empty().work(0L, FULL);
        for (long now = 20L; now < 7_200L; now += 20L) {
            clock = clock.work(now, FULL);
        }
        assertFalse(clock.unitReady());
        clock = clock.work(7_200L, FULL);
        assertTrue(clock.unitReady());
        assertEquals(0, clock.unitTaken().progress());
    }

    @Test
    void longGapsRepeatedInstantsAndTimeGoingBackGiveNothingExtra() {
        GnomonClock clock = GnomonClock.empty().work(1_000L, FULL);
        assertEquals(0, clock.progress());
        assertEquals(clock, clock.work(1_000L, FULL));
        assertEquals(2_000, clock.work(1_000_000L, FULL).progress());
        assertEquals(0, clock.work(10L, FULL).progress());
    }

    @Test
    void onlyOneUnitCanWait() {
        GnomonClock clock = new GnomonClock(GnomonClock.VERSION, Integer.MAX_VALUE, 0L);
        assertEquals(GnomonClock.POINTS_PER_UNIT, clock.progress());
        assertEquals(100, clock.percent());
        assertFalse(clock.unitTaken().unitReady());
    }
}
