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

    /** Blocks that a shell of lines and arcs goes down as it grows. */
    private static final double SUNK = 4.0D;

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

    /** Blocks from the axis to the farthest place of the whole shell. */
    public double widest() {
        return profile.outline().map(outline -> outline.widest() * reach / profile.radius()).orElse(reach);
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
        Outline outline = profile.outline().orElse(null);
        if (outline != null) {
            return outline.holds(Math.hypot(x, z) / scale(reach), drawn(y, reach));
        }
        double up = y - profile.height();
        return x * x + up * up + z * z <= reach * reach;
    }

    /** True for a place that touches the whole shell. @param slack blocks to each side of it */
    public boolean touches(double x, double y, double z, double slack) {
        Outline outline = profile.outline().orElse(null);
        if (outline != null) {
            return Math.abs(outline.away(Math.hypot(x, z) / scale(reach), drawn(y, reach))) * scale(reach) <= slack;
        }
        double up = y - profile.height();
        return Math.abs(Math.sqrt(x * x + up * up + z * z) - reach) <= slack;
    }

    /**
     * The way out of the shell at a place, one block long, as x, y and z. Under its middle it goes along the ground, because
     * the shell leans over whoever stands there.
     */
    public double[] outward(double x, double y, double z) {
        Outline outline = profile.outline().orElse(null);
        if (outline != null) {
            double from = Math.hypot(x, z);
            double[] way = outline.outward(from / scale(reach), drawn(y, reach));
            boolean leans = way[1] < 0.0D && Math.abs(way[0]) > STEEP;
            double side = from == 0.0D ? 0.0D : (leans ? Math.signum(way[0]) : way[0]) / from;
            return new double[]{x * side, leans ? 0.0D : way[1], z * side};
        }
        double up = y - profile.height();
        double away = Math.sqrt(x * x + z * z);
        if (up < 0.0D && away > STEEP * reach) {
            return new double[]{x / away, 0.0D, z / away};
        }
        double far = Math.sqrt(away * away + up * up);
        return far == 0.0D ? new double[]{0.0D, 1.0D, 0.0D} : new double[]{x / far, up / far, z / far};
    }

    /** Remainder for an hour, which grows as the shell does. @param blocks the radius of a ball whose shell costs one */
    public double perHour(double blocks) {
        double size = profile.outline().map(outline -> outline.surface() * scale(reach) * scale(reach) / (4.0D * Math.PI)).orElse(reach * reach);
        return size / (blocks * blocks);
    }

    // ---- lines and arcs in the world

    /** How many times larger than its drawing a shell is. */
    private double scale(double radius) {
        return radius / profile.radius();
    }

    /** Where the place that a solid grows from stands in the world. It sinks a little, so that a flat bottom is under the feet of those inside. */
    private double placed(double radius) {
        double grown = solid() ? 0.0D : (radius - profile.radius()) / (reach - profile.radius());
        return profile.outline().orElseThrow().middle() - SUNK * grown;
    }

    /** The height in the drawing for one in the world. */
    private double drawn(double y, double radius) {
        return profile.outline().orElseThrow().middle() + (y - placed(radius)) / scale(radius);
    }

    /** A place on a shell of lines and arcs, as blocks from the axis and over the Anchor. @param share of the way from its lowest end */
    public double[] along(double share, double radius) {
        Outline outline = profile.outline().orElseThrow();
        double[] place = outline.along(share);
        return new double[]{place[0] * scale(radius), placed(radius) + (place[1] - outline.middle()) * scale(radius)};
    }

    /** Blocks from the axis to the shell at a height over the Anchor, or a negative number past its top and bottom. */
    public double width(double y, double radius) {
        Outline outline = profile.outline().orElse(null);
        if (outline != null) {
            double width = outline.width(drawn(y, radius));
            return width < 0.0D ? width : width * scale(radius);
        }
        double up = y - profile.height();
        return Math.abs(up) > radius ? -1.0D : Math.sqrt(radius * radius - up * up);
    }
}
