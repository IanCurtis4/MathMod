package com.mathmod.drawing;

import com.mathmod.tables.Prices;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What a player means to change in a drawing. It lies on the floor as a golden guide and does nothing until it is traced with
 * chalk, so the drawing goes on saying what it said.
 *
 * @param strokes what is still to be drawn with ruler and compass
 * @param circle  another size for the outer circle around the Anchor
 */
public record ChalkPlan(List<Stroke> strokes, List<Mark> marks, Optional<Resize> circle) {
    public static final ChalkPlan NONE = new ChalkPlan(List.of(), Optional.empty());

    /** From one radius to another, in blocks. */
    public record Resize(double from, double to) {
    }

    public ChalkPlan {
        strokes = List.copyOf(strokes);
        marks = List.copyOf(marks);
    }

    /** A change in a drawing that has all of its strokes. */
    public ChalkPlan(List<Mark> marks, Optional<Resize> circle) {
        this(List.of(), marks, circle);
    }

    /** What is missing on a floor for a whole drawing. It says nothing about the chalk that has no place in it. */
    public static ChalkPlan toward(ChalkDrawing floor, ChalkDrawing target) {
        Optional<Resize> circle = resize(floor, target);
        return new ChalkPlan(floor.added(target).stream().filter(stroke -> !stroke.guide() && circle.filter(resize -> around(stroke, resize.to())).isEmpty()).toList(),
                target.marks().stream().filter(mark -> !floor.marks().contains(mark)).toList(), circle);
    }

    /** The chalk of a floor that has no place in another drawing. Only a hand with chalk may rub it out. */
    public static ChalkDrawing leftover(ChalkDrawing whole, ChalkDrawing target) {
        // A line that reads the place is no part of a function, and does not get in its way.
        ChalkDrawing floor = FallLine.in(whole).rest();
        Optional<Resize> circle = resize(floor, target);
        return new ChalkDrawing(floor.strokes().stream().filter(stroke -> !stroke.guide() && circle.filter(resize -> around(stroke, resize.from())).isEmpty()
                        && outside(stroke, target)).toList(),
                floor.marks().stream().filter(mark -> target.markAt(mark.spot(), Spot.SAME).isEmpty()).toList());
    }

    /** True when some of a stroke is outside of the strokes of a drawing. Two short lines may make a long one. */
    private static boolean outside(Stroke stroke, ChalkDrawing target) {
        return switch (stroke) {
            case Stroke.Circle circle -> target.strokes().stream().noneMatch(other -> other instanceof Stroke.Circle same && circle.same(same));
            case Stroke.Bend bend -> target.strokes().stream().noneMatch(other -> other instanceof Stroke.Bend same && bend.curve().same(same.curve()));
            case Stroke.Line line -> DrawnFigures.lines(target).stream().noneMatch(other -> other.distanceTo(line.from()) < Spot.SAME && other.distanceTo(line.to()) < Spot.SAME);
        };
    }

    private static boolean around(Stroke stroke, double radius) {
        return stroke instanceof Stroke.Circle circle && circle.center().same(Spot.CENTER) && Math.abs(circle.radius() - radius) < Spot.SAME;
    }

    /** The outer circle of one drawing in the size of the other. A circle that both have stays. */
    private static Optional<Resize> resize(ChalkDrawing floor, ChalkDrawing target) {
        List<Stroke.Circle> now = DrawnFigures.circles(floor, Spot.CENTER);
        List<Stroke.Circle> then = DrawnFigures.circles(target, Spot.CENTER);
        return now.isEmpty() || now.size() != then.size() || now.getFirst().same(then.getFirst()) ? Optional.empty()
                : Optional.of(new Resize(now.getFirst().radius(), then.getFirst().radius()));
    }

    public boolean isEmpty() {
        return strokes.isEmpty() && marks.isEmpty() && circle.isEmpty();
    }

    /** True for a whole drawing, and not only for other symbols in one. */
    public boolean whole() {
        return !strokes.isEmpty();
    }

    public Optional<Stroke> strokeAt(Spot pointer, double tolerance) {
        return new ChalkDrawing(strokes, List.of()).strokeAt(pointer, tolerance);
    }

    /** Blocks of chalk line that all of it takes. */
    public int chalk() {
        return strokes.stream().mapToInt(Stroke::chalk).sum() + marks.size() * Prices.BLOCKS_PER_SYMBOL.count()
                + circle.map(resize -> new Stroke.Circle(Spot.CENTER, resize.to(), false).chalk()).orElse(0);
    }

    /** The drawing with what is planned for the places that have no symbol yet. Nothing is hidden by those. */
    public ChalkDrawing base(ChalkDrawing drawing) {
        return new ChalkPlan(marks.stream().filter(mark -> drawing.markAt(mark.spot(), Spot.SAME).isEmpty()).toList(), Optional.empty()).marked(drawing);
    }

    public Optional<Mark> markAt(Spot spot, double tolerance) {
        return new ChalkDrawing(List.of(), marks).markAt(spot, tolerance);
    }

    /** With a symbol, in the place of any other one that was planned for its spot. */
    public ChalkPlan with(Mark mark) {
        List<Mark> next = new ArrayList<>(without(mark.spot()).marks);
        next.add(mark);
        return new ChalkPlan(strokes, next, circle);
    }

    public ChalkPlan without(Spot spot) {
        return new ChalkPlan(strokes, marks.stream().filter(mark -> !mark.spot().same(spot)).toList(), circle);
    }

    public ChalkPlan with(Resize resize) {
        return new ChalkPlan(strokes, marks, Optional.of(resize));
    }

    public ChalkPlan withoutCircle() {
        return new ChalkPlan(strokes, marks, Optional.empty());
    }

    /** The drawing with the planned symbols, and its circle as it is. */
    public ChalkDrawing marked(ChalkDrawing drawing) {
        ChalkDrawing next = drawing;
        for (Mark mark : marks) {
            next = next.mark(mark).drawing();
        }
        return next;
    }

    private ChalkDrawing stroked(ChalkDrawing drawing, ChalkColor color, boolean waxed) {
        ChalkDrawing next = drawing;
        for (Stroke stroke : strokes) {
            next = drawn(next, stroke, color, waxed).drawing();
        }
        return next;
    }

    /** The drawing with one more of the planned strokes, in the colour of the chalk that traces it. */
    public static ChalkDrawing.Drawn drawn(ChalkDrawing drawing, Stroke stroke, ChalkColor color) {
        return drawn(drawing, stroke, color, false);
    }

    public static ChalkDrawing.Drawn drawn(ChalkDrawing drawing, Stroke stroke, ChalkColor color, boolean waxed) {
        return switch (stroke) {
            case Stroke.Line line -> drawing.line(line.from(), line.to(), false, color, waxed);
            case Stroke.Circle circle -> drawing.circle(circle.center(), circle.center().at(circle.radius(), 0.0D), false, color, waxed);
            case Stroke.Bend bend -> drawing.curve(bend.curve(), false, color, waxed);
        };
    }

    /** The drawing once all of it is traced. */
    public ChalkDrawing traced(ChalkDrawing drawing) {
        return traced(drawing, false);
    }

    public ChalkDrawing traced(ChalkDrawing drawing, boolean waxed) {
        return traced(drawing, ChalkColor.WHITE, waxed);
    }

    /** In one colour, as far as there is something to draw. */
    public ChalkDrawing traced(ChalkDrawing drawing, ChalkColor color, boolean waxed) {
        ChalkDrawing next = marked(stroked(drawing, color, waxed));
        return circle.map(resize -> resized(next, resize, color, waxed).drawing()).orElse(next);
    }

    /** The drawing with only the circle changed. */
    public static ChalkDrawing.Drawn resized(ChalkDrawing drawing, Resize resize, ChalkColor color) {
        return resized(drawing, resize, color, false);
    }

    public static ChalkDrawing.Drawn resized(ChalkDrawing drawing, Resize resize, ChalkColor color, boolean waxed) {
        ChalkDrawing left = circle(drawing, resize.from()).map(drawing::without).orElse(drawing);
        ChalkDrawing.Drawn drawn = left.circle(Spot.CENTER, new Spot(resize.to(), 0.0D), false, color, waxed);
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
        List<Spot> spots = stroked(drawing, ChalkColor.WHITE, false).markSpots();
        List<Mark> left = marks.stream().filter(mark -> !drawing.marks().contains(mark) && spots.stream().anyMatch(mark.spot()::same)).toList();
        return new ChalkPlan(strokes.stream().filter(stroke -> !there(drawing, stroke)).toList(), left,
                circle.filter(resize -> circle(drawing, resize.from()).isPresent()));
    }

    /** True for a stroke that is there in any colour. */
    private static boolean there(ChalkDrawing drawing, Stroke stroke) {
        return drawing.strokes().stream().anyMatch(other -> !other.guide() && switch (stroke) {
            case Stroke.Line line -> other.distanceTo(line.from()) < Spot.SAME && other.distanceTo(line.to()) < Spot.SAME && other instanceof Stroke.Line;
            case Stroke.Circle circle -> other instanceof Stroke.Circle same && circle.same(same);
            case Stroke.Bend bend -> other instanceof Stroke.Bend same && bend.curve().same(same.curve());
        });
    }
}
