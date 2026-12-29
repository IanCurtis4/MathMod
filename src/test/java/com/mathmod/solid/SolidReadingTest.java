package com.mathmod.solid;

import com.mathmod.solid.Solid.Fold;
import com.mathmod.solid.Solid.Rest;
import com.mathmod.solid.SolidReading.Fault;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SolidReadingTest {
    private static final double GOLD = (1.0D + Math.sqrt(5.0D)) / 2.0D;

    private final Set<Node> nodes = new HashSet<>();
    private final Set<Node> chalk = new HashSet<>();

    private static Node n(double x, double y, double z) {
        return new Node((int) Math.round(x), (int) Math.round(y), (int) Math.round(z));
    }

    private void edge(Node one, Node other) {
        nodes.add(one);
        nodes.add(other);
        chalk.addAll(Node.between(one, other));
    }

    /** Joins the exact points that are nearest to each other, as in every solid whose edges are all equal. */
    private void equalEdges(List<double[]> points, double size) {
        double shortest = Double.MAX_VALUE;
        for (double[] a : points) {
            for (double[] b : points) {
                if (a != b) {
                    shortest = Math.min(shortest, distance(a, b));
                }
            }
        }
        for (double[] a : points) {
            for (double[] b : points) {
                if (a != b && distance(a, b) < shortest * 1.001D) {
                    edge(n(a[0] * size, a[1] * size, a[2] * size), n(b[0] * size, b[1] * size, b[2] * size));
                }
            }
        }
    }

    private static double distance(double[] a, double[] b) {
        return Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2));
    }

    private static List<double[]> signs(double... point) {
        List<double[]> all = new ArrayList<>();
        for (int bits = 0; bits < 8; bits++) {
            double[] p = {(bits & 1) == 0 ? point[0] : -point[0], (bits & 2) == 0 ? point[1] : -point[1], (bits & 4) == 0 ? point[2] : -point[2]};
            if (all.stream().noneMatch(q -> distance(p, q) < 1.0E-6D)) {
                all.add(p);
            }
        }
        return all;
    }

    /** The point, its mirror images, and the same with x, y and z moved around. */
    private static List<double[]> around(double a, double b, double c) {
        List<double[]> all = new ArrayList<>(signs(a, b, c));
        all.addAll(signs(c, a, b));
        all.addAll(signs(b, c, a));
        return all;
    }

    private Solid solid() {
        chalk.removeAll(nodes);
        SolidReading reading = SolidReading.read(nodes, chalk);
        assertEquals(null, reading.fault(), () -> reading.where().toString());
        return reading.solid();
    }

    private Fault fault() {
        return SolidReading.read(nodes, chalk).fault();
    }

    private static Map<Integer, Long> sides(Solid solid) {
        return solid.faces().stream().collect(Collectors.groupingBy(Face::corners, TreeMap::new, Collectors.counting()));
    }

    private static void closed(Solid solid) {
        assertTrue(solid.closed());
        assertEquals(0, solid.holes());
        assertEquals(16.0D, solid.nodes().stream().mapToDouble(solid::strength).sum(), 1.0E-6D);
    }

    @Test
    void aLineAndAFlatFigureAreReadToo() {
        edge(n(0, 5, -6), n(0, 5, 6));
        assertEquals(0, solid().faces().size());
        assertTrue(solid().flat());
        edge(n(0, 5, 6), n(10, 5, 0));
        edge(n(10, 5, 0), n(0, 5, -6));
        assertEquals(Map.of(3, 1L), sides(solid()));
        assertEquals(Fold.OPEN, solid().fold(solid().edges().iterator().next()));
    }

    @Test
    void theFiveRegularSolidsAreRead() {
        equalEdges(List.of(new double[]{1, 1, 1}, new double[]{1, -1, -1}, new double[]{-1, 1, -1}, new double[]{-1, -1, 1}), 4);
        closed(solid());
        assertEquals(Map.of(3, 4L), sides(solid()));
        clear();
        equalEdges(signs(1, 1, 1), 4);
        closed(solid());
        assertEquals(Map.of(4, 6L), sides(solid()));
        assertEquals(Rest.FACE, solid().rest());
        solid().nodes().forEach(node -> assertEquals(2.0D, solid().strength(node), 1.0E-6D));
        clear();
        equalEdges(around(1, 0, 0), 6);
        closed(solid());
        assertEquals(Map.of(3, 8L), sides(solid()));
        assertEquals(Rest.POINT, solid().rest());
        clear();
        List<double[]> twenty = new ArrayList<>(signs(1, 1, 1));
        twenty.addAll(around(0, 1 / GOLD, GOLD));
        equalEdges(twenty, 5);
        closed(solid());
        assertEquals(Map.of(5, 12L), sides(solid()));
        clear();
        equalEdges(around(0, 1, GOLD), 5);
        closed(solid());
        assertEquals(Map.of(3, 20L), sides(solid()));
        assertEquals(Rest.EDGE, solid().rest());
    }

    private void clear() {
        nodes.clear();
        chalk.clear();
    }

    @Test
    void formsThatNobodyListedAreReadByTheSameRules() {
        equalEdges(around(1, 1, 0), 6);
        closed(solid());
        assertEquals(Map.of(3, 8L, 4, 6L), sides(solid()));
        clear();
        List<double[]> football = new ArrayList<>(around(0, 1, 3 * GOLD));
        football.addAll(around(1, 2 + GOLD, 2 * GOLD));
        football.addAll(around(GOLD, 2, 2 * GOLD + 1));
        equalEdges(football, 4);
        closed(solid());
        assertEquals(Map.of(5, 12L, 6, 20L), sides(solid()));
        clear();
        house();
        closed(solid());
        assertEquals(Map.of(3, 2L, 4, 7L), sides(solid()));
    }

    /** A cube with a roof. The floor under the roof is inside, so it is no side. */
    private void house() {
        int[][] ring = {{0, 0}, {8, 0}, {8, 8}, {0, 8}};
        for (int i = 0; i < 4; i++) {
            int[] a = ring[i];
            int[] b = ring[(i + 1) % 4];
            edge(n(a[0], 0, a[1]), n(b[0], 0, b[1]));
            edge(n(a[0], 8, a[1]), n(b[0], 8, b[1]));
            edge(n(a[0], 0, a[1]), n(a[0], 8, a[1]));
        }
        edge(n(4, 14, 0), n(4, 14, 8));
        for (int z : new int[]{0, 8}) {
            edge(n(0, 8, z), n(4, 14, z));
            edge(n(8, 8, z), n(4, 14, z));
        }
    }

    @Test
    void theFoldOfAnEdgeAndThePlaceOfASideAreRead() {
        house();
        Solid house = solid();
        assertEquals(Fold.OUT, house.fold(new Edge(n(0, 0, 0), n(8, 0, 0))));
        assertEquals(Fold.FLAT, house.fold(new Edge(n(0, 8, 0), n(8, 8, 0))));
        assertEquals(Face.Place.BELOW, house.place(house.read().getFirst()));
        assertEquals(Face.Place.AROUND, house.place(house.read().get(1)));
        // the first one around is the one to the north
        assertTrue(house.read().get(1).nodes().stream().allMatch(node -> node.z() == 0));
    }

    @Test
    void aRingHasAHoleAndNoStrengthLeftOver() {
        int turns = 8;
        double[][] tube = {{14, 0}, {22, 0}, {22, 7}, {14, 7}};
        for (int i = 0; i < turns; i++) {
            for (int j = 0; j < 4; j++) {
                edge(ring(tube[j], i, turns), ring(tube[(j + 1) % 4], i, turns));
                edge(ring(tube[j], i, turns), ring(tube[j], i + 1, turns));
            }
        }
        Solid solid = solid();
        assertTrue(solid.closed());
        assertEquals(Map.of(4, 32L), sides(solid));
        assertEquals(1, solid.holes());
        assertEquals(0.0D, solid.nodes().stream().mapToDouble(solid::strength).sum(), 1.0E-6D);
        assertTrue(solid.edges().stream().anyMatch(edge -> solid.fold(edge) == Fold.IN) || solid.nodes().stream().anyMatch(node -> solid.strength(node) < 0.0D));
    }

    private static Node ring(double[] at, int turn, int turns) {
        double angle = 2.0D * Math.PI * turn / turns;
        return n(at[0] * Math.cos(angle), at[1], at[0] * Math.sin(angle));
    }

    @Test
    void whatIsWrongIsSaidWithItsPlace() {
        assertEquals(Fault.NO_NODES, fault());
        edge(n(0, 0, 0), n(8, 0, 0));
        nodes.add(n(0, 0, 12));
        assertEquals(Fault.LOOSE_NODE, fault());
        chalk.add(n(0, 0, 6));
        SolidReading loose = SolidReading.read(nodes, chalk);
        assertEquals(Fault.LOOSE_CHALK, loose.fault());
        assertEquals(List.of(n(0, 0, 6)), loose.where());
        clear();
        edge(n(0, 0, 0), n(8, 0, 0));
        edge(n(0, 9, 0), n(8, 9, 0));
        assertEquals(Fault.APART, fault());
        clear();
        // a row with a gap is no row
        edge(n(0, 0, 0), n(8, 0, 0));
        chalk.remove(n(4, 0, 0));
        assertEquals(Fault.LOOSE_CHALK, fault());
    }
}
