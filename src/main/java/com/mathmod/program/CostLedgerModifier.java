package com.mathmod.program;

/**
 * Something outside the proof that changes what it costs or how far it reaches (MR-04, E1.5).
 *
 * <p>Kinds: {@code metamagic} (Parsimony, Conservation), {@code dimension} (range scale) and
 * {@code pedestal} (units of a catalyst that a Witness Pedestal holds; the source is the material id).
 * {@code structure} is reserved for the world layer (W6) so the ledger format does not change when
 * it arrives.
 *
 * @param kind   modifier family
 * @param source stable id of what applies it (effect id, dimension id, structure id)
 * @param value  numeric strength in the modifier's own unit (discount as a fraction, chance, scale)
 */
public record CostLedgerModifier(String kind, String source, double value) {
    public static final String METAMAGIC = "metamagic";
    public static final String PARSIMONY = "mathmod:parsimony";
    public static final String CONSERVATION = "mathmod:conservation";
    public static final String DIMENSION = "dimension";
    public static final String STRUCTURE = "structure";
    public static final String PEDESTAL = "pedestal";

    public CostLedgerModifier {
        kind = kind == null ? "" : kind;
        source = source == null ? "" : source;
    }
}
