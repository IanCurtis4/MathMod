package com.mathmod.figure;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.CircleReading.Problem;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.ChalkFigure.Cell;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lines of blocks with symbols, read as the exact drawing that they stand for. */
class FreehandTest {
    private static final int TURNS = 48;
    private static final List<Sign> PUSH = List.of(Sign.SELF, Sign.UP, Sign.IMPULSE);
    private static final List<Sign> KEEP = List.of(Sign.SELF, Sign.SWIFTNESS, Sign.AMOUNT, Sign.TIME);
    private static final List<Sign> COUNT = List.of(Sign.CREATURES, Sign.COUNT, Sign.JOIN, Sign.AMOUNT, Sign.AMOUNT);

    /** What a hand puts on a floor. */
    private static final class Floor {
        private final Set<Cell> drawn = new HashSet<>();
        private final Set<Cell> corners = new HashSet<>();
        private final List<Mark> marks = new ArrayList<>();

        private Freehand read() {
            Set<Cell> signed = new HashSet<>();
            marks.forEach(mark -> signed.add(Freehand.cell(mark.spot())));
            return Freehand.read(new ChalkDrawing(List.of(), marks), drawn, corners, signed).orElseThrow();
        }

        private CircleReading circle() {
            Freehand hand = read();
            return hand.trouble() != null ? new CircleReading(List.of(), List.of(), 0.0D, 0.0D, hand.trouble()) : CircleReading.of(hand.said(), hand.spots());
        }

        private void line(Cell from, Cell to) {
            int steps = Math.max(Math.abs(to.x() - from.x()), Math.abs(to.z() - from.z()));
            for (int i = 0; i <= steps; i++) {
                drawn.add(new Cell(from.x() + (int) Math.round((to.x() - from.x()) * (double) i / steps), from.z() + (int) Math.round((to.z() - from.z()) * (double) i / steps)));
            }
        }

        /** @return false when two corners would share a block, or touch */
        private boolean figure(int count, int step, double radius, double phase, List<Sign> signs) {
            List<Cell> ring = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                ring.add(Freehand.cell(Spot.CENTER.at(radius, phase + Math.PI * 2.0D * i / count)));
            }
            for (int i = 0; i < count; i++) {
                Cell from = ring.get(i);
                if (ring.indexOf(from) != i || from.touches(ring.get((i + 1) % count))) {
                    return false;
                }
                line(from, ring.get((i + step) % count));
                corners.add(from);
                if (i < signs.size() && signs.get(i) != null) {
                    marks.add(new Mark(new Spot(from.x(), from.z()), signs.get(i), signs.get(i) == Sign.AMOUNT ? 4 : 0));
                }
            }
            return true;
        }

        /** A line that goes around, one block after another. */
        private void circle(double radius) {
            Cell last = null;
            for (int i = 0; i <= 720; i++) {
                Cell cell = Freehand.cell(Spot.CENTER.at(radius, Math.PI * i / 360.0D));
                if (last != null && !cell.equals(last)) {
                    line(last, cell);
                }
                last = cell;
            }
        }
    }

    /** True when a second line of blocks touches the first, which makes them one. */
    private static boolean touch(Set<Cell> one, Set<Cell> other) {
        return one.stream().anyMatch(cell -> other.stream().anyMatch(next -> next.equals(cell) || next.touches(cell)));
    }

    private interface Try {
        void at(double radius, double phase, String name);
    }

    private static void everywhere(int count, double least, Try one) {
        for (double radius = least; radius <= ChalkFigure.MAX_RADIUS; radius += 0.25D) {
            for (int turn = 0; turn < TURNS; turn++) {
                double phase = Math.PI * 2.0D * turn / TURNS / count;
                one.at(radius, phase, count + " corners, radius " + radius + ", turn " + turn + "/" + TURNS);
            }
        }
    }

    @Test
    void everyTriangleSquareAndPentagonOfBlocksSaysWhatItsSymbolsSay() {
        Map<Integer, List<Sign>> signs = Map.of(3, PUSH, 4, KEEP, 5, COUNT);
        Map<Integer, Kind> kinds = Map.of(3, Kind.PUSH, 4, Kind.KEEP, 5, Kind.MEASURE);
        int[] read = {0};
        for (int count : List.of(3, 4, 5)) {
            everywhere(count, 1.5D, (radius, phase, name) -> {
                Floor floor = new Floor();
                if (!floor.figure(count, 1, radius, phase, signs.get(count))) {
                    return;
                }
                if (count == 5) {
                    floor.marks.add(new Mark(Spot.CENTER, Sign.SIGNAL, 0));
                }
                Freehand hand = floor.read();
                CircleReading circle = floor.circle();
                assertTrue(circle.found() && circle.phrases().size() == 1 && circle.phrases().getFirst().kind() == kinds.get(count), name + ": " + circle + hand.trouble());
                assertTrue(circle.phrases().getFirst().byHand(), name);
                assertEquals(signs.get(count).getFirst(), circle.phrases().getFirst().who(), name);
                for (Freehand.Corner corner : hand.corners()) {
                    assertTrue(corner.at().distanceTo(corner.spot().x(), corner.spot().z()) <= ChalkFigure.TOLERANCE, "a corner moved too far: " + name);
                }
                read[0]++;
            });
        }
        assertTrue(read[0] > 3_500, "too few of them could be drawn: " + read[0]);
    }

    @Test
    void anEmptyFigureTurnsTheWayAsItsMarkedCornersSay() {
        for (int count : List.of(6, 8)) {
            everywhere(count, 5.0D, (radius, phase, name) -> {
                Floor floor = new Floor();
                assertTrue(floor.figure(3, 1, 2.0D, 0.0D, List.of(Sign.SELF, Sign.AHEAD, Sign.IMPULSE)), name);
                Floor frame = new Floor();
                frame.figure(count, 1, radius, phase, List.of());
                if (touch(floor.drawn, frame.drawn)) {
                    assertTrue(floor.read().trouble() == null && radius < 6.0D, name);
                    return;
                }
                floor.drawn.addAll(frame.drawn);
                floor.corners.addAll(frame.corners);
                CircleReading circle = floor.circle();
                assertTrue(circle.found() && circle.frames().equals(List.of(new CircleReading.Frame(count, 1))) && circle.until() == 0.0D, name + ": " + circle);
            });
        }
    }

    /** One corner of it stays empty, so the hand has to know that the seal stands in a square. */
    @Test
    void aSquareOfBlocksThatSealsIsRead() {
        int[] read = {0};
        everywhere(4, 1.5D, (radius, phase, name) -> {
            Floor floor = new Floor();
            if (!floor.figure(4, 1, radius, phase, List.of(Sign.BLOCK, Sign.SEALED))) {
                return;
            }
            Mark block = floor.marks.getFirst();
            floor.marks.set(0, new Mark(block.spot(), Sign.BLOCK, 0, "minecraft:barrel"));
            CircleReading circle = floor.circle();
            assertTrue(circle.found() && circle.phrases().getFirst().sealsBlocks(), name + ": " + circle);
            read[0]++;
        });
        assertTrue(read[0] > 500, "too few of them could be drawn: " + read[0]);
    }

    @Test
    void theSameBlocksAreAHexagonWithSixCornersAndACircleWithNone() {
        int alike = 0;
        for (int turn = 0; turn < TURNS; turn++) {
            for (double radius = 4.0D; radius <= 8.0D; radius += 0.25D) {
                Floor hexagon = push();
                Floor frame = new Floor();
                frame.figure(6, 1, radius, Math.PI * turn / TURNS / 3.0D, List.of());
                if (touch(hexagon.drawn, frame.drawn)) {
                    continue;
                }
                hexagon.drawn.addAll(frame.drawn);
                hexagon.corners.addAll(frame.corners);
                assertEquals(List.of(new CircleReading.Frame(6, 1)), hexagon.circle().frames(), "radius " + radius);
                Floor bare = push();
                bare.drawn.addAll(hexagon.drawn);
                Freehand hand = bare.read();
                // Only the corners are gone: it is a circle, or it is said to be none. It never turns anything.
                if (hand.trouble() == null) {
                    CircleReading circle = bare.circle();
                    assertTrue(circle.found() && circle.frames().isEmpty() && Math.abs(circle.until() - radius) < 1.5D, "radius " + radius + ": " + circle);
                    alike++;
                } else {
                    assertEquals(Problem.HAND_NOT_ROUND, hand.trouble().problem(), "radius " + radius);
                }
            }
        }
        assertTrue(alike > 400, "small hexagons cover the blocks of a circle, but only " + alike + " did");
    }

    @Test
    void aClosedLineWithoutCornersIsACircleOfItsMeanRadius() {
        for (double radius = 5.0D; radius <= 8.0D; radius += 0.125D) {
            Floor floor = push();
            floor.circle(radius);
            CircleReading circle = floor.circle();
            assertTrue(circle.found() && Math.abs(circle.until() - radius) < 0.35D, radius + ": " + circle);
        }
        Floor two = push();
        two.circle(5.0D);
        two.circle(8.0D);
        CircleReading ring = two.circle();
        assertTrue(ring.found() && Math.abs(ring.from() - 5.0D) < 0.35D && Math.abs(ring.until() - 8.0D) < 0.35D, ring.toString());
    }

    @Test
    void aCornerThatIsNotMarkedIsToldAndNeverGuessed() {
        Map<Integer, List<Sign>> signs = Map.of(3, PUSH, 4, KEEP, 5, COUNT);
        Map<String, Integer> told = new TreeMap<>();
        for (int count : List.of(3, 4, 5)) {
            for (int left = 0; left < count; left++) {
                int without = left;
                everywhere(count, 2.5D, (radius, phase, name) -> {
                    Floor floor = new Floor();
                    if (!floor.figure(count, 1, radius, phase, signs.get(count))) {
                        return;
                    }
                    Cell gone = Freehand.cell(Spot.CENTER.at(radius, phase + Math.PI * 2.0D * without / count));
                    floor.corners.remove(gone);
                    floor.marks.removeIf(mark -> Freehand.cell(mark.spot()).equals(gone));
                    Freehand hand = floor.read();
                    assertTrue(hand.trouble() != null, name + " without corner " + without + " was read as " + hand);
                    told.merge(count + " " + hand.trouble().problem(), 1, Integer::sum);
                    if (hand.trouble().problem() == Problem.HAND_CORNER_MISSING) {
                        assertTrue(gone.distanceTo(hand.trouble().spot().x(), hand.trouble().spot().z()) <= 2.0D, name + " points far from " + gone + ": " + hand.trouble());
                    }
                });
            }
        }
        System.out.println("told: " + told);
    }

    @Test
    void anEmptyFigureWithoutOneCornerIsNoOtherFigure() {
        Map<String, Integer> told = new TreeMap<>();
        for (int count : List.of(4, 5, 6)) {
            everywhere(count, 5.0D, (radius, phase, name) -> {
                Floor floor = new Floor();
                floor.figure(3, 1, 2.0D, 0.0D, List.of(Sign.SELF, Sign.AHEAD, Sign.IMPULSE));
                floor.figure(count, 1, radius, phase, List.of());
                floor.corners.remove(Freehand.cell(Spot.CENTER.at(radius, phase)));
                Freehand hand = floor.read();
                assertTrue(hand.trouble() != null, name + " was read as " + DrawnFigures.figures(hand.said(), Spot.CENTER));
                told.merge(count + " " + hand.trouble().problem(), 1, Integer::sum);
            });
        }
        System.out.println("told of frames: " + told);
    }

    @Test
    void starsOfBlocksAreStars() {
        for (int count : List.of(5, 8)) {
            int step = count == 5 ? 2 : 3;
            everywhere(count, 6.0D, (radius, phase, name) -> {
                Floor floor = new Floor();
                if (count == 5) {
                    floor.figure(count, step, radius, phase, COUNT);
                    floor.marks.add(new Mark(Spot.CENTER, Sign.SIGNAL, 0));
                    assertTrue(floor.circle().found(), name + ": " + floor.circle());
                } else {
                    floor.figure(count, step, radius, phase, List.of(Sign.SELF));
                }
                Freehand hand = floor.read();
                assertTrue(hand.trouble() == null && DrawnFigures.figures(hand.said(), Spot.CENTER).stream().map(figure -> new Shape(figure.corners(), figure.step())).toList()
                        .contains(new Shape(count, step)), name + ": " + hand.trouble());
            });
        }
    }

    @Test
    void aStraightLineOfBlocksJoinsItsTwoSymbols() {
        for (int x = -6; x <= 6; x++) {
            for (int z = 2; z <= 6; z++) {
                Floor floor = new Floor();
                Cell from = new Cell(-x / 2, -2);
                Cell to = new Cell(x, z);
                floor.line(from, to);
                if (floor.drawn.contains(new Cell(0, 0))) {
                    continue;
                }
                floor.corners.addAll(List.of(from, to));
                floor.marks.add(new Mark(new Spot(from.x(), from.z()), Sign.SELF, 0));
                floor.marks.add(new Mark(new Spot(to.x(), to.z()), Sign.GAZE, 3));
                CircleReading circle = floor.circle();
                assertTrue(circle.found() && circle.phrases().getFirst().kind() == Kind.CARRY && circle.phrases().getFirst().dots(Question.HOW_FAR, 4) == 3, from + " to " + to + ": " + circle);
                floor.corners.remove(to);
                floor.marks.removeLast();
                assertEquals(Problem.HAND_FEW_CORNERS, floor.read().trouble().problem());
            }
        }
    }

    @Test
    void whatIsWrongIsToldWithItsPlace() {
        Floor open = push(5.0D);
        Cell gone = open.drawn.stream().filter(cell -> open.corners.stream().noneMatch(corner -> corner.equals(cell) || corner.touches(cell))).findFirst().orElseThrow();
        open.drawn.remove(gone);
        assertEquals(Problem.HAND_OPEN, open.read().trouble().problem());

        Floor stray = push(5.0D);
        stray.line(new Cell(0, -5), new Cell(0, -8));
        assertEquals(Problem.HAND_STRAY, stray.read().trouble().problem());

        Floor bent = push(5.0D);
        Cell east = bent.corners.stream().max(Comparator.comparingInt(Cell::x)).orElseThrow();
        Cell far = new Cell(east.x() + 3, east.z() + 3);
        bent.line(east, far);
        bent.corners.add(far);
        assertFalse(bent.circle().found(), "a corner far out is no part of a figure");

        Floor empty = push(5.0D);
        empty.marks.removeIf(mark -> mark.sign() == Sign.IMPULSE);
        assertTrue(empty.circle().found(), "a marked corner without a symbol has the usual answer");
    }

    @Test
    void blocksWithoutASymbolOfThisAnchorSayNothing() {
        Floor floor = push(5.0D);
        assertTrue(Freehand.read(ChalkDrawing.EMPTY, floor.drawn, floor.corners, Set.of()).isEmpty());
        // An old drawing whose symbols stand on blocks by chance: those blocks do not say that they have a symbol.
        assertTrue(Freehand.read(new ChalkDrawing(List.of(), floor.marks), floor.drawn, floor.corners, Set.of()).isEmpty());

        Floor two = push(3.0D);
        Set<Cell> signed = new HashSet<>();
        two.marks.forEach(mark -> signed.add(Freehand.cell(mark.spot())));
        two.line(new Cell(7, -8), new Cell(7, 8));
        two.corners.addAll(List.of(new Cell(7, -8), new Cell(7, 0), new Cell(7, 8)));
        signed.add(new Cell(7, 0));
        Freehand hand = Freehand.read(new ChalkDrawing(List.of(), two.marks), two.drawn, two.corners, signed).orElseThrow();
        assertTrue(hand.trouble() == null && CircleReading.of(hand.said(), hand.spots()).found(), "the figure of another Anchor is not in the way: " + hand);
    }

    @Test
    void exactChalkAndBlocksAreReadTogether() {
        Floor floor = push(2.0D);
        ChalkDrawing drawing = new ChalkDrawing(List.of(), floor.marks).circle(Spot.CENTER, new Spot(0.0D, -6.0D), false).drawing();
        Set<Cell> signed = new HashSet<>();
        floor.marks.forEach(mark -> signed.add(Freehand.cell(mark.spot())));
        Freehand hand = Freehand.read(drawing, floor.drawn, floor.corners, signed).orElseThrow();
        CircleReading circle = CircleReading.of(hand.said(), hand.spots());
        assertTrue(circle.found() && circle.until() == 6.0D && circle.phrases().getFirst().byHand(), circle.toString());
        assertEquals(CircleReading.of(hand.said()), circle.plain(), "without the hand it is the same drawing");
    }

    /** The three corners of a crooked triangle, clockwise, and what opens on each. */
    private static final List<Cell> CROOKED = List.of(new Cell(0, -7), new Cell(5, 3), new Cell(-1, 3));

    private static Floor crooked(int first, Sign how) {
        Floor floor = new Floor();
        List<Sign> signs = List.of(Sign.SELF, Sign.UP, how);
        for (int i = 0; i < 3; i++) {
            Cell corner = CROOKED.get((first + i) % 3);
            floor.line(corner, CROOKED.get((first + i + 1) % 3));
            floor.corners.add(corner);
            floor.marks.add(new Mark(new Spot(corner.x(), corner.z()), signs.get(i), 0));
        }
        return floor;
    }

    private static int says(Floor floor, Sign how) {
        CircleReading circle = floor.circle();
        assertTrue(circle.found(), how + ": " + circle.trouble());
        Phrase.Answer.Symbol said = (Phrase.Answer.Symbol) circle.phrases().getFirst().answer(Question.HOW_MUCH);
        assertEquals(how, said.sign());
        return said.dots();
    }

    @Test
    void aCrookedTriangleSaysThreeValues() {
        assertEquals(Problem.HAND_UNEVEN, crooked(0, Sign.IMPULSE).circle().trouble().problem(), "without a symbol of the shape it is a mistake");
        assertEquals(List.of(4, 1, 3), List.of(says(crooked(0, Sign.ANGLE), Sign.ANGLE), says(crooked(1, Sign.ANGLE), Sign.ANGLE), says(crooked(2, Sign.ANGLE), Sign.ANGLE)));
        assertEquals(List.of(3, 7, 6), List.of(says(crooked(0, Sign.DISTANCE), Sign.DISTANCE), says(crooked(1, Sign.DISTANCE), Sign.DISTANCE), says(crooked(2, Sign.DISTANCE), Sign.DISTANCE)));
        assertEquals(List.of(8, 3, 4), List.of(says(crooked(0, Sign.BEARING), Sign.BEARING), says(crooked(1, Sign.BEARING), Sign.BEARING), says(crooked(2, Sign.BEARING), Sign.BEARING)));
        assertTrue(says(crooked(0, Sign.EVENNESS), Sign.EVENNESS) < 8);
        Floor open = crooked(0, Sign.ANGLE);
        open.drawn.remove(new Cell(1, 3));
        assertEquals(Problem.HAND_OPEN, open.circle().trouble().problem(), "its sides are still whole");
    }

    @Test
    void anEvenFigureSaysOneValue() {
        for (int phase = 0; phase < 4; phase++) {
            Floor floor = new Floor();
            assertTrue(floor.figure(3, 1, 6.0D, Math.PI * phase / 6.0D, List.of(Sign.SELF, Sign.UP, Sign.EVENNESS)));
            assertEquals(8, says(floor, Sign.EVENNESS), "the blocks alone make nothing crooked");
        }
        Floor square = new Floor();
        assertTrue(square.figure(4, 1, 5.0D, 0.0D, List.of(Sign.SELF, Sign.SWIFTNESS, Sign.ANGLE, Sign.ANGLE)));
        Phrase keeps = square.circle().phrases().getFirst();
        assertEquals(4, keeps.dots(Question.LEVEL, 1));
        assertEquals(5, keeps.dots(Question.HOW_LONG, 1), "and what the hand adds");
    }

    private static Floor push() {
        return push(2.0D);
    }

    private static Floor push(double radius) {
        Floor floor = new Floor();
        floor.figure(3, 1, radius, 0.0D, PUSH);
        return floor;
    }
}
