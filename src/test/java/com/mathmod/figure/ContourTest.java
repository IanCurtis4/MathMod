package com.mathmod.figure;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.figure.ChalkFigure.Cell;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContourTest {
    /** Somebody drew a fish, with a tail and a fork at its mouth. */
    private static final List<String> FISH = List.of(
            "...........#.",
            "...####...##.",
            "..#....#.#.#.",
            "##......#..#.",
            "..#....#.#.#.",
            "...####...##.",
            "...........#.");

    private static Set<Cell> cells(List<String> rows) {
        Set<Cell> cells = new HashSet<>();
        for (int z = 0; z < rows.size(); z++) {
            for (int x = 0; x < rows.get(z).length(); x++) {
                if (rows.get(z).charAt(x) == '#') {
                    cells.add(new Cell(x - rows.get(z).length() / 2, z - rows.size() / 2));
                }
            }
        }
        return cells;
    }

    private static Contour read(List<String> rows) {
        Set<Cell> cells = cells(rows);
        Contour.Read read = Contour.of(cells, cells.iterator().next());
        assertTrue(read.contour() != null, () -> "" + read.problem());
        return read.contour();
    }

    private static Stroke stroke(Contour contour, int wheels) {
        return contour.stroke(wheels, false, ChalkColor.WHITE, false);
    }

    private static Contour.Problem problem(String... rows) {
        Set<Cell> cells = cells(List.of(rows));
        return Contour.of(cells, cells.iterator().next()).problem();
    }

    private static final List<String> HOUSE = List.of(
            "......#......",
            "....##.##....",
            "..##.....##..",
            "##.........##",
            "#...........#",
            "#...........#",
            "#...........#",
            "#...........#",
            "#############");

    @Test
    void moreWheelsMissLess() {
        for (List<String> rows : List.of(HOUSE, List.of("...#######", "...#.....#", "...#.....#", "####.....#", "#........#", "#.....####", "#.....#...", "#######..."))) {
            Contour contour = read(rows);
            assertTrue(contour.most() >= 8, "wheels: " + contour.most());
            double one = contour.error(stroke(contour, 1));
            double four = contour.error(stroke(contour, 4));
            double all = contour.error(stroke(contour, contour.most()));
            assertTrue(one > four && four > all && all < 0.5D, one + " " + four + " " + all);
            for (int wheels = 1; wheels <= contour.most(); wheels++) {
                Stroke stroke = stroke(contour, wheels);
                assertEquals(Optional.of(wheels), contour.wheels(stroke));
                assertTrue(ChalkDrawing.EMPTY.stroke(stroke).problem() == null, "it can be drawn: " + stroke);
                if (stroke instanceof Stroke.Bend bend) {
                    assertEquals(bend.curve(), Curve.read(bend.curve().text()).orElseThrow());
                    for (double moment : new double[]{0.0D, 0.3D, 0.8D}) {
                        assertTrue(stroke.distanceTo(contour.arms(wheels, moment).getLast()) < 1.0E-4D, "the chalk is at the end of the arms");
                    }
                }
            }
        }
    }

    @Test
    void oneWheelIsACircleAndTwoOppositeOnesAreAnEllipse() {
        Contour round = read(List.of(".###.", "#...#", "#...#", "#...#", ".###."));
        Stroke.Circle circle = assertInstanceOf(Stroke.Circle.class, stroke(round, 1));
        assertTrue(circle.center().distanceTo(Spot.CENTER) < 1.0E-9D && circle.radius() > 2.0D && circle.radius() < 2.4D, "" + circle);
        Contour box = read(List.of("#########", "#.......#", "#.......#", "#########"));
        assertInstanceOf(Curve.Ellipse.class, assertInstanceOf(Stroke.Bend.class, stroke(box, 2)).curve());
    }

    @Test
    void theLineIsReadInOrderWithoutItsLooseEnds() {
        Contour house = read(HOUSE);
        for (int i = 0; i < house.line().size(); i++) {
            Cell one = house.line().get(i);
            Cell next = house.line().get((i + 1) % house.line().size());
            assertEquals(1, Math.max(Math.abs(one.x() - next.x()), Math.abs(one.z() - next.z())), one + " " + next);
        }
        assertEquals(cells(HOUSE).size(), house.line().size());
        Contour tail = read(List.of("#####....", "#...#....", "#...#####", "#...#....", "#####....").stream().toList());
        assertEquals(16, tail.line().size(), "" + tail.line());
    }

    @Test
    void aLineThatIsNoRoomSaysWhy() {
        assertEquals(Contour.Problem.OPEN, problem("#####", "#...#", "#....", "#####"));
        assertEquals(Contour.Problem.TWO_ROOMS, problem("#######", "#..#..#", "#..#..#", "#######"));
        assertEquals(Contour.Problem.TOO_SMALL, problem(".#.", "#.#", ".#."));
        Set<Cell> fish = cells(FISH);
        assertEquals(Contour.Problem.TWO_ROOMS, Contour.of(fish, fish.iterator().next()).problem());
    }

    /** Another line beside it is no part of it, and it may go as far as an Anchor looks. */
    @Test
    void onlyTheLineThatWasTouched() {
        Set<Cell> cells = new HashSet<>();
        for (int i = -Contour.REACH; i <= Contour.REACH; i++) {
            cells.addAll(List.of(new Cell(i, -Contour.REACH), new Cell(i, Contour.REACH), new Cell(-Contour.REACH, i), new Cell(Contour.REACH, i)));
        }
        Cell far = cells.iterator().next();
        cells.addAll(cells(List.of(".###.", "#...#", "#...#", "#...#", ".###.")));
        assertEquals(64, Contour.of(cells, far).contour().line().size());
        assertEquals(12, Contour.of(cells, new Cell(1, -2)).contour().line().size());
    }
}
