package com.mathmod.program;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InscriptionCostTest {
    private static final InscriptionCost NOW = new InscriptionCost(1, Map.of("energy", 2, "duration", 1), Map.of());

    @Test
    void theNoticeSaysWhichWayTheCostMoved() {
        assertEquals(InscriptionCost.Kind.SAME, InscriptionCost.change(NOW, NOW).kind());
        assertEquals(InscriptionCost.Kind.HIGHER, kind(Map.of("energy", 1, "duration", 1)));
        assertEquals(InscriptionCost.Kind.HIGHER, kind(Map.of("energy", 2)));
        assertEquals(InscriptionCost.Kind.LOWER, kind(Map.of("energy", 2, "duration", 1, "space", 3)));
        assertEquals(InscriptionCost.Kind.MIXED, kind(Map.of("energy", 1, "duration", 2)));
        assertEquals(Map.of("energy", new InscriptionCost.Amounts(1, 2)),
                InscriptionCost.change(new InscriptionCost(1, Map.of("energy", 1, "duration", 1), Map.of()), NOW).attributes());
    }

    @Test
    void anUnrecordedOrDifferentVersionOnlyGetsTheNeutralNotice() {
        assertEquals(InscriptionCost.Kind.UNKNOWN, InscriptionCost.change(null, NOW).kind());
        var other = InscriptionCost.CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString("{\"version\":9,\"future\":true}")).getOrThrow();
        assertEquals(InscriptionCost.Kind.UNKNOWN, InscriptionCost.change(other, NOW).kind());
    }

    @Test
    void theRecordSurvivesSaving() {
        var saved = InscriptionCost.CODEC.encodeStart(JsonOps.INSTANCE, NOW).getOrThrow();
        assertEquals(NOW, InscriptionCost.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }

    private static InscriptionCost.Kind kind(Map<String, Integer> before) {
        return InscriptionCost.change(new InscriptionCost(1, before, Map.of()), NOW).kind();
    }
}
