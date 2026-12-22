package com.mathmod.program;

import com.mathmod.kubejs.KubeJsRuneRegistrationApi;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.runes.RuneRegistry;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreparedWitnessesTest {
    private final RuneRegistry runes = runes();
    private final List<RuneMaterialDefinition> materials =
            List.copyOf(new KubeJsRuneRegistrationApi(runes).materials());
    private final Map<String, Integer> plenty = ProgramQuantities.canonicalIds().stream()
            .collect(Collectors.toMap(quantity -> quantity, quantity -> 64));

    @Test
    void everyQuantityHasAWitnessWorthOnePoint() {
        for (String quantity : ProgramQuantities.canonicalIds()) {
            RuneMaterialDefinition witness = material(PreparedWitnesses.id(quantity));
            assertTrue(PreparedWitnesses.isPrepared(witness) && witness.consumed(), quantity);
            assertEquals(Map.of(quantity, 1), witness.attributes());
            assertEquals(0, witness.budgetBonus());
            assertEquals(1, witness.tier());
        }
    }

    @Test
    void pressingKeepsEveryPointOfWhatProofsSpend() {
        assertEquals(Map.of("energy", 2, "precision", 1, "stability", 1), PreparedWitnesses.press(material("amethyst")));
        assertEquals(List.of("energy", "precision", "stability"),
                List.copyOf(PreparedWitnesses.press(material("amethyst")).keySet()), "always in the same order");
        for (RuneMaterialDefinition material : materials) {
            boolean pressable = material.consumed() && !PreparedWitnesses.isPrepared(material);
            assertEquals(pressable ? material.attributes() : Map.of(), PreparedWitnesses.press(material), material.id());
        }
        assertEquals(Map.of(), PreparedWitnesses.press(material("quartz")), "a catalyst is kept, not pressed");
        assertEquals(Map.of(), PreparedWitnesses.press(material("energy_witness")));
        assertEquals(Map.of(), PreparedWitnesses.press(material("feather").withAttribute("pack:mana", 1)),
                "an attribute outside the 8 quantities would be lost");
    }

    @Test
    void withoutWitnessesAtHandNoPreparationAsksForThem() {
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            assertTrue(recommended(preset.graph(), Map.of()).stream()
                    .noneMatch(selection -> selection.materialId().endsWith("_witness")), preset.id());
        }
    }

    @Test
    void witnessesAtHandPayExactlyWhatTheProofAsks() {
        assertEquals(List.of(new ResourceSelection("energy_witness", 2)), recommended(ProgramPresets.dash(), Map.of("energy", 2)));
        assertEquals(recommended(ProgramPresets.dash(), Map.of()), recommended(ProgramPresets.dash(), Map.of("energy", 1)),
                "a quantity is covered whole or not at all");
    }

    @Test
    void witnessesNeverBreakAPreparationNorPayTwice() {
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            List<ResourceSelection> selections = recommended(preset.graph(), plenty);
            ProgramCostPlan plan = ProgramCosts.structuralPlanFor(preset.graph(), selections, runes, materials);
            assertTrue(plan.missingAttributes().isEmpty() && !plan.missingTier() && !plan.missingBudget(),
                    preset.id() + ": " + selections);
            Map<String, Integer> provided = new LinkedHashMap<>();
            plan.lines().forEach(line -> line.attributes().forEach((name, amount) -> provided.merge(name, amount, Integer::sum)));
            Map<String, Integer> asked = ProgramCosts.attributeRequirementsFor(preset.graph(), runes);
            for (ResourceSelection selection : selections) {
                RuneMaterialDefinition material = material(selection.materialId());
                if (PreparedWitnesses.isPrepared(material)) {
                    String quantity = material.attributes().keySet().iterator().next();
                    assertEquals(asked.get(quantity), provided.get(quantity), preset.id() + " overpays " + quantity);
                }
            }
        }
    }

    private List<ResourceSelection> recommended(ProgramGraph graph, Map<String, Integer> prepared) {
        return ProgramResources.recommendedFor(graph, runes, materials, prepared);
    }

    private RuneMaterialDefinition material(String id) {
        return materials.stream().filter(material -> material.id().equals(id)).findFirst().orElseThrow();
    }

    private static RuneRegistry runes() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        return registry;
    }
}
