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
