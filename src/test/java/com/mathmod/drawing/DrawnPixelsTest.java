package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DrawnPixelsTest {
    private static final Spot NORTH = new Spot(0.0D, -4.0D);

    @Test
    void aStraightLineIsTwoPixelsWideAndSplitAtTheBlocks() {
        List<DrawnPixels.Run> runs = DrawnPixels.chalk(List.of(new Stroke.Line(new Spot(1.0D, 0.0D), new Spot(3.0D, 0.0D), false)));
        assertEquals(6, runs.size(), "two rows over three blocks: " + runs);
        assertEquals(Set.of(-1, 0), Set.copyOf(runs.stream().map(DrawnPixels.Run::z).toList()));
        assertTrue(runs.stream().allMatch(run -> run.column() + run.length() <= DrawnPixels.BLOCK));
        assertTrue(runs.stream().allMatch(run -> run.cell().z() == 0 && run.cell().x() >= 1 && run.cell().x() <= 3));
        assertEquals(Set.of(new DrawnPixels.Cell(1, 0), new DrawnPixels.Cell(2, 0), new DrawnPixels.Cell(3, 0)),
                DrawnPixels.cells(new Stroke.Line(new Spot(1.0D, 0.0D), new Spot(3.0D, 0.0D), false)));
    }

    @Test
    void aSideBetweenAnchorsLooksLikeAnyOtherLine() {
        Stroke.Line near = new Stroke.Line(new Spot(-7.0D, 2.0D), new Spot(6.0D, -3.0D), false);
        int away = 12;
        Stroke.Line far = new Stroke.Line(new Spot(-7.0D, 2.0D + away), new Spot(6.0D, -3.0D + away), false);
        Set<DrawnPixels.Run> moved = Set.copyOf(DrawnPixels.chalk(List.of(near)).stream()
                .map(run -> new DrawnPixels.Run(run.x(), run.z() + away * DrawnPixels.BLOCK, run.length(), run.color())).toList());
        assertEquals(moved, Set.copyOf(DrawnPixels.chalk(List.of(far))));
        assertTrue(new ChalkDrawing(List.of(far), List.of()).extent() > ChalkDrawing.REACH);
    }

    @Test
    void aCircleIsTheSameSeenFromEverySide() {
        Set<List<Integer>> pixels = pixels(DrawnPixels.chalk(List.of(new Stroke.Circle(Spot.CENTER, 4.0D, false))));
        assertTrue(pixels.stream().allMatch(pixel -> pixels.contains(List.of(-1 - pixel.get(0), pixel.get(1)))
                && pixels.contains(List.of(pixel.get(1), pixel.get(0)))));
        assertTrue(pixels.size() > 600 && pixels.size() < 1000, "about two pixels for each one of its length: " + pixels.size());
    }

    @Test
    void guidesAreDashedAndRunToTheEndOfTheFloor() {
        Stroke guide = new Stroke.Line(Spot.CENTER, NORTH, true);
        List<DrawnPixels.Run> runs = DrawnPixels.guides(List.of(guide));
        assertEquals(1, runs.stream().map(DrawnPixels.Run::x).distinct().count());
        assertEquals(-136, runs.getFirst().z(), 3);
        assertEquals(135, runs.getLast().z(), 3);
        int pixels = runs.stream().mapToInt(DrawnPixels.Run::length).sum();
        assertTrue(pixels > 130 && pixels < 185, "about half of the way must be empty: " + pixels);
        assertTrue(DrawnPixels.chalk(List.of(guide)).isEmpty() && DrawnPixels.guides(List.of(new Stroke.Circle(NORTH, 1.0D, false))).isEmpty());
    }

    @Test
    void aDrawingFromAFileFollowsTheSameRules() {
        Stroke.Line line = new Stroke.Line(Spot.CENTER, NORTH, false);
        Stroke.Circle circle = new Stroke.Circle(NORTH, 2.0D, true);
        ChalkDrawing drawing = ChalkDrawing.checked(List.of(line, line, circle, new Stroke.Circle(Spot.CENTER, 40.0D, false),
                new Stroke.Line(Spot.CENTER, new Spot(Double.NaN, 1.0D), false)),
                List.of(new Mark(NORTH, Sign.IMPULSE, 99), new Mark(NORTH, Sign.UP, 3), new Mark(new Spot(0.5D, -4.0D), Sign.UP, 0),
                        new Mark(new Spot(Double.NaN, 0.0D), Sign.UP, 0)));
        assertEquals(List.of(line, circle), drawing.strokes());
        assertEquals(List.of(new Mark(NORTH, Sign.UP, 0)), drawing.marks());
    }

    @Test
    void strokesStopShortOfASymbolAndItsRings() {
        ChalkDrawing line = ChalkDrawing.EMPTY.line(new Spot(-4.0D, 0.0D), new Spot(4.0D, 0.0D), false).drawing();
        Spot east = new Spot(3.0D, 0.0D);
        Set<List<Integer>> one = pixels(DrawnPixels.chalk(line.mark(new Mark(east, Sign.UP, 0)).drawing()));
        assertTrue(one.contains(List.of(48 - 14, 0)) && one.contains(List.of(48 + 13, 0)), "the ring is 14 pixels from the spot");
        assertTrue(one.contains(List.of(48 - 17, 0)) && !one.contains(List.of(48 - 15, 0)) && !one.contains(List.of(48, 0)));

        Set<List<Integer>> two = pixels(DrawnPixels.chalk(line.mark(new Mark(east, Sign.SELF, 0)).drawing()));
        assertTrue(two.contains(List.of(48 - 14, 0)) && two.contains(List.of(48 - 18, 0)) && !two.contains(List.of(48 - 16, 0)),
                "the corner that says who has two rings");
        assertTrue(two.contains(List.of(48 - 21, 0)));

        Set<List<Integer>> none = pixels(DrawnPixels.chalk(line.mark(new Mark(Spot.CENTER, Sign.FLAG, 0)).drawing()));
        assertEquals(pixels(DrawnPixels.chalk(line)), none, "the symbol in the middle is on the Anchor, not on the floor");
    }

    @Test
    void aCircleDrawnAroundASymbolIsItsRing() {
        ChalkDrawing circle = ChalkDrawing.EMPTY.circle(NORTH, new Spot(0.0D, -3.0D), false).drawing();
        Set<List<Integer>> drawn = pixels(DrawnPixels.chalk(circle));
        assertEquals(drawn, pixels(DrawnPixels.chalk(circle.mark(new Mark(NORTH, Sign.WAVE, 4)).drawing())));
        // The turn stands on the circle, which makes room for it.
        Set<List<Integer>> turned = pixels(DrawnPixels.chalk(circle.mark(new Mark(new Spot(0.0D, -3.0D), Sign.TURN_2, 0)).drawing()));
        assertTrue(drawn.containsAll(turned) && turned.size() < drawn.size());
    }

    @Test
    void theRingHasTheColourOfTheLineUnderIt() {
        ChalkDrawing drawing = ChalkDrawing.EMPTY
                .line(Spot.CENTER, NORTH, false, ChalkColor.ENERGY).drawing()
                .circle(Spot.CENTER, NORTH, false, ChalkColor.SPACE).drawing()
                .mark(new Mark(NORTH, Sign.UP, 0)).drawing();
        List<DrawnPixels.Run> runs = DrawnPixels.chalk(drawing);
        assertEquals(List.of(ChalkColor.ENERGY), runs.stream()
                .filter(run -> run.z() == -64 && run.x() <= -14 && run.x() + run.length() > -14).map(DrawnPixels.Run::color).toList());
        assertEquals(Set.of(ChalkColor.ENERGY, ChalkColor.SPACE), runs.stream().map(DrawnPixels.Run::color).collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void theDotsAreFilledClockwiseFromNorth() {
        List<DrawnPixels.Dot> dots = DrawnPixels.dots(new Mark(NORTH, Sign.IMPULSE, 3));
        assertEquals(8, dots.size());
        assertEquals(3, dots.stream().filter(DrawnPixels.Dot::filled).count());
        assertEquals(new DrawnPixels.Dot(3, -64 - 11, true), dots.getFirst());
        assertTrue(dots.stream().allMatch(dot -> dots.contains(new DrawnPixels.Dot(-2 - dot.x(), dot.z(), true))
                || dots.contains(new DrawnPixels.Dot(-2 - dot.x(), dot.z(), false))), "the same on both sides: " + dots);
        assertTrue(DrawnPixels.dots(new Mark(NORTH, Sign.IMPULSE, 0)).isEmpty());
    }

    @Test
    void aSymbolNeedsTheFloorUnderItsRings() {
        assertEquals(Set.of(new DrawnPixels.Cell(0, 0)), DrawnPixels.cells(new Mark(Spot.CENTER, Sign.FLAG, 0)));
        assertEquals(9, DrawnPixels.cells(new Mark(NORTH, Sign.SELF, 0)).size());
        assertTrue(DrawnPixels.cells(new Mark(NORTH, Sign.UP, 0)).contains(new DrawnPixels.Cell(1, -4)));
        assertEquals(Set.of(new DrawnPixels.Cell(0, -4)), DrawnPixels.cells(new Mark(NORTH, Sign.TURN_1, 0)));
        assertTrue(DrawnPixels.cells(new Mark(new Spot(0.0D, -8.0D), Sign.SELF, 0)).contains(new DrawnPixels.Cell(0, -9)));
    }

    private static Set<List<Integer>> pixels(List<DrawnPixels.Run> runs) {
        Set<List<Integer>> pixels = new java.util.HashSet<>();
        for (DrawnPixels.Run run : runs) {
            for (int i = 0; i < run.length(); i++) {
                pixels.add(List.of(run.x() + i, run.z()));
            }
        }
        return pixels;
    }
}
