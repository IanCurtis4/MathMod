package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A drawing as pixels on the floor, sixteen to a block and on the same grid as the block textures. */
public final class DrawnPixels {
    public static final int BLOCK = 16;
    /** Pixels from the middle of the Anchor to the end of the floor, along each axis. */
    private static final int REACH = (int) (ChalkDrawing.REACH * BLOCK);
    private static final int WIDTH = REACH * 2;
    /** Chalk is two pixels wide. */
    private static final double HALF_WIDTH = 1.0D / BLOCK + Spot.SAME;
    private static final double STEP = 0.5D / BLOCK;
    private static final int DASH = 3;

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

    private DrawnPixels() {
    }

    public static List<Run> chalk(List<Stroke> strokes) {
        BitSet pixels = new BitSet(WIDTH * WIDTH);
        strokes.stream().filter(stroke -> !stroke.guide()).forEach(stroke -> addChalk(pixels, stroke));
        return runs(pixels);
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

    private static void addChalk(BitSet pixels, Stroke stroke) {
        for (Spot spot : along(stroke)) {
            int x = pixelOf(spot.x());
            int z = pixelOf(spot.z());
            for (int nearX = x - 1; nearX <= x + 1; nearX++) {
                for (int nearZ = z - 1; nearZ <= z + 1; nearZ++) {
                    if (stroke.distanceTo(new Spot((nearX + 0.5D) / BLOCK, (nearZ + 0.5D) / BLOCK)) <= HALF_WIDTH) {
                        add(pixels, nearX, nearZ);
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
                add(pixels, pixelOf(spots.get(i).x() + Spot.SAME), pixelOf(spots.get(i).z() + Spot.SAME));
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

    private static void add(BitSet pixels, int x, int z) {
        if (x >= -REACH && x < REACH && z >= -REACH && z < REACH) {
            pixels.set((z + REACH) * WIDTH + x + REACH);
        }
    }

    private static List<Run> runs(BitSet pixels) {
        List<Run> runs = new ArrayList<>();
        for (int start = pixels.nextSetBit(0); start >= 0; ) {
            int x = start % WIDTH - REACH;
            int free = Math.min(pixels.nextClearBit(start) - start, BLOCK - Math.floorMod(x + BLOCK / 2, BLOCK));
            runs.add(new Run(x, start / WIDTH - REACH, free));
            start = pixels.nextSetBit(start + free);
        }
        return List.copyOf(runs);
    }
}
