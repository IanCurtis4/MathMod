package com.mathmod.path;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.ChalkFigure.Cell;
import com.mathmod.figure.Freehand;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which symbols on a line of blocks send a circle along it. */
class PathSignsTest {
    private static final Mark HERE = new Mark(new Spot(6.0D, 0.0D), Sign.HERE, 0);
    private static final Mark REFINE = new Mark(new Spot(8.0D, 0.0D), Sign.REFINE, 0);

    private static ChalkDrawing push() {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -4.0D), false).drawing()
                .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.FOES, Sign.AWAY, Sign.IMPULSE};
        for (int i = 0; i < 3; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / 3.0D), signs[i], i == 2 ? 8 : 0)).drawing();
        }
        return drawing;
    }

    private static ChalkDrawing with(ChalkDrawing drawing, Mark... marks) {
        List<Mark> all = new java.util.ArrayList<>(drawing.marks());
        all.addAll(List.of(marks));
        return new ChalkDrawing(drawing.strokes(), all);
    }

    private static Set<Cell> line(int from, int to) {
        Set<Cell> cells = new HashSet<>();
        for (int x = from; x <= to; x++) {
            cells.add(new Cell(x, 0));
        }
        return cells;
    }

    private static Optional<PathSigns.Found> in(ChalkDrawing drawing, Set<Cell> drawn) {
        return PathSigns.in(drawing, drawn, drawing.marks().stream().filter(mark -> Freehand.onBlock(drawing, mark)).map(mark -> Freehand.cell(mark.spot())).collect(Collectors.toSet()));
    }

    @Test
    void theLineGoesOutOfTheCircle() {
        PathSigns.Found found = in(with(push(), HERE, REFINE), line(4, 11)).orElseThrow();
        assertEquals(Optional.empty(), found.signs().problem());
        assertEquals(Set.of(new Cell(4, 0)), found.signs().first(), "only the block beside the circle");
        assertEquals(4.0D, found.signs().radius());
        assertFalse(found.signs().turned());
        assertEquals(push().marks(), found.drawing().marks(), "nothing else is changed");
        assertTrue(CircleReading.of(found.drawing()).found());
        assertTrue(found.drawn().isEmpty());
        assertEquals(Set.of(new Cell(5, 0)), in(with(push(), HERE), line(5, 11)).orElseThrow().signs().first(), "it may start one block farther");
    }

    @Test
    void theWayFollowsTheTwoSymbols() {
        Mark near = new Mark(new Spot(5.0D, 0.0D), Sign.REFINE, 0);
        assertTrue(in(with(push(), HERE, near), line(4, 11)).orElseThrow().signs().turned());
    }

    @Test
    void itTellsWhatIsMissing() {
        assertEquals(Optional.of(PathSigns.Problem.APART), in(with(push(), HERE), line(6, 11)).orElseThrow().signs().problem());
        assertEquals(Optional.of(PathSigns.Problem.NO_CIRCLE), in(with(ChalkDrawing.EMPTY, HERE), line(4, 11)).orElseThrow().signs().problem());
    }

    @Test
    void otherLinesKeepTheirWords() {
        assertTrue(in(push(), line(4, 11)).isEmpty(), "a line without a symbol");
        assertTrue(in(with(push(), REFINE), line(4, 11)).isEmpty(), "a limit alone");
        assertTrue(in(with(push(), HERE, new Mark(new Spot(8.0D, 0.0D), Sign.ANYTHING, 0)), line(4, 11)).isEmpty(), "an errand of a network");
        assertTrue(in(with(push(), HERE, new Mark(new Spot(8.0D, 0.0D), Sign.HERE, 0)), line(4, 11)).isEmpty(), "twice the same");
    }

    @Test
    void aCircleByHandIsNoPartOfTheLine() {
        Set<Cell> drawn = line(4, 11);
        Set<Cell> ring = new HashSet<>();
        for (int i = 0; i < 400; i++) {
            ring.add(Freehand.cell(Spot.CENTER.at(4.0D, Math.PI * 2.0D * i / 400)));
        }
        drawn.addAll(ring);
        PathSigns.Found found = in(with(ChalkDrawing.EMPTY, HERE, REFINE), drawn).orElseThrow();
        assertEquals(Optional.empty(), found.signs().problem());
        assertEquals(ring, found.drawn(), "the circle stays");
        assertEquals(Set.of(new Cell(5, 0)), found.signs().first());
        assertEquals(4.0D, found.signs().radius(), 0.3D);
    }

    @Test
    void aSymbolOfSomebodyIsAGate() {
        Mark foes = new Mark(new Spot(7.0D, 0.0D), Sign.FOES, 0);
        PathSigns.Found found = in(with(push(), HERE, REFINE, foes), line(4, 11)).orElseThrow();
        assertEquals(java.util.Map.of(new Cell(7, 0), Sign.FOES), found.signs().gates());
        assertEquals(push().marks(), found.drawing().marks(), "the circle does not read it");
        assertTrue(in(with(push(), HERE, foes), line(4, 11)).isEmpty(), "without a limit it may be the errand of a network");
        assertTrue(in(with(push(), HERE, REFINE), line(4, 11)).orElseThrow().signs().gates().isEmpty());
    }

    @Test
    void aFoeTakesTheGateOfFoes() {
        assertTrue(PathSigns.rank(Set.of(Sign.FOES)) < PathSigns.rank(Set.of(Sign.CREATURES)));
        assertTrue(PathSigns.rank(Set.of(Sign.CREATURES)) < PathSigns.rank(Set.of()), "a way without a symbol is for the others");
    }
}
