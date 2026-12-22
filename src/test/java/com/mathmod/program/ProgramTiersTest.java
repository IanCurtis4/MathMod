package com.mathmod.program;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProgramTiersTest {
    @Test
    void theseTheoremsCanBeInscribedWithoutADemonstrationTable() {
        Set<String> inHand = ProgramPresets.talismanPresets().stream()
                .filter(preset -> ProgramTiers.requiredTier(preset.graph()).level() <= ProgramTiers.IN_HAND.level())
                .map(preset -> preset.id().substring("mathmod:".length()))
                .collect(Collectors.toSet());

        assertEquals(Set.of("hop", "dash", "arc_leap", "recoil", "right_angle", "planar_dash", "oblique_leap",
                "orthogonal_step", "blink", "ray_marker", "factored_leap"), inHand);
    }
}
