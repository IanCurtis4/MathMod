package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SliceTest {
    @Test
    void onlyAClosedDrawingWithoutSymbolsIsASlice() {
        assertEquals(Optional.empty(), Slice.of(ChalkDrawing.EMPTY));
        assertEquals(Optional.empty(), Slice.of(ChalkDrawing.EMPTY.line(Spot.CENTER, new Spot(0.0D, -3.0D), false).drawing()), "a loose line");
        assertEquals(Optional.empty(), Slice.of(ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -3.0D), true).drawing()), "a guide is no chalk");
        ChalkDrawing circle = circle(ChalkDrawing.EMPTY, 3.0D);
        assertTrue(CircleReading.of(circle).slice().isPresent());
        CircleReading spoken = CircleReading.of(circle.mark(new Mark(new Spot(0.0D, -3.0D), Sign.SELF, 0)).drawing());
        assertTrue(spoken.slice().isEmpty() && spoken.speaks(), "a symbol makes it something to read");
        assertFalse(CircleReading.of(circle).speaks(), "and without one it still says nothing");
    }

    @Test
    void theSliceReachesAsFarAsItsEdge() {
        Slice disc = Slice.of(circle(ChalkDrawing.EMPTY, 3.0D)).orElseThrow();
        assertEquals(3.0D, disc.radius());
        assertEquals(2.0D, disc.reach(0.0D, 6.0D), 1.0E-9D, "two of these slices reach twice as far");

        Slice square = Slice.of(figure(circle(ChalkDrawing.EMPTY, 4.0D), 4, 1, 4.0D)).orElseThrow();
        assertEquals(1, square.edge().size(), "the circle around the corners only helped to draw it");
        assertEquals(1.0D, square.reach(0.0D, -4.0D), 1.0E-9D, "a corner");
        assertEquals(1.0D, square.reach(2.0D, 2.0D), 1.0E-9D, "the middle of a side");
        assertEquals(1.0D, square.reach(-1.0D, 3.0D), 1.0E-9D, "and a place between them");

        Slice star = Slice.of(figure(ChalkDrawing.EMPTY, 5, 2, 5.0D)).orElseThrow();
        assertEquals(1.0D, star.reach(0.0D, -5.0D), 1.0E-9D);
        double notch = 5.0D * Math.cos(Math.PI * 0.4D) / Math.cos(Math.PI * 0.2D);
        assertEquals(1.0D, star.reach(0.0D, notch), 1.0E-9D, "between two points, a star comes close to its middle");
    }

    @Test
    void equalFiguresThatCrossAreOneEdge() {
        ChalkDrawing drawing = figure(ChalkDrawing.EMPTY, 3, 1, 3.0D);
        Spot corner = Spot.CENTER.at(3.0D, Math.PI / 3.0D);
        drawing = drawing.figure(new Shape(3, 1), Spot.CENTER, corner, false, ChalkColor.WHITE).drawing();
        Slice hexagram = Slice.of(drawing).orElseThrow();
        assertEquals(2, hexagram.edge().size());
        assertTrue(hexagram.hole().isEmpty());
        assertEquals(1.0D, hexagram.reach(corner.x(), corner.z()), 1.0E-9D, "the points of both triangles belong to it");
    }

    @Test
    void theNextFigureInsideIsAHole() {
        Slice ring = Slice.of(circle(figure(ChalkDrawing.EMPTY, 6, 1, 4.0D), 2.0D)).orElseThrow();
        assertEquals(6, ring.edge().getFirst().shape().corners());
        assertTrue(ring.hollow(0.0D, 1.9D, 1.0D) && !ring.hollow(0.0D, 2.1D, 1.0D));
        assertTrue(ring.hollow(0.0D, 5.9D, 3.0D) && !ring.hollow(0.0D, 6.1D, 3.0D), "it grows with the slice");
        assertFalse(ring.crowded());
        assertTrue(Slice.of(circle(circle(circle(ChalkDrawing.EMPTY, 4.0D), 2.0D), 1.0D)).orElseThrow().crowded(), "a third circle has no meaning");
    }

    @Test
    void theEdgeSaysTheColour() {
        ChalkDrawing dyed = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.SPACE).drawing();
        assertEquals(ChalkColor.SPACE, Slice.of(circle(dyed, 1.0D)).orElseThrow().color());
        assertEquals(ChalkColor.WHITE, Slice.of(circle(dyed, 4.0D)).orElseThrow().color());
    }

    private static ChalkDrawing circle(ChalkDrawing drawing, double radius) {
        return drawing.circle(Spot.CENTER, new Spot(0.0D, -radius), false).drawing();
    }

    private static ChalkDrawing figure(ChalkDrawing drawing, int corners, int step, double radius) {
        return drawing.figure(new Shape(corners, step), Spot.CENTER, new Spot(0.0D, -radius), false, ChalkColor.WHITE).drawing();
    }
}
