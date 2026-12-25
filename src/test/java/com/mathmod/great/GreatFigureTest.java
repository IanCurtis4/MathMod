package com.mathmod.great;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GreatFigureTest {
    private static final Shape SQUARE = new Shape(4, 1);
    private static final Shape STAR = new Shape(5, 2);

    @Test
    void theSecondAnchorSaysHowLargeItIs() {
        assertFalse(GreatFigure.fits(new Cell(0, -11)));
        assertTrue(GreatFigure.fits(new Cell(0, -12)) && GreatFigure.fits(new Cell(24, 0)) && GreatFigure.fits(new Cell(9, 9)));
        assertFalse(GreatFigure.fits(new Cell(18, 18)), "the straight distance counts");
    }

    @Test
    void everyCornerHasABlockOfItsOwnNextToItsExactPlace() {
        for (Shape shape : Shape.ALL) {
            for (Cell first : List.of(new Cell(0, -12), new Cell(9, 9), new Cell(-7, 19), new Cell(24, 0))) {
                GreatFigure figure = new GreatFigure(shape, first);
                assertEquals(first, figure.place(0), "the compass was opened to it: " + shape);
                Set<Cell> places = new HashSet<>();
                for (int i = 0; i < figure.corners(); i++) {
                    Cell place = figure.place(i);
                    assertTrue(places.add(place), shape + " has two corners on " + place);
                    assertTrue(figure.corner(i).distanceTo(new Spot(place.x(), place.z())) < 1.0D);
                    assertEquals(OptionalInt.of(i), figure.cornerAt(place));
                }
            }
        }
    }

    @Test
    void aSideIsKnownByItsTwoCorners() {
        GreatFigure square = new GreatFigure(SQUARE, new Cell(0, -12));
        assertEquals(new Cell(12, 0), square.place(1), "clockwise from the first");
        assertEquals(OptionalInt.of(3), square.sideBetween(0, 3));
        assertEquals(OptionalInt.of(3), square.sideBetween(3, 0));
        assertTrue(square.sideBetween(0, 2).isEmpty() && square.sideBetween(1, 1).isEmpty());
        GreatFigure star = new GreatFigure(STAR, new Cell(0, -12));
        assertTrue(star.sideBetween(0, 1).isEmpty(), "a star goes to every second corner");
        assertEquals(OptionalInt.of(4), star.sideBetween(1, 4));
    }

    @Test
    void theSideUnderChalkIsAGuideBeforeATracedOne() {
        GreatFigure star = new GreatFigure(STAR, new Cell(0, -20)).with(0);
        Spot onFirst = star.side(0).from().toward(star.side(0).to(), 0.1D);
        assertEquals(OptionalInt.of(0), star.sideAt(onFirst, 0.5D));
        assertTrue(star.sideAt(Spot.CENTER, 0.5D).isEmpty());
        Spot crossing = crossing(star.side(0), star.side(1));
        assertEquals(OptionalInt.of(1), star.sideAt(crossing, 0.01D), "the other one is in chalk");
    }

    private static Spot crossing(Stroke.Line one, Stroke.Line other) {
        return IntStream.rangeClosed(0, 100_000).mapToObj(step -> one.from().toward(one.to(), step / 100_000.0D)).filter(spot -> other.distanceTo(spot) < 1.0E-3D).findFirst().orElseThrow();
    }

    @Test
    void chalkNeedsTheFloorBetweenTheAnchorsButNotUnderThem() {
        GreatFigure square = new GreatFigure(SQUARE, new Cell(-12, -12));
        Set<Cell> floor = square.floor(0);
        assertEquals(IntStream.rangeClosed(-11, 11).mapToObj(x -> new Cell(x, -12)).collect(Collectors.toSet()), floor);
    }

    @Test
    void theSidesStopAtTheDrawingsOfTheCorners() {
        GreatFigure square = new GreatFigure(SQUARE, new Cell(-12, -12)).with(0);
        ChalkDrawing chalk = square.sides(true, List.of(3.0D, 5.0D, 0.0D, 0.0D));
        Stroke.Line side = (Stroke.Line) chalk.strokes().getFirst();
        assertTrue(chalk.strokes().size() == 1 && side.from().same(new Spot(-9.0D, -12.0D)) && side.to().same(new Spot(7.0D, -12.0D)), side.toString());
        assertEquals(3, square.sides(false, Collections.nCopies(4, 0.0D)).strokes().size(), "the others are the guide");
        assertEquals(0, square.sides(true, List.of(12.0D, 12.0D, 0.0D, 0.0D)).strokes().size(), "two drawings as wide as the side leave nothing of it");
        assertTrue(chalk.extent() > ChalkDrawing.REACH && !DrawnPixels.chalk(chalk).isEmpty());
    }

    @Test
    void itClosesWithItsLastSide() {
        GreatFigure figure = new GreatFigure(SQUARE, new Cell(0, -12), Set.of(0, 1, 2, 9));
        assertEquals(Set.of(0, 1, 2), figure.traced(), "no such side");
        assertFalse(figure.closed());
        assertTrue(figure.with(3).closed());
        assertEquals(figure, figure.with(3).without(3));
    }
}
