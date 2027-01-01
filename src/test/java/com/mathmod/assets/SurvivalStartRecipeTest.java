package com.mathmod.assets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** A new player must reach the talisman and the table from early vanilla items alone. */
class SurvivalStartRecipeTest {
    private static final Path DATA = Path.of("src/main/resources/data/mathmod");

    @Test
    void talismanAndTableComeFromEarlyVanillaItemsWithoutACycle() throws Exception {
        Set<String> vanilla = new TreeSet<>();
        collectVanilla("programmed_talisman", new LinkedHashSet<>(), vanilla);
        collectVanilla("demonstration_table", new LinkedHashSet<>(), vanilla);
        assertEquals(new TreeSet<>(Set.of(
                "minecraft:calcite", "minecraft:bone_meal", "minecraft:gold_ingot", "minecraft:paper",
                "minecraft:amethyst_shard", "#minecraft:planks", "minecraft:book", "minecraft:lapis_lazuli"
        )), vanilla);
    }

    @Test
    void anchorNeedsOnlyOverworldItemsAndChalk() throws Exception {
        Set<String> vanilla = new TreeSet<>();
        collectVanilla("rune_anchor", new LinkedHashSet<>(), vanilla);
        assertEquals(new TreeSet<>(Set.of(
                "minecraft:calcite", "minecraft:bone_meal", "minecraft:amethyst_shard",
                "minecraft:copper_ingot", "minecraft:redstone", "minecraft:cobbled_deepslate"
        )), vanilla);
    }

    @Test
    void remainderBlocksNeedOnlyOverworldItemsAndChalk() throws Exception {
        Set<String> vanilla = new TreeSet<>();
        collectVanilla("gnomon", new LinkedHashSet<>(), vanilla);
        collectVanilla("remainder_cistern", new LinkedHashSet<>(), vanilla);
        collectVanilla("witness_pedestal", new LinkedHashSet<>(), vanilla);
        assertEquals(new TreeSet<>(Set.of(
                "minecraft:calcite", "minecraft:bone_meal", "minecraft:amethyst_shard", "minecraft:clock",
                "minecraft:copper_ingot", "minecraft:glass", "minecraft:cobbled_deepslate"
        )), vanilla);
    }

    @Test
    void accumulatorNeedsOnlyOverworldItemsAndChalk() throws Exception {
        Set<String> vanilla = new TreeSet<>();
        collectVanilla("accumulator", new LinkedHashSet<>(), vanilla);
        assertEquals(new TreeSet<>(Set.of(
                "minecraft:calcite", "minecraft:bone_meal", "minecraft:redstone", "minecraft:copper_ingot", "minecraft:cobbled_deepslate"
        )), vanilla);
    }

    @Test
    void drawingInstrumentsNeedOnlySticksCopperAndChalk() throws Exception {
        Set<String> vanilla = new TreeSet<>();
        collectVanilla("ruler", new LinkedHashSet<>(), vanilla);
        collectVanilla("drawing_compass", new LinkedHashSet<>(), vanilla);
        collectVanilla("set_square", new LinkedHashSet<>(), vanilla);
        collectVanilla("chalk_node", new LinkedHashSet<>(), vanilla);
        assertEquals(new TreeSet<>(Set.of(
                "minecraft:calcite", "minecraft:bone_meal", "minecraft:stick", "minecraft:copper_ingot"
        )), vanilla);
    }

    @Test
    void witnessPressNeedsOnlyOverworldItemsAndChalk() throws Exception {
        Set<String> vanilla = new TreeSet<>();
        collectVanilla("witness_press", new LinkedHashSet<>(), vanilla);
        assertEquals(new TreeSet<>(Set.of(
                "minecraft:calcite", "minecraft:bone_meal",
                "minecraft:iron_ingot", "minecraft:piston", "minecraft:cobbled_deepslate"
        )), vanilla);
    }

    @Test
    void networkBoardNeedsOnlyOverworldItemsAndChalk() throws Exception {
        Set<String> vanilla = new TreeSet<>();
        collectVanilla("network_board", new LinkedHashSet<>(), vanilla);
        assertEquals(new TreeSet<>(Set.of(
                "minecraft:calcite", "minecraft:bone_meal",
                "minecraft:amethyst_shard", "minecraft:glass_pane", "minecraft:cobbled_deepslate"
        )), vanilla);
    }

    @Test
    void newRecipesUnlockInTheRecipeBook() throws Exception {
        for (String id : List.of("chalk", "programmed_talisman", "rune_anchor", "gnomon", "remainder_cistern", "accumulator", "witness_pedestal",
                "witness_press", "network_board", "ruler", "drawing_compass", "set_square", "marking_string", "toothed_wheel", "tracer_crank", "hole_wheel", "roller_plate", "pocket_tracer", "builders_hand", "plumb", "cord", "field_lens", "chalk_case", "pocket_mould", "chalk_bar", "chalk_node")) {
            JsonObject advancement = read(DATA.resolve("advancement/recipes/misc/" + id + ".json"));
            assertEquals("mathmod:" + id,
                    advancement.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
        }
    }

    private static void collectVanilla(String id, Set<String> path, Set<String> vanilla) throws Exception {
        assertFalse(path.contains(id), "recipe cycle: " + path + " -> " + id);
        Set<String> next = new LinkedHashSet<>(path);
        next.add(id);
        JsonObject recipe = read(DATA.resolve("recipe/" + id + ".json"));
        assertEquals("mathmod:" + id, recipe.getAsJsonObject("result").get("id").getAsString());
        for (String ingredient : ingredients(recipe)) {
            if (ingredient.startsWith("mathmod:")) {
                collectVanilla(ingredient.substring("mathmod:".length()), next, vanilla);
            } else {
                vanilla.add(ingredient);
            }
        }
    }

    private static List<String> ingredients(JsonObject recipe) {
        List<JsonElement> entries = new ArrayList<>();
        if (recipe.has("key")) {
            recipe.getAsJsonObject("key").entrySet().forEach(entry -> entries.add(entry.getValue()));
        } else {
            recipe.getAsJsonArray("ingredients").forEach(entries::add);
        }
        return entries.stream().map(JsonElement::getAsJsonObject)
                .map(entry -> entry.has("item") ? entry.get("item").getAsString() : entry.has("items") ? entry.get("items").getAsString() : "#" + entry.get("tag").getAsString())
                .toList();
    }

    private static JsonObject read(Path path) throws Exception {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
