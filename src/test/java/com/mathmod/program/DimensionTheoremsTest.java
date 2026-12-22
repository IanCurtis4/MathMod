package com.mathmod.program;

import com.mathmod.dimension.DimensionConstants;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.RuneAspect;
import com.mathmod.runes.RuneRegistry;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the shipped constants do to the 34 theorems. Same table as docs/E3_DIMENSION_CONSTANTS.md. */
class DimensionTheoremsTest {
    private static final DimensionConstants OVERWORLD = DimensionConstants.neutral(DimensionConstants.OVERWORLD);
    private static final DimensionConstants NETHER =
            new DimensionConstants("minecraft:the_nether", 2.0D, Set.of(RuneAspect.AQUATIC));
    private static final DimensionConstants END = new DimensionConstants("minecraft:the_end", 0.5D, Set.of());

    private final RuneRegistry runes = new RuneRegistry();

    DimensionTheoremsTest() {
        BuiltInRunes.registerAll(runes);
    }

    @Test
    void overworldAndNetherLeaveEveryTheoremAsItWas() {
        assertEquals(34, ProgramPresets.talismanPresets().size());
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            for (DimensionConstants constants : new DimensionConstants[]{OVERWORLD, NETHER}) {
                assertTrue(constants.firstBlocked(preset.graph(), runes).isEmpty(), preset.id());
                assertEquals(ProgramCosts.attributeRequirementsFor(preset.graph(), runes),
                        ProgramCosts.attributeRequirementsFor(preset.graph(), runes, constants), preset.id());
                assertTrue(ProgramSaturationAnalyzer.predict(preset.graph(), runes, constants).isEmpty(), preset.id());
            }
        }
    }

    @Test
    void endCutsTheTheoremsThatReachTooFar() {
        Map<String, String> changed = new TreeMap<>();
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            assertTrue(END.firstBlocked(preset.graph(), runes).isEmpty(), preset.id());
            String cuts = String.join(",", ProgramSaturationAnalyzer.predict(preset.graph(), runes, END).stream()
                    .map(cut -> cut.requested() + ">" + cut.applied()).toList());
            Map<String, Integer> before = ProgramCosts.attributeRequirementsFor(preset.graph(), runes);
            Map<String, Integer> after = ProgramCosts.attributeRequirementsFor(preset.graph(), runes, END);
            String cost = before.equals(after) ? "" : " " + new TreeMap<>(before) + "->" + new TreeMap<>(after);
            if (!cuts.isEmpty() || !cost.isEmpty()) {
                changed.put(preset.id().replace("mathmod:", ""), cuts + cost);
            }
        }
        assertEquals(Map.of(
                "blink", " {precision=1, space=3}->{precision=1, space=2}",
                "horizon_ward", "8.0>4.0",
                "hostile_lift", "6.0>4.0",
                "life_centroid", "8.0>4.0",
                "lift", "5.0>4.0",
                "ore_centroid", "5.0>2.5",
                "soul_constraint", "8.0>4.0",
                "vector_wave", "6.0>4.0",
                "withering_corollary", "8.0>4.0"), changed);
    }

    @Test
    void ledgerShowsTheDimensionOnlyWhenItChangesTheRange() {
        var graph = ProgramPresets.hop();
        assertTrue(CostLedger.of(graph, runes, new CastModifiers(0, 0.0D, OVERWORLD)).modifiers().isEmpty());
        CostLedger nether = CostLedger.of(graph, runes, new CastModifiers(0, 0.0D, NETHER));
        assertEquals(new CostLedgerModifier(CostLedgerModifier.DIMENSION, "minecraft:the_nether", 2.0D),
                nether.modifiers().getFirst());
    }
}
