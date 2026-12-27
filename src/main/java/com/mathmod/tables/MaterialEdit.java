package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.mathmod.kubejs.RuneMaterialDefinition;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * What {@code data/<namespace>/mathmod/materials/<name>.json} says about one material. A field that is {@code null} was left
 * out, and stays as the mod or a startup script has it.
 */
public record MaterialEdit(@Nullable String item, @Nullable Map<String, Integer> quantities, @Nullable Integer budgetBonus, @Nullable Integer grade,
                           @Nullable Boolean consumed, @Nullable String nameKey, @Nullable Boolean enabled) {
    public static final String FOLDER = "mathmod/materials";
    private static final Set<String> FIELDS = Set.of("schema_version", "item", "quantities", "budget_bonus", "grade", "consumed", "name_key", "enabled");

    public static MaterialEdit parse(JsonElement element) {
        Fields file = Fields.file(element, FIELDS);
        return new MaterialEdit(file.text("item"), file.quantities("quantities"), file.whole("budget_bonus", 0, Fields.MOST_AMOUNT),
                file.whole("grade", 1, 4), file.yesOrNo("consumed"), file.text("name_key"), file.yesOrNo("enabled"));
    }

    /**
     * @param declared the material as the mod or a script has it, or {@code null} for a new one
     * @return the material as it is then, or nothing when it is turned off
     */
    Optional<RuneMaterialDefinition> over(String id, @Nullable RuneMaterialDefinition declared) {
        if (Boolean.FALSE.equals(enabled) && declared != null) {
            return Optional.empty();
        }
        if (declared == null) {
            if (item == null) {
                throw new IllegalArgumentException("a new material needs the field item");
            }
            if (quantities == null && budgetBonus == null) {
                throw new IllegalArgumentException("a new material needs the field quantities or budget_bonus");
            }
        }
        int level = grade != null ? grade : declared != null ? declared.tier() : 1;
        RuneMaterialDefinition material = new RuneMaterialDefinition(id,
                item != null ? item : declared.itemOrTag(),
                budgetBonus != null ? budgetBonus : declared != null ? declared.budgetBonus() : 0,
                level,
                consumed != null ? consumed : declared != null ? declared.consumed() : level < 4,
                quantities != null ? quantities : declared != null ? declared.declaredAttributes() : Map.of(),
                nameKey != null ? nameKey : declared != null ? declared.displayTranslationKey() : null);
        return Boolean.FALSE.equals(enabled) ? Optional.empty() : Optional.of(material);
    }
}
