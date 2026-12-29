package com.mathmod.great;

import java.util.List;
import java.util.Optional;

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
    /** Blocks in a tick for a shell that changes its size. */
    private static final double FASTEST = 0.5D;
    private static final double SLOWEST = 0.02D;
    private static final double EASE = 10.0D;
    /** Ticks for all the turns of a motion. */
    private static final int LONGEST = 240;
    /** Nearer to the axis than this share of the radius, the lower part of the shell is more of a floor than of a wall. */
    private static final double STEEP = 0.3D;

    /** Blocks to each side of a place, to see which way the shell is. */
    private static final double LOOK = 0.05D;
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

    /** The same shell with a part of its reach. It is never as small as its own drawing, where it would be a solid. */
    public GreatShell sized(double share) {
        return share >= 1.0D || solid() ? this : new GreatShell(profile, Math.max(reach * share, profile.radius() + 1.0D));
    }

    /**
     * Where a shell is that goes from one size to another. It is slow enough to take along what it touches, and server and
     * clients count alike.
     */
    public static double toward(double from, double to, long ticks) {
        double now = from;
        for (long i = 0; i < ticks && now != to; i++) {
            double left = to - now;
            double step = Math.clamp(Math.abs(left) / EASE, SLOWEST, FASTEST);
            now = Math.abs(left) <= step ? to : now + Math.signum(left) * step;
        }
        return now;
    }

    /** Blocks from the axis to the farthest place of the whole shell. */
    public double widest() {
        return profile.swept().map(Swept::widest).or(() -> profile.outline().map(Outline::widest)).map(widest -> widest * scale(reach)).orElse(reach);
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

    /** How often each arm goes around the axis. */
    public double turns() {
        return profile.swept().isPresent() ? profile.motion().turns() : 1.0D / arms();
    }

    /** Ticks until the shell is closed, and until it has its whole size. */
    public int turning() {
        return profile.swept().isPresent() ? Math.min(LONGEST, HALF_TURN * 2 * profile.motion().turns()) : HALF_TURN * 2 / arms();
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
        Swept swept = profile.swept().orElse(null);
        if (swept != null) {
            return away(swept, x, y, z) <= 0.0D;
        }
        Outline outline = profile.outline().orElse(null);
        if (outline != null) {
            return outline.holds(Math.hypot(x, z) / scale(reach), drawn(y, reach));
        }
        double up = y - profile.height();
        return x * x + up * up + z * z <= reach * reach;
    }

    /** True for a place that touches the whole shell. @param slack blocks to each side of it */
    public boolean touches(double x, double y, double z, double slack) {
        Swept swept = profile.swept().orElse(null);
        if (swept != null) {
            return swept.near(Math.hypot(x, z) / scale(reach), drawn(y, reach), slack / scale(reach)) && Math.abs(away(swept, x, y, z)) <= slack;
        }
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
        Swept swept = profile.swept().orElse(null);
        if (swept != null) {
            return outward(swept, x, y, z);
        }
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
        double size = profile.swept().map(swept -> swept.surface(starts())).or(() -> profile.outline().map(Outline::surface)).map(surface -> surface * scale(reach) * scale(reach) / (4.0D * Math.PI)).orElse(reach * reach);
        return size / (blocks * blocks);
    }

    /** Blocks from a place to what a motion leaves behind, less than 0 inside. */
    private double away(Swept swept, double x, double y, double z) {
        return swept.away(Math.hypot(x, z) / scale(reach), Math.atan2(z, x), drawn(y, reach), starts()) * scale(reach);
    }

    /** Whichever way takes it farther from there the fastest. */
    private double[] outward(Swept swept, double x, double y, double z) {
        double[] way = {away(swept, x + LOOK, y, z) - away(swept, x - LOOK, y, z), away(swept, x, y + LOOK, z) - away(swept, x, y - LOOK, z),
                away(swept, x, y, z + LOOK) - away(swept, x, y, z - LOOK)};
        double side = Math.hypot(way[0], way[2]);
        double length = Math.hypot(side, way[1]);
        if (length < LOOK * LOOK) {
            return new double[]{0.0D, 1.0D, 0.0D};
        }
        return way[1] < 0.0D && side > STEEP * length ? new double[]{way[0] / side, 0.0D, way[2] / side} : new double[]{way[0] / length, way[1] / length, way[2] / length};
    }

    // ---- lines and arcs in the world

    /** How many times larger than its drawing a shell is. */
    private double scale(double radius) {
        return radius / profile.radius();
    }

    /** Where the place that a solid grows from stands in the world. It sinks a little, so that a flat bottom is under the feet of those inside. */
    private double placed(double radius) {
        double grown = solid() ? 0.0D : (radius - profile.radius()) / (reach - profile.radius());
        return profile.middle() - SUNK * grown;
    }

    /** The height in the drawing for one in the world. */
    private double drawn(double y, double radius) {
        return profile.middle() + (y - placed(radius)) / scale(radius);
    }

    /** Its lines, or nothing for a circle that only turns. */
    public Optional<Outline> outline() {
        return profile.swept().map(Swept::outline).or(profile::outline);
    }

    /**
     * A place on a shell of lines and arcs, as blocks from the axis and over the Anchor.
     *
     * @param share  of the way from its lowest end
     * @param turned how often its arm went around before it came there
     */
    public double[] along(double share, double turned, double radius) {
        double[] place = outline().orElseThrow().along(share);
        double[] moved = profile.swept().map(swept -> swept.moved(place, turned)).orElse(place);
        return new double[]{moved[0] * scale(radius), placed(radius) + (moved[1] - profile.middle()) * scale(radius)};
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
