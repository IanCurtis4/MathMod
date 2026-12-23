package com.mathmod.drawing;

/** A place on the floor, in blocks from the middle of the Anchor: x grows to the east and z to the south. */
public record Spot(double x, double z) {
    public static final Spot CENTER = new Spot(0.0D, 0.0D);
    /** Two spots closer than this are the same one. Far above rounding, far below a pixel. */
    public static final double SAME = 1.0E-4D;

    public double distanceTo(Spot other) {
        return Math.hypot(x - other.x, z - other.z);
    }

    public boolean same(Spot other) {
        return distanceTo(other) < SAME;
    }

    /** The spot that is {@code share} of the way to another one. */
    public Spot toward(Spot other, double share) {
        return new Spot(x + (other.x - x) * share, z + (other.z - z) * share);
    }

    /** The spot at a distance and an angle, clockwise from north. */
    public Spot at(double distance, double angle) {
        return new Spot(x + Math.sin(angle) * distance, z - Math.cos(angle) * distance);
    }

    /** Clockwise from north, from 0 to a full turn. */
    public double angleTo(Spot other) {
        double angle = Math.atan2(other.x - x, z - other.z);
        return angle < 0.0D ? angle + Math.PI * 2.0D : angle;
    }

    public boolean within(double reach) {
        return Math.abs(x) <= reach + SAME && Math.abs(z) <= reach + SAME;
    }
}
