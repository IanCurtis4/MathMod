package com.mathmod.tables;

import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Every {@link Property} in force, swapped at once. Before a world is open it is what the mod ships. */
public final class PropertyTable {
    /** The files of the mod itself, which its jar can not list. */
    static final List<String> SHIPPED = List.of("wound", "fire", "breath", "growth", "crop");
    /** More would not fit in the message to a player. */
    static final int MOST = 256;
    private static final Map<String, Property> OWN = shipped();
    private static volatile Map<String, Property> now = OWN;

    private PropertyTable() {
    }

    public static Optional<Property> find(String id) {
        return Optional.ofNullable(now.get(id));
    }

    /** By id. */
    public static Collection<Property> all() {
        return now.values();
    }

    /** Those that a figure of chalk can give to a creature. */
    public static List<Property> given() {
        return now.values().stream().filter(property -> property.writes() && !property.ofBlocks()).toList();
    }

    /** Those that a list of creatures can read. */
    public static List<Property> ofCreatures() {
        return now.values().stream().filter(property -> !property.ofBlocks()).toList();
    }

    public static void publish(Collection<Property> next) {
        Map<String, Property> all = new TreeMap<>();
        next.forEach(property -> all.put(property.id(), property));
        now = java.util.Collections.unmodifiableMap(all);
    }

    public static void reset() {
        now = OWN;
    }

    private static Map<String, Property> shipped() {
        Map<String, Property> own = new TreeMap<>();
        for (String name : SHIPPED) {
            String path = "/data/mathmod/" + Property.FOLDER + "/" + name + ".json";
            try (InputStream file = PropertyTable.class.getResourceAsStream(path)) {
                if (file == null) {
                    throw new IllegalStateException("The jar has no " + path);
                }
                own.put("mathmod:" + name, Property.parse("mathmod:" + name, JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8))));
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot read " + path, exception);
            }
        }
        return java.util.Collections.unmodifiableMap(own);
    }
}
