package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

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
    private static final int LONG_DASH = 5;
    /** Pixels from a spot to the ring around its symbol, to the second ring, and to the dots. */
    private static final int RING = 14;
    private static final int SECOND_RING = 18;
    private static final int DOTS = 11;
    /** Room for a symbol without a ring. */
    private static final int BARE = 8;

    /** A row of pixels of one colour inside one block, from the west to the east, counted from the middle of the Anchor. */
    public record Run(int x, int z, int length, ChalkColor color) {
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
        if (drawing.extent() > ChalkDrawing.REACH) {
            return far(drawing.strokes());
        }
        ChalkColor[] pixels = new ChalkColor[WIDTH * WIDTH];
        drawing.strokes().stream().filter(stroke -> !stroke.guide()).forEach(stroke -> addChalk(pixels, stroke));
        drawing.marks().forEach(mark -> clear(pixels, mark.spot(), room(drawing, mark)));
        drawing.marks().forEach(mark -> rings(drawing, mark).forEach(radius -> addRing(pixels, mark.spot(), radius, ringColor(drawing, mark.spot()))));
        return runs(pixels);
    }

    /** The colour of the last line that reaches the spot, because symbols answer for lines. What is round only counts without any. */
    private static ChalkColor ringColor(ChalkDrawing drawing, Spot spot) {
        return drawing.strokes().stream()
                .filter(stroke -> !stroke.guide() && stroke.distanceTo(spot) < Spot.SAME)
                .reduce((one, other) -> one instanceof Stroke.Line && !(other instanceof Stroke.Line) ? one : other)
                .map(Stroke::color).orElse(ChalkColor.WHITE);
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
        ChalkColor[] pixels = new ChalkColor[WIDTH * WIDTH];
        strokes.stream().filter(Stroke::guide).forEach(stroke -> addGuide(pixels, stroke));
        return runs(pixels);
    }

    /** As wide as chalk, and dashed: what is still to be traced. */
    public static List<Run> dashed(List<Stroke> strokes) {
        ChalkColor[] pixels = new ChalkColor[WIDTH * WIDTH];
        for (Stroke stroke : strokes) {
            List<Spot> spots = along(stroke);
            for (int i = 0; i < spots.size(); i++) {
                if ((int) (i * STEP * BLOCK) % (LONG_DASH + DASH) < LONG_DASH) {
                    // The corner between four pixels that is nearest, so that both sides get one.
                    int x = center(spots.get(i).x());
                    int z = center(spots.get(i).z());
                    for (int side = 0; side < 4; side++) {
                        add(pixels, x - side % 2, z - side / 2, REACH, ChalkColor.WHITE);
                    }
                }
            }
        }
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
        ChalkColor[] pixels = new ChalkColor[WIDTH * WIDTH];
        forDisc(mark.spot(), mark.sign().starts() ? SECOND_RING : mark.sign().group() == Sign.Group.TURN ? BARE : RING,
                (x, z) -> add(pixels, x, z, EDGE, ChalkColor.WHITE));
        Set<Cell> cells = new LinkedHashSet<>();
        runs(pixels).forEach(run -> cells.add(run.cell()));
        return cells;
    }

    /** True for the symbol that a figure is read from. What a push reads from the place is only a number. */
    static boolean startsAt(ChalkDrawing drawing, Mark mark) {
        if (!mark.sign().ofPlace()) {
            return mark.sign().starts();
        }
        ChalkDrawing rest = FallLine.in(Luck.in(drawing).rest()).rest();
        return mark.sign().starts() && rest.marks().contains(mark) && !CircleReading.readsPlace(rest) && !CircleReading.chorded(rest);
    }

    /** None on the Anchor, which covers the floor, nor on a turn, which marks a circle, nor inside a circle drawn around the spot. */
    private static List<Integer> rings(ChalkDrawing drawing, Mark mark) {
        if (mark.spot().same(Spot.CENTER) || mark.sign().group() == Sign.Group.TURN) {
            return List.of();
        }
        if (startsAt(drawing, mark)) {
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

    private static void clear(ChalkColor[] pixels, Spot spot, double radius) {
        forDisc(spot, radius, (x, z) -> pixels[index(x, z)] = null);
    }

    private static void addRing(ChalkColor[] pixels, Spot spot, int radius, ChalkColor color) {
        BitSet inside = new BitSet(WIDTH * WIDTH);
        forDisc(spot, radius - 0.5D, (x, z) -> inside.set(index(x, z)));
        forDisc(spot, radius + 0.5D, (x, z) -> {
            if (!inside.get(index(x, z))) {
                add(pixels, x, z, EDGE, color);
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

    private static void addChalk(ChalkColor[] pixels, Stroke stroke) {
        forChalk(stroke, (x, z) -> add(pixels, x, z, REACH, stroke.color()));
    }

    /** The sides of a figure between Anchors, which go past the floor of a drawing. Whole drawings stand there, and no symbols. */
    private static List<Run> far(List<Stroke> strokes) {
        TreeMap<Integer, TreeMap<Integer, ChalkColor>> rows = new TreeMap<>();
        strokes.stream().filter(stroke -> !stroke.guide()).forEach(stroke ->
                forChalk(stroke, (x, z) -> rows.computeIfAbsent(z, any -> new TreeMap<>()).put(x, stroke.color())));
        List<Run> runs = new ArrayList<>();
        rows.forEach((z, row) -> {
            Run last = null;
            for (Map.Entry<Integer, ChalkColor> pixel : row.entrySet()) {
                int x = pixel.getKey();
                boolean longer = last != null && last.x() + last.length() == x && last.color() == pixel.getValue() && blockOf(last.x()) == blockOf(x);
                if (last != null && !longer) {
                    runs.add(last);
                }
                last = longer ? new Run(last.x(), z, last.length() + 1, last.color()) : new Run(x, z, 1, pixel.getValue());
            }
            runs.add(last);
        });
        return List.copyOf(runs);
    }

    private static void forChalk(Stroke stroke, Pixel pixel) {
        List<Spot> along = along(stroke);
        if (stroke instanceof Stroke.Bend bend) {
            // To measure from a pixel to all of a curve would take long, and the nearest part is the one at hand.
            for (int i = bend.curve().closed() ? 0 : 1; i < along.size(); i++) {
                forChalk(new Stroke.Line(along.get(i == 0 ? along.size() - 1 : i - 1), along.get(i), false), List.of(along.get(i)), pixel);
            }
            return;
        }
        forChalk(stroke, along, pixel);
    }

    private static void forChalk(Stroke stroke, List<Spot> along, Pixel pixel) {
        for (Spot spot : along) {
            int x = pixelOf(spot.x());
            int z = pixelOf(spot.z());
            for (int nearX = x - 1; nearX <= x + 1; nearX++) {
                for (int nearZ = z - 1; nearZ <= z + 1; nearZ++) {
                    if (stroke.distanceTo(new Spot((nearX + 0.5D) / BLOCK, (nearZ + 0.5D) / BLOCK)) <= HALF_WIDTH) {
                        pixel.at(nearX, nearZ);
                    }
                }
            }
        }
    }

    private static void addGuide(ChalkColor[] pixels, Stroke stroke) {
        List<Spot> spots = along(stroke);
        for (int i = 0; i < spots.size(); i++) {
            if ((int) (i * STEP * BLOCK) / DASH % 2 == 0) {
                // The slack keeps a guide on the edge between two rows of pixels in one of them.
                add(pixels, pixelOf(spots.get(i).x() + Spot.SAME), pixelOf(spots.get(i).z() + Spot.SAME), REACH, stroke.color());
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
            case Stroke.Bend bend -> spots.addAll(bend.curve().trace().along(STEP));
        }
        return spots;
    }

    private static int pixelOf(double blocks) {
        return (int) Math.floor(blocks * BLOCK);
    }

    private static int blockOf(int pixel) {
        return Math.floorDiv(pixel + BLOCK / 2, BLOCK);
    }

    private static void add(ChalkColor[] pixels, int x, int z, int reach, ChalkColor color) {
        if (x >= -reach && x < reach && z >= -reach && z < reach) {
            pixels[index(x, z)] = color;
        }
    }

    private static int index(int x, int z) {
        return (z + EDGE) * WIDTH + x + EDGE;
    }

    private static List<Run> runs(ChalkColor[] pixels) {
        List<Run> runs = new ArrayList<>();
        for (int start = 0; start < pixels.length; ) {
            int x = start % WIDTH - EDGE;
            int block = BLOCK - Math.floorMod(x + BLOCK / 2, BLOCK);
            int length = 1;
            while (length < block && pixels[start + length] == pixels[start]) {
                length++;
            }
            if (pixels[start] != null) {
                runs.add(new Run(x, start / WIDTH - EDGE, length, pixels[start]));
            }
            start += length;
        }
        return List.copyOf(runs);
    }
}
