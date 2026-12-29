package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A closed piece of nothing but triangles that stands on one edge. Triangles take things somewhere, and an edge is between two
 * parts of a place: its ends name two points, and all that stands between them is what the piece takes. The other nodes say
 * where to, and how it turns on the way. There is no list of such pieces. A tetrahedron on its edge is the smallest one.
 *
 * @param from    the name of one corner of what it takes
 * @param to      the name of the corner across from it
 * @param goal    the name of the point where the middle of its floor comes to stand, or empty to stay
 * @param eighths how far it turns
 * @param how     what the turn goes around
 * @param alongX  true when the edge runs more from west to east. A turn through the fourth axis swaps the ends of that way
 */
public record Carrying(String from, String to, String goal, int eighths, How how, boolean alongX) {
    /** Eighths in a quarter of a turn. */
    private static final int QUARTER = 2;
    private static final int WHOLE = 8;
    private static final double DEGREES = 45.0D;

    public enum How {
        /** Everything by the same angle. */
        TURNS,
        /** Nothing at the floor, all of it at the top. */
        TWISTS,
        /** Around no axis that anybody sees: what was along the edge goes out of the world, and comes back the other way round. */
        OUTSIDE
    }

    public enum Problem {
        /** A node of the edge names no point. */
        NO_CORNER,
        /** Nothing says where to, or how far around. */
        NOTHING_TO_DO,
        /** Two nodes answer the same question. */
        TWICE,
        /** This symbol says nothing here. */
        WRONG_SIGN,
        /** Half in the world and half out of it is nothing that could stand. */
        HALF_OUTSIDE
    }

    /** Either is {@code null}. @param where the node that the problem is about, or {@code null} */
    public record Found(Carrying said, Problem problem, Node where) {
        private static Optional<Found> not(Problem problem, Node where) {
            return Optional.of(new Found(null, problem, where));
        }
    }

    /** Empty for a piece that could never be one. */
    public static Optional<Found> read(Solid solid, Map<Node, Mark> marks) {
        if (solid == null || !solid.closed() || solid.holes() != 0 || solid.rest() != Solid.Rest.EDGE || solid.faces().stream().anyMatch(face -> face.corners() != 3)) {
            return Optional.empty();
        }
        int floor = solid.nodes().first().y();
        List<Node> ends = solid.nodes().stream().filter(node -> node.y() == floor).toList();
        if (ends.size() != 2) {
            return Optional.empty();
        }
        for (Node end : ends) {
            Mark mark = marks.get(end);
            if (mark == null || mark.sign() != Sign.TOWARD) {
                return Found.not(mark == null ? Problem.NO_CORNER : Problem.WRONG_SIGN, end);
            }
        }
        String goal = "";
        int eighths = 0;
        How how = How.TURNS;
        Set<String> said = new HashSet<>();
        for (Node node : solid.nodes()) {
            Mark mark = marks.get(node);
            if (mark == null || ends.contains(node)) {
                continue;
            }
            String question;
            if (mark.sign() == Sign.TOWARD) {
                goal = mark.matter();
                question = "goal";
            } else if (mark.sign().group() == Sign.Group.TURN) {
                eighths = mark.sign().ordinal() - Sign.TURN_0.ordinal();
                question = "turn";
            } else if (mark.sign() == Sign.OUTSIDE || mark.sign() == Sign.PLACE) {
                how = mark.sign() == Sign.OUTSIDE ? How.OUTSIDE : How.TWISTS;
                question = "how";
            } else {
                return Found.not(Problem.WRONG_SIGN, node);
            }
            if (!said.add(question)) {
                return Found.not(Problem.TWICE, node);
            }
        }
        if (goal.isEmpty() && eighths == 0 || how != How.TURNS && eighths == 0) {
            return Found.not(Problem.NOTHING_TO_DO, null);
        }
        if (how == How.OUTSIDE && eighths % QUARTER != 0) {
            return Found.not(Problem.HALF_OUTSIDE, null);
        }
        Node one = ends.get(0);
        Node other = ends.get(1);
        return Optional.of(new Found(new Carrying(marks.get(one).matter(), marks.get(other).matter(), goal, eighths, how,
                Math.abs(one.x() - other.x()) >= Math.abs(one.z() - other.z())), null, null));
    }

    /** What is at this height turns by so many degrees. @param high how many layers there are */
    public double degrees(int layer, int high) {
        return how == How.OUTSIDE ? 0.0D : eighths * DEGREES * (how == How.TURNS ? 1.0D : high < 2 ? 0.0D : layer / (high - 1.0D));
    }

    /** The quarters through the fourth axis, from 0 to 3, when it had these already. An odd one is out of the world. */
    public int outside(int before) {
        return how == How.OUTSIDE ? Math.floorMod(before + eighths / QUARTER, WHOLE / QUARTER) : before;
    }
}
