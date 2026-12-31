package com.mathmod.solid;

import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.solid.Rewriting.Problem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RewritingTest {
    private static final List<Node> SIX = List.of(new Node(-6, 5, 0), new Node(-3, 5, -5), new Node(3, 5, -5), new Node(6, 5, 0), new Node(3, 5, 5), new Node(-3, 5, 5));
    private static final ChalkFunction LIFT = new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER,
            List.of(new Answer.Symbol(Sign.FOES, 0), new Answer.Symbol(Sign.UP, 0), new Answer.Symbol(Sign.IMPULSE, 6)), null)), List.of(), 5.0D, 0.0D, Optional.empty());

    private static Rewriting.Found read(Map<Node, Mark> marks) {
        List<Node> chalk = new ArrayList<>();
        for (int i = 0; i < SIX.size(); i++) {
            chalk.addAll(Node.between(SIX.get(i), SIX.get((i + 1) % SIX.size())));
        }
        SolidReading reading = SolidReading.read(SIX, chalk);
        assertEquals(null, reading.fault(), () -> reading.toString());
        return Rewriting.read(reading.solid(), marks).orElseThrow();
    }

    private static Mark mark(Sign sign, int dots) {
        return new Mark(Spot.CENTER, sign, dots);
    }

    @Test
    void theNodeAcrossAnswers() {
        Rewriting said = read(Map.of(SIX.get(0), mark(Sign.PART_WAY, 0), SIX.get(3), mark(Sign.AWAY, 0), SIX.get(4), mark(Sign.PART_STRENGTH, 0), SIX.get(1), mark(Sign.AMOUNT, 2),
                SIX.get(2), mark(Sign.PART_REACH, 0), SIX.get(5), mark(Sign.PLUMB, 0))).said();
        ChalkFunction next = said.of(LIFT, node -> node.equals(SIX.get(5)) ? OptionalInt.of(3) : OptionalInt.empty()).orElseThrow();
        Phrase phrase = next.phrases().getFirst();
        assertEquals(Sign.AWAY, phrase.where());
        assertEquals(new Answer.Symbol(Sign.IMPULSE, 2), phrase.answer(Question.HOW_MUCH));
        assertEquals(Sign.FOES, phrase.who());
        assertEquals(3.0D, next.until());
        assertTrue(next.fits());
        assertTrue(said.of(LIFT, node -> OptionalInt.of(0)).isEmpty(), "nothing can be drawn with 0 dots");
        assertTrue(said.of(LIFT, node -> OptionalInt.empty()).isEmpty());
    }

    @Test
    void whomItIsForCanBeWrittenAgain() {
        ChalkFunction next = read(Map.of(SIX.get(0), mark(Sign.CREATURES, 0), SIX.get(3), mark(Sign.PART_WHO, 0))).said().of(LIFT, node -> OptionalInt.empty()).orElseThrow();
        assertEquals(Sign.CREATURES, next.phrases().getFirst().who());
    }

    @Test
    void whatChangesNothingIsNotWritten() {
        assertTrue(read(Map.of(SIX.get(0), mark(Sign.PART_WAY, 0), SIX.get(3), mark(Sign.UP, 0))).said().of(LIFT, node -> OptionalInt.empty()).isEmpty());
        assertTrue(read(Map.of(SIX.get(0), mark(Sign.TIME, 0), SIX.get(3), mark(Sign.AMOUNT, 3))).said().of(LIFT, node -> OptionalInt.empty()).isEmpty(), "a push has no time");
    }

    @Test
    void whatIsWrongIsSaid() {
        assertEquals(Problem.EMPTY, read(Map.of()).problem());
        assertEquals(Problem.HALF, read(Map.of(SIX.get(0), mark(Sign.PART_WAY, 0), SIX.get(1), mark(Sign.UP, 0))).problem());
        assertEquals(Problem.NO_PAIR, read(Map.of(SIX.get(0), mark(Sign.PART_WAY, 0), SIX.get(3), mark(Sign.AMOUNT, 2))).problem());
        assertEquals(Problem.TWICE, read(Map.of(SIX.get(0), mark(Sign.PART_WAY, 0), SIX.get(3), mark(Sign.UP, 0), SIX.get(1), mark(Sign.AWAY, 0), SIX.get(4), mark(Sign.PART_WAY, 0))).problem());
    }

    @Test
    void theNextNameIsAnotherOne() {
        assertEquals("Erguer 2", PlaceGlyph.next("Erguer"));
        assertEquals("Erguer 10", PlaceGlyph.next("Erguer 9"));
        assertEquals("abcdefghijklmnop 2", PlaceGlyph.next("abcdefghijklmnopqr"));
    }
}
