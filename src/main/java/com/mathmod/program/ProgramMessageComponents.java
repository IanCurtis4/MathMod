package com.mathmod.program;

import com.mathmod.dimension.DimensionConstants;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.MathModRuneBootstrap;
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
                    number(saturation.requested()),
                    number(saturation.applied())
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

    /** A number written with the reader's own decimal mark. */
    public static Component number(double value) {
        String[] parts = ProgramSaturationAnalyzer.format(value).split("\\.");
        return parts.length == 1 ? Component.literal(parts[0])
                : Component.translatable("mathmod.number.decimal", parts[0], parts[1]);
    }

    public static Component saturationParameter(String parameter) {
        return Component.translatableWithFallback("saturation.mathmod.parameter." + parameter, parameter);
    }

    public static Component dimension(String dimensionId) {
        String path = dimensionId.substring(dimensionId.indexOf(':') + 1);
        // Vanilla has no names for its own dimensions; other mods name theirs with dimension.<ns>.<path>.
        String prefix = dimensionId.startsWith("minecraft:") ? "mathmod.dimension." : "dimension.";
        return Component.translatableWithFallback(
                prefix + dimensionId.replace(':', '.').replace('/', '.'), ProgramAttributes.fallbackLabel(path));
    }

    /** "Local constants (Nether): range x2", the same line for the status and the ledger. */
    public static Component dimensionRange(String dimensionId, double rangeScale) {
        return Component.translatable("screen.mathmod.dimension_constants.range",
                dimension(dimensionId), number(rangeScale));
    }

    /** "Creature search: 8 written, 16 here (no extra cost)". */
    public static Component localReach(LocalReach reach) {
        return Component.translatable("screen.mathmod.dimension_constants.reach",
                Component.translatable(reach.envelope().translationKey(), number(reach.written())),
                number(reach.local()));
    }

    /** The limits the proof is subject to here, or empty when it uses none of them. */
    public static java.util.Optional<Component> dimensionLimits(ProgramGraph graph, DimensionConstants constants) {
        MutableComponent entries = Component.empty();
        var limits = constants.limitsFor(graph, MathModRuneBootstrap.registry());
        limits.forEach((envelope, limit) -> {
            if (!entries.getSiblings().isEmpty()) {
                entries.append(", ");
            }
            entries.append(Component.translatable(envelope.translationKey(), number(limit)));
        });
        return limits.isEmpty()
                ? java.util.Optional.empty()
                : java.util.Optional.of(Component.translatable("screen.mathmod.dimension_constants.limits", entries));
    }

    /** "Strength here: Vital x0.5". Empty when nothing in the proof is stronger or weaker here. */
    public static java.util.Optional<Component> dimensionStrengths(ProgramGraph graph, DimensionConstants constants) {
        MutableComponent entries = Component.empty();
        constants.strengthsFor(graph, MathModRuneBootstrap.registry()).forEach((aspect, times) -> {
            if (!entries.getSiblings().isEmpty()) {
                entries.append(", ");
            }
            entries.append(Component.translatable("screen.mathmod.dimension_constants.strength", Component.translatable(aspect.translationKey()), number(times)));
        });
        return entries.getSiblings().isEmpty() ? java.util.Optional.empty()
                : java.util.Optional.of(Component.translatable("screen.mathmod.dimension_constants.strengths", dimension(constants.dimensionId()), entries));
    }

    /** Warning shown before the cast when the dimension forbids a step of the proof. */
    public static java.util.Optional<Component> dimensionWarning(ProgramGraph graph, DimensionConstants constants) {
        return constants.firstBlocked(graph, MathModRuneBootstrap.registry()).map(blocked -> Component.translatable(
                "screen.mathmod.dimension_blocked",
                blockedArguments(blocked, constants.dimensionId())));
    }

    public static Component rune(String runeId) {
        return Component.translatableWithFallback("rune." + runeId.replace(':', '.'), runeId);
    }

    /** Aspect, dimension and rune: the arguments of every "forbidden here" message. */
    public static Object[] blockedArguments(DimensionConstants.BlockedRune blocked, String dimensionId) {
        return new Object[]{
                Component.translatable(blocked.aspect().translationKey()), dimension(dimensionId), rune(blocked.runeId())};
    }

    public static Component successfulCast(Component programName) {
        return Component.translatable("item.mathmod.programmed_talisman.executed_named", programName);
    }

    public static Component successfulCast(Component programName, int remainderStored) {
        return remainderStored == 0
                ? successfulCast(programName)
                : Component.translatable("item.mathmod.programmed_talisman.executed_remainder", programName, remainderStored);
    }

    /** What a cast did, with the blocks that it took away or sealed, if it was one of those. */
    public static Component successfulCast(Component programName, ProgramExecutionResult result) {
        return result.tellsMore()
                ? Component.translatable(result.messageKey() + (result.remainderStored() == 0 ? "" : "_remainder"),
                        programName, result.messageArguments().getFirst(), result.remainderStored())
                : successfulCast(programName, result.remainderStored());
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

    public static Component selector(String selector) {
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
