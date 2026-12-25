package com.mathmod.great;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RollTest {
    private static final UUID ANA = new UUID(0L, 1L);
    private static final UUID RUI = new UUID(0L, 2L);

    @Test
    void theFirstToSignOwnsIt() {
        Roll roll = Roll.EMPTY.signed(ANA, "Ana").signed(RUI, "Rui").signed(ANA, "Ana again");
        assertEquals(2, roll.signatures().size());
        assertTrue(roll.owns(ANA) && !roll.owns(RUI) && roll.has(RUI));
        assertFalse(Roll.EMPTY.owns(ANA));
    }

    @Test
    void onlyTheOwnerErases() {
        Roll roll = Roll.EMPTY.signed(ANA, "Ana").signed(RUI, "Rui");
        assertEquals(roll, roll.without(ANA, RUI));
        assertEquals(roll, roll.without(RUI, RUI));
        assertFalse(roll.without(RUI, ANA).has(RUI));
        assertTrue(roll.without(ANA, ANA).owns(RUI), "the next one owns it");
    }

    @Test
    void itHoldsOnlySoMany() {
        Roll roll = Roll.EMPTY;
        for (int person = 0; person < Roll.MOST + 3; person++) {
            roll = roll.signed(new UUID(1L, person), "p" + person);
        }
        assertEquals(Roll.MOST, roll.signatures().size());
        assertTrue(roll.full());
    }
}
