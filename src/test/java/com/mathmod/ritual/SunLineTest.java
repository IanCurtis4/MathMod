package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.structure.Cell;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SunLineTest {
    @Test
    void aLineWithTwoHoursAsksForAGnomon() {
        CircleReading circle = circle(0, 1, 2);
        assertEquals(Optional.of(Ritual.GNOMON), Ritual.of(circle));
        assertEquals(Optional.empty(), SightLine.of(circle), "it is no corner of a triangle");
        assertEquals(List.of(1, 2), SunLine.of(circle).orElseThrow().hours());
    }

    @Test
    void theWayIsTheLineAsManyTimesAsItsPartFitsInAWholeTurn() {
        assertEquals(8, line(0, 1, 2).parts());
        assertEquals(8, line(0, 2, 3).parts());
        assertEquals(4, line(0, 1, 3).parts());
        assertEquals(512.0D, line(0, 1, 2).reach(1.0D), "eight blocks when the line says no distance");
        assertEquals(256.0D, line(0, 1, 3).reach(1.0D));
        assertEquals(1024.0D, line(8, 1, 2).reach(1.0D));
        assertEquals(1024.0D, line(8, 1, 2).reach(8.0D), "and never more than this");
        assertEquals(64.0D, line(1, 1, 3).reach(1.0D));
    }

    @Test
    void theNearestNeedleUnderTheSkyCounts() {
        Cell near = new Cell(0, 0, 2);
        Cell far = new Cell(0, 2, -4);
        assertEquals(Optional.empty(), Needle.best(Map.of()));
        assertEquals(near, Needle.best(Map.of(near, false, far, false)).orElseThrow().cell());
        Needle needle = Needle.best(Map.of(near, true, far, false)).orElseThrow();
        assertEquals(far, needle.cell());
        assertEquals(3, needle.height());
        assertTrue(needle.agree());
        assertFalse(Needle.best(Map.of(near, true)).orElseThrow().agree());
    }

    private static SunLine line(int dots, int from, int to) {
        return SunLine.of(circle(dots, from, to)).orElseThrow();
    }

    private static CircleReading circle(int dots, int from, int to) {
        return new CircleReading(List.of(new Phrase(Kind.CARRY, Spot.CENTER,
                List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Gathered(dots, from, to)), null)), List.of(), 0.0D, 0.0D, null);
    }
}
