package com.mathmod.solid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The surface of a piece of squares, to be walked on. Each square is a room and each edge a door between two of them, so how many
 * rooms there are around a corner is how many squares the piece has there. Nothing is bent: every room is an ordinary square.
 *
 * @param doors for side s of room r, at r * 4 + s, the same number of the side that it leads to
 */
public record Rooms(List<Integer> doors) {
    public static final int SIDES = 4;
    /** Blocks from the floor to the glass above it. */
    public static final int ROOF = 8;
    /** Where the floor is. */
    public static final int FLOOR = 64;
    private static final int DOOR_HEIGHT = 3;
    /** The door is as wide as the middle and one block on each side of it. */
    private static final int DOOR_HALF = 1;
    private static final int GAP = 16;
    private static final int ROW = 16;
    /** Out of the room for each side, going around with the sides. */
    private static final int[][] OUT = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};

    /** What a room has at a place. */
    public enum Part {
        NOTHING, MATTER, GLASS, VEIL, FRAME
    }

    /** A place on the floor plan and a way, which the step through a door both changes. */
    public record Step(double x, double z, double wayX, double wayZ, int from, int to) {
        /** Degrees that whoever goes has to turn to go straight on. */
        public float turned() {
            return yaw(-OUT[to % SIDES][0], -OUT[to % SIDES][1]) - yaw(OUT[from % SIDES][0], OUT[from % SIDES][1]);
        }

        private static float yaw(int x, int z) {
            return (float) Math.toDegrees(Math.atan2(-x, z));
        }
    }

    public Rooms {
        doors = List.copyOf(doors);
    }

    /** For a closed piece of squares alone. */
    public static Rooms of(Solid solid) {
        List<Face> faces = solid.faces();
        List<Integer> doors = new ArrayList<>();
        for (Face face : faces) {
            for (int side = 0; side < SIDES; side++) {
                doors.add(across(faces, face.nodes().get(side), face.nodes().get((side + 1) % SIDES)));
            }
        }
        return new Rooms(doors);
    }

    /** The other square with that edge goes along it the other way. */
    private static int across(List<Face> faces, Node from, Node to) {
        for (int room = 0; room < faces.size(); room++) {
            List<Node> nodes = faces.get(room).nodes();
            for (int side = 0; side < SIDES; side++) {
                if (nodes.get(side).equals(to) && nodes.get((side + 1) % SIDES).equals(from)) {
                    return room * SIDES + side;
                }
            }
        }
        throw new IllegalArgumentException("A closed piece has two sides at each edge");
    }

    public int count() {
        return doors.size() / SIDES;
    }

    /** Rooms around the corner where a side begins. */
    public int around(int door) {
        int rooms = 0;
        int at = door;
        do {
            at = doors.get(at);
            at = at - at % SIDES + (at + 1) % SIDES;
            rooms++;
        } while (at != door);
        return rooms;
    }

    /** The fewest and the most rooms around any corner. */
    public int[] corners() {
        int[] all = java.util.stream.IntStream.range(0, doors.size()).map(this::around).sorted().toArray();
        return new int[]{all[0], all[all.length - 1]};
    }

    /** Both sides of a door have the same number. */
    public int door(int side) {
        return Math.min(side, doors.get(side));
    }

    /** Where rooms of one size are. The middle of the first one is at nothing. */
    public At at(int side) {
        return new At(this, side, side / 2);
    }

    public record At(Rooms rooms, int side, int half) {
        private int pitch() {
            return side + 2 + GAP;
        }

        private int middleX(int room) {
            return room % ROW * pitch();
        }

        private int middleZ(int room) {
            return room / ROW * pitch();
        }

        /** The room around a column, with its walls and what is behind the doors, or -1. */
        private int room(int x, int z) {
            int column = Math.floorDiv(x + half + 2, pitch());
            int row = Math.floorDiv(z + half + 2, pitch());
            int room = row * ROW + column;
            return column < 0 || column >= ROW || row < 0 || room >= rooms.count() || Math.abs(x - middleX(room)) > half + 2 || Math.abs(z - middleZ(room)) > half + 2 ? -1 : room;
        }

        public Part part(int x, int y, int z) {
            int room = room(x, z);
            if (room < 0 || y < FLOOR || y > FLOOR + ROOF) {
                return Part.NOTHING;
            }
            int side = sideOf(x - middleX(room), z - middleZ(room));
            int out = side < 0 ? 0 : out(side, x - middleX(room), z - middleZ(room)) - half;
            int along = side < 0 ? 0 : Math.abs(OUT[side][0] == 0 ? x - middleX(room) : z - middleZ(room));
            boolean door = side >= 0 && along <= DOOR_HALF && y > FLOOR && y <= FLOOR + DOOR_HEIGHT;
            if (out == 2) {
                return door ? Part.VEIL : Part.NOTHING;
            }
            if (y == FLOOR) {
                return Part.MATTER;
            }
            if (out == 1) {
                return door ? Part.NOTHING : along <= DOOR_HALF + 1 && y <= FLOOR + DOOR_HEIGHT + 1 ? Part.FRAME : Part.MATTER;
            }
            return y == FLOOR + ROOF ? Part.GLASS : Part.NOTHING;
        }

        /** The number of the door that a frame is around. */
        public int doorAt(int x, int z) {
            int room = room(x, z);
            return rooms.door(room * SIDES + sideOf(x - middleX(room), z - middleZ(room)));
        }

        /** The wall that a column belongs to, or -1 inside. */
        private int sideOf(int x, int z) {
            for (int side = 0; side < SIDES; side++) {
                if (out(side, x, z) > half) {
                    return side;
                }
            }
            return -1;
        }

        private static int out(int side, int x, int z) {
            return OUT[side][0] * x + OUT[side][1] * z;
        }

        /** The highest block to stand on, or -1. */
        public int top(int x, int z) {
            return part(x, FLOOR + 1, z) == Part.NOTHING && part(x, FLOOR, z) == Part.MATTER ? FLOOR : -1;
        }

        /** Where somebody comes out who is past the middle of a wall, or {@code null} for everybody else. */
        public Step step(double x, double z, double wayX, double wayZ) {
            int room = room((int) Math.floor(x), (int) Math.floor(z));
            if (room < 0) {
                return null;
            }
            double dx = x - middleX(room) - 0.5D;
            double dz = z - middleZ(room) - 0.5D;
            double wall = half + 1.0D;
            for (int side = 0; side < SIDES; side++) {
                int[] out = OUT[side];
                double past = out[0] * dx + out[1] * dz - wall;
                // The way along a side is a quarter of a turn from the way out of it.
                double along = out[1] * dx - out[0] * dz;
                if (past > 0.0D && past < 1.5D && Math.abs(along) <= DOOR_HALF + 0.5D) {
                    int from = room * SIDES + side;
                    int to = rooms.doors.get(from);
                    int[] other = OUT[to % SIDES];
                    double away = out[0] * wayX + out[1] * wayZ;
                    double on = out[1] * wayX - out[0] * wayZ;
                    double at = wall - past;
                    return new Step(middleX(to / SIDES) + 0.5D + other[0] * at - other[1] * along, middleZ(to / SIDES) + 0.5D + other[1] * at + other[0] * along,
                            -other[0] * away - other[1] * on, -other[1] * away + other[0] * on, from, to);
                }
            }
            return null;
        }
    }

    String text() {
        return doors.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    static Rooms parse(String text) {
        return new Rooms(Arrays.stream(text.split(",")).map(Integer::valueOf).toList());
    }
}
