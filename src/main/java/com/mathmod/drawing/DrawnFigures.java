package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Finds the circles and the regular figures of a drawing around one middle. Guides and loose lines are not part of any figure. */
public final class DrawnFigures {
    /** The figures that ruler and compass can make, up to twelve corners. */
    public static final List<Integer> CORNERS = List.of(3, 4, 5, 6, 8, 10, 12);
    private static final double TURN = Math.PI * 2.0D;

    /**
     * Corners joined to the one {@code step} places ahead: 1 is a polygon, more is a star of a single line.
     *
     * @param first the corner closest after north, clockwise
     */
    public record Figure(int corners, int step, Spot center, double radius, double first) {
        public Spot corner(int index) {
            return center.at(radius, first + TURN * index / corners);
        }
    }

    private DrawnFigures() {
    }

    /** From the largest to the smallest. */
    public static List<Stroke.Circle> circles(ChalkDrawing drawing, Spot center) {
        return drawing.strokes().stream()
                .filter(stroke -> !stroke.guide())
                .filter(Stroke.Circle.class::isInstance)
                .map(Stroke.Circle.class::cast)
                .filter(circle -> circle.center().same(center))
                .sorted(Comparator.comparingDouble(Stroke.Circle::radius).reversed())
                .toList();
    }

    /** The curves of a drawing in the order in which they were drawn, wherever they are. */
    public static List<Curve> curves(ChalkDrawing drawing) {
        return drawing.strokes().stream().filter(stroke -> !stroke.guide()).filter(Stroke.Bend.class::isInstance).map(stroke -> ((Stroke.Bend) stroke).curve()).toList();
    }

    /** From the largest to the smallest. Two equal figures that cross, as in a hexagram, are two figures. */
    public static List<Figure> figures(ChalkDrawing drawing, Spot center) {
        List<Stroke.Line> lines = lines(drawing);
        List<Figure> figures = new ArrayList<>();
        for (Spot corner : corners(drawing)) {
            double radius = corner.distanceTo(center);
            if (radius < ChalkDrawing.MIN_SIZE) {
                continue;
            }
            for (Shape shape : Shape.ALL) {
                if (closes(lines, center, radius, center.angleTo(corner), shape.corners(), shape.step())) {
                    Figure figure = new Figure(shape.corners(), shape.step(), center, radius, first(center.angleTo(corner), shape.corners()));
                    if (figures.stream().noneMatch(other -> same(other, figure))) {
                        figures.add(figure);
                    }
                }
            }
        }
        figures.sort(Comparator.comparingDouble(Figure::radius).reversed()
                .thenComparingInt(Figure::corners).thenComparingInt(Figure::step).thenComparingDouble(Figure::first));
        return List.copyOf(figures);
    }

    /** The shapes that a new stroke closed, around the Anchor or around the middle of a circle. */
    public static List<Shape> closed(ChalkDrawing before, ChalkDrawing after) {
        List<Spot> middles = new ArrayList<>(List.of(Spot.CENTER));
        for (Stroke stroke : after.strokes()) {
            if (stroke instanceof Stroke.Circle circle && middles.stream().noneMatch(circle.center()::same)) {
                middles.add(circle.center());
            }
        }
        return middles.stream()
                .flatMap(middle -> figures(after, middle).stream()
                        .filter(figure -> figures(before, middle).stream().noneMatch(old -> same(old, figure))))
                .map(figure -> new Shape(figure.corners(), figure.step()))
                .distinct().toList();
    }

    /** The colour of a figure: the one that all of its sides have, or white when they are mixed. */
    static ChalkColor color(ChalkDrawing drawing, Figure figure) {
        return color(drawing, lines -> closes(lines, figure.center(), figure.radius(), figure.first(), figure.corners(), figure.step()));
    }

    static ChalkColor color(ChalkDrawing drawing, Stroke.Line line) {
        return color(drawing, lines -> lines.stream().anyMatch(other -> holds(other, line.from(), line.to())));
    }

    private static ChalkColor color(ChalkDrawing drawing, Predicate<List<Stroke.Line>> drawnBy) {
        return ChalkColor.DYED.stream()
                .filter(color -> drawnBy.test(lines(drawing.strokes().stream().filter(stroke -> stroke.color() == color).toList())))
                .findFirst().orElse(ChalkColor.WHITE);
    }

    /** The chalk lines, with the pieces of one line joined into it, whatever their colours. */
    static List<Stroke.Line> lines(ChalkDrawing drawing) {
        return lines(drawing.strokes());
    }

    private static List<Stroke.Line> lines(List<Stroke> strokes) {
        List<Stroke.Line> lines = new ArrayList<>();
        for (Stroke stroke : strokes) {
            if (!(stroke instanceof Stroke.Line line) || line.guide()) {
                continue;
            }
            Stroke.Line joined = line;
            for (boolean grew = true; grew; ) {
                grew = false;
                for (Stroke.Line other : List.copyOf(lines)) {
                    if (other.aligned(joined) && overlaps(other, joined)) {
                        joined = join(other, joined);
                        lines.remove(other);
                        grew = true;
                    }
                }
            }
            lines.add(joined);
        }
        return lines;
    }

    private static boolean overlaps(Stroke.Line line, Stroke.Line other) {
        return line.holds(line.share(other.from())) || line.holds(line.share(other.to())) || other.holds(other.share(line.from()));
    }

    private static Stroke.Line join(Stroke.Line line, Stroke.Line other) {
        List<Spot> ends = new ArrayList<>(List.of(line.from(), line.to(), other.from(), other.to()));
        ends.sort(Comparator.comparingDouble(line::share));
        return new Stroke.Line(ends.getFirst(), ends.getLast(), false);
    }

    /** Ends of lines, before joining: a corner may lie in the middle of a longer line. */
    private static List<Spot> corners(ChalkDrawing drawing) {
        List<Spot> corners = new ArrayList<>();
        for (Stroke stroke : drawing.strokes()) {
            if (stroke instanceof Stroke.Line line && !line.guide()) {
                for (Spot end : List.of(line.from(), line.to())) {
                    if (corners.stream().noneMatch(end::same)) {
                        corners.add(end);
                    }
                }
            }
        }
        return corners;
    }

    static List<Stroke.Line> sides(Figure figure) {
        List<Stroke.Line> sides = new ArrayList<>();
        for (int i = 0; i < figure.corners(); i++) {
            sides.add(new Stroke.Line(figure.corner(i), figure.corner(i + figure.step()), false));
        }
        return sides;
    }

    private static boolean closes(List<Stroke.Line> lines, Spot center, double radius, double start, int corners, int step) {
        for (int i = 0; i < corners; i++) {
            Spot from = center.at(radius, start + TURN * i / corners);
            Spot to = center.at(radius, start + TURN * (i + step) / corners);
            if (lines.stream().noneMatch(line -> holds(line, from, to))) {
                return false;
            }
        }
        return true;
    }

    private static boolean holds(Stroke.Line line, Spot from, Spot to) {
        return line.distanceTo(from) < Spot.SAME && line.distanceTo(to) < Spot.SAME;
    }

    private static double first(double angle, int corners) {
        double side = TURN / corners;
        double first = angle % side;
        return side - first < Spot.SAME ? 0.0D : first;
    }

    private static boolean same(Figure a, Figure b) {
        return a.corners == b.corners && a.step == b.step && Math.abs(a.radius - b.radius) < Spot.SAME
                && Math.abs(a.first - b.first) < Spot.SAME;
    }
}
