package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.solid.Doorway.Problem;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DoorwayTest {
    private static final Mark STEP = new Mark(Spot.CENTER, Sign.STEP, 0);

    private static Solid solid(List<Node> ring, Node... ends) {
        List<Node> nodes = new java.util.ArrayList<>(ring);
        Set<Node> chalk = new HashSet<>();
        for (int i = 0; i < ring.size(); i++) {
            chalk.addAll(Node.between(ring.get(i), ring.get((i + 1) % ring.size())));
            for (Node end : ends) {
                chalk.addAll(Node.between(ring.get(i), end));
            }
        }
        nodes.addAll(List.of(ends));
        SolidReading reading = SolidReading.read(nodes, chalk);
        assertNotNull(reading.solid(), reading::toString);
        return reading.solid();
    }

    /** An octahedron whose lowest node is there. */
    private static Solid octahedron(int x, int y, int z) {
        return solid(List.of(new Node(x, y + 6, z - 6), new Node(x + 6, y + 6, z), new Node(x, y + 6, z + 6), new Node(x - 6, y + 6, z)), new Node(x, y, z), new Node(x, y + 12, z));
    }

    private static Doorway.Found read(Solid solid, Mark top) {
        return Doorway.read(solid, top == null ? Map.of() : Map.of(solid.nodes().last(), top)).orElseThrow();
    }

    @Test
    void theAddressIsTheFormAndNotThePlace() {
        Doorway one = read(octahedron(0, 1, 0), STEP).said();
        Doorway other = read(octahedron(3, 5, -2), STEP).said();
        assertEquals(one.address(node -> "chalk"), other.address(node -> "chalk"));
        assertNotEquals(one.address(node -> "chalk"), other.address(node -> node.equals(other.low()) ? "diamond" : "chalk"), "what a node is made of counts");
        assertNotEquals(one.address(node -> "chalk"), read(octahedron(0, 1, 0), new Mark(Spot.CENTER, Sign.AMOUNT, 3)).said().address(node -> "chalk"), "and so does the symbol");
        assertNotEquals(read(octahedron(0, 1, 0), new Mark(Spot.CENTER, Sign.AMOUNT, 4)).said().address(node -> "chalk"), read(octahedron(0, 1, 0), new Mark(Spot.CENTER, Sign.AMOUNT, 3)).said().address(node -> "chalk"), "with its dots");
        Solid larger = solid(List.of(new Node(0, 8, -7), new Node(7, 8, 0), new Node(0, 8, 7), new Node(-7, 8, 0)), new Node(0, 1, 0), new Node(0, 15, 0));
        assertNotEquals(one.address(node -> "chalk"), read(larger, STEP).said().address(node -> "chalk"));
    }

    @Test
    void itHasAnInside() {
        Doorway door = read(octahedron(0, 1, 0), STEP).said();
        assertTrue(door.holds(0.0D, 7.0D, 0.0D) && door.holds(2.0D, 6.0D, -2.5D) && door.holds(0.0D, 1.5D, 0.0D));
        assertFalse(door.holds(3.5D, 7.0D, 3.5D) || door.holds(0.0D, 0.5D, 0.0D) || door.holds(0.0D, 20.0D, 0.0D) || door.holds(2.0D, 2.0D, 0.0D));
    }

    @Test
    void anythingThatHalfATurnLeavesTheSameWillDo() {
        Solid sixSides = solid(List.of(new Node(-7, 9, 0), new Node(-4, 9, -6), new Node(4, 9, -6), new Node(7, 9, 0), new Node(4, 9, 6), new Node(-4, 9, 6)), new Node(0, 1, 0), new Node(0, 20, 0));
        assertNotNull(read(sixSides, STEP).said());
        Solid three = solid(List.of(new Node(0, 8, -8), new Node(7, 8, 4), new Node(-7, 8, 4)), new Node(0, 1, 0), new Node(0, 15, 0));
        assertEquals(Problem.NOT_THE_SAME, read(three, STEP).problem());
        Solid flatTop = solid(List.of(new Node(-5, 10, -5), new Node(5, 10, -5), new Node(5, 10, 5), new Node(-5, 10, 5)), new Node(0, 1, 0));
        assertEquals(Problem.NO_TOP, read(flatTop, STEP).problem());
    }

    @Test
    void onlyNodesThatCountStandAroundTheAddress() {
        Solid solid = octahedron(0, 1, 0);
        assertEquals(Problem.NO_ADDRESS, read(solid, null).problem());
        assertEquals(Problem.NO_ADDRESS, read(solid, new Mark(Spot.CENTER, Sign.PLUMB, 0)).problem());
        Map<Node, Mark> marks = new HashMap<>(Map.of(solid.nodes().last(), STEP, new Node(6, 7, 0), new Mark(Spot.CENTER, Sign.PLUMB, 0)));
        assertNotNull(Doorway.read(solid, marks).orElseThrow().said());
        marks.put(new Node(-6, 7, 0), new Mark(Spot.CENTER, Sign.TIME, 2));
        assertEquals(Problem.MIXED, Doorway.read(solid, marks).orElseThrow().problem());
        assertEquals(Optional.empty(), Doorway.read(null, marks));
    }
}
