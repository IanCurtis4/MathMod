package com.mathmod.ruin;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The files of the giant ruins, and what happens when one of them is bad. */
class GreatRuinRuleTest {
    private static final String TALLER = "{\"schema_version\": 1, \"height\": 48}";

    private final List<String> said = new ArrayList<>();

    @AfterEach
    void nothingStays() {
        GreatRuins.forget();
    }

    private static GreatRuinRule parse(GreatRuin ruin, String json) {
        return GreatRuinRule.parse(ruin, JsonParser.parseString(json));
    }

    private void publish(GreatRuin ruin, GreatRuins.Read read) {
        Map<GreatRuin, GreatRuins.Read> all = new EnumMap<>(GreatRuin.class);
        all.put(ruin, read);
        GreatRuins.publish(all, said::add);
    }

    @ParameterizedTest
    @EnumSource(GreatRuin.class)
    void theShippedFileIsTheRuleOfTheMod(GreatRuin ruin) throws Exception {
        assertEquals(ruin.shipped(), parse(ruin, Files.readString(Path.of("src/main/resources/data/mathmod/mathmod/great_ruins/" + ruin.id() + ".json"))));
        assertEquals(ruin.shipped(), parse(ruin, "{\"schema_version\": 1}"), "a field left out keeps the value of the mod");
        assertEquals(ruin.shipped(), GreatRuinRule.parse(ruin, ruin.shipped().json(ruin)), "a piece of the world remembers it");
    }

    @Test
    void aFieldChangesAlone() {
        GreatRuinRule taller = parse(GreatRuin.TOWERS, TALLER);
        assertEquals(48, taller.height());
        assertEquals(GreatRuin.TOWERS.shipped().blocks(), taller.blocks());
        assertEquals("minecraft:dirt", parse(GreatRuin.DOME, "{\"schema_version\": 1, \"blocks\": {\"wall\": \"minecraft:dirt\"}}").blocks().wall());
        assertTrue(parse(GreatRuin.SUM, "{\"schema_version\": 1, \"teaches\": {\"grants\": []}}").grants().isEmpty());
        assertTrue(GreatRuin.SUM.shipped().enabled() && !parse(GreatRuin.SUM, "{\"schema_version\": 1, \"enabled\": false}").enabled(), "one is not to be found in new land");
        assertEquals(40, parse(GreatRuin.MERIDIANS, "{\"schema_version\": 1, \"radius\": 40}").height(), "the arcs are as high as they are wide");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[]",
            "{}",
            "{\"schema_version\": 2}",
            "{\"schema_version\": 1, \"size\": 3}",
            "{\"schema_version\": 1, \"radius\": 200}",
            "{\"schema_version\": 1, \"radius\": 28.5}",
            "{\"schema_version\": 1, \"height\": 300}",
            "{\"schema_version\": 1, \"standing\": 0}",
            "{\"schema_version\": 1, \"thickness\": \"2\"}",
            "{\"schema_version\": 1, \"blocks\": {\"roof\": \"minecraft:dirt\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"wall\": 1}}",
            "{\"schema_version\": 1, \"chest\": \"nowhere\"}",
            "{\"schema_version\": 1, \"teaches\": {\"grants\": [{\"kind\": \"spell\", \"id\": \"mathmod:x\"}]}}",
            "{\"schema_version\": 1, \"teaches\": {\"figures\": [\"round\"]}}"
    })
    void aBadFileIsRefused(String json) {
        assertThrows(IllegalArgumentException.class, () -> parse(GreatRuin.DOME, json));
    }

    /** Whoever writes the file reads the range of that ruin, not one that is wider than it. */
    @ParameterizedTest
    @CsvSource({
            "TOWERS, radius, 99, between 18 and 32",
            "HOURGLASS, radius, 99, between 13 and 24",
            "HOURGLASS, height, 20, between 39 and 80",
            "MERIDIANS, radius, 99, between 24 and 80",
            "DOME, radius, 99, between 16 and DOME",
            "DOME, height, 20, between 22 and 80",
            "TOWERS, height, 99, between 16 and 80",
            "SUM, radius, 99, must be 16"
    })
    void theWarningNamesTheRangeOfThatRuin(GreatRuin ruin, String field, int value, String range) {
        String why = assertThrows(IllegalArgumentException.class, () -> parse(ruin, "{\"schema_version\": 1, \"" + field + "\": " + value + "}")).getMessage();
        assertTrue(why.startsWith(field) && why.contains(range.replace("DOME", String.valueOf(ruin.shipped().height() - 6))), why);
    }

    @Test
    void theHeightThatFollowsFromTheRadiusIsNotInAFile() {
        for (GreatRuin ruin : List.of(GreatRuin.MERIDIANS, GreatRuin.SUM)) {
            assertThrows(IllegalArgumentException.class, () -> parse(ruin, TALLER));
        }
    }

    @Test
    void aBadFileAtTheStartLeavesTheRuleOfTheMod() {
        publish(GreatRuin.TOWERS, new GreatRuins.Read(null, "a pack: height must be between 16 and 80"));
        assertEquals(GreatRuin.TOWERS.shipped(), GreatRuins.rule(GreatRuin.TOWERS));
        assertEquals(1, said.size());
        assertTrue(said.getFirst().contains("the one that the mod ships counts"), said.getFirst());
    }

    @Test
    void aBadFileLaterLeavesTheLastValidOne() {
        GreatRuinRule taller = parse(GreatRuin.TOWERS, TALLER);
        publish(GreatRuin.TOWERS, new GreatRuins.Read(taller, null));
        for (int time = 0; time < 2; time++) {
            publish(GreatRuin.TOWERS, new GreatRuins.Read(null, "a pack: height must be between 16 and 80"));
            assertEquals(taller, GreatRuins.rule(GreatRuin.TOWERS));
        }
        assertEquals(2, said.size());
        assertTrue(said.getFirst().contains("last valid rule stays"), said.getFirst());
        publish(GreatRuin.TOWERS, GreatRuins.Read.NOTHING);
        assertEquals(GreatRuin.TOWERS.shipped(), GreatRuins.rule(GreatRuin.TOWERS), "without any file, the mod decides");
    }
}
