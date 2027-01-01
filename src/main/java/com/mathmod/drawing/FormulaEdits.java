package com.mathmod.drawing;

import com.mathmod.tables.PropertyTable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** What can change in a drawing while it still says the same kind of thing. Each answer is tried out by reading the result. */
public final class FormulaEdits {
    /** Only stands for some item or block. No rule asks which one it is. */
    private static final String ANY_THING = "minecraft:stone";
    private static final int USUAL_DOTS = 4;

    private FormulaEdits() {
    }

    /** True when the drawing has a corner there and can still be read with this symbol on it. */
    public static boolean fits(ChalkDrawing drawing, Mark mark) {
        Formula before = Formula.of(drawing);
        if (before.markAt(mark.spot()).isEmpty() && before.at(mark.spot()).isEmpty()) {
            return false;
        }
        ChalkDrawing.Drawn drawn = drawing.mark(mark);
        return drawn.problem() == ChalkDrawing.Problem.ALREADY_THERE || drawn.problem() == null && alike(before, Formula.of(drawn.drawing()));
    }

    private static boolean alike(Formula one, Formula other) {
        return !one.clauses().isEmpty()
                && one.clauses().stream().map(Formula.Clause::kind).toList().equals(other.clauses().stream().map(Formula.Clause::kind).toList());
    }

    /** The symbols that can stand on a corner, each with its usual dots. {@link Sign#MATTER} is there for any item, and {@link Sign#BLOCK} for any block. */
    public static List<Mark> symbols(ChalkDrawing drawing, Spot spot) {
        if (Formula.of(drawing).at(spot).filter(piece -> piece.inner().isPresent()).isPresent()) {
            // A smaller figure stands there.
            return List.of();
        }
        return Arrays.stream(Sign.values()).filter(sign -> sign != Sign.TOWARD && sign != Sign.CIPHER && sign != Sign.REBOUND)
                .flatMap(sign -> sign == Sign.PROPERTY ? PropertyTable.ofCreatures().stream().map(property -> new Mark(spot, sign, 0, property.id())) : Stream.of(new Mark(spot, sign, sign == Sign.AMOUNT ? USUAL_DOTS : 0, sign == Sign.MATTER || sign == Sign.BLOCK ? ANY_THING : "")))
                .filter(mark -> fits(drawing, mark)).toList();
    }

    /** The numbers of dots that a symbol can have there. Fewer than two are no choice. */
    public static List<Integer> dots(ChalkDrawing drawing, Mark mark) {
        List<Integer> dots = new ArrayList<>();
        for (int many = mark.sign().fewestDots(); many <= Mark.MOST_DOTS && mark.sign().measured(); many++) {
            if (fits(drawing, dotted(mark, many))) {
                dots.add(many);
            }
        }
        return dots.size() < 2 ? List.of() : dots;
    }

    public static Mark dotted(Mark mark, int dots) {
        return new Mark(mark.spot(), mark.sign(), dots, mark.matter());
    }

    /** The radius of the outer circle around the Anchor. */
    public static Optional<Double> reach(ChalkDrawing drawing) {
        return DrawnFigures.circles(drawing, Spot.CENTER).stream().findFirst().map(Stroke.Circle::radius);
    }

    /** The whole blocks that the outer circle can reach, still outside of any other one. A compass finds them all. */
    public static List<Integer> reaches(ChalkDrawing drawing) {
        List<Stroke.Circle> circles = DrawnFigures.circles(drawing, Spot.CENTER);
        Formula before = Formula.of(drawing);
        List<Integer> reaches = new ArrayList<>();
        for (int radius = 1; radius <= ChalkDrawing.UNITS && !circles.isEmpty(); radius++) {
            double from = circles.getFirst().radius();
            if (circles.size() > 1 && radius <= circles.get(1).radius() + Spot.SAME) {
                continue;
            }
            ChalkDrawing.Drawn drawn = ChalkPlan.resized(drawing, new ChalkPlan.Resize(from, radius), ChalkColor.WHITE);
            if (Math.abs(from - radius) < Spot.SAME || drawn.problem() == null && alike(before, Formula.of(drawn.drawing()))) {
                reaches.add(radius);
            }
        }
        return reaches;
    }
}
