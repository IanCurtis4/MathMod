package com.mathmod.drawing;

import java.util.Map;
import java.util.TreeMap;

/**
 * How far a drawing goes where its edge is a curve: another distance in each direction. Up and down it is as far as in the
 * direction over the floor, so that a circle would give a ball here too. A drawing with plain circles has none of it, and its two
 * radii say all.
 *
 * @param outer the curve that it goes up to, or {@code null} when that is a circle or nothing
 * @param inner the curve that it starts at, or {@code null}
 * @param past  blocks that it goes past the outer one, for those who walk on that curve and never stay right on it
 * @param before blocks that it starts before the inner one, for the same
 * @param scale how much larger it is in the world than on the floor
 */
public record Outline(Curve outer, Curve inner, double past, double before, double scale) {
    /** How far from a curve somebody may be and still walk on it, in blocks. */
    static final double BESIDE = 1.0D;
    public static final Outline NONE = new Outline(null, null, 0.0D, 0.0D, 1.0D);

    public Outline(Curve outer, Curve inner) {
        this(outer, inner, 0.0D, 0.0D, 1.0D);
    }

    /** With one of its curves as the way that creatures go. Without this they would leave the magic at the first step aside. */
    Outline walked(Curve curve, double beside) {
        return new Outline(outer, inner, curve.equals(outer) ? beside : 0.0D, curve.equals(inner) ? beside : 0.0D, scale);
    }

    /** Only where it ends. */
    public Outline end() {
        return new Outline(outer, null, past, 0.0D, scale);
    }

    /** Only where it starts. */
    public Outline start() {
        return new Outline(null, inner, 0.0D, before, scale);
    }

    public boolean isEmpty() {
        return outer == null && inner == null;
    }

    public Outline scaled(double share) {
        return isEmpty() ? this : new Outline(outer, inner, past, before, scale * share);
    }

    /** True for a place between both curves. @param x blocks from the Anchor to the east. @param z and to the south */
    public boolean holds(double x, double y, double z) {
        if (isEmpty()) {
            return true;
        }
        double away = Math.sqrt(x * x + y * y + z * z);
        return away <= until(x, z, Double.POSITIVE_INFINITY) + Spot.SAME && away >= from(x, z, 0.0D) - Spot.SAME;
    }

    /** Where it ends in the direction of a place, in blocks of the world. @param round how far it goes without a curve */
    public double until(double x, double z, double round) {
        return outer == null ? round : (reach(outer, x, z) + past) * scale;
    }

    /** Where it starts in that direction. */
    public double from(double x, double z, double round) {
        return inner == null ? round : Math.max(0.0D, reach(inner, x, z) - before) * scale;
    }

    /** What a part of a program keeps of it. */
    public Map<String, String> constants() {
        Map<String, String> constants = new TreeMap<>();
        if (outer != null) {
            constants.put("outer", outer.text());
        }
        if (inner != null) {
            constants.put("inner", inner.text());
        }
        if (past > 0.0D) {
            constants.put("past", Double.toString(past));
        }
        if (before > 0.0D) {
            constants.put("before", Double.toString(before));
        }
        if (!isEmpty()) {
            constants.put("scale", Double.toString(scale));
        }
        return constants;
    }

    /** Blocks on the floor of the drawing. Right over the Anchor there is no direction, and the shortest way counts. */
    private static double reach(Curve curve, double x, double z) {
        return Math.hypot(x, z) < Spot.SAME ? curve.trace().nearest() : curve.trace().reach(Spot.CENTER.angleTo(new Spot(x, z)));
    }
}
