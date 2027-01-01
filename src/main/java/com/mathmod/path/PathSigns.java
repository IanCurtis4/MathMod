package com.mathmod.path;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.CurveTrace;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.figure.ChalkFigure;
import com.mathmod.figure.ChalkFigure.Cell;
import com.mathmod.figure.Freehand;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The symbols on a line of blocks that goes out of a circle. <em>Here</em> says that the circle also acts in other places of that
 * line, and the symbol of a limit that it does so in all of them. Everything else around the Anchor is read as if they were not
 * there, so no other drawing changes its words. A symbol of somebody on such a line says that only they go on from there.
 *
 * @param here    the block with the first of them
 * @param refined the block with the second, or {@code null}. A magic acts at each node then
 * @param first   the blocks of the line beside the circle
 * @param gates   the blocks with a symbol of somebody
 * @param circle  the blocks that are the circle itself, when a hand drew it
 * @param radius  of the outer circle, or 0 without one
 */
public record PathSigns(Cell here, Cell refined, Set<Cell> first, Map<Cell, Sign> gates, Set<Cell> circle, double radius) {
    /** How far from the circle the line may start, in blocks. A block is as wide as a circle by hand is uneven. */
    private static final double GAP = 1.5D;
    private static final double INSIDE = 0.5D;
    /** How far a block of a round line is past its mean. */
    private static final double STEP = 0.6D;

    /** Why the line leads nowhere. */
    public enum Problem { NO_CIRCLE, APART }

    /**
     * @param drawing the drawing without the symbols of the path
     * @param drawn   the blocks around the Anchor without those of the path
     */
    public record Found(PathSigns signs, ChalkDrawing drawing, Set<Cell> drawn) {
    }

    public Optional<Problem> problem() {
        return radius == 0.0D ? Optional.of(Problem.NO_CIRCLE) : first.isEmpty() ? Optional.of(Problem.APART) : Optional.empty();
    }

    /** True for a line that goes somewhere, and is no row of places. */
    public boolean hasWay() {
        return refined != null && problem().isEmpty();
    }

    /** True when the line goes toward the circle: the second symbol is nearer to it than the first. */
    public boolean turned() {
        return refined != null && refined.distanceTo(0.0D, 0.0D) < here.distanceTo(0.0D, 0.0D);
    }

    private static boolean isOfPath(Mark mark) {
        return mark.sign() == Sign.HERE || mark.sign() == Sign.REFINE || isGate(mark.sign());
    }

    private static boolean isGate(Sign sign) {
        return sign == Sign.FOES || sign == Sign.CREATURES || sign == Sign.SELF;
    }

    /** How well a gate fits somebody who may go through it, the best first. Every foe is a creature too. */
    public static int rank(Collection<Sign> gates) {
        return gates.contains(Sign.FOES) || gates.contains(Sign.SELF) ? 0 : gates.contains(Sign.CREATURES) ? 1 : 2;
    }

    /** @param drawn the lines of blocks around the Anchor. @param signed those with a symbol, whichever Anchor it speaks to */
    public static Optional<Found> in(ChalkDrawing drawing, Set<Cell> drawn, Set<Cell> signed) {
        List<Mark> marks = drawing.marks().stream().filter(mark -> Freehand.onBlock(drawing, mark) && signed.contains(Freehand.cell(mark.spot()))).toList();
        if (marks.stream().noneMatch(mark -> mark.sign() == Sign.HERE)) {
            return Optional.empty();
        }
        return ChalkFigure.groups(drawn).stream().sorted(Comparator.comparingDouble(PathSigns::nearest))
                .flatMap(group -> in(drawing, drawn, marks.stream().filter(mark -> group.contains(Freehand.cell(mark.spot()))).toList(), group).stream()).findFirst();
    }

    private static Optional<Found> in(ChalkDrawing drawing, Set<Cell> drawn, List<Mark> own, Set<Cell> group) {
        double exact = drawing.strokes().stream().filter(stroke -> !stroke.guide()).filter(Stroke.Circle.class::isInstance).map(Stroke.Circle.class::cast)
                .filter(circle -> circle.center().same(Spot.CENTER)).mapToDouble(Stroke.Circle::radius).max().orElse(0.0D);
        // The line may also start at a curve that says how far, and then the edge is another one in each direction.
        CurveTrace curve = DrawnFigures.curves(drawing).stream().map(Curve::trace).filter(CurveTrace::reaches).max(Comparator.comparingDouble(CurveTrace::farthest))
                .filter(trace -> trace.farthest() > exact).orElse(null);
        // A circle by hand touches its line, and both are one group of blocks.
        Set<Cell> ring = exact > 0.0D || curve != null ? Set.of() : ring(group);
        Set<Cell> line = new HashSet<>(group);
        line.removeAll(ring);
        List<Mark> signs = own.stream().filter(mark -> line.contains(Freehand.cell(mark.spot()))).toList();
        if (signs.isEmpty() || !signs.stream().allMatch(PathSigns::isOfPath) || signs.stream().filter(mark -> mark.sign() == Sign.HERE).count() != 1
                || signs.stream().filter(mark -> mark.sign() == Sign.REFINE).count() > 1
                // A figure by hand may ask who is here. No figure asks that and has a limit.
                || signs.stream().anyMatch(mark -> isGate(mark.sign())) && signs.stream().noneMatch(mark -> mark.sign() == Sign.REFINE)) {
            return Optional.empty();
        }
        double radius = curve != null ? curve.farthest() : exact > 0.0D ? exact : radius(ring.isEmpty() ? drawn : ring, group, ring.isEmpty());
        Set<Cell> first = new HashSet<>();
        for (Cell cell : line) {
            double away = cell.distanceTo(0.0D, 0.0D);
            double edge = curve == null || away < Spot.SAME ? radius : curve.reach(Spot.CENTER.angleTo(new Spot(cell.x(), cell.z())));
            if (radius > 0.0D && away > edge - INSIDE && away <= edge + GAP) {
                first.add(cell);
            }
        }
        // Only the ones that nothing nearer to the circle leads to, so that the force is not counted from two places of one line.
        Set<Cell> nearest = new HashSet<>(first);
        nearest.removeIf(cell -> first.stream().anyMatch(other -> other.distanceTo(0.0D, 0.0D) < cell.distanceTo(0.0D, 0.0D) - 1.0E-6D && Math.abs(other.x() - cell.x()) <= 1 && Math.abs(other.z() - cell.z()) <= 1));
        Set<Cell> rest = new HashSet<>(drawn);
        rest.removeAll(line);
        ChalkDrawing without = new ChalkDrawing(drawing.strokes(), drawing.marks().stream().filter(mark -> !signs.contains(mark)).toList());
        return Optional.of(new Found(new PathSigns(cell(signs, Sign.HERE), cell(signs, Sign.REFINE), nearest,
                signs.stream().filter(mark -> isGate(mark.sign())).collect(Collectors.toMap(mark -> Freehand.cell(mark.spot()), Mark::sign, (one, other) -> one)), ring, radius), without, rest));
    }

    private static Cell cell(List<Mark> signs, Sign sign) {
        return signs.stream().filter(mark -> mark.sign() == sign).findFirst().map(mark -> Freehand.cell(mark.spot())).orElse(null);
    }

    private static double nearest(Set<Cell> group) {
        return group.stream().mapToDouble(cell -> cell.distanceTo(0.0D, 0.0D)).min().orElseThrow();
    }

    /** The blocks of a closed line that somebody meets who walks out from the Anchor. Empty when nothing is closed. */
    private static Set<Cell> ring(Set<Cell> group) {
        Set<Cell> seen = new HashSet<>();
        Set<Cell> met = new HashSet<>();
        Deque<Cell> open = new ArrayDeque<>(List.of(new Cell(0, 0)));
        while (!open.isEmpty()) {
            Cell cell = open.poll();
            if (Math.max(Math.abs(cell.x()), Math.abs(cell.z())) > Freehand.REACH) {
                return Set.of();
            }
            if (group.contains(cell)) {
                met.add(cell);
            } else if (seen.add(cell)) {
                open.addAll(List.of(new Cell(cell.x() + 1, cell.z()), new Cell(cell.x() - 1, cell.z()), new Cell(cell.x(), cell.z() + 1), new Cell(cell.x(), cell.z() - 1)));
            }
        }
        // The outer half of a step in it is not seen from inside.
        double radius = met.stream().mapToDouble(cell -> cell.distanceTo(0.0D, 0.0D)).average().orElse(0.0D);
        group.stream().filter(cell -> !met.isEmpty() && cell.distanceTo(0.0D, 0.0D) <= radius + STEP).forEach(met::add);
        return met;
    }

    /** @param elsewhere true to look for a closed line among all the other groups */
    private static double radius(Set<Cell> cells, Set<Cell> line, boolean elsewhere) {
        if (!elsewhere) {
            return cells.stream().mapToDouble(cell -> cell.distanceTo(0.0D, 0.0D)).average().orElse(0.0D);
        }
        return ChalkFigure.groups(cells).stream().filter(group -> !group.equals(line)).map(PathSigns::ring).filter(ring -> !ring.isEmpty())
                .mapToDouble(ring -> ring.stream().mapToDouble(cell -> cell.distanceTo(0.0D, 0.0D)).average().orElse(0.0D)).max().orElse(0.0D);
    }
}
