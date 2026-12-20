package com.mathmod.program;

import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.runes.ValidationIssue;
import com.mathmod.runes.ValidationResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgramSaturationAnalyzerTest {
    @Test
    void foldedPushVectorAboveTheEnvelopeIsPredictedAndWarnedButStaysValid() {
        RuneRegistry registry = registry();
        ProgramGraph graph = pushSelf("3", registry);

        List<ProgramSaturation> saturations = ProgramSaturationAnalyzer.predict(graph, registry);

        assertEquals(1, saturations.size());
        ProgramSaturation saturation = saturations.getFirst();
        assertEquals("push", saturation.nodeId());
        assertEquals("vector_length", saturation.parameter());
        assertEquals(3.0D, saturation.requested(), 1.0E-9D);
        assertEquals(ProgramExecutionPolicy.MAX_PUSH_LENGTH, saturation.applied(), 1.0E-9D);

        ValidationResult result = ProgramExecutionPolicy.validateExecutable(graph, registry);
        assertTrue(result.valid(), result.issues().toString());
        assertTrue(result.issues().stream().anyMatch(issue ->
                issue.severity() == ValidationIssue.Severity.WARNING
                        && issue.messageKey().equals(ProgramSaturationAnalyzer.MESSAGE_KEY)
                        && issue.nodeId().equals("push")));
    }

    @Test
    void valuesInsideTheEnvelopeProduceNoWarning() {
        RuneRegistry registry = registry();
        assertTrue(ProgramSaturationAnalyzer.predict(pushSelf("0.35", registry), registry).isEmpty());
    }

    @Test
    void constantsAboveTheirEnvelopeAreReported() {
        RuneRegistry registry = registry();
        ProgramGraph graph = new ProgramGraph(
                List.of(
                        new ProgramNode("self", "mathmod:self_player"),
                        new ProgramNode("position", "mathmod:player_position"),
                        new ProgramNode("sense", "mathmod:sense_nearby_entities", Map.of("radius", "20", "limit", "3"))
                ),
                List.of(
                        new ProgramEdge("self", "position", "player"),
                        new ProgramEdge("position", "sense", "center")
                ),
                "sense",
                32
        );

        List<ProgramSaturation> saturations = ProgramSaturationAnalyzer.predict(graph, registry);

        assertEquals(1, saturations.size());
        assertEquals("radius", saturations.getFirst().parameter());
        assertEquals(ProgramExecutionPolicy.MAX_TARGET_QUERY_RADIUS, saturations.getFirst().applied(), 1.0E-9D);
    }

    @Test
    void noCatalogTheoremIsSilentlySaturated() {
        RuneRegistry registry = registry();
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            assertTrue(ProgramSaturationAnalyzer.predict(preset.graph(), registry).isEmpty(), preset.id());
        }
    }

    @Test
    void executionResultsKeepSaturationsAndTheLegacyConstructor() {
        ProgramSaturation saturation = new ProgramSaturation("n", "mathmod:push_self", "vector_length", 3.0D, 1.5D);
        ProgramExecutionResult saturated = ProgramExecutionResult.success("key", List.of(saturation));
        assertTrue(saturated.saturated());
        assertEquals(List.of(saturation), saturated.saturations());

        ProgramExecutionResult legacy = new ProgramExecutionResult(true, "key", List.of(), Map.of(), Map.of());
        assertTrue(legacy.saturations().isEmpty());
        assertEquals("1.5", ProgramSaturationAnalyzer.format(1.5D));
        assertEquals("8", ProgramSaturationAnalyzer.format(8.0D));
    }

    private static ProgramGraph pushSelf(String upward, RuneRegistry registry) {
        return new ProgramGraph(
                List.of(
                        new ProgramNode("self", "mathmod:self_player"),
                        new ProgramNode("zero", "mathmod:constant_number", Map.of("value", "0")),
                        new ProgramNode("up", "mathmod:constant_number", Map.of("value", upward)),
                        new ProgramNode("vector", "mathmod:vector_from_numbers"),
                        new ProgramNode("push", "mathmod:push_self")
                ),
                List.of(
                        new ProgramEdge("zero", "vector", "x"),
                        new ProgramEdge("up", "vector", "y"),
                        new ProgramEdge("zero", "vector", "z"),
                        new ProgramEdge("self", "push", "player"),
                        new ProgramEdge("vector", "push", "vector")
                ),
                "push",
                32
        );
    }

    private static RuneRegistry registry() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        return registry;
    }
}
