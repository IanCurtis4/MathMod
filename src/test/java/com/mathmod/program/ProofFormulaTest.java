package com.mathmod.program;

import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.ProgramValidator;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.tables.Ranges;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProofFormulaTest {
    @Test
    void theoremsOfTheSameShapeAreEditableAndKeepTheirPublishedGraph() {
        Set<String> editable = ProgramPresets.talismanPresets().stream()
                .filter(preset -> ProofFormula.recover(preset.graph())
                        .filter(formula -> formula.toGraph().equals(preset.graph())).isPresent())
                .map(TalismanPreset::id)
                .collect(Collectors.toSet());

        assertEquals(Set.of("mathmod:hop", "mathmod:dash", "mathmod:quadrature_leap", "mathmod:blink",
                "mathmod:ray_marker", "mathmod:ore_centroid", "mathmod:lift", "mathmod:restoration_equation"), editable);
    }

    @Test
    void everyFormulaTheDeskOffersIsWellTypedAndCanBeReadBack() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        ProgramValidator validator = new ProgramValidator(registry);

        for (ProofFormula formula : offered()) {
            assertTrue(formula.valid(), formula::toString);
            var graph = formula.toGraph();
            assertEquals(graph, ProofFormula.recover(graph).orElseThrow().toGraph(), formula::toString);
            assertEquals(0, validator.validate(graph).issues().stream()
                    .filter(issue -> !issue.message().toLowerCase(java.util.Locale.ROOT).contains("budget")).count(), formula::toString);
        }
    }

    @Test
    void formulasOutsideTheDeskAreRefused() {
        ProofFormula hop = ProofFormula.defaults(ProofFormula.Effect.PUSH, ProofFormula.Target.SELF, ProofFormula.Argument.UP);

        assertFalse(changed(hop, 9.0D).valid());
        assertFalse(changed(hop, Double.NaN).valid());
        assertFalse(changed(hop, 0.351D).valid());
        assertFalse(new ProofFormula(ProofFormula.Effect.BLINK, ProofFormula.Target.NEARBY, ProofFormula.Argument.SIGHT, 12, 64, 5).valid());
        assertFalse(new ProofFormula(ProofFormula.Effect.HEAL, ProofFormula.Target.SELF, ProofFormula.Argument.UP, 1, 64, 5).valid());
        assertFalse(new ProofFormula(ProofFormula.Effect.MARK, ProofFormula.Target.PLACE, ProofFormula.Argument.ORE_MEAN, 0, 64, 50).valid());
        assertFalse(new ProofFormula(null, null, null, 0, 0, 0).valid());
    }

    @Test
    void anEffectChosenBeforeItsTargetAcceptsNoneYet() {
        for (ProofFormula.Effect effect : ProofFormula.Effect.values()) {
            assertFalse(effect.accepts(null), effect::name);
            assertTrue(effect.targets().stream().allMatch(effect::accepts), effect::name);
        }
    }

    @Test
    void movingAFormulaToOtherCreaturesKeepsItsStrengthInsideTheirLimit() {
        ProofFormula strong = new ProofFormula(ProofFormula.Effect.PUSH, ProofFormula.Target.NEARBY,
                ProofFormula.Argument.UP, 1.5D, 64, 5).withAmount(1.5D);

        assertEquals(Ranges.PUSH_CREATURES.now(), strong.amount());
        assertTrue(strong.valid());
    }

    private static ProofFormula changed(ProofFormula formula, double amount) {
        return new ProofFormula(formula.effect(), formula.target(), formula.argument(), amount, formula.limit(), formula.radius());
    }

    static List<ProofFormula> offered() {
        List<ProofFormula> formulas = new ArrayList<>();
        for (ProofFormula.Effect effect : ProofFormula.Effect.values()) {
            for (ProofFormula.Target target : effect.targets()) {
                for (ProofFormula.Argument argument : effect.arguments()) {
                    ProofFormula start = ProofFormula.defaults(effect, target, argument);
                    ProofFormula.Range range = ProofFormula.amountRange(effect, target, argument);
                    formulas.add(start);
                    for (double value = range.min(); value <= range.max() + 1.0E-9D; value += range.step()) {
                        formulas.add(start.withAmount(value));
                    }
                    formulas.add(start.withLimit(16).withRadius(2));
                }
            }
        }
        return formulas;
    }
}
