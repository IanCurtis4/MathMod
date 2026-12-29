package com.mathmod.solid;

import com.mathmod.solid.Face.Place;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;

/**
 * What a piece in the air is: its nodes, the rows between them and its flat sides. There is no list of known forms. A flat
 * figure is one with a single side, and a line is one with none.
 */
public record Solid(SortedSet<Node> nodes, Set<Edge> edges, List<Face> faces) {
    /** Points of strength of a whole turn, the scale of all chalk. */
    private static final double TURN = 8.0D;
    /** How much of a side has to look up or down, so that it is not one around. */
    private static final double STEEP = 0.9D;
    /** The sine of the least fold that is not flat. */
    private static final double FLAT = 0.17D;

    /** How two sides meet at an edge. */
    public enum Fold {
        /** And then. */
        OUT,
        /** At once. */
        FLAT,
        /** Without. */
        IN,
        /** Only one side is there. */
        OPEN
    }

    /** What a piece stands on. */
    public enum Rest {
        FACE, EDGE, POINT
    }

    /** True when every edge has two sides, so that there is an inside. */
    public boolean closed() {
        return !faces.isEmpty() && edges.stream().allMatch(edge -> sidesOf(edge).size() == 2);
    }

    public boolean flat() {
        return faces.size() <= 1;
    }

    public List<Face> sidesOf(Edge edge) {
        return faces.stream().filter(face -> face.goes(edge.from(), edge.to()) || face.goes(edge.to(), edge.from())).toList();
    }

    public Fold fold(Edge edge) {
        List<Face> sides = sidesOf(edge);
        if (sides.size() < 2) {
            return Fold.OPEN;
        }
        Vec one = sides.get(0).area().unit();
        Vec other = sides.get(1).area().unit();
        if (one.dot(other) > 0.0D && one.cross(other).length() < FLAT) {
            return Fold.FLAT;
        }
        return one.dot(sides.get(1).middle().minus(sides.get(0).middle())) < 0.0D ? Fold.OUT : Fold.IN;
    }

    /** Where a side of a closed piece looks to. */
    public Place place(Face face) {
        double up = face.area().unit().y();
        return up > STEEP ? Place.ABOVE : up < -STEEP ? Place.BELOW : Place.AROUND;
    }

    /** The sides in the order that they are read: from below to above, and at the same height by the clock from the north. */
    public List<Face> read() {
        Vec middle = nodes.stream().map(Node::vec).reduce(Vec.ZERO, Vec::plus).times(1.0D / nodes.size());
        return faces.stream().sorted(Comparator.comparingLong((Face face) -> Math.round(face.middle().y())).thenComparingDouble(face -> {
            Vec from = face.middle().minus(middle);
            double angle = Math.atan2(from.x(), -from.z());
            return angle < -1.0E-6D ? angle + 2.0D * Math.PI : angle;
        })).toList();
    }

    public Rest rest() {
        int floor = nodes.first().y();
        Set<Node> lowest = new HashSet<>(nodes.stream().filter(node -> node.y() == floor).toList());
        return faces.stream().anyMatch(face -> lowest.containsAll(face.nodes())) ? Rest.FACE
                : edges.stream().anyMatch(edge -> lowest.contains(edge.from()) && lowest.contains(edge.to())) ? Rest.EDGE : Rest.POINT;
    }

    /** The points of strength of a node of a closed piece: what is missing around it for a whole turn. Below zero in a saddle. */
    public double strength(Node node) {
        double around = faces.stream().filter(face -> face.nodes().contains(node)).mapToDouble(face -> face.angle(node)).sum();
        return TURN - around * TURN / (2.0D * Math.PI);
    }

    /** All of its nodes together. However a closed piece is bent, this stays the same: 16 without a hole, and 16 less for each one. */
    public double strength() {
        return nodes.stream().mapToDouble(this::strength).sum();
    }

    /** What the nodes add up to, in whole turns: 2 for a closed piece without a hole, 0 for one with a hole. Nobody counts its parts for this. */
    public int euler() {
        return (int) Math.round(strength() / TURN);
    }

    /** The holes through a closed piece. */
    public int holes() {
        return (2 - euler()) / 2;
    }
}
