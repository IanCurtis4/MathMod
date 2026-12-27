package com.mathmod.tables;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramText;
import com.mathmod.program.TalismanPreset;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.tables.TheoremTable.Read;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The files of ready-made magics: what they change, what stays, and what a pack hears when one is wrong. */
class TheoremTest {
    private static final String HOP = "mathmod:hop";
    private static final String OFF = "{\"schema_version\": 1, \"enabled\": false}";

    private final List<String> said = new ArrayList<>();

    @AfterEach
    void shipped() {
        TheoremTable.reset();
    }

    private static String theorem(String name, ProgramGraph program) {
        return TheoremEdit.file(name, program).toString();
    }

    private void publish(Map<String, String> files) {
        said.clear();
        Map<String, Read> read = new TreeMap<>();
        files.forEach((id, text) -> {
            try {
                read.put(id, new Read(TheoremEdit.parse(JsonParser.parseString(text)), id, null));
            } catch (RuntimeException exception) {
                read.put(id, new Read(null, id, exception.getMessage()));
            }
        });
        TheoremTable.publish(read, any -> { }, any -> 100, 1000, said::add);
    }

    private static List<String> offered() {
        return ProgramPresets.talismanPresets().stream().map(TalismanPreset::id).toList();
    }

    private static TalismanPreset find(String id) {
        return ProgramPresets.talismanPresets().stream().filter(one -> one.id().equals(id)).findFirst().orElseThrow();
    }

    private static void refused(String words, String text) {
        String message = assertThrows(IllegalArgumentException.class, () -> TheoremEdit.parse(JsonParser.parseString(text)).over("pack:one", null, 1)).getMessage();
        assertTrue(message.contains(words), message);
    }

    @Test
    void withoutAFileNothingChanges() {
        publish(Map.of());
        assertEquals(ProgramPresets.ofTheMod(), ProgramPresets.talismanPresets());
        assertTrue(said.isEmpty());
    }

    @Test
    void aPackAddsChangesAndTurnsOff() {
        publish(Map.of("pack:high_hop", theorem("Salto alto", ProgramPresets.arcLeap()), HOP, OFF, "mathmod:dash", "{\"schema_version\": 1, \"name\": \"Corrida\"}"));
        assertTrue(said.isEmpty(), said.toString());
        assertEquals(ProgramPresets.ofTheMod().size(), offered().size(), "one more and one less");
        assertFalse(offered().contains(HOP));
        assertEquals("pack:high_hop", offered().getLast(), "those of packs come after those of the mod");
        TalismanPreset added = find("pack:high_hop");
        assertEquals("Salto alto", added.nameKey());
        assertEquals(ProgramPresets.arcLeap(), added.graph());
        TalismanPreset own = ProgramPresets.ofTheMod("mathmod:dash").orElseThrow();
        TalismanPreset dash = find("mathmod:dash");
        assertEquals("Corrida", dash.nameKey());
        assertEquals(own.graph(), dash.graph(), "a field left out keeps the value of the mod");
        assertEquals(own.buttonId(), dash.buttonId());
        assertEquals(own.formula(), dash.formula());
        assertEquals(ProgramPresets.ofTheMod().size(), new java.util.HashSet<>(ProgramPresets.talismanPresets().stream().map(TalismanPreset::buttonId).toList()).size(), "no two have the same number");

        publish(Map.of());
        assertEquals(ProgramPresets.ofTheMod(), ProgramPresets.talismanPresets(), "without the pack everything is as before");
        assertTrue(ProgramPresets.isGone(added.buttonId()), "a late click is told that it is gone");
        publish(Map.of("pack:another", theorem("Outro", ProgramPresets.hop()), "pack:high_hop", theorem("Salto alto", ProgramPresets.arcLeap())));
        assertEquals(added.buttonId(), find("pack:high_hop").buttonId(), "it keeps its number");
        assertFalse(find("pack:another").buttonId() == added.buttonId());
    }

    @Test
    void aNewProgramBringsItsOwnFormula() {
        JsonObject json = TheoremEdit.file(ProgramPresets.ofTheMod(HOP).orElseThrow());
        assertEquals(TheoremEdit.parse(json).program(), ProgramPresets.hop(), "what the command writes is read back");
        JsonObject changed = new JsonObject();
        changed.addProperty("schema_version", 1);
        changed.add("program", TheoremEdit.file("any", ProgramPresets.dash()).get("program"));
        publish(Map.of(HOP, changed.toString()));
        assertEquals(ProgramText.of(ProgramPresets.dash()), find(HOP).formula());
        assertEquals(find(HOP).formula(), find(HOP).catalogFormula());
    }

    @Test
    void theLastValidOneStays() {
        publish(Map.of("pack:one", "{\"schema_version\": 1, \"name\": \"Um\"}"));
        assertTrue(said.getFirst().contains("program") && said.getFirst().contains("There is no such theorem now"), said.toString());
        publish(Map.of("pack:one", theorem("Um", ProgramPresets.hop())));
        publish(Map.of("pack:one", "{\"schema_version\": 1, \"name\": 4}"));
        assertTrue(said.getFirst().contains("name") && said.getFirst().contains("The last valid one stays"), said.toString());
        assertEquals("Um", find("pack:one").nameKey());
        publish(Map.of(HOP, "{\"schema_version\": 1, \"price\": 4}"));
        assertTrue(said.getFirst().contains("price") && said.getFirst().contains("The one of the mod stays"), said.toString());
        publish(Map.of("mathmod:nothing", OFF));
        assertTrue(said.getFirst().contains("the mod has no theorem mathmod:nothing"), said.toString());
    }

    @Test
    void refusalsNameTheField() {
        refused("name", OFF.replace("false", "true"));
        refused("category must be one of [", "{\"schema_version\": 1, \"category\": \"war\"}");
        refused("tradition must be one of [", "{\"schema_version\": 1, \"tradition\": \"nobody\"}");
        refused("program", "{\"schema_version\": 1, \"name\": \"Um\", \"program\": {\"nodes\": 4}}");
        refused("schema_version", "{\"name\": \"Um\"}");
        String message = assertThrows(IllegalArgumentException.class, () -> TheoremEdit.parse(JsonParser.parseString(theorem("Um", ProgramPresets.hop()))).over("mathmod:mine", null, 1)).getMessage();
        assertTrue(message.contains("namespace of its own"), message);
    }

    @Test
    void theMessageToThePlayersHasAnEnd() {
        Map<String, String> many = new TreeMap<>();
        for (int i = 0; i < 11; i++) {
            many.put("pack:one_" + (char) ('a' + i), theorem("Um", ProgramPresets.hop()));
        }
        publish(many);
        assertEquals(ProgramPresets.ofTheMod().size() + 10, offered().size());
        assertTrue(said.size() == 1 && said.getFirst().contains("pack:one_k") && said.getFirst().contains("no room"), said.toString());
    }

    @Test
    void oneAlwaysStays() {
        Map<String, String> all = new TreeMap<>();
        ProgramPresets.ofTheMod().forEach(own -> all.put(own.id(), OFF));
        publish(all);
        assertEquals(List.of(HOP), offered());
        assertEquals(1, said.size());
    }

    @Test
    void aProgramIsWrittenAsFunctionsOfFunctions() {
        assertEquals("push_self(self_player, (0, 0.35, 0))", ProgramText.of(ProgramPresets.hop()));
        for (TalismanPreset one : ProgramPresets.ofTheMod()) {
            String text = ProgramText.of(one.graph());
            assertTrue(!text.contains("?") && text.length() <= 200, one.id() + ": " + text);
        }
        ProgramGraph circle = new ProgramGraph(List.of(new ProgramNode("a", "mathmod:number_cos", Map.of())), List.of(new ProgramEdge("a", "a", "x")), "a", 16);
        assertTrue(ProgramText.of(circle).contains("?"), "it comes to an end: " + ProgramText.of(circle));
    }
}
