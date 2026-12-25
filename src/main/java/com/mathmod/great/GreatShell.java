package com.mathmod.great;

import java.util.List;

/**
 * How a shell comes to be: the circle turns around the axis until it closes, and then the shell grows from the size of the
 * drawing to its size in the world, one thin layer after the other.
 *
 * @param profile the arc that turns
 * @param reach   its radius in the world
 */
public record GreatShell(GreatProfile profile, double reach) {
    /** Ticks for half a turn, which is enough for a whole circle. */
    private static final int HALF_TURN = 50;
    private static final int GROWTH = 80;
    /** Nearer to the axis than this share of the radius, the lower part of the shell is more of a floor than of a wall. */
    private static final double STEEP = 0.3D;

    /**
     * @param turned how far each arm of the arc is around the axis, from 0 to 1. One arm goes all the way, two go half of it
     * @param radius of the shell now
     */
    public record Moment(double turned, double radius) {
        public boolean closed() {
            return turned >= 1.0D;
        }
    }

    public static GreatShell of(GreatProfile profile, GreatFigure figure) {
        return new GreatShell(profile, profile.reach(figure));
    }

    /** The solid of an arc in its own size, as a Chamber has it. */
    public static GreatShell solid(GreatProfile profile) {
        return new GreatShell(profile, profile.radius());
    }

    public boolean solid() {
        return reach == profile.radius();
    }

    /** Arms of the arc: a whole circle has two, and a guide is shown as one. */
    public int arms() {
        return starts().size();
    }

    /** Where each arm starts, in radians around the axis: 0 is the east, and a quarter of a turn later comes the south. */
    public List<Double> starts() {
        double second = profile.alongX() ? 0.0D : Math.PI / 2.0D;
        return switch (profile.drawn()) {
            case FIRST -> List.of(second + Math.PI);
            case SECOND -> List.of(second);
            case NOTHING, ALL -> List.of(second, second + Math.PI);
        };
    }

    /** Ticks until the shell is closed, and until it has its whole size. */
    public int turning() {
        return HALF_TURN * 2 / arms();
    }

    public int forming() {
        return turning() + (solid() ? 0 : GROWTH);
    }

    public Moment at(double ticks) {
        return new Moment(smooth(ticks / turning()), profile.radius() + (reach - profile.radius()) * smooth((ticks - turning()) / GROWTH));
    }

    /** Slow at both ends. */
    private static double smooth(double share) {
        double inside = Math.max(0.0D, Math.min(1.0D, share));
        return inside * inside * (3.0D - 2.0D * inside);
    }

    /**
     * True for a place inside of the whole shell.
     *
     * @param x from the middle of the Anchor, as {@code y} and {@code z}
     */
    public boolean holds(double x, double y, double z) {
        double up = y - profile.height();
        return x * x + up * up + z * z <= reach * reach;
    }

    /** True for a place that touches the whole shell. @param slack blocks to each side of it */
    public boolean touches(double x, double y, double z, double slack) {
        double up = y - profile.height();
        return Math.abs(Math.sqrt(x * x + up * up + z * z) - reach) <= slack;
    }

    /**
     * The way out of the shell at a place, one block long, as x, y and z. Under its middle it goes along the ground, because
     * the shell leans over whoever stands there.
     */
    public double[] outward(double x, double y, double z) {
        double up = y - profile.height();
        double away = Math.sqrt(x * x + z * z);
        if (up < 0.0D && away > STEEP * reach) {
            return new double[]{x / away, 0.0D, z / away};
        }
        double far = Math.sqrt(away * away + up * up);
        return far == 0.0D ? new double[]{0.0D, 1.0D, 0.0D} : new double[]{x / far, up / far, z / far};
    }

    /** Remainder for an hour, which grows as the shell does. @param blocks the radius of a shell that costs one */
    public double perHour(double blocks) {
        return reach * reach / (blocks * blocks);
    }

    /** Blocks from the axis to the shell at a height over the Anchor, or a negative number past its top and bottom. */
    public double width(double y, double radius) {
        double up = y - profile.height();
        return Math.abs(up) > radius ? -1.0D : Math.sqrt(radius * radius - up * up);
    }
}
