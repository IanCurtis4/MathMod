package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.kubejs.KubeJsRuneRegistrationApi;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.runes.RuneTier;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Files of a pack go over the startup scripts, and those over the mod. */
class MagicTablesTest {
    private static final String PUSH = "mathmod:push_self";
    private final RuneRegistry declared = new RuneRegistry();
    private final KubeJsRuneRegistrationApi api;
    private final List<String> trouble = new ArrayList<>();

    MagicTablesTest() {
        BuiltInRunes.registerAll(declared);
        api = new KubeJsRuneRegistrationApi(declared);
    }

    @Test
    void withoutAPackNothingChanges() {
        MagicTables.Result result = resolve(Map.of(), Map.of(), MagicTables.Edits.NONE);
        assertEquals(List.copyOf(api.materials()), result.lists().materials());
        assertEquals(List.copyOf(declared.definitions()), result.lists().runes());
    }

    @Test
    void theJarHasExactlyTheFilesThatTheListNames() throws IOException {
        try (var files = Files.list(Path.of("src/main/resources/data/mathmod", MaterialEdit.FOLDER))) {
            assertEquals(ShippedMaterials.IDS.stream().sorted().toList(), files.map(file -> file.getFileName().toString().replace(".json", "")).sorted().toList());
        }
    }

    @Test
    void aFileGoesOverAScriptAndAScriptOverTheMod() {
        api.setMaterialTier("feather", 3);
        api.setRuneBudget(PUSH, 9);
        api.setRuneTier(PUSH, 2);
        MagicTables.Result result = resolve(Map.of("feather", "{'schema_version':1,'budget_bonus':7}"), Map.of(PUSH, "{'schema_version':1,'budget_cost':12}"), MagicTables.Edits.NONE);
        assertEquals(7, material(result, "feather").budgetBonus());
        assertEquals(3, material(result, "feather").tier());
        assertEquals("minecraft:feather", material(result, "feather").itemOrTag());
        assertEquals(12, rune(result, PUSH).budgetCost());
        assertEquals(RuneTier.byLevel(2), rune(result, PUSH).tier());
        assertEquals(declared.find(PUSH).orElseThrow().attributeRequirements(), rune(result, PUSH).attributeRequirements());
        assertEquals(List.of(), trouble);
    }

    @Test
    void aPackAddsAndTurnsOff() {
        MagicTables.Result result = resolve(Map.of(
                "diamond", "{'schema_version':1,'enabled':false}",
                "pack:clay", "{'schema_version':1,'item':'minecraft:clay_ball','quantities':{'inertia':2},'grade':2}"), Map.of(
                PUSH, "{'schema_version':1,'enabled':false}",
                "pack:shove", "{'schema_version':1,'executor':'" + declared.find(PUSH).orElseThrow().executorKey() + "','budget_cost':3,'grade':2,'quantities':{'energy':4},'materials':[{'item':'minecraft:clay_ball','count':2}]}"),
                MagicTables.Edits.NONE);
        assertEquals(List.of(), trouble);
        assertTrue(result.lists().materials().stream().noneMatch(material -> material.id().equals("diamond")));
        assertEquals(Map.of("inertia", 2), material(result, "pack:clay").attributes());
        assertTrue(material(result, "pack:clay").consumed());
        assertFalse(rune(result, PUSH).enabled());
        RuneDefinition shove = rune(result, "pack:shove");
        assertEquals(declared.find(PUSH).orElseThrow().inputs(), shove.inputs());
        assertEquals(declared.find(PUSH).orElseThrow().aspects(), shove.aspects());
        assertTrue(shove.enabled() && shove.budgetCost() == 3 && shove.materialRequirements().getFirst().quantity() == 2);
    }

    @Test
    void theLastValidFileStaysAndAtTheStartTheModDoes() {
        String bad = "{'schema_version':1,'budget_bonus':'much'}";
        MagicTables.Result first = resolve(Map.of("feather", bad), Map.of(), MagicTables.Edits.NONE);
        assertEquals(1, material(first, "feather").budgetBonus());
        assertTrue(trouble.getFirst().contains("feather") && trouble.getFirst().contains("budget_bonus must be a whole number") && trouble.getFirst().contains("stays as the mod"), trouble.toString());
        MagicTables.Result good = resolve(Map.of("feather", "{'schema_version':1,'budget_bonus':5}"), Map.of(), first.edits());
        trouble.clear();
        MagicTables.Result again = resolve(Map.of("feather", bad), Map.of(), good.edits());
        assertEquals(5, material(again, "feather").budgetBonus());
        assertTrue(trouble.getFirst().contains("Its last valid version stays"), trouble.toString());
        // Without the file, what it said is gone too.
        assertEquals(1, material(resolve(Map.of(), Map.of(), again.edits()), "feather").budgetBonus());
    }

    @Test
    void refusalsNameTheField() {
        for (String[] wrong : new String[][]{
                {"{'schema_version':1,'tier':2}", "unknown field tier, it is called grade"},
                {"{'budget_bonus':2}", "schema_version must be 1"},
                {"{'schema_version':1,'grade':5}", "grade must be between 1 and 4"},
                {"{'schema_version':1,'consumed':1}", "consumed must be true or false"},
                {"{'schema_version':1,'quantities':{'energy':0}}", "quantities.energy must be between 1"},
                {"{'schema_version':1,'item':'minecraft:nothing_here'}", "item: Unknown item: minecraft:nothing_here"}}) {
            trouble.clear();
            resolve(Map.of("feather", wrong[0]), Map.of(), MagicTables.Edits.NONE);
            assertTrue(trouble.size() == 1 && trouble.getFirst().contains(wrong[1]), wrong[1] + " in " + trouble);
        }
        for (String[] wrong : new String[][]{
                {PUSH, "{'schema_version':1,'output':'number'}", "output"},
                {PUSH, "{'schema_version':1,'budget_cost':129}", "budget_cost must be between 0 and 128"},
                {PUSH, "{'schema_version':1,'materials':[{'item':'minecraft:nothing_here'}]}", "materials[0].item: Unknown item"},
                {PUSH, "{'schema_version':1,'materials':[{'count':2}]}", "materials[0] needs the field item"},
                {"mathmod:no_such_rune", "{'schema_version':1,'enabled':false}", "the mod has no rune"},
                {"pack:new", "{'schema_version':1}", "needs the field executor"},
                {"pack:new", "{'schema_version':1,'executor':'pack:script'}", "executor: no rune of the mod does pack:script"}}) {
            trouble.clear();
            resolve(Map.of(), Map.of(wrong[0], wrong[1]), MagicTables.Edits.NONE);
            assertTrue(trouble.size() == 1 && trouble.getFirst().contains(wrong[2]), wrong[2] + " in " + trouble);
        }
        assertThrows(IllegalArgumentException.class, () -> MaterialEdit.parse(JsonParser.parseString("[]")));
        assertEquals(List.of("motionn"), Fields.strangers(Map.of("motionn", 1, "motion", 1, "energy", 1)));
    }

    private MagicTables.Result resolve(Map<String, String> materials, Map<String, String> runes, MagicTables.Edits last) {
        return MagicTables.resolve(api.materials(), declared, new MagicTables.Files(read(materials, MaterialEdit::parse), read(runes, RuneEdit::parse)), last, selector -> {
            if (selector.contains("nothing_here")) {
                throw new IllegalArgumentException("Invalid item selector: " + selector, new IllegalArgumentException("Unknown item: " + selector));
            }
        }, trouble::add);
    }

    private static <T> Map<String, MagicTables.Read<T>> read(Map<String, String> files, Function<com.google.gson.JsonElement, T> parse) {
        Map<String, MagicTables.Read<T>> read = new HashMap<>();
        files.forEach((id, text) -> {
            try {
                read.put(id, new MagicTables.Read<>(parse.apply(JsonParser.parseString(text)), "a file", null));
            } catch (RuntimeException exception) {
                read.put(id, new MagicTables.Read<>(null, "a file", exception.getMessage()));
            }
        });
        return read;
    }

    private static RuneMaterialDefinition material(MagicTables.Result result, String id) {
        return result.lists().materials().stream().collect(Collectors.toMap(RuneMaterialDefinition::id, Function.identity())).get(id);
    }

    private static RuneDefinition rune(MagicTables.Result result, String id) {
        return result.lists().runes().stream().collect(Collectors.toMap(RuneDefinition::id, Function.identity())).get(id);
    }
}
