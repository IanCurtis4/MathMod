package com.mathmod.ritual;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Slice;
import com.mathmod.drawing.Spot;
import com.mathmod.ritual.Piece.Part;
import com.mathmod.structure.Cell;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PieceTest {
    /** A wall three away from the axis and two high, under a flat roof. */
    private static final Set<Cell> HOUSE = Set.of(cell(3, 0), cell(3, 1), cell(3, 2), cell(2, 2), cell(1, 2), cell(0, 2));

    @Test
    void aDrawingWithoutSymbolsAsksForALathe() {
        CircleReading circle = CircleReading.of(circle(ChalkDrawing.EMPTY, 2.0D));
        assertEquals(Optional.of(Ritual.LATHE), Ritual.of(circle));
        assertEquals("mathmod:lathe", Ritual.LATHE.rule());
        assertEquals(Optional.empty(), Ritual.of(CircleReading.of(ChalkDrawing.EMPTY)));
    }

    @Test
    void thePieceGrowsAsManyTimesAsItsCornersAreAway() {
        Piece piece = new Piece(round(2.0D), HOUSE);
        assertEquals(7.0D, piece.radius());
        assertEquals(6, piece.height());
        assertEquals(Optional.of(cell(3, 0)), piece.at(0, 0, -6));
        assertEquals(Optional.of(cell(3, 1)), piece.at(5, 3, 0), "each block of the mould is two blocks of the wall");
        assertEquals(Optional.empty(), piece.at(4, 3, 0), "inside it is empty, as the mould is");
        assertEquals(Optional.empty(), piece.at(0, 0, 7), "and so is everything outside");
        assertEquals(Optional.of(cell(0, 2)), piece.at(0, 5, 0), "the roof closes over the axis");
        assertEquals(Optional.empty(), piece.at(0, 6, 0));
        assertTrue(piece.at(6, 0, 3).isPresent() && piece.at(6, 0, 4).isEmpty(), "a circle has flat sides, not a single block on each");
    }

    @Test
    void theSameMouldIsAsLargeWithAnyFigure() {
        // Cavalieri: equal slices at every height make equal solids, so only the shape of the slice changes the volume.
        double disc = volume(new Piece(round(8.0D), HOUSE));
        double square = volume(new Piece(slice(ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(0.0D, -8.0D), false, ChalkColor.WHITE).drawing()), HOUSE));
        assertEquals(2.0D / Math.PI, square / disc, 0.02D, "a square takes this part of its circle in every slice");
    }

    @Test
    void aSliceIsTurnedClockwiseFromNorth() {
        List<Part> parts = new Piece(round(3.0D), HOUSE).parts(0);
        assertEquals(new Part(0, -10, cell(3, 0)), parts.get(2), "the wall is three blocks thick to the north");
        assertTrue(parts.get(3).x() > 0 && parts.getLast().x() < 0);
        assertEquals(parts.size(), new HashSet<>(parts).size());
        for (Part part : parts) {
            assertTrue(parts.contains(new Part(-part.z(), part.x(), part.mould())), "a circle has four equal sides");
        }
    }

    @Test
    void anInnerFigureDrillsThroughTheWholePiece() {
        Set<Cell> solid = Set.of(cell(0, 0), cell(1, 0), cell(2, 0));
        Piece drilled = new Piece(slice(circle(circle(ChalkDrawing.EMPTY, 4.0D), 2.0D)), solid);
        assertEquals(10.0D, drilled.radius());
        assertEquals(Optional.empty(), drilled.at(4, 0, 0));
        assertEquals(Optional.of(cell(1, 0)), drilled.at(5, 0, 0), "half as wide on the floor is half as wide in the solid");
    }

    @Test
    void theOutlineFollowsTheMould() {
        Piece cone = new Piece(round(2.0D), Set.of(cell(0, 0), cell(1, 0), cell(2, 0), cell(0, 1), cell(1, 1), cell(0, 2)));
        assertEquals(5.0D, cone.edge(0, 0.0D), 1.0E-9D);
        assertEquals(3.0D, cone.edge(2, 1.0D), 1.0E-9D);
        assertEquals(1.0D, cone.edge(5, 2.0D), 1.0E-9D);
        assertEquals(0.0D, cone.edge(6, 0.0D), "nothing is above it");
    }

    @Test
    void whatIsTooLargeDoesNotFit() {
        assertTrue(new Piece(round(7.0D), Set.of(cell(4, 0))).fits());
        assertFalse(new Piece(round(8.0D), Set.of(cell(4, 0))).fits());
        assertTrue(new Piece(round(8.0D), Set.of(cell(0, 7))).fits());
        assertFalse(new Piece(round(8.0D), Set.of(cell(0, 8))).fits());
    }

    private static double volume(Piece piece) {
        int blocks = 0;
        for (int y = 0; y < piece.height(); y++) {
            blocks += piece.parts(y).size();
        }
        return blocks;
    }

    private static Slice round(double radius) {
        return slice(circle(ChalkDrawing.EMPTY, radius));
    }

    private static Slice slice(ChalkDrawing drawing) {
        return CircleReading.of(drawing).slice().orElseThrow();
    }

    private static ChalkDrawing circle(ChalkDrawing drawing, double radius) {
        return drawing.circle(Spot.CENTER, new Spot(0.0D, -radius), false).drawing();
    }

    private static Cell cell(int away, int up) {
        return new Cell(away, up, 0);
    }
}
