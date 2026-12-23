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
                new Stroke.Line(Spot.CENTER, new Spot(Double.NaN, 1.0D), false)));
        assertEquals(List.of(line, circle), drawing.strokes());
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
