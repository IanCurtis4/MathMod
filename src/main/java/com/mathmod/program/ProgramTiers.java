package com.mathmod.program;

import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.RuneTier;
import com.mathmod.runes.RuneRegistry;

public final class ProgramTiers {
    /** The highest tier a talisman can receive away from a Demonstration Table. */
    public static final RuneTier IN_HAND = RuneTier.FUNDAMENTAL;

    private ProgramTiers() {
    }

    public static RuneTier requiredTier(ProgramGraph graph) {
        RuneTier required = RuneTier.FUNDAMENTAL;
        for (var node : graph.nodes()) {
            RuneTier nodeTier = ProgramStorage.definition(node.runeId())
                    .map(definition -> definition.tier())
                    .orElse(RuneTier.FUNDAMENTAL);
            if (nodeTier.level() > required.level()) {
                required = nodeTier;
            }
        }
        return required;
    }

    static RuneTier requiredTier(ProgramGraph graph, RuneRegistry runes) {
        RuneTier required = RuneTier.FUNDAMENTAL;
        for (var node : graph.nodes()) {
            RuneTier nodeTier = runes.find(node.runeId())
                    .map(definition -> definition.tier())
                    .orElse(RuneTier.FUNDAMENTAL);
            if (nodeTier.level() > required.level()) {
                required = nodeTier;
            }
        }
        return required;
    }
}
