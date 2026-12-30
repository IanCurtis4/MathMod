package com.mathmod.drawing;

import com.mathmod.drawing.Writing.Piece;
import com.mathmod.drawing.Writing.Tool;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WritingTest {
    private static ChalkDrawing polygon(ChalkDrawing drawing, int corners, double radius) {
        return drawing.figure(new Shape(corners, 1), Spot.CENTER, Spot.CENTER.at(radius, 0.0D), false, ChalkColor.WHITE).drawing();
    }

    /** Drawn from the inside out and with a guide, it is still written from the outside in. */
    private static ChalkDrawing altar() {
        ChalkDrawing drawing = polygon(ChalkDrawing.EMPTY, 4, 3.0D).circle(Spot.CENTER, new Spot(4.0D, 0.0D), false).drawing()
                .line(new Spot(-4.0D, -4.0D), new Spot(4.0D, 4.0D), true).drawing();
        return drawing.mark(new Mark(Spot.CENTER.at(3.0D, 0.0D), Sign.TIME, 2)).drawing()
                .mark(new Mark(Spot.CENTER.at(3.0D, Math.PI / 2.0D), Sign.SELF, 0)).drawing()
                .mark(new Mark(Spot.CENTER.at(3.0D, Math.PI), Sign.SWIFTNESS, 0)).drawing()
                .mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing();
    }

    @Test
    void theHandGoesFromTheOutsideIn() {
        List<Piece> pieces = Writing.of(altar()).pieces();
        assertEquals(List.of(Tool.COMPASS, Tool.RULER, Tool.CHALK, Tool.CHALK, Tool.CHALK, Tool.CHALK), pieces.stream().map(Piece::tool).toList());
        assertEquals(new Shape(4, 1), pieces.get(1).shape());
        assertEquals(4, pieces.get(1).strokes().size());
        // From the corner that starts the figure, clockwise, and the middle last.
        assertEquals(List.of(Sign.SELF, Sign.SWIFTNESS, Sign.TIME, Sign.SIGNAL), pieces.stream().skip(2).map(piece -> piece.mark().sign()).toList());
    }

    @Test
    void theChalkIsWhatTheToolsTake() {
        Writing writing = Writing.of(altar());
        // 25.1 blocks of circle, four sides of 4.2 blocks and four symbols.
        assertEquals(List.of(26, 20, 8, 8, 8, 8), writing.pieces().stream().map(Piece::chalk).toList());
        assertEquals(78, writing.chalk());
    }

    @Test
    void theSidesOfAFigureFollowEachOther() {
        for (Shape shape : Shape.ALL) {
            ChalkDrawing drawing = ChalkDrawing.EMPTY.figure(shape, Spot.CENTER, Spot.CENTER.at(5.0D, 0.3D), false, ChalkColor.WHITE).drawing();
            List<Piece> pieces = Writing.of(drawing).pieces();
            assertEquals(1, pieces.size(), shape.id());
            List<Stroke> strokes = pieces.getFirst().strokes();
            assertEquals(shape.corners(), strokes.size(), shape.id());
            for (int i = 1; i < strokes.size(); i++) {
                assertTrue(((Stroke.Line) strokes.get(i - 1)).to().same(((Stroke.Line) strokes.get(i)).from()), shape.id());
            }
        }
    }

    @Test
    void nothingIsLostOrDrawnTwice() {
        ChalkDrawing drawing = altar().line(new Spot(5.0D, 5.0D), new Spot(6.0D, 7.0D), false).drawing()
                .circle(new Spot(0.0D, -3.0D), new Spot(1.0D, -3.0D), false).drawing();
        Writing writing = Writing.of(drawing);
        List<Stroke> strokes = new ArrayList<>(writing.pieces().stream().flatMap(piece -> piece.strokes().stream()).toList());
        assertEquals(drawing.withoutGuides().strokes().size(), strokes.size());
        assertTrue(drawing.withoutGuides().strokes().stream().allMatch(stroke -> strokes.stream().anyMatch(stroke::covers)));
        assertEquals(drawing.marks().size(), writing.at(writing.ticks()).done().marks().size());
        assertEquals(writing.pieces().size(), writing.at(writing.ticks()).piece());
    }

    @Test
    void timeDrawsOnePieceAtATime() {
        Writing writing = Writing.of(altar());
        Writing.Moment start = writing.at(0.0D);
        assertTrue(start.done().isEmpty() && start.fresh().isEmpty() && start.piece() == 0);
        Writing.Moment half = writing.at(writing.start(1) / 2.0D);
        assertTrue(half.done().isEmpty());
        assertEquals(Math.PI * 4.0D, half.fresh().stream().mapToDouble(Stroke::length).sum(), 0.02D);
        Writing.Moment figure = writing.at(writing.start(1));
        assertEquals(1, figure.done().strokes().size());
        assertEquals(1, figure.piece());
        assertEquals(1, writing.at(writing.start(3)).done().marks().size());
    }

    @Test
    void anEmptyDrawingIsDoneAtOnce() {
        Writing writing = Writing.of(ChalkDrawing.EMPTY);
        assertEquals(0.0D, writing.ticks());
        assertEquals(0, writing.at(0.0D).piece());
    }
}
