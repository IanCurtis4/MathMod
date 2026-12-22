package com.mathmod.dimension;

import com.mathmod.program.ProgramExecutionPolicy;

import java.util.Locale;
import java.util.Set;

/**
 * The reach limits a dimension may scale, in blocks. {@code ceiling} is the server safety limit:
 * no profile can pass it, because larger searches cost server time.
 */
public enum RangeEnvelope {
    RAYCAST(ProgramExecutionPolicy.MAX_RAYCAST_RANGE, 64.0D, true, "raycast_block"),
    BLINK(ProgramExecutionPolicy.MAX_BLINK_RANGE, 32.0D, false, "blink_self_to_hit"),
    TARGET_QUERY(ProgramExecutionPolicy.MAX_TARGET_QUERY_RADIUS, 16.0D, true, "nearby_entities", "sense_nearby_entities"),
    ENTITY_PULSE(ProgramExecutionPolicy.MAX_ENTITY_PULSE_RADIUS, 12.0D, true, "pulse_nearby_entities"),
    BLOCK_QUERY(ProgramExecutionPolicy.MAX_BLOCK_QUERY_RADIUS, 8.0D, true, "nearby_blocks"),
    REGION_RADIUS(ProgramExecutionPolicy.MAX_REGION_RADIUS, 12.0D, false, "sphere_region", "solid_of_revolution"),
    REGION_BOX(ProgramExecutionPolicy.MAX_REGION_BOX_EXTENT, 24.0D, false, "box_region"),
    /**
     * From a Gnomon or an Anchor to its Remainder Cistern, and from a Witness Pedestal to its caster
     * and to its table or Anchor. No rune uses it.
     */
    CISTERN(4.0D, 8.0D, false);

    private final double base;
    private final double ceiling;
    private final boolean scalesWritten;
    private final Set<String> executorKeys;

    RangeEnvelope(double base, double ceiling, boolean scalesWritten, String... executorKeys) {
        this.base = base;
        this.ceiling = ceiling;
        this.scalesWritten = scalesWritten;
        this.executorKeys = Set.of(executorKeys);
    }

    public double base() {
        return base;
    }

    public double ceiling() {
        return ceiling;
    }

    /**
     * True when the dimension also multiplies the reach written in the proof. A blink has no reach
     * of its own, since its ray is already scaled, and a region's measure is a size, not a reach.
     */
    public boolean scalesWritten() {
        return scalesWritten;
    }

    /** True when a rune with this executor is cut by the limit. */
    public boolean appliesTo(String executorKey) {
        return executorKeys.contains(executorKey);
    }

    public String translationKey() {
        return "range_envelope.mathmod." + name().toLowerCase(Locale.ROOT);
    }
}
