package com.mathmod.ruin;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/** The rules of the giant ruins in force. */
public final class GreatRuins {
    /** What a file gave: a rule, or why it was refused. Neither when nobody has the file. */
    record Read(GreatRuinRule rule, String refused) {
        static final Read NOTHING = new Read(null, null);
    }

    /** The last valid file of each one. Empty before the first one of a world. */
    private static volatile Map<GreatRuin, GreatRuinRule> valid = Map.of();

    private GreatRuins() {
    }

    public static GreatRuinRule rule(GreatRuin ruin) {
        return valid.getOrDefault(ruin, ruin.shipped());
    }

    /**
     * Puts what was read in force. A refused file changes nothing: the last valid one stays, or else the rule that the mod
     * ships, and the warning says which of the two.
     */
    static void publish(Map<GreatRuin, Read> read, Consumer<String> warn) {
        Map<GreatRuin, GreatRuinRule> next = new EnumMap<>(GreatRuin.class);
        read.forEach((ruin, file) -> {
            GreatRuinRule before = valid.get(ruin);
            if (file.rule() != null) {
                next.put(ruin, file.rule());
            } else if (file.refused() != null) {
                if (before != null) {
                    next.put(ruin, before);
                }
                warn.accept("Rejected giant ruin " + ruin.id() + " from " + file.refused() + ". " + (before != null
                        ? "Its last valid rule stays" : "There was no valid rule before, so the one that the mod ships counts"));
            }
        });
        valid = Map.copyOf(next);
    }

    /** Keeps the rules of one world from leaking into the next one opened in the same game. */
    static void forget() {
        valid = Map.of();
    }
}
