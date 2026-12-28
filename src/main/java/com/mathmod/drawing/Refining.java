package com.mathmod.drawing;

import java.util.Optional;
import java.util.function.DoubleFunction;
import java.util.function.ToDoubleBiFunction;

/**
 * A limit: a function of a step, with a step that is cut in half again and again, until what it gives hardly changes. That may
 * never happen, and then there is no answer. It is an estimate and no proof, because a function can hide something between two cuts.
 */
public final class Refining {
    /** How often the step is cut in half. */
    public static final int MOST_CUTS = 8;

    private Refining() {
    }

    /**
     * @param of    what a step gives. It may give nothing, and then there is no limit
     * @param apart how far two answers are from each other
     * @param still two changes in a row that are no larger than this are the end
     */
    public static <T> Optional<T> of(DoubleFunction<Optional<T>> of, double step, ToDoubleBiFunction<T, T> apart, double still) {
        Optional<T> last = of.apply(step);
        double before = Double.POSITIVE_INFINITY;
        for (int cut = 1; cut <= MOST_CUTS && last.isPresent(); cut++) {
            Optional<T> next = of.apply(step / (1 << cut));
            if (next.isEmpty()) {
                return next;
            }
            double change = apart.applyAsDouble(last.get(), next.get());
            if (change <= still && before <= still) {
                return next;
            }
            before = change;
            last = next;
        }
        return Optional.empty();
    }
}
