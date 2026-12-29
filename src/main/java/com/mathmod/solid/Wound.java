package com.mathmod.solid;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a closed piece has lost: the edges through the blocks that are gone, and the sides at those edges.
 *
 * @param nodes all nodes of a side that is gone, which have nothing whole around them any more
 */
public record Wound(Set<Edge> edges, Set<Face> faces, Set<Node> nodes) {
    public static final Wound NONE = new Wound(Set.of(), Set.of(), Set.of());

    /** One corner of one side. Around a node, those that hang together are one point of what is left. */
    private record Corner(Face face, Node node) {
    }

    /** @param lost the places of the blocks that are gone */
    public static Wound of(Solid solid, Collection<Node> lost) {
        if (lost.isEmpty()) {
            return NONE;
        }
        Set<Edge> edges = new HashSet<>();
        for (Edge edge : solid.edges()) {
            if (lost.contains(edge.from()) || lost.contains(edge.to()) || edge.row().stream().anyMatch(lost::contains)) {
                edges.add(edge);
            }
        }
        Set<Face> faces = new HashSet<>();
        Set<Node> nodes = new HashSet<>();
        for (Face face : solid.faces()) {
            if (face.edges().stream().anyMatch(edges::contains)) {
                faces.add(face);
                nodes.addAll(face.nodes());
            }
        }
        return new Wound(Set.copyOf(edges), Set.copyOf(faces), Set.copyOf(nodes));
    }

    /**
     * The holes that still go through what is left, once each opening is thought closed again. An opening in a side of a ring
     * leaves its hole. One all around the ring does not.
     */
    public int holes(Solid solid) {
        List<Face> left = solid.faces().stream().filter(face -> !faces.contains(face)).toList();
        Map<Edge, List<Face>> sides = new HashMap<>();
        left.forEach(face -> face.edges().forEach(edge -> sides.computeIfAbsent(edge, any -> new ArrayList<>()).add(face)));
        Groups<Face> parts = new Groups<>();
        Groups<Corner> points = new Groups<>();
        left.forEach(face -> {
            parts.add(face);
            face.nodes().forEach(node -> points.add(new Corner(face, node)));
        });
        sides.forEach((edge, both) -> {
            if (both.size() == 2) {
                parts.join(both.get(0), both.get(1));
                points.join(new Corner(both.get(0), edge.from()), new Corner(both.get(1), edge.from()));
                points.join(new Corner(both.get(0), edge.to()), new Corner(both.get(1), edge.to()));
            }
        });
        Groups<Corner> rims = new Groups<>();
        sides.forEach((edge, both) -> {
            if (both.size() == 1) {
                Corner from = points.of(new Corner(both.getFirst(), edge.from()));
                Corner to = points.of(new Corner(both.getFirst(), edge.to()));
                rims.add(from);
                rims.add(to);
                rims.join(from, to);
            }
        });
        int euler = points.count() - sides.size() + left.size() + rims.count();
        return (2 * parts.count() - euler) / 2;
    }

    /** True for a turn that takes what is gone to what is gone. */
    boolean stays(Map<Node, Node> turn) {
        return edges.stream().allMatch(edge -> edges.contains(new Edge(turn.get(edge.from()), turn.get(edge.to()))));
    }

    /** Things that hang together. */
    private static final class Groups<T> {
        private final Map<T, T> above = new HashMap<>();

        private void add(T one) {
            above.putIfAbsent(one, one);
        }

        private T of(T one) {
            T at = one;
            while (!above.get(at).equals(at)) {
                at = above.get(at);
            }
            return at;
        }

        private void join(T one, T other) {
            above.put(of(one), of(other));
        }

        private int count() {
            return (int) above.entrySet().stream().filter(entry -> entry.getKey().equals(entry.getValue())).count();
        }
    }
}
