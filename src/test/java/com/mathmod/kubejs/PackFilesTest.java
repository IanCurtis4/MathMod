package com.mathmod.kubejs;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PackFilesTest {
    private final List<String> trouble = new ArrayList<>();
    private final PackFiles files = new PackFiles(shipped(), folder -> folder.equals("runes") ? List.of("mathmod:push_self") : List.of(), trouble::add);

    private static Path shipped() {
        try {
            return Path.of(Objects.requireNonNull(PackFilesTest.class.getResource("/data/mathmod/mathmod/prices.json")).toURI()).getParent();
        } catch (URISyntaxException exception) {
            throw new AssertionError(exception);
        }
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private String said() {
        assertEquals(1, trouble.size(), trouble.toString());
        return trouble.getFirst();
    }

    @Test
    void aStructureKeepsTheFieldsThatNobodyNamed() {
        files.change("structures/lathe", json("{'radius':5}"));
        files.change("structures/lathe", json("{'mass':8,'blocks':{'minecraft:stonecutter':null,'minecraft:anvil':1}}"));
        JsonObject lathe = files.written().get("mathmod:mathmod/structures/lathe.json");
        assertEquals(List.of(), trouble);
        assertEquals(5, lathe.get("radius").getAsInt());
        assertEquals(8, lathe.get("mass").getAsInt());
        assertEquals("mathmod:rune_anchor", lathe.get("core").getAsString());
        assertEquals("{\"#mathmod:lathe_stores\":1,\"minecraft:anvil\":1}", lathe.get("blocks").toString());
    }

    @Test
    void aFileOfPricesOrRunesHasOnlyWhatWasSaid() {
        files.change("remainder", json("{'cistern_capacity':128}"));
        files.change("mathmod:runes/push_self", json("{'budget_cost':7}"));
        assertEquals(List.of(), trouble);
        assertEquals(Map.of("mathmod:mathmod/remainder.json", json("{'cistern_capacity':128,'schema_version':1}"),
                "mathmod:mathmod/runes/push_self.json", json("{'budget_cost':7,'schema_version':1}")), files.written());
    }

    @Test
    void aWrongFieldIsExplainedAndTheFileStillWritten() {
        files.change("structures/lathe", json("{'massa':8}"));
        assertEquals("structures/lathe: unknown field massa (did you mean mass?)", said());
        assertTrue(files.written().containsKey("mathmod:mathmod/structures/lathe.json"));
    }

    @Test
    void aFieldInsideAGroupIsExplained() {
        files.change("prices", json("{'seal':{'space_per_blok':3}}"));
        assertEquals("prices: unknown field seal.space_per_blok (did you mean space_per_block?)", said());
    }

    @Test
    void aWrongNameIsExplainedAndNothingIsWritten() {
        files.change("structures/lateh", json("{'mass':8}"));
        files.change("structure/lathe", json("{'mass':8}"));
        files.change("structures", json("{'mass':8}"));
        files.change("runes/push_slef", json("{'grade':2}"));
        files.change("ranges/push", json("{}"));
        assertEquals("structures/lateh: there is nothing with this name to change (did you mean structures/lathe?). For something new, use MathMod.add", trouble.get(0));
        assertTrue(trouble.get(1).startsWith("structure/lathe: MathMod has no files called structure (did you mean structures?)"));
        assertEquals("structures: say which one, as in structures/name", trouble.get(2));
        assertTrue(trouble.get(3).contains("did you mean runes/push_self?"));
        assertEquals("ranges/push: there is only one, called just ranges", trouble.get(4));
        assertEquals(Map.of(), files.written());
    }

    @Test
    void somethingNewNeedsAFreeName() {
        files.add("structures/lathe", json("{}"));
        assertEquals("structures/lathe: this name is taken. To change what is there, use MathMod.change", said());
        files.add("pack:materials/clay", json("{'item':'minecraft:clay_ball','budget_bonus':2}"));
        files.change("pack:materials/clay", json("{'budget_bonus':3}"));
        assertEquals(1, trouble.size());
        assertEquals(json("{'item':'minecraft:clay_ball','budget_bonus':3,'schema_version':1}"), files.written().get("pack:mathmod/materials/clay.json"));
    }

    @Test
    void aWrongRarityIsNeverWritten() {
        files.change("ruin_rarity/great_ruins", json("{'spacing':10,'separation':10}"));
        assertEquals("ruin_rarity/great_ruins: separation must be less than spacing, got 10 and 10", said());
        assertEquals(Map.of(), files.written());
        files.change("ruin_rarity/great_ruins", json("{'spacing':10,'separation':4}"));
        JsonObject set = files.written().get("mathmod:worldgen/structure_set/great_ruins.json");
        assertEquals(5, set.getAsJsonArray("structures").size());
        assertEquals(10, set.getAsJsonObject("placement").get("spacing").getAsInt());
        assertEquals(1226202611, set.getAsJsonObject("placement").get("salt").getAsInt());
    }

    @Test
    void outsideOfTheServerScriptsNothingIsWritten() {
        MathModKubeJS.close();
        assertThrows(IllegalStateException.class, () -> MathModKubeJS.change("remainder", new JsonObject()));
    }
}
