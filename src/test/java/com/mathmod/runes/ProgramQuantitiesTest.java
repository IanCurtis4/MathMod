package com.mathmod.runes;

import com.mathmod.kubejs.KubeJsRuneRegistrationApi;
import com.mathmod.kubejs.RuneMaterialDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgramQuantitiesTest {
    private static final Map<String, List<String>> DECIDED = Map.of(
            "energy", List.of("force", "motion", "haste", "transmutation"),
            "inertia", List.of("mechanical"),
            "space", List.of("spatial", "orientation", "symmetry"),
            "duration", List.of("continuity"),
            "information", List.of("information", "sight", "resonance"),
            "precision", List.of("precision"),
            "stability", List.of("stability", "binding", "conservation", "economy", "metamagic", "arcane"),
            "vitality", List.of("vitality", "restoration", "infusion", "decay", "soul", "concealment")
    );

    @Test
    void everyLegacyNameReadsAsItsDecidedQuantity() {
        assertEquals(List.of("energy", "inertia", "space", "duration", "information", "precision", "stability", "vitality"),
                ProgramQuantities.canonicalIds());
        DECIDED.forEach((quantity, names) -> {
            assertEquals(quantity, ProgramQuantities.canonical(quantity));
            names.forEach(name -> assertEquals(quantity, ProgramQuantities.canonical(name), name));
        });
        long legacyNames = DECIDED.entrySet().stream()
                .flatMap(entry -> entry.getValue().stream().filter(name -> !name.equals(entry.getKey())))
                .count();
        assertEquals(legacyNames, ProgramQuantities.aliases().size(), "no alias outside the decided table");
    }

    @Test
    void unknownPackNamesAreKeptButAreNotCanonical() {
        assertEquals("ancient_entropy", ProgramQuantities.canonical(" ancient_entropy "));
        assertFalse(ProgramQuantities.isCanonical("ancient_entropy"));
        assertFalse(ProgramQuantities.isCanonical("motion"));
        assertTrue(ProgramQuantities.isCanonical("energy"));

        RuneMaterialDefinition relic = new RuneMaterialDefinition("relic", "minecraft:stone", 0, 1)
                .withAttribute("ancient_entropy", 2);
        assertEquals(Map.of("ancient_entropy", 2), relic.attributes());
    }

    @Test
    void materialAliasesOfOneQuantityAreAddedAndRedeclaringANameStillReplacesIt() {
        RuneMaterialDefinition salt = new RuneMaterialDefinition("salt", "minecraft:sugar", 0, 1)
                .withAttribute("restoration", 3)
                .withAttribute("vitality", 1);
        assertEquals(Map.of("vitality", 4), salt.attributes());
        assertEquals(4, salt.attributeAmount("vitality"));
        assertEquals(4, salt.attributeAmount("restoration"));

        assertEquals(6, salt.withAttribute("restoration", 5).withConsumed(false).attributeAmount("vitality"));
    }

    @Test
    void runeAliasesOfOneQuantityBecomeOneRequirement() {
        RuneDefinition rune = RuneDefinition.builder("test:rune")
                .attribute("motion", 1)
                .attribute("spatial", 2)
                .attribute("force", 3)
                .purity(RunePurity.EFFECT)
                .build();
        assertEquals(List.of(new AttributeRequirement("energy", 4), new AttributeRequirement("space", 2)),
                rune.attributeRequirements());
        assertEquals(new AttributeRequirement("energy", 6),
                rune.withAttributeRequirement(new AttributeRequirement("haste", 2)).attributeRequirements().getFirst());
    }

    @Test
    void everyBuiltInRuneAndMaterialUsesOnlyCanonicalQuantities() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        registry.definitions().forEach(definition -> definition.attributeRequirements().forEach(requirement ->
                assertTrue(ProgramQuantities.isCanonical(requirement.attribute()), definition.id())));
        new KubeJsRuneRegistrationApi(registry).materials().forEach(material -> material.attributes().keySet().forEach(
                quantity -> assertTrue(ProgramQuantities.isCanonical(quantity), material.id())));
    }
}
