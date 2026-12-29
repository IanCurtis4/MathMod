package com.mathmod.ritual;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Slice;
import com.mathmod.drawing.Spot;
import com.mathmod.ritual.Piece.Part;
import com.mathmod.solid.Itself;
import com.mathmod.structure.Cell;
import java.util.Arrays;
import java.util.ArrayList;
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

    /** Cut in thirds where a cube has its corners and the middles of its edges, a full block becomes a sponge. */
    @Test
    void aPieceInTheAirSaysWhichPartsGoUp() {
        List<Itself.Part> twenty = new ArrayList<>();
        for (int i = 0; i < 27; i++) {
            double[] at = {i % 3 / 2.0D, i / 3 % 3 / 2.0D, i / 9 / 2.0D};
            if (Arrays.stream(at).filter(part -> part == 0.5D).count() < 2) {
                twenty.add(new Itself.Part(at[0], at[1], at[2], 3));
            }
        }
        Slice square = slice(ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(3.0D, -3.0D), false, ChalkColor.WHITE).drawing());
        Piece sponge = new Piece(square, block(5, 7), new Itself(twenty, Itself.TO_THE_BLOCK, List.of(false, false, false)));
        assertEquals(27, sponge.side());
        assertEquals(8000.0D, volume(sponge), "three times into itself");
        assertTrue(sponge.parts(0).stream().noneMatch(part -> Math.max(Math.abs(part.x()), Math.abs(part.z())) <= 4), "its hole is as wide as the place of the structure");
        assertEquals(20 * 729.0D, volume(new Piece(square, block(5, 7), new Itself(twenty, 1, List.of(false, false, false)))), "an amount stops it");

        // Four corners below and one on top, and halves.
        List<Itself.Part> five = List.of(new Itself.Part(0, 0, 0, 2), new Itself.Part(1, 0, 0, 2), new Itself.Part(0, 0, 1, 2), new Itself.Part(1, 0, 1, 2), new Itself.Part(0.5D, 1, 0.5D, 2));
        Slice wider = slice(ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(4.0D, -4.0D), false, ChalkColor.WHITE).drawing());
        Piece pyramid = new Piece(wider, block(5, 6), new Itself(five, Itself.TO_THE_BLOCK, List.of(false, false, false)));
        assertEquals(32, pyramid.side());
        assertEquals(3125.0D, volume(pyramid));

        // A flat piece says nothing about the height.
        List<Itself.Part> eight = twenty.stream().filter(part -> part.y() == 0.0D).toList();
        Piece shaft = new Piece(square, block(5, 7), new Itself(eight, Itself.TO_THE_BLOCK, List.of(false, true, false)));
        assertEquals(512.0D * shaft.height(), volume(shaft));
    }

    private static Set<Cell> block(int wide, int high) {
        Set<Cell> cells = new HashSet<>();
        for (int i = 0; i < wide * high; i++) {
            cells.add(cell(i % wide, i / wide));
        }
        return cells;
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
