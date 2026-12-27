package com.mathmod.great;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.tables.Ranges;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/**
 * A figure so large that a whole drawing stands on each of its corners. The Anchor in the middle keeps it, and every corner
 * is the place of another Anchor. A side is a golden guide until chalk traces it.
 *
 * @param first  the corner that the compass was opened to, in whole blocks from the middle. The others follow clockwise
 * @param traced the sides in chalk. Each goes from the corner of its number to the one {@code step} places ahead
 */
public record GreatFigure(Shape shape, Cell first, Set<Integer> traced) {
    /** Blocks from the middle to a corner. */
    public static final int MIN_RADIUS = 12;
    public static final int MAX_RADIUS = 24;

    public GreatFigure {
        int corners = shape.corners();
        TreeSet<Integer> sides = new TreeSet<>(traced);
        sides.removeIf(side -> side < 0 || side >= corners);
        traced = Collections.unmodifiableSet(sides);
    }

    /** A new one, which is only a guide. */
    public GreatFigure(Shape shape, Cell first) {
        this(shape, first, Set.of());
    }

    /** True when a corner may be here. */
    public static boolean fits(Cell corner) {
        double radius = spot(corner).distanceTo(Spot.CENTER);
        return radius >= MIN_RADIUS && radius <= MAX_RADIUS;
    }

    /** True when somebody may draw one with this corner now. One that stands already only has to {@link #fits}. */
    public static boolean drawable(Cell corner) {
        double radius = spot(corner).distanceTo(Spot.CENTER);
        return radius >= Ranges.FIGURE_LEAST.count() && radius <= Ranges.FIGURE_MOST.count();
    }

    private static Spot spot(Cell cell) {
        return new Spot(cell.x(), cell.z());
    }

    public double radius() {
        return spot(first).distanceTo(Spot.CENTER);
    }

    public int corners() {
        return shape.corners();
    }

    /** The exact corner. Only squares have all of them in the middle of a block. */
    public Spot corner(int index) {
        return Spot.CENTER.at(radius(), Spot.CENTER.angleTo(spot(first)) + Math.PI * 2.0D * Math.floorMod(index, corners()) / corners());
    }

    /** The block of the Anchor of a corner: the nearest one, never as far as a whole block. */
    public Cell place(int index) {
        Spot corner = corner(index);
        return new Cell((int) Math.round(corner.x()), (int) Math.round(corner.z()));
    }

    public OptionalInt cornerAt(Cell cell) {
        return find(index -> place(index).equals(cell));
    }

    public Stroke.Line side(int index) {
        return new Stroke.Line(corner(index), corner(index + shape.step()), false);
    }

    /** The side between two corners, in either direction. */
    public OptionalInt sideBetween(int one, int other) {
        return find(side -> Math.floorMod(side + shape.step(), corners()) == other && side == one
                || Math.floorMod(side + shape.step(), corners()) == one && side == other);
    }

    /** The side under a pointer. Where two cross, the one that is still a guide goes first. */
    public OptionalInt sideAt(Spot pointer, double tolerance) {
        OptionalInt guide = find(side -> !traced.contains(side) && side(side).distanceTo(pointer) <= tolerance);
        return guide.isPresent() ? guide : find(side -> side(side).distanceTo(pointer) <= tolerance);
    }

    private OptionalInt find(IntPredicate wanted) {
        return IntStream.range(0, corners()).filter(wanted).findFirst();
    }

    /** The floor under a side, without the blocks of its two Anchors. */
    public Set<Cell> floor(int index) {
        Set<Cell> cells = DrawnPixels.cells(side(index));
        cells.remove(place(index));
        cells.remove(place(index + shape.step()));
        return cells;
    }

    /**
     * The sides that are in chalk, or the others, as strokes around the middle.
     *
     * @param rooms blocks around each corner that the sides leave free for what is drawn there
     */
    public ChalkDrawing sides(boolean inChalk, List<Double> rooms) {
        return new ChalkDrawing(IntStream.range(0, corners()).filter(side -> traced.contains(side) == inChalk)
                .mapToObj(side -> between(side, rooms.get(side), rooms.get(Math.floorMod(side + shape.step(), corners())))).<Stroke>flatMap(Optional::stream).toList(), List.of());
    }

    /** Empty when the two drawings leave nothing of the side. */
    private Optional<Stroke.Line> between(int index, double start, double end) {
        Stroke.Line side = side(index);
        double length = side.from().distanceTo(side.to());
        return start + end >= length ? Optional.empty()
                : Optional.of(new Stroke.Line(side.from().toward(side.to(), start / length), side.to().toward(side.from(), end / length), false));
    }

    public boolean closed() {
        return traced.size() == corners();
    }

    public GreatFigure with(int side) {
        Set<Integer> next = new TreeSet<>(traced);
        next.add(side);
        return new GreatFigure(shape, first, next);
    }

    public GreatFigure without(int side) {
        Set<Integer> next = new TreeSet<>(traced);
        next.remove(side);
        return new GreatFigure(shape, first, next);
    }
}
