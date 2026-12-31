package com.mathmod.cipher;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mathmod.drawing.Foldable;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.util.Nearest;
import com.mojang.serialization.JsonOps;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * A Cipher that no player made. It says what any circle can say, and a data pack may add more of them.
 *
 * @param cipher  the copy that goes around, in the words of {@link #USUAL_LANGUAGE}
 * @param names   by language, and there is always one for that language
 * @param makers  by language too
 * @param taught  the rituals and giant ruins that teach it, by the names of their epiphanies
 * @param sale    empty for one that nobody sells
 * @param folded  what a sheet costs that casts it once and teaches nothing. Empty when nobody sells that
 */
public record WorldCipher(Cipher cipher, Map<String, String> names, Map<String, String> makers, Set<String> taught, Optional<Sale> sale, Optional<Sale> folded) {
    public static final String USUAL_LANGUAGE = "en_us";
    private static final Set<String> FIELDS = Set.of("schema_version", "name", "author", "look", "gaps", "function", "taught_by", "sold", "sold_folded");
    private static final Set<String> SOLD = Set.of("villager_level", "emeralds", "max_uses", "villager_xp");

    /** What a Mathemagician asks for it. Balance, and a starting point. */
    public record Sale(int level, int emeralds, int uses, int experience) {
        public static final Sale DEFAULT = new Sale(2, 8, 3, 10);
        public static final Sale FOLDED = new Sale(2, 3, 4, 5);

        public Sale {
            between("villager_level", level, 1, 5);
            between("emeralds", emeralds, 1, 64);
            between("max_uses", uses, 1, 64);
            between("villager_xp", experience, 0, 30);
        }
    }

    public WorldCipher {
        names = Map.copyOf(names);
        makers = Map.copyOf(makers);
        taught = Set.copyOf(taught);
    }

    public String id() {
        return cipher.id();
    }

    /** A copy of this one, whatever it says by now, in the words of whoever learns it. */
    public Cipher told(Cipher copy, String language) {
        return copy.called(names.getOrDefault(language, names.get(USUAL_LANGUAGE)), makers.getOrDefault(language, makers.get(USUAL_LANGUAGE)));
    }

    /**
     * Strict reader: an unknown field or a bad value refuses the file.
     *
     * @param id     the name of the file, with its namespace
     * @param places what can teach one
     */
    static WorldCipher parse(String id, JsonElement element, Set<String> places) {
        JsonObject json = object(element, "the file", FIELDS);
        if (whole(json, "schema_version", 0) != 1) {
            throw new IllegalArgumentException("schema_version must be 1");
        }
        if (id.length() > Cipher.MOST_LETTERS_OF_ID) {
            throw new IllegalArgumentException("the name of the file is too long");
        }
        Map<String, String> names = words(json, "name", PlaceGlyph.MOST_LETTERS);
        Map<String, String> makers = words(json, "author", Cipher.MOST_LETTERS_OF_ID);
        names.values().stream().filter(name -> !PlaceGlyph.clean(name).equals(name)).findFirst().ifPresent(name -> {
            throw new IllegalArgumentException("not a name of a Cipher: " + name);
        });
        JsonObject saved = new JsonObject();
        saved.addProperty("version", Cipher.VERSION);
        saved.addProperty("id", id);
        saved.addProperty("name", names.get(USUAL_LANGUAGE));
        saved.addProperty("author", makers.get(USUAL_LANGUAGE));
        for (String field : List.of("look", "gaps", "function")) {
            if (json.has(field)) {
                saved.add(field, json.get(field));
            }
        }
        Cipher cipher = Cipher.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow(IllegalArgumentException::new);
        if (SheetCipher.of(cipher, true).isEmpty()) {
            throw new IllegalArgumentException("it does not fit on a sheet");
        }
        CipherBook.NONE.problem("", cipher.name(), cipher.drawn(), CipherLimits.DEFAULT).ifPresent(problem -> {
            throw new IllegalArgumentException("nobody could draw it: " + problem.refusal());
        });
        Set<String> taught = new LinkedHashSet<>();
        if (json.has("taught_by")) {
            if (!json.get("taught_by").isJsonArray()) {
                throw new IllegalArgumentException("taught_by must be a list");
            }
            for (JsonElement place : json.getAsJsonArray("taught_by")) {
                String name = text(place, "taught_by");
                if (!places.contains(name)) {
                    throw new IllegalArgumentException("unknown place " + name + " in taught_by");
                }
                taught.add(name);
            }
        }
        Optional<Sale> folded = sale(json, "sold_folded", Sale.FOLDED);
        if (folded.isPresent() && Foldable.refusal(cipher.reading(false)).isPresent()) {
            throw new IllegalArgumentException("sold_folded: it needs its place, so it does not fold");
        }
        return new WorldCipher(cipher, names, makers, taught, sale(json, "sold", Sale.DEFAULT), folded);
    }

    private static Optional<Sale> sale(JsonObject json, String field, Sale usual) {
        if (!json.has(field)) {
            return Optional.empty();
        }
        JsonObject sold = object(json.get(field), field, SOLD);
        return Optional.of(new Sale(whole(sold, "villager_level", usual.level), whole(sold, "emeralds", usual.emeralds),
                whole(sold, "max_uses", usual.uses), whole(sold, "villager_xp", usual.experience)));
    }

    /** One text for each language, or a single one for all of them. */
    private static Map<String, String> words(JsonObject json, String field, int most) {
        Map<String, String> words = new TreeMap<>();
        JsonElement said = json.get(field);
        if (said != null && said.isJsonObject()) {
            said.getAsJsonObject().entrySet().forEach(word -> words.put(word.getKey(), text(word.getValue(), field)));
        } else if (said != null) {
            words.put(USUAL_LANGUAGE, text(said, field));
        }
        if (!words.containsKey(USUAL_LANGUAGE)) {
            throw new IllegalArgumentException(field + " needs a text for " + USUAL_LANGUAGE);
        }
        words.values().stream().filter(word -> word.isBlank() || word.length() > most).findFirst().ifPresent(word -> {
            throw new IllegalArgumentException(field + " must have 1 to " + most + " letters: " + word);
        });
        return words;
    }

    private static void between(String field, int value, int least, int most) {
        if (value < least || value > most) {
            throw new IllegalArgumentException(field + " must be between " + least + " and " + most + ", got " + value);
        }
    }

    private static JsonObject object(JsonElement element, String what, Set<String> fields) {
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException(what + " must be a JSON object");
        }
        for (String field : element.getAsJsonObject().keySet()) {
            if (!fields.contains(field)) {
                throw new IllegalArgumentException("unknown field " + field + Nearest.hint(field, fields));
            }
        }
        return element.getAsJsonObject();
    }

    private static String text(JsonElement value, String field) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(field + " must be a text");
        }
        return value.getAsString();
    }

    private static int whole(JsonObject json, String field, int fallback) {
        if (!json.has(field)) {
            return fallback;
        }
        JsonElement value = json.get(field);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber() || value.getAsDouble() != Math.rint(value.getAsDouble())
                || Math.abs(value.getAsDouble()) > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(field + " must be a whole number");
        }
        return value.getAsInt();
    }
}
