package com.mathmod.ritual;

import com.mathmod.structure.Cell;
import com.mathmod.structure.Symmetry;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Four pedestals a quarter turn from each other. What they hold counts for the symmetry too, so all four need the same
 * catalyst.
 *
 * @param cells the four pedestals
 * @param wrong those that hold nothing, a catalyst that is too weak, or another one than most of them
 */
public record Witnesses(List<Cell> cells, List<Cell> wrong) {
    public static final int COUNT = 4;

    /** What one pedestal holds. @param tier 0 for anything that is not a catalyst */
    public record Held(String item, int tier) {
        public static final Held NOTHING = new Held("", 0);
    }

    public Witnesses {
        cells = List.copyOf(cells);
        wrong = List.copyOf(wrong);
    }

    public boolean agree() {
        return wrong.isEmpty();
    }

    /**
     * The four that lack the least. Empty when no four pedestals stand like that.
     *
     * @param pedestals every pedestal of the structure
     * @param tier      the lowest tier that serves
     */
    public static Optional<Witnesses> best(Map<Cell, Held> pedestals, int tier) {
        Set<Set<Cell>> fours = new HashSet<>();
        for (Cell cell : pedestals.keySet()) {
            Set<Cell> images = Symmetry.QUARTER_TURNS.images(cell);
            if (images.size() == COUNT && pedestals.keySet().containsAll(images)) {
                fours.add(Set.copyOf(images));
            }
        }
        return fours.stream().map(four -> of(four, pedestals, tier))
                .min(Comparator.<Witnesses>comparingInt(four -> four.wrong.size())
                        .thenComparingInt(four -> four.cells.getFirst().distanceSquared())
                        .thenComparingInt(four -> four.cells.getFirst().y())
                        .thenComparingInt(four -> four.cells.getFirst().x()));
    }

    private static Witnesses of(Set<Cell> four, Map<Cell, Held> pedestals, int tier) {
        List<Cell> cells = four.stream().sorted(Comparator.comparingInt(Cell::x).thenComparingInt(Cell::z)).toList();
        Map<Held, Integer> counts = new HashMap<>();
        cells.stream().map(pedestals::get).filter(held -> held.tier() >= tier && held.tier() > 0)
                .forEach(held -> counts.merge(held, 1, Integer::sum));
        Held usual = counts.entrySet().stream()
                .max(Map.Entry.<Held, Integer>comparingByValue().thenComparing(entry -> entry.getKey().item()))
                .map(Map.Entry::getKey).orElse(null);
        return new Witnesses(cells, cells.stream().filter(cell -> !pedestals.get(cell).equals(usual)).toList());
    }
}
