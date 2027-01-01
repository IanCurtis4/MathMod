package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * What was drawn around one Anchor with ruler, compass, set square and string. The Anchor gives the middle, the four directions
 * and the block as the unit. Every other spot has to be found where two strokes cross, as in a real construction, so
 * only what those instruments can make is ever exact. Symbols stand on some of those spots.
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

    /** True when some of its lines are waxed. That much is enough to close the whole of it to what is around. */
    public boolean waxed() {
        return strokes.stream().anyMatch(Stroke::waxed);
    }

    /** Blocks from the Anchor to the farthest chalk, along either axis. */
    public double extent() {
        double extent = 0.0D;
        for (Stroke stroke : strokes) {
            extent = stroke.guide() ? extent : switch (stroke) {
                case Stroke.Line line -> Math.max(extent, Math.max(extent(line.from()), extent(line.to())));
                case Stroke.Circle circle -> Math.max(extent, extent(circle.center()) + circle.radius());
                case Stroke.Bend bend -> Math.max(extent, bend.curve().trace().extent());
            };
        }
        for (Mark mark : marks) {
            extent = Math.max(extent, extent(mark.spot()));
        }
        return extent;
    }

    private static double extent(Spot spot) {
        return Math.max(Math.abs(spot.x()), Math.abs(spot.z()));
    }

    /** A ruler laid on two spots, with white chalk. */
    public Drawn line(Spot from, Spot to, boolean guide) {
        return line(from, to, guide, ChalkColor.WHITE);
    }

    /** Over chalk of another colour, the new one takes its place. */
    public Drawn line(Spot from, Spot to, boolean guide, ChalkColor color) {
        return line(from, to, guide, color, false);
    }

    public Drawn line(Spot from, Spot to, boolean guide, ChalkColor color, boolean waxed) {
        if (from.distanceTo(to) < MIN_SIZE) {
            return new Drawn(this, Problem.TOO_SMALL);
        }
        return add(new Stroke.Line(from, to, guide, guide ? ChalkColor.WHITE : color, waxed && !guide), from.within(REACH) && (guide || to.within(REACH)));
    }

    /** A compass open from the centre to a spot, with white chalk. */
    public Drawn circle(Spot center, Spot through, boolean guide) {
        return circle(center, through, guide, ChalkColor.WHITE);
    }

    public Drawn circle(Spot center, Spot through, boolean guide, ChalkColor color) {
        return circle(center, through, guide, color, false);
    }

    public Drawn circle(Spot center, Spot through, boolean guide, ChalkColor color, boolean waxed) {
        double radius = center.distanceTo(through);
        if (radius < MIN_SIZE) {
            return new Drawn(this, Problem.TOO_SMALL);
        }
        return add(new Stroke.Circle(center, radius, guide, guide ? ChalkColor.WHITE : color, waxed && !guide),
                guide || new Spot(Math.abs(center.x()) + radius, Math.abs(center.z()) + radius).within(REACH));
    }

    /** Any stroke, as the instrument for it would draw it. */
    public Drawn stroke(Stroke stroke) {
        return switch (stroke) {
            case Stroke.Line line -> line(line.from(), line.to(), line.guide(), line.color(), line.waxed());
            case Stroke.Circle circle -> circle(circle.center(), circle.center().at(circle.radius(), 0.0D), circle.guide(), circle.color(), circle.waxed());
            case Stroke.Bend bend -> curve(bend.curve(), bend.guide(), bend.color(), bend.waxed());
        };
    }

    /** What a string draws. It is too small when the string is hardly longer than the way between its nails. */
    public Drawn curve(Curve curve, boolean guide, ChalkColor color, boolean waxed) {
        if (!curve.drawable()) {
            return new Drawn(this, Problem.TOO_SMALL);
        }
        return add(new Stroke.Bend(curve, guide, guide ? ChalkColor.WHITE : color, waxed && !guide), curve.trace().extent() <= REACH + Spot.SAME);
    }

    /** Every side of a figure at once, from its middle and one corner. Sides that are already there stay as they are. */
    public Drawn figure(Shape shape, Spot center, Spot corner, boolean guide, ChalkColor color) {
        return figure(shape, center, corner, guide, color, false);
    }

    public Drawn figure(Shape shape, Spot center, Spot corner, boolean guide, ChalkColor color, boolean waxed) {
        double radius = center.distanceTo(corner);
        if (radius < MIN_SIZE) {
            return new Drawn(this, Problem.TOO_SMALL);
        }
        ChalkDrawing drawing = this;
        for (int side = 0; side < shape.corners(); side++) {
            double from = center.angleTo(corner) + Math.PI * 2.0D * side / shape.corners();
            double to = from + Math.PI * 2.0D * shape.step() / shape.corners();
            Drawn drawn = drawing.line(center.at(radius, from), center.at(radius, to), guide, color, waxed);
            if (drawn.problem() != null && drawn.problem() != Problem.ALREADY_THERE) {
                return new Drawn(this, drawn.problem());
            }
            drawing = drawn.drawing();
        }
        return drawing == this ? new Drawn(this, Problem.ALREADY_THERE) : new Drawn(drawing, null);
    }

    /** The strokes of another drawing that this one does not have, not even as a part of a longer one. */
    public List<Stroke> added(ChalkDrawing after) {
        return after.strokes.stream().filter(stroke -> strokes.stream().noneMatch(other -> other.covers(stroke))).toList();
    }

    /** A set square laid on a line: the guide through a spot at a right angle to that line. */
    public Drawn perpendicular(Stroke.Line line, Spot through) {
        double dx = (line.to().x() - line.from().x()) / line.length();
        double dz = (line.to().z() - line.from().z()) / line.length();
        return line(through, new Spot(through.x() - dz, through.z() + dx), true);
    }

    private Drawn add(Stroke stroke, boolean fits) {
        if (withDirections().stream().anyMatch(other -> other.covers(stroke))) {
            return new Drawn(this, Problem.ALREADY_THERE);
        }
        List<Stroke> next = new ArrayList<>();
        strokes.forEach(other -> next.addAll(under(other, stroke)));
        next.add(stroke);
        return !fits ? new Drawn(this, Problem.TOO_FAR)
                : next.size() > MAX_STROKES ? new Drawn(this, Problem.TOO_MANY) : new Drawn(new ChalkDrawing(next, marks), null);
    }

    /** What is left of a stroke under a new one. Only other chalk takes its place: of another colour, or with wax. */
    private static List<? extends Stroke> under(Stroke old, Stroke stroke) {
        if (old.guide() || stroke.guide() || old.color() == stroke.color() && old.waxed() == stroke.waxed()) {
            return List.of(old);
        }
        return switch (old) {
            case Stroke.Line line -> stroke instanceof Stroke.Line other ? line.without(other) : List.of(old);
            case Stroke.Circle circle -> stroke instanceof Stroke.Circle other && circle.same(other) ? List.of() : List.of(old);
            case Stroke.Bend bend -> stroke instanceof Stroke.Bend other && bend.curve().same(other.curve()) ? List.of() : List.of(old);
        };
    }

    /** A symbol on a spot, in the place of the one that stands there. */
    public Drawn mark(Mark mark) {
        return put(unmeasured(mark));
    }

    /** Without what the shape says. That is measured where it is drawn, and nobody chooses it. */
    public ChalkDrawing unmeasured() {
        return marks.stream().noneMatch(mark -> mark.sign().ofShape() && mark.dots() > 0) ? this : new ChalkDrawing(strokes, marks.stream().map(ChalkDrawing::unmeasured).toList());
    }

    private static Mark unmeasured(Mark mark) {
        return mark.sign().ofShape() ? new Mark(mark.spot(), mark.sign(), 0) : mark;
    }

    private Drawn put(Mark mark) {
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
            drawing = drawing.stroke(stroke).drawing();
        }
        for (Mark mark : marks) {
            drawing = drawing.put(mark).drawing();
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
            if (all.get(i) instanceof Stroke.Bend bend && !bend.curve().closed()) {
                addNew(spots, bend.curve().at(0.0D));
                addNew(spots, bend.curve().at(1.0D));
            }
            for (int j = 0; j < i; j++) {
                Stroke.crossings(all.get(i), all.get(j)).forEach(spot -> addNew(spots, spot));
            }
        }
        return List.copyOf(spots);
    }

    /**
     * The spots that can hold a symbol: those on a chalk stroke, the centres of circles, and the middle of the drawing. In a
     * judgement the place between the circles is what a symbol says, so there every spot can hold one.
     */
    public List<Spot> markSpots() {
        if (!hasChalk()) {
            return List.of();
        }
        boolean anywhere = Judgement.drawn(this);
        List<Spot> spots = new ArrayList<>(spots().stream()
                .filter(spot -> anywhere || spot.same(Spot.CENTER) || strokes.stream().anyMatch(stroke ->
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
