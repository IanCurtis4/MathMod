package com.mathmod.drawing;

import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.ChalkFunction.Choice;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.guide.Lessons;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceReadTest {
    private static final PlaceRead LINE = new PlaceRead(Sign.HEAT, new Spot(-4.0D, 6.0D), new Spot(4.0D, 6.0D));

    @Test
    void theSumIsWhatIsUnderTheLineTimesItsWidth() {
        assertEquals(32.0D, LINE.sum(spot -> 4.0D).orElseThrow(), 1.0E-9D);
        assertEquals(4, PlaceRead.dots(32.0D));
        assertEquals(40.0D, LINE.sum(spot -> spot.x() > 0.0D ? 6.0D : 4.0D).orElseThrow(), 1.0D);
        // The area under a slope.
        assertEquals(32.0D, LINE.sum(spot -> spot.x() + 4.0D).orElseThrow(), 0.01D);
        assertEquals(8, PlaceRead.dots(1000.0D));
        assertEquals(0, PlaceRead.dots(3.0D));
    }

    /** One block anywhere on the line counts, which wide slices would step over. */
    @Test
    void noBlockIsSteppedOver() {
        for (int block = -3; block <= 3; block++) {
            int hot = block;
            assertEquals(8.0D, LINE.sum(spot -> Math.round(spot.x()) == hot ? 8.0D : 0.0D).orElseThrow(), 2.0D, "at " + block);
        }
    }

    @Test
    void theLessonIsReadAndWrittenAgain() {
        ChalkDrawing drawing = Lessons.of("sum").steps().getLast().after();
        CircleReading circle = CircleReading.of(drawing);
        assertTrue(circle.found(), "" + circle);
        PlaceRead read = circle.phrases().getFirst().reading(Question.HOW_MUCH).orElseThrow();
        assertTrue(read.sums() && read.what() == Sign.HEAT && Math.abs(read.length() - 8.485D) < 0.001D, "" + read);
        assertEquals(new Answer.Summed(read), circle.phrases().getFirst().answer(Question.HOW_MUCH));
        assertTrue(!NetworkReading.of(drawing).speaks());
        ChalkFunction function = ChalkFunction.of(drawing).orElseThrow();
        assertTrue(function.fits());
        Cipher cipher = new Cipher("a", "Soma", "Ada", Optional.empty(), List.of(), function);
        assertEquals(function, CipherText.read(CipherText.of(cipher)).orElseThrow().function());
    }

    @Test
    void theWindowOffersOneForEachReading() {
        ChalkFunction first = ChalkFunction.FIRST;
        var slot = first.slots().stream().filter(one -> one.question() == Question.HOW_MUCH).findFirst().orElseThrow();
        List<Choice> sums = first.choices(slot).stream().filter(choice -> choice.sign() == Sign.SUM).toList();
        assertEquals(5, sums.size());
        ChalkFunction then = sums.getFirst().then();
        assertTrue(then.choices(slot).stream().filter(choice -> choice.sign() == Sign.SUM).filter(Choice::chosen).count() == 1);
        assertTrue(then.choices(slot).stream().anyMatch(choice -> choice.sign() == Sign.IMPULSE && choice.then().fits()), "and back");
    }

    /** A chord and a sum both end in a limit. */
    @Test
    void aChordAndASumShareADrawing() {
        ChalkDrawing path = Lessons.of("path").steps().getLast().after();
        assertTrue(CircleReading.of(path).phrases().getFirst().chord().isPresent());
        ChalkFunction function = ChalkFunction.of(path).orElseThrow();
        var slot = function.slots().stream().filter(one -> one.question() == Question.HOW_MUCH).findFirst().orElseThrow();
        assertTrue(function.choices(slot).stream().anyMatch(choice -> choice.sign() == Sign.SUM));
    }

    @Test
    void aSumWithoutItsLineAndALineWithoutItsSumAreTold() {
        ChalkDrawing whole = Lessons.of("sum").steps().getLast().after();
        for (Sign sign : new Sign[]{Sign.SUM, Sign.HEAT}) {
            Mark gone = whole.marks().stream().filter(mark -> mark.sign() == sign).findFirst().orElseThrow();
            assertEquals(CircleReading.Problem.NO_SUM, CircleReading.of(whole.without(gone)).trouble().problem(), sign.id());
        }
    }
}
