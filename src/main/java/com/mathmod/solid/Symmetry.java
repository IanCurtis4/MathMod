package com.mathmod.solid;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The turns that leave a closed piece as it was. Nobody keeps a list of forms: where one side goes says where every other one
 * goes, so there are never more turns to try than sides have edges.
 */
public final class Symmetry {
    /** Each of two nodes can stand almost a block from its exact place, because of the grid. */
    private static final double GRID = 1.8D;

    private Symmetry() {
    }

    /** Where each turn takes each node. The one that turns nothing is always there. @param solid a closed one */
    public static List<Map<Node, Node>> turns(Solid solid) {
        Face first = solid.faces().getFirst();
        List<Map<Node, Node>> turns = new ArrayList<>();
        for (Face face : solid.faces()) {
            if (face.corners() == first.corners()) {
                for (int start = 0; start < face.corners(); start++) {
                    Map<Node, Node> turn = follow(solid, first, face, start);
                    if (turn != null && isStiff(solid, turn) && !turns.contains(turn)) {
                        turns.add(turn);
                    }
                }
            }
        }
        return turns;
    }

    /** The nodes that these turns take to each other, in groups. @param said what is on each node, which a turn has to leave alike */
    public static List<Set<Node>> choirs(Solid solid, List<Map<Node, Node>> turns, Map<Node, ?> said) {
        List<Map<Node, Node>> kept = turns.stream().filter(turn -> solid.nodes().stream().allMatch(node -> Objects.equals(said.get(node), said.get(turn.get(node))))).toList();
        List<Set<Node>> choirs = new ArrayList<>();
        Set<Node> done = new HashSet<>();
        for (Node node : solid.nodes()) {
            if (!done.contains(node)) {
                Set<Node> choir = new HashSet<>();
                kept.forEach(turn -> choir.add(turn.get(node)));
                done.addAll(choir);
                choirs.add(choir);
            }
        }
        return choirs;
    }

    /** From side to side over the edges. {@code null} when the sides do not fit. */
    private static Map<Node, Node> follow(Solid solid, Face from, Face to, int start) {
        Map<Node, Node> turn = new HashMap<>();
        Map<Face, Face> sides = new HashMap<>();
        Deque<Face> open = new ArrayDeque<>();
        if (!lay(from, to, start, turn)) {
            return null;
        }
        sides.put(from, to);
        open.add(from);
        while (!open.isEmpty()) {
            Face at = open.pop();
            for (int i = 0; i < at.corners(); i++) {
                Node one = at.nodes().get(i);
                Node two = at.nodes().get((i + 1) % at.corners());
                // The side beyond an edge goes along it the other way.
                Face next = beyond(solid, two, one);
                Face there = beyond(solid, turn.get(two), turn.get(one));
                if (next == null || there == null || next.corners() != there.corners()) {
                    return null;
                }
                if (sides.containsKey(next)) {
                    if (!sides.get(next).equals(there)) {
                        return null;
                    }
                    continue;
                }
                int shift = there.nodes().indexOf(turn.get(two)) - next.nodes().indexOf(two);
                if (!lay(next, there, Math.floorMod(shift, there.corners()), turn)) {
                    return null;
                }
                sides.put(next, there);
                open.add(next);
            }
        }
        return turn.size() == solid.nodes().size() && new HashSet<>(turn.values()).size() == turn.size() ? turn : null;
    }

    private static Face beyond(Solid solid, Node from, Node to) {
        return solid.faces().stream().filter(face -> face.goes(from, to)).findFirst().orElse(null);
    }

    private static boolean lay(Face from, Face to, int shift, Map<Node, Node> turn) {
        for (int i = 0; i < from.corners(); i++) {
            Node there = to.nodes().get((i + shift) % to.corners());
            Node before = turn.putIfAbsent(from.nodes().get(i), there);
            if (before != null && !before.equals(there)) {
                return false;
            }
        }
        return true;
    }

    /** A long box has the sides of a cube, but not its lengths. */
    private static boolean isStiff(Solid solid, Map<Node, Node> turn) {
        List<Node> nodes = List.copyOf(solid.nodes());
        for (int i = 0; i < nodes.size(); i++) {
            for (int j = i + 1; j < nodes.size(); j++) {
                if (Math.abs(nodes.get(i).to(nodes.get(j)).length() - turn.get(nodes.get(i)).to(turn.get(nodes.get(j))).length()) > GRID) {
                    return false;
                }
            }
        }
        return true;
    }
}
