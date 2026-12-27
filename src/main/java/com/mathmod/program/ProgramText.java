package com.mathmod.program;

import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/** A program in one line, as a function of functions. It is only there to be read. */
public final class ProgramText {
    /** Letters. What several others share is written once for each of them, so a small program can be very long. */
    static final int LONGEST = 200;
    private static final String CONSTANT = "constant_";
    private static final String VECTOR = "vector_from_numbers";

    private ProgramText() {
    }

    public static String of(ProgramGraph graph) {
        Map<String, ProgramNode> nodes = graph.nodes().stream().collect(Collectors.toMap(ProgramNode::id, Function.identity(), (first, second) -> first));
        StringBuilder text = new StringBuilder();
        write(graph, nodes, graph.outputNodeId(), text, 0);
        return text.length() <= LONGEST ? text.toString() : text.substring(0, LONGEST - 1) + "…";
    }

    private static void write(ProgramGraph graph, Map<String, ProgramNode> nodes, String id, StringBuilder text, int depth) {
        ProgramNode node = nodes.get(id);
        // Nobody has looked yet whether it goes in circles.
        if (node == null || depth > nodes.size() || text.length() > LONGEST) {
            text.append('?');
            return;
        }
        String name = node.runeId().substring(node.runeId().indexOf(':') + 1);
        List<ProgramEdge> inputs = graph.edges().stream().filter(edge -> edge.toNodeId().equals(id)).toList();
        if (name.startsWith(CONSTANT) && !node.constants().isEmpty()) {
            text.append(String.join(", ", new TreeMap<>(node.constants()).values()));
            return;
        }
        text.append(name.equals(VECTOR) ? "" : name);
        if (inputs.isEmpty() && node.constants().isEmpty()) {
            return;
        }
        text.append('(');
        for (int i = 0; i < inputs.size(); i++) {
            text.append(i == 0 ? "" : ", ");
            write(graph, nodes, inputs.get(i).fromNodeId(), text, depth + 1);
        }
        text.append(inputs.isEmpty() || node.constants().isEmpty() ? "" : ", ").append(String.join(", ", new TreeMap<>(node.constants()).values())).append(')');
    }
}
