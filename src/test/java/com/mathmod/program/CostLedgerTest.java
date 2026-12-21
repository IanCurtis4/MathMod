package com.mathmod.program;

import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.ProgramValidator;
import com.mathmod.runes.RuneRegistry;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CostLedgerTest {
    @Test
    void everyCatalogTheoremLedgerMatchesTheExistingCostModel() {
        RuneRegistry registry = registry();
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            CostLedger ledger = CostLedger.of(preset.graph(), registry);

            assertEquals(
                    ProgramCosts.attributeRequirementsFor(preset.graph(), registry),
                    ledger.attributeTotals(),
                    preset.id() + " attribute lines must sum to the cost plan requirements"
            );
            assertEquals(
                    new ProgramValidator(registry).validate(preset.graph()).budgetUsed(),
                    ledger.total(CostAxis.COMPLEXITY),
                    preset.id() + " complexity lines must sum to the validated budget"
            );
            int fixedWitnesses = ProgramCosts.requirementsFor(preset.graph(), registry).values().stream()
                    .mapToInt(Integer::intValue).sum();
            int itemLines = ledger.lines().stream().filter(CostLedgerLine::isItem).mapToInt(CostLedgerLine::amount).sum();
            assertEquals(fixedWitnesses, itemLines, preset.id() + " fixed witnesses");
            assertTrue(ledger.lines().stream().allMatch(line -> !line.nodeId().isBlank()), preset.id() + " lines need an origin step");
        }
    }

    @Test
    void attributesAreAssignedToTheirAxis() {
        assertEquals(CostAxis.WORK, CostAxis.forAttribute("information"));
        assertEquals(CostAxis.WORK, CostAxis.forAttribute("resonance"));
        assertEquals(CostAxis.PRECISION, CostAxis.forAttribute("precision"));
        assertEquals(CostAxis.MAGNITUDE, CostAxis.forAttribute("motion"));
        assertEquals(CostAxis.MAGNITUDE, CostAxis.forAttribute("restoration"));
    }

    @Test
    void blinkShowsItsFixedPearlAsAMagnitudeWitness() {
        CostLedger ledger = CostLedger.of(ProgramPresets.presetForId("blink").orElseThrow().graph(), registry());
        CostLedgerLine pearl = ledger.lines().stream()
                .filter(line -> line.source().equals("item:minecraft:ender_pearl"))
                .findFirst()
                .orElseThrow();
        assertEquals(CostAxis.MAGNITUDE, pearl.axis());
        assertEquals(CostLedgerLine.FIXED_WITNESS, pearl.origin());
        assertEquals("mathmod:blink_self_to_hit", pearl.runeId());
    }

    @Test
    void metamagicIsListedAsAModifierNotHiddenInTheLines() {
        CostLedger plain = CostLedger.of(ProgramPresets.presetForId("hop").orElseThrow().graph(), registry());
        CostLedger discounted = CostLedger.of(
                ProgramPresets.presetForId("hop").orElseThrow().graph(),
                registry(),
                new CastModifiers(2, 0.30D)
        );
        assertEquals(plain.lines(), discounted.lines());
        assertTrue(plain.modifiers().isEmpty());
        assertEquals(2, discounted.modifiers().size());
        assertEquals(Map.of(
                CostAxis.COMPLEXITY, plain.total(CostAxis.COMPLEXITY),
                CostAxis.WORK, plain.total(CostAxis.WORK),
                CostAxis.MAGNITUDE, plain.total(CostAxis.MAGNITUDE),
                CostAxis.PRECISION, plain.total(CostAxis.PRECISION)
        ), plain.totals());
    }

    private static RuneRegistry registry() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        return registry;
    }
}
