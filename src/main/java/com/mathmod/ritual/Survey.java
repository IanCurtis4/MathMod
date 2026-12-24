package com.mathmod.ritual;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The marked corners of a dimension, as a map seen from above. Two corners belong together when a third one closes a good
 * triangle with them. A fourth corner that closes another triangle on one of the sides makes the net larger.
 */
public final class Survey {
    /** In a thinner corner, a small error in the angle becomes a large one in the distance, so surveyors avoid it. */
    public static final int LEAST_ANGLE = 30;
    /** Corners farther from the gaze than this are not meant. */
    private static final double GAZE = Math.cos(Math.toRadians(45.0D));
    /** Only so many corners around one are looked at, the nearest first. */
    private static final int NEAREST = 16;
    private static final double SAME = 1.0E-6D;

    /**
     * @param reach   the longest side that its line allows
     * @param witness the catalyst on its pedestals. Corners with another one belong to another net
     */
    public record Corner(int x, int y, int z, double reach, String witness) {
        /** Blocks to another corner, seen from above. */
        public double distanceTo(Corner other) {
            return Math.hypot(other.x - x, other.z - z);
        }

        private boolean sees(Corner other) {
            return witness.equals(other.witness) && distanceTo(other) <= Math.min(reach, other.reach) + SAME && distanceTo(other) > 0.0D;
        }
    }

    /** Why a corner has no triangle yet. */
    public enum Problem {
        /** The value is how many corners are missing. */
        ALONE,
        /** The value is the distance between two corners that is too long for their lines. */
        TOO_FAR,
        /** The value is the smallest angle of the best triangle, in degrees. */
        TOO_THIN
    }

    public record Gap(Problem problem, int value) {
    }

    private Survey() {
    }

    /** The corners that share a triangle with this one, the nearest first. */
    public static List<Corner> neighbors(Corner from, Collection<Corner> corners) {
        List<Corner> seen = seen(from, corners);
        Set<Corner> neighbors = new LinkedHashSet<>();
        for (Corner one : seen) {
            if (seen.stream().anyMatch(other -> closes(from, one, other))) {
                neighbors.add(one);
            }
        }
        return List.copyOf(neighbors);
    }

    /** True when the three make a triangle that a net can use. */
    public static boolean closes(Corner a, Corner b, Corner c) {
        return a.sees(b) && b.sees(c) && c.sees(a) && smallestAngle(a, b, c) >= LEAST_ANGLE - SAME;
    }

    /** What keeps a corner without neighbors from having them. */
    public static Gap gap(Corner from, Collection<Corner> corners) {
        List<Corner> seen = seen(from, corners);
        if (seen.size() < 2) {
            // Those of the same net that are just too far explain more than a count.
            return corners.stream().filter(other -> other.witness().equals(from.witness()) && !other.equals(from) && !seen.contains(other))
                    .mapToDouble(from::distanceTo).filter(distance -> distance > 0.0D && distance <= 2.0D * from.reach()).min().stream()
                    .mapToObj(distance -> new Gap(Problem.TOO_FAR, (int) Math.ceil(distance))).findFirst()
                    .orElse(new Gap(Problem.ALONE, 2 - seen.size()));
        }
        double best = -1.0D;
        double shortest = Double.MAX_VALUE;
        for (int i = 0; i < seen.size(); i++) {
            for (int j = i + 1; j < seen.size(); j++) {
                if (seen.get(i).sees(seen.get(j))) {
                    best = Math.max(best, smallestAngle(from, seen.get(i), seen.get(j)));
                } else {
                    shortest = Math.min(shortest, seen.get(i).distanceTo(seen.get(j)));
                }
            }
        }
        return best >= 0.0D ? new Gap(Problem.TOO_THIN, (int) Math.floor(best)) : new Gap(Problem.TOO_FAR, (int) Math.ceil(shortest));
    }

    /**
     * The neighbor that someone looks at.
     *
     * @param yaw as the game counts it: 0 to the south, 90 to the west
     */
    public static Optional<Corner> toward(Corner from, List<Corner> neighbors, double yaw) {
        double x = -Math.sin(Math.toRadians(yaw));
        double z = Math.cos(Math.toRadians(yaw));
        return neighbors.stream()
                .filter(corner -> along(from, corner, x, z) >= GAZE - SAME)
                .max(Comparator.comparingDouble(corner -> along(from, corner, x, z)));
    }

    /** The cosine between a direction and the way to a corner. */
    private static double along(Corner from, Corner to, double x, double z) {
        return ((to.x - from.x) * x + (to.z - from.z) * z) / from.distanceTo(to);
    }

    private static List<Corner> seen(Corner from, Collection<Corner> corners) {
        List<Corner> seen = new ArrayList<>(corners.stream().filter(from::sees).toList());
        seen.sort(Comparator.comparingDouble(from::distanceTo).thenComparingInt(Corner::x).thenComparingInt(Corner::z).thenComparingInt(Corner::y));
        return seen.subList(0, Math.min(seen.size(), NEAREST));
    }

    static double smallestAngle(Corner a, Corner b, Corner c) {
        return Math.min(angle(a, b, c), Math.min(angle(b, c, a), angle(c, a, b)));
    }

    /** The angle at the first corner, in degrees. */
    private static double angle(Corner at, Corner one, Corner other) {
        double cos = along(at, one, (other.x - at.x) / at.distanceTo(other), (other.z - at.z) / at.distanceTo(other));
        return Math.toDegrees(Math.acos(Math.max(-1.0D, Math.min(1.0D, cos))));
    }
}
