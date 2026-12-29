package com.mathmod.solid;

import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What a flat piece in the air says about the circle under it. A line gives a part of that circle another value, and a triangle
 * moves it, as a function of time. A piece never says more than the circle under it, so whatever holds for that circle holds.
 *
 * <p>Each node answers with its own kind of symbol, so it does not matter which corner it is on.
 *
 * @param part   the part of the circle that it is about
 * @param motion how it moves, or how much it is for a line. Without a symbol it is the usual one
 * @param ticks  how long the motion takes, or 0 for a value that stays
 */
public record Overhead(Sign part, Mark motion, int ticks) {
    /** The parts of a whole turn that a direction can have. */
    static final int STEPS = 64;
    private static final int TICKS_PER_DOT = 20;
    private static final int EIGHTHS = 8;
    /** Places where a step stands in one round. */
    private static final int STANDS = 4;

    public enum Problem {
        /** Nothing is written on it yet. */
        EMPTY,
        /** Only a line and a triangle move something. */
        NO_FIGURE,
        /** No node says which part. */
        NO_PART,
        TWO_PARTS,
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

    public static Found read(Solid solid, Map<Node, Mark> marks) {
        if (marks.isEmpty()) {
            return Found.not(Problem.EMPTY, null);
        }
        boolean line = solid.faces().isEmpty() && solid.nodes().size() == 2;
        if (!line && !(solid.faces().size() == 1 && solid.nodes().size() == 3)) {
            return Found.not(Problem.NO_FIGURE, null);
        }
        Sign part = null;
        Mark motion = null;
        Mark time = null;
        for (Node node : solid.nodes()) {
            Mark mark = marks.get(node);
            if (mark == null) {
                continue;
            }
            if (mark.sign().group() == Sign.Group.PART) {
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
        if (motion != null && !(line ? stays(part, motion.sign()) : moves(part, motion.sign())) || line && motion == null) {
            Mark wrong = motion;
            return Found.not(wrong == null ? Problem.EMPTY : Problem.WRONG_SIGN, solid.nodes().stream().filter(node -> wrong != null && wrong.equals(marks.get(node))).findFirst().orElse(null));
        }
        int dots = time == null || time.dots() == 0 ? Mark.MOST_DOTS : time.dots();
        return new Found(new Overhead(part, motion, line ? 0 : dots * TICKS_PER_DOT), null, null);
    }

    /** True for the symbols that a node can have. */
    public static boolean takes(Sign sign) {
        return sign.group() == Sign.Group.PART || sign.group() == Sign.Group.TURN || sign == Sign.WAVE || sign == Sign.STEP || sign == Sign.TIME || sign == Sign.AMOUNT;
    }

    private static boolean stays(Sign part, Sign sign) {
        return part == Sign.PART_WAY ? sign.group() == Sign.Group.TURN : sign == Sign.AMOUNT;
    }

    private static boolean moves(Sign part, Sign sign) {
        return sign == Sign.WAVE || sign == Sign.STEP || part == Sign.PART_WAY && sign.group() == Sign.Group.TURN;
    }

    /** Where in its round it is, from 0 to 1. */
    private double round(long time) {
        return Math.floorMod(time, (long) ticks) / (double) ticks;
    }

    /** Goes from 0 to 1 and back, slower at both ends. */
    private double wave(long time) {
        return (1.0D - Math.cos(2.0D * Math.PI * round(time))) / 2.0D;
    }

    /** How far the direction is turned to the right, in turns. */
    public double turn(long time) {
        if (part != Sign.PART_WAY) {
            return 0.0D;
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

    /** How much of what is written is left of the reach or of the strength, up to 1. */
    public double share(long time) {
        if (part == Sign.PART_WAY) {
            return 1.0D;
        }
        if (ticks == 0) {
            return motion.dots() / (double) Mark.MOST_DOTS;
        }
        double away = motion == null ? ChalkFunction.USUAL_DOTS / (double) Mark.MOST_DOTS : motion.sign() == Sign.STEP ? 0.5D : dots() / (double) Mark.MOST_DOTS;
        return 1.0D - away * (motion != null && motion.sign() == Sign.STEP ? Math.floor(round(time) * 2.0D) : wave(time));
    }

    /** The circle under it, as it is at that time. */
    public CircleReading at(CircleReading circle, long time) {
        List<Phrase> phrases = circle.phrases();
        List<Frame> frames = circle.frames();
        double until = circle.until();
        double from = circle.from();
        switch (part) {
            case PART_WAY -> {
                int step = (int) Math.round(turn(time) * STEPS) % STEPS;
                if (step != 0) {
                    frames = new ArrayList<>(frames);
                    frames.add(new Frame(STEPS, step));
                }
            }
            case PART_REACH -> {
                // Both circles, so that a ring stays a ring.
                until *= share(time);
                from *= share(time);
            }
            default -> phrases = phrases.stream().map(phrase -> weaker(phrase, share(time))).toList();
        }
        return new CircleReading(phrases, frames, until, from, circle.trouble(), circle.slice(), circle.notice(), circle.call());
    }

    private static Phrase weaker(Phrase phrase, double share) {
        Question question = phrase.kind() == Phrase.Kind.PUSH ? Question.HOW_MUCH : phrase.kind() == Phrase.Kind.KEEP ? Question.LEVEL : null;
        // What is counted or read there is already a function of something else.
        if (question == null || !(phrase.answer(question) instanceof Answer.Usual
                || phrase.answer(question) instanceof Answer.Symbol symbol && symbol.sign() != Sign.CIPHER && !symbol.sign().ofPlace())) {
            return phrase;
        }
        int written = phrase.answer(question) instanceof Answer.Symbol symbol && symbol.dots() > 0 ? symbol.dots() : ChalkFunction.USUAL_DOTS;
        List<Answer> answers = new ArrayList<>(phrase.answers());
        answers.set(phrase.kind().questions().indexOf(question),
                new Answer.Symbol(question == Question.HOW_MUCH ? Sign.IMPULSE : Sign.AMOUNT, Math.max(1, (int) Math.round(written * share))));
        return new Phrase(phrase.kind(), phrase.center(), answers, phrase.becomes(), phrase.color(), phrase.byHand(), phrase.support());
    }
}
