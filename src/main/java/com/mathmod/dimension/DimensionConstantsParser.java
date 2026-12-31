package com.mathmod.dimension;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mathmod.runes.RuneAspect;
import com.mathmod.util.Nearest;
import java.util.Map;
import java.util.EnumMap;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;

/** Strict reader of one profile file. Free of Minecraft classes, so plain unit tests can run it. */
final class DimensionConstantsParser {
    /** Named in W0 §2 but without effect yet; accepted so packs can prepare for them. */
    private static final Set<String> FIELDS = Set.of("schema_version", "range_scale", "blocked_aspects", "magnitude_scale", "amplified_aspects", "weakened_aspects");
    private static final Set<String> RESERVED =
            Set.of("gravity_scale");

    private DimensionConstantsParser() {
    }

    /** @param reservedField told about each accepted field that does nothing yet */
    static DimensionConstants parse(String dimension, JsonElement element, Consumer<String> reservedField) {
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("the file must contain a JSON object");
        }
        JsonObject json = element.getAsJsonObject();
        for (String field : json.keySet()) {
            if (RESERVED.contains(field)) {
                reservedField.accept(field);
            } else if (!FIELDS.contains(field)) {
                throw new IllegalArgumentException("unknown field " + field + Nearest.hint(field, FIELDS));
            }
        }
        if (!json.has("schema_version") || number(json, "schema_version") != 1.0D) {
            throw new IllegalArgumentException("schema_version must be 1");
        }
        double rangeScale = json.has("range_scale") ? number(json, "range_scale") : 1.0D;
        EnumSet<RuneAspect> blocked = EnumSet.noneOf(RuneAspect.class);
        if (json.has("blocked_aspects")) {
            if (!json.get("blocked_aspects").isJsonArray()) {
                throw new IllegalArgumentException("blocked_aspects must be a list");
            }
            for (JsonElement aspect : json.getAsJsonArray("blocked_aspects")) {
                if (!aspect.isJsonPrimitive() || !aspect.getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException("blocked_aspects must contain aspect names");
                }
                blocked.add(RuneAspect.byId(aspect.getAsString()));
            }
        }
        Map<RuneAspect, Double> strengths = new EnumMap<>(RuneAspect.class);
        strengths(json, "amplified_aspects", true, strengths);
        strengths(json, "weakened_aspects", false, strengths);
        return new DimensionConstants(dimension, rangeScale, blocked, json.has("magnitude_scale") ? number(json, "magnitude_scale") : 1.0D, strengths);
    }

    private static void strengths(JsonObject json, String field, boolean more, Map<RuneAspect, Double> strengths) {
        if (!json.has(field)) {
            return;
        }
        if (!json.get(field).isJsonObject()) {
            throw new IllegalArgumentException(field + " must be an object with a number for each aspect");
        }
        JsonObject written = json.getAsJsonObject(field);
        for (String id : written.keySet()) {
            double times = number(written, id);
            if (more ? times <= 1.0D : times >= 1.0D) {
                throw new IllegalArgumentException(field + ": " + id + " must be " + (more ? "more" : "less") + " than 1, got " + times);
            }
            if (strengths.put(RuneAspect.byId(id), times) != null) {
                throw new IllegalArgumentException(id + " is both amplified and weakened");
            }
        }
    }

    private static double number(JsonObject json, String field) {
        JsonElement value = json.get(field);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(field + " must be a number");
        }
        return value.getAsDouble();
    }
}
