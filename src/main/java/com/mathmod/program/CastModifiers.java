package com.mathmod.program;

import com.mathmod.dimension.DimensionConstants;
import com.mathmod.tables.Prices;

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

    public CastModifiers(int parsimonyLevel, double conservationChance) {
        this(parsimonyLevel, conservationChance, DimensionConstants.neutral(DimensionConstants.OVERWORLD));
    }

    public CastModifiers(int parsimonyLevel, double conservationChance, DimensionConstants constants) {
        this(parsimonyLevel, conservationChance, constants, Map.of());
    }

    public CastModifiers {
        parsimonyLevel = Math.max(0, Math.min(MAX_PARSIMONY_LEVEL, parsimonyLevel));
        conservationChance = Math.max(0.0D, Math.min(Prices.MOST_CONSERVATION_CHANCE.now(), conservationChance));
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
        return parsimonyLevel * Prices.PARSIMONY_PERCENT.count();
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
        return amount < Prices.PARSIMONY_FROM.count()
                ? amount
                : Math.ceilDiv(amount * (100 - parsimonyPercent()), 100);
    }
}
