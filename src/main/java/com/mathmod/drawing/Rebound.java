package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The strokes with {@link Sign#REBOUND} on them: what reaches one leaves it at the same angle. Nothing here knows the name of a
 * curve. That a parabola gathers what comes straight, and where a second stroke sends it, follows from this alone.
 *
 * @param walls the strokes, each of them once
 * @param rest  the drawing without these symbols, which says what it would say without them
 */
public record Rebound(List<Stroke> walls, ChalkDrawing rest) {
    /** More would not fit in the set of those that a thing has met. */
    private static final int MOST = ChalkDrawing.MAX_STROKES;

    /**
     * Where something meets a stroke.
     *
     * @param wall  which of the strokes
     * @param part  how much of the way it has gone by then, from 0 to 1
     * @param along the direction of the stroke there, as an angle clockwise from north
     */
    public record Hit(int wall, double part, Spot spot, double along) {
        /** The way out for what came this way. Both are angles clockwise from north. */
        public double leaves(double came) {
            return 2.0D * along - came;
        }
    }

    public static Rebound in(ChalkDrawing drawing) {
        List<Mark> signs = drawing.marks().stream().filter(mark -> mark.sign() == Sign.REBOUND).toList();
        if (signs.isEmpty()) {
            return new Rebound(List.of(), drawing);
        }
        List<Stroke> chalk = new ArrayList<>(DrawnFigures.lines(drawing));
        drawing.strokes().stream().filter(stroke -> !stroke.guide() && !(stroke instanceof Stroke.Line)).forEach(chalk::add);
        List<Stroke> walls = new ArrayList<>();
        List<Mark> marks = new ArrayList<>(drawing.marks());
        for (Mark sign : signs) {
            List<Stroke> here = chalk.stream().filter(stroke -> stroke.distanceTo(sign.spot()) < Spot.SAME).toList();
            if (!here.isEmpty()) {
                // One that stands on no stroke stays, and the reader says where it is.
                marks.remove(sign);
                here.stream().filter(stroke -> !walls.contains(stroke) && walls.size() < MOST).forEach(walls::add);
            }
        }
        return new Rebound(List.copyOf(walls), walls.isEmpty() ? drawing : new ChalkDrawing(drawing.strokes(), marks));
    }

    public boolean isEmpty() {
        return walls.isEmpty();
    }

    /** The first stroke on a straight way. @param met a bit for each stroke that does not count any more */
    public Optional<Hit> next(Spot from, Spot to, long met) {
        Hit first = null;
        for (int i = 0; i < walls.size(); i++) {
            Hit hit = (met >> i & 1L) != 0L || from.same(to) ? null : hit(i, from, to);
            if (hit != null && (first == null || hit.part < first.part)) {
                first = hit;
            }
        }
        return Optional.ofNullable(first);
    }

    private Hit hit(int wall, Spot from, Spot to) {
        return switch (walls.get(wall)) {
            case Stroke.Line line -> crossing(from, to, line.from(), line.to()).map(part -> new Hit(wall, part, from.toward(to, part), line.from().angleTo(line.to()))).orElse(null);
            case Stroke.Circle circle -> circle(wall, circle, from, to);
            case Stroke.Bend bend -> bend.curve().trace().first(from, to).map(met -> new Hit(wall, met.part(), from.toward(to, met.part()), met.along())).orElse(null);
        };
    }

    private static Hit circle(int wall, Stroke.Circle circle, Spot from, Spot to) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        double x = from.x() - circle.center().x();
        double z = from.z() - circle.center().z();
        double square = dx * dx + dz * dz;
        double half = x * dx + z * dz;
        double root = half * half - square * (x * x + z * z - circle.radius() * circle.radius());
        if (root < 0.0D) {
            return null;
        }
        double part = (-half - Math.sqrt(root)) / square;
        part = part >= 0.0D ? part : (-half + Math.sqrt(root)) / square;
        if (part < 0.0D || part > 1.0D) {
            return null;
        }
        Spot spot = from.toward(to, part);
        return new Hit(wall, part, spot, circle.center().angleTo(spot) + Math.PI / 2.0D);
    }

    /** How much of the first way is gone where it crosses the second one. */
    static Optional<Double> crossing(Spot from, Spot to, Spot one, Spot other) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        double wx = other.x() - one.x();
        double wz = other.z() - one.z();
        double area = dx * wz - dz * wx;
        if (area == 0.0D) {
            return Optional.empty();
        }
        double part = ((one.x() - from.x()) * wz - (one.z() - from.z()) * wx) / area;
        double share = ((one.x() - from.x()) * dz - (one.z() - from.z()) * dx) / area;
        return part >= 0.0D && part <= 1.0D && share >= 0.0D && share <= 1.0D ? Optional.of(part) : Optional.empty();
    }
}
