package com.mathmod.program;

import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.RangeEnvelope;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.RuneAspect;
import com.mathmod.runes.RuneRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the shipped constants do to the 36 theorems. Same table as docs/E3_DIMENSION_CONSTANTS.md. */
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
    void costIsTheSameInEveryDimension() {
        assertEquals(36, ProgramPresets.talismanPresets().size());
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            CostLedger here = ledger(preset, OVERWORLD);
            for (DimensionConstants constants : List.of(NETHER, END)) {
                assertTrue(constants.firstBlocked(preset.graph(), runes).isEmpty(), preset.id());
                assertEquals(here.lines(), ledger(preset, constants).lines(), preset.id());
            }
        }
    }

    /** theorem | written, then Nether and End, for the 12 theorems that have a reach. */
    @Test
    void theoremsReachFurtherInTheNetherAndLessInTheEnd() {
        Map<String, String> table = new TreeMap<>();
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            assertTrue(ledger(preset, OVERWORLD).reaches().isEmpty(), preset.id());
            assertTrue(ProgramSaturationAnalyzer.predict(preset.graph(), runes, OVERWORLD).isEmpty(), preset.id());
            List<LocalReach> nether = ledger(preset, NETHER).reaches();
            List<LocalReach> end = ledger(preset, END).reaches();
            assertEquals(nether.size(), end.size(), preset.id());
            for (int i = 0; i < nether.size(); i++) {
                table.merge(preset.id().replace("mathmod:", ""), nether.get(i).envelope() + " " + nether.get(i).written()
                        + " " + nether.get(i).local() + " " + end.get(i).local(), (a, b) -> a + "; " + b);
            }
        }
        assertEquals(Map.ofEntries(
                Map.entry("blink", "RAYCAST 12.0 24.0 6.0"),
                Map.entry("euclidean_bore", "RAYCAST 8.0 16.0 4.0"),
                Map.entry("seal", "RAYCAST 5.0 10.0 2.5"),
                Map.entry("ray_marker", "RAYCAST 16.0 32.0 8.0"),
                Map.entry("ore_centroid", "BLOCK_QUERY 5.0 8.0 2.5"),
                Map.entry("lift", "TARGET_QUERY 5.0 10.0 2.5"),
                Map.entry("hostile_lift", "TARGET_QUERY 6.0 12.0 3.0"),
                Map.entry("vector_wave", "TARGET_QUERY 6.0 12.0 3.0"),
                Map.entry("horizon_ward", "TARGET_QUERY 8.0 16.0 4.0"),
                Map.entry("life_centroid", "TARGET_QUERY 8.0 16.0 4.0"),
                Map.entry("withering_corollary", "TARGET_QUERY 8.0 16.0 4.0"),
                Map.entry("soul_constraint", "TARGET_QUERY 8.0 16.0 4.0")), table);
    }

    @Test
    void sizesAndTheBlinkLimitAreNotMultipliedAsWrittenReach() {
        for (RangeEnvelope envelope : RangeEnvelope.values()) {
            boolean size = envelope == RangeEnvelope.REGION_RADIUS || envelope == RangeEnvelope.REGION_BOX;
            boolean once = !size && envelope != RangeEnvelope.CISTERN && envelope != RangeEnvelope.BLINK;
            assertEquals(once ? 6.0D : 3.0D, NETHER.asked(envelope, 3.0D), envelope.name());
            assertEquals(3.0D, OVERWORLD.asked(envelope, 3.0D), envelope.name());
        }
    }

    private CostLedger ledger(TalismanPreset preset, DimensionConstants constants) {
        return CostLedger.of(preset.graph(), runes, new CastModifiers(0, 0.0D, constants));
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
