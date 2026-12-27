package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.program.CircleProgram;
import com.mathmod.tables.Ranges;

import java.util.Optional;

/** The chalk line that carries whoever touches the Anchor, or the sealed blocks around it, as a corner of a triangle reads it: the same words, farther. */
public record SightLine(CircleReading reading) {
    /** Blocks in the world for each block that the line says. */
    public static final int REACH = 8;
    public static final double MAX_REACH = 256.0D;

    /** Empty for a circle that says anything else, or that only marks a place. With two hours it is a {@link SunLine}. */
    public static Optional<SightLine> of(CircleReading reading) {
        return carries(reading) && SunLine.of(reading).isEmpty() ? Optional.of(new SightLine(reading)) : Optional.empty();
    }

    /** The longest side of a triangle with this corner. @param rangeScale of the dimension */
    public double reach(double rangeScale) {
        return reach(phrase(reading).dots(Question.HOW_FAR, CircleProgram.USUAL_DOTS), rangeScale);
    }

    /** The same for the line of a center of a network. */
    static double reach(int dots, double rangeScale) {
        return Math.min(dots * Ranges.BLINK.now() / CircleProgram.DOTS * REACH * rangeScale, MAX_REACH);
    }

    static boolean carries(CircleReading reading) {
        return reading.found() && reading.phrases().size() == 1 && phrase(reading).kind() == Phrase.Kind.CARRY && (phrase(reading).who() == Sign.SELF || phrase(reading).carriesSealed());
    }

    /** The blocks that the line itself says. */
    static double written(CircleReading reading) {
        return phrase(reading).dots(Question.HOW_FAR, CircleProgram.USUAL_DOTS) * Ranges.BLINK.now() / CircleProgram.DOTS;
    }

    static Phrase phrase(CircleReading reading) {
        return reading.phrases().getFirst();
    }
}
