package com.mathmod.program;

import com.mathmod.runes.MaterialRequirement;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * MR-04 Cost Ledger: every demand of a proof, line by line, grouped by the four cost axes.
 *
 * <p>The ledger explains the existing cost model; it does not change it. Its attribute lines sum
 * to {@link ProgramCosts#attributeRequirementsFor} and its complexity lines to the validated
 * budget, before metamagic discounts. Discounts and (later) place modifiers are listed separately
 * as {@link CostLedgerModifier}s so a reader can see both the raw demand and what changed it.
 * {@code reaches} is information only: cost follows the written reach in every dimension.
 */
public record CostLedger(List<CostLedgerLine> lines, List<CostLedgerModifier> modifiers, List<LocalReach> reaches) {
    public CostLedger {
        reaches = reaches == null ? List.of() : List.copyOf(reaches);
        lines = lines == null ? List.of() : List.copyOf(lines);
        modifiers = modifiers == null ? List.of() : List.copyOf(modifiers);
    }

    public static CostLedger of(ProgramGraph graph, RuneRegistry registry) {
        return of(graph, registry, CastModifiers.none());
    }

    public static CostLedger of(ProgramGraph graph, RuneRegistry registry, CastModifiers castModifiers) {
        CastModifiers applied = castModifiers == null ? CastModifiers.none() : castModifiers;
        List<CostLedgerLine> lines = new ArrayList<>();
        Map<String, List<CostLedgerLine>> attributeLines = new LinkedHashMap<>();
        for (CostLedgerLine line : MagnitudeCosts.attributeLines(graph, registry)) {
            attributeLines.computeIfAbsent(line.nodeId(), ignored -> new ArrayList<>()).add(line);
        }
        for (ProgramNode node : graph.nodes()) {
            Optional<RuneDefinition> found = registry.find(node.runeId());
            if (found.isEmpty()) {
                continue;
            }
            RuneDefinition definition = found.get();
            if (definition.budgetCost() > 0) {
                lines.add(new CostLedgerLine(CostAxis.COMPLEXITY, node.id(), node.runeId(), "budget",
                        definition.budgetCost(), CostLedgerLine.RUNE_BUDGET));
            }
            List<CostLedgerLine> demands = attributeLines.remove(node.id());
            if (demands != null) {
                lines.addAll(demands);
            }
            for (MaterialRequirement requirement : definition.materialRequirements()) {
                if (requirement.quantity() > 0) {
                    lines.add(new CostLedgerLine(CostAxis.MAGNITUDE, node.id(), node.runeId(),
                            "item:" + requirement.itemOrTag(), requirement.quantity(), CostLedgerLine.FIXED_WITNESS));
                }
            }
        }
        List<CostLedgerModifier> modifiers = new ArrayList<>();
        if (applied.constants().rangeScale() != 1.0D) {
            modifiers.add(new CostLedgerModifier(CostLedgerModifier.DIMENSION,
                    applied.constants().dimensionId(), applied.constants().rangeScale()));
        }
        if (applied.parsimonyLevel() > 0) {
            modifiers.add(new CostLedgerModifier(CostLedgerModifier.METAMAGIC, CostLedgerModifier.PARSIMONY, applied.parsimonyPercent() / 100.0D));
        }
        if (applied.conservationChance() > 0.0D) {
            modifiers.add(new CostLedgerModifier(CostLedgerModifier.METAMAGIC, CostLedgerModifier.CONSERVATION, applied.conservationChance()));
        }
        applied.pedestals().forEach((material, units) ->
                modifiers.add(new CostLedgerModifier(CostLedgerModifier.PEDESTAL, material, units)));
        return new CostLedger(lines, modifiers, LocalReach.of(graph, registry, applied.constants()));
    }

    /** Raw demand on one axis, before modifiers. Item lines count units of witnesses. */
    public int total(CostAxis axis) {
        return lines.stream().filter(line -> line.axis() == axis).mapToInt(CostLedgerLine::amount).sum();
    }

    public Map<CostAxis, Integer> totals() {
        Map<CostAxis, Integer> totals = new EnumMap<>(CostAxis.class);
        for (CostAxis axis : CostAxis.values()) {
            totals.put(axis, total(axis));
        }
        return Collections.unmodifiableMap(totals);
    }

    /** Attribute demand summed per attribute id, excluding budget and items. */
    public Map<String, Integer> attributeTotals() {
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (CostLedgerLine line : lines) {
            if (line.axis() != CostAxis.COMPLEXITY && !line.isItem()) {
                totals.merge(line.source(), line.amount(), Integer::sum);
            }
        }
        return Collections.unmodifiableMap(totals);
    }

    public List<CostLedgerLine> linesFor(String nodeId) {
        return lines.stream().filter(line -> line.nodeId().equals(nodeId)).toList();
    }
}
