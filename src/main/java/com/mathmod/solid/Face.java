package com.mathmod.solid;

import java.util.ArrayList;
import java.util.List;

/**
 * A flat side of a piece.
 *
 * @param nodes in order around it. Seen from outside a closed piece they go against the clock
 */
public record Face(List<Node> nodes) {
    public Face {
        nodes = List.copyOf(nodes);
    }

    /** Where a side looks to. */
    public enum Place {
        BELOW, AROUND, ABOVE
    }

    public int corners() {
        return nodes.size();
    }

    public List<Edge> edges() {
        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            edges.add(new Edge(nodes.get(i), nodes.get((i + 1) % nodes.size())));
        }
        return edges;
    }

    Face turned() {
        return new Face(nodes.reversed());
    }

    /** True when the side goes from one node straight to the other, and not back. */
    boolean goes(Node from, Node to) {
        int at = nodes.indexOf(from);
        return at >= 0 && nodes.get((at + 1) % nodes.size()).equals(to);
    }

    Vec middle() {
        return nodes.stream().map(Node::vec).reduce(Vec.ZERO, Vec::plus).times(1.0D / nodes.size());
    }

    /** Straight out of the side, as long as its area. */
    Vec area() {
        Vec middle = middle();
        Vec sum = Vec.ZERO;
        for (int i = 0; i < nodes.size(); i++) {
            sum = sum.plus(nodes.get(i).vec().minus(middle).cross(nodes.get((i + 1) % nodes.size()).vec().minus(middle)));
        }
        return sum.times(0.5D);
    }

    /** How far the node farthest from the plane of the side is from it. */
    double bent() {
        Vec out = area().unit();
        Vec middle = middle();
        return nodes.stream().mapToDouble(node -> Math.abs(node.vec().minus(middle).dot(out))).max().orElse(0.0D);
    }

    /** The angle at a node. All of them together are what they are in a flat side, however the blocks fell. */
    double angle(Node node) {
        double sum = 0.0D;
        for (int i = 0; i < nodes.size(); i++) {
            sum += raw(i);
        }
        return raw(nodes.indexOf(node)) * (nodes.size() - 2) * Math.PI / sum;
    }

    private double raw(int index) {
        Node at = nodes.get(index);
        return at.to(nodes.get((index + 1) % nodes.size())).angleTo(at.to(nodes.get(Math.floorMod(index - 1, nodes.size()))));
    }
}
