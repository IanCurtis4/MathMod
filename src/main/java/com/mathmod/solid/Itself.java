package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * What a piece says with *itself* on its nodes: the magic below does not work in the whole space around it, but once more in a
 * smaller part at each of those nodes, and in smaller parts of those, down to a single block. Which nodes have the symbol is
 * all that there is to it, so no form of it is written down anywhere.
 *
 * <p>A part is at most half as wide as the whole, which is why this always ends. A piece stands for all the space of the magic:
 * what is on its left end is on the left end of that space.
 *
 * @param most how often it goes into itself, or {@link #TO_THE_BLOCK}
 * @param flat for x, y and z, true when the piece says nothing about that way, so that every place along it counts
 */
public record Itself(List<Part> parts, int most, List<Boolean> flat) {
    public static final int TO_THE_BLOCK = 0;
    /** Without dots, halves. */
    private static final int LEAST_CUT = 2;
    /** A piece that is thinner than this has no height, or no depth. */
    private static final double THIN = SolidReading.SHORTEST / 2.0D;

    /**
     * @param x   where in the whole it is, from 0 to 1. The same for the others
     * @param cut its side is the side of the whole divided by this
     */
    public record Part(double x, double y, double z, int cut) {
    }

    public enum Problem {
        /** Another symbol on a node, which would be about the circle as a whole. */
        MIXED,
        TWICE
    }

    /** Either is {@code null}. */
    public record Found(Itself said, Problem problem) {
    }

    /** A cube of blocks, from its lowest corner. */
    private record Box(int x, int y, int z, int side) {
    }

    /** Empty for a piece without the symbol. */
    public static Optional<Found> read(Solid solid, Map<Node, Mark> marks) {
        if (solid == null || marks.values().stream().noneMatch(mark -> mark.sign() == Sign.ITSELF)) {
            return Optional.empty();
        }
        double[] low = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] high = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (Node node : solid.nodes()) {
            int[] at = {node.x(), node.y(), node.z()};
            for (int i = 0; i < at.length; i++) {
                low[i] = Math.min(low[i], at[i]);
                high[i] = Math.max(high[i], at[i]);
            }
        }
        int most = TO_THE_BLOCK;
        List<Part> parts = new ArrayList<>();
        for (Node node : solid.nodes()) {
            Mark mark = marks.get(node);
            if (mark == null) {
                continue;
            }
            if (mark.sign() == Sign.AMOUNT) {
                if (most != TO_THE_BLOCK) {
                    return Optional.of(new Found(null, Problem.TWICE));
                }
                most = mark.dots();
            } else if (mark.sign() == Sign.ITSELF) {
                parts.add(new Part(part(node.x(), low[0], high[0]), part(node.y(), low[1], high[1]), part(node.z(), low[2], high[2]), Math.max(LEAST_CUT, mark.dots())));
            } else {
                return Optional.of(new Found(null, Problem.MIXED));
            }
        }
        return Optional.of(new Found(new Itself(List.copyOf(parts), most, List.of(high[0] - low[0] < THIN, high[1] - low[1] < THIN, high[2] - low[2] < THIN)), null));
    }

    private static double part(double at, double low, double high) {
        return high - low < THIN ? 0.0D : (at - low) / (high - low);
    }

    /** The side of the space in blocks, for a magic with this reach. When all parts are cut alike it can be cut without a rest. */
    public int side(double reach) {
        return whole(2 * Math.max(0, (int) Math.floor(reach)) + 1);
    }

    /** The same for a space that is so many blocks wide. */
    public int whole(int side) {
        int cut = parts.getFirst().cut();
        if (side < cut || parts.stream().anyMatch(part -> part.cut() != cut)) {
            return side;
        }
        int whole = cut;
        while (whole <= side / cut) {
            whole *= cut;
        }
        return whole;
    }

    /** True when the magic works on this block. It asks once for each time the magic goes into itself. @param x from the Anchor */
    public boolean holds(int x, int y, int z, int side) {
        int low = -(side / 2);
        Set<Box> here = Set.of(new Box(flat.get(0) ? x : low, flat.get(1) ? y : low, flat.get(2) ? z : low, side));
        if (!in(here.iterator().next(), x, y, z)) {
            return false;
        }
        for (int turn = 0; most == TO_THE_BLOCK || turn < most; turn++) {
            Set<Box> next = new HashSet<>();
            for (Box box : here) {
                if (box.side() == 1) {
                    return true;
                }
                for (Part part : parts) {
                    int cut = Math.max(1, box.side() / part.cut());
                    int rest = box.side() - cut;
                    Box inner = new Box(flat.get(0) ? x : box.x() + (int) Math.round(part.x() * rest), flat.get(1) ? y : box.y() + (int) Math.round(part.y() * rest),
                            flat.get(2) ? z : box.z() + (int) Math.round(part.z() * rest), cut);
                    if (in(inner, x, y, z)) {
                        next.add(inner);
                    }
                }
            }
            if (next.isEmpty()) {
                return false;
            }
            here = next;
        }
        return true;
    }

    private static boolean in(Box box, int x, int y, int z) {
        return x >= box.x() && x < box.x() + box.side() && y >= box.y() && y < box.y() + box.side() && z >= box.z() && z < box.z() + box.side();
    }
}
