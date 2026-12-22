package com.mathmod.program;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What a cast pays beyond the need of its proof (E4.3). Half of it becomes Remainder, and the part
 * beyond what the proof asks for does not count, so piling up cheap items yields nothing more.
 */
public final class CastRemainder {
    private CastRemainder() {
    }

    /** Remainder left by this payment if no item is given back. */
    public static int units(ProgramCostPlan plan) {
        return units(plan, Map.of());
    }

    /** @param returned attributes of the items that Conservation gave back, which leave nothing behind */
    static int units(ProgramCostPlan plan, Map<String, Integer> returned) {
        int surplus = surplus(plan, returned).values().stream().mapToInt(Integer::intValue).sum();
        int asked = plan.attributeRequirements().values().stream().mapToInt(Integer::intValue).sum();
        return Math.min(surplus, asked) / 2;
    }

    /** Per attribute, what the spent items gave and the proof did not use. Catalysts pay first. */
    private static Map<String, Integer> surplus(ProgramCostPlan plan, Map<String, Integer> returned) {
        Map<String, Integer> spent = new LinkedHashMap<>();
        plan.lines().stream().filter(ProgramCostLine::consumed)
                .forEach(line -> line.attributes().forEach((attribute, amount) -> spent.merge(attribute, amount, Integer::sum)));
        Map<String, Integer> surplus = new LinkedHashMap<>();
        spent.forEach((attribute, amount) -> {
            int excess = plan.providedAttributes().getOrDefault(attribute, 0) - plan.attributeRequirements().getOrDefault(attribute, 0);
            int left = Math.min(amount, excess) - returned.getOrDefault(attribute, 0);
            if (left > 0) {
                surplus.put(attribute, left);
            }
        });
        return surplus;
    }
}
