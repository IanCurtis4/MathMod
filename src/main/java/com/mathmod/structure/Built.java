package com.mathmod.structure;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** What stands around a core. A cell that is not here is empty, or holds something that structures do not look at. */
public record Built(Map<Cell, Part> parts) {
    /** @param block the id of the block. Which way it faces does not matter */
    public record Part(String block, double mass) {
    }

    /**
     * A cell that breaks the symmetry.
     *
     * @param expected the block that most of its images hold, or {@code null} where nothing should be
     * @param found    the block that is there, or {@code null}
     */
    public record Mismatch(Cell cell, String expected, String found) {
    }

    private static final Comparator<Mismatch> NEAREST = Comparator
            .<Mismatch>comparingInt(mismatch -> mismatch.cell().distanceSquared())
            .thenComparingInt(mismatch -> mismatch.cell().y())
            .thenComparingInt(mismatch -> mismatch.cell().z())
            .thenComparingInt(mismatch -> mismatch.cell().x());

    public Built {
        parts = Map.copyOf(parts);
    }

    /**
     * Without what hangs from a roof or a wall outside: only the blocks that reach the floor of the core, each through
     * the sides of the next one. The core carries what is on it.
     */
    public Built standing() {
        Map<Cell, Part> standing = new HashMap<>();
        Deque<Cell> open = new ArrayDeque<>();
        parts.keySet().stream().filter(cell -> cell.y() == 0).forEach(open::add);
        open.add(new Cell(0, 0, 0));
        while (!open.isEmpty()) {
            Cell cell = open.remove();
            Part part = parts.get(cell);
            if (part != null && standing.put(cell, part) != null || part == null && cell.distanceSquared() != 0) {
                continue;
            }
            open.addAll(cell.sides());
        }
        return new Built(standing);
    }

    public double mass() {
        return parts.values().stream().mapToDouble(Part::mass).sum();
    }

    /** The fewest cells to change for the symmetry to hold, the nearest to the core first. */
    public List<Mismatch> mismatches(Symmetry symmetry) {
        List<Mismatch> found = new ArrayList<>();
        Set<Cell> seen = new HashSet<>();
        for (Cell cell : parts.keySet()) {
            if (seen.contains(cell)) {
                continue;
            }
            Set<Cell> images = symmetry.images(cell);
            seen.addAll(images);
            String expected = usual(images);
            for (Cell image : images) {
                String block = block(image);
                if (!Objects.equals(block, expected)) {
                    found.add(new Mismatch(image, expected, block));
                }
            }
        }
        found.sort(NEAREST);
        return List.copyOf(found);
    }

    /** What most of these cells hold. In a tie, a block wins over an empty cell, so that what is being built is not told to go. */
    private String usual(Set<Cell> images) {
        Map<String, Integer> counts = new HashMap<>();
        images.forEach(image -> counts.merge(Objects.toString(block(image), ""), 1, Integer::sum));
        String best = counts.entrySet().stream()
                .max(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue)
                        .thenComparing(Map.Entry::getKey))
                .orElseThrow().getKey();
        return best.isEmpty() ? null : best;
    }

    private String block(Cell cell) {
        Part part = parts.get(cell);
        return part == null ? null : part.block();
    }
}
