package com.mathmod.drawing;

import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.guide.Lessons;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClimbTest {
    private static final PlaceRead LINE = new PlaceRead(Sign.ORDER, Spot.CENTER, new Spot(6.0D, 0.0D));

    @Test
    void itGoesUpTheSteepestWay() {
        assertEquals(Math.PI / 2.0D, LINE.climb(spot -> spot.x() * 0.01D).orElseThrow(), 0.001D);
        assertEquals(0.0D, LINE.climb(spot -> -spot.z() * 0.01D).orElseThrow(), 0.001D);
        assertEquals(Math.PI * 1.25D, LINE.climb(spot -> spot.z() * 0.01D - spot.x() * 0.01D).orElseThrow(), 0.001D);
        // A hill to the southeast, which is not alike near and far.
        assertEquals(Math.PI * 0.75D, LINE.climb(spot -> -Math.hypot(spot.x() - 20.0D, spot.z() - 20.0D) * 0.01D).orElseThrow(), 0.02D);
    }

    /** What is not loaded cannot be measured, and a narrower look goes on. */
    @Test
    void whatIsFarAwayMayBeUnknown() {
        assertEquals(Math.PI / 2.0D, LINE.climb(spot -> spot.x() > 2.0D ? Double.NaN : spot.x() * 0.01D).orElseThrow(), 0.001D);
    }

    @Test
    void nothingGrowsOnATopAndWhereAllIsAlike() {
        assertTrue(LINE.climb(spot -> 4.0D).isEmpty());
        assertTrue(LINE.climb(spot -> -spot.distanceTo(Spot.CENTER)).isEmpty());
    }

    @Test
    void aChordGoesInAnyDirection() {
        for (int eighth = 0; eighth < 8; eighth++) {
            Chord chord = Chord.toward(eighth * Math.PI / 4.0D);
            assertTrue(chord.valid(), "" + chord);
            assertEquals(0.0D, Math.IEEEremainder(chord.direction().orElseThrow() - eighth * Math.PI / 4.0D, Math.PI * 2.0D), 0.03D);
        }
    }

    @Test
    void theLessonIsReadAndWrittenAgain() {
        ChalkDrawing drawing = Lessons.of("climb").steps().getLast().after();
        CircleReading circle = CircleReading.of(drawing);
        assertTrue(circle.found() && !NetworkReading.of(drawing).speaks(), "" + circle);
        Phrase phrase = circle.phrases().getFirst();
        assertTrue(phrase.climb().isPresent() && phrase.chord().isEmpty() && phrase.where() == Sign.CHORD && phrase.reading(Question.WHERE).isEmpty());
        ChalkFunction function = ChalkFunction.of(drawing).orElseThrow();
        assertTrue(function.fits());
        assertEquals(function, CipherText.read(CipherText.of(new Cipher("a", "Alto", "Ada", Optional.empty(), List.of(), function))).orElseThrow().function());
    }

    /** What a line adds up to and which way it grows are two questions about the same line. */
    @Test
    void oneLineAnswersBoth() {
        ChalkDrawing drawing = Lessons.of("climb").steps().getLast().after();
        Mark much = drawing.marks().stream().filter(mark -> mark.sign() == Sign.IMPULSE).findFirst().orElseThrow();
        CircleReading both = CircleReading.of(drawing.without(much).mark(new Mark(much.spot(), Sign.SUM, 0)).drawing());
        assertTrue(both.found() && both.phrases().getFirst().climb().equals(both.phrases().getFirst().reading(Question.HOW_MUCH)), "" + both);
    }

    @Test
    void onlyOrderGrowsLittleByLittle() {
        ChalkDrawing drawing = Lessons.of("climb").steps().getLast().after();
        Mark order = drawing.marks().stream().filter(mark -> mark.sign() == Sign.ORDER).findFirst().orElseThrow();
        assertEquals(CircleReading.Problem.CLIMB_SIGN, CircleReading.of(drawing.without(order).mark(new Mark(order.spot(), Sign.HEAT, 0)).drawing()).trouble().problem());
    }

    @Test
    void theWindowOffersIt() {
        ChalkFunction first = ChalkFunction.FIRST;
        var slot = first.slots().stream().filter(one -> one.question() == Question.WHERE).findFirst().orElseThrow();
        ChalkFunction then = first.choices(slot).stream().filter(choice -> choice.sign() == Sign.CHORD && choice.then().answer(slot) instanceof Answer.Summed).findFirst().orElseThrow().then();
        assertTrue(then.fits());
    }

    @Test
    void aSquareKeepsOrder() {
        NetworkReading reading = NetworkReading.of(Lessons.of("order_square").steps().getLast().after());
        assertTrue(reading.found() && reading.errands().getFirst().keepsOrder(), "" + reading);
    }
}
