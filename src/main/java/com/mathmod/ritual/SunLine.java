package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;

import java.util.List;
import java.util.Optional;

/**
 * The chalk line that carries whoever touches the Anchor, with two hours of the sun around its gaze. The line is the part
 * of the way that belongs to the part of a turn between them, and the whole way goes once around.
 *
 * @param from the first hour, in eighths of a turn since the sun rose
 * @param to   the second one
 */
public record SunLine(CircleReading reading, int from, int to) {
    public static final double MAX_REACH = 1024.0D;
    /** The eighths of a whole turn. */
    static final int TURN = 8;

    /** Empty for a circle that says anything else. */
    public static Optional<SunLine> of(CircleReading reading) {
        return SightLine.carries(reading) && SightLine.phrase(reading).answer(Question.HOW_FAR) instanceof Answer.Gathered hours
                ? Optional.of(new SunLine(reading, hours.from(), hours.to())) : Optional.empty();
    }

    public List<Integer> hours() {
        return List.of(from, to);
    }

    /** How many times the measured part fits in a whole turn. The way and its price are the line this many times. */
    public int parts() {
        return TURN / (to - from);
    }

    /** The blocks of one trip. @param rangeScale of the dimension */
    public double reach(double rangeScale) {
        return Math.min(SightLine.written(reading) * SightLine.REACH * parts() * rangeScale, MAX_REACH);
    }
}
