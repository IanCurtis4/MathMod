package com.mathmod.program;

import com.mathmod.kubejs.KubeJsRuneRegistrationApi;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Without a pack, everything costs what it did before the materials became files. The list was written by the code of
 * {@code 5ce12d8}. A change of a price on purpose has to change it too: delete the file, and the test writes the new one.
 */
class PricesStayTest {
    private static final String FILE = "/tables/prices.txt";

    @Test
    void everyMaterialRuneAndTheoremCostsWhatItDid() throws IOException {
        String now = String.join("\n", lines()) + "\n";
        try (InputStream file = PricesStayTest.class.getResourceAsStream(FILE)) {
            if (file == null) {
                Files.writeString(Path.of("src/test/resources" + FILE), now);
            }
            assertEquals(file == null ? "a list, which is written now" : new String(file.readAllBytes(), StandardCharsets.UTF_8).replace("\r", ""), now);
        }
    }

    private static List<String> lines() {
        RuneRegistry runes = new RuneRegistry();
        BuiltInRunes.registerAll(runes);
        List<RuneMaterialDefinition> materials = List.copyOf(new KubeJsRuneRegistrationApi(runes).materials());
        List<String> lines = new ArrayList<>();
        for (RuneMaterialDefinition material : materials) {
            lines.add("material " + material.id() + " item=" + material.itemOrTag() + " budget=" + material.budgetBonus() + " grade=" + material.tier()
                    + " consumed=" + material.consumed() + " declared=" + new TreeMap<>(material.declaredAttributes())
                    + " pays=" + new TreeMap<>(material.attributes()) + " key=" + material.displayTranslationKey());
        }
        for (RuneDefinition rune : runes.definitions()) {
            lines.add("rune " + rune.id() + " budget=" + rune.budgetCost() + " grade=" + rune.tier().level() + " enabled=" + rune.enabled()
                    + " materials=" + rune.materialRequirements() + " quantities=" + rune.attributeRequirements()
                    + " declared=" + new TreeSet<>(rune.declaredAttributeNames()) + " executor=" + rune.executorKey() + " purity=" + rune.purity());
        }
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            List<ResourceSelection> chosen = ProgramResources.recommendedFor(preset.graph(), runes, materials);
            ProgramCostPlan plan = ProgramCosts.structuralPlanFor(preset.graph(), chosen, runes, materials);
            lines.add("theorem " + preset.id() + " budget=" + plan.budgetUsed() + "/" + plan.effectiveBudgetLimit() + " grade=" + plan.requiredTier().level()
                    + " fixed=" + new TreeMap<>(plan.fixedRequirements()) + " asks=" + new TreeMap<>(plan.attributeRequirements()) + " prepared=" + chosen);
        }
        return lines;
    }
}
