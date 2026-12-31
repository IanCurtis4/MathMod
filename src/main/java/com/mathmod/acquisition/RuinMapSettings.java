package com.mathmod.acquisition;

import com.mathmod.util.Nearest;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;
import java.util.Set;

/**
 * Numbers of the map to a ruin that a data pack may change. They are balance, and starting points.
 *
 * @param villagerLevel the level from which on a Mathemagician sells it
 * @param emeralds      what it costs, besides a compass
 * @param maxUses       how often the same map is sold before the villager restocks
 * @param villagerXp    what the villager learns from one sale
 * @param searchBlocks  how far around the villager a ruin is looked for
 */
public record RuinMapSettings(int villagerLevel, int emeralds, int maxUses, int villagerXp, int searchBlocks) {
    /** Safety, not balance: a wider search would ask about too many places at once. */
    public static final int MAX_SEARCH = 4_096;
    public static final RuinMapSettings DEFAULT = new RuinMapSettings(3, 12, 3, 10, 3_072);

    private static final Set<String> FIELDS = Set.of("schema_version", "villager_level", "emeralds", "max_uses", "villager_xp", "search_blocks");
    private static volatile RuinMapSettings current = DEFAULT;

    public RuinMapSettings {
        Map.of("villager_level", new int[]{villagerLevel, 1, 5}, "emeralds", new int[]{emeralds, 1, 64}, "max_uses", new int[]{maxUses, 1, 64},
                "villager_xp", new int[]{villagerXp, 0, 30}, "search_blocks", new int[]{searchBlocks, 256, MAX_SEARCH}).forEach((field, value) -> {
            if (value[0] < value[1] || value[0] > value[2]) {
                throw new IllegalArgumentException(field + " must be between " + value[1] + " and " + value[2] + ", got " + value[0]);
            }
        });
    }

    public static RuinMapSettings current() {
        return current;
    }

    static void publish(RuinMapSettings settings) {
        current = settings;
    }

    /** Strict reader: an unknown field or a bad value refuses the file. A field left out keeps its default. */
    public static RuinMapSettings parse(JsonElement element) {
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("the file must be a JSON object");
        }
        JsonObject json = element.getAsJsonObject();
        for (String field : json.keySet()) {
            if (!FIELDS.contains(field)) {
                throw new IllegalArgumentException("unknown field " + field + Nearest.hint(field, FIELDS));
            }
        }
        if (whole(json, "schema_version", 0) != 1) {
            throw new IllegalArgumentException("schema_version must be 1");
        }
        return new RuinMapSettings(whole(json, "villager_level", DEFAULT.villagerLevel), whole(json, "emeralds", DEFAULT.emeralds),
                whole(json, "max_uses", DEFAULT.maxUses), whole(json, "villager_xp", DEFAULT.villagerXp), whole(json, "search_blocks", DEFAULT.searchBlocks));
    }

    private static int whole(JsonObject json, String field, int fallback) {
        if (!json.has(field)) {
            return fallback;
        }
        JsonElement value = json.get(field);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber() || value.getAsDouble() != Math.rint(value.getAsDouble())
                || Math.abs(value.getAsDouble()) > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(field + " must be a whole number");
        }
        return value.getAsInt();
    }
}
