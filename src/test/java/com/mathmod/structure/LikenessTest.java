package com.mathmod.structure;

import com.mathmod.acquisition.HelperRule;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.Motion;
import com.mathmod.great.Outline;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Shape;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
import com.mathmod.structure.AxisRows.Axis;
import com.mathmod.structure.AxisRows.Fault;
import com.mathmod.structure.AxisRows.Seen;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LikenessTest {
    /** A box with its nodes as far apart as it is told. */
    private static Blueprint box(int x, int y, int z, int low) {
        List<Node> nodes = new ArrayList<>();
        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            nodes.add(new Node((i & 1) * x - 3, (i >> 1 & 1) * y + low, (i >> 2) * z - 3));
        }
        for (int i = 0; i < 8; i++) {
            for (int bit = 1; bit < 8; bit *= 2) {
                if ((i & bit) == 0) {
                    edges.add(new Edge(nodes.get(i), nodes.get(i | bit)));
                }
            }
        }
        return new Blueprint(nodes, edges, Optional.empty(), Optional.empty());
    }

    @Test
    void aPieceKeepsItsFormInAnySizeAndTurn() {
        Likeness small = Likeness.of(box(4, 4, 4, 2));
        Likeness large = Likeness.of(box(6, 6, 6, 9));
        assertEquals(small.form(), large.form());
        assertEquals(4, small.size());
        assertEquals(6, large.size());
        assertEquals(8 + 12 * 3, small.blocks());
        assertEquals(8 + 12 * 5, large.blocks());
        Blueprint flat = box(4, 2, 6, 2);
        for (int quarters = 0; quarters < 4; quarters++) {
            assertEquals(Likeness.of(flat), Likeness.of(flat.turned(quarters)));
            assertEquals(Likeness.of(flat).form(), Likeness.of(flat.larger(3).turned(quarters)).form());
        }
        assertEquals(6, Likeness.of(flat.larger(3)).size());
        assertNotEquals(small.form(), Likeness.of(flat).form());
        assertTrue(small.form().length() <= 64);
    }

    @Test
    void anArcKeepsItsFormInAnySize() {
        List<GreatProfile> arcs = List.of(new GreatProfile(true, 4), new GreatProfile(false, 3).moving(new Motion(2, 0, 4, 0)),
                GreatProfile.free(true, new Outline(List.of(new Outline.Corner(3, 1, 0), new Outline.Corner(2, 4, 1), new Outline.Corner(0, 6, 0)), false)));
        List<String> forms = new ArrayList<>();
        for (GreatProfile arc : arcs) {
            Blueprint one = new Blueprint(List.of(), List.of(), Optional.of(arc), Optional.empty());
            Blueprint two = new Blueprint(List.of(), List.of(), Optional.of(arc), Optional.of(new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12)))).larger(2);
            assertEquals(Likeness.of(one).form(), Likeness.of(two).form());
            assertEquals(2 * Likeness.of(one).size(), Likeness.of(two).size());
            forms.add(Likeness.of(one).form());
        }
        assertEquals(arcs.size(), Set.copyOf(forms).size());
        assertEquals(Likeness.of(new Blueprint(List.of(), List.of(), Optional.of(new GreatProfile(true, 5)), Optional.empty())).form(), forms.getFirst());
    }

    private static Optional<AxisRows> read(Set<Node> bars) {
        return AxisRows.read((x, y, z) -> bars.contains(new Node(x, y, z)) ? Seen.BAR : Seen.OTHER, 64);
    }

    private static Set<Node> rows(int side, int front, int up) {
        List<Node> bars = new ArrayList<>();
        for (int i = 1; i <= 64; i++) {
            if (i <= Math.abs(side)) {
                bars.add(new Node(i * Integer.signum(side), 0, 0));
            }
            if (i <= Math.abs(front)) {
                bars.add(new Node(0, 0, i * Integer.signum(front)));
            }
            if (i <= up) {
                bars.add(new Node(0, i, 0));
            }
        }
        return bars.stream().collect(Collectors.toSet());
    }

    @Test
    void threeRowsSayHowLargeARoomIs() {
        AxisRows rows = read(rows(-8, 5, 7)).orElseThrow();
        assertEquals(new AxisRows(-8, 5, 7, true), rows);
        assertTrue(rows.holds(new Node(-8, 0, 0)) && rows.holds(new Node(0, 0, 1)) && rows.holds(new Node(0, 7, 0)));
        assertFalse(rows.holds(new Node(1, 0, 0)) || rows.holds(new Node(-9, 0, 0)) || rows.holds(new Node(0, 0, 0)) || rows.holds(new Node(-1, 0, 1)));
        assertEquals(Optional.empty(), rows.fault(List.of(new Node(-2, 1, 2), new Node(-8, 7, 5))));
        assertEquals(Optional.of(new Fault(Axis.SIDE, 9, 8)), rows.fault(List.of(new Node(-9, 1, 2))));
        assertEquals(Optional.of(new Fault(Axis.FRONT, 6, 5)), rows.fault(List.of(new Node(-2, 1, 6))));
        assertEquals(Optional.of(new Fault(Axis.UP, 8, 7)), rows.fault(List.of(new Node(-2, 8, 2))));
        assertEquals(Optional.of(new Fault(Axis.SIDE, 0, 8)), rows.fault(List.of(new Node(-1, 1, 2))));
        assertEquals(Optional.of(new Fault(Axis.FRONT, 0, 5)), rows.fault(List.of(new Node(-3, 1, -2))));
    }

    @Test
    void anythingElseIsNoCorner() {
        assertEquals(Optional.empty(), read(Set.of()));
        assertEquals(Optional.empty(), read(rows(5, 5, 0)));
        assertEquals(Optional.empty(), read(rows(2, 5, 5)));
        Set<Node> four = new java.util.HashSet<>(rows(5, 5, 5));
        four.add(new Node(-1, 0, 0));
        assertEquals(Optional.empty(), read(four));
        assertFalse(AxisRows.read((x, y, z) -> x > 3 ? Seen.UNKNOWN : Seen.BAR, 64).orElseThrow().whole());
    }

    @Test
    void theServerSaysForWhomHelpersWork() {
        assertTrue(HelperRule.USUAL.allows(true) && !HelperRule.USUAL.allows(false));
        assertTrue(HelperRule.FREE.allows(false) && !HelperRule.NEVER.allows(true));
    }
}
