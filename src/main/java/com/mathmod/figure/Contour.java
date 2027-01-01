package com.mathmod.figure;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Curve.Turn;
import com.mathmod.drawing.Rolling;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.figure.ChalkFigure.Cell;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A closed line of chalk blocks that a hand drew, and the wheels that come nearest to it. Each wheel turns on the rim of the one
 * before it. Going around the line at one pace, the part of it that turns as often as a wheel is how large that wheel has to be,
 * so each wheel is found by itself, and one more never changes those that are there.
 *
 * @param line the blocks in their order, once around
 * @param middle what all wheels turn around
 * @param turns every wheel, the largest first
 */
public record Contour(List<Cell> line, Spot middle, List<Turn> turns) {
    /** Blocks from the Anchor at which a line still counts. */
    public static final int REACH = (int) ChalkDrawing.UNITS;
    /** A smaller room has no shape to speak of. */
    private static final int LEAST_LINE = 8;
    /** How often a wheel turns at most. Faster ones would only draw the edges of the blocks. */
    private static final int FASTEST = 16;
    /** A smaller wheel moves the chalk less than chalk is wide. */
    private static final double LEAST_WHEEL = 0.05D;
    private static final int LOOKS = 512;
    /** Clockwise from the north. */
    private static final int[][] AROUND = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};

    /** Why a line has no wheels. */
    public enum Problem { OPEN, TWO_ROOMS, TOO_SMALL }

    /** @param contour the line, or {@code null} when there is a problem */
    public record Read(Contour contour, Problem problem) {
    }

    /** The line that one of its blocks belongs to. Ends that lead nowhere do not count. */
    public static Read of(Set<Cell> drawn, Cell start) {
        Set<Cell> line = spread(start, drawn, true);
        Set<Cell> inside = new HashSet<>();
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                Cell cell = new Cell(x, z);
                if (!line.contains(cell)) {
                    inside.add(cell);
                }
            }
        }
        // The air outside goes all around the line, one block past the farthest one.
        Set<Cell> air = new HashSet<>(inside);
        for (int i = -REACH - 1; i <= REACH + 1; i++) {
            air.addAll(List.of(new Cell(i, -REACH - 1), new Cell(i, REACH + 1), new Cell(-REACH - 1, i), new Cell(REACH + 1, i)));
        }
        inside.removeAll(spread(new Cell(-REACH - 1, -REACH - 1), air, false));
        if (inside.isEmpty()) {
            return new Read(null, Problem.OPEN);
        }
        if (spread(inside.iterator().next(), inside, false).size() < inside.size()) {
            return new Read(null, Problem.TWO_ROOMS);
        }
        Set<Cell> full = new HashSet<>(inside);
        line.stream().filter(cell -> Arrays.stream(AROUND).anyMatch(way -> inside.contains(new Cell(cell.x() + way[0], cell.z() + way[1])))).forEach(full::add);
        List<Cell> way = edge(full);
        return way.size() < LEAST_LINE ? new Read(null, Problem.TOO_SMALL) : new Read(of(way), null);
    }

    /** Every line among these blocks that has wheels. */
    public static List<Contour> all(Set<Cell> drawn) {
        Set<Cell> left = new HashSet<>(drawn);
        List<Contour> found = new ArrayList<>();
        while (!left.isEmpty()) {
            Cell start = left.iterator().next();
            Read read = of(left, start);
            if (read.contour() != null) {
                found.add(read.contour());
            }
            left.removeAll(spread(start, left, true));
        }
        return found;
    }

    private static Set<Cell> spread(Cell start, Set<Cell> among, boolean corners) {
        Set<Cell> found = new HashSet<>(Set.of(start));
        Deque<Cell> open = new ArrayDeque<>(found);
        while (!open.isEmpty()) {
            Cell cell = open.pop();
            for (int i = 0; i < AROUND.length; i += corners ? 1 : 2) {
                Cell next = new Cell(cell.x() + AROUND[i][0], cell.z() + AROUND[i][1]);
                if (among.contains(next) && found.add(next)) {
                    open.push(next);
                }
            }
        }
        return found;
    }

    /** Around a full shape with a hand on its edge, clockwise. */
    private static List<Cell> edge(Set<Cell> full) {
        Cell first = full.stream().min(Comparator.comparingInt(Cell::z).thenComparingInt(Cell::x)).orElseThrow();
        List<Cell> way = new ArrayList<>();
        Cell here = first;
        // Nothing is north of the first one, nor west of it in its row.
        int looks = 0;
        int firstLook = -1;
        do {
            int next = -1;
            for (int i = 0; i < AROUND.length && next < 0; i++) {
                int look = (looks + i) % AROUND.length;
                next = full.contains(new Cell(here.x() + AROUND[look][0], here.z() + AROUND[look][1])) ? look : -1;
            }
            if (here.equals(first) && next == firstLook) {
                break;
            }
            firstLook = firstLook < 0 ? next : firstLook;
            way.add(here);
            here = new Cell(here.x() + AROUND[next][0], here.z() + AROUND[next][1]);
            // Back to the last place that was empty, and on from there.
            looks = (next + (next % 2 == 0 ? 6 : 5)) % AROUND.length;
        } while (way.size() < 4 * full.size());
        return way;
    }

    private static Contour of(List<Cell> way) {
        double[] until = new double[way.size() + 1];
        for (int i = 0; i < way.size(); i++) {
            until[i + 1] = until[i] + spot(way, i).distanceTo(spot(way, i + 1));
        }
        Spot[] places = new Spot[LOOKS];
        int part = 0;
        for (int i = 0; i < LOOKS; i++) {
            double length = until[way.size()] * i / LOOKS;
            while (until[part + 1] < length) {
                part++;
            }
            places[i] = spot(way, part).toward(spot(way, part + 1), (length - until[part]) / (until[part + 1] - until[part]));
        }
        List<Turn> turns = new ArrayList<>();
        for (int speed = -FASTEST; speed <= FASTEST; speed++) {
            if (speed != 0) {
                turns.add(new Turn(speed, arm(places, speed)));
            }
        }
        turns.removeIf(turn -> turn.size() < LEAST_WHEEL);
        turns.sort(Comparator.comparingDouble(Turn::size).reversed());
        return new Contour(List.copyOf(way), arm(places, 0), List.copyOf(turns.subList(0, Math.min(turns.size(), Curve.Wheels.MOST_TURNS))));
    }

    private static Spot spot(List<Cell> way, int index) {
        Cell cell = way.get(index % way.size());
        return new Spot(cell.x(), cell.z());
    }

    /** What is left of the line, on the average, when the floor turns back as often as the wheel goes around. */
    private static Spot arm(Spot[] places, int speed) {
        double x = 0.0D;
        double z = 0.0D;
        for (int i = 0; i < places.length; i++) {
            double angle = -2.0D * Math.PI * speed * i / places.length;
            x += places[i].x() * Math.cos(angle) - places[i].z() * Math.sin(angle);
            z += places[i].x() * Math.sin(angle) + places[i].z() * Math.cos(angle);
        }
        return new Spot(x / places.length, z / places.length);
    }

    /** How many wheels still help. */
    public int most() {
        return turns.size();
    }

    /** What so many wheels draw. */
    public Stroke stroke(int wheels, boolean guide, ChalkColor color, boolean waxed) {
        return Rolling.stroke(middle, turns.subList(0, Math.clamp(wheels, 1, most())), guide, color, waxed);
    }

    /** The middle of each wheel at a moment, from 0 to 1, and then the chalk. */
    public List<Spot> arms(int wheels, double moment) {
        List<Spot> spots = new ArrayList<>(List.of(middle));
        for (Turn turn : turns.subList(0, Math.clamp(wheels, 1, most()))) {
            spots.add(turn.from(spots.getLast(), moment));
        }
        return spots;
    }

    /** The block that is farthest from a stroke. */
    public Spot worst(Stroke stroke) {
        return line.stream().map(cell -> new Spot(cell.x(), cell.z())).max(Comparator.comparingDouble(stroke::distanceTo)).orElseThrow();
    }

    /** How far the line is from a stroke where it is farthest, in blocks. */
    public double error(Stroke stroke) {
        return stroke.distanceTo(worst(stroke));
    }

    /** True when a stroke is what some number of these wheels draws. */
    public Optional<Integer> wheels(Stroke stroke) {
        for (int wheels = 1; wheels <= most(); wheels++) {
            Stroke mine = stroke(wheels, false, ChalkColor.WHITE, false);
            if (mine instanceof Stroke.Bend one && stroke instanceof Stroke.Bend other ? one.curve().same(other.curve())
                    : mine instanceof Stroke.Circle circle && stroke instanceof Stroke.Circle drawn && circle.center().same(drawn.center()) && Math.abs(circle.radius() - drawn.radius()) < Spot.SAME) {
                return Optional.of(wheels);
            }
        }
        return Optional.empty();
    }
}
