package com.mathmod.program;

import com.mathmod.kubejs.KubeJsCompat;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.runes.ProgramValidator;
import com.mathmod.runes.RuneTier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class ProgramResources {
    private ProgramResources() {
    }

    public static List<ResourceSelection> get(ItemStack stack) {
        return List.copyOf(stack.getOrDefault(ModDataComponents.PROGRAM_RESOURCES.get(), List.of()));
    }

    public static void set(ItemStack stack, List<ResourceSelection> selections) {
        List<ResourceSelection> normalized = normalize(selections);
        if (normalized.isEmpty()) {
            stack.remove(ModDataComponents.PROGRAM_RESOURCES.get());
        } else {
            stack.set(ModDataComponents.PROGRAM_RESOURCES.get(), normalized);
        }
    }

    public static void clear(ItemStack stack) {
        stack.remove(ModDataComponents.PROGRAM_RESOURCES.get());
    }

    public static void add(ItemStack stack, String materialId) {
        Map<String, Integer> quantities = quantities(get(stack));
        quantities.merge(materialId, 1, Integer::sum);
        set(stack, selections(quantities));
    }

    public static void removeAt(ItemStack stack, int index) {
        List<ResourceSelection> current = new ArrayList<>(get(stack));
        if (index < 0 || index >= current.size()) {
            return;
        }
        ResourceSelection selection = current.get(index);
        if (selection.quantity() > 1) {
            current.set(index, new ResourceSelection(selection.materialId(), selection.quantity() - 1));
        } else {
            current.remove(index);
        }
        set(stack, current);
    }

    public static List<RuneMaterialDefinition> materials() {
        MathModRuneBootstrap.bootstrap();
        try {
            return KubeJsCompat.api().materials().stream()
                    .sorted(Comparator.comparing(RuneMaterialDefinition::id))
                    .toList();
        } catch (IllegalStateException exception) {
            return KubeJsCompat.createApi(MathModRuneBootstrap.registry()).materials().stream()
                .sorted(Comparator.comparing(RuneMaterialDefinition::id))
                .toList();
        }
    }

    public static Optional<RuneMaterialDefinition> material(String id) {
        return materials().stream()
                .filter(material -> material.id().equals(id))
                .findFirst();
    }

    /** The materials this item counts as. */
    public static List<RuneMaterialDefinition> materialsMatching(ItemStack stack) {
        return stack.isEmpty() ? List.of() : materials().stream()
                .filter(material -> {
                    try {
                        return ItemSelectors.matches(stack, material.itemOrTag());
                    } catch (IllegalArgumentException ignored) {
                        return false;
                    }
                })
                .toList();
    }

    public static List<ResourceSelection> recommendedFor(ProgramGraph graph) {
        return recommendedFor(graph, MathModRuneBootstrap.registry(), materials());
    }

    /** The same preparation, with prepared witnesses at hand in place of materials it would spend. */
    public static List<ResourceSelection> recommendedFor(ProgramGraph graph, Map<String, Integer> prepared) {
        return recommendedFor(graph, MathModRuneBootstrap.registry(), materials(), prepared);
    }

    /**
     * Deterministic preparation for a proof. Materials from other mods may not be installed, so
     * they are considered only when Minecraft and MathMod materials cannot cover the proof.
     */
    static List<ResourceSelection> recommendedFor(
            ProgramGraph graph,
            com.mathmod.runes.RuneRegistry runes,
            List<RuneMaterialDefinition> materials
    ) {
        List<RuneMaterialDefinition> raw = materials.stream()
                .filter(material -> !PreparedWitnesses.isPrepared(material))
                .toList();
        List<RuneMaterialDefinition> nativeMaterials = raw.stream()
                .filter(ProgramResources::isNativeMaterial)
                .toList();
        Recommendation preferred = recommend(graph, runes, materials, nativeMaterials);
        return preferred.complete()
                ? preferred.selections()
                : recommend(graph, runes, materials, raw).selections();
    }

    /**
     * Each material the default preparation spends is exchanged, whole or not at all, for the
     * witnesses that pay the same demands exactly. Catalysts, and what the tier or the rune budget
     * needs, stay.
     *
     * @param prepared units of prepared witnesses at hand, by quantity
     */
    static List<ResourceSelection> recommendedFor(
            ProgramGraph graph,
            com.mathmod.runes.RuneRegistry runes,
            List<RuneMaterialDefinition> materials,
            Map<String, Integer> prepared
    ) {
        List<ResourceSelection> kept = recommendedFor(graph, runes, materials);
        Map<String, Integer> pressed = Map.of();
        for (ResourceSelection selection : List.copyOf(kept)) {
            if (materials.stream().anyMatch(material -> material.id().equals(selection.materialId()) && !material.consumed())) {
                continue;
            }
            List<ResourceSelection> rest = kept.stream().filter(other -> other != selection).toList();
            ProgramCostPlan plan = ProgramCosts.structuralPlanFor(graph, rest, runes, materials);
            if (!plan.missingTier() && !plan.missingBudget() && plan.missingAttributes().entrySet().stream()
                    .allMatch(missing -> prepared.getOrDefault(missing.getKey(), 0) >= missing.getValue())) {
                kept = rest;
                pressed = plan.missingAttributes();
            }
        }
        Map<String, Integer> quantities = new LinkedHashMap<>();
        kept.forEach(selection -> quantities.put(selection.materialId(), selection.quantity()));
        pressed.forEach((quantity, amount) -> quantities.put(PreparedWitnesses.id(quantity), amount));
        return selections(quantities);
    }

    /** Whether some alternative of the selector is an item or tag of Minecraft or MathMod. */
    static boolean isNativeMaterial(RuneMaterialDefinition material) {
        for (String token : material.itemOrTag().split(",")) {
            String id = token.trim();
            id = id.startsWith("#") ? id.substring(1) : id;
            if (id.startsWith("minecraft:") || id.startsWith("mathmod:")) {
                return true;
            }
        }
        return false;
    }

    private record Recommendation(List<ResourceSelection> selections, boolean complete) {
    }

    /** {@code materials} resolves fixed items; only {@code allowed} materials may be added. */
    private static Recommendation recommend(
            ProgramGraph graph,
            com.mathmod.runes.RuneRegistry runes,
            List<RuneMaterialDefinition> materials,
            List<RuneMaterialDefinition> allowed
    ) {
        Map<String, Integer> selected = new LinkedHashMap<>();
        Map<String, Integer> providedAttributes = new LinkedHashMap<>();
        int budgetBonus = 0;
        int providedTier = RuneTier.FUNDAMENTAL.level();

        Map<String, Integer> fixed = ProgramCosts.requirementsFor(graph, runes);
        for (Map.Entry<String, Integer> entry : fixed.entrySet()) {
            Optional<RuneMaterialDefinition> fixedMaterial = materials.stream().filter(material -> material.itemOrTag().equals(entry.getKey())).findFirst();
            fixedMaterial.ifPresent(material -> {
                addAttributes(providedAttributes, scale(material.attributes(), entry.getValue()));
            });
            budgetBonus += fixedMaterial
                    .map(material -> material.budgetBonus() * entry.getValue())
                    .orElse(0);
            providedTier = Math.max(providedTier, fixedMaterial.map(RuneMaterialDefinition::tier).orElse(1));
        }

        Map<String, Integer> requiredAttributes = ProgramCosts.attributeRequirementsFor(graph, runes);
        int requiredTier = ProgramTiers.requiredTier(graph, runes).level();
        int budgetUsed = new ProgramValidator(runes).validate(graph).budgetUsed();
        boolean needsBudgetContribution = budgetUsed > graph.budgetLimit();
        int missingBudget = Math.max(0, budgetUsed - graph.budgetLimit() - budgetBonus);
        Map<String, Integer> missingAttributes = missingAttributes(requiredAttributes, providedAttributes);

        Set<String> declaredNames = graph.nodes().stream()
                .flatMap(node -> runes.find(node.runeId()).stream())
                .flatMap(definition -> definition.declaredAttributeNames().stream())
                .collect(Collectors.toSet());
        List<RuneMaterialDefinition> candidates = allowed.stream()
                .sorted(Comparator
                        .comparingInt(RuneMaterialDefinition::tier)
                        .thenComparingInt(RuneMaterialDefinition::budgetBonus)
                        .thenComparing(RuneMaterialDefinition::id))
                .toList();

        int guard = ProgramValidator.MAX_NODES;
        while ((!missingAttributes.isEmpty() || missingBudget > 0 || providedTier < requiredTier) && guard-- > 0) {
            Map<String, Integer> currentMissingAttributes = missingAttributes;
            int currentMissingBudget = missingBudget;
            boolean currentlyMissingTier = providedTier < requiredTier;
            RuneMaterialDefinition next = candidates.stream()
                    .filter(material -> isUseful(
                            material,
                            currentMissingAttributes,
                            currentMissingBudget,
                            currentlyMissingTier,
                            requiredTier,
                            requiredAttributes,
                            needsBudgetContribution
                    ))
                    .max(Comparator
                            .comparingInt((RuneMaterialDefinition material) -> usefulnessScore(
                                    material,
                                    currentMissingAttributes,
                                    currentMissingBudget,
                                    currentlyMissingTier,
                                    requiredTier,
                                    requiredAttributes,
                                    needsBudgetContribution
                            ))
                            .thenComparing(material -> sharesDeclaredName(material, declaredNames, currentMissingAttributes))
                            .thenComparingInt(material -> -material.tier())
                            .thenComparingInt(material -> -material.budgetBonus())
                            .thenComparing(RuneMaterialDefinition::id, Comparator.reverseOrder()))
                    .orElse(null);
            if (next == null) {
                break;
            }
            RuneMaterialDefinition material = next;
            selected.merge(material.id(), 1, Integer::sum);
            addAttributes(providedAttributes, material.attributes());
            budgetBonus += material.budgetBonus();
            if (contributesToTier(material, requiredAttributes, needsBudgetContribution)) {
                providedTier = Math.max(providedTier, material.tier());
            }
            missingAttributes = missingAttributes(requiredAttributes, providedAttributes);
            missingBudget = Math.max(0, budgetUsed - graph.budgetLimit() - budgetBonus);
        }

        return new Recommendation(
                selections(selected),
                missingAttributes.isEmpty() && missingBudget == 0 && providedTier >= requiredTier
        );
    }

    /** Tie-break only: the material was declared with the same name as a still missing demand. */
    private static boolean sharesDeclaredName(
            RuneMaterialDefinition material,
            Set<String> declaredNames,
            Map<String, Integer> missingAttributes
    ) {
        return material.declaredAttributes().keySet().stream()
                .anyMatch(name -> declaredNames.contains(name)
                        && missingAttributes.containsKey(ProgramQuantities.canonical(name)));
    }

    public static Optional<RuneMaterialDefinition> materialForSelector(String selector) {
        return materials().stream()
                .filter(material -> material.itemOrTag().equals(selector))
                .findFirst();
    }

    private static boolean isUseful(
            RuneMaterialDefinition material,
            Map<String, Integer> missingAttributes,
            int missingBudget,
            boolean missingTier,
            int requiredTier,
            Map<String, Integer> requiredAttributes,
            boolean needsBudgetContribution
    ) {
        if (missingBudget > 0 && material.budgetBonus() > 0) {
            return true;
        }
        for (String attribute : missingAttributes.keySet()) {
            if (material.attributeAmount(attribute) > 0) {
                return true;
            }
        }
        return missingTier
                && material.tier() >= requiredTier
                && contributesToTier(material, requiredAttributes, needsBudgetContribution);
    }

    private static boolean contributesToTier(
            RuneMaterialDefinition material,
            Map<String, Integer> requiredAttributes,
            boolean needsBudgetContribution
    ) {
        return (needsBudgetContribution && material.budgetBonus() > 0)
                || material.attributes().keySet().stream().anyMatch(requiredAttributes::containsKey);
    }

    private static int usefulnessScore(
            RuneMaterialDefinition material,
            Map<String, Integer> missingAttributes,
            int missingBudget,
            boolean missingTier,
            int requiredTier,
            Map<String, Integer> requiredAttributes,
            boolean needsBudgetContribution
    ) {
        int score = Math.min(missingBudget, material.budgetBonus());
        for (Map.Entry<String, Integer> missing : missingAttributes.entrySet()) {
            score += Math.min(missing.getValue(), material.attributeAmount(missing.getKey()));
        }
        if (missingTier
                && material.tier() >= requiredTier
                && contributesToTier(material, requiredAttributes, needsBudgetContribution)) {
            score++;
        }
        return score;
    }

    private static List<ResourceSelection> normalize(List<ResourceSelection> selections) {
        return selections(quantities(selections));
    }

    private static Map<String, Integer> quantities(List<ResourceSelection> selections) {
        Map<String, Integer> quantities = new LinkedHashMap<>();
        for (ResourceSelection selection : selections) {
            if (material(selection.materialId()).isPresent()) {
                quantities.merge(selection.materialId(), selection.quantity(), Integer::sum);
            }
        }
        return quantities;
    }

    private static List<ResourceSelection> selections(Map<String, Integer> quantities) {
        return quantities.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new ResourceSelection(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static Map<String, Integer> scale(Map<String, Integer> attributes, int quantity) {
        Map<String, Integer> scaled = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : attributes.entrySet()) {
            scaled.put(entry.getKey(), entry.getValue() * quantity);
        }
        return scaled;
    }

    private static void addAttributes(Map<String, Integer> target, Map<String, Integer> attributes) {
        for (Map.Entry<String, Integer> entry : attributes.entrySet()) {
            target.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }
    }

    private static Map<String, Integer> missingAttributes(Map<String, Integer> required, Map<String, Integer> provided) {
        Map<String, Integer> missing = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            int deficit = entry.getValue() - provided.getOrDefault(entry.getKey(), 0);
            if (deficit > 0) {
                missing.put(entry.getKey(), deficit);
            }
        }
        return missing;
    }
}
