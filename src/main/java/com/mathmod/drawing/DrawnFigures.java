package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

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

    /** From the largest to the smallest. Two equal figures that cross, as in a hexagram, are two figures. */
    public static List<Figure> figures(ChalkDrawing drawing, Spot center) {
        List<Stroke.Line> lines = lines(drawing);
        List<Figure> figures = new ArrayList<>();
        for (Spot corner : corners(drawing)) {
            double radius = corner.distanceTo(center);
            if (radius < ChalkDrawing.MIN_SIZE) {
                continue;
            }
            for (int corners : CORNERS) {
                for (int step = 1; step * 2 < corners; step++) {
                    // A step that divides the corners closes early: that star is made of smaller figures.
                    if (gcd(corners, step) == 1 && closes(lines, center, radius, center.angleTo(corner), corners, step)) {
                        Figure figure = new Figure(corners, step, center, radius, first(center.angleTo(corner), corners));
                        if (figures.stream().noneMatch(other -> same(other, figure))) {
                            figures.add(figure);
                        }
                    }
                }
            }
        }
        figures.sort(Comparator.comparingDouble(Figure::radius).reversed()
                .thenComparingInt(Figure::corners).thenComparingInt(Figure::step).thenComparingDouble(Figure::first));
        return List.copyOf(figures);
    }

    /** The chalk lines, with the pieces of one line joined into it. */
    static List<Stroke.Line> lines(ChalkDrawing drawing) {
        List<Stroke.Line> lines = new ArrayList<>();
        for (Stroke stroke : drawing.strokes()) {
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

    private static boolean closes(List<Stroke.Line> lines, Spot center, double radius, double start, int corners, int step) {
        for (int i = 0; i < corners; i++) {
            Spot from = center.at(radius, start + TURN * i / corners);
            Spot to = center.at(radius, start + TURN * (i + step) / corners);
            if (lines.stream().noneMatch(line -> line.distanceTo(from) < Spot.SAME && line.distanceTo(to) < Spot.SAME)) {
                return false;
            }
        }
        return true;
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

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}
