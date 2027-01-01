package com.mathmod.solid;

import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Outline;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.Few;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * What a flat piece in the air says about the circle under it. A line gives a part of that circle another value, and a triangle
 * moves it, as a function of time. A piece never says more than the circle under it, so whatever holds for that circle holds.
 *
 * <p>Each node answers with its own kind of symbol, so it does not matter which corner it is on.
 *
 * @param part   the part of the circle that it is about
 * @param motion how it moves, or how much it is for a line. Without a symbol it is the usual one
 * @param ticks  how long the motion takes, or 0 for a value that stays
 * @param heard  the node with a whole magic that counts something, or {@code null}
 * @param said   what is on that node
 * @param role   the question that this node answers
 * @param most   the count that stands for all that is written
 */
public record Overhead(Sign part, Mark motion, int ticks, Node heard, Mark said, Role role, int most) {
    /** The parts of a whole turn that a direction can have. */
    static final int STEPS = 64;
    private static final int TICKS_PER_DOT = 20;
    private static final int EIGHTHS = 8;
    /** Places where a step stands in one round. */
    private static final int STANDS = 4;

    /** Less than this share would be nothing at all, which no circle can be. */
    private static final double LEAST = 1.0D / EIGHTHS;

    /** What a node that counts is for. */
    public enum Role {
        NONE,
        /** It is the value. */
        VALUE,
        /** As far as this the wave goes. */
        HOW_FAR,
        /** So many seconds a round takes. */
        TIME,
        /** It is the value of a square, which goes there in its own time. */
        FOLLOWS
    }

    public enum Problem {
        /** Nothing is written on it yet. */
        EMPTY,
        /** Only a line, a triangle and a square say something. */
        NO_FIGURE,
        /** No node says which part. */
        NO_PART,
        TWO_PARTS,
        /** A square has nothing to follow. */
        NO_COUNT,
        /** Two nodes answer the same question. */
        TWICE,
        /** This symbol does not say how that part moves. */
        WRONG_SIGN
    }

    /** @param where the node that the problem is about, or {@code null} */
    public record Found(Overhead said, Problem problem, Node where) {
        private static Found not(Problem problem, Node where) {
            return new Found(null, problem, where);
        }
    }

    public Overhead(Sign part, Mark motion, int ticks) {
        this(part, motion, ticks, null, null, Role.NONE, EIGHTHS);
    }

    public static Found read(Solid solid, Map<Node, Mark> marks) {
        if (marks.isEmpty()) {
            return Found.not(Problem.EMPTY, null);
        }
        boolean line = solid.faces().isEmpty() && solid.nodes().size() == 2;
        boolean square = solid.faces().size() == 1 && solid.nodes().size() == 4;
        if (!line && !square && !(solid.faces().size() == 1 && solid.nodes().size() == 3)) {
            return Found.not(Problem.NO_FIGURE, null);
        }
        Sign part = null;
        Mark motion = null;
        Mark time = null;
        Node heard = null;
        for (Node node : solid.nodes()) {
            Mark mark = marks.get(node);
            if (mark == null) {
                continue;
            }
            if (counts(mark.sign())) {
                if (heard != null) {
                    return Found.not(Problem.TWICE, node);
                }
                heard = node;
            } else if (mark.sign() == Sign.OUTSIDE || mark.sign() == Sign.PLACE || mark.sign() == Sign.TOWARD || mark.sign().group() == Sign.Group.WHO || mark.sign() == Sign.WORKING || mark.sign() == Sign.REFINE || mark.sign() == Sign.BLOCK || mark.sign() == Sign.NIGHT) {
                return Found.not(Problem.WRONG_SIGN, node);
            } else if (mark.sign().group() == Sign.Group.PART) {
                if (part != null) {
                    return Found.not(Problem.TWO_PARTS, node);
                }
                part = mark.sign();
            } else if (mark.sign() == Sign.TIME) {
                if (line) {
                    return Found.not(Problem.WRONG_SIGN, node);
                }
                if (time != null) {
                    return Found.not(Problem.TWICE, node);
                }
                time = mark;
            } else if (motion != null) {
                return Found.not(Problem.TWICE, node);
            } else {
                motion = mark;
            }
        }
        if (part == null) {
            return Found.not(Problem.NO_PART, null);
        }
        if (square) {
            if (heard == null) {
                return Found.not(Problem.NO_COUNT, null);
            }
            if (motion != null && motion.sign() != Sign.AMOUNT) {
                return Found.not(Problem.WRONG_SIGN, where(solid, marks, motion));
            }
            return new Found(new Overhead(part, null, ticks(time), heard, marks.get(heard), Role.FOLLOWS, motion == null ? EIGHTHS : motion.dots()), null, null);
        }
        if (line && heard != null) {
            return motion != null ? Found.not(Problem.TWICE, heard) : new Found(new Overhead(part, null, 0, heard, marks.get(heard), Role.VALUE, EIGHTHS), null, null);
        }
        if (heard != null) {
            if (time != null) {
                return new Found(new Overhead(part, null, ticks(time), heard, marks.get(heard), Role.HOW_FAR, EIGHTHS), null, null);
            }
            return motion != null && !moves(part, motion.sign()) ? Found.not(Problem.WRONG_SIGN, where(solid, marks, motion))
                    : new Found(new Overhead(part, motion, 0, heard, marks.get(heard), Role.TIME, EIGHTHS), null, null);
        }
        if (motion != null && !(line ? stays(part, motion.sign()) : moves(part, motion.sign())) || line && motion == null) {
            return motion == null ? Found.not(Problem.EMPTY, null) : Found.not(Problem.WRONG_SIGN, where(solid, marks, motion));
        }
        return new Found(new Overhead(part, motion, line ? 0 : ticks(time)), null, null);
    }

    private static Node where(Solid solid, Map<Node, Mark> marks, Mark wrong) {
        return solid.nodes().stream().filter(node -> wrong.equals(marks.get(node))).findFirst().orElse(null);
    }

    private static int ticks(Mark time) {
        return (time == null || time.dots() == 0 ? Mark.MOST_DOTS : time.dots()) * TICKS_PER_DOT;
    }

    /** True for a node with a whole magic, which says a number. */
    public static boolean counts(Sign sign) {
        return sign == Sign.PLUMB || sign == Sign.CIPHER;
    }

    /** False for a value that is always the same. */
    public boolean moves() {
        return ticks > 0 || role != Role.NONE;
    }

    /** With the count in its place, for a round of its own time. @param heard from 0 to 1 */
    private Overhead timed(double heard) {
        return new Overhead(part, motion, Math.max(TICKS_PER_DOT, (int) Math.round(heard * most) * TICKS_PER_DOT));
    }

    /** True for the symbols that a node can have. */
    public static boolean takes(Sign sign) {
        return sign.group() == Sign.Group.PART || sign == Sign.CIPHER || sign.group() == Sign.Group.TURN || sign == Sign.WAVE || sign == Sign.STEP || sign == Sign.TIME || sign == Sign.AMOUNT || sign == Sign.TOWARD || sign == Sign.PLACE || sign == Sign.CREATURES || sign == Sign.FOES || sign == Sign.WORKING || sign == Sign.REFINE || sign == Sign.BLOCK || sign == Sign.ORE || sign == Sign.NIGHT
                || Rewriting.isWay(sign);
    }

    private static boolean stays(Sign part, Sign sign) {
        return part == Sign.PART_WAY ? sign.group() == Sign.Group.TURN : sign == Sign.AMOUNT;
    }

    private static boolean moves(Sign part, Sign sign) {
        return part == Sign.PART_WHO ? sign == Sign.AMOUNT : sign == Sign.WAVE || sign == Sign.STEP || part == Sign.PART_WAY && sign.group() == Sign.Group.TURN;
    }

    /** Where in its round it is, from 0 to 1. */
    private double round(long time) {
        return Math.floorMod(time, (long) ticks) / (double) ticks;
    }

    /** Goes from 0 to 1 and back, slower at both ends. */
    private double wave(long time) {
        return (1.0D - Math.cos(2.0D * Math.PI * round(time))) / 2.0D;
    }

    public double turn(long time) {
        return turn(time, 1.0D);
    }

    /** How far the direction is turned to the right, in turns. @param heard what the node counts, from 0 to 1 */
    public double turn(long time, double heard) {
        if (part != Sign.PART_WAY) {
            return 0.0D;
        }
        switch (role) {
            case VALUE, FOLLOWS -> {
                return heard % 1.0D;
            }
            case HOW_FAR -> {
                return wave(time) * heard;
            }
            case TIME -> {
                return heard <= 0.0D ? 0.0D : timed(heard).turn(time);
            }
            default -> {
                // Nothing counts.
            }
        }
        if (ticks == 0) {
            return eighths(motion.sign()) / (double) EIGHTHS;
        }
        if (motion == null) {
            return round(time);
        }
        return switch (motion.sign()) {
            case WAVE -> wave(time) * dots() / EIGHTHS;
            case STEP -> Math.floor(round(time) * STANDS) / STANDS;
            // It goes on from where the last round ended.
            default -> Math.floorMod(time, (long) ticks * EIGHTHS) / (double) ticks * eighths(motion.sign()) / EIGHTHS % 1.0D;
        };
    }

    private static int eighths(Sign turn) {
        return turn.ordinal() - Sign.TURN_0.ordinal();
    }

    private int dots() {
        return motion.dots() == 0 ? ChalkFunction.USUAL_DOTS : motion.dots();
    }

    public double share(long time) {
        return share(time, 1.0D);
    }

    /** How much of what is written is left of the reach or of the strength, up to 1. @param heard what the node counts, from 0 to 1 */
    public double share(long time, double heard) {
        return part == Sign.PART_WAY || part == Sign.PART_WHO ? 1.0D : Math.max(LEAST, switch (role) {
            case VALUE, FOLLOWS -> heard;
            case HOW_FAR -> 1.0D - heard * wave(time);
            case TIME -> heard <= 0.0D ? 1.0D : timed(heard).written(time);
            default -> written(time);
        });
    }

    private double written(long time) {
        if (ticks == 0) {
            return motion.dots() / (double) Mark.MOST_DOTS;
        }
        double away = motion == null ? ChalkFunction.USUAL_DOTS / (double) Mark.MOST_DOTS : motion.sign() == Sign.STEP ? 0.5D : dots() / (double) Mark.MOST_DOTS;
        return 1.0D - away * (motion != null && motion.sign() == Sign.STEP ? Math.floor(round(time) * 2.0D) : wave(time));
    }

    /** Who of those that it finds gets it: so many of the nearest, or so many after each other. @param heard what the node counts, from 0 to 1 */
    public Few few(long time, double heard) {
        int counted = Math.max(1, (int) Math.round(heard * most));
        int written = motion == null ? 1 : Math.max(1, motion.dots());
        return switch (role) {
            case VALUE, FOLLOWS -> new Few(counted, Few.NEAREST);
            case HOW_FAR -> new Few(counted, Math.floorDiv(time, (long) ticks));
            case TIME -> new Few(written, heard <= 0.0D ? Few.NEAREST : Math.floorDiv(time, (long) counted * TICKS_PER_DOT));
            default -> new Few(written, ticks == 0 ? Few.NEAREST : Math.floorDiv(time, (long) ticks));
        };
    }

    public CircleReading at(CircleReading circle, long time) {
        return at(circle, time, 1.0D);
    }

    /** The circle under it, as it is at that time. @param heard what the node counts, from 0 to 1 */
    public CircleReading at(CircleReading circle, long time, double heard) {
        List<Phrase> phrases = circle.phrases();
        List<Frame> frames = circle.frames();
        double until = circle.until();
        double from = circle.from();
        Few few = circle.few();
        Outline outline = circle.outline();
        switch (part) {
            case PART_WHO -> few = few(time, heard);
            case PART_WAY -> {
                int step = (int) Math.round(turn(time, heard) * STEPS) % STEPS;
                if (step != 0) {
                    frames = new ArrayList<>(frames);
                    frames.add(new Frame(STEPS, step));
                }
            }
            case PART_REACH -> {
                // Both circles, so that a ring stays a ring.
                until *= share(time, heard);
                from *= share(time, heard);
                outline = outline.scaled(share(time, heard));
            }
            default -> phrases = phrases.stream().map(phrase -> weaker(phrase, share(time, heard))).toList();
        }
        return new CircleReading(phrases, frames, until, from, circle.trouble(), circle.slice(), circle.notice(), circle.call(), few, circle.luck(), outline);
    }

    /** A circle whose strength has other dots. @param dots of those that are written */
    public static CircleReading dotted(CircleReading circle, IntUnaryOperator dots) {
        return new CircleReading(circle.phrases().stream().map(phrase -> dotted(phrase, dots)).toList(), circle.frames(), circle.until(), circle.from(), circle.trouble(), circle.slice(),
                circle.notice(), circle.call(), circle.few(), circle.luck(), circle.outline());
    }

    private static Phrase weaker(Phrase phrase, double share) {
        return dotted(phrase, written -> Math.max(1, (int) Math.round(written * share)));
    }

    private static Phrase dotted(Phrase phrase, IntUnaryOperator dots) {
        Question question = phrase.kind() == Phrase.Kind.PUSH ? Question.HOW_MUCH : phrase.kind() == Phrase.Kind.KEEP ? Question.LEVEL : null;
        // What is counted or read there is already a function of something else.
        if (question == null || !(phrase.answer(question) instanceof Answer.Usual
                || phrase.answer(question) instanceof Answer.Symbol symbol && symbol.sign() != Sign.CIPHER && !symbol.sign().ofPlace())) {
            return phrase;
        }
        int written = phrase.answer(question) instanceof Answer.Symbol symbol && symbol.dots() > 0 ? symbol.dots() : ChalkFunction.USUAL_DOTS;
        List<Answer> answers = new ArrayList<>(phrase.answers());
        answers.set(phrase.kind().questions().indexOf(question),
                new Answer.Symbol(question == Question.HOW_MUCH ? Sign.IMPULSE : Sign.AMOUNT, dots.applyAsInt(written)));
        return new Phrase(phrase.kind(), phrase.center(), answers, phrase.becomes(), phrase.color(), phrase.byHand(), phrase.support());
    }
}
