package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A straight line with one symbol on both of its ends, which reads the place there. It stands beside what the rest of the drawing
 * says and is no part of it, so nothing that copies a magic takes it along.
 */
public record FallLine(Sign sign, Spot from, Spot to) {
    /** How near a line has to come to the chalk that it touches, in blocks. */
    private static final double TOUCHES = 0.1D;

    /** What keeps a line from working. */
    public enum Problem {
        /** It reads something that does not go from high to low. */
        FALL_SIGN,
        /** There is more than one. */
        TWO_FALLS,
        /** It touches no circle and no figure around the Anchor. */
        FALL_AWAY
    }

    /** @param rest the drawing without its lines */
    public record Found(List<FallLine> lines, ChalkDrawing rest) {
        /** The one line, when nothing is wrong with it. */
        public Optional<FallLine> line() {
            return lines.isEmpty() || problem().isPresent() ? Optional.empty() : Optional.of(lines.getFirst());
        }

        Optional<Problem> problem() {
            return lines.isEmpty() ? Optional.empty()
                    : lines.stream().anyMatch(line -> !line.falls()) ? Optional.of(Problem.FALL_SIGN)
                    : lines.size() > 1 ? Optional.of(Problem.TWO_FALLS)
                    : !lines.getFirst().touches(rest) ? Optional.of(Problem.FALL_AWAY) : Optional.empty();
        }

        /** Where to look for what is wrong. */
        Spot spot() {
            return lines.stream().filter(line -> !line.falls()).findFirst().orElse(lines.getLast()).from();
        }
    }

    public static Found in(ChalkDrawing drawing) {
        List<FallLine> found = new ArrayList<>();
        if (drawing.marks().stream().noneMatch(mark -> mark.sign().ofPlace())) {
            return new Found(found, drawing);
        }
        List<Stroke> strokes = new ArrayList<>(drawing.strokes());
        List<Mark> marks = new ArrayList<>(drawing.marks());
        List<Stroke.Line> lines = DrawnFigures.lines(drawing);
        for (Stroke.Line line : lines) {
            Mark from = drawing.markAt(line.from(), Spot.SAME).orElse(null);
            Mark to = drawing.markAt(line.to(), Spot.SAME).orElse(null);
            // The side of a figure shares its ends with the next sides.
            if (from == null || to == null || from.sign() != to.sign() || !from.sign().ofPlace()
                    || lines.stream().anyMatch(other -> other != line && (ends(other, line.from()) || ends(other, line.to())))) {
                continue;
            }
            found.add(new FallLine(from.sign(), line.from(), line.to()));
            strokes.removeIf(stroke -> stroke instanceof Stroke.Line piece && !piece.guide() && line.aligned(piece) && line.holds(line.share(piece.from())) && line.holds(line.share(piece.to())));
            marks.remove(from);
            marks.remove(to);
        }
        return new Found(List.copyOf(found), found.isEmpty() ? drawing : new ChalkDrawing(strokes, marks));
    }

    /** How far from the Anchor a line goes along, the best first. */
    private static final int[] BESIDE = {5, 6, 4, 7, 3, 8};
    private static final int HALF = 4;
    /** Symbols that are nearer than this seem to touch. */
    private static final double CLEAR = 2.0D;

    /** A drawing with one more line, where it has room beside the rest and changes nothing of what that says. */
    public static Optional<ChalkDrawing> beside(ChalkDrawing drawing, Sign sign) {
        CircleReading before = CircleReading.of(drawing);
        for (int far : BESIDE) {
            for (int quarter = 0; quarter < 4; quarter++) {
                double turn = Math.PI / 2.0D * quarter;
                Spot middle = Spot.CENTER.at(far, turn);
                Spot from = beside(middle, turn, -HALF);
                Spot to = beside(middle, turn, HALF);
                if (drawing.marks().stream().anyMatch(mark -> mark.spot().distanceTo(from) < CLEAR - Spot.SAME || mark.spot().distanceTo(to) < CLEAR - Spot.SAME)) {
                    continue;
                }
                Optional<ChalkDrawing> next = with(drawing, new FallLine(sign, from, to));
                if (next.isPresent() && in(next.get()).line().isPresent() && CircleReading.of(next.get()).equals(before)) {
                    return next;
                }
            }
        }
        return Optional.empty();
    }

    private static Spot beside(Spot middle, double turn, double far) {
        return new Spot(Math.round(middle.x() + far * Math.cos(turn)), Math.round(middle.z() + far * Math.sin(turn)));
    }

    /** A drawing with this very line, if it can be drawn there. */
    public static Optional<ChalkDrawing> with(ChalkDrawing drawing, FallLine line) {
        ChalkDrawing.Drawn stroke = drawing.line(line.from, line.to, false);
        ChalkDrawing.Drawn first = stroke.drawing().mark(new Mark(line.from, line.sign, 0));
        ChalkDrawing.Drawn second = first.drawing().mark(new Mark(line.to, line.sign, 0));
        return stroke.problem() == null && first.problem() == null && second.problem() == null ? Optional.of(second.drawing()) : Optional.empty();
    }

    private static boolean ends(Stroke.Line line, Spot spot) {
        return line.from().same(spot) || line.to().same(spot);
    }

    /** Light and rain are there or not. Only heat and order go down from one place to another. */
    private boolean falls() {
        return sign == Sign.HEAT || sign == Sign.ORDER;
    }

    private boolean touches(ChalkDrawing rest) {
        Stroke.Line line = new Stroke.Line(from, to, false);
        double near = line.distanceTo(Spot.CENTER);
        double far = Math.max(from.distanceTo(Spot.CENTER), to.distanceTo(Spot.CENTER));
        if (DrawnFigures.circles(rest, Spot.CENTER).stream().anyMatch(circle -> near <= circle.radius() + TOUCHES && far >= circle.radius() - TOUCHES)) {
            return true;
        }
        for (DrawnFigures.Figure figure : DrawnFigures.figures(rest, Spot.CENTER)) {
            for (int i = 0; i < figure.corners(); i++) {
                Stroke.Line side = new Stroke.Line(figure.corner(i), figure.corner(i + figure.step()), false);
                if (!Stroke.crossings(line, side).isEmpty() || side.distanceTo(from) <= TOUCHES || side.distanceTo(to) <= TOUCHES) {
                    return true;
                }
            }
        }
        return false;
    }
}
