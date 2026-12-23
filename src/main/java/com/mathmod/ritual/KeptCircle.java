package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramExecutionPolicy;

import java.util.Optional;

/**
 * A chalk circle that only keeps lasting states, as an altar reads it: the same words on a larger scale. Its circles reach
 * farther, and what is paid once lasts longer than what is written.
 */
public record KeptCircle(CircleReading reading) {
    /** Blocks in the world for each block of the drawing. */
    public static final int REACH = 4;
    public static final double MAX_REACH = 64.0D;
    /** How many times the written time one payment lasts. */
    public static final int STRETCH = 20;
    private static final int TICKS = 20;

    /** Empty for a circle that an altar cannot keep, because a part of it happens at once. */
    public static Optional<KeptCircle> of(CircleReading reading) {
        return reading.found() && reading.phrases().stream().allMatch(phrase -> phrase.kind() == Phrase.Kind.KEEP && phrase.state().lasts())
                ? Optional.of(new KeptCircle(reading)) : Optional.empty();
    }

    /** @param rangeScale of the dimension */
    public double until(double rangeScale) {
        return written() * scale(rangeScale);
    }

    /** Where the area starts, or 0. */
    public double from(double rangeScale) {
        return reading.from() * scale(rangeScale);
    }

    private double written() {
        return reading.until() > 0.0D ? Math.min(reading.until(), ProgramExecutionPolicy.MAX_TARGET_QUERY_RADIUS)
                : ProgramExecutionPolicy.MAX_TARGET_QUERY_RADIUS;
    }

    /** Both circles are scaled the same, so that a limit on the outer one never closes the ring. */
    private double scale(double rangeScale) {
        return Math.min(REACH * rangeScale, MAX_REACH / written());
    }

    /** Ticks that one payment lasts. The state that ends first decides. */
    public int period() {
        return STRETCH * reading.phrases().stream().mapToInt(KeptCircle::ticks).min().orElseThrow();
    }

    /** Ticks that a state stays on a creature after each time that it is given. */
    public static int ticks(Phrase phrase) {
        return (int) Math.round(CircleProgram.seconds(phrase) * TICKS);
    }
}
