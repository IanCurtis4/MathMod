package com.mathmod.ritual;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Foldable;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SunHourTest {
    private static CircleReading line(Sign who, Sign far) {
        return CircleReading.of(drawn(who, far));
    }

    private static ChalkDrawing drawn(Sign who, Sign far) {
        Spot north = new Spot(0.0D, -2.0D);
        Spot south = new Spot(0.0D, 2.0D);
        return ChalkDrawing.EMPTY.line(north, south, false).drawing().mark(new Mark(north, who, 0)).drawing().mark(new Mark(south, far, 0)).drawing();
    }

    private static SunHour hour(Sign turn) {
        return SunHour.of(line(Sign.SUN, turn)).orElseThrow();
    }

    @Test
    void aLineFromTheSunToATurnIsAnHour() {
        for (int eighth = 0; eighth <= 4; eighth++) {
            assertEquals(eighth, hour(Sign.valueOf("TURN_" + eighth)).hour());
        }
        assertEquals(Optional.of(Ritual.SUN), Ritual.of(line(Sign.SUN, Sign.TURN_2)));
        assertEquals("mathmod:gnomon", Ritual.SUN.rule());
        assertEquals(Optional.of("sun"), Foldable.refusal(line(Sign.SUN, Sign.TURN_2)));
        assertFalse(line(Sign.SUN, Sign.GAZE).found(), "the sun does not look anywhere");
        assertFalse(line(Sign.SELF, Sign.TURN_2).found(), "nobody walks to an hour");
        assertEquals(Optional.of(Ritual.TRIANGULATION), Ritual.of(line(Sign.SELF, Sign.GAZE)));
    }

    @Test
    void itOnlyGoesForwardAndPaysForEachEighth() {
        assertEquals(2, hour(Sign.TURN_4).eighths(0.25D));
        assertEquals(6, hour(Sign.TURN_0).eighths(0.25D));
        assertEquals(1, hour(Sign.TURN_2).eighths(0.2D));
        assertEquals(8, hour(Sign.TURN_2).eighths(0.27D), "almost a whole turn");
        assertTrue(hour(Sign.TURN_0).here(0.999D) && hour(Sign.TURN_0).here(0.001D) && !hour(Sign.TURN_0).here(0.9D));
    }

    @Test
    void theAccordIsTheOneOfSleepers() {
        assertEquals(1, SunRule.AS_SLEEPING.needed(1, 100));
        assertEquals(2, SunRule.AS_SLEEPING.needed(3, 50));
        assertEquals(1, SunRule.AS_SLEEPING.needed(5, 0));
        assertEquals(5, SunRule.EVERYBODY.needed(5, 0));
        assertEquals(1, SunRule.ANYONE.needed(5, 100));
    }

    @Test
    void theWindowTurnsTheLineOfAPersonIntoOneOfTheSun() {
        ChalkFunction line = ChalkFunction.of(drawn(Sign.SELF, Sign.GAZE)).orElseThrow();
        ChalkFunction.Slot who = line.slots().stream().filter(slot -> slot.ask() == ChalkFunction.Ask.CORNER).findFirst().orElseThrow();
        ChalkFunction sun = line.choices(who).stream().filter(choice -> choice.sign() == Sign.SUN).findFirst().orElseThrow().then();
        ChalkFunction.Slot far = sun.slots().stream().filter(slot -> slot.ask() == ChalkFunction.Ask.CORNER).toList().getLast();
        assertEquals(5, sun.choices(far).stream().filter(choice -> choice.sign() != null).count(), "the five hours, and no gaze");
        assertTrue(sun.choices(who).stream().anyMatch(choice -> choice.sign() == Sign.SELF), "and back");
    }
}
