package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SightLineTest {
    private static final Answer NOTHING = new Answer.Usual();

    @Test
    void onlyALineThatCarriesWhoTouchesItIsACorner() {
        assertEquals(Optional.of(Ritual.TRIANGULATION), Ritual.of(circle(line(Sign.SELF, 0))));
        assertEquals(Optional.empty(), Ritual.of(circle(line(Sign.CREATURES, 0))), "the others only go where they look");
        assertEquals(Optional.empty(), Ritual.of(circle(line(Sign.SELF, 0), line(Sign.SELF, 0))), "two phrases are another formula");
        assertEquals(Optional.empty(), Ritual.of(circle()));
        assertEquals(Optional.of(Ritual.CORRESPONDENCE), Ritual.of(circle(
                new Phrase(Kind.KEEP, Spot.CENTER, List.of(sign(Sign.SELF, 0), sign(Sign.SWIFTNESS, 0), NOTHING, NOTHING), null))));
    }

    @Test
    void eachBlockOfTheLineIsEightInTheWorld() {
        assertEquals(64.0D, reach(0, 1.0D), "eight blocks when the line says no distance");
        assertEquals(16.0D, reach(1, 1.0D));
        assertEquals(128.0D, reach(8, 1.0D));
        assertEquals(256.0D, reach(8, 2.0D), "farther in the Nether");
        assertEquals(256.0D, reach(8, 4.0D), "and never more than this");
        assertEquals(32.0D, reach(0, 0.5D));
    }

    private static double reach(int dots, double rangeScale) {
        return SightLine.of(circle(line(Sign.SELF, dots))).orElseThrow().reach(rangeScale);
    }

    private static CircleReading circle(Phrase... phrases) {
        return new CircleReading(List.of(phrases), List.of(), 0.0D, 0.0D, null);
    }

    private static Phrase line(Sign who, int dots) {
        return new Phrase(Kind.CARRY, Spot.CENTER, List.of(sign(who, 0), sign(Sign.GAZE, dots)), null);
    }

    private static Answer sign(Sign sign, int dots) {
        return new Answer.Symbol(sign, dots);
    }
}
