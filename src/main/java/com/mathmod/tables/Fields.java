package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.util.Nearest;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Strict reader of one file of a pack. What is left out is {@code null}, and every refusal names its field.
 *
 * @param at where this object is in the file, as {@code materials[0].}, or nothing for the file itself
 */
public record Fields(JsonObject json, String at) {
    static final int MOST_AMOUNT = 1000;
    private static final int MOST_QUANTITIES = 16;
    private static final int LONGEST_TEXT = 256;

    public static Fields file(JsonElement element, Set<String> known) {
        Fields fields = of(element, "", "the file", known);
        Integer version = fields.whole("schema_version", 1, Integer.MAX_VALUE);
        if (version == null || version != 1) {
            throw new IllegalArgumentException("schema_version must be 1");
        }
        return fields;
    }

    public static Fields of(JsonElement element, String at, String name, Set<String> known) {
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException(name + " must be a JSON object");
        }
        for (String field : element.getAsJsonObject().keySet()) {
            if (!known.contains(field)) {
                throw new IllegalArgumentException("unknown field " + at + field + (field.equals("tier") ? ", it is called grade" : Nearest.hint(field, known)));
            }
        }
        return new Fields(element.getAsJsonObject(), at);
    }

    public boolean has(String field) {
        return json.has(field);
    }

    public Integer whole(String field, int least, int most) {
        return has(field) ? whole(json.get(field), at + field, least, most) : null;
    }

    private static int whole(JsonElement value, String name, int least, int most) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber() || value.getAsDouble() != Math.rint(value.getAsDouble())) {
            throw new IllegalArgumentException(name + " must be a whole number");
        }
        double number = value.getAsDouble();
        if (number < least || number > most) {
            throw new IllegalArgumentException(name + " must be between " + least + " and " + most + ", got " + value);
        }
        return (int) number;
    }

    Double number(String field, double least, double most) {
        if (!has(field)) {
            return null;
        }
        JsonElement value = json.get(field);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(at + field + " must be a number");
        }
        double number = value.getAsDouble();
        // Also refuses what is no number at all.
        if (!(number >= least && number <= most)) {
            throw new IllegalArgumentException(at + field + " must be between " + plain(least) + " and " + plain(most) + ", got " + value);
        }
        return number;
    }

    /** Without a point when there is nothing after it. */
    public static String plain(double number) {
        return number == Math.rint(number) ? Long.toString((long) number) : Double.toString(number);
    }

    public Boolean yesOrNo(String field) {
        if (!has(field)) {
            return null;
        }
        JsonElement value = json.get(field);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException(at + field + " must be true or false");
        }
        return value.getAsBoolean();
    }

    public String text(String field) {
        if (!has(field)) {
            return null;
        }
        JsonElement value = json.get(field);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString() || value.getAsString().isBlank()) {
            throw new IllegalArgumentException(at + field + " must be a text that is not empty");
        }
        if (value.getAsString().length() > LONGEST_TEXT) {
            throw new IllegalArgumentException(at + field + " must have at most " + LONGEST_TEXT + " letters");
        }
        return value.getAsString().trim();
    }

    /** Points by quantity, under the names that scripts use too. */
    Map<String, Integer> quantities(String field) {
        if (!has(field)) {
            return null;
        }
        if (!json.get(field).isJsonObject()) {
            throw new IllegalArgumentException(at + field + " must be a JSON object, as {\"energy\": 2}");
        }
        Map<String, Integer> points = new LinkedHashMap<>();
        json.getAsJsonObject(field).asMap().forEach((name, value) -> {
            if (name.isBlank() || name.length() > 64) {
                throw new IllegalArgumentException(at + field + " has a name that is empty or too long");
            }
            points.put(name.trim(), whole(value, at + field + "." + name, 1, MOST_AMOUNT));
        });
        if (points.size() > MOST_QUANTITIES) {
            throw new IllegalArgumentException(at + field + " must have at most " + MOST_QUANTITIES + " names");
        }
        return points;
    }

    /** The names that are none of the 8 quantities. Scripts may use such names, but in a file it is most often a slip. */
    static java.util.List<String> strangers(Map<String, Integer> quantities) {
        return quantities == null ? java.util.List.of()
                : quantities.keySet().stream().filter(name -> !ProgramQuantities.isCanonical(ProgramQuantities.canonical(name))).sorted().toList();
    }
}
