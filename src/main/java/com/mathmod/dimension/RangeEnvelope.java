package com.mathmod.dimension;

import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.tables.Ranges;

import java.util.Locale;
import java.util.Set;

/**
 * The reach limits a dimension may scale, in blocks. {@code ceiling} is the server safety limit:
 * no profile can pass it, because larger searches cost server time.
 */
public enum RangeEnvelope {
    RAYCAST(Ranges.RAYCAST, 64.0D, true, "raycast_block"),
    BLINK(Ranges.BLINK, 32.0D, false, "blink_self_to_hit", "carry_sealed"),
    TARGET_QUERY(Ranges.CREATURE_SEARCH, 16.0D, true, "nearby_entities", "sense_nearby_entities"),
    ENTITY_PULSE(Ranges.PULSE_RADIUS, 12.0D, true, "pulse_nearby_entities"),
    BLOCK_QUERY(Ranges.BLOCK_SEARCH, 8.0D, true, "nearby_blocks"),
    REGION_RADIUS(Ranges.REGION_RADIUS, 12.0D, false, "sphere_region", "curve_region", "solid_of_revolution"),
    REGION_BOX(Ranges.REGION_BOX, 24.0D, false, "box_region"),
    /**
     * From a Gnomon or an Anchor to its Remainder Cistern, and from a Witness Pedestal to its caster
     * and to its table or Anchor. No rune uses it.
     */
    CISTERN(4.0D, 8.0D, false);

    /** {@code null} for one that no pack changes. */
    private final Ranges range;
    private final double base;
    private final double ceiling;
    private final boolean scalesWritten;
    private final Set<String> executorKeys;

    RangeEnvelope(double base, double ceiling, boolean scalesWritten, String... executorKeys) {
        this(null, base, ceiling, scalesWritten, executorKeys);
    }

    RangeEnvelope(Ranges range, double ceiling, boolean scalesWritten, String... executorKeys) {
        this(range, 0.0D, ceiling, scalesWritten, executorKeys);
    }

    RangeEnvelope(Ranges range, double base, double ceiling, boolean scalesWritten, String... executorKeys) {
        this.range = range;
        this.base = base;
        this.ceiling = ceiling;
        this.scalesWritten = scalesWritten;
        this.executorKeys = Set.of(executorKeys);
    }

    public double base() {
        return range == null ? base : range.now();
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
