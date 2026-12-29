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
 * triangles, and they end in one node, or in another square that keeps somebody too. With the fourth axis up there, things go that way and stay where they are. Whatever
 * moves uses up its time for it, so their clocks fall behind. A pyramid and an antiprism are the smallest ones, and there is no list of them.
 *
 * @param who   creatures of any kind, only hostile ones, or machines at work
 * @param dots  how fast they go along the fourth axis. Eight would be as fast as light
 * @param heard the node that counts how fast instead, or {@code null}
 * @param said  what is on that node
 * @param time  dots for how long it lasts, or 0 for as long as somebody pays
 * @param halves how often half of what is missing to light is added
 * @param stays what gets the time that the others lose, or {@code null} when nobody does
 */
public record Shoal(Sign who, int dots, Node heard, Mark said, int time, int halves, Stays stays) {
    /**
     * With a second square on top there are two places where something is kept. What is kept up there does not travel, and
     * every tick that the travellers do not live through goes to it. The middle of a turn stands still, so these are the nearest ones.
     *
     * @param many  how many of them
     * @param point the name of a point that is the middle, or "" for the Anchor
     */
    public record Stays(Sign who, int many, String point) {
    }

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
        LIGHT,
        /** The upper square does not say who stays. */
        NO_STAY,
        /** A machine gives its time only to a machine, and a creature to a creature. */
        NOT_ALIKE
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
        Face above = solid.faces().stream().filter(face -> face.nodes().stream().allMatch(node -> node.y() == high)).findFirst().orElse(null);
        boolean two = above != null && above.corners() == SQUARE && tops.size() == SQUARE;
        if (floor.size() != 1 || floor.getFirst().corners() != SQUARE || !two && tops.size() != 1
                || solid.faces().stream().anyMatch(face -> face != floor.getFirst() && !(two && face == above) && face.corners() != 3)) {
            return Optional.empty();
        }
        if (!two) {
            Mark way = marks.get(tops.getFirst());
            if (way == null || way.sign() != Sign.OUTSIDE) {
                return Found.not(way == null ? Problem.NO_WAY : Problem.WRONG_SIGN, tops.getFirst());
            }
        }
        Sign who = null;
        Mark speed = null;
        Node heard = null;
        int time = 0;
        int halves = 0;
        Set<String> said = new HashSet<>();
        for (Node node : solid.nodes()) {
            Mark mark = marks.get(node);
            if (mark == null || tops.contains(node)) {
                continue;
            }
            String question;
            if (two && mark.sign() == Sign.OUTSIDE) {
                question = "way";
            } else if (isWho(mark.sign())) {
                who = mark.sign();
                question = "who";
            } else if (mark.sign() == Sign.AMOUNT || Overhead.counts(mark.sign())) {
                if (mark.sign() == Sign.AMOUNT && mark.dots() >= LIGHT) {
                    return Found.not(Problem.LIGHT, node);
                }
                speed = mark;
                heard = mark.sign() == Sign.AMOUNT ? null : node;
                question = "speed";
            } else if (mark.sign() == Sign.REFINE) {
                // Each one goes on from where the last one came to.
                halves++;
                continue;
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
        if (two && !said.contains("way")) {
            return Found.not(Problem.NO_WAY, null);
        }
        if (who == null) {
            return Found.not(Problem.NO_WHO, null);
        }
        Stays stays = null;
        if (two) {
            Sign kept = null;
            int many = 1;
            String point = "";
            said.clear();
            for (Node node : tops) {
                Mark mark = marks.get(node);
                if (mark == null) {
                    continue;
                }
                String question;
                if (isWho(mark.sign())) {
                    kept = mark.sign();
                    question = "who";
                } else if (mark.sign() == Sign.AMOUNT) {
                    many = Math.max(1, mark.dots());
                    question = "many";
                } else if (mark.sign() == Sign.TOWARD) {
                    point = mark.matter();
                    question = "point";
                } else {
                    return Found.not(Problem.WRONG_SIGN, node);
                }
                if (!said.add(question)) {
                    return Found.not(Problem.TWICE, node);
                }
            }
            if (kept == null) {
                return Found.not(Problem.NO_STAY, null);
            }
            if ((kept == Sign.WORKING) != (who == Sign.WORKING) || (kept == Sign.PLACE) != (who == Sign.PLACE)) {
                return Found.not(Problem.NOT_ALIKE, null);
            }
            if (kept == Sign.PLACE && said.size() > 1) {
                // There is only one place here.
                return Found.not(Problem.WRONG_SIGN, null);
            }
            stays = new Stays(kept, many, point);
        }
        int dots = speed == null || heard == null && speed.dots() == 0 ? USUAL : heard == null ? speed.dots() : 0;
        return Optional.of(new Found(new Shoal(who, dots, heard, heard == null ? null : speed, time, halves, stays), null, null));
    }

    /** So many dots as a part of the speed of light, with what was refined. Nothing stays nothing. */
    public double speed(int dots) {
        return dots <= 0 ? 0.0D : 1.0D - (LIGHT - dots) / (double) LIGHT / (1 << halves);
    }

    /**
     * When the place itself travels, a length along the way gets shorter just as a clock gets slower. Whoever measures from a place
     * that stays sees the opposite.
     *
     * @return how many times as far magic reaches there
     */
    public double stretch(double speed) {
        return stays == null ? 1.0D / pace(speed) : pace(speed);
    }

    private static boolean isWho(Sign sign) {
        return sign == Sign.CREATURES || sign == Sign.FOES || sign == Sign.WORKING || sign == Sign.PLACE;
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
