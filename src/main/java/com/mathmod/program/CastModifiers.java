package com.mathmod.program;

import com.mathmod.dimension.DimensionConstants;

import java.util.LinkedHashMap;
import java.util.Map;

/** What surrounds a cast, read once: active metamagic and the constants of the dimension. */
public record CastModifiers(int parsimonyLevel, double conservationChance, DimensionConstants constants) {
    public static final int MAX_PARSIMONY_LEVEL = 2;
    public static final int PARSIMONY_PERCENT_PER_LEVEL = 25;
    /** Requirements below this are left alone, so cheap proofs never become free. */
    public static final int PARSIMONY_MINIMUM_REQUIREMENT = 3;
    public static final double CONSERVATION_CHANCE_PER_LEVEL = 0.15D;
    public static final double MAX_CONSERVATION_CHANCE = 0.45D;

    public CastModifiers(int parsimonyLevel, double conservationChance) {
        this(parsimonyLevel, conservationChance, DimensionConstants.neutral(DimensionConstants.OVERWORLD));
    }

    public CastModifiers {
        parsimonyLevel = Math.max(0, Math.min(MAX_PARSIMONY_LEVEL, parsimonyLevel));
        conservationChance = Math.max(0.0D, Math.min(MAX_CONSERVATION_CHANCE, conservationChance));
    }

    public static CastModifiers none() {
        return new CastModifiers(0, 0.0D);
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
