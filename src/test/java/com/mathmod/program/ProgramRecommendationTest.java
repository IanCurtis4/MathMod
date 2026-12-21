package com.mathmod.program;

import com.mathmod.kubejs.KubeJsRuneRegistrationApi;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramValidator;
import com.mathmod.runes.RuneRegistry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgramRecommendationTest {
    private final RuneRegistry runes = runes();
    private final List<RuneMaterialDefinition> materials =
            List.copyOf(new KubeJsRuneRegistrationApi(runes).materials());

    @Test
    void noTheoremRecommendsAnotherModsMaterialWhenNativeOnesCoverIt() {
        List<String> withoutNativeCover = new ArrayList<>();
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            List<ResourceSelection> recommended = ProgramResources.recommendedFor(preset.graph(), runes, materials);
            ProgramCostPlan plan = ProgramCosts.structuralPlanFor(preset.graph(), recommended, runes, materials);
            assertTrue(plan.missingAttributes().isEmpty() && !plan.missingTier() && !plan.missingBudget(),
                    preset.id() + " recommendation must cover attributes, tier and budget: " + recommended);
            if (!nativeCoverExists(preset.graph())) {
                withoutNativeCover.add(preset.id());
                continue;
            }
            for (ResourceSelection selection : recommended) {
                assertTrue(ProgramResources.isNativeMaterial(material(selection.materialId())),
                        preset.id() + " recommends " + selection.materialId());
            }
        }
        assertEquals(List.of(), withoutNativeCover);
    }

    @Test
    void anotherModsMaterialIsStillRecommendedWhenNothingElseCovers() {
        List<RuneMaterialDefinition> onlySteelGivesEnergy = materials.stream()
                .filter(material -> material.attributeAmount("energy") == 0 || material.id().equals("steel"))
                .toList();
        assertEquals(List.of(new ResourceSelection("steel", 1)),
                ProgramResources.recommendedFor(ProgramPresets.hop(), runes, onlySteelGivesEnergy));
    }

    @Test
    void tiesPreferTheMaterialDeclaredWithTheRunesOwnName() {
        assertEquals(List.of(new ResourceSelection("vital_salt", 1)), recommended(ProgramPresets.restorationEquation()));
        assertEquals(List.of(new ResourceSelection("umbral_powder", 1)), recommended(ProgramPresets.umbralVeil()));
    }

    @Test
    void nativeMeansAnyAlternativeFromMinecraftOrMathMod() {
        assertTrue(ProgramResources.isNativeMaterial(selector("minecraft:amethyst_shard,#c:gems/amethyst")));
        assertTrue(ProgramResources.isNativeMaterial(selector("mathmod:vital_salt")));
        assertFalse(ProgramResources.isNativeMaterial(selector("#c:ingots/steel,#forge:ingots/steel")));
        assertFalse(ProgramResources.isNativeMaterial(selector("allthemodium:allthemodium_ingot")));
    }

    /**
     * Independent of the recommender. Quantities are unbounded, so a cover exists exactly when each
     * uncovered attribute, the tier and the budget each have some native material that supplies it.
     */
    private boolean nativeCoverExists(ProgramGraph graph) {
        ProgramCostPlan fixedOnly = ProgramCosts.structuralPlanFor(graph, List.of(), runes, materials);
        Map<String, Integer> required = ProgramCosts.attributeRequirementsFor(graph, runes);
        boolean overBudget = new ProgramValidator(runes).validate(graph).budgetUsed() > graph.budgetLimit();
        List<RuneMaterialDefinition> natives = materials.stream().filter(ProgramResources::isNativeMaterial).toList();
        boolean attributes = fixedOnly.missingAttributes().keySet().stream()
                .allMatch(name -> natives.stream().anyMatch(material -> material.attributeAmount(name) > 0));
        boolean budget = !fixedOnly.missingBudget()
                || natives.stream().anyMatch(material -> material.budgetBonus() > 0);
        boolean tier = !fixedOnly.missingTier() || natives.stream().anyMatch(material ->
                material.tier() >= fixedOnly.requiredTier().level()
                        && (required.keySet().stream().anyMatch(name -> material.attributeAmount(name) > 0)
                        || overBudget && material.budgetBonus() > 0));
        return attributes && budget && tier;
    }

    private List<ResourceSelection> recommended(ProgramGraph graph) {
        return ProgramResources.recommendedFor(graph, runes, materials);
    }

    private RuneMaterialDefinition material(String id) {
        return materials.stream().filter(material -> material.id().equals(id)).findFirst().orElseThrow();
    }

    private static RuneMaterialDefinition selector(String selector) {
        return new RuneMaterialDefinition("test", selector, 0, 1);
    }

    private static RuneRegistry runes() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        return registry;
    }
}
