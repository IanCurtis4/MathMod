package com.mathmod.program;

import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.RuneRegistry;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CastBalanceTest {
    @Test
    void cooldownGrowsWithComplexity() {
        assertEquals(10, CastCooldown.ticks(0));
        assertEquals(30, CastCooldown.ticks(10));
        assertEquals(1.5D, CastCooldown.seconds(10));
    }

    @Test
    void parsimonyIsAPercentageRoundedUpFromThreeOn() {
        Map<String, Integer> costs = Map.of("one", 1, "two", 2, "three", 3, "five", 5, "eight", 8);
        assertEquals(Map.of("one", 1, "two", 2, "three", 3, "five", 4, "eight", 6),
                new CastModifiers(1, 0.0D).applyAttributeDiscount(costs));
        Map<String, Integer> half = Map.of("one", 1, "two", 2, "three", 2, "five", 3, "eight", 4);
        assertEquals(half, new CastModifiers(2, 0.0D).applyAttributeDiscount(costs));
        assertEquals(half, new CastModifiers(9, 0.0D).applyAttributeDiscount(costs));
    }

    @Test
    void sixtyFourthUseSpendsOneUnitAndRestartsTheCount() {
        CatalystWear wear = CatalystWear.empty();
        for (int cast = 1; cast < 64; cast++) {
            CatalystWear.Charge charge = wear.charge("quartz", 1);
            assertEquals(0, charge.unitsSpent());
            wear = charge.wear();
        }
        assertEquals(1, wear.castsUntilSpent("quartz", 1));
        assertEquals(64, wear.castsUntilSpent("lapis", 1));
        CatalystWear.Charge last = wear.charge("quartz", 1);
        assertEquals(1, last.unitsSpent());
        assertEquals(CatalystWear.empty(), last.wear());
    }

    @Test
    void everyUnitUsedWearsAndTheRemainderCarriesOver() {
        CatalystWear wear = new CatalystWear(Map.of("quartz", 63));
        CatalystWear.Charge charge = wear.charge("quartz", 3);
        assertEquals(1, charge.unitsSpent());
        assertEquals(Map.of("quartz", 2), charge.wear().uses());
        assertEquals(2, CatalystWear.empty().charge("quartz", 129).unitsSpent());
    }

    @Test
    void pedestalHalvesTheWearAndMovingTheCatalystForgivesNothing() {
        CatalystWear wear = CatalystWear.empty();
        assertEquals(128, wear.castsUntilSpent("quartz", 0, 1));
        for (int cast = 1; cast < 128; cast++) {
            CatalystWear.Charge charge = wear.charge("quartz", 0, 1);
            assertEquals(0, charge.unitsSpent());
            wear = charge.wear();
        }
        assertEquals(1, wear.castsUntilSpent("quartz", 0, 1));
        assertEquals(1, wear.charge("quartz", 0, 1).unitsSpent());
        assertEquals(CatalystWear.empty(), wear.charge("quartz", 0, 1).wear());

        // One cast on the pedestal and one in hand make one use and a half, whatever the order.
        CatalystWear mixed = CatalystWear.empty().charge("quartz", 0, 1).wear().charge("quartz", 1).wear();
        assertEquals(CatalystWear.empty().charge("quartz", 1, 1).wear(), mixed);
        assertEquals(1, mixed.charge("quartz", 0, 125).unitsSpent());
        assertEquals(0, mixed.charge("quartz", 0, 124).unitsSpent());
    }

    @Test
    void wearSurvivesSaving() {
        CatalystWear wear = new CatalystWear(Map.of("quartz", 63, "homuncular_matrix", 7));
        var saved = CatalystWear.CODEC.encodeStart(JsonOps.INSTANCE, wear).getOrThrow();
        assertEquals(wear, CatalystWear.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }

    @Test
    void everyTheoremStillCostsSomethingUnderMaximumParsimony() {
        RuneRegistry runes = new RuneRegistry();
        BuiltInRunes.registerAll(runes);
        CastModifiers strongest = new CastModifiers(CastModifiers.MAX_PARSIMONY_LEVEL, 1.0D);
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            Map<String, Integer> required = strongest.applyAttributeDiscount(
                    ProgramCosts.attributeRequirementsFor(preset.graph(), runes));
            boolean fixedItems = !ProgramCosts.requirementsFor(preset.graph()).isEmpty();
            assertTrue(fixedItems || required.values().stream().anyMatch(amount -> amount > 0), preset.id());
            assertFalse(required.values().stream().anyMatch(amount -> amount < 1), preset.id());
        }
    }
}
