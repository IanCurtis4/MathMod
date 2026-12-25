package com.mathmod.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** The drawings that a player went through, the first one first. The one that shows now is not in it. */
public record Trail<T>(List<T> steps) {
    /** Older steps are forgotten. */
    static final int MOST = 8;

    public Trail {
        steps = List.copyOf(steps);
    }

    public static <T> Trail<T> start() {
        return new Trail<>(List.of());
    }

    /** Into another drawing. One that was passed before is a way back, so that a round trip never grows. */
    public Trail<T> into(T here, Predicate<T> target) {
        for (int i = 0; i < steps.size(); i++) {
            if (target.test(steps.get(i))) {
                return new Trail<>(steps.subList(0, i));
            }
        }
        List<T> next = new ArrayList<>(steps);
        next.add(here);
        return new Trail<>(next.subList(Math.max(0, next.size() - MOST), next.size()));
    }

    /** Where the way back leads. */
    public Optional<T> last() {
        return steps.isEmpty() ? Optional.empty() : Optional.of(steps.getLast());
    }

    public Trail<T> back() {
        return steps.isEmpty() ? this : new Trail<>(steps.subList(0, steps.size() - 1));
    }
}
