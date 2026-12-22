package com.mathmod.assets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every reason a cast can fail for has text, so the player never reads a raw key. */
class ExecutionMessageAssetTest {
    private static final Pattern KEY = Pattern.compile("\"(item\\.mathmod\\.programmed_talisman\\.execute_[a-z0-9_]+)\"");

    @Test
    void everyFailureHasTextInBothLanguages() throws IOException {
        Set<String> used = new TreeSet<>();
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java"))) {
            for (Path source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher matcher = KEY.matcher(Files.readString(source));
                while (matcher.find()) {
                    used.add(matcher.group(1));
                }
            }
        }
        assertTrue(used.contains("item.mathmod.programmed_talisman.execute_region_invalid"));
        for (String locale : List.of("en_us", "pt_br")) {
            JsonObject language = JsonParser.parseString(Files.readString(
                    Path.of("src/main/resources/assets/mathmod/lang", locale + ".json"))).getAsJsonObject();
            assertEquals(List.of(), used.stream().filter(key -> !language.has(key)).toList(), locale);
        }
    }
}
