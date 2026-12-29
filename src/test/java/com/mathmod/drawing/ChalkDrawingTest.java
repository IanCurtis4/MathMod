package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real constructions, step by step, with nothing but the spots the drawing offers. */
class ChalkDrawingTest {
    private static final Spot NORTH = new Spot(0.0D, -4.0D);
    private static final Spot EAST = new Spot(4.0D, 0.0D);
    private static final Spot SOUTH = new Spot(0.0D, 4.0D);
    private static final Spot WEST = new Spot(-4.0D, 0.0D);

    private ChalkDrawing drawing = ChalkDrawing.EMPTY;

    @Test
    void theAnchorGivesTheMiddleAndTheUnits() {
        assertEquals(1 + 4 * ChalkDrawing.UNITS, drawing.spots().size());
        assertTrue(offers(new Spot(0.0D, -3.0D)));
        assertFalse(offers(new Spot(1.0D, 1.0D)), "a block off the four directions has to be constructed");
    }

    @Test
    void sixStepsOfTheCompassMakeAHexagon() {
        circle(Spot.CENTER, NORTH, false);
        circle(NORTH, Spot.CENTER, true);
        circle(SOUTH, Spot.CENTER, true);
        polygon(4.0D, 6, 1, 0.0D);
        assertEquals(List.of("6/1 r4.0 a0"), figures());
        assertEquals(1, DrawnFigures.circles(drawing, Spot.CENTER).size());

        // The same six spots hold a triangle and a hexagram.
        drawing = ChalkDrawing.EMPTY;
        circle(NORTH, Spot.CENTER, true);
        circle(SOUTH, Spot.CENTER, true);
        circle(Spot.CENTER, NORTH, true);
        polygon(4.0D, 3, 1, 0.0D);
        assertEquals(List.of("3/1 r4.0 a0"), figures());
        polygon(4.0D, 3, 1, 180.0D);
        assertEquals(List.of("3/1 r4.0 a0", "3/1 r4.0 a60"), figures(), "a hexagram is two triangles");
        assertTrue(DrawnFigures.circles(drawing, Spot.CENTER).isEmpty(), "a guide is not part of the figure");
    }

    @Test
    void theSetSquareMakesTheOctagon() {
        circle(Spot.CENTER, NORTH, false);
        polygon(4.0D, 4, 1, 0.0D);
        square(new Spot(3.0D, 0.0D), EAST);
        square(new Spot(0.0D, 3.0D), SOUTH);
        line(Spot.CENTER, new Spot(4.0D, 4.0D), true);
        square(new Spot(3.5D, 3.5D), Spot.CENTER);
        polygon(4.0D, 4, 1, 45.0D);
        assertEquals(List.of("4/1 r4.0 a0", "4/1 r4.0 a45"), figures(), "an octagram is two squares");
        polygon(4.0D, 8, 1, 0.0D);
        polygon(4.0D, 8, 3, 0.0D);
        assertEquals(List.of("4/1 r4.0 a0", "4/1 r4.0 a45", "8/1 r4.0 a0", "8/3 r4.0 a0"), figures());
    }

    @Test
    void theOldConstructionMakesThePentagon() {
        circle(Spot.CENTER, NORTH, false);
        Spot half = new Spot(2.0D, 0.0D);
        circle(half, NORTH, true);
        Spot golden = new Spot(2.0D - Math.sqrt(20.0D), 0.0D);
        circle(NORTH, golden, true);
        Spot second = Spot.CENTER.at(4.0D, Math.toRadians(72.0D));
        Spot fifth = Spot.CENTER.at(4.0D, Math.toRadians(288.0D));
        circle(second, NORTH, true);
        circle(fifth, NORTH, true);
        polygon(4.0D, 5, 2, 0.0D);
        assertEquals(List.of("5/2 r4.0 a0"), figures());
        polygon(4.0D, 5, 1, 0.0D);
        assertEquals(List.of("5/1 r4.0 a0", "5/2 r4.0 a0"), figures());
    }

    @Test
    void aFigureMayBeTurnedAndDrawnInPieces() {
        circle(Spot.CENTER, NORTH, false);
        line(NORTH, EAST, false);
        line(SOUTH, WEST, false);
        line(WEST, NORTH, false);
        line(EAST, SOUTH, true);
        square(new Spot(3.0D, 1.0D), Spot.CENTER);
        assertTrue(figures().isEmpty(), "a guide does not close a square");
        line(EAST, new Spot(2.0D, 2.0D), false);
        line(new Spot(2.0D, 2.0D), SOUTH, false);
        assertEquals(List.of("4/1 r4.0 a0"), figures(), "two pieces of a side are one side");
    }

    @Test
    void smallerFiguresStandInsideLargerOnes() {
        polygon(4.0D, 4, 1, 0.0D);
        circle(Spot.CENTER, new Spot(0.0D, -2.0D), false);
        circle(Spot.CENTER, new Spot(0.0D, -4.0D), false);
        polygon(2.0D, 4, 1, 0.0D);
        assertEquals(List.of("4/1 r4.0 a0", "4/1 r2.0 a0"), figures());
        assertEquals(List.of(4.0D, 2.0D),
                DrawnFigures.circles(drawing, Spot.CENTER).stream().map(Stroke.Circle::radius).toList());
        assertTrue(DrawnFigures.figures(drawing, NORTH).isEmpty(), "a figure belongs to its own middle");
    }

    @Test
    void aFigureDrawnAtOnceIsTheOneDrawnSideBySide() {
        for (Shape shape : Shape.ALL) {
            assertEquals(shape, Shape.fromId(shape.id()).orElseThrow());
            drawing = ChalkDrawing.EMPTY;
            accept(drawing.figure(shape, Spot.CENTER, EAST, false, ChalkColor.WHITE));
            assertEquals(shape.corners(), drawing.strokes().size());
            List<DrawnFigures.Figure> found = DrawnFigures.figures(drawing, Spot.CENTER);
            assertEquals(1, found.size(), shape + ": " + found);
            assertEquals(shape, new Shape(found.getFirst().corners(), found.getFirst().step()));
            assertEquals(ChalkDrawing.Problem.ALREADY_THERE, drawing.figure(shape, Spot.CENTER, EAST, false, ChalkColor.WHITE).problem());
        }
        assertEquals(11, Shape.ALL.size());

        drawing = ChalkDrawing.EMPTY;
        line(NORTH, EAST, false);
        ChalkDrawing before = drawing;
        accept(drawing.figure(new Shape(4, 1), Spot.CENTER, NORTH, false, ChalkColor.WHITE));
        assertEquals(3, before.added(drawing).size(), "a side that is there is not drawn again");
        ChalkDrawing.Drawn far = drawing.figure(new Shape(3, 1), new Spot(6.0D, 0.0D), NORTH, false, ChalkColor.WHITE);
        assertEquals(ChalkDrawing.Problem.TOO_FAR, far.problem());
        assertEquals(drawing, far.drawing(), "a figure is drawn whole or not at all");
    }

    @Test
    void theLastSideClosesAFigure() {
        line(NORTH, EAST, false);
        line(EAST, SOUTH, false);
        ChalkDrawing open = drawing;
        line(SOUTH, WEST, false);
        assertTrue(DrawnFigures.closed(open, drawing).isEmpty());
        ChalkDrawing almost = drawing;
        line(WEST, NORTH, false);
        assertEquals(List.of(new Shape(4, 1)), DrawnFigures.closed(almost, drawing));
        ChalkDrawing square = drawing;
        line(NORTH, SOUTH, false);
        assertTrue(DrawnFigures.closed(square, drawing).isEmpty(), "a figure is closed once");

        // Around the middle of another circle too.
        circle(EAST, new Spot(3.0D, 0.0D), false);
        ChalkDrawing without = drawing;
        accept(drawing.figure(new Shape(3, 1), EAST, new Spot(3.0D, 0.0D), false, ChalkColor.WHITE));
        assertEquals(List.of(new Shape(3, 1)), DrawnFigures.closed(without, drawing));
    }

    @Test
    void aStrokeThatDoesNotFitIsRefused() {
        assertEquals(ChalkDrawing.Problem.TOO_SMALL, drawing.line(NORTH, NORTH, false).problem());
        assertEquals(ChalkDrawing.Problem.TOO_FAR, drawing.circle(NORTH, new Spot(0.0D, 1.0D), false).problem());
        assertNull(drawing.circle(NORTH, new Spot(0.0D, 1.0D), true).problem(), "a guide needs no floor");
        line(NORTH, SOUTH, false);
        assertEquals(ChalkDrawing.Problem.ALREADY_THERE, drawing.line(Spot.CENTER, NORTH, false).problem());
        assertEquals(ChalkDrawing.Problem.ALREADY_THERE, drawing.line(Spot.CENTER, NORTH, true).problem(),
                "the four directions are guides already");
        drawing = ChalkDrawing.EMPTY;
        for (int i = 0; i < ChalkDrawing.MAX_STROKES; i++) {
            drawing = drawing.circle(Spot.CENTER, new Spot(0.0D, 0.3D + i * 0.1D), true).drawing();
        }
        assertEquals(ChalkDrawing.Problem.TOO_MANY, drawing.line(NORTH, EAST, false).problem());
        assertTrue(drawing.withoutGuides().isEmpty());
    }

    @Test
    void anotherColourTakesThePlaceOfTheOneUnderIt() {
        line(NORTH, SOUTH, false);
        circle(Spot.CENTER, NORTH, false);
        ChalkDrawing white = drawing;
        accept(drawing.line(NORTH, Spot.CENTER, false, ChalkColor.ENERGY));
        assertEquals(3, drawing.strokes().size(), "half of the white line stays");
        assertEquals(List.of(new Stroke.Line(NORTH, Spot.CENTER, false, ChalkColor.ENERGY)), white.added(drawing), "only the new half takes chalk");
        assertEquals(drawing.strokes(), ChalkDrawing.checked(drawing.strokes(), List.of()).strokes(), "it must be the same after it is saved");
        assertEquals(ChalkDrawing.Problem.ALREADY_THERE, drawing.line(Spot.CENTER, NORTH, false, ChalkColor.ENERGY).problem());
        accept(drawing.line(SOUTH, NORTH, false, ChalkColor.SPACE));
        assertEquals(2, drawing.strokes().size(), "the whole line has a new colour");
        accept(drawing.circle(Spot.CENTER, EAST, false, ChalkColor.SPACE));
        assertTrue(drawing.strokes().stream().allMatch(stroke -> stroke.color() == ChalkColor.SPACE));
        assertEquals(2, drawing.strokes().size());

        // A guide leaves no chalk, so it changes nothing under it.
        accept(drawing.line(new Spot(2.0D, -4.0D), new Spot(2.0D, 4.0D), true, ChalkColor.ENERGY));
        assertEquals(ChalkColor.WHITE, drawing.strokes().getLast().color());
        accept(drawing.line(new Spot(2.0D, -3.0D), new Spot(2.0D, 3.0D), false, ChalkColor.ENERGY));
        assertEquals(4, drawing.strokes().size());
    }

    @Test
    void aFigureHasAColourWhenAllOfItsSidesDo() {
        Shape square = new Shape(4, 1);
        accept(drawing.figure(square, Spot.CENTER, NORTH, false, ChalkColor.ENERGY));
        assertEquals(ChalkColor.ENERGY, color());
        accept(drawing.line(NORTH, EAST, false, ChalkColor.WHITE));
        assertEquals(ChalkColor.WHITE, color(), "one white side is enough");
        assertEquals(List.of("4/1 r4.0 a0"), figures(), "it is the same figure in any colours");
        ChalkDrawing mixed = drawing;
        accept(drawing.figure(square, Spot.CENTER, NORTH, false, ChalkColor.ENERGY));
        assertEquals(1, mixed.added(drawing).size());
        assertEquals(ChalkColor.ENERGY, color());
        assertTrue(DrawnFigures.closed(mixed, drawing).isEmpty(), "a new colour teaches no new figure");
        // In two pieces of the same colour.
        accept(drawing.line(NORTH, NORTH.toward(EAST, 0.5D), false, ChalkColor.SPACE));
        assertEquals(ChalkColor.WHITE, color());
        accept(drawing.line(NORTH, NORTH.toward(EAST, 0.5D), false, ChalkColor.ENERGY));
        assertEquals(ChalkColor.ENERGY, color());
    }

    private ChalkColor color() {
        return DrawnFigures.color(drawing, DrawnFigures.figures(drawing, Spot.CENTER).getFirst());
    }

    @Test
    void crossingsThatOnlyTouchGiveOneSpot() {
        Stroke.Circle circle = new Stroke.Circle(Spot.CENTER, 4.0D, false);
        assertEquals(1, Stroke.crossings(new Stroke.Line(new Spot(-4.0D, 4.0D), new Spot(4.0D, 4.0D), true), circle).size());
        assertEquals(1, Stroke.crossings(circle, new Stroke.Circle(new Spot(6.0D, 0.0D), 2.0D, false)).size());
        assertEquals(1, Stroke.crossings(circle, new Stroke.Circle(new Spot(2.0D, 0.0D), 2.0D, false)).size());
        assertEquals(0, Stroke.crossings(circle, new Stroke.Circle(new Spot(1.0D, 0.0D), 2.0D, false)).size());
        assertEquals(0, Stroke.crossings(new Stroke.Line(NORTH, EAST, false), new Stroke.Line(SOUTH, WEST, false)).size());
        assertEquals(1, Stroke.crossings(new Stroke.Line(NORTH, EAST, false), new Stroke.Line(EAST, SOUTH, false)).size());
        assertEquals(0, Stroke.crossings(new Stroke.Line(NORTH, Spot.CENTER, false), new Stroke.Line(EAST, SOUTH, false)).size());
    }

    @Test
    void symbolsStandOnlyOnChalk() {
        Spot north = new Spot(0.0D, -4.0D);
        Spot south = new Spot(0.0D, 4.0D);
        assertTrue(drawing.markSpots().isEmpty(), "nothing is drawn yet");
        circle(north, Spot.CENTER, true);
        assertTrue(drawing.markSpots().isEmpty(), "guides are not chalk");
        circle(Spot.CENTER, north, false);
        assertTrue(marks(Spot.CENTER) && marks(north) && marks(south), "the middle, and where the circle crosses the directions");
        assertTrue(marks(Spot.CENTER.at(4.0D, Math.PI / 3.0D)), "where the guide crosses the circle");
        assertTrue(!marks(new Spot(0.0D, -2.0D)) && offers(new Spot(0.0D, -2.0D)), "a spot for an instrument, but with no chalk on it");
    }

    @Test
    void aSymbolTakesThePlaceOfTheOneBefore() {
        Spot north = new Spot(0.0D, -4.0D);
        circle(Spot.CENTER, north, false);
        accept(drawing.mark(new Mark(north, Sign.IMPULSE, 3)));
        assertEquals(ChalkDrawing.Problem.ALREADY_THERE, drawing.mark(new Mark(north, Sign.IMPULSE, 3)).problem());
        accept(drawing.mark(new Mark(north, Sign.IMPULSE, 5)));
        accept(drawing.mark(new Mark(north, Sign.UP, 5)));
        assertEquals(List.of(new Mark(north, Sign.UP, 0)), drawing.marks(), "only some symbols have dots");
        assertEquals(ChalkDrawing.Problem.TOO_CLOSE, drawing.mark(new Mark(new Spot(0.5D, -4.0D), Sign.UP, 0)).problem());
        accept(drawing.mark(new Mark(new Spot(0.0D, -3.0D), Sign.TURN_2, 0)));
        assertEquals(ChalkDrawing.Problem.TOO_FAR, drawing.mark(new Mark(new Spot(0.0D, -9.0D), Sign.UP, 0)).problem());

        ChalkDrawing bare = drawing.without(drawing.strokes().getFirst());
        assertTrue(bare.strokes().isEmpty() && bare.hasChalk() && !bare.isEmpty() && bare.markSpots().stream().anyMatch(north::same),
                "a symbol stays when its stroke goes, and can still be changed");
        assertEquals(1, drawing.without(drawing.markAt(new Spot(0.3D, -4.2D), 0.45D).orElseThrow()).marks().size());
        assertEquals(1, new Mark(north, Sign.AMOUNT, 0).dots(), "dots alone need at least one");
    }

    @Test
    void aFullDrawingIsStillQuickToRead() {
        for (int i = 0; i < ChalkDrawing.MAX_STROKES; i++) {
            Spot middle = Spot.CENTER.at(3.0D, i * 0.37D);
            drawing = drawing.circle(middle, new Spot(0.0D, 0.5D), true).drawing();
        }
        assertEquals(ChalkDrawing.MAX_STROKES, drawing.strokes().size());
        long start = System.nanoTime();
        assertTrue(drawing.spots().size() > 1000);
        assertTrue(System.nanoTime() - start < 500_000_000L);
    }

    // ---- the instruments, which may only be laid on offered spots

    private void circle(Spot center, Spot through, boolean guide) {
        accept(drawing.circle(offered(center), offered(through), guide));
    }

    private void line(Spot from, Spot to, boolean guide) {
        accept(drawing.line(offered(from), offered(to), guide));
    }

    private void square(Spot onLine, Spot through) {
        accept(drawing.perpendicular(drawing.lineAt(onLine, 0.1D).orElseThrow(), offered(through)));
    }

    private void polygon(double radius, int corners, int step, double degrees) {
        List<Spot> spots = new ArrayList<>();
        for (int i = 0; i < corners; i++) {
            spots.add(Spot.CENTER.at(radius, Math.toRadians(degrees) + Math.PI * 2.0D * i / corners));
        }
        for (int i = 0; i < corners; i++) {
            line(spots.get(i), spots.get((i + step) % corners), false);
        }
    }

    private void accept(ChalkDrawing.Drawn drawn) {
        assertNull(drawn.problem());
        drawing = drawn.drawing();
    }

    private boolean offers(Spot spot) {
        return ChalkDrawing.nearest(drawing.spots(), spot, 1.0E-6D).isPresent();
    }

    private boolean marks(Spot spot) {
        return ChalkDrawing.nearest(drawing.markSpots(), spot, 1.0E-6D).isPresent();
    }

    private Spot offered(Spot spot) {
        Spot offered = ChalkDrawing.nearest(drawing.spots(), spot, 1.0E-6D).orElse(null);
        assertNotNull(offered, "the drawing does not offer " + spot);
        return offered;
    }

    private List<String> figures() {
        return DrawnFigures.figures(drawing, Spot.CENTER).stream()
                .map(figure -> figure.corners() + "/" + figure.step() + " r" + Math.round(figure.radius() * 10.0D) / 10.0D
                        + " a" + Math.round(Math.toDegrees(figure.first())))
                .toList();
    }

    @Test
    void waxGoesOverPlainChalkAndStays() {
        ChalkDrawing plain = ChalkDrawing.EMPTY.line(NORTH, SOUTH, false).drawing();
        ChalkDrawing half = plain.line(NORTH, Spot.CENTER, false, ChalkColor.WHITE, true).drawing();
        assertEquals(2, half.strokes().size(), "only the half that was drawn again");
        assertTrue(half.waxed() && !plain.waxed());
        assertEquals(ChalkDrawing.Problem.ALREADY_THERE, half.line(NORTH, Spot.CENTER, false).problem(), "plain chalk takes no wax off");
        ChalkDrawing guide = ChalkDrawing.EMPTY.line(NORTH, SOUTH, true, ChalkColor.WHITE, true).drawing();
        assertTrue(!guide.waxed(), "a guide has no chalk");
        assertEquals(half, ChalkDrawing.checked(half.strokes(), half.marks()));
    }
}
