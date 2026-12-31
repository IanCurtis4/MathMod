package com.mathmod.cipher;

import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Spot;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The drawing of a Cipher: seven by seven pixels, with the north at the top. The one in the middle is the Anchor, so it is
 * always there. On the floor each of the others is a block of chalk.
 *
 * @param mask one bit for each pixel, row by row
 */
public record CipherPixels(long mask) {
    public static final int SIZE = 7;
    /** Pixels from the middle to an edge. */
    public static final int HALF = SIZE / 2;
    private static final int ALL = SIZE * SIZE;
    /** The pixel in the middle and no other. */
    public static final CipherPixels EMPTY = new CipherPixels(0L);
    private static final char FULL = '#';
    private static final char BLANK = '.';
    /** A pixel this far from a line still belongs to it, in pixels. */
    private static final double NEAR = 0.75D;
    /** A place of a line this far from every pixel is a hole in it. */
    private static final double HOLE = 0.95D;
    private static final int[] FIGURES = {3, 4, 5, 6, 8, 24};
    private static final int TURNS = 12;
    private static final int STEPS = 6;

    /** Written as seven rows, so that a person can read it in a file. */
    public static final Codec<CipherPixels> CODEC = Codec.STRING.listOf().comapFlatMap(CipherPixels::parse, CipherPixels::rows);

    /** A pixel, counted from the middle. */
    public record Pixel(int x, int z) {
        public Spot spot() {
            return new Spot(x, z);
        }
    }

    public CipherPixels {
        mask = mask & ((1L << ALL) - 1L) | bit(0, 0);
    }

    private static long bit(int x, int z) {
        return 1L << (z + HALF) * SIZE + x + HALF;
    }

    public static boolean inside(int x, int z) {
        return Math.abs(x) <= HALF && Math.abs(z) <= HALF;
    }

    public boolean has(int x, int z) {
        return inside(x, z) && (mask & bit(x, z)) != 0L;
    }

    public CipherPixels with(int x, int z, boolean full) {
        return !inside(x, z) ? this : new CipherPixels(full ? mask | bit(x, z) : mask & ~bit(x, z));
    }

    /** The same drawing after so many quarters of a turn, clockwise. */
    public CipherPixels turned(int quarters) {
        CipherPixels turned = this;
        for (int i = Math.floorMod(quarters, 4); i > 0; i--) {
            CipherPixels next = EMPTY;
            for (Pixel pixel : turned.pixels()) {
                next = next.with(-pixel.z(), pixel.x(), true);
            }
            turned = next;
        }
        return turned;
    }

    /** With the one in the middle. */
    public int count() {
        return Long.bitCount(mask);
    }

    /** The blocks of chalk that it takes on the floor. */
    public int blocks() {
        return count() - 1;
    }

    /** How many pixels are full in only one of the two. */
    public int difference(CipherPixels other) {
        return Long.bitCount(mask ^ other.mask);
    }

    /** All but the one in the middle, row by row. */
    public List<Pixel> pixels() {
        List<Pixel> pixels = new ArrayList<>();
        for (int z = -HALF; z <= HALF; z++) {
            for (int x = -HALF; x <= HALF; x++) {
                if (has(x, z) && (x != 0 || z != 0)) {
                    pixels.add(new Pixel(x, z));
                }
            }
        }
        return pixels;
    }

    /** The first pixel that is full in only one of the two. */
    public Optional<Pixel> wrong(CipherPixels meant) {
        return new CipherPixels(mask ^ meant.mask).pixels().stream().findFirst();
    }

    /** Pixels beside each other, as the symbol of a value of the place has them. */
    public List<PlaceGlyph.Row> runs() {
        List<PlaceGlyph.Row> runs = new ArrayList<>();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int from = x;
                while (x < SIZE && has(x - HALF, y - HALF)) {
                    x++;
                }
                if (x > from) {
                    runs.add(new PlaceGlyph.Row(from, y, x - from));
                }
            }
        }
        return runs;
    }

    /** True for one even figure or circle around the Anchor and nothing else, which chalk already reads as something. */
    public boolean readsAsFigure() {
        List<Pixel> line = pixels();
        double farthest = line.stream().mapToDouble(pixel -> pixel.spot().distanceTo(Spot.CENTER)).max().orElse(0.0D);
        for (int corners : FIGURES) {
            for (int turn = 0; turn < TURNS; turn++) {
                for (double radius = farthest - 1.0D; radius <= farthest + 0.5D; radius += 0.25D) {
                    if (radius >= 1.0D && traces(line, corners, Math.PI * 2.0D * turn / TURNS / corners, radius)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean traces(List<Pixel> line, int corners, double first, double radius) {
        boolean[] near = new boolean[line.size()];
        for (int side = 0; side < corners; side++) {
            Spot from = Spot.CENTER.at(radius, first + Math.PI * 2.0D * side / corners);
            Spot to = Spot.CENTER.at(radius, first + Math.PI * 2.0D * (side + 1) / corners);
            for (int step = 0; step < STEPS; step++) {
                Spot place = from.toward(to, step / (double) STEPS);
                boolean drawn = false;
                for (int i = 0; i < near.length; i++) {
                    double distance = line.get(i).spot().distanceTo(place);
                    near[i] |= distance <= NEAR;
                    drawn |= distance <= HOLE;
                }
                if (!drawn) {
                    return false;
                }
            }
        }
        for (boolean belongs : near) {
            if (!belongs) {
                return false;
            }
        }
        return true;
    }

    public List<String> rows() {
        List<String> rows = new ArrayList<>();
        for (int z = -HALF; z <= HALF; z++) {
            StringBuilder row = new StringBuilder();
            for (int x = -HALF; x <= HALF; x++) {
                row.append(has(x, z) ? FULL : BLANK);
            }
            rows.add(row.toString());
        }
        return rows;
    }

    public static DataResult<CipherPixels> parse(List<String> rows) {
        if (rows.size() != SIZE || rows.stream().anyMatch(row -> !row.matches("[#.]{" + SIZE + "}"))) {
            return DataResult.error(() -> "A Cipher has " + SIZE + " rows of " + SIZE + " pixels, each # or .");
        }
        CipherPixels pixels = EMPTY;
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                pixels = pixels.with(x - HALF, z - HALF, rows.get(z).charAt(x) == FULL);
            }
        }
        return DataResult.success(pixels);
    }
}
