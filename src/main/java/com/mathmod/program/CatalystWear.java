package com.mathmod.program;

import com.mojang.serialization.Codec;

import java.util.HashMap;
import java.util.Map;

/**
 * B2: wear a player has put on each catalyst material since a unit was last spent.
 *
 * <p>Every unit used in a successful cast adds one use, and {@link #USES_PER_UNIT} uses spend one
 * unit. Counting per material, not per stack, keeps stackable catalysts stackable and makes
 * swapping stacks pointless. There is no random roll.
 *
 * <p>A unit on a Witness Pedestal wears half as fast (E4.2). The odd half use is kept here too, under
 * its own key, so moving a catalyst on and off a pedestal never forgives any wear.
 */
public record CatalystWear(Map<String, Integer> uses) {
    public static final int USES_PER_UNIT = 64;
    private static final String HALF_USE = "#half";
    public static final Codec<CatalystWear> CODEC =
            Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(CatalystWear::new, CatalystWear::uses);

    public CatalystWear {
        Map<String, Integer> valid = new HashMap<>();
        uses.forEach((material, count) -> {
            if (count > 0) {
                valid.put(material, Math.min(count, USES_PER_UNIT - 1));
            }
        });
        uses = Map.copyOf(valid);
    }

    public static CatalystWear empty() {
        return new CatalystWear(Map.of());
    }

    /** Wear after one cast that uses {@code quantity} units, and how many units it spends. */
    public Charge charge(String materialId, int quantity) {
        return charge(materialId, quantity, 0);
    }

    /** The same, with {@code standing} more units that work from a pedestal. */
    public Charge charge(String materialId, int carried, int standing) {
        int halves = halfUses(materialId) + 2 * carried + standing;
        int total = halves / 2;
        Map<String, Integer> next = new HashMap<>(uses);
        next.put(materialId, total % USES_PER_UNIT);
        next.put(materialId + HALF_USE, halves % 2);
        return new Charge(new CatalystWear(next), total / USES_PER_UNIT);
    }

    /** Casts using {@code quantity} units up to and including the one that spends a unit. */
    public int castsUntilSpent(String materialId, int quantity) {
        return castsUntilSpent(materialId, quantity, 0);
    }

    public int castsUntilSpent(String materialId, int carried, int standing) {
        int left = 2 * USES_PER_UNIT - halfUses(materialId);
        return Math.ceilDiv(left, Math.max(1, 2 * carried + standing));
    }

    private int halfUses(String materialId) {
        return 2 * uses.getOrDefault(materialId, 0) + uses.getOrDefault(materialId + HALF_USE, 0);
    }

    public record Charge(CatalystWear wear, int unitsSpent) {
    }
}
