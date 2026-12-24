package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * A drawing without symbols says nothing to enact, but it is still a figure: one slice of a solid that stands on it. The
 * figure outside is its edge, and the next one inside is the edge of a hole.
 *
 * @param edge    the outlines of the same size that make the edge, as the two triangles of a hexagram do
 * @param hole    those of the hole, or none
 * @param crowded true when there is more inside the hole, which has no meaning
 * @param color   the chalk of the edge, which says what else can pay for it
 */
public record Slice(List<Outline> edge, List<Outline> hole, boolean crowded, ChalkColor color) {
    /**
     * @param shape {@code null} for a circle
     * @param first the corner closest after north, clockwise
     */
    public record Outline(Shape shape, double radius, double first) {
        /** How far a place is from the middle, when a corner of the outline is one away. */
        private double share(double x, double z) {
            double distance = Math.hypot(x, z) / radius;
            if (shape == null || distance == 0.0D) {
                return distance;
            }
            double side = Math.PI * 2.0D / shape.corners();
            double turn = Spot.CENTER.angleTo(new Spot(x, z)) - first;
            // Between a corner and the middle of the way to the next one, the outline is one straight line.
            double beside = Math.abs(turn - side * Math.round(turn / side));
            double normal = side * shape.step() / 2.0D;
            return distance * Math.cos(beside - normal) / Math.cos(normal);
        }
    }

    public Slice {
        edge = List.copyOf(edge);
        hole = List.copyOf(hole);
    }

    /** Empty for a drawing with symbols, and for one without a circle or a closed figure around the Anchor. */
    static Optional<Slice> of(ChalkDrawing drawing) {
        if (!drawing.marks().isEmpty()) {
            return Optional.empty();
        }
        List<DrawnFigures.Figure> figures = DrawnFigures.figures(drawing, Spot.CENTER);
        List<Stroke.Circle> circles = DrawnFigures.circles(drawing, Spot.CENTER).stream()
                // The circle that the corners of a figure lie on only helped to draw it.
                .filter(circle -> figures.stream().noneMatch(figure -> same(figure.radius(), circle.radius()))).toList();
        List<Double> sizes = new ArrayList<>();
        figures.forEach(figure -> addNew(sizes, figure.radius()));
        circles.forEach(circle -> addNew(sizes, circle.radius()));
        if (sizes.isEmpty()) {
            return Optional.empty();
        }
        sizes.sort(Comparator.reverseOrder());
        double outside = sizes.getFirst();
        ChalkColor color = figures.stream().filter(figure -> same(figure.radius(), outside)).findFirst()
                .map(figure -> DrawnFigures.color(drawing, figure))
                .orElseGet(() -> circles.getFirst().color());
        return Optional.of(new Slice(outlines(figures, circles, outside),
                sizes.size() < 2 ? List.of() : outlines(figures, circles, sizes.get(1)), sizes.size() > 2, color));
    }

    private static void addNew(List<Double> sizes, double size) {
        if (sizes.stream().noneMatch(other -> same(other, size))) {
            sizes.add(size);
        }
    }

    private static List<Outline> outlines(List<DrawnFigures.Figure> figures, List<Stroke.Circle> circles, double size) {
        List<Outline> outlines = new ArrayList<>();
        figures.stream().filter(figure -> same(figure.radius(), size))
                .forEach(figure -> outlines.add(new Outline(new Shape(figure.corners(), figure.step()), figure.radius(), figure.first())));
        circles.stream().filter(circle -> same(circle.radius(), size)).forEach(circle -> outlines.add(new Outline(null, circle.radius(), 0.0D)));
        return outlines;
    }

    private static boolean same(double radius, double other) {
        return Math.abs(radius - other) < Spot.SAME;
    }

    /** From the middle to the corners of the edge, in blocks. */
    public double radius() {
        return edge.getFirst().radius();
    }

    /** How many slices of this shape, each one unit larger than the last, it takes to reach a place. The unit is the drawn one. */
    public double reach(double x, double z) {
        return share(edge, x, z);
    }

    /** True for a place inside the hole, which there must be, when the slice is so many times as large as it was drawn. */
    public boolean hollow(double x, double z, double times) {
        return share(hole, x, z) < times - Spot.SAME;
    }

    private static double share(List<Outline> outlines, double x, double z) {
        return outlines.stream().mapToDouble(outline -> outline.share(x, z)).min().orElseThrow();
    }
}
