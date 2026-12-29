package com.mathmod.solid;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * What there is in a world, as a sum of waves. With a height, the sum says how high the ground comes. Without one it is asked
 * at every place, and there is a block where it comes out above nothing.
 *
 * @param parts each copy is that many times smaller than the one before, or 0 without copies
 */
public record WorldFormula(List<Wave> waves, boolean ground, int level, int parts) {
    public static final int HEIGHT = 256;
    /** The usual ground, and blocks for each dot more or less. */
    private static final int GROUND = 64;
    private static final int PER_DOT = 8;
    private static final int USUAL = 4;
    private static final int FIRST_LENGTH = 8;
    private static final double MOST_SWING = 24.0D;
    /** Shorter waves would only be single blocks. */
    private static final double SHORTEST = 4.0D;
    /** Without a ground there is nothing near the bottom and the top. */
    private static final int EDGE = 16;
    private static final int TOP = 176;

    /**
     * One wave. It goes the way from the middle of the piece to its node.
     *
     * @param dots  each one doubles its length, from 8 blocks for the first
     * @param steps true when it jumps instead of swinging
     */
    public record Wave(double x, double y, double z, int dots, boolean steps) {
        double length() {
            return FIRST_LENGTH * Math.pow(2.0D, (dots == 0 ? USUAL : dots) - 1);
        }
    }

    public WorldFormula {
        waves = List.copyOf(waves);
    }

    /** The same for a world of a certain size, ready to be asked for each block of it. */
    public At at(int radius) {
        return new At(this, radius);
    }

    /** Waves that fit a whole number of times from one end of the world to the other, so that both ends meet. */
    public static final class At {
        private final boolean ground;
        private final double base;
        private final double most;
        /** For each wave and copy: three parts of its phase for a block, its strength, and 1 for steps. */
        private final double[][] terms;

        private At(WorldFormula formula, int radius) {
            ground = formula.ground;
            base = ground ? GROUND + (formula.level - USUAL) * PER_DOT : (formula.level - USUAL) / (double) USUAL * 0.75D;
            terms = formula.waves.stream().flatMap(wave -> {
                double flat = Math.sqrt(wave.x * wave.x + wave.z * wave.z + (formula.ground ? 0.0D : wave.y * wave.y));
                double length = wave.length();
                double strength = formula.ground ? Math.min(MOST_SWING, length / 8.0D) : 1.0D / formula.waves.size();
                List<double[]> all = new java.util.ArrayList<>();
                while (flat > 0.0D && length >= SHORTEST) {
                    double turns = 2.0D * radius / length / flat;
                    double part = Math.PI / radius;
                    all.add(new double[]{Math.rint(wave.x * turns) * part, formula.ground ? 0.0D : wave.y * turns * part, Math.rint(wave.z * turns) * part, strength, wave.steps ? 1.0D : 0.0D});
                    if (formula.parts < 2) {
                        break;
                    }
                    length /= formula.parts;
                    strength /= formula.parts;
                }
                return all.stream();
            }).toArray(double[][]::new);
            most = Arrays.stream(terms).mapToDouble(term -> term[3]).sum();
        }

        private double sum(double x, double y, double z) {
            double sum = 0.0D;
            for (double[] term : terms) {
                double swing = Math.sin(term[0] * x + term[1] * y + term[2] * z);
                sum += term[3] * (term[4] > 0.0D ? Math.signum(swing) : swing);
            }
            return sum;
        }

        /** Whether a block is there. The bottom layer is the lowest one that there is. */
        public boolean solid(int x, int y, int z) {
            return ground ? y <= height(x, z) : y >= EDGE && y < TOP && base + sum(x, y, z) > 0.0D;
        }

        private int height(int x, int z) {
            return (int) Math.clamp(Math.round(base + sum(x, 0.0D, z)), 0L, HEIGHT - EDGE);
        }

        /** The highest block of a column, or -1 where there is none. */
        public int top(int x, int z) {
            if (ground) {
                return height(x, z);
            }
            for (int y = Math.min(TOP, HEIGHT) - 1; y >= EDGE; y--) {
                if (solid(x, y, z)) {
                    return y;
                }
            }
            return -1;
        }

        /** No block is higher than this. */
        public int ceiling() {
            return ground ? (int) Math.clamp(Math.round(base + most), 0L, HEIGHT - EDGE) : TOP - 1;
        }
    }

    String text() {
        return (ground ? "g" : "v") + ";" + level + ";" + parts + waves.stream().map(wave -> String.format(Locale.ROOT, ";%.3f,%.3f,%.3f,%d,%d", wave.x, wave.y, wave.z, wave.dots, wave.steps ? 1 : 0))
                .collect(Collectors.joining());
    }

    static WorldFormula parse(String text) {
        String[] parts = text.split(";");
        List<Wave> waves = Arrays.stream(parts).skip(3).map(one -> one.split(",")).map(one -> new Wave(Double.parseDouble(one[0]), Double.parseDouble(one[1]), Double.parseDouble(one[2]),
                Integer.parseInt(one[3]), one[4].equals("1"))).toList();
        return new WorldFormula(waves, parts[0].equals("g"), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
    }
}
