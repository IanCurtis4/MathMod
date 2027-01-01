package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Outline;
import com.mathmod.drawing.Phrase;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;

import java.util.Optional;

/**
 * A chalk circle that only keeps lasting states, as an altar reads it: the same words on a larger scale. Its circles reach
 * farther, and what is paid once lasts longer than what is written.
 */
public record KeptCircle(CircleReading reading) {
    /** Blocks in the world for each block of the drawing. */
    public static final int REACH = 4;
    public static final double MAX_REACH = 64.0D;
    private static final int TICKS = 20;

    /** Empty for a circle that an altar cannot keep, because a part of it happens at once. */
    public static Optional<KeptCircle> of(CircleReading reading) {
        return reading.found() && reading.phrases().stream().allMatch(phrase -> phrase.kind() == Phrase.Kind.KEEP && phrase.given().lasts())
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

    /** The curves that it ends at, as large as the two radii are. */
    public Outline outline(double rangeScale) {
        return reading.outline().scaled(scale(rangeScale));
    }

    private double written() {
        return written(reading.until());
    }

    private static double written(double until) {
        return until > 0.0D ? Math.min(until, Ranges.CREATURE_SEARCH.now()) : Ranges.CREATURE_SEARCH.now();
    }

    /** How far any altar with this outer circle reaches. @param until the radius of the circle, or 0 without one */
    static double reach(double until, double rangeScale) {
        return Math.min(written(until) * REACH * rangeScale, MAX_REACH);
    }

    /** Both circles are scaled the same, so that a limit on the outer one never closes the ring. */
    private double scale(double rangeScale) {
        return Math.min(REACH * rangeScale, MAX_REACH / written());
    }

    /** Ticks that one payment lasts. The state that ends first decides. */
    public int period() {
        return Prices.ALTAR_TIMES.count() * reading.phrases().stream().mapToInt(KeptCircle::ticks).min().orElseThrow();
    }

    /** Ticks that a state stays on a creature after each time that it is given. */
    public static int ticks(Phrase phrase) {
        return (int) Math.round(CircleProgram.seconds(phrase) * TICKS);
    }
}
