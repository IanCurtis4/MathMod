package com.mathmod.program;

import com.mathmod.runes.ProgramQuantities;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ProgramMessageComponents {
    private ProgramMessageComponents() {
    }

    public static Component executionResult(ProgramExecutionResult result) {
        List<Object> arguments = new ArrayList<>(result.messageArguments());
        if (!result.itemDeficits().isEmpty()) {
            arguments.addFirst(selectors(result.itemDeficits()));
        } else if (!result.attributeDeficits().isEmpty()) {
            arguments.addFirst(attributes(result.attributeDeficits()));
        }
        return Component.translatable(result.messageKey(), arguments.toArray());
    }

    /** MR-02: tells the caster which server envelopes cut a requested value during the cast. */
    public static Component saturationNotice(List<ProgramSaturation> saturations) {
        MutableComponent entries = Component.empty();
        int shown = Math.min(3, saturations.size());
        for (int index = 0; index < shown; index++) {
            ProgramSaturation saturation = saturations.get(index);
            if (index > 0) {
                entries.append(", ");
            }
            entries.append(Component.translatable(
                    "item.mathmod.programmed_talisman.saturation_entry",
                    saturationParameter(saturation.parameter()),
                    ProgramSaturationAnalyzer.format(saturation.requested()),
                    ProgramSaturationAnalyzer.format(saturation.applied())
            ));
        }
        if (saturations.size() > shown) {
            entries.append(Component.translatable(
                    "item.mathmod.programmed_talisman.saturation_more",
                    saturations.size() - shown
            ));
        }
        return Component.translatable("item.mathmod.programmed_talisman.saturated", entries);
    }

    public static Component saturationParameter(String parameter) {
        return Component.translatableWithFallback("saturation.mathmod.parameter." + parameter, parameter);
    }

    public static Component successfulCast(Component programName) {
        return Component.translatable("item.mathmod.programmed_talisman.executed_named", programName);
    }

    public static Component selectors(Map<String, Integer> selectors) {
        MutableComponent result = Component.empty();
        boolean first = true;
        for (Map.Entry<String, Integer> entry : selectors.entrySet()) {
            if (!first) {
                result.append(", ");
            }
            result.append(Component.literal(entry.getValue() + "x "));
            result.append(selector(entry.getKey()));
            first = false;
        }
        return result;
    }

    public static Component attributes(Map<String, Integer> attributes) {
        MutableComponent result = Component.empty();
        boolean first = true;
        for (Map.Entry<String, Integer> entry : attributes.entrySet()) {
            if (!first) {
                result.append(", ");
            }
            result.append(attribute(entry.getKey()));
            result.append(" " + entry.getValue());
            first = false;
        }
        return result;
    }

    public static Component attribute(String attribute) {
        Component label = Component.translatableWithFallback(
                ProgramAttributes.translationKey(attribute),
                ProgramAttributes.fallbackLabel(attribute)
        );
        return ProgramQuantities.isCanonical(ProgramQuantities.canonical(attribute))
                ? label
                : Component.translatable("screen.mathmod.pack_attribute", label);
    }

    private static Component selector(String selector) {
        var material = ProgramResources.materialForSelector(selector);
        if (material.isPresent()) {
            String translationKey = material.get().displayTranslationKey();
            if (translationKey != null) {
                return Component.translatableWithFallback(
                        translationKey,
                        material.get().fallbackDisplayName()
                );
            }
            if (selector.startsWith("#") || selector.contains(",")) {
                return Component.literal(material.get().fallbackDisplayName());
            }
        }
        MutableComponent result = Component.empty();
        boolean first = true;
        for (String token : selector.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (!first) {
                result.append(" / ");
            }
            result.append(selectorToken(trimmed));
            first = false;
        }
        return first ? Component.literal(selector) : result;
    }

    private static Component selectorToken(String token) {
        if (token.startsWith("#")) {
            return Component.literal(token);
        }
        ResourceLocation id = ResourceLocation.tryParse(token);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return Component.literal(token);
        }
        return Component.translatable(BuiltInRegistries.ITEM.get(id).getDescriptionId());
    }
}
