package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShoalTest {
    private static final Node TOP = new Node(0, 8, 0);
    private static final List<Node> BASE = List.of(new Node(-4, 2, -4), new Node(4, 2, -4), new Node(4, 2, 4), new Node(-4, 2, 4));

    private static Mark mark(Sign sign, int dots) {
        return new Mark(Spot.CENTER, sign, dots);
    }

    private static Solid pyramid(List<Node> base) {
        List<Node> nodes = new ArrayList<>(base);
        nodes.add(TOP);
        List<Node> chalk = new ArrayList<>();
        for (int i = 0; i < base.size(); i++) {
            chalk.addAll(Node.between(base.get(i), base.get((i + 1) % base.size())));
            chalk.addAll(Node.between(base.get(i), TOP));
        }
        return SolidReading.read(nodes, chalk).solid();
    }

    private static Shoal.Found read(Mark top, Mark... base) {
        Map<Node, Mark> marks = new HashMap<>();
        if (top != null) {
            marks.put(TOP, top);
        }
        for (int i = 0; i < base.length; i++) {
            marks.put(BASE.get(i), base[i]);
        }
        return Shoal.read(pyramid(BASE), marks).orElseThrow();
    }

    @Test
    void aPyramidSaysWhoAndHowFastFromAnyCorner() {
        Shoal said = read(mark(Sign.OUTSIDE, 0), mark(Sign.TIME, 3), mark(Sign.FOES, 0), mark(Sign.AMOUNT, 7)).said();
        assertEquals(new Shoal(Sign.FOES, 7, null, null, 3), said);
        assertEquals(new Shoal(Sign.CREATURES, 4, null, null, 0), read(mark(Sign.OUTSIDE, 0), mark(Sign.CREATURES, 0)).said());
        Shoal counts = read(mark(Sign.OUTSIDE, 0), mark(Sign.CREATURES, 0), mark(Sign.PLUMB, 0)).said();
        assertEquals(BASE.get(1), counts.heard());
    }

    @Test
    void itSaysWhatIsWrong() {
        assertEquals(Shoal.Problem.NO_WAY, read(null, mark(Sign.CREATURES, 0)).problem());
        assertEquals(Shoal.Problem.WRONG_SIGN, read(mark(Sign.UP, 0), mark(Sign.CREATURES, 0)).problem());
        assertEquals(Shoal.Problem.NO_WHO, read(mark(Sign.OUTSIDE, 0)).problem());
        assertEquals(Shoal.Problem.LIGHT, read(mark(Sign.OUTSIDE, 0), mark(Sign.CREATURES, 0), mark(Sign.AMOUNT, 8)).problem());
        assertEquals(Shoal.Problem.TWICE, read(mark(Sign.OUTSIDE, 0), mark(Sign.CREATURES, 0), mark(Sign.FOES, 0)).problem());
        assertEquals(Shoal.Problem.WRONG_SIGN, read(mark(Sign.OUTSIDE, 0), mark(Sign.CREATURES, 0), mark(Sign.WAVE, 0)).problem());
    }

    @Test
    void onlyASquareKeepsThem() {
        assertTrue(Shoal.read(pyramid(List.of(new Node(-4, 2, -4), new Node(4, 2, -4), new Node(0, 2, 4))), Map.of()).isEmpty());
    }

    @Test
    void theNumbersAreThoseOfTheProposal() {
        assertEquals(0.866D, Shoal.pace(0.5D), 1.0E-3D);
        assertEquals(0.484D, Shoal.pace(7.0D / 8.0D), 1.0E-3D);
        assertEquals(3.9D, Shoal.energy(7.0D / 8.0D) * 3.66D, 0.05D);
        assertEquals(6.4D, 8.0D * Shoal.together(0.5D, 0.5D), 1.0E-9D);
        assertTrue(Shoal.together(0.99D, 0.99D) < 1.0D);
    }
}
