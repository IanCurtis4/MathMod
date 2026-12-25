package com.mathmod.great;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GreatShellTest {
    private static final GreatShell SHELL = new GreatShell(new GreatProfile(true, 5), 100.0D);

    @Test
    void onlyWhatIsNearTheShellTouchesIt() {
        assertTrue(SHELL.touches(100.0D, 6.0D, 0.0D, 1.5D));
        assertTrue(SHELL.touches(0.0D, 105.0D, 0.0D, 1.5D));
        assertFalse(SHELL.touches(97.0D, 6.0D, 0.0D, 1.5D));
        assertFalse(SHELL.touches(0.0D, 6.0D, 103.0D, 1.5D));
    }

    @Test
    void itPushesOutAndNeverIntoTheGround() {
        assertArrayEquals(new double[]{1.0D, 0.0D, 0.0D}, SHELL.outward(100.0D, 6.0D, 0.0D), 1.0E-9D);
        double[] low = SHELL.outward(60.0D, 6.0D - 80.0D, 0.0D);
        assertArrayEquals(new double[]{1.0D, 0.0D, 0.0D}, low, 1.0E-9D);
        double[] high = SHELL.outward(60.0D, 86.0D, 0.0D);
        assertArrayEquals(new double[]{0.6D, 0.8D, 0.0D}, high, 1.0E-9D);
        assertArrayEquals(new double[]{0.0D, 1.0D, 0.0D}, SHELL.outward(0.0D, 6.0D, 0.0D), 1.0E-9D);
    }

    @Test
    void anHourCostsMoreAsTheShellGrows() {
        assertEquals(16.0D, SHELL.perHour(25.0D));
        assertEquals(4.0D, new GreatShell(SHELL.profile(), 50.0D).perHour(25.0D));
    }
}
