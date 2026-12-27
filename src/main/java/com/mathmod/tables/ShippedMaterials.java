package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.program.PreparedWitnesses;
import com.mathmod.runes.ProgramQuantities;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;

/**
 * The materials that the mod ships, read from the files in its own jar. Startup scripts of KubeJS change these, and the files
 * of a pack go over both.
 */
public final class ShippedMaterials {
    /** In the order in which they were always known. A jar cannot be asked for the files in a folder. */
    static final List<String> IDS = Stream.concat(Stream.of(
            "feather", "redstone", "iron", "amethyst", "ender_pearl", "diamond", "quartz", "copper", "lapis", "prismarine", "vital_salt",
            "mercurial_draught", "umbral_powder", "noctilucent_lens", "grave_salt", "binding_resin", "homuncular_matrix", "axiomatic_ink",
            "recursive_seal", "tin", "bronze", "steel", "osmium", "arcane_essence", "allthemodium"),
            ProgramQuantities.canonicalIds().stream().map(PreparedWitnesses::id)).toList();

    private ShippedMaterials() {
    }

    public static List<RuneMaterialDefinition> all() {
        return IDS.stream().map(ShippedMaterials::read).toList();
    }

    private static RuneMaterialDefinition read(String id) {
        String path = "/data/mathmod/" + MaterialEdit.FOLDER + "/" + id + ".json";
        try (InputStream file = ShippedMaterials.class.getResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException("The jar has no " + path);
            }
            return MaterialEdit.parse(JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8))).over(id, null).orElseThrow();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + path, exception);
        }
    }
}
