package com.mathmod.solid;

import java.util.List;

/** A row of blocks between two nodes. The lower node is always the first. */
public record Edge(Node from, Node to) {
    public Edge {
        if (from.compareTo(to) > 0) {
            Node first = to;
            to = from;
            from = first;
        }
    }

    public List<Node> row() {
        return Node.between(from, to);
    }

    public double length() {
        return from.to(to).length();
    }
}
