package com.mathmod.util;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

/** Finds what somebody meant to write. */
public final class Nearest {
    private Nearest() {
    }

    /** {@code " (did you mean mass?)"}, or nothing if no known name is close. */
    public static String hint(String written, Collection<String> known) {
        return to(written, known).map(name -> " (did you mean " + name + "?)").orElse("");
    }

    public static Optional<String> to(String written, Collection<String> known) {
        int most = Math.max(1, written.length() / 3);
        return known.stream().filter(name -> !name.equals(written) && steps(written, name) <= most)
                .min(Comparator.comparingInt((String name) -> steps(written, name)).thenComparing(Comparator.naturalOrder()));
    }

    /** How many letters to put, take or change. Two letters that traded places count as one. */
    private static int steps(String from, String to) {
        int[][] steps = new int[from.length() + 1][to.length() + 1];
        for (int a = 0; a <= from.length(); a++) {
            for (int b = 0; b <= to.length(); b++) {
                if (a == 0 || b == 0) {
                    steps[a][b] = a + b;
                    continue;
                }
                int same = from.charAt(a - 1) == to.charAt(b - 1) ? 0 : 1;
                steps[a][b] = Math.min(steps[a - 1][b - 1] + same, Math.min(steps[a - 1][b], steps[a][b - 1]) + 1);
                if (a > 1 && b > 1 && from.charAt(a - 1) == to.charAt(b - 2) && from.charAt(a - 2) == to.charAt(b - 1)) {
                    steps[a][b] = Math.min(steps[a][b], steps[a - 2][b - 2] + 1);
                }
            }
        }
        return steps[from.length()][to.length()];
    }
}
