package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * What was drawn around one Anchor with ruler, compass and set square. The Anchor gives the middle, the four directions
 * and the block as the unit. Every other spot has to be found where two strokes cross, as in a real construction, so
 * only figures that ruler and compass can make are ever exact. Symbols stand on some of those spots.
 */
public record ChalkDrawing(List<Stroke> strokes, List<Mark> marks) {
    public static final ChalkDrawing EMPTY = new ChalkDrawing(List.of(), List.of());
    /** Farthest chalk from the Anchor along each axis, in blocks. */
    public static final double REACH = 8.5D;
    /** The units marked on the four directions. */
    public static final int UNITS = 8;
    public static final int MAX_STROKES = 48;
    public static final int MAX_MARKS = 32;
    /** Shortest line and smallest circle, in blocks. */
    public static final double MIN_SIZE = 0.25D;
    /** Nearest two symbols can be, in blocks. A symbol is one block wide. */
    public static final double MARK_GAP = 1.0D;
    /** The directions of the Anchor. They count as guides that are always there. */
    public static final List<Stroke> DIRECTIONS = List.of(
            new Stroke.Line(new Spot(-1.0D, 0.0D), new Spot(1.0D, 0.0D), true),
            new Stroke.Line(new Spot(0.0D, -1.0D), new Spot(0.0D, 1.0D), true));

    public enum Problem { TOO_SMALL, TOO_FAR, TOO_MANY, ALREADY_THERE, TOO_CLOSE }

    /** @param problem why the chalk was not used, or {@code null} */
    public record Drawn(ChalkDrawing drawing, Problem problem) {
    }

    public ChalkDrawing {
        strokes = List.copyOf(strokes);
        marks = List.copyOf(marks);
    }

    public boolean isEmpty() {
        return strokes.isEmpty() && marks.isEmpty();
    }

    /** True when there is more than guides. */
    public boolean hasChalk() {
        return !marks.isEmpty() || strokes.stream().anyMatch(stroke -> !stroke.guide());
    }

    /** A ruler laid on two spots. */
    public Drawn line(Spot from, Spot to, boolean guide) {
        if (from.distanceTo(to) < MIN_SIZE) {
            return new Drawn(this, Problem.TOO_SMALL);
        }
        Stroke.Line line = new Stroke.Line(from, to, guide);
        boolean there = guide
                ? withDirections().stream().anyMatch(stroke -> stroke instanceof Stroke.Line other && other.guide() && other.aligned(line))
                : strokes.stream().anyMatch(stroke -> stroke instanceof Stroke.Line other && !other.guide() && other.aligned(line)
                        && other.holds(other.share(from)) && other.holds(other.share(to)));
        return add(line, there, from.within(REACH) && (guide || to.within(REACH)));
    }

    /** A compass open from the centre to a spot. */
    public Drawn circle(Spot center, Spot through, boolean guide) {
        double radius = center.distanceTo(through);
        if (radius < MIN_SIZE) {
            return new Drawn(this, Problem.TOO_SMALL);
        }
        boolean there = strokes.stream().anyMatch(stroke -> stroke instanceof Stroke.Circle other && other.guide() == guide
                && other.center().same(center) && Math.abs(other.radius() - radius) < Spot.SAME);
        boolean fits = guide || new Spot(Math.abs(center.x()) + radius, Math.abs(center.z()) + radius).within(REACH);
        return add(new Stroke.Circle(center, radius, guide), there, fits);
    }

    /** Every side of a figure at once, from its middle and one corner. Sides that are already there stay as they are. */
    public Drawn figure(Shape shape, Spot center, Spot corner, boolean guide) {
        double radius = center.distanceTo(corner);
        if (radius < MIN_SIZE) {
            return new Drawn(this, Problem.TOO_SMALL);
        }
        ChalkDrawing drawing = this;
        for (int side = 0; side < shape.corners(); side++) {
            double from = center.angleTo(corner) + Math.PI * 2.0D * side / shape.corners();
            double to = from + Math.PI * 2.0D * shape.step() / shape.corners();
            Drawn drawn = drawing.line(center.at(radius, from), center.at(radius, to), guide);
            if (drawn.problem() != null && drawn.problem() != Problem.ALREADY_THERE) {
                return new Drawn(this, drawn.problem());
            }
            drawing = drawn.drawing();
        }
        return drawing == this ? new Drawn(this, Problem.ALREADY_THERE) : new Drawn(drawing, null);
    }

    /** What another drawing has after everything of this one. */
    public List<Stroke> added(ChalkDrawing after) {
        return after.strokes.subList(strokes.size(), after.strokes.size());
    }

    /** A set square laid on a line: the guide through a spot at a right angle to that line. */
    public Drawn perpendicular(Stroke.Line line, Spot through) {
        double dx = (line.to().x() - line.from().x()) / line.length();
        double dz = (line.to().z() - line.from().z()) / line.length();
        return line(through, new Spot(through.x() - dz, through.z() + dx), true);
    }

    private Drawn add(Stroke stroke, boolean there, boolean fits) {
        if (there || !fits || strokes.size() >= MAX_STROKES) {
            return new Drawn(this, there ? Problem.ALREADY_THERE : !fits ? Problem.TOO_FAR : Problem.TOO_MANY);
        }
        List<Stroke> next = new ArrayList<>(strokes);
        next.add(stroke);
        return new Drawn(new ChalkDrawing(next, marks), null);
    }

    /** A symbol on a spot, in the place of the one that stands there. */
    public Drawn mark(Mark mark) {
        List<Mark> next = new ArrayList<>(marks);
        next.removeIf(other -> other.spot().same(mark.spot()));
        Problem problem = marks.contains(mark) ? Problem.ALREADY_THERE
                : !mark.spot().within(REACH) ? Problem.TOO_FAR
                : next.size() >= MAX_MARKS ? Problem.TOO_MANY
                : next.stream().anyMatch(other -> other.spot().distanceTo(mark.spot()) < MARK_GAP - Spot.SAME) ? Problem.TOO_CLOSE : null;
        next.add(mark);
        return problem == null ? new Drawn(new ChalkDrawing(strokes, next), null) : new Drawn(this, problem);
    }

    public ChalkDrawing without(Stroke stroke) {
        return new ChalkDrawing(strokes.stream().filter(other -> other != stroke).toList(), marks);
    }

    public ChalkDrawing without(Mark mark) {
        return new ChalkDrawing(strokes, marks.stream().filter(other -> other != mark).toList());
    }

    /** A drawing that is not known to follow the rules, as one read from a file: what does not fit is left out. */
    public static ChalkDrawing checked(List<Stroke> strokes, List<Mark> marks) {
        ChalkDrawing drawing = EMPTY;
        for (Stroke stroke : strokes) {
            drawing = switch (stroke) {
                case Stroke.Line line -> drawing.line(line.from(), line.to(), line.guide()).drawing();
                case Stroke.Circle circle -> drawing.circle(circle.center(), circle.center().at(circle.radius(), 0.0D), circle.guide()).drawing();
            };
        }
        for (Mark mark : marks) {
            drawing = drawing.mark(mark).drawing();
        }
        return drawing;
    }

    public ChalkDrawing withoutGuides() {
        return new ChalkDrawing(strokes.stream().filter(stroke -> !stroke.guide()).toList(), marks);
    }

    /** The symbol under the pointer. */
    public Optional<Mark> markAt(Spot pointer, double tolerance) {
        return marks.stream()
                .filter(mark -> mark.spot().distanceTo(pointer) <= tolerance)
                .min(Comparator.comparingDouble(mark -> mark.spot().distanceTo(pointer)));
    }

    /** The stroke under the pointer. Chalk goes before a guide. */
    public Optional<Stroke> strokeAt(Spot pointer, double tolerance) {
        return strokes.stream()
                .filter(stroke -> stroke.distanceTo(pointer) <= tolerance)
                .min(Comparator.comparing(Stroke::guide).thenComparingDouble(stroke -> stroke.distanceTo(pointer)));
    }

    /** The straight stroke under the pointer, the directions of the Anchor included. */
    public Optional<Stroke.Line> lineAt(Spot pointer, double tolerance) {
        return withDirections().stream()
                .filter(Stroke.Line.class::isInstance)
                .map(Stroke.Line.class::cast)
                .filter(line -> line.distanceTo(pointer) <= tolerance)
                .min(Comparator.comparingDouble(line -> line.distanceTo(pointer)));
    }

    /** Every spot an instrument may be laid on. */
    public List<Spot> spots() {
        List<Spot> spots = new ArrayList<>();
        spots.add(Spot.CENTER);
        for (int unit = 1; unit <= UNITS; unit++) {
            spots.addAll(List.of(new Spot(0.0D, -unit), new Spot(unit, 0.0D), new Spot(0.0D, unit), new Spot(-unit, 0.0D)));
        }
        List<Stroke> all = withDirections();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) instanceof Stroke.Line line && !line.guide()) {
                addNew(spots, line.from());
                addNew(spots, line.to());
            }
            for (int j = 0; j < i; j++) {
                Stroke.crossings(all.get(i), all.get(j)).forEach(spot -> addNew(spots, spot));
            }
        }
        return List.copyOf(spots);
    }

    /** The spots that can hold a symbol: those on a chalk stroke, the centres of circles, and the middle of the drawing. */
    public List<Spot> markSpots() {
        if (!hasChalk()) {
            return List.of();
        }
        List<Spot> spots = new ArrayList<>(spots().stream()
                .filter(spot -> spot.same(Spot.CENTER) || strokes.stream().anyMatch(stroke ->
                        !stroke.guide() && stroke.distanceTo(spot) < Spot.SAME
                                || stroke instanceof Stroke.Circle circle && circle.center().same(spot)))
                .toList());
        // What was there first may be gone by now.
        marks.forEach(mark -> addNew(spots, mark.spot()));
        return List.copyOf(spots);
    }

    private static void addNew(List<Spot> spots, Spot spot) {
        if (spot.within(REACH) && spots.stream().noneMatch(spot::same)) {
            spots.add(spot);
        }
    }

    public static Optional<Spot> nearest(List<Spot> spots, Spot pointer, double tolerance) {
        return spots.stream()
                .filter(spot -> spot.distanceTo(pointer) <= tolerance)
                .min(Comparator.comparingDouble(spot -> spot.distanceTo(pointer)));
    }

    private List<Stroke> withDirections() {
        List<Stroke> all = new ArrayList<>(DIRECTIONS);
        all.addAll(strokes);
        return all;
    }
}
