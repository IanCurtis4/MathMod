package com.mathmod.structure;

import com.mathmod.util.Nearest;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.ToIntFunction;

/**
 * What has to stand around a block for it to reach a level. It asks for a symmetry, a weight and some blocks, never for
 * one fixed plan.
 *
 * @param id        the name of its file
 * @param core      the block in the middle
 * @param level     the tier that the core reaches, from 2 to 4
 * @param radius    blocks to each side of the core that count, before the dimension scales them
 * @param height    layers that count, from the one of the core up
 * @param mass      the least weight, in the units of the physical profiles
 * @param blocks    how many of each block or block tag
 * @param pedestals how many of each item or item tag on Witness Pedestals
 */
public record StructureRule(String id, String core, int level, int radius, int height, Symmetry symmetry, double mass,
                            Map<String, Integer> blocks, Map<String, Integer> pedestals) {
    public static final int MAX_RADIUS = 8;
    public static final int MAX_HEIGHT = 16;
    private static final Set<String> FIELDS = Set.of("schema_version", "core", "level", "radius", "height", "symmetry", "mass", "blocks", "pedestals");
    private static final int MAX_MASS = 100_000;
    private static final int MAX_COUNT = 999;
    private static final int MAX_SELECTORS = 16;

    public enum Kind {
        SYMMETRY, MASS, BLOCKS, PEDESTALS
    }

    /**
     * Something that is missing.
     *
     * @param selector what is counted, for blocks and pedestals
     * @param cells    what breaks the symmetry, the nearest first
     */
    public record Lack(Kind kind, String selector, double have, double need, List<Built.Mismatch> cells) {
    }

    public StructureRule {
        within("level", level, 2, 4);
        within("radius", radius, 1, MAX_RADIUS);
        within("height", height, 1, MAX_HEIGHT);
        if (!(mass >= 0.0D && mass <= MAX_MASS)) {
            throw new IllegalArgumentException("mass must be between 0 and " + MAX_MASS + ", got " + mass);
        }
        blocks = Map.copyOf(blocks);
        pedestals = Map.copyOf(pedestals);
    }

    /** The same rule where the reach of magic is scaled. Only the area follows it. */
    public StructureRule scaled(double rangeScale) {
        int reach = (int) Math.max(1L, Math.min(MAX_RADIUS, Math.round(radius * rangeScale)));
        return reach == radius ? this : new StructureRule(id, core, level, reach, height, symmetry, mass, blocks, pedestals);
    }

    /** The same rule when only its lowest layers count. */
    public StructureRule lowered(int layers) {
        return layers >= height ? this : new StructureRule(id, core, level, radius, layers, symmetry, mass, blocks, pedestals);
    }

    /**
     * What is missing, or nothing when the level is reached.
     *
     * @param built        what stands around the core
     * @param blockCount   how many of its blocks match a selector
     * @param offeredCount how many items on its pedestals match a selector
     */
    public List<Lack> lacks(Built built, ToIntFunction<String> blockCount, ToIntFunction<String> offeredCount) {
        List<Lack> lacks = new ArrayList<>();
        List<Built.Mismatch> cells = built.mismatches(symmetry);
        if (!cells.isEmpty()) {
            lacks.add(new Lack(Kind.SYMMETRY, null, 0.0D, 0.0D, cells));
        }
        if (built.mass() < mass) {
            lacks.add(new Lack(Kind.MASS, null, built.mass(), mass, List.of()));
        }
        count(Kind.BLOCKS, blocks, blockCount, lacks);
        count(Kind.PEDESTALS, pedestals, offeredCount, lacks);
        return List.copyOf(lacks);
    }

    private static void count(Kind kind, Map<String, Integer> wanted, ToIntFunction<String> count, List<Lack> lacks) {
        new TreeMap<>(wanted).forEach((selector, need) -> {
            int have = count.applyAsInt(selector);
            if (have < need) {
                lacks.add(new Lack(kind, selector, have, need, List.of()));
            }
        });
    }

    /** Strict reader: an unknown field or a bad value refuses the file. */
    public static StructureRule parse(String id, JsonElement element) {
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("the file must be a JSON object");
        }
        JsonObject json = element.getAsJsonObject();
        for (String field : json.keySet()) {
            if (!FIELDS.contains(field)) {
                throw new IllegalArgumentException("unknown field " + field + Nearest.hint(field, FIELDS));
            }
        }
        if (whole(json, "schema_version") != 1) {
            throw new IllegalArgumentException("schema_version must be 1");
        }
        return new StructureRule(id, selector(text(json, "core"), false), whole(json, "level"), whole(json, "radius"),
                whole(json, "height"), json.has("symmetry") ? Symmetry.fromId(text(json, "symmetry")) : Symmetry.NONE,
                json.has("mass") ? number(json, "mass") : 0.0D, counts(json, "blocks"), counts(json, "pedestals"));
    }

    private static Map<String, Integer> counts(JsonObject json, String field) {
        if (!json.has(field)) {
            return Map.of();
        }
        if (!json.get(field).isJsonObject() || json.getAsJsonObject(field).size() > MAX_SELECTORS) {
            throw new IllegalArgumentException(field + " must be an object with at most " + MAX_SELECTORS + " selectors");
        }
        JsonObject entries = json.getAsJsonObject(field);
        Map<String, Integer> counts = new TreeMap<>();
        for (String key : entries.keySet()) {
            int count = whole(entries, key);
            within(field + " " + key, count, 1, MAX_COUNT);
            counts.put(selector(key, true), count);
        }
        return counts;
    }

    private static String selector(String text, boolean tags) {
        if (!text.matches((tags ? "#?" : "") + "[a-z0-9_.-]+:[a-z0-9_./-]+")) {
            throw new IllegalArgumentException("not an id: " + text);
        }
        return text;
    }

    private static String text(JsonObject json, String field) {
        if (!json.has(field) || !json.get(field).isJsonPrimitive() || !json.getAsJsonPrimitive(field).isString()) {
            throw new IllegalArgumentException(field + " must be a text");
        }
        return json.get(field).getAsString();
    }

    private static double number(JsonObject json, String field) {
        if (!json.has(field) || !json.get(field).isJsonPrimitive() || !json.getAsJsonPrimitive(field).isNumber()) {
            throw new IllegalArgumentException(field + " must be a number");
        }
        return json.get(field).getAsDouble();
    }

    private static int whole(JsonObject json, String field) {
        double value = number(json, field);
        if (value != Math.rint(value) || Math.abs(value) > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(field + " must be a whole number");
        }
        return (int) value;
    }

    private static void within(String field, int value, int least, int most) {
        if (value < least || value > most) {
            throw new IllegalArgumentException(field + " must be between " + least + " and " + most + ", got " + value);
        }
    }
}
