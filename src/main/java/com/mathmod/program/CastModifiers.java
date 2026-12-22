package com.mathmod.program;

import com.mathmod.dimension.DimensionConstants;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What surrounds a cast, read once: active metamagic, the constants of the dimension and the
 * catalysts on Witness Pedestals that serve the caster, as units by material id.
 */
public record CastModifiers(
        int parsimonyLevel,
        double conservationChance,
        DimensionConstants constants,
        Map<String, Integer> pedestals
) {
    public static final int MAX_PARSIMONY_LEVEL = 2;
    public static final int PARSIMONY_PERCENT_PER_LEVEL = 25;
    /** Requirements below this are left alone, so cheap proofs never become free. */
    public static final int PARSIMONY_MINIMUM_REQUIREMENT = 3;
    public static final double CONSERVATION_CHANCE_PER_LEVEL = 0.15D;
    public static final double MAX_CONSERVATION_CHANCE = 0.45D;

    public CastModifiers(int parsimonyLevel, double conservationChance) {
        this(parsimonyLevel, conservationChance, DimensionConstants.neutral(DimensionConstants.OVERWORLD));
    }

    public CastModifiers(int parsimonyLevel, double conservationChance, DimensionConstants constants) {
        this(parsimonyLevel, conservationChance, constants, Map.of());
    }

    public CastModifiers {
        parsimonyLevel = Math.max(0, Math.min(MAX_PARSIMONY_LEVEL, parsimonyLevel));
        conservationChance = Math.max(0.0D, Math.min(MAX_CONSERVATION_CHANCE, conservationChance));
        pedestals = pedestals == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(pedestals));
    }

    public static CastModifiers none() {
        return new CastModifiers(0, 0.0D);
    }

    /** Only what this cost uses: the catalysts it asks for, up to the units it asks for. */
    CastModifiers servedPedestals(List<ProgramCostLine> lines) {
        if (pedestals.isEmpty()) {
            return this;
        }
        Map<String, Integer> asked = new LinkedHashMap<>();
        lines.stream().filter(line -> !line.consumed()).forEach(line -> asked.merge(line.id(), line.quantity(), Integer::sum));
        Map<String, Integer> served = new LinkedHashMap<>();
        asked.forEach((material, quantity) -> {
            int units = Math.min(quantity, pedestals.getOrDefault(material, 0));
            if (units > 0) {
                served.put(material, units);
            }
        });
        return new CastModifiers(parsimonyLevel, conservationChance, constants, served);
    }

    public int parsimonyPercent() {
        return parsimonyLevel * PARSIMONY_PERCENT_PER_LEVEL;
    }

    public Map<String, Integer> applyAttributeDiscount(Map<String, Integer> requirements) {
        if (parsimonyLevel == 0 || requirements.isEmpty()) {
            return requirements;
        }
        Map<String, Integer> adjusted = new LinkedHashMap<>();
        requirements.forEach((attribute, amount) -> adjusted.put(attribute, discounted(amount)));
        return adjusted;
    }

    private int discounted(int amount) {
        return amount < PARSIMONY_MINIMUM_REQUIREMENT
                ? amount
                : Math.ceilDiv(amount * (100 - parsimonyPercent()), 100);
    }
}
