package com.mathmod.path;

import com.mathmod.path.PathLine.At;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How far a force goes along a line of blocks. */
class PathLineTest {
    private static final At START = new At(0, 0, 0);

    private static final class Floor implements PathLine.Floor {
        private final Set<At> chalk = new HashSet<>();
        private final Set<At> nodes = new HashSet<>();
        private int loaded = Integer.MAX_VALUE;

        private Floor line(int fromX, int fromZ, int toX, int toZ) {
            int steps = Math.max(Math.abs(toX - fromX), Math.abs(toZ - fromZ));
            for (int i = 0; i <= steps; i++) {
                chalk.add(new At(fromX + Integer.signum(toX - fromX) * i, 0, fromZ + Integer.signum(toZ - fromZ) * i));
            }
            return this;
        }

        @Override
        public List<At> next(At at) {
            List<At> next = new ArrayList<>();
            for (int[] side : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                At other = new At(at.x() + side[0], 0, at.z() + side[1]);
                if (chalk.contains(other)) {
                    next.add(other);
                }
            }
            return next;
        }

        @Override
        public double half(At at) {
            return 4.0D;
        }

        @Override
        public boolean isNode(At at) {
            return nodes.contains(at);
        }

        @Override
        public boolean isLoaded(At at) {
            return at.x() < loaded;
        }

        private PathLine read(double dots) {
            return PathLine.read(this, START, List.of(new At(1, 0, 0)), List.of(), dots, 128);
        }
    }

    private static double share(PathLine line, int x, int z) {
        return line.steps().stream().filter(step -> step.at().equals(new At(x, 0, z))).findFirst().orElseThrow().share();
    }

    @Test
    void theForceHalvesOverEqualLengths() {
        PathLine line = new Floor().line(1, 0, 40, 0).read(8.0D);
        assertEquals(0.5D, share(line, 4, 0), 1.0E-9D);
        assertEquals(0.25D, share(line, 8, 0), 1.0E-9D);
        assertEquals(16, line.length(), "eight dots go sixteen blocks, down to half a dot");
        assertTrue(line.whole());
        assertEquals(12, new Floor().line(1, 0, 40, 0).read(4.0D).length());
        assertEquals(0, new Floor().line(1, 0, 40, 0).read(0.5D).length());
    }

    @Test
    void theGreatestForceCountsInALoop() {
        // Two ways around, five blocks and nine, to the same place.
        PathLine line = new Floor().line(1, 0, 5, 0).line(1, 0, 1, 2).line(1, 2, 5, 2).line(5, 2, 5, 0).read(8.0D);
        assertEquals(Math.pow(0.5D, 5.0D / 4.0D), share(line, 5, 0), 1.0E-9D);
        assertEquals(Math.pow(0.5D, 7.0D / 4.0D), share(line, 5, 2), 1.0E-9D);
        assertEquals(1 + 12, line.steps().size(), "each block once");
    }

    @Test
    void aForkGetsNoMoreThanWhatArrives() {
        PathLine line = new Floor().line(1, 0, 4, 0).line(4, 0, 4, 20).line(4, 0, 4, -20).read(8.0D);
        assertEquals(0.5D, share(line, 4, 0), 1.0E-9D);
        assertEquals(share(line, 4, 4), share(line, 4, -4), 1.0E-9D);
        assertEquals(0.25D, share(line, 4, 4), 1.0E-9D);
    }

    @Test
    void itStopsAtANodeAndWhereNothingIsLoaded() {
        Floor floor = new Floor().line(1, 0, 40, 0);
        floor.nodes.add(new At(10, 0, 0));
        PathLine line = floor.read(8.0D);
        assertEquals(List.of(new PathLine.End(new At(10, 0, 0), new At(9, 0, 0))), line.ends());
        assertEquals(10, line.length());
        assertTrue(line.whole());
        floor.loaded = 6;
        assertFalse(floor.read(8.0D).whole());
        assertEquals(5, floor.read(8.0D).length());
        floor.loaded = 30;
        floor.nodes.clear();
        assertTrue(floor.read(8.0D).whole(), "nothing is missing past its end");
    }

    @Test
    void itIsWorthLessThanItsLength() {
        PathLine line = new Floor().line(1, 0, 40, 0).read(8.0D);
        double sum = 0.0D;
        for (int i = 1; i <= 16; i++) {
            sum += Math.pow(0.5D, i / 4.0D);
        }
        assertEquals(sum, line.worth(), 1.0E-9D);
    }
}
