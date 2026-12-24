package com.mathmod.ritual;

import com.mathmod.structure.Cell;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Pedestals that turn into each other around an Anchor. What they hold counts for the symmetry too, so all of them need the
 * same catalyst.
 *
 * @param cells the pedestals
 * @param wrong those that hold nothing, a catalyst that is too weak, or another one than most of them
 * @param item  the catalyst that most of them hold, or nothing when none of them serves
 */
public record Witnesses(List<Cell> cells, List<Cell> wrong, String item) {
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
     * Those that lack the least. Empty when no pedestals stand as the ritual asks.
     *
     * @param pedestals every pedestal of the structure
     * @param tier      the lowest tier that serves
     */
    public static Optional<Witnesses> best(Map<Cell, Held> pedestals, int tier, Ritual ritual) {
        Set<Set<Cell>> groups = new HashSet<>();
        for (Cell cell : pedestals.keySet()) {
            Set<Cell> images = ritual.turns().images(cell);
            if (images.size() == ritual.pedestals() && pedestals.keySet().containsAll(images)) {
                groups.add(Set.copyOf(images));
            }
        }
        return groups.stream().map(group -> of(group, pedestals, tier))
                .min(Comparator.<Witnesses>comparingInt(group -> group.wrong.size())
                        .thenComparingInt(group -> group.cells.getFirst().distanceSquared())
                        .thenComparingInt(group -> group.cells.getFirst().y())
                        .thenComparingInt(group -> group.cells.getFirst().x())
                        .thenComparingInt(group -> group.cells.getFirst().z()));
    }

    private static Witnesses of(Set<Cell> group, Map<Cell, Held> pedestals, int tier) {
        List<Cell> cells = group.stream().sorted(Comparator.comparingInt(Cell::x).thenComparingInt(Cell::z)).toList();
        Map<Held, Integer> counts = new HashMap<>();
        cells.stream().map(pedestals::get).filter(held -> held.tier() >= tier && held.tier() > 0)
                .forEach(held -> counts.merge(held, 1, Integer::sum));
        Held usual = counts.entrySet().stream()
                .max(Map.Entry.<Held, Integer>comparingByValue().thenComparing(entry -> entry.getKey().item()))
                .map(Map.Entry::getKey).orElse(null);
        return new Witnesses(cells, cells.stream().filter(cell -> !pedestals.get(cell).equals(usual)).toList(),
                usual == null ? Held.NOTHING.item() : usual.item());
    }
}
