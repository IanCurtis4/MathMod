package com.mathmod.solid;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.solid.Overhead.Problem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OverheadTest {
    private static final Node A = new Node(0, 6, 0);
    private static final Node B = new Node(8, 6, 0);
    private static final Node C = new Node(4, 6, 7);
    private static final CircleReading PUSH = new CircleReading(List.of(new Phrase(Kind.PUSH, Spot.CENTER,
            List.of(new Answer.Symbol(Sign.FOES, 0), new Answer.Symbol(Sign.AHEAD, 0), new Answer.Symbol(Sign.IMPULSE, 6)), null)), List.of(), 6.0D, 2.0D, null);

    private static Solid piece(Node... nodes) {
        List<Node> chalk = new ArrayList<>();
        for (int i = 0; i < (nodes.length == 2 ? 1 : nodes.length); i++) {
            chalk.addAll(Node.between(nodes[i], nodes[(i + 1) % nodes.length]));
        }
        return SolidReading.read(List.of(nodes), chalk).solid();
    }

    private static Mark mark(Sign sign, int dots) {
        return new Mark(Spot.CENTER, sign, dots);
    }

    private static Overhead said(Solid solid, Map<Node, Mark> marks) {
        Overhead.Found found = Overhead.read(solid, marks);
        assertEquals(null, found.problem());
        return found.said();
    }

    private static int dots(CircleReading circle) {
        return ((Answer.Symbol) circle.phrases().getFirst().answer(Question.HOW_MUCH)).dots();
    }

    @Test
    void aLighthouseGoesAroundOnceInItsTime() {
        Overhead light = said(piece(A, B, C), Map.of(A, mark(Sign.PART_WAY, 0), C, mark(Sign.TIME, 8)));
        assertEquals(PUSH, light.at(PUSH, 0L));
        assertEquals(List.of(new Frame(64, 16)), light.at(PUSH, 40L).frames());
        assertEquals(List.of(new Frame(64, 48)), light.at(PUSH, 120L).frames());
        assertEquals(PUSH, light.at(PUSH, 160L));
        // the corner does not matter, and neither does a missing time
        assertEquals(light, said(piece(A, B, C), Map.of(B, mark(Sign.PART_WAY, 0))));
    }

    @Test
    void aTurnGoesOnFromWhereItEnded() {
        Overhead quarter = said(piece(A, B, C), Map.of(A, mark(Sign.PART_WAY, 0), B, mark(Sign.TURN_2, 0), C, mark(Sign.TIME, 1)));
        assertEquals(0.25D, quarter.turn(20L), 1.0E-9D);
        assertEquals(0.75D, quarter.turn(60L), 1.0E-9D);
        assertEquals(0.0D, quarter.turn(80L), 1.0E-9D);
    }

    @Test
    void aReachThatBreathesIsNeverMoreThanWhatIsWritten() {
        Overhead breath = said(piece(A, B, C), Map.of(A, mark(Sign.PART_REACH, 0), B, mark(Sign.WAVE, 4), C, mark(Sign.TIME, 2)));
        assertEquals(6.0D, breath.at(PUSH, 0L).until(), 1.0E-9D);
        assertEquals(3.0D, breath.at(PUSH, 20L).until(), 1.0E-9D);
        assertEquals(1.0D, breath.at(PUSH, 20L).from(), 1.0E-9D);
        for (long time = 0L; time < 100L; time++) {
            assertTrue(breath.at(PUSH, time).until() <= PUSH.until());
        }
    }

    @Test
    void aLineGivesAValueThatStays() {
        Overhead half = said(piece(A, B), Map.of(A, mark(Sign.PART_STRENGTH, 0), B, mark(Sign.AMOUNT, 4)));
        assertEquals(3, dots(half.at(PUSH, 7L)));
        assertEquals(half.at(PUSH, 7L), half.at(PUSH, 99L));
        Overhead step = said(piece(A, B, C), Map.of(A, mark(Sign.PART_STRENGTH, 0), B, mark(Sign.STEP, 0), C, mark(Sign.TIME, 2)));
        assertEquals(6, dots(step.at(PUSH, 19L)));
        assertEquals(3, dots(step.at(PUSH, 20L)));
    }

    @Test
    void whatIsWrongIsSaid() {
        Solid triangle = piece(A, B, C);
        assertEquals(Problem.EMPTY, Overhead.read(triangle, Map.of()).problem());
        assertEquals(Problem.NO_PART, Overhead.read(triangle, Map.of(A, mark(Sign.TIME, 3))).problem());
        assertEquals(Problem.TWO_PARTS, Overhead.read(triangle, Map.of(A, mark(Sign.PART_WAY, 0), B, mark(Sign.PART_REACH, 0))).problem());
        Map<Node, Mark> wrong = new HashMap<>(Map.of(A, mark(Sign.PART_REACH, 0), B, mark(Sign.TURN_2, 0)));
        assertEquals(Problem.WRONG_SIGN, Overhead.read(triangle, wrong).problem());
        assertEquals(B, Overhead.read(triangle, wrong).where());
        Node d = new Node(4, 14, 4);
        List<Node> chalk = new ArrayList<>();
        List<Node> four = List.of(A, B, C, d);
        four.forEach(one -> four.forEach(other -> chalk.addAll(one.equals(other) ? List.of() : Node.between(one, other))));
        assertEquals(Problem.NO_FIGURE, Overhead.read(SolidReading.read(four, chalk).solid(), wrong).problem());
    }
}
