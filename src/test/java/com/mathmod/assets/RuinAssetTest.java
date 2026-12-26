package com.mathmod.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The data of the small ruins, which a data pack may change. */
class RuinAssetTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path DATA = RESOURCES.resolve("data/mathmod");
    private static final List<String> RUINS = List.of("correspondence", "choir", "gnomon", "lathe", "network", "triangulation");
    /** Pixels on a line of a sign. What does not fit is not shown at all. */
    private static final int LINE = 90;
    /** Letters of the font of the game that are not as wide as the rest. */
    private static final Map<Character, Integer> NARROW = Map.ofEntries(Map.entry(' ', 4), Map.entry('i', 2), Map.entry('l', 3), Map.entry('t', 4), Map.entry('I', 4),
            Map.entry('f', 5), Map.entry('k', 5), Map.entry('.', 2), Map.entry(',', 2), Map.entry(':', 2));
    /** A chest must not be worth more than the repair and one use of its ritual. */
    private static final Set<String> TREASURE = Set.of("minecraft:diamond", "minecraft:emerald", "minecraft:gold_ingot", "minecraft:iron_ingot", "minecraft:netherite_scrap");

    private static JsonObject json(Path path) throws Exception {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    /** True for a text that a sign shows whole on one line. */
    static boolean fits(String text) {
        return text.chars().map(letter -> NARROW.getOrDefault((char) letter, 6)).sum() <= LINE;
    }

    @Test
    void everyRuinHasItsPlaceInTheWorld() throws Exception {
        JsonObject set = json(DATA.resolve("worldgen/structure_set/small_ruins.json"));
        Set<String> listed = new HashSet<>();
        for (JsonElement entry : set.getAsJsonArray("structures")) {
            listed.add(entry.getAsJsonObject().get("structure").getAsString());
        }
        JsonObject placement = set.getAsJsonObject("placement");
        assertTrue(placement.get("separation").getAsInt() < placement.get("spacing").getAsInt());
        assertEquals("minecraft:villages", placement.getAsJsonObject("exclusion_zone").get("other_set").getAsString());
        Set<String> biomes = new HashSet<>();
        for (String ruin : RUINS) {
            assertTrue(listed.remove("mathmod:small_ruin_" + ruin), ruin);
            JsonObject structure = json(DATA.resolve("worldgen/structure/small_ruin_" + ruin + ".json"));
            assertEquals("mathmod:small_ruin", structure.get("type").getAsString());
            assertEquals(ruin, structure.get("ruin").getAsString());
            assertEquals("#mathmod:has_structure/small_ruin_" + ruin, structure.get("biomes").getAsString());
            JsonArray tag = json(DATA.resolve("tags/worldgen/biome/has_structure/small_ruin_" + ruin + ".json")).getAsJsonArray("values");
            assertFalse(tag.isEmpty());
            if (!ruin.equals("triangulation")) {
                tag.forEach(biome -> assertTrue(biomes.add(biome.getAsString()), "one tradition for each land: " + biome));
            }
        }
        assertTrue(listed.isEmpty(), listed.toString());
    }

    @Test
    void everyChestHasItsManuscriptAndNoTreasure() throws Exception {
        for (String ruin : RUINS) {
            int manuscripts = 0;
            for (JsonElement pool : json(DATA.resolve("loot_table/chests/small_ruin/" + ruin + ".json")).getAsJsonArray("pools")) {
                for (JsonElement element : pool.getAsJsonObject().getAsJsonArray("entries")) {
                    JsonObject entry = element.getAsJsonObject();
                    String item = entry.get("name").getAsString();
                    assertFalse(TREASURE.contains(item), item);
                    if (item.equals("mathmod:field_manuscript")) {
                        String id = entry.getAsJsonArray("functions").get(0).getAsJsonObject().getAsJsonObject("components").get("mathmod:manuscript_id").getAsString();
                        JsonObject manuscript = json(DATA.resolve("mathmod/manuscripts/" + id.substring("mathmod:".length()) + ".json"));
                        assertEquals(3, manuscript.getAsJsonArray("page_keys").size(), id);
                        manuscripts++;
                    }
                }
            }
            assertEquals(1, manuscripts, ruin);
        }
    }

    @Test
    void everySignSpeaksBothLanguages() throws Exception {
        for (String locale : List.of("pt_br", "en_us")) {
            JsonObject language = json(RESOURCES.resolve("assets/mathmod/lang/" + locale + ".json"));
            for (String ruin : RUINS) {
                for (String sign : List.of("was", "next")) {
                    for (int line = 1; line <= 4; line++) {
                        String key = "ruin.mathmod." + ruin + "." + sign + "." + line;
                        assertTrue(language.has(key), key);
                        assertTrue(fits(language.get(key).getAsString()), locale + " " + key);
                    }
                }
                if (!ruin.equals("gnomon")) {
                    assertTrue(language.has("epiphany.mathmod.place." + ruin + ".title"), ruin);
                }
            }
            for (JsonElement page : json(DATA.resolve("mathmod/manuscripts/fallen_wall.json")).getAsJsonArray("page_keys")) {
                assertTrue(language.has(page.getAsString()), page.getAsString());
            }
        }
    }
}
