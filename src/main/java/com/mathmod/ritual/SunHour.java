package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;

import java.util.Optional;

/**
 * The chalk line that takes the sun to an hour.
 *
 * @param hour in eighths of a turn since the sun rose, from the sunrise to the sunset
 */
public record SunHour(CircleReading reading, int hour) {
    /** Empty for a circle that says anything else. */
    public static Optional<SunHour> of(CircleReading reading) {
        return reading.found() && reading.phrases().size() == 1 && reading.phrases().getFirst().carriesSun()
                ? Optional.of(new SunHour(reading, reading.phrases().getFirst().hour())) : Optional.empty();
    }

    /** The part of a turn that the sun still has to go, always forward, from 0 up to a whole one. @param now where it stands */
    double way(double now) {
        double way = hour / (double) SunLine.TURN - now;
        return way - Math.floor(way);
    }

    /** True when it stands there, or is only just past it. */
    boolean here(double now) {
        double way = way(now);
        return Math.min(way, 1.0D - way) <= Sunlight.NEAR;
    }

    /** What is paid for: each eighth that it enters. */
    int eighths(double now) {
        return Math.clamp((int) Math.ceil(way(now) * SunLine.TURN - 0.01D), 1, SunLine.TURN);
    }
}
