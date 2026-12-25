package com.mathmod.drawing;

import com.mathmod.drawing.Formula.Clause;
import com.mathmod.drawing.Formula.Piece;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Each piece of a formula stands where the floor says it. */
class FormulaTest {
    private ChalkDrawing drawing = ChalkDrawing.EMPTY;

    @Test
    void aPieceKnowsItsCornerWhereverTheFigureStarts() {
        for (int turn = 0; turn < 3; turn++) {
            drawing = ChalkDrawing.EMPTY;
            polygon(Spot.CENTER, 3, 4.0D);
            Mark self = put(corner(3, 4.0D, turn), Sign.SELF, 0);
            Mark up = put(corner(3, 4.0D, turn + 1), Sign.UP, 0);
            Formula formula = Formula.of(drawing);
            Clause push = formula.clauses().getFirst();
            assertEquals("circle.push", push.kind());
            assertEquals(List.of("who", "where", "how_much"), push.pieces().stream().map(Piece::question).toList());
            assertEquals(self, push.pieces().get(0).mark().orElseThrow());
            assertEquals(up, push.pieces().get(1).mark().orElseThrow());
            assertTrue(push.pieces().get(2).usual(), "an empty corner is a piece too");
            assertTrue(push.pieces().get(2).spot().same(corner(3, 4.0D, turn + 2)));
        }
    }

    @Test
    void aSmallerFigureIsInsideItsPiece() {
        polygon(Spot.CENTER, 3, 6.0D);
        put(corner(3, 6.0D, 0), Sign.SELF, 0);
        put(corner(3, 6.0D, 1), Sign.UP, 0);
        Spot corner = corner(3, 6.0D, 2);
        polygon(corner, 5, 2.0D);
        Spot who = corner.at(2.0D, 0.0D);
        put(who, Sign.FOES, 0);
        Formula formula = Formula.of(drawing);
        assertEquals(1, formula.clauses().size());
        Clause inner = formula.clauses().getFirst().pieces().get(2).inner().orElseThrow();
        assertEquals("circle.measure", inner.kind());
        assertEquals("what", formula.at(who).orElseThrow().question());
        assertEquals(8, formula.pieces().size());
    }

    @Test
    void anErrandAndItsPace() {
        polygon(Spot.CENTER, 4, 4.0D);
        drawing = drawing.mark(new Mark(corner(4, 4.0D, 0), Sign.MATTER, 0, "minecraft:coal")).drawing();
        put(corner(4, 4.0D, 1), Sign.HERE, 0);
        Mark pace = put(Spot.CENTER, Sign.TIME, 3);
        Formula formula = Formula.of(drawing);
        assertEquals("network.stock", formula.clauses().getFirst().kind());
        assertEquals(List.of("what", "where", "how_many", "how_often"), formula.clauses().getFirst().pieces().stream().map(Piece::question).toList());
        assertEquals(pace, formula.middle().orElseThrow());
    }

    @Test
    void aJudgementHasItsConditionsFirst() {
        drawing = drawing.circle(new Spot(-2.0D, 0.0D), new Spot(1.0D, 0.0D), false).drawing();
        drawing = drawing.mark(new Mark(new Spot(-2.0D, 0.0D), Sign.MATTER, 0, "minecraft:coal")).drawing();
        put(Spot.CENTER, Sign.SIGNAL, 0);
        Formula formula = Formula.of(drawing);
        assertEquals("network.judge", formula.clauses().getFirst().kind());
        assertEquals(List.of("condition", "outcome"), formula.clauses().getFirst().pieces().stream().map(Piece::question).toList());
        assertTrue(formula.middle().isEmpty(), "the outcome is a piece already");
    }

    @Test
    void whatCannotBeReadHasNoFormula() {
        put(new Spot(3.0D, 0.0D), Sign.SELF, 0);
        assertEquals(Formula.EMPTY, Formula.of(drawing));
        assertEquals(Formula.EMPTY, Formula.of(ChalkDrawing.EMPTY));
    }

    private Mark put(Spot spot, Sign sign, int dots) {
        Mark mark = new Mark(spot, sign, dots);
        ChalkDrawing.Drawn drawn = drawing.mark(mark);
        assertEquals(null, drawn.problem());
        drawing = drawn.drawing();
        return mark;
    }

    private void polygon(Spot center, int corners, double radius) {
        ChalkDrawing.Drawn drawn = drawing.figure(new Shape(corners, 1), center, center.at(radius, 0.0D), false, ChalkColor.WHITE);
        assertEquals(null, drawn.problem());
        drawing = drawn.drawing();
    }

    private static Spot corner(int corners, double radius, int index) {
        return Spot.CENTER.at(radius, Math.PI * 2.0D * index / corners);
    }
}
