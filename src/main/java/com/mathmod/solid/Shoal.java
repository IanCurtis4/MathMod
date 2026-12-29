package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A closed piece that keeps what is under it and takes it along on every side: it stands on a square, all its other sides are
 * triangles, and they end in one node. With the fourth axis up there, things go that way and stay where they are. Whatever
 * moves uses up its time for it, so their clocks fall behind. A pyramid is the smallest one, and there is no list of them.
 *
 * @param who   creatures of any kind, only hostile ones, or machines at work
 * @param dots  how fast they go along the fourth axis. Eight would be as fast as light
 * @param heard the node that counts how fast instead, or {@code null}
 * @param said  what is on that node
 * @param time  dots for how long it lasts, or 0 for as long as somebody pays
 */
public record Shoal(Sign who, int dots, Node heard, Mark said, int time) {
    /** So many dots are the speed of light: a block in a tick, as for whatever is pushed. */
    public static final int LIGHT = 8;
    public static final int FASTEST = LIGHT - 1;
    private static final int USUAL = 4;
    private static final int SQUARE = 4;

    public enum Problem {
        /** The top does not say which way. */
        NO_WAY,
        NO_WHO,
        /** Two nodes answer the same question. */
        TWICE,
        /** This symbol says nothing here. */
        WRONG_SIGN,
        /** Nothing gets as fast as light. */
        LIGHT
    }

    /** Either is {@code null}. @param where the node that the problem is about, or {@code null} */
    public record Found(Shoal said, Problem problem, Node where) {
        private static Optional<Found> not(Problem problem, Node where) {
            return Optional.of(new Found(null, problem, where));
        }
    }

    /** Empty for a piece that could never be one. */
    public static Optional<Found> read(Solid solid, Map<Node, Mark> marks) {
        if (solid == null || !solid.closed() || solid.holes() != 0 || solid.rest() != Solid.Rest.FACE) {
            return Optional.empty();
        }
        int low = solid.nodes().first().y();
        List<Face> floor = solid.faces().stream().filter(face -> face.nodes().stream().allMatch(node -> node.y() == low)).toList();
        int high = solid.nodes().stream().mapToInt(Node::y).max().orElseThrow();
        List<Node> tops = solid.nodes().stream().filter(node -> node.y() == high).toList();
        if (floor.size() != 1 || floor.getFirst().corners() != SQUARE || tops.size() != 1
                || solid.faces().stream().anyMatch(face -> face != floor.getFirst() && face.corners() != 3)) {
            return Optional.empty();
        }
        Node top = tops.getFirst();
        Mark way = marks.get(top);
        if (way == null || way.sign() != Sign.OUTSIDE) {
            return Found.not(way == null ? Problem.NO_WAY : Problem.WRONG_SIGN, top);
        }
        Sign who = null;
        Mark speed = null;
        Node heard = null;
        int time = 0;
        Set<String> said = new HashSet<>();
        for (Node node : solid.nodes()) {
            Mark mark = marks.get(node);
            if (mark == null || node.equals(top)) {
                continue;
            }
            String question;
            if (mark.sign() == Sign.CREATURES || mark.sign() == Sign.FOES || mark.sign() == Sign.WORKING) {
                who = mark.sign();
                question = "who";
            } else if (mark.sign() == Sign.AMOUNT || Overhead.counts(mark.sign())) {
                if (mark.sign() == Sign.AMOUNT && mark.dots() >= LIGHT) {
                    return Found.not(Problem.LIGHT, node);
                }
                speed = mark;
                heard = mark.sign() == Sign.AMOUNT ? null : node;
                question = "speed";
            } else if (mark.sign() == Sign.TIME) {
                time = mark.dots();
                question = "time";
            } else {
                return Found.not(Problem.WRONG_SIGN, node);
            }
            if (!said.add(question)) {
                return Found.not(Problem.TWICE, node);
            }
        }
        if (who == null) {
            return Found.not(Problem.NO_WHO, null);
        }
        int dots = speed == null || heard == null && speed.dots() == 0 ? USUAL : heard == null ? speed.dots() : 0;
        return Optional.of(new Found(new Shoal(who, dots, heard, heard == null ? null : speed, time), null, null));
    }

    /** Ticks that a clock still has for each tick of the world, at a part of the speed of light. The squares of both are always one together. */
    public static double pace(double speed) {
        return Math.sqrt(Math.max(0.0D, 1.0D - speed * speed));
    }

    /** What it takes to go that fast, in rests: nothing for what stands, and without end near the speed of light. */
    public static double energy(double speed) {
        return 1.0D / pace(speed) - 1.0D;
    }

    /** One speed on top of another one. However many there are, light stays faster. */
    public static double together(double one, double other) {
        return (one + other) / (1.0D + one * other);
    }
}
