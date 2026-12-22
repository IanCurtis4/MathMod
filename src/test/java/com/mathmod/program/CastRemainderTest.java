package com.mathmod.program;

import com.mathmod.runes.ProgramGraph;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CastRemainderTest {
    @Test
    void halfOfWhatTheItemsOverpayIsLeft() {
        assertEquals(0, left(ProgramPresets.hop()), "a feather pays exactly");
        assertEquals(1, left(ProgramPresets.dash()), "an amethyst pays 4 for a dash of 2");
        assertEquals(4, left(ProgramPresets.alchemicalMantle()), "9 left over, rounded down");
    }

    @Test
    void leftoverCountsOnlyUpToTheCostOfTheProof() {
        assertEquals(0, left(ProgramPresets.rayMarker()), "3 left over from a proof that asks for 1");
        ProgramGraph dash = ProgramPresets.dash();
        List<ResourceSelection> piled = new ArrayList<>(ProgramResources.recommendedFor(dash));
        piled.add(new ResourceSelection("feather", 16));
        assertEquals(1, CastRemainder.units(plan(dash, piled, false, CastModifiers.none())));
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            int asked = ProgramCosts.attributeRequirementsFor(preset.graph()).values().stream().mapToInt(Integer::intValue).sum();
            assertTrue(left(preset.graph()) * 2 <= asked, preset.id());
        }
    }

    @Test
    void whatIsNotSpentLeavesNothing() {
        ProgramGraph dash = ProgramPresets.dash();
        List<ResourceSelection> selections = ProgramResources.recommendedFor(dash);
        assertEquals(0, CastRemainder.units(plan(dash, selections, true, CastModifiers.none())), "creative");
        ProgramCostPlan paid = plan(dash, selections, false, CastModifiers.none());
        assertEquals(0, CastRemainder.units(paid, paid.lines().getFirst().attributes()), "given back by Conservation");
        ProgramGraph marked = ProgramPresets.oreCentroid();
        assertEquals(0, CastRemainder.units(plan(marked,
                List.of(new ResourceSelection("quartz", 3)), false, CastModifiers.none())), "catalysts are kept");
    }

    @Test
    void parsimonyLeavesMoreOver() {
        ProgramGraph wave = ProgramPresets.vectorWave();
        List<ResourceSelection> selections = ProgramResources.recommendedFor(wave);
        assertEquals(2, CastRemainder.units(plan(wave, selections, false, CastModifiers.none())));
        assertEquals(2, CastRemainder.units(plan(wave, selections, false, new CastModifiers(2, 0.0D))),
                "6 left over, but the proof now asks for 4");
    }

    private static int left(ProgramGraph graph) {
        return CastRemainder.units(plan(graph, ProgramResources.recommendedFor(graph), false, CastModifiers.none()));
    }

    private static ProgramCostPlan plan(
            ProgramGraph graph, List<ResourceSelection> selections, boolean creative, CastModifiers modifiers) {
        return ProgramCosts.planForAvailableSelectors(graph, selections, Map.of(), creative, modifiers);
    }
}
