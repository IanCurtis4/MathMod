package com.mathmod.program;

import com.mathmod.runes.ProgramEdge;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnchorProgramPresetTest {
    /** The order of the list on an Anchor, and the names that saved worlds use. */
    @Test
    void theListKeepsItsNineTheoremsInOrder() {
        assertEquals(
                List.of("anchor_pulse", "sacrifice_pulse", "offering_spark", "warding_pulse", "kinetic_transducer", "threshold_beacon",
                        "gradient_lantern", "dimensional_survey", "figure_sweep"),
                Arrays.stream(AnchorProgramPreset.values()).map(AnchorProgramPreset::id).toList()
        );
        for (AnchorProgramPreset preset : AnchorProgramPreset.values()) {
            assertEquals(preset, AnchorProgramPreset.fromId(preset.id()).orElseThrow());
        }
    }

    @Test
    void knownGraphsCanInferPresetIdentity() {
        assertEquals(AnchorProgramPreset.ANCHOR_PULSE, AnchorProgramPreset.infer(ProgramPresets.anchorPulse()).orElseThrow());
        assertEquals(AnchorProgramPreset.SACRIFICE_PULSE, AnchorProgramPreset.infer(ProgramPresets.sacrificePulse()).orElseThrow());
        assertEquals(AnchorProgramPreset.OFFERING_SPARK, AnchorProgramPreset.infer(ProgramPresets.offeringSpark()).orElseThrow());
        assertEquals(AnchorProgramPreset.WARDING_PULSE, AnchorProgramPreset.infer(ProgramPresets.wardingPulse()).orElseThrow());
        assertEquals(AnchorProgramPreset.KINETIC_TRANSDUCER, AnchorProgramPreset.infer(ProgramPresets.kineticTransducer()).orElseThrow());
        assertEquals(AnchorProgramPreset.THRESHOLD_BEACON, AnchorProgramPreset.infer(ProgramPresets.thresholdBeacon()).orElseThrow());
        assertEquals(AnchorProgramPreset.GRADIENT_LANTERN, AnchorProgramPreset.infer(ProgramPresets.gradientLantern()).orElseThrow());
        assertEquals(AnchorProgramPreset.DIMENSIONAL_SURVEY, AnchorProgramPreset.infer(ProgramPresets.dimensionalSurvey()).orElseThrow());
        assertEquals(AnchorProgramPreset.FIGURE_SWEEP, AnchorProgramPreset.infer(ProgramPresets.figureSweep()).orElseThrow());
    }

    @Test
    void legacyExactAmethystGraphsCanInferPresetIdentity() {
        assertEquals(
                AnchorProgramPreset.SACRIFICE_PULSE,
                AnchorProgramPreset.infer(ProgramPresets.sacrificePulse(ProgramPresets.LEGACY_AMETHYST_SACRIFICE_SELECTOR)).orElseThrow()
        );
        assertEquals(
                AnchorProgramPreset.OFFERING_SPARK,
                AnchorProgramPreset.infer(ProgramPresets.offeringSpark(ProgramPresets.LEGACY_AMETHYST_SACRIFICE_SELECTOR)).orElseThrow()
        );
        assertEquals(
                AnchorProgramPreset.WARDING_PULSE,
                AnchorProgramPreset.infer(ProgramPresets.wardingPulse(ProgramPresets.LEGACY_AMETHYST_SACRIFICE_SELECTOR)).orElseThrow()
        );
    }

    @Test
    void unknownPresetIdIsIgnored() {
        assertTrue(AnchorProgramPreset.fromId("mathmod:future_custom_program").isEmpty());
    }

    @Test
    void thresholdBeaconIsATypedExecutableAnchorProof() {
        var result = ProgramStorage.validateExecutable(ProgramPresets.thresholdBeacon());

        assertTrue(result.valid());
        assertTrue(result.budgetUsed() <= ProgramPresets.thresholdBeacon().budgetLimit());
        assertTrue(ProgramCosts.attributeRequirementsFor(ProgramPresets.thresholdBeacon()).containsKey("information"));
        assertTrue(ProgramCosts.attributeRequirementsFor(ProgramPresets.thresholdBeacon()).containsKey("precision"));
    }

    @Test
    void gradientLanternIsATypedBoundedAnchorProof() {
        var graph = ProgramPresets.gradientLantern();
        var result = ProgramStorage.validateExecutable(graph);

        assertTrue(result.valid(), result.issues().toString());
        assertTrue(result.budgetUsed() <= graph.budgetLimit());
        assertTrue(ProgramCosts.attributeRequirementsFor(graph).containsKey("information"));
        assertTrue(ProgramCosts.attributeRequirementsFor(graph).containsKey("space"));
        assertTrue(ProgramCosts.attributeRequirementsFor(graph).containsKey("precision"));
    }

    @Test
    void figureSweepTakesItsReachAndDirectionFromTheFigure() {
        var graph = ProgramPresets.figureSweep();
        var result = ProgramStorage.validateExecutable(graph);

        assertTrue(result.valid(), result.issues().toString());
        assertTrue(result.budgetUsed() <= graph.budgetLimit());
        assertTrue(ProgramCosts.attributeRequirementsFor(graph).containsKey("space"));
        assertTrue(graph.edges().contains(new ProgramEdge("radius", "region", "radius")));
        assertTrue(graph.edges().contains(new ProgramEdge("turn", "direction", "element")));
    }

    @Test
    void dimensionalSurveyIsATypedBoundedAnchorProof() {
        var graph = ProgramPresets.dimensionalSurvey();
        var result = ProgramStorage.validateExecutable(graph);

        assertTrue(result.valid(), result.issues().toString());
        assertTrue(result.budgetUsed() <= graph.budgetLimit());
        assertTrue(ProgramCosts.attributeRequirementsFor(graph).containsKey("information"));
        assertTrue(ProgramCosts.attributeRequirementsFor(graph).containsKey("space"));
        assertTrue(ProgramCosts.attributeRequirementsFor(graph).containsKey("precision"));
    }
}
