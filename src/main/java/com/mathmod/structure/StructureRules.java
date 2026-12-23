package com.mathmod.structure;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/** The structures in force on this server. */
public final class StructureRules {
    private static volatile Map<String, StructureRule> rules = Map.of();

    private StructureRules() {
    }

    /** What the levels of a block ask for, the lowest level first. */
    public static List<StructureRule> of(String core) {
        return rules.values().stream()
                .filter(rule -> rule.core().equals(core))
                .sorted(Comparator.comparingInt(StructureRule::level).thenComparing(StructureRule::id))
                .toList();
    }

    public static Optional<StructureRule> byId(String id) {
        return Optional.ofNullable(rules.get(id));
    }

    static Set<String> ids() {
        return rules.keySet();
    }

    static void publish(Map<String, StructureRule> next) {
        rules = Map.copyOf(next);
    }

    /** @param refused files that could not be read. Each one keeps its last valid rule */
    static void publish(Map<String, StructureRule> loaded, Set<String> refused) {
        Map<String, StructureRule> next = new TreeMap<>(loaded);
        Map<String, StructureRule> last = rules;
        refused.stream().filter(last::containsKey).forEach(id -> next.put(id, last.get(id)));
        publish(next);
    }
}
