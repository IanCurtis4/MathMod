package com.mathmod.program;

import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.RuneRegistry;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What a chalk circle takes from the place around it for each use. Every quantity that its proof asks for counts the
 * same: a point is one Remainder. Amethyst pays several points, so amethyst that a rune names is counted as points too.
 *
 * @param materials the other things its runes name, by item or tag
 */
public record CirclePrice(int points, Map<String, Integer> materials) {
    private static final String AMETHYST = "minecraft:amethyst_shard";

    public CirclePrice {
        materials = Map.copyOf(materials);
    }

    /** @param amethystPrice the points that one amethyst shard pays */
    static CirclePrice of(ProgramGraph graph, RuneRegistry runes, int amethystPrice) {
        int points = ProgramCosts.attributeRequirementsFor(graph, runes).values().stream().mapToInt(Integer::intValue).sum();
        Map<String, Integer> materials = new LinkedHashMap<>(ProgramCosts.requirementsFor(graph, runes));
        Integer amethyst = materials.remove(AMETHYST);
        return new CirclePrice(points + (amethyst == null ? 0 : amethyst * amethystPrice), materials);
    }

    /** The shards that pay it. Change is not given: a Cistern pays the exact points. */
    public int amethyst(int amethystPrice) {
        return Math.ceilDiv(points, amethystPrice);
    }
}
