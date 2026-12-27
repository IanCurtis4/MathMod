package com.mathmod.assets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.ruin.GreatRuin;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The data of the giant ruins, which a data pack may change. */
class GreatRuinAssetTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path DATA = RESOURCES.resolve("data/mathmod");
    /** A chest has what the repair and a few uses need. */
    private static final Set<String> LOOT = Set.of("mathmod:chalk", "minecraft:amethyst_shard", "mathmod:field_manuscript");

    private static JsonObject json(Path path) throws Exception {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    @Test
    void everyRuinHasItsPlaceInTheWorld() throws Exception {
        JsonObject set = json(DATA.resolve("worldgen/structure_set/great_ruins.json"));
        Set<String> listed = new HashSet<>();
        for (JsonElement entry : set.getAsJsonArray("structures")) {
            listed.add(entry.getAsJsonObject().get("structure").getAsString());
        }
        JsonObject placement = set.getAsJsonObject("placement");
        assertTrue(placement.get("separation").getAsInt() < placement.get("spacing").getAsInt());
        assertTrue(placement.get("separation").getAsInt() * 16 > 2 * 80, "two of them never touch");
        assertEquals("minecraft:villages", placement.getAsJsonObject("exclusion_zone").get("other_set").getAsString());
        assertFalse(placement.get("salt").equals(json(DATA.resolve("worldgen/structure_set/small_ruins.json")).getAsJsonObject("placement").get("salt")));
        Set<String> biomes = new HashSet<>();
        for (GreatRuin ruin : GreatRuin.values()) {
            String id = "great_ruin_" + ruin.id();
            assertTrue(listed.remove("mathmod:" + id), id);
            JsonObject structure = json(DATA.resolve("worldgen/structure/" + id + ".json"));
            assertEquals("mathmod:great_ruin", structure.get("type").getAsString());
            assertEquals(ruin.id(), structure.get("ruin").getAsString());
            assertEquals("#mathmod:has_structure/" + id, structure.get("biomes").getAsString());
            json(DATA.resolve("tags/worldgen/biome/has_structure/" + id + ".json")).getAsJsonArray("values")
                    .forEach(biome -> assertTrue(biomes.add(biome.getAsString()), "one tradition for each land: " + biome));
        }
        assertTrue(listed.isEmpty(), listed.toString());
    }

    @Test
    void everyChestHasItsManuscriptAndNoTreasure() throws Exception {
        for (GreatRuin ruin : GreatRuin.values()) {
            int manuscripts = 0;
            assertEquals("mathmod:chests/great_ruin/" + ruin.id(), ruin.shipped().chest());
            for (JsonElement pool : json(DATA.resolve("loot_table/chests/great_ruin/" + ruin.id() + ".json")).getAsJsonArray("pools")) {
                JsonObject entry = pool.getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
                String item = entry.get("name").getAsString();
                assertTrue(LOOT.contains(item), item);
                if (item.equals("mathmod:field_manuscript")) {
                    String id = entry.getAsJsonArray("functions").get(0).getAsJsonObject().getAsJsonObject("components").get("mathmod:manuscript_id").getAsString();
                    JsonObject manuscript = json(DATA.resolve("mathmod/manuscripts/" + id.substring("mathmod:".length()) + ".json"));
                    assertEquals(3, manuscript.getAsJsonArray("page_keys").size(), id);
                    assertEquals("mathmod:lore/great_ruins", manuscript.get("patchouli_entry").getAsString());
                    for (String locale : List.of("pt_br", "en_us")) {
                        JsonObject language = json(RESOURCES.resolve("assets/mathmod/lang/" + locale + ".json"));
                        assertTrue(language.has(manuscript.get("title_key").getAsString()), id);
                        manuscript.getAsJsonArray("page_keys").forEach(page -> assertTrue(language.has(page.getAsString()), page.getAsString()));
                    }
                    manuscripts++;
                }
            }
            assertEquals(1, manuscripts, ruin.id());
        }
    }

    @Test
    void everySignSpeaksBothLanguages() throws Exception {
        for (String locale : List.of("pt_br", "en_us")) {
            JsonObject language = json(RESOURCES.resolve("assets/mathmod/lang/" + locale + ".json"));
            for (GreatRuin ruin : GreatRuin.values()) {
                for (String sign : List.of("was", "next")) {
                    for (int line = 1; line <= 4; line++) {
                        String key = ruin.key() + sign + "." + line;
                        assertTrue(language.has(key), key);
                        assertTrue(RuinAssetTest.fits(language.get(key).getAsString()), locale + " " + key);
                    }
                }
                assertTrue(language.has("epiphany.mathmod.place." + ruin.id() + ".title"), ruin.id());
            }
        }
    }
}
