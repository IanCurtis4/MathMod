package com.mathmod.runes;

import org.junit.jupiter.api.Test;

import java.util.TreeSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BuiltInRuneTierTest {
    private final RuneRegistry runes = runes();

    @Test
    void higherTiersHoldExactlyTheDeclaredRunes() {
        assertEquals(new TreeSet<>(Set.of(
                "fill_region", "disintegrate_region", "field_gradient", "soul_bind_entities_plan", "vital_infusion_plan", "resistance_entities_plan",
                "absorption_entities_plan", "combine_effect_plans", "wither_entities_plan"
        )), paths(RuneTier.ARCANE));
        assertEquals(new TreeSet<>(Set.of("parsimony_plan", "conservation_plan", "dimensional_survey")), paths(RuneTier.METAMAGICAL));
        for (String basic : Set.of("vector_cross", "player_frame", "raycast_block", "blink_self_to_hit", "carry_sealed", "number_add")) {
            assertEquals(RuneTier.FUNDAMENTAL, tier(basic), basic);
        }
        for (String refined : Set.of("number_sin", "materialize_construct", "solid_of_revolution", "cyclic_compose", "push_entities_plan", "push_entities_from_plan", "push_entities_along_plan", "write_property_plan", "heal_entities_plan",
                "nearby_blocks", "seal_block", "seal_blocks", "filter_entities", "night_vision_entities_plan", "figure_turn", "figure_radius")) {
            assertEquals(RuneTier.REFINED, tier(refined), refined);
        }
    }

    @Test
    void builtInRuneWithoutATierFailsWhilePackRunesStartAtTierOne() {
        RuneDefinition.Builder builtIn = RuneDefinition.builder("mathmod:untiered")
                .output(RuneType.NUMBER).purity(RunePurity.PURE).requireDeclaredTier();
        assertThrows(IllegalStateException.class, builtIn::build);

        RuneDefinition pack = RuneDefinition.builder("pack:untiered")
                .output(RuneType.NUMBER).purity(RunePurity.PURE).build();
        assertEquals(RuneTier.FUNDAMENTAL, pack.tier());
    }

    private Set<String> paths(RuneTier tier) {
        return runes.definitions().stream().filter(rune -> rune.tier() == tier)
                .map(rune -> rune.id().substring("mathmod:".length()))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private RuneTier tier(String path) {
        return runes.find("mathmod:" + path).orElseThrow().tier();
    }

    private static RuneRegistry runes() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        return registry;
    }
}
