package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A drawing as pixels on the floor, sixteen to a block and on the same grid as the block textures. */
public final class DrawnPixels {
    public static final int BLOCK = 16;
    /** Blocks from the Anchor to the last ones that chalk can touch: the ring of a symbol goes past the end of the strokes. */
    public static final int CELLS = (int) Math.ceil(ChalkDrawing.REACH);
    /** Pixels from the middle of the Anchor to the end of the strokes, along each axis. */
    private static final int REACH = (int) (ChalkDrawing.REACH * BLOCK);
    private static final int EDGE = CELLS * BLOCK + BLOCK / 2;
    private static final int WIDTH = EDGE * 2;
    /** Chalk is two pixels wide. */
    private static final double HALF_WIDTH = 1.0D / BLOCK + Spot.SAME;
    private static final double STEP = 0.5D / BLOCK;
    private static final int DASH = 3;
    /** Pixels from a spot to the ring around its symbol, to the second ring, and to the dots. */
    private static final int RING = 14;
    private static final int SECOND_RING = 18;
    private static final int DOTS = 11;
    /** Room for a symbol without a ring. */
    private static final int BARE = 8;

    /** A row of pixels inside one block, from the west to the east, counted from the middle of the Anchor. */
    public record Run(int x, int z, int length) {
        public Cell cell() {
            return new Cell(blockOf(x), blockOf(z));
        }

        /** Where the run starts inside its block. */
        public int column() {
            return Math.floorMod(x + BLOCK / 2, BLOCK);
        }

        public int row() {
            return Math.floorMod(z + BLOCK / 2, BLOCK);
        }
    }

    /** A block of the floor, counted from the Anchor. */
    public record Cell(int x, int z) {
    }

    /** The first of the two by two pixels of a dot, counted from the middle of the Anchor. */
    public record Dot(int x, int z, boolean filled) {
    }

    private DrawnPixels() {
    }

    public static List<Run> chalk(List<Stroke> strokes) {
        return chalk(new ChalkDrawing(strokes, List.of()));
    }

    /** The strokes, which stop short of every symbol, and the rings around the symbols. */
    public static List<Run> chalk(ChalkDrawing drawing) {
        BitSet pixels = new BitSet(WIDTH * WIDTH);
        drawing.strokes().stream().filter(stroke -> !stroke.guide()).forEach(stroke -> addChalk(pixels, stroke));
        drawing.marks().forEach(mark -> clear(pixels, mark.spot(), room(drawing, mark)));
        drawing.marks().forEach(mark -> rings(drawing, mark).forEach(radius -> addRing(pixels, mark.spot(), radius)));
        return runs(pixels);
    }

    /** Where the dots of a symbol go, clockwise from north. A symbol with no dots has none, empty ones included. */
    public static List<Dot> dots(Mark mark) {
        List<Dot> dots = new ArrayList<>();
        for (int i = 0; i < Mark.MOST_DOTS && mark.dots() > 0; i++) {
            Spot spot = Spot.CENTER.at(DOTS, Math.PI * 2.0D * (i + 0.5D) / Mark.MOST_DOTS);
            dots.add(new Dot(center(mark.spot().x()) + (int) Math.round(spot.x()) - 1,
                    center(mark.spot().z()) + (int) Math.round(spot.z()) - 1, i < mark.dots()));
        }
        return List.copyOf(dots);
    }

    /** The edge between two pixels that is nearest to a place, where a symbol has its middle. */
    public static int center(double blocks) {
        return (int) Math.round(blocks * BLOCK);
    }

    /** One pixel wide and dashed. A straight guide runs to the end of the floor. */
    public static List<Run> guides(List<Stroke> strokes) {
        BitSet pixels = new BitSet(WIDTH * WIDTH);
        strokes.stream().filter(Stroke::guide).forEach(stroke -> addGuide(pixels, stroke));
        return runs(pixels);
    }

    /** The blocks that a chalk stroke lies on. */
    public static Set<Cell> cells(Stroke stroke) {
        Set<Cell> cells = new LinkedHashSet<>();
        chalk(List.of(stroke)).forEach(run -> cells.add(run.cell()));
        return cells;
    }

    /** The blocks under a symbol and its rings. */
    public static Set<Cell> cells(Mark mark) {
        if (mark.spot().same(Spot.CENTER)) {
            // It is on the Anchor itself.
            return Set.of(new Cell(0, 0));
        }
        BitSet pixels = new BitSet(WIDTH * WIDTH);
        forDisc(mark.spot(), mark.sign().starts() ? SECOND_RING : mark.sign().group() == Sign.Group.TURN ? BARE : RING,
                (x, z) -> add(pixels, x, z, EDGE));
        Set<Cell> cells = new LinkedHashSet<>();
        runs(pixels).forEach(run -> cells.add(run.cell()));
        return cells;
    }

    /** None on the Anchor, which covers the floor, nor on a turn, which marks a circle, nor inside a circle drawn around the spot. */
    private static List<Integer> rings(ChalkDrawing drawing, Mark mark) {
        if (mark.spot().same(Spot.CENTER) || mark.sign().group() == Sign.Group.TURN) {
            return List.of();
        }
        if (mark.sign().starts()) {
            return List.of(RING, SECOND_RING);
        }
        return around(drawing, mark.spot()) < Double.POSITIVE_INFINITY ? List.of() : List.of(RING);
    }

    /** Pixels around a symbol that the strokes leave free. */
    private static double room(ChalkDrawing drawing, Mark mark) {
        if (mark.spot().same(Spot.CENTER)) {
            return 0.0D;
        }
        List<Integer> rings = rings(drawing, mark);
        return !rings.isEmpty() ? rings.getLast() + 2.0D
                : mark.sign().group() == Sign.Group.TURN ? BARE : Math.min(RING - 1.0D, around(drawing, mark.spot()) * BLOCK - 2.0D);
    }

    /** The radius of the smallest circle in chalk around a spot. */
    private static double around(ChalkDrawing drawing, Spot spot) {
        return DrawnFigures.circles(drawing, spot).stream().mapToDouble(Stroke.Circle::radius).min().orElse(Double.POSITIVE_INFINITY);
    }

    private static void clear(BitSet pixels, Spot spot, double radius) {
        forDisc(spot, radius, (x, z) -> pixels.clear(index(x, z)));
    }

    private static void addRing(BitSet pixels, Spot spot, int radius) {
        BitSet inside = new BitSet(WIDTH * WIDTH);
        forDisc(spot, radius - 0.5D, (x, z) -> inside.set(index(x, z)));
        forDisc(spot, radius + 0.5D, (x, z) -> {
            if (!inside.get(index(x, z))) {
                add(pixels, x, z, EDGE);
            }
        });
    }

    private interface Pixel {
        void at(int x, int z);
    }

    /** Every pixel that is on the floor and has its middle inside a disc. */
    private static void forDisc(Spot spot, double radius, Pixel pixel) {
        int size = (int) Math.ceil(radius);
        for (int z = -size; z < size; z++) {
            for (int x = -size; x < size; x++) {
                int atX = center(spot.x()) + x;
                int atZ = center(spot.z()) + z;
                if (Math.hypot(x + 0.5D, z + 0.5D) < radius && Math.max(Math.abs(atX + 0.5D), Math.abs(atZ + 0.5D)) < EDGE) {
                    pixel.at(atX, atZ);
                }
            }
        }
    }

    private static void addChalk(BitSet pixels, Stroke stroke) {
        for (Spot spot : along(stroke)) {
            int x = pixelOf(spot.x());
            int z = pixelOf(spot.z());
            for (int nearX = x - 1; nearX <= x + 1; nearX++) {
                for (int nearZ = z - 1; nearZ <= z + 1; nearZ++) {
                    if (stroke.distanceTo(new Spot((nearX + 0.5D) / BLOCK, (nearZ + 0.5D) / BLOCK)) <= HALF_WIDTH) {
                        add(pixels, nearX, nearZ, REACH);
                    }
                }
            }
        }
    }

    private static void addGuide(BitSet pixels, Stroke stroke) {
        List<Spot> spots = along(stroke);
        for (int i = 0; i < spots.size(); i++) {
            if ((int) (i * STEP * BLOCK) / DASH % 2 == 0) {
                // The slack keeps a guide on the edge between two rows of pixels in one of them.
                add(pixels, pixelOf(spots.get(i).x() + Spot.SAME), pixelOf(spots.get(i).z() + Spot.SAME), REACH);
            }
        }
    }

    private static List<Spot> along(Stroke stroke) {
        List<Spot> spots = new ArrayList<>();
        switch (stroke) {
            case Stroke.Line line when line.guide() -> {
                Spot middle = line.foot(Spot.CENTER);
                double half = ChalkDrawing.REACH * Math.sqrt(2.0D);
                double dx = (line.to().x() - line.from().x()) / line.length();
                double dz = (line.to().z() - line.from().z()) / line.length();
                for (double at = -half; at <= half; at += STEP) {
                    spots.add(new Spot(middle.x() + dx * at, middle.z() + dz * at));
                }
            }
            case Stroke.Line line -> {
                int steps = (int) Math.ceil(line.length() / STEP);
                for (int i = 0; i <= steps; i++) {
                    spots.add(line.from().toward(line.to(), (double) i / steps));
                }
            }
            case Stroke.Circle circle -> {
                int steps = (int) Math.ceil(circle.length() / STEP);
                for (int i = 0; i < steps; i++) {
                    spots.add(circle.center().at(circle.radius(), Math.PI * 2.0D * i / steps));
                }
            }
        }
        return spots;
    }

    private static int pixelOf(double blocks) {
        return (int) Math.floor(blocks * BLOCK);
    }

    private static int blockOf(int pixel) {
        return Math.floorDiv(pixel + BLOCK / 2, BLOCK);
    }

    private static void add(BitSet pixels, int x, int z, int reach) {
        if (x >= -reach && x < reach && z >= -reach && z < reach) {
            pixels.set(index(x, z));
        }
    }

    private static int index(int x, int z) {
        return (z + EDGE) * WIDTH + x + EDGE;
    }

    private static List<Run> runs(BitSet pixels) {
        List<Run> runs = new ArrayList<>();
        for (int start = pixels.nextSetBit(0); start >= 0; ) {
            int x = start % WIDTH - EDGE;
            int free = Math.min(pixels.nextClearBit(start) - start, BLOCK - Math.floorMod(x + BLOCK / 2, BLOCK));
            runs.add(new Run(x, start / WIDTH - EDGE, free));
            start = pixels.nextSetBit(start + free);
        }
        return List.copyOf(runs);
    }
}
