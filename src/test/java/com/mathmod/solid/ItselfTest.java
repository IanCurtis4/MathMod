package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.solid.Itself.Problem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItselfTest {
    private static Mark mark(Sign sign, int dots) {
        return new Mark(Spot.CENTER, sign, dots);
    }

    private static Solid ring(Node... nodes) {
        List<Node> chalk = new ArrayList<>();
        for (int i = 0; i < nodes.length; i++) {
            chalk.addAll(Node.between(nodes[i], nodes[(i + 1) % nodes.length]));
        }
        return solid(List.of(nodes), chalk);
    }

    private static Solid solid(List<Node> nodes, List<Node> chalk) {
        SolidReading reading = SolidReading.read(nodes, chalk);
        assertNotNull(reading.solid(), reading::toString);
        return reading.solid();
    }

    private static Itself all(Solid solid, int dots) {
        Map<Node, Mark> marks = new HashMap<>();
        solid.nodes().forEach(node -> marks.put(node, mark(Sign.ITSELF, dots)));
        return Itself.read(solid, marks).orElseThrow().said();
    }

    private static Solid squareOfEight() {
        return ring(new Node(-6, 5, -6), new Node(0, 5, -6), new Node(6, 5, -6), new Node(6, 5, 0), new Node(6, 5, 6), new Node(0, 5, 6), new Node(-6, 5, 6), new Node(-6, 5, 0));
    }

    /** The corners of a cube and the middles of its edges. */
    private static Solid cubeOfTwenty() {
        List<Node> nodes = new ArrayList<>();
        Set<Node> chalk = new HashSet<>();
        for (int x = -6; x <= 6; x += 6) {
            for (int y = 3; y <= 15; y += 6) {
                for (int z = -6; z <= 6; z += 6) {
                    if ((x == 0 ? 1 : 0) + (y == 9 ? 1 : 0) + (z == 0 ? 1 : 0) < 2) {
                        nodes.add(new Node(x, y, z));
                    }
                }
            }
        }
        for (Node one : nodes) {
            for (Node other : nodes) {
                if (one.compareTo(other) < 0 && Math.abs(one.x() - other.x()) + Math.abs(one.y() - other.y()) + Math.abs(one.z() - other.z()) == 6) {
                    chalk.addAll(Node.between(one, other));
                }
            }
        }
        return solid(nodes, List.copyOf(chalk));
    }

    private static int count(Itself itself, int side, boolean flat) {
        int held = 0;
        for (int x = -side; x <= side; x++) {
            for (int z = -side; z <= side; z++) {
                for (int y = flat ? 0 : -side; y <= (flat ? 0 : side); y++) {
                    held += itself.holds(x, y, z, side) ? 1 : 0;
                }
            }
        }
        return held;
    }

    @Test
    void aSquareOfEightIsACarpetInTheFloor() {
        Itself carpet = all(squareOfEight(), 3);
        assertEquals(27, carpet.side(16.0D));
        assertEquals(9, carpet.side(12.0D));
        assertEquals(512, count(carpet, 27, true));
        assertFalse(carpet.holds(0, 0, 0, 27));
        assertFalse(carpet.holds(4, 0, -4, 27));
        assertTrue(carpet.holds(13, 0, 13, 27));
        assertTrue(carpet.holds(13, -9, 13, 27), "a flat piece says nothing about the height");
    }

    @Test
    void aCubeOfTwentyIsASponge() {
        Itself sponge = all(cubeOfTwenty(), 3);
        assertEquals(20, count(sponge, 3, false));
        assertEquals(400, count(sponge, 9, false));
        assertEquals(8_000, count(sponge, 27, false));
    }

    @Test
    void onlyThePointsOfTheCubeHaveStrength() {
        Solid cube = cubeOfTwenty();
        cube.nodes().forEach(node -> assertEquals(node.x() == 0 || node.y() == 9 || node.z() == 0 ? 0.0D : 2.0D, cube.strength(node), 1.0E-6D));
        assertEquals(16.0D, cube.strength(), 1.0E-6D);
        assertEquals(0, cube.holes());
    }

    @Test
    void otherNodesAreAnotherForm() {
        // Three corners of a square: each half has a quarter without anything.
        Node[] corners = {new Node(-4, 5, -4), new Node(4, 5, -4), new Node(4, 5, 4), new Node(-4, 5, 4)};
        Map<Node, Mark> marks = new HashMap<>();
        for (int i = 0; i < 3; i++) {
            marks.put(corners[i], mark(Sign.ITSELF, 0));
        }
        Itself steps = Itself.read(ring(corners), marks).orElseThrow().said();
        assertEquals(32, steps.side(16.0D));
        assertEquals(243, count(steps, 32, true));
        marks.put(corners[3], mark(Sign.AMOUNT, 2));
        Itself twice = Itself.read(ring(corners), marks).orElseThrow().said();
        assertEquals(9 * 64, count(twice, 32, true), "an amount stops it before");
    }

    @Test
    void whatCannotBeCutEvenlyStillEnds() {
        Node[] corners = {new Node(-4, 5, -4), new Node(4, 5, -4), new Node(4, 5, 4), new Node(-4, 5, 4)};
        Itself mixed = Itself.read(ring(corners), Map.of(corners[0], mark(Sign.ITSELF, 2), corners[2], mark(Sign.ITSELF, 5))).orElseThrow().said();
        assertEquals(33, mixed.side(16.0D));
        assertTrue(count(mixed, 33, true) > 0);
        assertTrue(mixed.holds(0, 0, 0, mixed.side(0.5D)));
    }

    @Test
    void whatIsWrongIsSaid() {
        Solid square = squareOfEight();
        Node first = square.nodes().iterator().next();
        assertTrue(Itself.read(square, Map.of(first, mark(Sign.PART_WAY, 0))).isEmpty());
        Map<Node, Mark> marks = new HashMap<>(Map.of(first, mark(Sign.ITSELF, 0), new Node(6, 5, 6), mark(Sign.WAVE, 0)));
        assertEquals(Problem.MIXED, Itself.read(square, marks).orElseThrow().problem());
        marks.put(new Node(6, 5, 6), mark(Sign.AMOUNT, 1));
        marks.put(new Node(6, 5, 0), mark(Sign.AMOUNT, 1));
        assertEquals(Problem.TWICE, Itself.read(square, marks).orElseThrow().problem());
    }
}
