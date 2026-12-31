package com.mathmod.assets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The data of the house of a Mathemagician in a village, which a data pack may change. */
class VillageAssetTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path DATA = RESOURCES.resolve("data/mathmod");
    private static final Map<String, String> TRADITIONS = Map.of("plains", "correspondence", "desert", "gnomon", "savanna", "choir", "taiga", "lathe", "snowy", "network");
    private static final Set<String> COMMON = Set.of("minecraft:paper", "minecraft:book", "minecraft:compass");

    private static JsonObject json(Path path) throws Exception {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    @Test
    void everyLandHasOneHouseOfItsTradition() throws Exception {
        for (Map.Entry<String, String> land : TRADITIONS.entrySet()) {
            JsonObject pool = json(DATA.resolve("worldgen/template_pool/village/" + land.getKey() + "/houses.json"));
            assertEquals(1, pool.getAsJsonArray("elements").size(), land.getKey());
            JsonObject house = pool.getAsJsonArray("elements").get(0).getAsJsonObject();
            assertTrue(house.get("weight").getAsInt() >= 1 && house.get("weight").getAsInt() <= 150, "the game takes no other weight");
            assertEquals("mathmod:mathemagician_house", house.getAsJsonObject("element").get("element_type").getAsString());
            assertEquals(land.getValue(), house.getAsJsonObject("element").get("tradition").getAsString());
        }
        assertTrue(Files.notExists(RESOURCES.resolve("data/minecraft/worldgen/template_pool")), "the lists of the game are never replaced");
    }

    @Test
    void theChestOfTheHouseHasNoTreasure() throws Exception {
        for (JsonElement pool : json(DATA.resolve("loot_table/chests/mathemagician_house.json")).getAsJsonArray("pools")) {
            for (JsonElement entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
                assertTrue(COMMON.contains(entry.getAsJsonObject().get("name").getAsString()), entry.toString());
            }
        }
    }

    /** Enough to see the furnace work, and nothing that the land does not give anyway. */
    @Test
    void theSuppliesOfTheHouseAreCommon() throws Exception {
        for (JsonElement pool : json(DATA.resolve("loot_table/chests/mathemagician_house_supplies.json")).getAsJsonArray("pools")) {
            for (JsonElement entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
                assertTrue(Set.of("minecraft:raw_iron", "minecraft:raw_copper", "minecraft:coal", "mathmod:dregs").contains(entry.getAsJsonObject().get("name").getAsString()), entry.toString());
            }
        }
    }

    @Test
    void everySignSpeaksBothLanguages() throws Exception {
        for (String locale : List.of("pt_br", "en_us")) {
            JsonObject language = json(RESOURCES.resolve("assets/mathmod/lang/" + locale + ".json"));
            for (int line = 1; line <= 4; line++) {
                sign(language, locale, "sanctuary.mathmod.door." + line);
                for (String tradition : TRADITIONS.values()) {
                    sign(language, locale, "sanctuary.mathmod." + tradition + ".is." + line);
                    sign(language, locale, "sanctuary.mathmod." + tradition + ".use." + line);
                }
            }
            for (String ruin : List.of("correspondence", "choir", "gnomon", "lathe", "network", "triangulation")) {
                assertTrue(language.has("item.mathmod.ruin_map." + ruin), ruin);
            }
            assertTrue(language.get("entity.mathmod.mathemagician.no_ruin").getAsString().contains("%s"));
        }
    }

    private static void sign(JsonObject language, String locale, String key) {
        assertTrue(language.has(key), key);
        assertTrue(RuinAssetTest.fits(language.get(key).getAsString()), locale + " " + key);
    }
}
