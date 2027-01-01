package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A toothed wheel that rolls in a ring or around it, with the chalk in a hole of it. Both are given by the same teeth, so only
 * wheels that share a whole number of them with the ring fit, and every curve ends where it starts.
 *
 * @param ring  the middle of the ring
 * @param touch where the wheel lies against the ring at the start
 * @param wheel the middle of the wheel at the start
 * @param laps  how often it goes around before the same teeth meet again, which is also its share of the ring
 * @param parts the share of the ring, in parts as large as those of the wheel
 */
public record Rolling(Spot ring, Spot touch, Spot wheel, int laps, int parts) {
    /** Most parts that a ring or a wheel is counted in. More of them would fill the floor with chalk. */
    public static final int MOST_PARTS = 16;

    /** Why no wheel can lie there. */
    public enum Problem { NO_RING, OFF_LINE, NO_TEETH }

    /** @param rolling the wheel, or {@code null} when there is a problem */
    public record Laid(Rolling rolling, Problem problem) {
    }

    /** True when the chalk or a guide of a compass goes through a spot, so that a wheel could start there. */
    public static boolean starts(ChalkDrawing drawing, Spot touch) {
        return rings(drawing, touch).findAny().isPresent();
    }

    private static Stream<Stroke.Circle> rings(ChalkDrawing drawing, Spot touch) {
        return drawing.strokes().stream().filter(Stroke.Circle.class::isInstance).map(Stroke.Circle.class::cast).filter(circle -> circle.distanceTo(touch) < Spot.SAME);
    }

    /** A wheel with its middle on a spot. It touches the ring only where both middles and that place are on one line. */
    public static Laid lay(ChalkDrawing drawing, Spot touch, Spot wheel) {
        if (!starts(drawing, touch)) {
            return new Laid(null, Problem.NO_RING);
        }
        List<Stroke.Circle> rings = rings(drawing, touch).filter(circle -> {
            double away = circle.center().distanceTo(wheel);
            // Right in the middle of the ring there is no way to roll.
            return away > Spot.SAME && circle.center().toward(wheel, circle.radius() / away).same(touch);
        }).toList();
        if (rings.isEmpty()) {
            return new Laid(null, Problem.OFF_LINE);
        }
        for (Stroke.Circle ring : rings) {
            double share = wheel.distanceTo(touch) / ring.radius();
            for (int parts = 1; parts <= MOST_PARTS; parts++) {
                int laps = (int) Math.round(share * parts);
                if (laps > 0 && laps <= MOST_PARTS && Math.abs(share - (double) laps / parts) * ring.radius() < Spot.SAME) {
                    return new Laid(new Rolling(ring.center(), touch, wheel, laps, parts), null);
                }
            }
        }
        return new Laid(null, Problem.NO_TEETH);
    }

    public double ringRadius() {
        return ring.distanceTo(touch);
    }

    public double radius() {
        return wheel.distanceTo(touch);
    }

    public boolean inside() {
        return ring.distanceTo(wheel) < ringRadius();
    }

    /** False for a place beside the wheel, where nobody can make a hole. */
    public boolean holds(Spot hole) {
        return wheel.distanceTo(hole) <= radius() + Spot.SAME;
    }

    private int spin() {
        return inside() ? laps - parts : laps + parts;
    }

    /** Where the middle of the wheel is at a moment, from 0 to 1. */
    public Spot wheel(double moment) {
        return new Curve.Turn(laps, arm(ring, wheel)).from(ring, moment);
    }

    /** Where the chalk is at a moment. */
    public Spot chalk(Spot hole, double moment) {
        return new Curve.Turn(spin(), arm(wheel, hole)).from(wheel(moment), moment);
    }

    private static Spot arm(Spot from, Spot to) {
        return new Spot(to.x() - from.x(), to.z() - from.z());
    }

    /**
     * What the chalk leaves on the floor. It is known by its shape and not by the wheel: what a compass, a ruler or a string would
     * draw too is the same stroke as theirs.
     */
    public Optional<Stroke> stroke(Spot hole, boolean guide, ChalkColor color, boolean waxed) {
        if (!holds(hole)) {
            return Optional.empty();
        }
        List<Curve.Turn> turns = new ArrayList<>(List.of(new Curve.Turn(laps, arm(ring, wheel))));
        if (wheel.distanceTo(hole) >= Spot.SAME) {
            turns.add(new Curve.Turn(spin(), arm(wheel, hole)));
        }
        return Optional.of(stroke(ring, turns, guide, color, waxed));
    }

    /** What arms draw that turn on the ends of each other, as the simplest stroke that is the same. */
    public static Stroke stroke(Spot center, List<Curve.Turn> turns, boolean guide, ChalkColor color, boolean waxed) {
        double one = turns.getFirst().size();
        if (turns.size() == 1) {
            return new Stroke.Circle(center, one, guide, color, waxed);
        }
        if (turns.size() > 2 || turns.get(0).speed() != -turns.get(1).speed()) {
            return new Stroke.Bend(new Curve.Wheels(center, turns), guide, color, waxed);
        }
        double other = turns.get(1).size();
        // Two turns as fast as each other, one each way: they are on one line halfway between both starts.
        double angle = halfway(Spot.CENTER.angleTo(turns.get(0).arm()), Spot.CENTER.angleTo(turns.get(1).arm()));
        if (Math.abs(one - other) < Spot.SAME) {
            return new Stroke.Line(center.at(one + other, angle), center.at(-one - other, angle), guide, color, waxed);
        }
        double nail = 2.0D * Math.sqrt(one * other);
        return new Stroke.Bend(new Curve.Ellipse(center.at(nail, angle), center.at(-nail, angle), 2.0D * (one + other)), guide, color, waxed);
    }

    private static double halfway(double one, double other) {
        return one + Math.IEEEremainder(other - one, Math.PI * 2.0D) / 2.0D;
    }
}
