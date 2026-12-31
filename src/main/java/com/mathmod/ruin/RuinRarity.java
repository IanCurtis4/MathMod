package com.mathmod.ruin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mathmod.tables.Fields;

import java.util.Set;

/**
 * How far apart the ruins are. The game reads it only when it opens a world, and does not open one with a mistake there.
 * So a script is checked before its file is written, and any other file at each {@code /reload}, by {@link RuinRarityReloadListener}.
 */
public final class RuinRarity {
    public static final String FOLDER = "worldgen/structure_set";
    private static final Set<String> FIELDS = Set.of("spacing", "separation");
    private static final int MOST = 4096;

    private RuinRarity() {
    }

    /** Only the two numbers, both in chunks. */
    public static void parse(JsonElement element) {
        Fields fields = Fields.of(element, "", "the rarity", FIELDS);
        Integer spacing = fields.whole("spacing", 1, MOST);
        Integer separation = fields.whole("separation", 0, MOST);
        if (spacing == null || separation == null) {
            throw new IllegalArgumentException("say both spacing and separation");
        }
        if (separation >= spacing) {
            throw new IllegalArgumentException("separation must be less than spacing, got " + separation + " and " + spacing);
        }
    }

    /** The file of the mod with these two numbers. */
    public static JsonObject over(JsonObject shipped, JsonObject numbers) {
        JsonObject file = shipped.deepCopy();
        FIELDS.forEach(field -> file.getAsJsonObject("placement").add(field, numbers.get(field)));
        return file;
    }
}
