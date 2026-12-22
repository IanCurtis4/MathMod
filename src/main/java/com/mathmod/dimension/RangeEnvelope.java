package com.mathmod.dimension;

import com.mathmod.program.ProgramExecutionPolicy;

import java.util.Locale;
import java.util.Set;

/**
 * The reach limits a dimension may scale, in blocks. {@code ceiling} is the server safety limit:
 * no profile can pass it, because larger searches cost server time.
 */
public enum RangeEnvelope {
    RAYCAST(ProgramExecutionPolicy.MAX_RAYCAST_RANGE, 64.0D, "raycast_block"),
    BLINK(ProgramExecutionPolicy.MAX_BLINK_RANGE, 32.0D, "blink_self_to_hit"),
    TARGET_QUERY(ProgramExecutionPolicy.MAX_TARGET_QUERY_RADIUS, 16.0D, "nearby_entities", "sense_nearby_entities"),
    ENTITY_PULSE(ProgramExecutionPolicy.MAX_ENTITY_PULSE_RADIUS, 12.0D, "pulse_nearby_entities"),
    BLOCK_QUERY(ProgramExecutionPolicy.MAX_BLOCK_QUERY_RADIUS, 8.0D, "nearby_blocks"),
    REGION_RADIUS(ProgramExecutionPolicy.MAX_REGION_RADIUS, 12.0D, "sphere_region", "solid_of_revolution"),
    REGION_BOX(ProgramExecutionPolicy.MAX_REGION_BOX_EXTENT, 24.0D, "box_region");

    private final double base;
    private final double ceiling;
    private final Set<String> executorKeys;

    RangeEnvelope(double base, double ceiling, String... executorKeys) {
        this.base = base;
        this.ceiling = ceiling;
        this.executorKeys = Set.of(executorKeys);
    }

    public double base() {
        return base;
    }

    public double ceiling() {
        return ceiling;
    }

    /** True when a rune with this executor is cut by the limit. */
    public boolean appliesTo(String executorKey) {
        return executorKeys.contains(executorKey);
    }

    public String translationKey() {
        return "range_envelope.mathmod." + name().toLowerCase(Locale.ROOT);
    }
}
