package com.mathmod.guide;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.structure.Cell;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** The structures that the manual shows. The guide builds the same ones, so they are only written there. */
final class ManualStructures {
    private static final String ENTRY = "/assets/mathmod/patchouli_books/field_manual/en_us/entries/%s.json";
    private static final String CORE = "0";

    private ManualStructures() {
    }

    /** The blocks around the Anchor, from the lowest up. */
    static List<Step.Put> read(String entry) {
        JsonObject drawing = drawing(entry).orElseThrow(() -> new IllegalStateException("no structure in " + entry));
        JsonObject names = drawing.getAsJsonObject("mapping");
        List<JsonElement> layers = drawing.getAsJsonArray("pattern").asList();
        List<Step.Put> puts = new ArrayList<>();
        for (int y = 0; y < layers.size(); y++) {
            List<JsonElement> rows = layers.get(layers.size() - 1 - y).getAsJsonArray().asList();
            for (int x = 0; x < rows.size(); x++) {
                String row = rows.get(x).getAsString();
                for (int z = 0; z < row.length(); z++) {
                    String key = row.substring(z, z + 1);
                    if (!key.isBlank() && !key.equals(CORE)) {
                        puts.add(new Step.Put(new Cell(x - rows.size() / 2, y, z - row.length() / 2), names.get(key).getAsString(), "", null, true));
                    }
                }
            }
        }
        // Around the Anchor, as somebody would walk while building.
        puts.sort(Comparator.<Step.Put>comparingInt(put -> put.cell().y()).thenComparingDouble(put -> Math.atan2(put.cell().x(), -put.cell().z())));
        return puts;
    }

    private static Optional<JsonObject> drawing(String entry) {
        try (InputStream stream = ManualStructures.class.getResourceAsStream(ENTRY.formatted(entry))) {
            if (stream == null) {
                return Optional.empty();
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("pages").asList().stream()
                    .map(JsonElement::getAsJsonObject).filter(page -> page.has("multiblock")).findFirst().map(page -> page.getAsJsonObject("multiblock"));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
