package com.mathmod.figure;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A regular figure drawn with chalk around an Anchor. Its corners are marked by hand and joined to the corner
 * {@code step} places ahead: 1 is a polygon or a circle, more is a star.
 */
public record ChalkFigure(int corners, int step, double radius) {
    public static final int MIN_CORNERS = 3;
    public static final int MAX_CORNERS = 8;
    /** Farthest corner from the Anchor, in blocks. */
    public static final int MAX_RADIUS = 8;
    /** Smaller stars fill the floor, so they cannot be told from polygons. */
    public static final int MIN_STAR_RADIUS = 3;
    /** How far a corner, or the side of a polygon, may be from its exact place, in blocks. */
    public static final double TOLERANCE = 1.0D;
    /** The lines of a star cross each other, so they must be straight: this only allows for the grid. */
    public static final double STAR_TOLERANCE = 0.6D;

    /** A drawn block, counted from the Anchor. */
    public record Cell(int x, int z) {
        public double distanceTo(double otherX, double otherZ) {
            return Math.hypot(x - otherX, z - otherZ);
        }

        boolean touches(Cell other) {
            return !equals(other) && Math.abs(x - other.x) <= 1 && Math.abs(z - other.z) <= 1;
        }
    }

    public enum Problem {
        /** No line has three marked corners. */
        NO_CORNERS,
        TOO_MANY_CORNERS,
        /** Ruler and compass cannot divide a turn in seven. */
        UNCONSTRUCTIBLE,
        TOO_LARGE,
        /** The corners are not at even angles and distances from the Anchor. */
        UNEVEN,
        /** Two corners that should be joined are not. */
        OPEN,
        /** Something is drawn that is not part of the figure. */
        STRAY
    }

    /** Either a figure, or what keeps the drawing from being one and where. */
    public record Reading(ChalkFigure figure, Problem problem, Cell where) {
        public boolean found() {
            return figure != null;
        }
    }

    /** Reads the smallest figure around the Anchor. Each group of touching blocks is read on its own. */
    public static Reading read(Set<Cell> drawn, Set<Cell> corners) {
        Reading best = new Reading(null, Problem.NO_CORNERS, null);
        int bestCorners = MIN_CORNERS - 1;
        for (Set<Cell> group : groups(drawn)) {
            List<Cell> marked = group.stream().filter(corners::contains).toList();
            if (marked.size() < MIN_CORNERS) {
                continue;
            }
            Reading reading = readGroup(group, marked);
            boolean better = reading.found()
                    ? !best.found() || reading.figure.radius < best.figure.radius
                    : !best.found() && marked.size() > bestCorners;
            if (better) {
                best = reading;
                bestCorners = marked.size();
            }
        }
        return best;
    }

    static Reading readGroup(Set<Cell> group, List<Cell> marked) {
        return readGroup(group, marked, false);
    }

    /** @param crooked true to also take corners at any angle and distance, with straight sides from each to the next one */
    static Reading readGroup(Set<Cell> group, List<Cell> marked, boolean crooked) {
        int count = marked.size();
        if (count > MAX_CORNERS) {
            return new Reading(null, Problem.TOO_MANY_CORNERS, null);
        }
        if (count == 7) {
            return new Reading(null, Problem.UNCONSTRUCTIBLE, null);
        }
        List<Cell> ring = new ArrayList<>(marked);
        ring.sort(Comparator.comparingDouble(cell -> Math.atan2(cell.z, cell.x)));
        Cell farthest = ring.stream().max(Comparator.comparingDouble(cell -> cell.distanceTo(0.0D, 0.0D))).orElseThrow();
        if (farthest.distanceTo(0.0D, 0.0D) > MAX_RADIUS + TOLERANCE) {
            return new Reading(null, Problem.TOO_LARGE, farthest);
        }
        double radius = ring.stream().mapToDouble(cell -> cell.distanceTo(0.0D, 0.0D)).average().orElseThrow();
        Cell uneven = worstCorner(ring, radius);
        if (uneven != null && crooked) {
            return join(group, ring, 1, radius, false).reading;
        }
        if (uneven != null) {
            return new Reading(null, Problem.UNEVEN, uneven);
        }
        // A star also joins its neighbours through the crossings, so the longest step is tried first.
        Attempt closest = null;
        for (int step = radius > MIN_STAR_RADIUS - 0.5D ? (count - 1) / 2 : 1; step >= 1; step--) {
            Attempt attempt = join(group, ring, step, radius, step == 1);
            if (closest == null || attempt.faults < closest.faults) {
                closest = attempt;
            }
        }
        return closest.reading;
    }

    /** What a drawing is with one step, and how many things are missing or left over. */
    private record Attempt(Reading reading, int faults) {
    }

    /** The corner farthest from its even place, or null when all of them are within the tolerance. */
    private static Cell worstCorner(List<Cell> ring, double radius) {
        double turn = Math.PI * 2.0D / ring.size();
        double phase = phase(ring);
        Cell worst = null;
        double error = TOLERANCE;
        for (int i = 0; i < ring.size(); i++) {
            double angle = phase + i * turn;
            double distance = ring.get(i).distanceTo(Math.cos(angle) * radius, Math.sin(angle) * radius);
            if (distance > error) {
                worst = ring.get(i);
                error = distance;
            }
        }
        return worst;
    }

    /** The turn of the first corner of an even figure that lies as near to all of these as it can. From the east to the south. */
    static double phase(List<Cell> ring) {
        double sin = 0.0D;
        double cos = 0.0D;
        for (int i = 0; i < ring.size(); i++) {
            double offset = Math.atan2(ring.get(i).z, ring.get(i).x) - Math.PI * 2.0D * i / ring.size();
            sin += Math.sin(offset);
            cos += Math.cos(offset);
        }
        return Math.atan2(sin, cos);
    }

    /** @param arc true when a side may also bend outwards, as a circle does */
    private static Attempt join(Set<Cell> group, List<Cell> ring, int step, double radius, boolean arc) {
        Set<Cell> left = new HashSet<>(group);
        ring.forEach(left::remove);
        Set<Cell> lines = Set.copyOf(left);
        Cell open = null;
        int faults = 0;
        for (int i = 0; i < ring.size(); i++) {
            Cell from = ring.get(i);
            Cell to = ring.get((i + step) % ring.size());
            Set<Cell> path = lines.stream().filter(cell -> follows(cell, from, to, step == 1 ? TOLERANCE : STAR_TOLERANCE, arc, radius)).collect(Collectors.toSet());
            left.removeAll(path);
            if (!joined(path, from, to)) {
                open = open == null ? from : open;
                faults++;
            }
        }
        if (open != null) {
            return new Attempt(new Reading(null, Problem.OPEN, open), faults + (left.isEmpty() ? 0 : 1));
        }
        return left.isEmpty()
                ? new Attempt(new Reading(new ChalkFigure(ring.size(), step, radius), null, null), 0)
                : new Attempt(new Reading(null, Problem.STRAY, left.iterator().next()), 1);
    }

    /** Whether a block is on the straight line between two corners or, for neighbours, between it and the arc. */
    private static boolean follows(Cell cell, Cell from, Cell to, double tolerance, boolean arc, double radius) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        double along = ((cell.x - from.x) * dx + (cell.z - from.z) * dz) / (dx * dx + dz * dz);
        double clamped = Math.max(0.0D, Math.min(1.0D, along));
        if (cell.distanceTo(from.x + dx * clamped, from.z + dz * clamped) <= tolerance) {
            return true;
        }
        double side = dx * (cell.z - from.z) - dz * (cell.x - from.x);
        double anchorSide = dx * -from.z - dz * -from.x;
        return arc && along >= 0.0D && along <= 1.0D && side * anchorSide < 0.0D
                && cell.distanceTo(0.0D, 0.0D) <= radius + TOLERANCE;
    }

    private static boolean joined(Set<Cell> path, Cell from, Cell to) {
        Deque<Cell> open = new ArrayDeque<>(List.of(from));
        Set<Cell> left = new HashSet<>(path);
        while (!open.isEmpty()) {
            Cell cell = open.poll();
            if (cell.touches(to)) {
                return true;
            }
            left.removeIf(next -> next.touches(cell) && open.add(next));
        }
        return false;
    }

    public static List<Set<Cell>> groups(Set<Cell> drawn) {
        List<Set<Cell>> groups = new ArrayList<>();
        Set<Cell> left = new HashSet<>(drawn);
        while (!left.isEmpty()) {
            Cell first = left.iterator().next();
            left.remove(first);
            Set<Cell> group = new HashSet<>();
            Deque<Cell> open = new ArrayDeque<>(List.of(first));
            while (!open.isEmpty()) {
                Cell cell = open.poll();
                group.add(cell);
                left.removeIf(next -> next.touches(cell) && open.add(next));
            }
            groups.add(group);
        }
        return groups;
    }
}
