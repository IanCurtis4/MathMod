package com.mathmod.block;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RemainderSettingsTest {
    @Test
    void shippedFileHoldsTheDefaults() throws IOException {
        assertEquals(RemainderSettings.DEFAULT, parse(Files.readString(
                Path.of("src/main/resources/data/mathmod/mathmod/remainder.json"))));
    }

    @Test
    void rateGoesFromTwoAndAHalfToTenPerHour() {
        assertEquals(2.5D, RemainderSettings.DEFAULT.unitsPerHour(0));
        assertEquals(5.0D, RemainderSettings.DEFAULT.unitsPerHour(5));
        assertEquals(10.0D, RemainderSettings.DEFAULT.unitsPerHour(15));
        assertEquals(10.0D, RemainderSettings.DEFAULT.unitsPerHour(1_000));
    }

    @Test
    void missingFieldsKeepTheirDefaults() {
        assertEquals(RemainderSettings.DEFAULT, parse("{\"schema_version\": 1}"));
        assertEquals(new RemainderSettings(0.0D, 10.0D, 64, 8, 512, 25.0D, 1_728, 8, 50.0D), parse("""
                {"schema_version": 1, "gnomon_units_per_hour": {"weakest": 0}, "anchor_price_per_amethyst": 8}"""));
    }

    @Test
    void theStrongestAcceptedRateStillGivesLessThanOneUnitAStep() {
        RemainderSettings strongest = new RemainderSettings(
                RemainderSettings.MAX_PER_HOUR, RemainderSettings.MAX_PER_HOUR, RemainderSettings.MAX_CAPACITY, 1, 1, 25.0D, 1_728, 8, 50.0D);
        assertEquals(12_000, GnomonClock.empty().work(0L, strongest.pointsPerTick(15))
                .work(1_000_000L, strongest.pointsPerTick(15)).progress());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[]",
            "{}",
            "{\"schema_version\": 2}",
            "{\"schema_version\": 1, \"cistern_size\": 64}",
            "{\"schema_version\": 1, \"gnomon_units_per_hour\": 10}",
            "{\"schema_version\": 1, \"gnomon_units_per_hour\": {\"max\": 10}}",
            "{\"schema_version\": 1, \"gnomon_units_per_hour\": {\"weakest\": 11}}",
            "{\"schema_version\": 1, \"gnomon_units_per_hour\": {\"weakest\": -1}}",
            "{\"schema_version\": 1, \"gnomon_units_per_hour\": {\"strongest\": 61}}",
            "{\"schema_version\": 1, \"gnomon_units_per_hour\": {\"strongest\": \"10\"}}",
            "{\"schema_version\": 1, \"cistern_capacity\": 0}",
            "{\"schema_version\": 1, \"cistern_capacity\": 1025}",
            "{\"schema_version\": 1, \"cistern_capacity\": 10.5}",
            "{\"schema_version\": 1, \"anchor_price_per_amethyst\": 0}",
            "{\"schema_version\": 1, \"anchor_price_per_amethyst\": 65}",
            "{\"schema_version\": 1, \"network_items_per_unit\": 0}",
            "{\"schema_version\": 1, \"network_items_per_unit\": 1000001}",
            "{\"schema_version\": 1, \"ward_radius_for_one_per_hour\": 0}",
            "{\"schema_version\": 1, \"ward_radius_for_one_per_hour\": 1001}",
            "{\"schema_version\": 1, \"chamber_items_per_block\": 0}",
            "{\"schema_version\": 1, \"chamber_items_per_block\": 10001}",
            "{\"schema_version\": 1, \"chamber_kinds_per_slice\": 65}",
            "{\"schema_version\": 1, \"chamber_surface_for_one_per_hour\": 0.5}"
    })
    void badFilesAreRefused(String json) {
        assertThrows(IllegalArgumentException.class, () -> parse(json));
    }

    private static RemainderSettings parse(String json) {
        return RemainderSettings.parse(JsonParser.parseString(json));
    }
}
