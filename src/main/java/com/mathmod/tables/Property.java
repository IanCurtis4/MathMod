package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.mathmod.runes.ProgramQuantities;
import java.util.List;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Something that magic can read of a creature or a block, and mostly write too, as
 * {@code data/<namespace>/mathmod/properties/<name>.json} says. A new file needs no new code: it names one of the
 * {@link Way ways} that the mod knows.
 *
 * @param of       the id of the effect or of the attribute, or the blocks as a block or a group after a {@code #}. Otherwise empty
 * @param state    the name of what a block shows, or empty
 * @param name     a translation key, or the words themselves
 * @param icon     the item that stands for it
 * @param harms    true for what only works on others, and never on people
 * @param most     what eight dots are worth: health, or seconds. For an attribute, what reads as a full 8
 * @param quantity what pays for it
 * @param perPoint how much of it one point pays
 * @param writes   false for what can only be read
 */
public record Property(String id, Way way, String of, String state, String name, String icon, boolean harms, double most, int mostLevel,
                       String quantity, double perPoint, boolean writes) {
    public static final String FOLDER = "mathmod/properties";
    /** Long enough for any mod, and short enough for a drawing. */
    public static final int LONGEST_ID = 96;
    public static final int DOTS = 8;
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Set<String> FIELDS = Set.of("schema_version", "way", "name", "icon", "effect", "attribute", "blocks", "state", "harms", "most",
            "most_level", "price", "writes", "enabled");

    /** How the mod reads and writes one. The number is as far as a pack may go: what protects a server stays here. */
    public enum Way {
        /** Keeps an effect for some seconds. */
        EFFECT(600.0D, "effect", "harms", "most", "most_level", "price"),
        /** Reads how much of the health is missing, and takes some. */
        WOUND(40.0D, "most", "price"),
        /** Reads how long it still burns, and sets it on fire for some seconds. */
        FIRE(120.0D, "most", "price"),
        /** Reads the breath and gives some seconds of it. */
        AIR(600.0D, "most", "price"),
        /** Reads how grown up it is, and makes a young one older by some seconds. */
        GROWTH(1200.0D, "most", "price"),
        /** Only reads. */
        ATTRIBUTE(1_000_000.0D, "attribute", "most"),
        /** What a block shows, as a door that is open. A network reads and writes it, and nothing else does. */
        BLOCK_STATE(0.0D, "blocks", "state", "writes");

        private final double cap;
        private final Set<String> fields;

        Way(double cap, String... fields) {
            this.cap = cap;
            this.fields = Set.of(fields);
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What harms never lasts longer. */
    public static final double MOST_HARMFUL_SECONDS = 120.0D;
    public static final int HIGHEST_LEVEL = 5;
    /** What a block shows without holding or growing anything. */
    private static final List<String> SWITCHES = List.of("open", "lit", "powered", "enabled", "active", "working", "running", "crafting", "triggered",
            "note", "delay", "mode", "inverted", "locked");
    private static final Set<Way> AT_ONCE = EnumSet.of(Way.WOUND, Way.AIR, Way.GROWTH);

    /** @return {@code null} for one that its file turns off */
    @Nullable
    public static Property parse(String id, JsonElement element) {
        if (id.length() > LONGEST_ID) {
            throw new IllegalArgumentException("its name must have at most " + LONGEST_ID + " letters with the namespace");
        }
        Fields file = Fields.file(element, FIELDS);
        if (Boolean.FALSE.equals(file.yesOrNo("enabled"))) {
            return null;
        }
        Way way = way(needed(file, "way"));
        for (String field : file.json().keySet()) {
            if (!way.fields.contains(field) && !Set.of("schema_version", "way", "name", "icon", "enabled").contains(field)) {
                throw new IllegalArgumentException("the way " + way.id() + " has no field " + field);
            }
        }
        String of = switch (way) {
            case EFFECT -> id(needed(file, "effect"), "effect");
            case ATTRIBUTE -> id(needed(file, "attribute"), "attribute");
            case BLOCK_STATE -> {
                String blocks = needed(file, "blocks");
                id(blocks.startsWith("#") ? blocks.substring(1) : blocks, "blocks");
                yield blocks;
            }
            default -> "";
        };
        String name = file.has("name") ? file.text("name") : "property." + id.replace(':', '.').replace('/', '.');
        String icon = id(needed(file, "icon"), "icon");
        if (way == Way.BLOCK_STATE) {
            String state = needed(file, "state");
            boolean writes = Boolean.TRUE.equals(file.yesOrNo("writes"));
            if (writes && !SWITCHES.contains(state)) {
                throw new IllegalArgumentException("a network pays nothing for what it changes, so it can only write a switch: " + String.join(", ", SWITCHES));
            }
            return new Property(id, way, of, state, name, icon, false, 0.0D, 1, "", 1.0D, writes);
        }
        boolean harms = way == Way.WOUND || way == Way.FIRE || Boolean.TRUE.equals(file.yesOrNo("harms"));
        Double most = file.number("most", way == Way.ATTRIBUTE ? 0.001D : 1.0D, harms ? Math.min(way.cap, MOST_HARMFUL_SECONDS) : way.cap);
        if (most == null) {
            throw new IllegalArgumentException("the way " + way.id() + " needs the field most");
        }
        if (way == Way.ATTRIBUTE) {
            return new Property(id, way, of, "", name, icon, false, most, 1, "", 1.0D, false);
        }
        Integer level = file.whole("most_level", 1, HIGHEST_LEVEL);
        if (!file.has("price")) {
            throw new IllegalArgumentException("the way " + way.id() + " needs the field price, because nothing is free");
        }
        Fields price = Fields.of(file.json().get("price"), "price.", "price", Set.of("quantity", "per_point"));
        String quantity = ProgramQuantities.canonical(needed(price, "quantity"));
        if (!ProgramQuantities.isCanonical(quantity)) {
            throw new IllegalArgumentException("price.quantity must be one of the 8 quantities, got " + price.text("quantity"));
        }
        Double perPoint = price.number("per_point", 0.01D, 1_000_000.0D);
        if (perPoint == null) {
            throw new IllegalArgumentException("price needs the field per_point");
        }
        return new Property(id, way, of, "", name, icon, harms, most, level == null ? 1 : level, quantity, perPoint, true);
    }

    private static String needed(Fields fields, String field) {
        if (!fields.has(field)) {
            throw new IllegalArgumentException("it needs the field " + fields.at() + field);
        }
        return fields.text(field);
    }

    private static Way way(String id) {
        return Arrays.stream(Way.values()).filter(way -> way.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException(
                "way must be one of " + Arrays.stream(Way.values()).map(Way::id).collect(Collectors.joining(", ")) + ", got " + id));
    }

    private static String id(String text, String field) {
        String id = text.contains(":") ? text : "minecraft:" + text;
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException(field + " must be an id, as minecraft:feather, got " + text);
        }
        return id;
    }

    /** The same one, which only works on others. */
    public Property harmful() {
        return new Property(id, way, of, state, name, icon, true, Math.min(most, MOST_HARMFUL_SECONDS), mostLevel, quantity, perPoint, writes);
    }

    public boolean ofBlocks() {
        return way == Way.BLOCK_STATE;
    }

    /** False for what happens at once. */
    public boolean lasts() {
        return !AT_ONCE.contains(way);
    }

    /** False where more dots would change nothing. */
    public boolean hasLevel() {
        return AT_ONCE.contains(way) || mostLevel > 1;
    }

    /** What so many dots are worth: a level, from 1, for what lasts, and an amount for what happens at once. */
    public double level(int dots) {
        return lasts() ? 1 + (Math.clamp(dots, 1, DOTS) - 1) * mostLevel / DOTS : dots * most / DOTS;
    }

    public double seconds(int dots) {
        return dots * most / DOTS;
    }

    /** What one creature costs. Nothing is free. @param level as {@link #level} says */
    public double points(double level, double seconds) {
        double points = Math.ceil((lasts() ? Math.min(seconds, most) : Math.min(level, most)) / perPoint - 1.0E-9D);
        return Math.max(1.0D, points) * (lasts() ? Math.clamp(Math.round(level), 1, mostLevel) : 1);
    }
}
