package com.mathmod.acquisition;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RuinMapSettingsTest {
    private static RuinMapSettings parse(String json) {
        return RuinMapSettings.parse(JsonParser.parseString(json));
    }

    @Test
    void shippedFileHoldsTheDefaults() throws Exception {
        assertEquals(RuinMapSettings.DEFAULT, parse(Files.readString(Path.of("src/main/resources/data/mathmod/mathmod/ruin_map.json"))));
        assertEquals(RuinMapSettings.DEFAULT, parse("{\"schema_version\": 1}"));
        assertEquals(new RuinMapSettings(4, 12, 3, 10, 3_072), parse("{\"schema_version\": 1, \"villager_level\": 4}"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[]",
            "{}",
            "{\"schema_version\": 2}",
            "{\"schema_version\": 1, \"price\": 3}",
            "{\"schema_version\": 1, \"emeralds\": 0}",
            "{\"schema_version\": 1, \"emeralds\": 1.5}",
            "{\"schema_version\": 1, \"emeralds\": \"12\"}",
            "{\"schema_version\": 1, \"villager_level\": 6}",
            "{\"schema_version\": 1, \"search_blocks\": 100000}"
    })
    void aBadFileIsRefused(String json) {
        assertThrows(IllegalArgumentException.class, () -> parse(json));
    }
}
