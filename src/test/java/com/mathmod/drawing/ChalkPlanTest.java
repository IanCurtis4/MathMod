package com.mathmod.drawing;

import com.mathmod.drawing.ChalkPlan.Resize;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What can change in a drawing, and the guide that waits for the chalk. */
class ChalkPlanTest {
    private static final Spot WHO = Spot.CENTER.at(3.0D, 0.0D);
    private static final Spot WHERE = Spot.CENTER.at(3.0D, Math.PI * 2.0D / 3.0D);
    private static final Spot HOW_MUCH = Spot.CENTER.at(3.0D, Math.PI * 4.0D / 3.0D);
    private static final List<Sign> AMOUNTS = List.of(Sign.IMPULSE, Sign.AMOUNT, Sign.HEAT, Sign.LIGHT, Sign.NIGHT, Sign.RAIN, Sign.ORDER, Sign.ANGLE, Sign.EVENNESS, Sign.BEARING, Sign.DISTANCE);
    /** Pushes creatures up, inside a circle of four blocks. */
    private static final ChalkDrawing PUSH = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(4.0D, 0.0D), false).drawing()
            .figure(new Shape(3, 1), Spot.CENTER, WHO, false, ChalkColor.WHITE).drawing()
            .mark(new Mark(WHO, Sign.CREATURES, 0)).drawing().mark(new Mark(WHERE, Sign.UP, 0)).drawing()
            .mark(new Mark(HOW_MUCH, Sign.IMPULSE, 3)).drawing();

    @Test
    void onlySymbolsThatAnswerTheCornerAreOffered() {
        assertEquals(List.of(Sign.SELF, Sign.CREATURES, Sign.FOES), signs(PUSH, WHO));
        assertEquals(List.of(Sign.UP, Sign.GAZE, Sign.AHEAD, Sign.AWAY), signs(PUSH, WHERE), "a step needs a figure to walk on");
        assertEquals(AMOUNTS, signs(PUSH, HOW_MUCH), "a wave needs its two circles");
        assertTrue(FormulaEdits.symbols(PUSH, new Spot(1.0D, 0.0D)).isEmpty(), "no corner, no symbol");
    }

    @Test
    void anEmptyCornerCanBeFilled() {
        ChalkDrawing empty = PUSH.without(PUSH.markAt(HOW_MUCH, Spot.SAME).orElseThrow());
        assertEquals(AMOUNTS, signs(empty, HOW_MUCH));
    }

    @Test
    void dotsAreOnlyOfferedWhereTheyCount() {
        assertEquals(9, FormulaEdits.dots(PUSH, new Mark(HOW_MUCH, Sign.IMPULSE, 3)).size());
        assertEquals(8, FormulaEdits.dots(PUSH, new Mark(HOW_MUCH, Sign.AMOUNT, 3)).size(), "dots alone cannot be none");
        assertTrue(FormulaEdits.dots(PUSH, new Mark(WHO, Sign.CREATURES, 0)).isEmpty());
    }

    @Test
    void theReachStaysOutsideOfTheInnerCircle() {
        assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8), FormulaEdits.reaches(PUSH));
        ChalkDrawing ring = PUSH.circle(Spot.CENTER, new Spot(2.0D, 0.0D), false).drawing();
        assertEquals(List.of(3, 4, 5, 6, 7, 8), FormulaEdits.reaches(ring));
    }

    @Test
    void aPlanIsTracedOnePieceAtATime() {
        Mark foes = new Mark(WHO, Sign.FOES, 0);
        ChalkPlan plan = ChalkPlan.NONE.with(new Mark(WHO, Sign.SELF, 0)).with(foes).with(new Resize(4.0D, 6.0D));
        assertEquals(List.of(foes), plan.marks(), "one plan for a corner");

        ChalkDrawing traced = plan.traced(PUSH);
        assertEquals(6.0D, FormulaEdits.reach(traced).orElseThrow());
        assertEquals(foes, traced.markAt(WHO, Spot.SAME).orElseThrow());
        assertEquals(PUSH.strokes().size(), traced.strokes().size(), "the old circle is gone");

        ChalkPlan circleLeft = plan.kept(plan.marked(PUSH));
        assertEquals(new ChalkPlan(List.of(), plan.circle()), circleLeft);
        assertTrue(circleLeft.kept(traced).isEmpty(), "all of it is there");
    }

    @Test
    void aPlanGoesWithItsPlace() {
        ChalkPlan plan = ChalkPlan.NONE.with(new Mark(WHO, Sign.FOES, 0)).with(new Resize(4.0D, 6.0D));
        assertEquals(plan, plan.kept(PUSH));
        assertTrue(plan.kept(ChalkDrawing.EMPTY).isEmpty());
        assertEquals(Optional.empty(), plan.kept(PUSH.without(DrawnFigures.circles(PUSH, Spot.CENTER).getFirst())).circle());
    }

    @Test
    void aSmallerFigureKeepsItsCorner() {
        ChalkDrawing drawing = PUSH.without(PUSH.markAt(HOW_MUCH, Spot.SAME).orElseThrow())
                .figure(new Shape(5, 1), HOW_MUCH, HOW_MUCH.at(1.5D, 0.0D), false, ChalkColor.WHITE).drawing()
                .mark(new Mark(HOW_MUCH.at(1.5D, 0.0D), Sign.FOES, 0)).drawing();
        assertFalse(Formula.of(drawing).at(HOW_MUCH).orElseThrow().inner().isEmpty());
        assertTrue(FormulaEdits.symbols(drawing, HOW_MUCH).isEmpty());
        assertTrue(signs(drawing, HOW_MUCH.at(1.5D, 0.0D)).contains(Sign.CREATURES), "its own corners change like any other");
    }

    private static List<Sign> signs(ChalkDrawing drawing, Spot spot) {
        return FormulaEdits.symbols(drawing, spot).stream().map(Mark::sign).toList();
    }
}
