package com.mathmod.program;

/**
 * One explainable demand in the Cost Ledger (MR-04).
 *
 * @param axis    which of the four cost questions this line answers
 * @param nodeId  proof step that caused the demand
 * @param runeId  rune of that step
 * @param source  what is demanded: {@code budget}, an attribute id, or {@code item:<selector>}
 * @param amount  how much (always positive)
 * @param origin  why: {@code rune_budget}, {@code rune_attribute}, {@code fixed_witness}, {@code precision_surcharge} or a magnitude:
 *                {@code impulse}, {@code duration}, {@code healing}, {@code damage}, {@code query}, {@code distance}, {@code targets}, {@code volume},
 *                {@code hardness}
 * @param targets most targets the amount was charged for, or 0 when it does not depend on targets
 */
public record CostLedgerLine(
        CostAxis axis,
        String nodeId,
        String runeId,
        String source,
        int amount,
        String origin,
        int targets
) {
    public static final String RUNE_BUDGET = "rune_budget";
    public static final String RUNE_ATTRIBUTE = "rune_attribute";
    public static final String FIXED_WITNESS = "fixed_witness";
    public static final String PRECISION_SURCHARGE = "precision_surcharge";
    public static final String IMPULSE = "impulse";
    public static final String DURATION = "duration";
    public static final String HEALING = "healing";
    public static final String DAMAGE = "damage";
    public static final String QUERY = "query";
    public static final String DISTANCE = "distance";
    public static final String TARGETS = "targets";
    public static final String VOLUME = "volume";
    public static final String HARDNESS = "hardness";
    public static final String PROPERTY = "property";
    public static final String SEAL = "seal";
    public static final String SUN = "sun";

    public CostLedgerLine(CostAxis axis, String nodeId, String runeId, String source, int amount, String origin) {
        this(axis, nodeId, runeId, source, amount, origin, 0);
    }

    public CostLedgerLine {
        if (axis == null) {
            throw new IllegalArgumentException("axis must not be null");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        targets = Math.max(0, targets);
        nodeId = nodeId == null ? "" : nodeId;
        runeId = runeId == null ? "" : runeId;
        source = source == null ? "" : source;
        origin = origin == null ? "" : origin;
    }

    public boolean isItem() {
        return source.startsWith("item:");
    }
}
