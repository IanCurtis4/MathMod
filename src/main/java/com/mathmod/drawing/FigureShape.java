package com.mathmod.drawing;

import java.util.List;

/**
 * What a figure says by its own shape, from 1 to 8. Ruler and compass only draw even figures, so it is the hand that can make a
 * corner wide and another one narrow.
 */
public final class FigureShape {
    private static final double TURN = Math.PI * 2.0D;
    /** So wide is a corner for each dot. A square has four. */
    private static final double DEGREES_PER_DOT = 22.5D;

    private FigureShape() {
    }

    /**
     * @param sign    a {@linkplain Sign#ofShape() symbol of the shape}
     * @param corners all corners, clockwise
     * @param step    how many corners ahead a side ends, which is more than 1 for a star
     * @param at      the corner with the symbol
     * @param who     the corner that says who
     * @param center  the middle of the figure
     * @param slack   how far from its even place a corner may be and still count as there
     */
    public static int dots(Sign sign, List<Spot> corners, int step, int at, int who, Spot center, double slack) {
        int count = corners.size();
        double value = switch (sign) {
            case ANGLE -> Math.toDegrees(Math.abs(Math.IEEEremainder(corners.get(at).angleTo(corners.get((at + step) % count))
                    - corners.get(at).angleTo(corners.get(Math.floorMod(at - step, count))), TURN))) / DEGREES_PER_DOT;
            case EVENNESS -> Mark.MOST_DOTS * (1.0D - Math.max(0.0D, uneven(corners, center) - slack) / radius(corners, center));
            case BEARING -> {
                long eighths = Math.floorMod(Math.round(center.angleTo(corners.get(who)) / TURN * Mark.MOST_DOTS), (long) Mark.MOST_DOTS);
                // North is a whole turn, because nothing would be no magic at all.
                yield eighths == 0L ? Mark.MOST_DOTS : eighths;
            }
            case DISTANCE -> corners.get(at).distanceTo(Spot.CENTER);
            default -> throw new IllegalArgumentException(sign + " says nothing about a shape");
        };
        return (int) Math.clamp(Math.round(value), 1L, Mark.MOST_DOTS);
    }

    private static double radius(List<Spot> corners, Spot center) {
        return corners.stream().mapToDouble(center::distanceTo).average().orElseThrow();
    }

    /** From the corner that is farthest from its place to that place, in the even figure that lies nearest to all of them. */
    private static double uneven(List<Spot> corners, Spot center) {
        double sin = 0.0D;
        double cos = 0.0D;
        for (int i = 0; i < corners.size(); i++) {
            double offset = center.angleTo(corners.get(i)) - TURN * i / corners.size();
            sin += Math.sin(offset);
            cos += Math.cos(offset);
        }
        double first = Math.atan2(sin, cos);
        double radius = radius(corners, center);
        double worst = 0.0D;
        for (int i = 0; i < corners.size(); i++) {
            worst = Math.max(worst, corners.get(i).distanceTo(center.at(radius, first + TURN * i / corners.size())));
        }
        return worst;
    }
}
