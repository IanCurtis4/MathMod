package com.mathmod.drawing;

import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.cipher.CipherText;
import com.mathmod.guide.Lessons;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChordTest {
    private static final double DEGREE = Math.PI / 180.0D;

    private static Optional<Double> square(double at, boolean refined) {
        return new Chord(4, 0.0D, at, 0.25D, false, refined).direction();
    }

    @Test
    void aRefinedChordGoesAlongTheCircle() {
        for (int i = 0; i < 40; i++) {
            double share = i / 40.0D;
            double angle = new Chord(0, 0.0D, share, 0.25D, false, true).direction().orElseThrow();
            assertEquals(0.0D, Math.IEEEremainder(angle - Math.PI / 2.0D - share * Math.PI * 2.0D, Math.PI * 2.0D), DEGREE / 10.0D);
            double back = new Chord(0, 0.0D, share, -0.25D, false, true).direction().orElseThrow();
            assertEquals(Math.PI, Math.abs(Math.IEEEremainder(angle - back, Math.PI * 2.0D)), DEGREE / 5.0D, "the other way");
        }
    }

    @Test
    void aWholeChordCutsToTheInside() {
        assertEquals(135.0D * DEGREE, new Chord(0, 0.0D, 0.0D, 0.25D, false, false).direction().orElseThrow(), 1.0E-9D);
    }

    @Test
    void aSideHasADirectionAndACornerHasNone() {
        assertEquals(135.0D * DEGREE, square(0.125D, true).orElseThrow(), 1.0E-6D);
        assertEquals(135.0D * DEGREE, square(0.2D, true).orElseThrow(), 1.0E-6D);
        assertTrue(square(0.25D, true).isEmpty(), "each side says something else");
        assertTrue(square(0.0D, true).isEmpty());
        assertTrue(square(0.25D, false).isPresent(), "a whole chord starts anywhere");
    }

    @Test
    void theWayOutMeetsTheSideWhereItSays() {
        Chord path = new Chord(3, 0.3D, 0.0D, 0.25D, false, false);
        for (int i = 0; i < 30; i++) {
            double angle = 0.3D + i * 0.2D;
            assertEquals(0.0D, Math.IEEEremainder(Spot.CENTER.angleTo(path.on(5.0D, path.along(angle))) - angle, Math.PI * 2.0D), 1.0E-9D);
        }
    }

    /** One of a sum that grows without an end, and one that jumps. */
    @Test
    void whatNeverSettlesHasNoLimit() {
        assertTrue(Refining.<Double>of(step -> Optional.of(Math.log(1.0D / step)), 1.0D, (one, other) -> Math.abs(one - other), 0.01D).isEmpty());
        assertEquals(6.0D, Refining.<Double>of(step -> Optional.of(((3.0D + step) * (3.0D + step) - 9.0D) / step), 1.0D, (one, other) -> Math.abs(one - other), 0.05D).orElseThrow(), 0.05D);
    }

    private static ChalkDrawing drawing(Sign start, Sign end) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -5.0D), false).drawing();
        drawing = drawing.figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        DrawnFigures.Figure triangle = DrawnFigures.figures(drawing, Spot.CENTER).getFirst();
        drawing = drawing.mark(new Mark(triangle.corner(0), Sign.CREATURES, 0)).drawing().mark(new Mark(triangle.corner(1), Sign.CHORD, 0)).drawing();
        Spot north = new Spot(0.0D, -5.0D);
        Spot east = new Spot(5.0D, 0.0D);
        drawing = drawing.line(north, east, false).drawing();
        drawing = start == null ? drawing : drawing.mark(new Mark(north, start, 0)).drawing();
        return end == null ? drawing : drawing.mark(new Mark(east, end, 0)).drawing();
    }

    @Test
    void aCircleReadsItsChord() {
        for (Sign start : new Sign[]{null, Sign.GAP}) {
            for (Sign end : new Sign[]{null, Sign.REFINE}) {
                ChalkDrawing drawing = drawing(start, end);
                CircleReading reading = CircleReading.of(drawing);
                if (start == null && end == null) {
                    assertEquals(CircleReading.Problem.NO_CHORD, reading.trouble().problem());
                    continue;
                }
                assertTrue(!NetworkReading.of(drawing).speaks(), "it is no list");
                assertTrue(reading.found(), () -> "" + reading.trouble());
                Chord chord = reading.phrases().getFirst().chord().orElseThrow();
                assertEquals(new Chord(0, 0.0D, 0.0D, 0.25D, start != null, end != null), chord);
                ChalkFunction function = ChalkFunction.of(drawing).orElseThrow();
                assertTrue(function.fits(), "the window writes it again");
                String copy = CipherText.of(new Cipher("whirl", "Girar", "", CipherPixels.parse(Lessons.ARROW).result(), List.of(), function));
                assertEquals(function, CipherText.any(copy).orElseThrow().function(), "a Cipher keeps it");
            }
        }
    }

    @Test
    void aSquareIsAPathAndNoFrame() {
        ChalkDrawing drawing = drawing(null, null);
        for (Mark mark : List.copyOf(drawing.marks())) {
            assertTrue(mark.sign() == Sign.CREATURES || mark.sign() == Sign.CHORD);
        }
        ChalkDrawing square = ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(0.0D, -6.0D), false, ChalkColor.WHITE).drawing()
                .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing()
                .mark(new Mark(new Spot(0.0D, -3.0D), Sign.CREATURES, 0)).drawing();
        Spot corner = Spot.CENTER.at(3.0D, Math.PI * 2.0D / 3.0D);
        square = square.mark(new Mark(corner, Sign.CHORD, 0)).drawing().line(new Spot(3.0D, -3.0D), new Spot(3.0D, 3.0D), false).drawing()
                .mark(new Mark(new Spot(3.0D, 3.0D), Sign.REFINE, 0)).drawing();
        CircleReading reading = CircleReading.of(square);
        assertTrue(reading.found(), () -> "" + reading.trouble());
        assertTrue(reading.frames().isEmpty(), "what the chord walks on turns nothing");
        assertEquals(4, reading.phrases().getFirst().chord().orElseThrow().corners());
        assertTrue(ChalkFunction.of(ChalkFunction.of(reading.phrases().isEmpty() ? ChalkDrawing.EMPTY : square).orElseThrow().drawing()).isPresent());
        ChalkDrawing edge = square.without(square.markAt(new Spot(3.0D, 3.0D), Spot.SAME).orElseThrow());
        edge = edge.line(new Spot(0.0D, -6.0D), new Spot(3.0D, 3.0D), false).drawing().mark(new Mark(new Spot(3.0D, 3.0D), Sign.REFINE, 0)).drawing();
        assertEquals(CircleReading.Problem.NO_CHORD, CircleReading.of(edge).trouble().problem(), "two lines end at the symbol");
    }
}
