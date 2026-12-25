package com.mathmod.great;

import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Shape;
import com.mathmod.great.GreatReading.Corner;
import com.mathmod.great.GreatReading.Problem;
import com.mathmod.great.GreatVerb.Question;
import com.mathmod.library.Gives;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GreatReadingTest {
    private static final GreatFigure CLOSED = new GreatFigure(new Shape(4, 1), new Cell(0, -20), Set.of(0, 1, 2, 3));

    /** @param given clockwise from the first corner, {@code null} for an empty one */
    private static GreatReading read(GreatFigure figure, Gives... given) {
        return GreatReading.of(figure, Arrays.stream(given).map(Optional::ofNullable).toList());
    }

    private static List<Question> asked(GreatReading reading) {
        return reading.corners().stream().sorted((one, other) -> one.index() - other.index()).map(Corner::question).toList();
    }

    @Test
    void theRollStartsTheWardWhereverItStands() {
        GreatReading reading = read(CLOSED, Gives.VALUE, Gives.REMAINDER, Gives.PEOPLE, Gives.ACTION);
        assertEquals(Optional.of(GreatVerb.WARD), reading.verb());
        assertEquals(List.of(Question.LEVEL, Question.HOW_LONG, Question.WHO, Question.STATE), asked(reading));
        assertNull(reading.trouble());
    }

    @Test
    void whatIsThereTurnsTheQuestionsBeforeTheRollComes() {
        GreatReading reading = read(CLOSED, Gives.ACTION, null, null, null);
        assertEquals(List.of(Question.STATE, Question.LEVEL, Question.HOW_LONG, Question.WHO), asked(reading));
        assertEquals(Problem.NO_START, reading.trouble().problem());
        assertEquals(3, reading.trouble().corner().index());
        assertEquals(List.of(Question.WHO, Question.STATE, Question.LEVEL, Question.HOW_LONG), asked(read(CLOSED, null, null, null, null)), "and without anything the first corner starts");
    }

    @Test
    void aTriangleIsADrillThatStartsAtItsChest() {
        GreatFigure triangle = new GreatFigure(new Shape(3, 1), new Cell(0, -12), Set.of(0, 1, 2));
        GreatReading reading = read(triangle, Gives.VALUE, Gives.STORE, null);
        assertEquals(Optional.of(GreatVerb.DRILL), reading.verb());
        assertEquals(List.of(Question.WHAT, Question.WHERE_TO, Question.PACE), asked(reading));
        assertNull(reading.trouble());
        assertEquals(Problem.NO_START, read(triangle, null, Gives.VALUE, null).trouble().problem());
    }

    @Test
    void emptyCornersCountAsUsual() {
        assertNull(read(CLOSED, Gives.PEOPLE, null, null, null).trouble());
    }

    @Test
    void aCornerThatGivesSomethingElseIsNamed() {
        GreatReading reading = read(CLOSED, Gives.PEOPLE, Gives.STORE, null, null);
        assertEquals(Problem.WRONG_CORNER, reading.trouble().problem());
        assertEquals(Question.STATE, reading.trouble().corner().question());
        assertEquals(Problem.WRONG_CORNER, read(CLOSED, Gives.PEOPLE, Gives.NOTHING, null, null).trouble().problem(), "chalk that says nothing is not an empty corner");
        assertEquals(Problem.NESTED, read(CLOSED, Gives.PEOPLE, null, Gives.GREAT, null).trouble().problem());
    }

    /** Clockwise from the Chamber: how many, how often and what. */
    @Test
    void aChamberStartsTheNexusWhereverItStands() {
        GreatReading reading = read(CLOSED, Gives.REMAINDER, Gives.VALUE, Gives.STORE, Gives.ACTION);
        assertEquals(Optional.of(GreatVerb.NEXUS), reading.verb());
        assertEquals(List.of(Question.HOW_OFTEN, Question.WHAT, Question.WHERE, Question.HOW_MANY), asked(reading));
        assertNull(reading.trouble());
        assertNull(read(CLOSED, null, Gives.STORE, null, null).trouble(), "the other three can stay empty");
        assertEquals(Problem.WRONG_CORNER, read(CLOSED, Gives.STORE, Gives.PEOPLE, null, null).trouble().problem());
    }

    @Test
    void aFigureWithoutAVerbStillShowsItsCorners() {
        GreatFigure pentagon = new GreatFigure(new Shape(5, 1), new Cell(0, -20), Set.of(0, 1, 2, 3, 4));
        GreatReading reading = read(pentagon, null, Gives.VALUE, null, null, null);
        assertTrue(reading.verb().isEmpty() && reading.corners().size() == 5 && reading.corners().stream().allMatch(corner -> corner.question() == null));
        assertEquals(Problem.NO_VERB, reading.trouble().problem());
    }

    @Test
    void anOpenFigureIsOpenBeforeAnythingElse() {
        assertEquals(Problem.OPEN, read(CLOSED.without(2), Gives.STORE, null, null, null).trouble().problem());
    }
}
