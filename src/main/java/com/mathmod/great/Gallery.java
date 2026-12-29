package com.mathmod.great;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The way of the drill of Archimedes: a small round tip that turns around the axis and at the same time moves away from it,
 * always by the same Step in each turn. That is a spiral of Archimedes, on one floor. It starts outside of the figure, so that
 * the drill never takes the floor that it is drawn on.
 *
 * @param start blocks from the axis to the middle of the tip at first
 * @param reach the same at the end
 * @param step  blocks between one turn and the next
 * @param from  where it starts around the axis, in radians: 0 is the east, and a quarter of a turn later comes the south
 */
public record Gallery(double start, double reach, double step, double from) {
    /** Half the width of the tip, which never grows. */
    public static final double TIP = 1.5D;
    /** Blocks from the Anchor up to the middle of the tip. What is under the Anchor stays, as the floor of the gallery. */
    public static final int MIDDLE = 1;
    /** Blocks that it leaves free around the figure, and around what is widest on the corners. */
    private static final double FREE = 4.0D;
    private static final double SLACK = 3.0D;
    /** The way between two looks at what the tip touches. */
    private static final double WAY = 0.5D;

    /** A block, counted from the Anchor. */
    public record Place(int x, int y, int z) {
    }

    /** @param widest blocks that the widest corner needs around its Anchor */
    public static Gallery of(GreatFigure figure, GreatProfile tip, double widest) {
        return new Gallery(figure.radius() + Math.max(FREE, Math.ceil(widest) + SLACK), tip.reach(figure), tip.radius(), new GreatShell(tip, 0.0D).starts().getFirst());
    }

    /** The rule that both drills go by: this one only goes away. */
    private Motion motion() {
        return new Motion(1, (int) step, 0, 0);
    }

    /** Blocks from the axis for each radian. */
    private double growth() {
        return motion().away(1.0D / (Math.PI * 2.0D));
    }

    /** Radians that it turns from its start to its end. */
    public double turning() {
        return (reach - start) / growth();
    }

    /** Blocks from the axis after turning so far. */
    public double away(double turned) {
        return start + motion().away(turned / (Math.PI * 2.0D));
    }

    /** The middle of the tip after turning so far, as x and z. */
    public double[] at(double turned) {
        return new double[]{away(turned) * Math.cos(from + turned), away(turned) * Math.sin(from + turned)};
    }

    /** Radians to turn for so many blocks of the way. */
    public double turn(double turned, double blocks) {
        return blocks / Math.hypot(away(turned), growth());
    }

    /** Blocks from one end of the gallery to the other. */
    public double length() {
        // The way outward is so small beside the way around that the turns count as circles.
        return Math.PI * (reach * reach - start * start) / step;
    }

    /** Every block that the tip goes through, once, in the order in which it comes to them. */
    public List<Place> places() {
        Set<Place> places = new LinkedHashSet<>();
        double end = turning();
        for (double turned = 0.0D; turned <= end; turned += turn(turned, WAY)) {
            double[] tip = at(turned);
            for (int x = (int) Math.ceil(tip[0] - TIP); x <= tip[0] + TIP; x++) {
                for (int z = (int) Math.ceil(tip[1] - TIP); z <= tip[1] + TIP; z++) {
                    // From the top down, so that sand does not fall into what is already passed.
                    for (int up = (int) TIP; up >= -(int) TIP; up--) {
                        double x0 = x - tip[0];
                        double z0 = z - tip[1];
                        if (x0 * x0 + z0 * z0 + up * up <= TIP * TIP) {
                            places.add(new Place(x, MIDDLE + up, z));
                        }
                    }
                }
            }
        }
        return List.copyOf(places);
    }
}
