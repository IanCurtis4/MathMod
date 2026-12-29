package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * A closed piece that stands on one point, ends in one point, and is the same after half a turn. Every way into it has another
 * one straight across, so what goes in on one side can come out on the other, also out of another piece that is just like it.
 * An octahedron is the smallest one, and there is no list of them.
 *
 * @param solid where its parts are
 * @param low   the node that it stands on
 * @param top   the node with the symbol of its address
 * @param sign  that symbol
 */
public record Doorway(Solid solid, Node low, Node top, Mark sign) {
    /** Blocks that a node may be away from where half a turn takes the one across, because nodes are whole blocks. */
    private static final double NEAR = 1.01D;
    /** Half of a whole turn seen from a point, which only an inside has more of. */
    private static final double HALF_SIGHT = 2.0D * Math.PI;

    public enum Problem {
        /** It has no single node on top. */
        NO_TOP,
        /** Half a turn makes something else of it. */
        NOT_THE_SAME,
        /** The top has no symbol yet. */
        NO_ADDRESS,
        /** Around it, only nodes with a whole magic say something. */
        MIXED
    }

    /** Either is {@code null}. @param where the node that the problem is about, or {@code null} */
    public record Found(Doorway said, Problem problem, Node where) {
        private static Optional<Found> not(Problem problem, Node where) {
            return Optional.of(new Found(null, problem, where));
        }
    }

    /** Empty for a piece that could never be one: with a hole, open, or on more than a point. */
    public static Optional<Found> read(Solid solid, Map<Node, Mark> marks) {
        if (marks.values().stream().anyMatch(mark -> mark.sign() == Sign.ITSELF)) {
            return Optional.empty();
        }
        if (solid == null || !solid.closed() || solid.holes() != 0 || solid.rest() != Solid.Rest.POINT) {
            return Optional.empty();
        }
        Node low = solid.nodes().first();
        if (solid.nodes().stream().filter(node -> node.y() == low.y()).count() > 1) {
            return Optional.empty();
        }
        int height = solid.nodes().stream().mapToInt(Node::y).max().orElseThrow();
        List<Node> highest = solid.nodes().stream().filter(node -> node.y() == height).toList();
        if (highest.size() > 1) {
            return Found.not(Problem.NO_TOP, null);
        }
        Node top = highest.getFirst();
        for (Node node : solid.nodes()) {
            Vec across = new Vec(2.0D * low.x() - node.x(), node.y(), 2.0D * low.z() - node.z());
            if (solid.nodes().stream().noneMatch(other -> other.vec().minus(across).length() <= NEAR)) {
                return Found.not(Problem.NOT_THE_SAME, node);
            }
        }
        Mark sign = marks.get(top);
        if (sign == null || Overhead.counts(sign.sign()) || sign.sign() == Sign.ITSELF) {
            return Found.not(Problem.NO_ADDRESS, top);
        }
        for (Node node : solid.nodes()) {
            if (node != top && !node.equals(top) && marks.containsKey(node) && !Overhead.counts(marks.get(node).sign())) {
                return Found.not(Problem.MIXED, node);
            }
        }
        return Optional.of(new Found(new Doorway(solid, low, top, sign), null, null));
    }

    /**
     * Two pieces with the same address are one doorway. It says how large it is, what each node is made of and what stands on
     * top, but not where it is.
     *
     * @param matter the block of a node
     */
    public String address(Function<Node, String> matter) {
        StringBuilder address = new StringBuilder(sign.sign().id()).append(sign.dots()).append(sign.matter());
        solid.nodes().forEach(node -> place(address.append('|'), node).append(matter.apply(node)));
        solid.edges().stream().map(edge -> place(place(new StringBuilder("|-"), edge.from()), edge.to()).toString()).sorted().forEach(address::append);
        return address.toString();
    }

    private StringBuilder place(StringBuilder address, Node node) {
        return address.append(node.x() - low.x()).append(',').append(node.y() - low.y()).append(',').append(node.z() - low.z()).append(' ');
    }

    /** True for a point inside. Counted as nodes are, from the middle of the block of the Anchor. */
    public boolean holds(double x, double y, double z) {
        Vec eye = new Vec(x, y, z);
        double sight = 0.0D;
        for (Face face : solid.faces()) {
            Vec first = face.nodes().getFirst().vec().minus(eye);
            for (int i = 1; i + 1 < face.nodes().size(); i++) {
                sight += sight(first, face.nodes().get(i).vec().minus(eye), face.nodes().get(i + 1).vec().minus(eye));
            }
        }
        return Math.abs(sight) > HALF_SIGHT;
    }

    /** How much of all that a point can see a triangle covers. */
    private static double sight(Vec a, Vec b, Vec c) {
        double la = a.length();
        double lb = b.length();
        double lc = c.length();
        return 2.0D * Math.atan2(a.dot(b.cross(c)), la * lb * lc + a.dot(b) * lc + b.dot(c) * la + c.dot(a) * lb);
    }
}
