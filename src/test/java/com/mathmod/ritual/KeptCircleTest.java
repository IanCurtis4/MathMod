package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeptCircleTest {
    private static final Answer NOTHING = new Answer.Usual();
    private static final Phrase SPEED = state(Sign.SWIFTNESS, 8);

    @Test
    void onlyLastingStatesAreKept() {
        assertTrue(KeptCircle.of(circle(0.0D, 0.0D, SPEED, state(Sign.NIGHT_SIGHT, 0))).isPresent());
        assertTrue(KeptCircle.of(circle(0.0D, 0.0D, SPEED, state(Sign.HEAL, 0))).isEmpty(), "healing happens at once");
        assertTrue(KeptCircle.of(circle(0.0D, 0.0D, new Phrase(Kind.PUSH, Spot.CENTER, List.of(sign(Sign.SELF), NOTHING, NOTHING), null))).isEmpty());
        assertTrue(KeptCircle.of(circle(0.0D, 0.0D)).isEmpty(), "an empty floor says nothing");
    }

    @Test
    void theCirclesReachFartherInTheWorld() {
        assertEquals(12.0D, kept(3.0D, 0.0D).until(1.0D));
        assertEquals(24.0D, kept(3.0D, 0.0D).until(2.0D));
        assertEquals(32.0D, kept(0.0D, 0.0D).until(1.0D), "without a circle, as far as eight blocks of drawing");
        assertEquals(0.0D, kept(3.0D, 0.0D).from(1.0D));
        assertEquals(4.0D, kept(3.0D, 1.0D).from(1.0D));
    }

    @Test
    void theReachHasALimitThatKeepsTheRing() {
        KeptCircle ring = kept(8.0D, 4.0D);

        assertEquals(KeptCircle.MAX_REACH, ring.until(4.0D));
        assertEquals(KeptCircle.MAX_REACH / 2.0D, ring.from(4.0D));
    }

    @Test
    void theStateThatEndsFirstSaysHowLongAPaymentLasts() {
        assertEquals(20 * 60 * 20, new KeptCircle(circle(0.0D, 0.0D, SPEED)).period());
        assertEquals(20 * 15 * 20, new KeptCircle(circle(0.0D, 0.0D, SPEED, state(Sign.INVISIBILITY, 2))).period());
    }

    private static KeptCircle kept(double until, double from) {
        return KeptCircle.of(circle(until, from, SPEED)).orElseThrow();
    }

    private static CircleReading circle(double until, double from, Phrase... phrases) {
        return new CircleReading(List.of(phrases), List.of(), until, from, null);
    }

    private static Phrase state(Sign state, int dots) {
        return new Phrase(Kind.KEEP, Spot.CENTER, List.of(sign(Sign.SELF), sign(state), NOTHING, new Answer.Symbol(Sign.TIME, dots)), null);
    }

    private static Answer sign(Sign sign) {
        return new Answer.Symbol(sign, 0);
    }
}
