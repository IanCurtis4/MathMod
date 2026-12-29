package com.mathmod.solid;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShearsTest {
    @Test
    void noAnglePutsTwoBlocksInOnePlaceOrLosesOne() {
        for (int degrees = 0; degrees <= 360; degrees++) {
            Set<Shears.Cell> places = new HashSet<>();
            for (int x = -16; x <= 16; x++) {
                for (int z = -16; z <= 16; z++) {
                    Shears.Cell at = Shears.turn(x, z, degrees);
                    assertTrue(places.add(at), degrees + " degrees put two blocks at " + at);
                    double angle = Math.toRadians(degrees);
                    double off = Math.hypot(at.x() - (x * Math.cos(angle) - z * Math.sin(angle)), at.z() - (x * Math.sin(angle) + z * Math.cos(angle)));
                    assertTrue(off < 1.5D, degrees + " degrees put a block " + off + " away from where it should be");
                }
            }
        }
    }

    @Test
    void aQuarterIsExactAndGoesWithTheClock() {
        assertEquals(new Shears.Cell(0, -5), Shears.turn(-5, 0, 90.0D));
        assertEquals(new Shears.Cell(5, 0), Shears.turn(0, -5, 90.0D));
        assertEquals(new Shears.Cell(-3, 7), Shears.turn(3, -7, 180.0D));
        assertEquals(new Shears.Cell(3, -7), Shears.turn(3, -7, 360.0D));
    }

    @Test
    void theAxisStays() {
        for (int degrees = 0; degrees < 360; degrees += 7) {
            assertEquals(new Shears.Cell(0, 0), Shears.turn(0, 0, degrees));
        }
    }

    @Test
    void aBlockTurnsByTheNearestQuarter() {
        assertEquals(0, Shears.quarters(45.0D));
        assertEquals(1, Shears.quarters(46.0D));
        assertEquals(1, Shears.quarters(135.0D));
        assertEquals(2, Shears.quarters(180.0D));
        assertEquals(0, Shears.quarters(350.0D));
    }
}
