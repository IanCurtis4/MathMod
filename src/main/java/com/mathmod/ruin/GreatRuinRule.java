package com.mathmod.ruin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mathmod.drawing.Shape;
import com.mathmod.knowledge.KnowledgeGrant;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.util.NamespacedId;
import com.mathmod.util.Nearest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * What a data pack may change of a giant ruin. All of it is balance, and starting points.
 *
 * @param enabled   false for one that is not to be found in new land
 * @param radius    from the middle to the wall, in blocks
 * @param height    from the floor to the top. The Meridians and the Sum get it from their radius
 * @param thickness of the walls
 * @param standing  how much of it still stands, in hundredths
 * @param chest     the loot of the chest in the middle
 * @param grants    runes and theorems that its epiphany teaches
 * @param figures   figures that its epiphany teaches the compass
 */
public record GreatRuinRule(boolean enabled, int radius, int height, int thickness, int standing, Blocks blocks, String chest, List<KnowledgeGrant> grants, List<Shape> figures) {
    // Safety, not balance: none of these is in a file.
    /**
     * From the middle to the farthest block. A chunk only knows of structures that start within 8 chunks, and a small ruin
     * looks 6 chunks around for a bigger one to make room for, so a wider one could be cut or run over.
     */
    public static final int MAX_REACH = 80;
    public static final int MAX_HEIGHT = 80;
    public static final int MAX_THICKNESS = 4;

    private static final Set<String> FIELDS = Set.of("schema_version", "enabled", "radius", "height", "thickness", "standing", "blocks", "chest", "teaches");
    private static final Set<String> BLOCKS = Set.of("wall", "worn", "cracked", "accent", "floor", "sign", "light");
    private static final Set<String> TEACHES = Set.of("grants", "figures");
    private static final Set<String> GRANT = Set.of("kind", "id");

    /**
     * @param wall    most of it
     * @param worn    here and there in the wall
     * @param cracked the same, less often
     * @param accent  the lines that show the figure
     * @param floor   under the chalk
     * @param sign    a sign that stands on the floor
     * @param light   four of these stand around the chalk
     */
    public record Blocks(String wall, String worn, String cracked, String accent, String floor, String sign, String light) {
        public List<String> built() {
            return List.of(wall, worn, cracked, accent, floor);
        }
    }

    public GreatRuinRule {
        grants = List.copyOf(grants);
        figures = List.copyOf(figures);
    }

    /** One that is to be found in new land. */
    GreatRuinRule(int radius, int height, int thickness, int standing, Blocks blocks, String chest, List<KnowledgeGrant> grants, List<Shape> figures) {
        this(true, radius, height, thickness, standing, blocks, chest, grants, figures);
    }

    /** Strict reader: an unknown field or a bad value refuses the file. A field left out keeps what the mod ships. */
    public static GreatRuinRule parse(GreatRuin ruin, JsonElement element) {
        JsonObject json = object(element, "the file", FIELDS);
        if (whole(json, "schema_version", 0) != 1) {
            throw new IllegalArgumentException("schema_version must be 1");
        }
        GreatRuinRule shipped = ruin.shipped();
        // Each check names the range of this ruin, which is what somebody who writes the file needs to know.
        int radius = whole(json, "radius", shipped.radius);
        int height = switch (ruin) {
            case MERIDIANS -> follows(json, between("radius", radius, 24, MAX_REACH));
            case SUM -> {
                if (radius != 16) {
                    throw new IllegalArgumentException("radius must be 16, so that every cube is made of whole blocks and the floor fits in the first one");
                }
                yield follows(json, 4 * radius - 1);
            }
            default -> whole(json, "height", shipped.height);
        };
        switch (ruin) {
            case DOME -> {
                between("height", height, 22, MAX_HEIGHT);
                between("radius", radius, 16, Math.min(MAX_REACH, height - 6));
            }
            case TOWERS -> {
                between("radius", radius, 18, 32);
                between("height", height, 16, MAX_HEIGHT);
            }
            case HOURGLASS -> {
                between("radius", radius, 13, 24);
                between("height", height, 3 * radius, MAX_HEIGHT);
            }
            case MERIDIANS, SUM -> {
            }
        }
        Blocks blocks = shipped.blocks;
        if (json.has("blocks")) {
            JsonObject named = object(json.get("blocks"), "blocks", BLOCKS);
            blocks = new Blocks(text(named, "wall", blocks.wall), text(named, "worn", blocks.worn), text(named, "cracked", blocks.cracked),
                    text(named, "accent", blocks.accent), text(named, "floor", blocks.floor), text(named, "sign", blocks.sign), text(named, "light", blocks.light));
        }
        List<KnowledgeGrant> grants = shipped.grants;
        List<Shape> figures = shipped.figures;
        if (json.has("teaches")) {
            JsonObject teaches = object(json.get("teaches"), "teaches", TEACHES);
            if (teaches.has("grants")) {
                grants = new ArrayList<>();
                for (JsonElement grant : array(teaches, "grants")) {
                    JsonObject named = object(grant, "a grant", GRANT);
                    String kind = text(named, "kind", "");
                    grants.add(new KnowledgeGrant(KnowledgeKind.parse(kind).orElseThrow(() -> new IllegalArgumentException("unknown kind of knowledge " + kind)),
                            NamespacedId.parse(text(named, "id", ""))));
                }
            }
            if (teaches.has("figures")) {
                figures = new ArrayList<>();
                for (JsonElement figure : array(teaches, "figures")) {
                    String id = string(figure, "figures");
                    figures.add(Shape.fromId(id).orElseThrow(() -> new IllegalArgumentException("unknown figure " + id)));
                }
            }
        }
        return new GreatRuinRule(yes(json, "enabled", shipped.enabled), radius, height, between("thickness", whole(json, "thickness", shipped.thickness), 1, MAX_THICKNESS),
                between("standing", whole(json, "standing", shipped.standing), 50, 100), blocks, NamespacedId.parse(text(json, "chest", shipped.chest)).toString(), grants, figures);
    }

    /** The same as a file, so that a ruin that is half in the world keeps the rule that it began with. */
    JsonObject json(GreatRuin ruin) {
        JsonObject json = new JsonObject();
        json.addProperty("schema_version", 1);
        json.addProperty("enabled", enabled);
        json.addProperty("radius", radius);
        if (ruin != GreatRuin.MERIDIANS && ruin != GreatRuin.SUM) {
            json.addProperty("height", height);
        }
        json.addProperty("thickness", thickness);
        json.addProperty("standing", standing);
        JsonObject named = new JsonObject();
        named.addProperty("wall", blocks.wall);
        named.addProperty("worn", blocks.worn);
        named.addProperty("cracked", blocks.cracked);
        named.addProperty("accent", blocks.accent);
        named.addProperty("floor", blocks.floor);
        named.addProperty("sign", blocks.sign);
        named.addProperty("light", blocks.light);
        json.add("blocks", named);
        json.addProperty("chest", chest);
        JsonObject teaches = new JsonObject();
        JsonArray granted = new JsonArray();
        for (KnowledgeGrant grant : grants) {
            JsonObject one = new JsonObject();
            one.addProperty("kind", grant.kind().serializedName());
            one.addProperty("id", grant.id().toString());
            granted.add(one);
        }
        teaches.add("grants", granted);
        JsonArray drawn = new JsonArray();
        figures.forEach(figure -> drawn.add(figure.id()));
        teaches.add("figures", drawn);
        json.add("teaches", teaches);
        return json;
    }

    private static int follows(JsonObject json, int height) {
        if (json.has("height")) {
            throw new IllegalArgumentException("height follows from the radius here, so leave it out");
        }
        return height;
    }

    private static int between(String field, int value, int least, int most) {
        if (value < least || value > most) {
            throw new IllegalArgumentException(field + " must be between " + least + " and " + most + ", got " + value);
        }
        return value;
    }

    private static JsonObject object(JsonElement element, String what, Set<String> fields) {
        if (element == null || !element.isJsonObject()) {
            throw new IllegalArgumentException(what + " must be a JSON object");
        }
        for (String field : element.getAsJsonObject().keySet()) {
            if (!fields.contains(field)) {
                throw new IllegalArgumentException("unknown field " + field + Nearest.hint(field, fields));
            }
        }
        return element.getAsJsonObject();
    }

    private static JsonArray array(JsonObject json, String field) {
        if (!json.get(field).isJsonArray()) {
            throw new IllegalArgumentException(field + " must be a list");
        }
        return json.getAsJsonArray(field);
    }

    private static String text(JsonObject json, String field, String fallback) {
        return json.has(field) ? string(json.get(field), field) : fallback;
    }

    private static String string(JsonElement value, String field) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(field + " must be a text");
        }
        return value.getAsString();
    }

    private static boolean yes(JsonObject json, String field, boolean fallback) {
        if (!json.has(field)) {
            return fallback;
        }
        JsonElement value = json.get(field);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException(field + " must be true or false");
        }
        return value.getAsBoolean();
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
