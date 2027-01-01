package com.mathmod.structure;

import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Shape;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.Motion;
import com.mathmod.great.Outline;
import com.mathmod.solid.Node;
import com.mathmod.solid.Solid;
import com.mathmod.solid.SolidReading;
import com.mathmod.structure.Blueprint.Problem;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlueprintTest {
    /** One that no manual shows: a slanted roof over three corners, each side of another length. */
    private static Solid odd() {
        return solid(List.of(new Node(-5, 2, -4), new Node(7, 3, -2), new Node(1, 2, 8), new Node(2, 11, 1)), new int[][]{{0, 1}, {1, 2}, {2, 0}, {0, 3}, {1, 3}, {2, 3}});
    }

    private static Solid octahedron() {
        return solid(List.of(new Node(0, 1, 0), new Node(0, 13, 0), new Node(0, 7, -6), new Node(6, 7, 0), new Node(0, 7, 6), new Node(-6, 7, 0)),
                new int[][]{{0, 2}, {0, 3}, {0, 4}, {0, 5}, {1, 2}, {1, 3}, {1, 4}, {1, 5}, {2, 3}, {3, 4}, {4, 5}, {5, 2}});
    }

    private static Solid solid(List<Node> nodes, int[][] rows) {
        Set<Node> bars = new HashSet<>();
        for (int[] row : rows) {
            bars.addAll(Node.between(nodes.get(row[0]), nodes.get(row[1])));
        }
        Solid solid = SolidReading.read(nodes, bars).solid();
        assertTrue(solid != null && solid.closed());
        return solid;
    }

    @Test
    void anyPieceReadsTheSameAfterEachQuarterTurn() {
        for (Solid solid : List.of(odd(), octahedron())) {
            Blueprint form = Blueprint.of(solid);
            assertTrue(form.isSound() && form.isPiece());
            for (int quarters = 0; quarters < 4; quarters++) {
                assertEquals(Optional.empty(), form.turned(quarters).problem(), "after " + quarters);
            }
            assertEquals(form, form.turned(4));
            assertEquals(form, form.turned(1).turned(3));
        }
    }

    @Test
    void aLargerPieceStandsAsHighAndKeepsToTheLimits() {
        Blueprint form = Blueprint.of(octahedron());
        Blueprint twice = form.larger(2);
        assertEquals(Optional.empty(), twice.problem());
        assertEquals(new Node(0, 1, 0), twice.nodes().getFirst());
        assertEquals(new Node(0, 25, 0), twice.nodes().getLast());
        assertEquals(12 * 5, form.bars().size());
        assertEquals(12 * 11, twice.bars().size());
        assertEquals(Optional.of(Problem.HIGH), form.larger(4).problem());
        assertEquals(Optional.of(Problem.WIDE), form.larger(5).problem());
        assertEquals(Optional.empty(), Blueprint.of(odd()).larger(3).problem());
    }

    @Test
    void anArcGrowsWithItsFigureAndKeepsToTheirLimits() {
        GreatFigure figure = new GreatFigure(new Shape(4, 1), new Cell(0, -12), Set.of(1, 2));
        Blueprint form = Blueprint.of(new GreatProfile(true, 3, GreatProfile.Drawn.ALL), Optional.of(figure));
        assertTrue(form.isSound() && !form.isPiece());
        assertTrue(form.figure().orElseThrow().traced().isEmpty() && !form.profile().orElseThrow().stands(), "no chalk goes along");
        Blueprint now = form.larger(2).turned(1);
        assertEquals(Optional.empty(), now.problem());
        assertEquals(new Cell(24, 0), now.figure().orElseThrow().first());
        assertEquals(new GreatProfile(false, 6), now.profile().orElseThrow());
        assertEquals(Optional.of(Problem.FIGURE), form.larger(3).problem());
        assertEquals(Optional.of(Problem.OUTLINE), Blueprint.of(new GreatProfile(true, 5), Optional.empty()).larger(2).problem());
        assertEquals(Optional.of(Problem.STEP), Blueprint.of(GreatProfile.tip(true, 7), Optional.empty()).larger(2).problem());
        assertEquals(Optional.empty(), Blueprint.of(GreatProfile.pole(true), Optional.empty()).larger(2).problem());
    }

    @Test
    void aFreeOutlineGrowsFromItsLowestPlace() {
        Outline cone = new Outline(List.of(new Outline.Corner(0, 1, 0), new Outline.Corner(4, 1, 0), new Outline.Corner(0, 7, 0)), false);
        assertTrue(cone.fits());
        Blueprint form = Blueprint.of(GreatProfile.free(true, cone), Optional.empty());
        GreatProfile twice = form.larger(2).profile().orElseThrow();
        assertEquals(Optional.empty(), form.larger(2).problem());
        assertEquals(8, twice.radius());
        assertEquals(13, twice.top());
        assertEquals(Optional.of(Problem.OUTLINE), form.larger(3).problem());
        assertEquals(Optional.of(Problem.MOTION), Blueprint.of(GreatProfile.box(true, 2, 2).moving(new Motion(1, 0, 5, 0)), Optional.empty()).larger(2).problem());
    }
}
