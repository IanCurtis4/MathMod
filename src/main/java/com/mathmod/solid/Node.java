package com.mathmod.solid;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The block of a corner of a piece that stands in the air, counted from its Anchor. */
public record Node(int x, int y, int z) implements Comparable<Node> {
    private static final Comparator<Node> ORDER = Comparator.comparingInt(Node::y).thenComparingInt(Node::z).thenComparingInt(Node::x);

    @Override
    public int compareTo(Node other) {
        return ORDER.compare(this, other);
    }

    public Vec to(Node other) {
        return new Vec(other.x - x, other.y - y, other.z - z);
    }

    Vec vec() {
        return new Vec(x, y, z);
    }

    /** The blocks of a straight row between two nodes, without them. It is the same row from either end. */
    public static List<Node> between(Node one, Node other) {
        Node from = one.compareTo(other) <= 0 ? one : other;
        Vec way = from.to(from == one ? other : one);
        int steps = (int) Math.max(Math.abs(way.x()), Math.max(Math.abs(way.y()), Math.abs(way.z())));
        List<Node> row = new ArrayList<>();
        for (int step = 1; step < steps; step++) {
            double part = step / (double) steps;
            row.add(new Node(from.x + (int) Math.round(way.x() * part), from.y + (int) Math.round(way.y() * part), from.z + (int) Math.round(way.z() * part)));
        }
        return row;
    }
}
