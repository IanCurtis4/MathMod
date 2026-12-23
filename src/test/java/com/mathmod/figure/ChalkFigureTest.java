package com.mathmod.figure;

import com.mathmod.figure.ChalkFigure.Cell;
import com.mathmod.figure.ChalkFigure.Problem;
import com.mathmod.figure.ChalkFigure.Reading;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drawings are written as seen from above: A is the Anchor, o a marked corner and x a line. */
class ChalkFigureTest {
    private static final String[] HEXAGON = {
            "..oxxxo..",
            ".x.....x.",
            ".x.....x.",
            "x.......x",
            "o...A...o",
            "x.......x",
            ".x.....x.",
            ".x.....x.",
            "..oxxxo.."};

    @Test
    void aMarkedHexagonHasSixCorners() {
        Reading reading = read(HEXAGON);
        assertFigure(reading, 6, 1);
        assertEquals(4.3D, reading.figure().radius(), 0.1D);
    }

    @Test
    void aSquareReadsTheSameTurnedOrStraight() {
        assertFigure(read(
                "oxxxo",
                "x...x",
                "x.A.x",
                "x...x",
                "oxxxo"), 4, 1);
        assertFigure(read(
                "..o..",
                ".x.x.",
                "o.A.o",
                ".x.x.",
                "..o.."), 4, 1);
    }

    @Test
    void aCircleCountsOnlyItsMarkedCorners() {
        String[] circle = {
                "..xxoxx..",
                ".x.....x.",
                "x.......x",
                "x.......x",
                "x...A...x",
                "x.......x",
                "o.......o",
                ".x.....x.",
                "..xxxxx.."};
        assertFigure(read(circle), 3, 1);
        assertProblem(read(replaced(circle, 'o', 'x')), Problem.NO_CORNERS, null);
    }

    @Test
    void everyRoundedPolygonAndStarIsRecognized() {
        for (int corners : List.of(3, 4, 5, 6, 8)) {
            for (int step = 1; step <= (corners - 1) / 2; step++) {
                for (int radius = step == 1 ? 2 : ChalkFigure.MIN_STAR_RADIUS; radius <= ChalkFigure.MAX_RADIUS; radius++) {
                    for (int turn = 0; turn < 8; turn++) {
                        double phase = Math.PI * 2.0D * turn / 8.0D / corners;
                        Reading reading = polygon(corners, step, radius, phase, -1);
                        String name = corners + "/" + step + " radius " + radius + " turn " + turn + ": " + reading;
                        assertTrue(reading.found() && reading.figure().corners() == corners && reading.figure().step() == step, name);
                        Reading open = polygon(corners, step, radius, phase, 0);
                        assertTrue(!open.found() || radius < (step == 1 ? 4 : 5), "one side is missing in " + name);
                    }
                }
            }
        }
    }

    @Test
    void sevenCornersAreNoFigure() {
        assertProblem(polygon(7, 1, 5, 0.0D, -1), Problem.UNCONSTRUCTIBLE, null);
        assertProblem(polygon(7, 2, 5, 0.0D, -1), Problem.UNCONSTRUCTIBLE, null);
    }

    @Test
    void aCrookedFigureNamesTheCornerToMove() {
        String[] crooked = HEXAGON.clone();
        crooked[0] = "oxxxxxo..";
        assertProblem(read(crooked), Problem.UNEVEN, new Cell(-4, -4));
        assertProblem(read(
                "oxxxxxxxo",
                "x...A...x",
                "oxxxxxxxo"), Problem.UNEVEN, null);
    }

    @Test
    void anIncompleteFigureNamesTheOpenSide() {
        String[] open = HEXAGON.clone();
        open[0] = "..ox.xo..";
        assertProblem(read(open), Problem.OPEN, new Cell(-2, -4));
    }

    @Test
    void somethingElseDrawnOnTheFigureIsPointedOut() {
        String[] extra = HEXAGON.clone();
        extra[1] = ".x..x..x.";
        extra[2] = ".x..x..x.";
        assertProblem(read(extra), Problem.STRAY, new Cell(0, -2));
    }

    @Test
    void figuresThatTouchAreOneLine() {
        String[] apart = {
                "..oxxxo...oxxo",
                ".x.....x..x..x",
                ".x.....x..oxxo",
                "x.......x.....",
                "o...A...o.....",
                "x.......x.....",
                ".x.....x......",
                ".x.....x......",
                "..oxxxo......."};
        assertFigure(read(apart), 6, 1);
        String[] touching = apart.clone();
        touching[2] = ".x.....x.oxxxo";
        touching[1] = ".x.....x.x...x";
        touching[0] = "..oxxxo..oxxxo";
        assertProblem(read(touching), Problem.TOO_MANY_CORNERS, null);
    }

    @Test
    void theSmallestFigureAroundTheAnchorIsRead() {
        assertFigure(read(
                "oxxxxxxxo",
                "x.......x",
                "x...o...x",
                "x..x.x..x",
                "x.o.A.o.x",
                "x..x.x..x",
                "x...o...x",
                "x.......x",
                "oxxxxxxxo"), 4, 1);
        assertEquals(2.0D, read(
                "oxxxxxxxo",
                "x.......x",
                "x...o...x",
                "x..x.x..x",
                "x.o.A.o.x",
                "x..x.x..x",
                "x...o...x",
                "x.......x",
                "oxxxxxxxo").figure().radius(), 0.001D);
    }

    private static void assertFigure(Reading reading, int corners, int step) {
        assertTrue(reading.found(), reading.toString());
        assertEquals(corners, reading.figure().corners());
        assertEquals(step, reading.figure().step());
    }

    private static void assertProblem(Reading reading, Problem problem, Cell where) {
        assertEquals(problem, reading.problem(), reading.toString());
        if (where != null) {
            assertEquals(where, reading.where());
        }
    }

    private static String[] replaced(String[] rows, char from, char to) {
        String[] changed = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            changed[i] = rows[i].replace(from, to);
        }
        return changed;
    }

    private static Reading read(String... rows) {
        int anchorZ = 0;
        while (rows[anchorZ].indexOf('A') < 0) {
            anchorZ++;
        }
        int anchorX = rows[anchorZ].indexOf('A');
        Set<Cell> drawn = new HashSet<>();
        Set<Cell> corners = new HashSet<>();
        for (int z = 0; z < rows.length; z++) {
            for (int x = 0; x < rows[z].length(); x++) {
                char cell = rows[z].charAt(x);
                if (cell == 'x' || cell == 'o') {
                    drawn.add(new Cell(x - anchorX, z - anchorZ));
                }
                if (cell == 'o') {
                    corners.add(new Cell(x - anchorX, z - anchorZ));
                }
            }
        }
        return ChalkFigure.read(drawn, corners);
    }

    /** A figure drawn block by block with every point rounded, as a careful player would. */
    private static Reading polygon(int corners, int step, double radius, double phase, int missingSide) {
        List<Cell> ring = new ArrayList<>();
        for (int i = 0; i < corners; i++) {
            double angle = phase + Math.PI * 2.0D * i / corners;
            ring.add(new Cell((int) Math.round(Math.cos(angle) * radius), (int) Math.round(Math.sin(angle) * radius)));
        }
        Set<Cell> drawn = new HashSet<>(ring);
        for (int i = 0; i < corners; i++) {
            if (i == missingSide) {
                continue;
            }
            Cell from = ring.get(i);
            Cell to = ring.get((i + step) % corners);
            int length = Math.max(Math.abs(to.x() - from.x()), Math.abs(to.z() - from.z()));
            for (int at = 1; at < length; at++) {
                drawn.add(new Cell((int) Math.round(from.x() + (to.x() - from.x()) * (double) at / length),
                        (int) Math.round(from.z() + (to.z() - from.z()) * (double) at / length)));
            }
        }
        return ChalkFigure.read(drawn, new HashSet<>(ring));
    }
}
