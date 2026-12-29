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
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class RoomsTest {
    private static final int SIZE = 6;
    private static final int[][] WAYS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    /** The outside of some cubes that stand together. */
    private static Solid cubes(int[]... places) {
        Set<List<Integer>> full = new HashSet<>();
        for (int[] place : places) {
            full.add(List.of(place[0], place[1], place[2]));
        }
        Set<Node> nodes = new TreeSet<>();
        Set<Node> chalk = new TreeSet<>();
        for (int[] at : places) {
            for (int[] way : WAYS) {
                if (full.contains(List.of(at[0] + way[0], at[1] + way[1], at[2] + way[2]))) {
                    continue;
                }
                int axis = way[0] != 0 ? 0 : way[1] != 0 ? 1 : 2;
                Node[] corners = new Node[4];
                int[][] square = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
                for (int i = 0; i < 4; i++) {
                    int[] corner = at.clone();
                    corner[axis] += way[axis] > 0 ? 1 : 0;
                    corner[(axis + 1) % 3] += square[i][0];
                    corner[(axis + 2) % 3] += square[i][1];
                    corners[i] = new Node(corner[0] * SIZE, 2 + corner[1] * SIZE, corner[2] * SIZE);
                }
                for (int i = 0; i < 4; i++) {
                    nodes.add(corners[i]);
                    chalk.addAll(Node.between(corners[i], corners[(i + 1) % 4]));
                }
            }
        }
        SolidReading reading = SolidReading.read(nodes, chalk);
        assertNotNull(reading.solid(), () -> String.valueOf(reading.fault()));
        return reading.solid();
    }

    /** Straight on from the middle of the first room, and how many rooms until it is there again, looking the same way. */
    private static int straight(Rooms rooms) {
        Rooms.At at = rooms.at(15);
        double x = 0.5D;
        double z = 0.5D;
        double wayX = 1.0D;
        double wayZ = 0.0D;
        for (int doors = 0; doors < 100; ) {
            x += wayX * 0.25D;
            z += wayZ * 0.25D;
            Rooms.Step step = at.step(x, z, wayX, wayZ);
            if (step != null) {
                assertEquals(rooms.doors().get(step.from()), step.to());
                x = step.x();
                z = step.z();
                assertNull(at.step(x, z, step.wayX(), step.wayZ()), "nobody goes back at once");
                double turned = Math.toRadians(step.turned());
                assertEquals(step.wayX(), wayX * Math.cos(turned) - wayZ * Math.sin(turned), 1.0E-6D, "eyes turn as the way does");
                wayX = step.wayX();
                wayZ = step.wayZ();
                doors++;
            } else if (doors > 0 && Math.abs(x - 0.5D) < 0.1D && Math.abs(z - 0.5D) < 0.1D && wayX > 0.9D) {
                return doors;
            }
        }
        return -1;
    }

    @Test
    void aroundACubeThreeRoomsMeetAndStraightOnComesBack() {
        Rooms rooms = Rooms.of(cubes(new int[]{0, 0, 0}));
        assertEquals(6, rooms.count());
        assertArrayEquals(new int[]{3, 3}, rooms.corners());
        assertEquals(4, straight(rooms));
        assertEquals(rooms, Rooms.parse(rooms.text()));
        rooms.doors().forEach(door -> assertEquals(door, rooms.doors().get(rooms.doors().get(door))));
    }

    @Test
    void inTheInnerCornerOfAnAngleFiveRoomsMeet() {
        Rooms rooms = Rooms.of(cubes(new int[]{0, 0, 0}, new int[]{1, 0, 0}, new int[]{0, 0, 1}));
        assertEquals(14, rooms.count());
        assertArrayEquals(new int[]{3, 5}, rooms.corners());
    }

    @Test
    void aRingIsWalkedOnTooAndSaysNoFormula() {
        int[][] ring = {{0, 0, 0}, {1, 0, 0}, {2, 0, 0}, {0, 0, 1}, {2, 0, 1}, {0, 0, 2}, {1, 0, 2}, {2, 0, 2}};
        Solid solid = cubes(ring);
        assertEquals(1, solid.holes());
        Node one = solid.nodes().last();
        Node other = solid.nodes().stream().filter(node -> node.y() == one.y() && !node.equals(one)).findFirst().orElseThrow();
        Map<Node, Mark> marks = new HashMap<>(Map.of(one, new Mark(Spot.CENTER, Sign.OUTSIDE, 0)));
        assertEquals(true, WorldCube.read(solid, marks).isEmpty());
        marks.put(other, new Mark(Spot.CENTER, Sign.PLACE, 0));
        WorldCube said = WorldCube.read(solid, marks).orElseThrow().said();
        assertEquals(32, said.rooms().count());
        assertEquals(said, WorldCube.parse(said.text()));
        marks.put(solid.nodes().first(), new Mark(Spot.CENTER, Sign.WAVE, 0));
        assertEquals(WorldCube.Problem.WRONG_SIGN, WorldCube.read(solid, marks).orElseThrow().problem());
    }

    @Test
    void aRoomHasFourDoorsAndNobodyFallsBetweenThem() {
        Rooms.At at = Rooms.of(cubes(new int[]{0, 0, 0})).at(15);
        assertEquals(Rooms.FLOOR, at.top(0, 0));
        assertEquals(Rooms.Part.NOTHING, at.part(8, Rooms.FLOOR + 1, 0));
        assertEquals(Rooms.Part.VEIL, at.part(9, Rooms.FLOOR + 1, 0));
        assertEquals(Rooms.Part.MATTER, at.part(8, Rooms.FLOOR, 0));
        assertEquals(Rooms.Part.FRAME, at.part(8, Rooms.FLOOR + 1, 2));
        assertEquals(Rooms.Part.MATTER, at.part(8, Rooms.FLOOR + 1, 5));
        assertEquals(Rooms.Part.NOTHING, at.part(15, Rooms.FLOOR, 0));
    }
}
