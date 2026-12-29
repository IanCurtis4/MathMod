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
        assertEquals(new Shoal(Sign.FOES, 7, null, null, 3, 0, null), said);
        assertEquals(new Shoal(Sign.CREATURES, 4, null, null, 0, 0, null), read(mark(Sign.OUTSIDE, 0), mark(Sign.CREATURES, 0)).said());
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

    @Test
    void aSecondSquareSaysWhoStays() {
        List<Node> top = List.of(new Node(6, 7, 0), new Node(0, 7, 6), new Node(-6, 7, 0), new Node(0, 7, -6));
        List<Node> nodes = new ArrayList<>(BASE);
        nodes.addAll(top);
        List<Node> chalk = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            chalk.addAll(Node.between(BASE.get(i), BASE.get((i + 1) % 4)));
            chalk.addAll(Node.between(top.get(i), top.get((i + 1) % 4)));
        }
        // Each upper corner stands over the middle of a side.
        int[][] under = {{1, 2}, {2, 3}, {3, 0}, {0, 1}};
        for (int i = 0; i < 4; i++) {
            for (int j : under[i]) {
                chalk.addAll(Node.between(top.get(i), BASE.get(j)));
            }
        }
        Solid solid = SolidReading.read(nodes, chalk).solid();
        Map<Node, Mark> marks = new HashMap<>(Map.of(BASE.get(0), mark(Sign.OUTSIDE, 0), BASE.get(1), mark(Sign.WORKING, 0), BASE.get(2), mark(Sign.AMOUNT, 7)));
        assertEquals(Shoal.Problem.NO_STAY, Shoal.read(solid, marks).orElseThrow().problem());
        marks.put(top.get(3), mark(Sign.CREATURES, 0));
        assertEquals(Shoal.Problem.NOT_ALIKE, Shoal.read(solid, marks).orElseThrow().problem());
        marks.put(top.get(3), mark(Sign.WORKING, 0));
        assertEquals(new Shoal(Sign.WORKING, 7, null, null, 0, 0, new Shoal.Stays(Sign.WORKING, 1, "")), Shoal.read(solid, marks).orElseThrow().said());
        marks.put(top.get(0), new Mark(Spot.CENTER, Sign.TOWARD, 0, "forja"));
        marks.put(top.get(1), mark(Sign.AMOUNT, 2));
        assertEquals(new Shoal.Stays(Sign.WORKING, 2, "forja"), Shoal.read(solid, marks).orElseThrow().said().stays());
        marks.remove(BASE.get(0));
        assertEquals(Shoal.Problem.NO_WAY, Shoal.read(solid, marks).orElseThrow().problem());
    }

    @Test
    void eachHalfComesNearerToLight() {
        Shoal once = read(mark(Sign.OUTSIDE, 0), mark(Sign.CREATURES, 0), mark(Sign.REFINE, 0), mark(Sign.AMOUNT, 7)).said();
        Shoal twice = read(mark(Sign.OUTSIDE, 0), mark(Sign.CREATURES, 0), mark(Sign.REFINE, 0), mark(Sign.AMOUNT, 7), mark(Sign.REFINE, 0)).said();
        assertEquals(7.5D, 8.0D * once.speed(once.dots()), 1.0E-9D);
        assertEquals(7.75D, 8.0D * twice.speed(twice.dots()), 1.0E-9D);
        assertEquals(0.25D, Shoal.pace(twice.speed(7)), 2.0E-3D);
        assertEquals(0.0D, twice.speed(0));
    }

    @Test
    void aPlaceThatTravelsGetsShorterAsItsClockGetsSlower() {
        Shoal said = read(mark(Sign.OUTSIDE, 0), mark(Sign.PLACE, 0), mark(Sign.AMOUNT, 7)).said();
        assertEquals(Sign.PLACE, said.who());
        assertEquals(1.0D, said.stretch(said.speed(7)) * Shoal.pace(said.speed(7)), 1.0E-9D);
        assertEquals(2.066D, said.stretch(said.speed(7)), 0.001D);
        Shoal stays = new Shoal(Sign.PLACE, 7, null, null, 0, 0, new Shoal.Stays(Sign.PLACE, 1, ""));
        assertEquals(0.484D, stays.stretch(stays.speed(7)), 0.001D);
    }
}
