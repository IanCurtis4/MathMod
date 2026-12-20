package com.mathmod.program;

/**
 * MR-02: one server envelope cut applied while planning or executing a proof.
 *
 * <p>The executor still applies the envelope; this record makes the cut visible instead of
 * silent. {@code parameter} is the rune input or constant name (for vectors, {@code vector_length}).
 */
public record ProgramSaturation(
        String nodeId,
        String runeId,
        String parameter,
        double requested,
        double applied
) {
    public ProgramSaturation {
        nodeId = nodeId == null ? "" : nodeId;
        runeId = runeId == null ? "" : runeId;
        parameter = parameter == null ? "" : parameter;
    }

    /** Stable key used to report one cut per node parameter. */
    public String key() {
        return nodeId + "#" + parameter;
    }
}
