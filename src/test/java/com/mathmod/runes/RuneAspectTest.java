package com.mathmod.runes;

import com.mathmod.kubejs.KubeJsCompat;
import com.mathmod.kubejs.MathModKubeJS;
import com.mathmod.program.ProgramPresets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuneAspectTest {
    @BeforeEach
    @AfterEach
    void resetCompat() {
        KubeJsCompat.resetForTests();
    }

    @Test
    void builtInRunesDeclareExactlyTheDecidedAspects() {
        Map<String, Set<RuneAspect>> expected = new HashMap<>();
        expect(expected, RuneAspect.SPATIAL, "blink_self_to_hit", "carry_sealed");
        expect(expected, RuneAspect.KINETIC, "push_self", "push_entities_plan", "push_entities_from_plan", "push_entities_along_plan", "pulse_nearby_entities",
                "launch_construct", "speed_entities_plan");
        expect(expected, RuneAspect.VITAL, "heal_entities_plan", "cleanse_entities_plan",
                "resistance_entities_plan", "absorption_entities_plan", "vital_infusion_plan");
        expect(expected, RuneAspect.UMBRAL, "invisibility_entities_plan", "wither_entities_plan", "soul_bind_entities_plan");
        expect(expected, RuneAspect.SENSORY, "night_vision_entities_plan");
        expect(expected, RuneAspect.METAMAGIC, "parsimony_plan", "conservation_plan");

        Map<String, Set<RuneAspect>> actual = new HashMap<>();
        registry().definitions().stream()
                .filter(definition -> !definition.aspects().isEmpty())
                .forEach(definition -> actual.put(definition.id(), definition.aspects()));
        assertEquals(expected, actual);
    }

    @Test
    void aProofHasTheUnionOfItsRunesAspects() {
        RuneRegistry registry = registry();
        assertEquals(Set.of(RuneAspect.KINETIC), RuneAspect.of(ProgramPresets.hop(), registry));
        assertEquals(Set.of(RuneAspect.KINETIC, RuneAspect.SENSORY),
                RuneAspect.of(ProgramPresets.alchemicalMantle(), registry));
        assertEquals(Set.of(), RuneAspect.of(new ProgramGraph(
                List.of(new ProgramNode("n", "pack:missing", Map.of())), List.of(), "n", 1), registry));
    }

    @Test
    void aspectsSurviveRuneTuning() {
        RuneDefinition tuned = registry().update("mathmod:push_self",
                definition -> definition.withBudgetCost(9).withEnabled(false).withoutAttributeRequirements());
        assertEquals(Set.of(RuneAspect.KINETIC), tuned.aspects());
    }

    @Test
    void packRunesDeclareKnownAspectsOnly() {
        MathModKubeJS.rune("pack:tide_mark")
                .input("position", "vec3")
                .output("unit")
                .executorKey("debug_marker")
                .aspect("aquatic")
                .aspect("vital")
                .register();
        RuneRegistry registry = registry();
        KubeJsCompat.createApi(registry);
        assertEquals(Set.of(RuneAspect.AQUATIC, RuneAspect.VITAL),
                registry.find("pack:tide_mark").orElseThrow().aspects());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> MathModKubeJS.rune("pack:bad").aspect("watery"));
        assertTrue(error.getMessage().contains("pack:bad"));
        assertTrue(error.getMessage().contains("'watery'"));
        assertTrue(error.getMessage().contains("aquatic, igneous"));
    }

    @Test
    void packRunesInheritTheAspectsOfTheirExecutorsBuiltInRune() {
        MathModKubeJS.rune("pack:quiet_heal").output("effect_plan").executorKey("heal_entities_plan").register();
        MathModKubeJS.rune("pack:tidal_heal").output("effect_plan").executorKey("heal_entities_plan")
                .aspect("aquatic").register();
        RuneRegistry registry = registry();
        KubeJsCompat.createApi(registry);
        assertEquals(Set.of(RuneAspect.VITAL), registry.find("pack:quiet_heal").orElseThrow().aspects());
        assertEquals(Set.of(RuneAspect.AQUATIC, RuneAspect.VITAL),
                registry.find("pack:tidal_heal").orElseThrow().aspects());
    }

    private static void expect(Map<String, Set<RuneAspect>> expected, RuneAspect aspect, String... paths) {
        for (String path : paths) {
            expected.put("mathmod:" + path, Set.of(aspect));
        }
    }

    private static RuneRegistry registry() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        return registry;
    }
}
