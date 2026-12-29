package com.mathmod.solid;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Reads a piece from the blocks that stand there. An edge is a whole row of chalk blocks between two nodes, and a side is a
 * flat ring of edges with nothing across it, so nobody has to say which form it is.
 *
 * @param solid what was read, or {@code null}
 * @param fault what is wrong, or {@code null}
 * @param where the blocks that the fault is about
 */
public record SolidReading(Solid solid, Fault fault, List<Node> where) {
    /** The nodes of one piece. A football has 60. */
    public static final int MOST_NODES = 60;
    public static final int MOST_FACES = 32;
    /** Shorter rows leave no room to tell one direction from another. */
    public static final double SHORTEST = 5.0D;
    /** The corners of one side. */
    public static final int MOST_CORNERS = 12;
    /** Blocks that a node may be off the plane of its side, because it stands in the grid. */
    private static final double OFF = 0.9D;
    /** The same while a side is still open and its plane only guessed. */
    private static final double OFF_AT_FIRST = 2.5D;
    /** A bound on the work for a piece that somebody built to be slow. */
    private static final int MOST_STEPS = 200_000;

    public enum Fault {
        /** Less than two nodes. */
        NO_NODES,
        TOO_MANY_NODES,
        TOO_MANY_FACES,
        /** A node that no whole row of chalk reaches. */
        LOOSE_NODE,
        /** Chalk that is in no whole row between two nodes. */
        LOOSE_CHALK,
        /** Two pieces, or more. */
        APART,
        /** More than two sides at one edge, so nobody can tell which is outside. */
        TANGLED
    }

    public static SolidReading read(Collection<Node> nodes, Collection<Node> chalk) {
        TreeSet<Node> corners = new TreeSet<>(nodes);
        Set<Node> rows = new HashSet<>(chalk);
        if (corners.size() < 2) {
            return fault(Fault.NO_NODES, corners);
        }
        if (corners.size() > MOST_NODES) {
            return fault(Fault.TOO_MANY_NODES, corners);
        }
        Set<Edge> edges = edges(corners, rows);
        Map<Node, Set<Node>> next = new TreeMap<>();
        corners.forEach(node -> next.put(node, new TreeSet<>()));
        edges.forEach(edge -> {
            next.get(edge.from()).add(edge.to());
            next.get(edge.to()).add(edge.from());
            edge.row().forEach(rows::remove);
        });
        if (!rows.isEmpty()) {
            return fault(Fault.LOOSE_CHALK, new TreeSet<>(rows));
        }
        List<Node> loose = corners.stream().filter(node -> next.get(node).isEmpty()).toList();
        if (!loose.isEmpty()) {
            return fault(Fault.LOOSE_NODE, loose);
        }
        List<Node> apart = apart(corners, next);
        if (!apart.isEmpty()) {
            return fault(Fault.APART, apart);
        }
        List<Face> faces = outside(new Rings(next).all());
        Map<Edge, Integer> count = count(faces);
        List<Node> tangled = count.entrySet().stream().filter(entry -> entry.getValue() > 2).flatMap(entry -> entry.getKey().row().stream()).toList();
        if (!tangled.isEmpty()) {
            return fault(Fault.TANGLED, tangled);
        }
        if (faces.size() > MOST_FACES) {
            return fault(Fault.TOO_MANY_FACES, List.of());
        }
        return new SolidReading(new Solid(Collections.unmodifiableSortedSet(corners), Collections.unmodifiableSet(edges), turned(faces)), null, List.of());
    }

    private static SolidReading fault(Fault fault, Collection<Node> where) {
        return new SolidReading(null, fault, List.copyOf(where));
    }

    private static Set<Edge> edges(TreeSet<Node> corners, Set<Node> rows) {
        List<Node> all = List.copyOf(corners);
        Set<Edge> edges = new LinkedHashSet<>();
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                Edge edge = new Edge(all.get(i), all.get(j));
                if (edge.length() >= SHORTEST && rows.containsAll(edge.row())) {
                    edges.add(edge);
                }
            }
        }
        return edges;
    }

    /** The nodes that the first one is not joined to. */
    private static List<Node> apart(TreeSet<Node> corners, Map<Node, Set<Node>> next) {
        Set<Node> seen = new HashSet<>(Set.of(corners.first()));
        Deque<Node> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            next.get(open.pop()).stream().filter(seen::add).forEach(open::push);
        }
        return corners.stream().filter(node -> !seen.contains(node)).toList();
    }

    private static Map<Edge, Integer> count(Collection<Face> faces) {
        Map<Edge, Integer> count = new HashMap<>();
        faces.forEach(face -> face.edges().forEach(edge -> count.merge(edge, 1, Integer::sum)));
        return count;
    }

    /**
     * Without the rings that go through the inside, like the belt of an octahedron or the wall between two pieces that were
     * joined. Each edge of such a ring already has its two sides. The largest go first.
     */
    private static List<Face> outside(List<Face> rings) {
        List<Face> left = new ArrayList<>(rings);
        left.sort(Comparator.comparingInt(Face::corners).thenComparingDouble(face -> face.area().length()).reversed());
        Map<Edge, Integer> count = count(left);
        left.removeIf(ring -> {
            boolean inside = ring.edges().stream().allMatch(edge -> count.get(edge) > 2);
            if (inside) {
                ring.edges().forEach(edge -> count.merge(edge, -1, Integer::sum));
            }
            return inside;
        });
        return left;
    }

    /** All sides turned the same way around, and outward when they close a space. */
    private static List<Face> turned(List<Face> faces) {
        List<Face> open = new ArrayList<>(faces);
        List<Face> done = new ArrayList<>();
        while (!open.isEmpty()) {
            int from = done.size();
            done.add(open.removeFirst());
            for (int i = from; i < done.size(); i++) {
                Face face = done.get(i);
                for (int side = 0; side < face.corners(); side++) {
                    Node one = face.nodes().get(side);
                    Node other = face.nodes().get((side + 1) % face.corners());
                    for (Face beside : List.copyOf(open)) {
                        if (beside.goes(one, other) || beside.goes(other, one)) {
                            open.remove(beside);
                            done.add(beside.goes(one, other) ? beside.turned() : beside);
                        }
                    }
                }
            }
            List<Face> group = done.subList(from, done.size());
            if (group.stream().mapToDouble(face -> face.area().dot(face.middle().minus(group.getFirst().middle()))).sum() < 0.0D) {
                group.replaceAll(Face::turned);
            }
        }
        return List.copyOf(done);
    }

    /** Finds every flat ring of edges with no edge across it. */
    private static final class Rings {
        private final Map<Node, Set<Node>> next;
        private final Map<Set<Node>, Face> found = new HashMap<>();
        private final List<Node> path = new ArrayList<>();
        private int steps;

        private Rings(Map<Node, Set<Node>> next) {
            this.next = next;
        }

        private List<Face> all() {
            for (Node first : next.keySet()) {
                path.add(first);
                for (Node second : next.get(first)) {
                    if (second.compareTo(first) > 0) {
                        path.add(second);
                        grow();
                        path.removeLast();
                    }
                }
                path.removeLast();
            }
            return found.values().stream().sorted(Comparator.comparing(face -> face.nodes().toString())).toList();
        }

        /** Every ring starts at its lowest node, so that each is found from one place only. */
        private void grow() {
            Node first = path.getFirst();
            Node last = path.getLast();
            for (Node node : next.get(last)) {
                if (node.compareTo(first) <= 0 || path.contains(node) || ++steps > MOST_STEPS || crosses(node) || !flat(node)) {
                    continue;
                }
                path.add(node);
                if (next.get(node).contains(first)) {
                    Face face = new Face(path);
                    if (face.bent() <= OFF) {
                        found.putIfAbsent(new HashSet<>(path), face);
                    }
                } else if (path.size() < MOST_CORNERS) {
                    grow();
                }
                path.removeLast();
            }
        }

        /** True when an edge joins the node with the middle of the path. */
        private boolean crosses(Node node) {
            return path.subList(1, path.size() - 1).stream().anyMatch(next.get(node)::contains);
        }

        private boolean flat(Node node) {
            if (path.size() < 3) {
                return true;
            }
            Vec from = path.getFirst().vec();
            Vec out = Vec.ZERO;
            for (int i = 1; i + 1 < path.size(); i++) {
                out = out.plus(path.get(i).vec().minus(from).cross(path.get(i + 1).vec().minus(from)));
            }
            return Math.abs(node.vec().minus(from).dot(out.unit())) <= OFF_AT_FIRST;
        }
    }
}
