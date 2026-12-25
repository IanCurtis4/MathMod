package com.mathmod.guide;

import java.util.List;

/**
 * The time of a lesson. Each step is done first, and then stays while it is read.
 *
 * @param works ticks to do each step
 * @param rests ticks to go on reading about it
 */
public record Playback(List<Double> works, List<Double> rests) {
    /** @param worked ticks since the step began, at most all that it takes */
    public record Moment(int step, double worked) {
    }

    public Playback {
        works = List.copyOf(works);
        rests = List.copyOf(rests);
        if (works.isEmpty() || works.size() != rests.size()) {
            throw new IllegalArgumentException("each step needs its times");
        }
    }

    public int steps() {
        return works.size();
    }

    /** When a step begins. */
    public double start(int step) {
        double start = 0.0D;
        for (int i = 0; i < step; i++) {
            start += works.get(i) + rests.get(i);
        }
        return start;
    }

    public double ticks() {
        return start(steps());
    }

    public Moment at(double time) {
        int step = steps() - 1;
        while (step > 0 && start(step) > time) {
            step--;
        }
        return new Moment(step, Math.clamp(time - start(step), 0.0D, works.get(step)));
    }
}
