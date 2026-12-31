package com.mathmod.block;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mathmod.great.ChamberSize;
import com.mathmod.great.GreatProfile;
import com.mathmod.util.Nearest;

import java.util.Set;

/**
 * Numbers of the Remainder loop that a datapack may change (W0 §3), always under the ceilings of the server.
 *
 * @param weakestPerHour   units a chunk makes in one hour without any resonance
 * @param strongestPerHour the same at full resonance
 * @param cisternCapacity  units one Cistern takes
 * @param amethystPrice    units an Anchor takes in place of one amethyst shard
 * @param itemsPerUnit     items that a network carries for one unit, when a drawing on the floor sends them
 * @param wardRadius       the radius of a shell that costs one unit in an hour. Others cost as much more as they are larger
 * @param chamberItems     items that one block of volume of a Chamber keeps
 * @param chamberKinds     kinds of items that one slice of a Chamber keeps
 * @param chamberSurface   blocks of the surface of a Chamber that cost one unit in an hour
 */
public record RemainderSettings(double weakestPerHour, double strongestPerHour, int cisternCapacity, int amethystPrice, int itemsPerUnit, double wardRadius,
                                int chamberItems, int chamberKinds, double chamberSurface) {
    public static final double MAX_PER_HOUR = 60.0D;
    public static final int MAX_CAPACITY = 1_024;
    public static final int MAX_ITEMS_PER_UNIT = 1_000_000;
    public static final double MAX_WARD_RADIUS = 1_000.0D;
    public static final int MAX_CHAMBER_ITEMS = 10_000;
    public static final int MAX_CHAMBER_KINDS = 64;
    public static final double MAX_CHAMBER_SURFACE = 100_000.0D;
    public static final RemainderSettings DEFAULT = new RemainderSettings(2.5D, 10.0D, 64, 4, 512, 25.0D, 1_728, 8, 50.0D);

    private static final double POINTS_PER_HOURLY_UNIT = GnomonClock.POINTS_PER_UNIT / 72_000.0D;
    private static volatile RemainderSettings current = DEFAULT;

    public RemainderSettings {
        if (!(weakestPerHour >= 0.0D && weakestPerHour <= strongestPerHour && strongestPerHour <= MAX_PER_HOUR)) {
            throw new IllegalArgumentException("gnomon_units_per_hour must go from 0 to " + MAX_PER_HOUR
                    + " with weakest up to strongest, got " + weakestPerHour + " and " + strongestPerHour);
        }
        if (cisternCapacity < 1 || cisternCapacity > MAX_CAPACITY) {
            throw new IllegalArgumentException("cistern_capacity must be between 1 and " + MAX_CAPACITY + ", got " + cisternCapacity);
        }
        if (amethystPrice < 1 || amethystPrice > cisternCapacity) {
            throw new IllegalArgumentException("anchor_price_per_amethyst must be between 1 and cistern_capacity, got " + amethystPrice);
        }
        if (itemsPerUnit < 1 || itemsPerUnit > MAX_ITEMS_PER_UNIT) {
            throw new IllegalArgumentException("network_items_per_unit must be between 1 and " + MAX_ITEMS_PER_UNIT + ", got " + itemsPerUnit);
        }
        if (!(wardRadius >= 1.0D && wardRadius <= MAX_WARD_RADIUS)) {
            throw new IllegalArgumentException("ward_radius_for_one_per_hour must be between 1 and " + MAX_WARD_RADIUS + ", got " + wardRadius);
        }
        if (chamberItems < 1 || chamberItems > MAX_CHAMBER_ITEMS) {
            throw new IllegalArgumentException("chamber_items_per_block must be between 1 and " + MAX_CHAMBER_ITEMS + ", got " + chamberItems);
        }
        if (chamberKinds < 1 || chamberKinds > MAX_CHAMBER_KINDS) {
            throw new IllegalArgumentException("chamber_kinds_per_slice must be between 1 and " + MAX_CHAMBER_KINDS + ", got " + chamberKinds);
        }
        if (!(chamberSurface >= 1.0D && chamberSurface <= MAX_CHAMBER_SURFACE)) {
            throw new IllegalArgumentException("chamber_surface_for_one_per_hour must be between 1 and " + MAX_CHAMBER_SURFACE + ", got " + chamberSurface);
        }
    }

    /** What a solid of this outline keeps, and what it costs. */
    public ChamberSize chamber(GreatProfile profile) {
        return ChamberSize.of(profile, chamberItems, chamberKinds, chamberSurface);
    }

    public static RemainderSettings current() {
        return current;
    }

    static void publish(RemainderSettings settings) {
        current = settings;
    }

    /** Work done in one tick, in {@link GnomonClock} points. @param strength local field strength, 0 to 15 */
    public int pointsPerTick(int strength) {
        double share = Math.max(0, Math.min(15, strength)) / 15.0D;
        return (int) Math.round((weakestPerHour + (strongestPerHour - weakestPerHour) * share) * POINTS_PER_HOURLY_UNIT);
    }

    /** The rate that {@link #pointsPerTick} really gives. */
    public double unitsPerHour(int strength) {
        return pointsPerTick(strength) / POINTS_PER_HOURLY_UNIT;
    }

    /** Strict reader: an unknown field or a bad value refuses the file. A field left out keeps its default. */
    public static RemainderSettings parse(JsonElement element) {
        JsonObject json = object(element, "the file", Set.of(
                "schema_version", "gnomon_units_per_hour", "cistern_capacity", "anchor_price_per_amethyst", "network_items_per_unit", "ward_radius_for_one_per_hour",
                "chamber_items_per_block", "chamber_kinds_per_slice", "chamber_surface_for_one_per_hour"));
        if (!json.has("schema_version") || number(json, "schema_version", 0.0D) != 1.0D) {
            throw new IllegalArgumentException("schema_version must be 1");
        }
        JsonObject rate = json.has("gnomon_units_per_hour")
                ? object(json.get("gnomon_units_per_hour"), "gnomon_units_per_hour", Set.of("weakest", "strongest"))
                : new JsonObject();
        return new RemainderSettings(
                number(rate, "weakest", DEFAULT.weakestPerHour),
                number(rate, "strongest", DEFAULT.strongestPerHour),
                whole(json, "cistern_capacity", DEFAULT.cisternCapacity),
                whole(json, "anchor_price_per_amethyst", DEFAULT.amethystPrice),
                whole(json, "network_items_per_unit", DEFAULT.itemsPerUnit),
                number(json, "ward_radius_for_one_per_hour", DEFAULT.wardRadius),
                whole(json, "chamber_items_per_block", DEFAULT.chamberItems),
                whole(json, "chamber_kinds_per_slice", DEFAULT.chamberKinds),
                number(json, "chamber_surface_for_one_per_hour", DEFAULT.chamberSurface));
    }

    private static JsonObject object(JsonElement element, String name, Set<String> fields) {
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException(name + " must be a JSON object");
        }
        for (String field : element.getAsJsonObject().keySet()) {
            if (!fields.contains(field)) {
                throw new IllegalArgumentException("unknown field " + field + Nearest.hint(field, fields));
            }
        }
        return element.getAsJsonObject();
    }

    private static double number(JsonObject json, String field, double fallback) {
        if (!json.has(field)) {
            return fallback;
        }
        JsonElement value = json.get(field);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(field + " must be a number");
        }
        return value.getAsDouble();
    }

    private static int whole(JsonObject json, String field, int fallback) {
        double value = number(json, field, fallback);
        if (value != Math.rint(value) || Math.abs(value) > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(field + " must be a whole number");
        }
        return (int) value;
    }
}
