package com.mathmod.knowledge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mathmod.util.NamespacedId;
import com.mathmod.util.Nearest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * An epiphany that comes from doing the same magic twice with one thing changed, and seeing something else come of it.
 *
 * @param changes what has to change, as a {@link Trial} names it
 * @param sees    what may come out otherwise, any of them
 * @param least   by how much, where it is a number
 * @param teaches the pieces that the window of the chalk learns with it
 */
public record Experience(NamespacedId id, String title, String changes, List<String> sees, double least, List<String> teaches) {
    /** All that a trial knows of a place and of its drawing. */
    public static final Set<String> PLACE = Set.of("fall_heat", "fall_order", "heat", "order", "light", "night", "rain", "wax", "color", "refined", "turn", "gap", "reach", "size", "notch");
    /** All that a trial knows of what came of it. */
    public static final Set<String> SEEN = Set.of("strength", "free", "paid", "way", "cost", "blocks", "length");
    private static final Set<String> FIELDS = Set.of("schema_version", "title_key", "changes", "sees", "least", "teaches");
    private static final int MOST_PIECES = 16;

    /** What was seen: the one thing that changed, and the one thing that came of it. */
    public record Note(String changed, String from, String to, String seen, String before, String after) {
    }

    public Experience {
        sees = List.copyOf(sees);
        teaches = List.copyOf(teaches);
        if (!PLACE.contains(changes)) {
            throw new IllegalArgumentException("changes must be one of " + PLACE.stream().sorted().toList() + ", got " + changes);
        }
        if (sees.isEmpty() || !SEEN.containsAll(sees)) {
            throw new IllegalArgumentException("sees must be some of " + SEEN.stream().sorted().toList() + ", got " + sees);
        }
        if (!(least >= 0.0D && least <= 100.0D)) {
            throw new IllegalArgumentException("least must be between 0 and 100, got " + least);
        }
        if (teaches.size() > MOST_PIECES) {
            throw new IllegalArgumentException("teaches must have at most " + MOST_PIECES + " pieces");
        }
    }

    /** What a player remembers of it. */
    public NamespacedId epiphany() {
        return NamespacedId.of(id.namespace(), "experience/" + id.path());
    }

    /** What two trials show about it, if they do. */
    public Optional<Note> shown(Trial before, Trial now) {
        // The second gap of a Cipher is "gap#2".
        String name = now.changed(before).filter(changed -> changed.equals(changes) || changed.startsWith(changes + "#")).orElse(null);
        if (name == null) {
            return Optional.empty();
        }
        return sees.stream().filter(seen -> before.seen().containsKey(seen) && now.seen().containsKey(seen) && apart(before.seen().get(seen), now.seen().get(seen))).findFirst()
                .map(seen -> new Note(changes, before.place().getOrDefault(name, ""), now.place().getOrDefault(name, ""), seen, before.seen().get(seen), now.seen().get(seen)));
    }

    private boolean apart(String one, String other) {
        if (one.equals(other)) {
            return false;
        }
        try {
            return Math.abs(Double.parseDouble(one) - Double.parseDouble(other)) >= least;
        } catch (NumberFormatException exception) {
            return true;
        }
    }

    public static Experience parse(NamespacedId id, JsonElement file) {
        JsonObject json = file.getAsJsonObject();
        json.keySet().stream().filter(field -> !FIELDS.contains(field)).findFirst().ifPresent(field -> {
            throw new IllegalArgumentException("unknown field " + field + Nearest.hint(field, FIELDS));
        });
        if (!json.has("schema_version") || json.get("schema_version").getAsInt() != 1) {
            throw new IllegalArgumentException("schema_version must be 1");
        }
        for (String field : List.of("title_key", "changes", "sees")) {
            if (!json.has(field)) {
                throw new IllegalArgumentException(field + " is missing");
            }
        }
        return new Experience(id, json.get("title_key").getAsString(), json.get("changes").getAsString(), texts(json.get("sees")),
                json.has("least") ? json.get("least").getAsDouble() : 0.0D, json.has("teaches") ? texts(json.get("teaches")) : List.of());
    }

    private static List<String> texts(JsonElement list) {
        List<String> texts = new ArrayList<>();
        list.getAsJsonArray().forEach(text -> texts.add(text.getAsString()));
        return texts;
    }
}
