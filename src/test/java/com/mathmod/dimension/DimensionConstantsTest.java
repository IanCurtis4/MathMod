package com.mathmod.dimension;

import com.google.gson.JsonParser;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneAspect;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RunePurity;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.runes.RuneType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DimensionConstantsTest {
    private static final Path DEFAULTS = Path.of("src/main/resources/data/minecraft/mathmod/dimension_constants");
    private static final java.util.function.Consumer<String> IGNORED = field -> {
    };
    private static final String NETHER = "minecraft:the_nether";

    @Test
    void shippedProfilesScaleEveryLimitUnderItsCeiling() throws IOException {
        DimensionConstants overworld = shipped("overworld");
        DimensionConstants nether = shipped("the_nether");
        DimensionConstants end = shipped("the_end");
        assertTrue(overworld.isNeutral());
        assertEquals(Set.of(RuneAspect.AQUATIC), nether.blockedAspects());
        assertTrue(end.blockedAspects().isEmpty());
        for (RangeEnvelope envelope : RangeEnvelope.values()) {
            assertEquals(envelope.base(), overworld.limit(envelope));
            assertEquals(Math.min(envelope.ceiling(), envelope.base() * 2.0D), nether.limit(envelope));
            assertEquals(envelope.base() * 0.5D, end.limit(envelope));
        }
    }

    @Test
    void noAcceptedScalePassesTheServerCeiling() {
        DimensionConstants strongest =
                new DimensionConstants(NETHER, DimensionConstants.MAX_RANGE_SCALE, Set.of());
        for (RangeEnvelope envelope : RangeEnvelope.values()) {
            assertTrue(envelope.ceiling() >= envelope.base(), envelope.name());
            assertEquals(envelope.ceiling(), strongest.limit(envelope));
        }
    }

    @Test
    void dimensionWithoutProfileInheritsTheOverworld() {
        assertEquals(DimensionConstants.neutral("pack:moon"),
                DimensionConstantsServices.resolve(Map.of(), "pack:moon"));
        DimensionConstants overworld = new DimensionConstants(DimensionConstants.OVERWORLD, 1.5D, Set.of(RuneAspect.VITAL));
        assertEquals(new DimensionConstants("pack:moon", 1.5D, Set.of(RuneAspect.VITAL)),
                DimensionConstantsServices.resolve(Map.of(DimensionConstants.OVERWORLD, overworld), "pack:moon"));
    }

    @Test
    void rejectedFileKeepsOnlyItsOwnLastGoodProfile() {
        DimensionConstants oldNether = new DimensionConstants(NETHER, 2.0D, Set.of());
        DimensionConstants removed = new DimensionConstants("pack:moon", 3.0D, Set.of());
        DimensionConstants end = new DimensionConstants("minecraft:the_end", 0.5D, Set.of());
        assertEquals(Map.of(NETHER, oldNether, "minecraft:the_end", end), DimensionConstantsServices.merge(
                Map.of(NETHER, oldNether, "pack:moon", removed), Map.of("minecraft:the_end", end), Set.of(NETHER)));
        assertEquals(Map.of(), DimensionConstantsServices.merge(Map.of(), Map.of(), Set.of(NETHER)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[]",
            "{}",
            "{\"schema_version\":2}",
            "{\"schema_version\":1,\"range\":2}",
            "{\"schema_version\":1,\"range_scale\":\"2\"}",
            "{\"schema_version\":1,\"range_scale\":0}",
            "{\"schema_version\":1,\"range_scale\":-1}",
            "{\"schema_version\":1,\"range_scale\":100}",
            "{\"schema_version\":1,\"blocked_aspects\":\"aquatic\"}",
            "{\"schema_version\":1,\"blocked_aspects\":[\"water\"]}",
            "{\"schema_version\":1,\"blocked_aspects\":[3]}"
    })
    void invalidProfileIsRejected(String json) {
        assertThrows(IllegalArgumentException.class, () -> parse(json));
    }

    @Test
    void reservedFieldsAreAcceptedWithoutEffect() {
        assertTrue(parse("{\"schema_version\":1,\"gravity_scale\":0.2,\"amplified_aspects\":{\"igneous\":1.5}}").isNeutral());
    }

    @Test
    void blockedRuneIsNamedWithItsAspect() throws IOException {
        RuneRegistry registry = new RuneRegistry();
        registry.register(RuneDefinition.builder("pack:tide").output(RuneType.UNIT).purity(RunePurity.EFFECT).aspect(RuneAspect.AQUATIC).build());
        ProgramGraph graph = new ProgramGraph(List.of(new ProgramNode("step", "pack:tide")), List.of(), "step", 64);
        assertEquals(new DimensionConstants.BlockedRune("step", "pack:tide", RuneAspect.AQUATIC),
                shipped("the_nether").firstBlocked(graph, registry).orElseThrow());
        assertTrue(shipped("overworld").firstBlocked(graph, registry).isEmpty());
        assertTrue(shipped("the_end").firstBlocked(graph, registry).isEmpty());
    }

    private static DimensionConstants shipped(String name) throws IOException {
        return DimensionConstantsParser.parse(
                "minecraft:" + name, JsonParser.parseString(Files.readString(DEFAULTS.resolve(name + ".json"))), IGNORED);
    }

    private static DimensionConstants parse(String json) {
        return DimensionConstantsParser.parse(NETHER, JsonParser.parseString(json), IGNORED);
    }
}
