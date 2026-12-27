package com.mathmod.runes;

/**
 * Declared semantic class of a rune.
 *
 * <p>MR-01: purity is never inferred from an executor key. Every rune must declare it
 * through {@link RuneDefinition.Builder#purity(RunePurity)}; building a definition
 * without a declaration fails. Pack runes registered through KubeJS inherit the
 * purity declared by the built-in rune that owns the same trusted executor.
 */
public enum RunePurity {
    /** Pure computation over its inputs; may be folded and used inside lambdas. */
    PURE,
    /** Reads the world or the caster but changes nothing. */
    OBSERVATION,
    /**
     * Writes down what an effect would do and changes nothing. A function may give one back, but it is no computation:
     * it is never folded, and one plan is realized once.
     */
    PLAN,
    /** Changes the world or the caster, or realizes an effect plan. */
    EFFECT
}
