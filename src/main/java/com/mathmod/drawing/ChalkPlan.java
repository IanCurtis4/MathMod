package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What a player means to change in a drawing. It lies on the floor as a golden guide and does nothing until it is traced with
 * chalk, so the drawing goes on saying what it said.
 *
 * @param circle another size for the outer circle around the Anchor
 */
public record ChalkPlan(List<Mark> marks, Optional<Resize> circle) {
    public static final ChalkPlan NONE = new ChalkPlan(List.of(), Optional.empty());

    /** From one radius to another, in blocks. */
    public record Resize(double from, double to) {
    }

    public ChalkPlan {
        marks = List.copyOf(marks);
    }

    public boolean isEmpty() {
        return marks.isEmpty() && circle.isEmpty();
    }

    public Optional<Mark> markAt(Spot spot, double tolerance) {
        return new ChalkDrawing(List.of(), marks).markAt(spot, tolerance);
    }

    /** With a symbol, in the place of any other one that was planned for its spot. */
    public ChalkPlan with(Mark mark) {
        List<Mark> next = new ArrayList<>(without(mark.spot()).marks);
        next.add(mark);
        return new ChalkPlan(next, circle);
    }

    public ChalkPlan without(Spot spot) {
        return new ChalkPlan(marks.stream().filter(mark -> !mark.spot().same(spot)).toList(), circle);
    }

    public ChalkPlan with(Resize resize) {
        return new ChalkPlan(marks, Optional.of(resize));
    }

    public ChalkPlan withoutCircle() {
        return new ChalkPlan(marks, Optional.empty());
    }

    /** The drawing with the planned symbols, and its circle as it is. */
    public ChalkDrawing marked(ChalkDrawing drawing) {
        ChalkDrawing next = drawing;
        for (Mark mark : marks) {
            next = next.mark(mark).drawing();
        }
        return next;
    }

    /** The drawing once all of it is traced. */
    public ChalkDrawing traced(ChalkDrawing drawing) {
        ChalkDrawing next = marked(drawing);
        return circle.map(resize -> resized(next, resize, ChalkColor.WHITE).drawing()).orElse(next);
    }

    /** The drawing with only the circle changed. */
    public static ChalkDrawing.Drawn resized(ChalkDrawing drawing, Resize resize, ChalkColor color) {
        ChalkDrawing left = circle(drawing, resize.from()).map(drawing::without).orElse(drawing);
        ChalkDrawing.Drawn drawn = left.circle(Spot.CENTER, new Spot(resize.to(), 0.0D), false, color);
        return drawn.problem() == null ? drawn : new ChalkDrawing.Drawn(drawing, drawn.problem());
    }

    private static Optional<Stroke.Circle> circle(ChalkDrawing drawing, double radius) {
        return DrawnFigures.circles(drawing, Spot.CENTER).stream().filter(circle -> Math.abs(circle.radius() - radius) < Spot.SAME).findFirst();
    }

    /** What is still to do in a drawing that changed: not what is there by now, nor what lost its place. */
    public ChalkPlan kept(ChalkDrawing drawing) {
        if (isEmpty()) {
            return this;
        }
        List<Spot> spots = drawing.markSpots();
        List<Mark> left = marks.stream().filter(mark -> !drawing.marks().contains(mark) && spots.stream().anyMatch(mark.spot()::same)).toList();
        return new ChalkPlan(left, circle.filter(resize -> circle(drawing, resize.from()).isPresent()));
    }
}
