package com.mathmod.drawing;

import com.mathmod.drawing.Errand.Answer;
import com.mathmod.drawing.Errand.Kind;
import com.mathmod.drawing.NetworkReading.Problem;
import com.mathmod.drawing.NetworkReading.Unreadable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * A circle that rays from the middle cut into slices. Each ray has its symbol where it meets the circle, and its slice goes from
 * there to the next ray, clockwise. The size of a slice is its part of the whole, in eighths. The middle says what happens:
 * {@link Sign#SPLIT} parts something, and here that is raw matter and its entropy.
 */
final class Disc {
    static final int EIGHTHS = 8;
    private static final double EIGHTH = Math.PI * 2.0D / EIGHTHS;

    /** @param mark the symbol of the ray that starts it */
    record Slice(Mark mark, int eighths) {
    }

    private Disc() {
    }

    /** True for a drawing that means to be one, even if it cannot be read yet. */
    static boolean drawn(ChalkDrawing drawing) {
        return drawing.markAt(Spot.CENTER, Spot.SAME).filter(mark -> mark.sign() == Sign.SPLIT).isPresent()
                && drawing.marks().stream().anyMatch(mark -> mark.sign().ofNetwork());
    }

    static List<Slice> slices(ChalkDrawing drawing) {
        List<Stroke.Circle> circles = DrawnFigures.circles(drawing, Spot.CENTER);
        if (circles.size() != 1) {
            throw new Unreadable(circles.isEmpty() ? Problem.NO_RIM : Problem.TOO_MANY_CIRCLES, Spot.CENTER, null);
        }
        Stroke.Circle rim = circles.getFirst();
        List<Stroke.Line> lines = DrawnFigures.lines(drawing).stream().filter(line -> line.distanceTo(Spot.CENTER) < Spot.SAME).toList();
        List<Mark> rays = new ArrayList<>();
        for (Mark mark : drawing.marks()) {
            if (mark.spot().same(Spot.CENTER)) {
                continue;
            }
            if (rim.distanceTo(mark.spot()) >= Spot.SAME) {
                throw new Unreadable(Problem.LOOSE_SIGN, mark.spot(), null);
            }
            if (lines.stream().noneMatch(line -> line.distanceTo(mark.spot()) < Spot.SAME)) {
                throw new Unreadable(Problem.NO_RAY, mark.spot(), null);
            }
            if (!Spot.CENTER.at(rim.radius(), eighth(mark) * EIGHTH).same(mark.spot())) {
                throw new Unreadable(Problem.NOT_AN_EIGHTH, mark.spot(), null);
            }
            rays.add(mark);
        }
        for (Stroke.Line line : lines) {
            for (Spot end : List.of(line.from(), line.to())) {
                if (!end.same(Spot.CENTER) && rays.stream().noneMatch(ray -> Spot.CENTER.at(end.distanceTo(Spot.CENTER), Spot.CENTER.angleTo(ray.spot())).same(end))) {
                    throw new Unreadable(Problem.EMPTY_RAY, end, null);
                }
            }
        }
        rays.sort(Comparator.comparingInt(Disc::eighth));
        List<Slice> slices = new ArrayList<>();
        for (int i = 0; i < rays.size(); i++) {
            int next = eighth(rays.get((i + 1) % rays.size())) - eighth(rays.get(i));
            slices.add(new Slice(rays.get(i), next > 0 ? next : next + EIGHTHS));
        }
        return slices;
    }

    private static int eighth(Mark mark) {
        return (int) Math.round(Spot.CENTER.angleTo(mark.spot()) / EIGHTH) % EIGHTHS;
    }

    /** Raw matter and how much order to buy for it. */
    static Errand errand(ChalkDrawing drawing) {
        List<Slice> slices = slices(drawing);
        Slice what = only(slices, Sign.MATTER);
        Slice order = only(slices, Sign.ENTROPY);
        if (slices.size() > 2) {
            Slice other = slices.stream().filter(slice -> slice != what && slice != order).findFirst().orElseThrow();
            throw new Unreadable(Problem.TWO_RAYS, other.mark().spot(), null);
        }
        NetworkReading.checkItem(what.mark());
        if (what.mark().dots() > 0) {
            // The slice says how much, not dots.
            throw new Unreadable(Problem.NOT_ASKED, what.mark().spot(), null);
        }
        return new Errand(Kind.PART, Spot.CENTER, List.of(new Answer.Symbol(what.mark()),
                new Answer.Symbol(new Mark(order.mark().spot(), Sign.AMOUNT, order.eighths()))), null, new Answer.Usual(), ChalkColor.WHITE);
    }

    private static Slice only(List<Slice> slices, Sign sign) {
        return slices.stream().filter(slice -> slice.mark().sign() == sign).findFirst()
                .orElseThrow(() -> new Unreadable(Problem.TWO_RAYS, slices.isEmpty() ? Spot.CENTER : slices.getFirst().mark().spot(), null));
    }

    static Formula.Clause clause(ChalkDrawing drawing) {
        List<Slice> slices = slices(drawing);
        return new Formula.Clause("network.part", List.of(piece(drawing, Errand.Question.WHAT, only(slices, Sign.MATTER)), piece(drawing, Errand.Question.ORDER, only(slices, Sign.ENTROPY))));
    }

    private static Formula.Piece piece(ChalkDrawing drawing, Errand.Question question, Slice slice) {
        return Formula.Piece.of(question, slice.mark().spot(), drawing.markAt(slice.mark().spot(), Spot.SAME), Optional.empty());
    }
}
