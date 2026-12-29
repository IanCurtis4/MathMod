package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.solid.Carrying.How;
import com.mathmod.solid.Carrying.Problem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarryingTest {
    private static final Node A = new Node(-4, 2, 0);
    private static final Node B = new Node(4, 2, 0);
    private static final Node C = new Node(0, 10, -4);
    private static final Node D = new Node(0, 10, 4);

    private static Solid solid(Node... nodes) {
        Set<Node> chalk = new HashSet<>();
        for (int i = 0; i < nodes.length; i++) {
            for (int j = i + 1; j < nodes.length; j++) {
                chalk.addAll(Node.between(nodes[i], nodes[j]));
            }
        }
        SolidReading reading = SolidReading.read(new ArrayList<>(List.of(nodes)), chalk);
        assertNotNull(reading.solid(), reading::toString);
        return reading.solid();
    }

    private static Mark to(String name) {
        return new Mark(Spot.CENTER, Sign.TOWARD, 0, name);
    }

    private static Mark mark(Sign sign) {
        return new Mark(Spot.CENTER, sign, 0);
    }

    private static Carrying.Found read(Mark c, Mark d) {
        Map<Node, Mark> marks = new HashMap<>(Map.of(A, to("a"), B, to("b")));
        if (c != null) {
            marks.put(C, c);
        }
        if (d != null) {
            marks.put(D, d);
        }
        return Carrying.read(solid(A, B, C, D), marks).orElseThrow();
    }

    @Test
    void aTetrahedronOnItsEdgeSaysWhatAndWhere() {
        Carrying said = read(to("casa"), mark(Sign.TURN_2)).said();
        assertEquals(new Carrying("a", "b", "casa", 2, How.TURNS, true), said);
        assertEquals(90.0D, said.degrees(0, 5));
        assertEquals(How.TWISTS, read(mark(Sign.PLACE), mark(Sign.TURN_2)).said().how());
        assertEquals(45.0D, read(mark(Sign.PLACE), mark(Sign.TURN_2)).said().degrees(2, 5));
    }

    @Test
    void fourQuartersOutsideAreNothing() {
        Carrying quarter = read(mark(Sign.OUTSIDE), mark(Sign.TURN_2)).said();
        int at = 0;
        for (int i = 1; i <= 4; i++) {
            at = quarter.outside(at);
            assertEquals(i % 4, at);
        }
        assertEquals(3, read(mark(Sign.OUTSIDE), mark(Sign.TURN_4)).said().outside(1));
    }

    @Test
    void theFaultsAreTold() {
        assertEquals(Problem.NOTHING_TO_DO, read(null, null).problem());
        assertEquals(Problem.NOTHING_TO_DO, read(mark(Sign.OUTSIDE), null).problem());
        assertEquals(Problem.TWICE, read(mark(Sign.TURN_1), mark(Sign.TURN_2)).problem());
        assertEquals(Problem.WRONG_SIGN, read(mark(Sign.WAVE), null).problem());
        assertEquals(Problem.HALF_OUTSIDE, read(mark(Sign.OUTSIDE), mark(Sign.TURN_1)).problem());
        assertEquals(Problem.NO_CORNER, Carrying.read(solid(A, B, C, D), Map.of(A, to("a"))).orElseThrow().problem());
    }

    @Test
    void whatStandsOnASideOrAPointIsSomethingElse() {
        assertEquals(Optional.empty(), Carrying.read(solid(new Node(-4, 2, -4), new Node(4, 2, 4), new Node(-4, 2, 4), new Node(-4, 10, -4)), Map.of()));
        assertTrue(Carrying.read(null, Map.of()).isEmpty());
    }
}
