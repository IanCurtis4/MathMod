package com.mathmod.program;

/**
 * One explainable demand in the Cost Ledger (MR-04).
 *
 * @param axis    which of the four cost questions this line answers
 * @param nodeId  proof step that caused the demand
 * @param runeId  rune of that step
 * @param source  what is demanded: {@code budget}, an attribute id, or {@code item:<selector>}
 * @param amount  how much (always positive)
 * @param origin  why: {@code rune_budget}, {@code rune_attribute}, {@code fixed_witness} or {@code precision_surcharge}
 */
public record CostLedgerLine(
        CostAxis axis,
        String nodeId,
        String runeId,
        String source,
        int amount,
        String origin
) {
    public static final String RUNE_BUDGET = "rune_budget";
    public static final String RUNE_ATTRIBUTE = "rune_attribute";
    public static final String FIXED_WITNESS = "fixed_witness";
    public static final String PRECISION_SURCHARGE = "precision_surcharge";

    public CostLedgerLine {
        if (axis == null) {
            throw new IllegalArgumentException("axis must not be null");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        nodeId = nodeId == null ? "" : nodeId;
        runeId = runeId == null ? "" : runeId;
        source = source == null ? "" : source;
        origin = origin == null ? "" : origin;
    }

    public boolean isItem() {
        return source.startsWith("item:");
    }
}
