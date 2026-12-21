package com.mathmod.program;

import com.mathmod.runes.ProgramQuantities;

import java.util.Locale;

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

    /** Axis of a quantity (or legacy alias). Anything but information and precision is magnitude. */
    public static CostAxis forAttribute(String attribute) {
        return switch (ProgramQuantities.canonical(attribute)) {
            case ProgramQuantities.INFORMATION -> WORK;
            case ProgramQuantities.PRECISION -> PRECISION;
            default -> MAGNITUDE;
        };
    }

    public String translationKey() {
        return "cost_axis.mathmod." + name().toLowerCase(Locale.ROOT);
    }
}
