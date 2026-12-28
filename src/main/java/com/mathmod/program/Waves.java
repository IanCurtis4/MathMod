package com.mathmod.program;

import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Finds the sines and cosines of a proof that end up in what it pushes. */
final class Waves {
    private static final Set<String> WAVES = Set.of("mathmod:number_sin", "mathmod:number_cos");
    private static final Set<String> PUSHES = Set.of("mathmod:push_self", "mathmod:push_entities_plan", "mathmod:push_entities_from_plan",
            "mathmod:push_entities_along_plan");
    /** Which way and how far. */
    private static final Set<String> HOW = Set.of("vector", "outward");

    private Waves() {
    }

    /** True for a proof with a push that a wave measures. */
    static boolean push(ProgramGraph graph) {
        return graph.nodes().stream().anyMatch(node -> PUSHES.contains(node.runeId()) && measure(graph, node.id()));
    }

    /** True when a wave is a part of how this push goes. Whom it pushes does not matter. */
    static boolean measure(ProgramGraph graph, String push) {
        Set<String> waves = graph.nodes().stream().filter(node -> WAVES.contains(node.runeId())).map(ProgramNode::id).collect(Collectors.toSet());
        Set<String> before = new HashSet<>();
        graph.edges().stream().filter(edge -> edge.toNodeId().equals(push) && HOW.contains(edge.inputName()))
                .forEach(edge -> collect(graph, edge.fromNodeId(), before));
        return before.stream().anyMatch(waves::contains);
    }

    private static void collect(ProgramGraph graph, String node, Set<String> before) {
        if (before.add(node)) {
            graph.edges().stream().filter(edge -> edge.toNodeId().equals(node)).map(ProgramEdge::fromNodeId)
                    .forEach(from -> collect(graph, from, before));
        }
    }
}
