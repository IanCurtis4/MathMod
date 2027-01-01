package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * What a ruler, a compass or a string draws. A guide is the light line of a construction: it only gives crossings, so a straight
 * guide runs on past both of its ends. A guide leaves no chalk, so it is always white.
 */
public sealed interface Stroke {
    boolean guide();

    ChalkColor color();

    /** Waxed chalk holds on under water, and lets nothing of what is around it in. */
    boolean waxed();

    /** Blocks of chalk line. */
    double length();

    /** What it takes from a chalk, in whole blocks of line. */
    default int chalk() {
        return guide() ? 0 : blocks(length());
    }

    static int blocks(double length) {
        return (int) Math.ceil(length - Spot.SAME);
    }

    double distanceTo(Spot spot);

    /** True when drawing the other stroke over this one would change nothing. Plain chalk does not take wax off. */
    boolean covers(Stroke other);

    record Line(Spot from, Spot to, boolean guide, ChalkColor color, boolean waxed) implements Stroke {
        public Line(Spot from, Spot to, boolean guide, ChalkColor color) {
            this(from, to, guide, color, false);
        }

        public Line(Spot from, Spot to, boolean guide) {
            this(from, to, guide, ChalkColor.WHITE);
        }

        @Override
        public double length() {
            return from.distanceTo(to);
        }

        /** How far along the line a spot falls: 0 at one end and 1 at the other. */
        double share(Spot spot) {
            double dx = to.x() - from.x();
            double dz = to.z() - from.z();
            return ((spot.x() - from.x()) * dx + (spot.z() - from.z()) * dz) / (dx * dx + dz * dz);
        }

        /** The nearest spot of the whole straight line, past the ends too. */
        Spot foot(Spot spot) {
            return from.toward(to, share(spot));
        }

        boolean holds(double share) {
            double slack = Spot.SAME / length();
            return guide || share >= -slack && share <= 1.0D + slack;
        }

        @Override
        public double distanceTo(Spot spot) {
            return spot.distanceTo(guide ? foot(spot) : from.toward(to, Math.max(0.0D, Math.min(1.0D, share(spot)))));
        }

        /** True when both are pieces of one straight line. */
        boolean aligned(Line other) {
            return foot(other.from).same(other.from) && foot(other.to).same(other.to);
        }

        @Override
        public boolean covers(Stroke other) {
            return other instanceof Line line && line.guide == guide && line.color == color && (waxed || !line.waxed) && aligned(line)
                    && holds(share(line.from)) && holds(share(line.to));
        }

        /** What is left of this line when other chalk goes over it. Pieces too short to be drawn go too. */
        List<Line> without(Line other) {
            if (!aligned(other)) {
                return List.of(this);
            }
            double one = share(other.from);
            double two = share(other.to);
            double start = Math.max(0.0D, Math.min(one, two));
            double end = Math.min(1.0D, Math.max(one, two));
            if (end - start < Spot.SAME / length()) {
                return List.of(this);
            }
            return Stream.of(new Line(from, from.toward(to, start), guide, color, waxed), new Line(from.toward(to, end), to, guide, color, waxed))
                    .filter(left -> left.length() >= ChalkDrawing.MIN_SIZE).toList();
        }
    }

    record Circle(Spot center, double radius, boolean guide, ChalkColor color, boolean waxed) implements Stroke {
        public Circle(Spot center, double radius, boolean guide, ChalkColor color) {
            this(center, radius, guide, color, false);
        }

        public Circle(Spot center, double radius, boolean guide) {
            this(center, radius, guide, ChalkColor.WHITE);
        }

        @Override
        public double length() {
            return Math.PI * 2.0D * radius;
        }

        @Override
        public double distanceTo(Spot spot) {
            return Math.abs(spot.distanceTo(center) - radius);
        }

        /** True for the same circle, whatever drew it. */
        boolean same(Circle other) {
            return center.same(other.center) && Math.abs(radius - other.radius) < Spot.SAME;
        }

        @Override
        public boolean covers(Stroke other) {
            return other instanceof Circle circle && circle.guide == guide && circle.color == color && (waxed || !circle.waxed) && same(circle);
        }
    }

    /** A curve that a string keeps the chalk on. */
    record Bend(Curve curve, boolean guide, ChalkColor color, boolean waxed) implements Stroke {
        public Bend(Curve curve, boolean guide) {
            this(curve, guide, ChalkColor.WHITE, false);
        }

        @Override
        public double length() {
            return curve.trace().length();
        }

        @Override
        public double distanceTo(Spot spot) {
            return curve.trace().distanceTo(spot);
        }

        @Override
        public boolean covers(Stroke other) {
            return other instanceof Bend bend && bend.guide == guide && bend.color == color && (waxed || !bend.waxed) && curve.same(bend.curve);
        }
    }

    /** Where two strokes cross or touch. Two pieces of the same line or circle give nothing new. */
    static List<Spot> crossings(Stroke first, Stroke second) {
        if (first instanceof Bend bend) {
            return bend.curve.trace().crossings(second);
        }
        if (second instanceof Bend bend) {
            return bend.curve.trace().crossings(first);
        }
        return first instanceof Line line ? second instanceof Line other ? crossings(line, other) : crossings(line, (Circle) second)
                : second instanceof Line other ? crossings(other, (Circle) first) : crossings((Circle) first, (Circle) second);
    }

    private static List<Spot> crossings(Line a, Line b) {
        double ax = a.to.x() - a.from.x();
        double az = a.to.z() - a.from.z();
        double bx = b.to.x() - b.from.x();
        double bz = b.to.z() - b.from.z();
        double cross = ax * bz - az * bx;
        if (Math.abs(cross) < 1.0E-9D * a.length() * b.length()) {
            return List.of();
        }
        double share = ((b.from.x() - a.from.x()) * bz - (b.from.z() - a.from.z()) * bx) / cross;
        Spot spot = a.from.toward(a.to, share);
        return a.holds(share) && b.holds(b.share(spot)) ? List.of(spot) : List.of();
    }

    private static List<Spot> crossings(Line line, Circle circle) {
        Spot foot = line.foot(circle.center);
        double distance = foot.distanceTo(circle.center);
        if (distance > circle.radius + Spot.SAME) {
            return List.of();
        }
        // A line that just touches the circle must give one spot, not two that rounding set apart.
        double half = distance > circle.radius - Spot.SAME * Spot.SAME ? 0.0D
                : Math.sqrt(circle.radius * circle.radius - distance * distance) / line.length();
        double middle = line.share(foot);
        List<Spot> spots = new ArrayList<>();
        for (double share : half == 0.0D ? new double[]{middle} : new double[]{middle - half, middle + half}) {
            if (line.holds(share)) {
                spots.add(line.from.toward(line.to, share));
            }
        }
        return spots;
    }

    private static List<Spot> crossings(Circle a, Circle b) {
        double distance = a.center.distanceTo(b.center);
        if (distance < Spot.SAME || distance > a.radius + b.radius + Spot.SAME
                || distance < Math.abs(a.radius - b.radius) - Spot.SAME) {
            return List.of();
        }
        double along = (distance * distance + a.radius * a.radius - b.radius * b.radius) / (2.0D * distance);
        double square = a.radius * a.radius - along * along;
        Spot middle = a.center.toward(b.center, along / distance);
        if (square < Spot.SAME * Spot.SAME) {
            return List.of(middle);
        }
        double side = Math.sqrt(square) / distance;
        double dx = (b.center.x() - a.center.x()) * side;
        double dz = (b.center.z() - a.center.z()) * side;
        return List.of(new Spot(middle.x() + dz, middle.z() - dx), new Spot(middle.x() - dz, middle.z() + dx));
    }
}
