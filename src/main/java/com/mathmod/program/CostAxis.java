package com.mathmod.program;

import java.util.Locale;
import java.util.Set;

/**
 * MR-04: the four questions every cost line answers.
 *
 * <ul>
 *   <li>{@link #COMPLEXITY}: how large the proof is (rune budget).</li>
 *   <li>{@link #WORK}: how much the world must be consulted (information).</li>
 *   <li>{@link #MAGNITUDE}: how much change the effect causes (effect attributes and fixed witnesses).</li>
 *   <li>{@link #PRECISION}: how exact the computation must be (precision and its surcharge).</li>
 * </ul>
 *
 * <p>Tier and Discipline are authorization, not cost, and never appear on an axis.
 */
public enum CostAxis {
    COMPLEXITY,
    WORK,
    MAGNITUDE,
    PRECISION;

    private static final Set<String> WORK_ATTRIBUTES = Set.of("information", "sight", "resonance");
    private static final Set<String> PRECISION_ATTRIBUTES = Set.of("precision");

    /**
     * Axis of a legacy attribute id. Until the 8 quantities land (MR-06), attributes that are
     * neither information-like nor precision count as magnitude.
     */
    public static CostAxis forAttribute(String attribute) {
        String key = attribute == null ? "" : attribute.trim().toLowerCase(Locale.ROOT);
        if (WORK_ATTRIBUTES.contains(key)) {
            return WORK;
        }
        if (PRECISION_ATTRIBUTES.contains(key)) {
            return PRECISION;
        }
        return MAGNITUDE;
    }

    public String translationKey() {
        return "cost_axis.mathmod." + name().toLowerCase(Locale.ROOT);
    }
}
