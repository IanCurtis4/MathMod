package com.mathmod.kubejs;

import com.mathmod.program.AnchorPresetConfig;
import com.mathmod.knowledge.DiscoveryDefinition;
import com.mathmod.knowledge.EpiphanyDefinition;
import com.mathmod.knowledge.KnowledgeAliases;
import com.mathmod.knowledge.KnowledgeDefinitions;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.tables.ShippedMaterials;
import com.mathmod.util.NamespacedId;
import com.mathmod.util.Nearest;
import com.mathmod.runes.AttributeRequirement;
import com.mathmod.runes.MaterialRequirement;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RunePurity;
import com.mathmod.runes.RuneRegistry;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class KubeJsRuneRegistrationApi {
    private final RuneRegistry runeRegistry;
    private final Map<String, RuneMaterialDefinition> materials = new LinkedHashMap<>();

    public KubeJsRuneRegistrationApi(RuneRegistry runeRegistry) {
        this.runeRegistry = runeRegistry;
        registerDefaultMaterials();
    }

    public RuneMaterialDefinition material(String id, String itemOrTag, int budgetBonus, int tier) {
        RuneMaterialDefinition material = new RuneMaterialDefinition(id, itemOrTag, budgetBonus, tier);
        materials.put(material.id(), material);
        return material;
    }

    public RuneMaterialDefinition addMaterialAttribute(String id, String attribute, int amount) {
        RuneMaterialDefinition material = materials.get(id);
        if (material == null) {
            throw new IllegalArgumentException("Unknown material '" + id + "'" + Nearest.hint(id, materials.keySet()));
        }
        RuneMaterialDefinition updated = material.withAttribute(attribute, amount);
        materials.put(updated.id(), updated);
        return updated;
    }

    public RuneMaterialDefinition setMaterialConsumed(String id, boolean consumed) {
        RuneMaterialDefinition material = materials.get(id);
        if (material == null) {
            throw new IllegalArgumentException("Unknown material '" + id + "'" + Nearest.hint(id, materials.keySet()));
        }
        RuneMaterialDefinition updated = material.withConsumed(consumed);
        materials.put(updated.id(), updated);
        return updated;
    }

    public RuneMaterialDefinition setMaterialTier(String id, int tier) {
        RuneMaterialDefinition material = materials.get(id);
        if (material == null) {
            throw new IllegalArgumentException("Unknown material '" + id + "'" + Nearest.hint(id, materials.keySet()));
        }
        RuneMaterialDefinition updated = material.withTier(tier);
        materials.put(updated.id(), updated);
        return updated;
    }

    public RuneMaterialDefinition setMaterialTranslationKey(String id, String translationKey) {
        RuneMaterialDefinition material = materials.get(id);
        if (material == null) {
            throw new IllegalArgumentException("Unknown material '" + id + "'" + Nearest.hint(id, materials.keySet()));
        }
        RuneMaterialDefinition updated = material.withDisplayTranslationKey(translationKey);
        materials.put(updated.id(), updated);
        return updated;
    }

    public RuneDefinition rune(String id, Consumer<RuneDefinition.Builder> config) {
        RuneDefinition.Builder builder = RuneDefinition.builder(id);
        config.accept(builder);
        if (builder.declaredPurity().isEmpty()) {
            String executorKey = builder.declaredExecutorKey();
            RunePurity inherited = runeRegistry.builtInExecutorPurity(executorKey)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Rune '" + id + "' must declare purity: executor '" + executorKey
                                    + "' has no built-in purity to inherit"));
            builder.purity(inherited);
        }
        runeRegistry.builtInExecutorAspects(builder.declaredExecutorKey()).forEach(builder::aspect);
        return runeRegistry.registerOrReplace(builder.build());
    }

    public RuneDefinition setRuneBudget(String id, int budgetCost) {
        return runeRegistry.update(id, definition -> definition.withBudgetCost(budgetCost));
    }

    public RuneDefinition setRuneTier(String id, int tier) {
        return runeRegistry.update(id, definition -> definition.withTier(com.mathmod.runes.RuneTier.byLevel(tier)));
    }

    public RuneDefinition addRuneMaterialRequirement(String id, String itemOrTag, int quantity) {
        MaterialRequirement requirement = new MaterialRequirement(itemOrTag, quantity);
        return runeRegistry.update(id, definition -> definition.withMaterialRequirement(requirement));
    }

    public RuneDefinition clearRuneMaterialRequirements(String id) {
        return runeRegistry.update(id, RuneDefinition::withoutMaterialRequirements);
    }

    public RuneDefinition addRuneAttributeRequirement(String id, String attribute, int amount) {
        AttributeRequirement requirement = new AttributeRequirement(attribute, amount);
        return runeRegistry.update(id, definition -> definition.withAttributeRequirement(requirement));
    }

    public RuneDefinition clearRuneAttributeRequirements(String id) {
        return runeRegistry.update(id, RuneDefinition::withoutAttributeRequirements);
    }

    public void disableRune(String id) {
        runeRegistry.setEnabled(id, false);
    }

    public void enableRune(String id) {
        runeRegistry.setEnabled(id, true);
    }

    public void setAnchorSacrifice(String selector, int count, double radius) {
        AnchorPresetConfig.setAnchorSacrifice(selector, count, radius);
    }

    public void setOfferingSparkDrop(String itemId, int count) {
        AnchorPresetConfig.setOfferingSparkDrop(itemId, count);
    }

    public void setWardingPulse(double radius, double strength) {
        AnchorPresetConfig.setWardingPulse(radius, strength);
    }

    public void registerEpiphany(EpiphanyDefinition definition) {
        KnowledgeDefinitions.registerKube(definition);
    }

    public void registerDiscovery(DiscoveryDefinition definition) {
        KnowledgeDefinitions.registerKube(definition);
    }

    public void registerKnowledgeAlias(String kind, String alias, String target) {
        KnowledgeKind parsedKind = KnowledgeKind.parse(kind)
                .orElseThrow(() -> new IllegalArgumentException("Unknown knowledge kind '" + kind + "'"));
        KnowledgeAliases.registerKube(
                parsedKind,
                NamespacedId.parse(alias),
                NamespacedId.parse(target)
        );
    }

    public Collection<RuneMaterialDefinition> materials() {
        return List.copyOf(materials.values());
    }

    private void registerDefaultMaterials() {
        ShippedMaterials.all().forEach(material -> materials.put(material.id(), material));
    }
}
