package com.mathmod.cipher;

import com.mathmod.util.Nearest;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Set;

/**
 * Every number about Ciphers that is balance, a starting point. This is the only place that knows them, and a data file of
 * the server changes them.
 *
 * @param fewestPixels    a drawing with fewer, the Anchor counted, is no symbol
 * @param leastDifference pixels by which the drawings of one player have to differ
 * @param most            how many one player can know
 * @param chalkPerPixel   blocks of chalk line for the large one on the floor, as with everything that chalk pays for
 * @param chalkSmall      for the small one on an Anchor
 * @param mostGaps        questions that one Cipher can leave open
 * @param chalkFill       to answer the open questions of a written one again
 */
public record CipherLimits(int fewestPixels, int leastDifference, int most, int chalkPerPixel, int chalkSmall, int mostGaps, int chalkFill) {
    public static final CipherLimits DEFAULT = new CipherLimits(8, 4, 64, 1, 8, 3, 8);
    /** What one player knows goes to the client whole, so there is an end to it that no file changes. */
    public static final int MOST_EVER = 128;
    /** One side of the Anchor shows the answer of each gap. */
    public static final int MOST_GAPS_EVER = 4;
    /** Ciphers one inside of the other. No file changes it, because it is what a saved drawing can be. */
    public static final int MOST_FLOORS = 3;
    private static final int MOST_CHALK = 4096;
    private static final int PIXELS = CipherPixels.SIZE * CipherPixels.SIZE;
    private static final Set<String> FIELDS = Set.of("schema_version", "fewest_pixels", "least_difference", "most_known", "chalk_per_pixel", "chalk_small", "most_gaps", "chalk_fill");
    private static volatile CipherLimits current = DEFAULT;

    public CipherLimits {
        // Chalk is never free, and two drawings that are the same could not be told apart.
        between("fewest_pixels", fewestPixels, 2, PIXELS);
        between("least_difference", leastDifference, 1, PIXELS);
        between("most_known", most, 1, MOST_EVER);
        between("chalk_per_pixel", chalkPerPixel, 1, MOST_CHALK);
        between("chalk_small", chalkSmall, 1, MOST_CHALK);
        between("most_gaps", mostGaps, 0, MOST_GAPS_EVER);
        between("chalk_fill", chalkFill, 1, MOST_CHALK);
    }

    private static void between(String field, int value, int least, int most) {
        if (value < least || value > most) {
            throw new IllegalArgumentException(field + " must be between " + least + " and " + most + ", got " + value);
        }
    }

    public static CipherLimits current() {
        return current;
    }

    /** From the data of the server, and on a client from what the server told. */
    public static void publish(CipherLimits next) {
        current = next;
    }

    /** Strict reader: an unknown field or a bad value refuses the file. A field left out keeps its default. */
    public static CipherLimits parse(JsonElement element) {
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("the file must be a JSON object");
        }
        JsonObject json = element.getAsJsonObject();
        for (String field : json.keySet()) {
            if (!FIELDS.contains(field)) {
                throw new IllegalArgumentException("unknown field " + field + Nearest.hint(field, FIELDS));
            }
        }
        if (whole(json, "schema_version", 0) != 1) {
            throw new IllegalArgumentException("schema_version must be 1");
        }
        return new CipherLimits(whole(json, "fewest_pixels", DEFAULT.fewestPixels), whole(json, "least_difference", DEFAULT.leastDifference),
                whole(json, "most_known", DEFAULT.most), whole(json, "chalk_per_pixel", DEFAULT.chalkPerPixel), whole(json, "chalk_small", DEFAULT.chalkSmall),
                whole(json, "most_gaps", DEFAULT.mostGaps), whole(json, "chalk_fill", DEFAULT.chalkFill));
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
