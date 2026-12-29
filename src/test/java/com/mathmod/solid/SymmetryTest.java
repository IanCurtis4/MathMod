package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SymmetryTest {
    private static final Mark PUSH = new Mark(Spot.CENTER, Sign.CIPHER, 0, "push");
    private static final Mark HEAL = new Mark(Spot.CENTER, Sign.CIPHER, 0, "heal");

    private static Solid box(int x, int y, int z) {
        Set<Node> nodes = new HashSet<>();
        Set<Node> chalk = new HashSet<>();
        for (int bits = 0; bits < 8; bits++) {
            nodes.add(corner(bits, x, y, z));
            for (int bit = 1; bit < 8; bit *= 2) {
                if ((bits & bit) == 0) {
                    chalk.addAll(Node.between(corner(bits, x, y, z), corner(bits | bit, x, y, z)));
                }
            }
        }
        return SolidReading.read(nodes, chalk).solid();
    }

    private static Node corner(int bits, int x, int y, int z) {
        return new Node((bits & 1) * x, 4 + (bits >> 1 & 1) * y, (bits >> 2 & 1) * z);
    }

    private static List<Integer> sizes(Solid solid, Map<Node, Mark> marks) {
        return Symmetry.choirs(solid, Symmetry.turns(solid), marks).stream().map(Set::size).sorted().toList();
    }

    private static Map<Node, Mark> all(Solid solid, Mark mark) {
        return solid.nodes().stream().collect(Collectors.toMap(node -> node, node -> mark, (one, other) -> one, HashMap::new));
    }

    @Test
    void aCubeHasTwentyFourTurnsAndABoxHasFewer() {
        assertEquals(24, Symmetry.turns(box(8, 8, 8)).size());
        assertEquals(8, Symmetry.turns(box(8, 16, 8)).size());
        assertEquals(4, Symmetry.turns(box(8, 12, 16)).size());
        assertEquals(List.of(4, 4), sizes(box(8, 12, 16), Map.of()));
    }

    @Test
    void theWidestBallHasSixty() {
        double gold = (1.0D + Math.sqrt(5.0D)) / 2.0D;
        double[][] twelve = new double[12][];
        int at = 0;
        for (int axis = 0; axis < 3; axis++) {
            for (int bits = 0; bits < 4; bits++) {
                double[] point = new double[3];
                point[(axis + 1) % 3] = (bits & 1) == 0 ? 5 : -5;
                point[(axis + 2) % 3] = ((bits & 2) == 0 ? 5 : -5) * gold;
                twelve[at++] = point;
            }
        }
        Set<Node> nodes = new HashSet<>();
        Set<Node> chalk = new HashSet<>();
        for (double[] one : twelve) {
            for (double[] other : twelve) {
                double away = Math.sqrt(Math.pow(one[0] - other[0], 2) + Math.pow(one[1] - other[1], 2) + Math.pow(one[2] - other[2], 2));
                if (one != other && away < 10.1D) {
                    nodes.add(node(one));
                    chalk.addAll(Node.between(node(one), node(other)));
                }
            }
        }
        Solid solid = SolidReading.read(nodes, chalk).solid();
        assertEquals(60, Symmetry.turns(solid).size());
        assertEquals(List.of(12), sizes(solid, Map.of()));
    }

    private static Node node(double[] at) {
        return new Node((int) Math.round(at[0]), 20 + (int) Math.round(at[1]), (int) Math.round(at[2]));
    }

    @Test
    void anotherMagicSplitsTheChoir() {
        Solid cube = box(8, 8, 8);
        Map<Node, Mark> marks = all(cube, PUSH);
        assertEquals(List.of(8), sizes(cube, marks));
        marks.put(cube.nodes().first(), HEAL);
        assertEquals(List.of(1, 1, 3, 3), sizes(cube, marks));
        cube.nodes().stream().filter(node -> node.y() == 4).forEach(node -> marks.put(node, HEAL));
        assertEquals(List.of(4, 4), sizes(cube, marks));
    }

    @Test
    void aChoirIsStrongerThanItsVoicesAlone() {
        Solid cube = box(8, 8, 8);
        Singing.Voice together = Singing.read(cube, all(cube, PUSH)).orElseThrow().voices().firstEntry().getValue();
        double gain = Singing.gain(together.choir(), 0.5D, 4.0D);
        assertEquals(2.5D, gain, 1.0E-9D);
        assertEquals(2, together.alone(6));
        assertEquals(5, together.together(6, gain));
        Map<Node, Mark> marks = all(cube, PUSH);
        marks.put(cube.nodes().first(), HEAL);
        assertTrue(Singing.read(cube, marks).orElseThrow().voices().values().stream().allMatch(voice -> voice.together(6, Singing.gain(voice.choir(), 0.5D, 4.0D)) < 5));
        assertEquals(1.0D, Singing.gain(1, 0.5D, 4.0D), 1.0E-9D);
        assertEquals(4.0D, Singing.gain(120, 0.5D, 4.0D), 1.0E-9D);
        marks.put(cube.nodes().first(), new Mark(Spot.CENTER, Sign.TIME, 0));
        assertTrue(Singing.read(cube, marks).isEmpty(), "a symbol makes it another piece");
    }
}
