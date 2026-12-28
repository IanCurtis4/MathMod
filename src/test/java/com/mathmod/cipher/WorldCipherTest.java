package com.mathmod.cipher;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.drawing.ChalkFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ciphers that no player made, and the copies that go from one player to another. */
class WorldCipherTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Set<String> RUINS = Set.of("correspondence", "network", "triangulation", "choir", "gnomon", "lathe");

    @AfterEach
    void forget() {
        WorldCiphers.forget();
    }

    private static Map<String, JsonObject> files() throws Exception {
        Map<String, JsonObject> files = new TreeMap<>();
        try (var folder = Files.list(RESOURCES.resolve("data/mathmod/mathmod/world_ciphers"))) {
            for (Path file : folder.toList()) {
                files.put(file.getFileName().toString().replace(".json", ""), JsonParser.parseString(Files.readString(file)).getAsJsonObject());
            }
        }
        return files;
    }

    private static WorldCipher read(String name, JsonObject json) {
        return WorldCipher.parse("mathmod:" + name, json, RUINS);
    }

    private static WorldCipher changed(UnaryOperator<String> change) throws Exception {
        return read("tide", JsonParser.parseString(change.apply(files().get("tide").toString())).getAsJsonObject());
    }

    @Test
    void eachSmallRuinHasOneAndAllOfThemCanBeKnownTogether() throws Exception {
        List<String> warnings = new ArrayList<>();
        Map<String, WorldCiphers.Read> read = new TreeMap<>();
        for (Map.Entry<String, JsonObject> file : files().entrySet()) {
            WorldCipher cipher = read(file.getKey(), file.getValue());
            read.put(cipher.id(), new WorldCiphers.Read(cipher, null));
        }
        WorldCiphers.publish(read, warnings::add);
        assertEquals(List.of(), warnings);
        Set<String> taught = new HashSet<>();
        for (String language : List.of("en_us", "pt_br", "xx_xx")) {
            CipherBook book = CipherBook.NONE;
            for (WorldCipher cipher : WorldCiphers.all()) {
                Cipher told = cipher.told(cipher.cipher(), language);
                assertEquals(Optional.empty(), book.clash(told, CipherLimits.DEFAULT), cipher.id());
                book = book.with(told);
                taught.addAll(cipher.taught());
            }
        }
        assertEquals(RUINS, taught);
        RUINS.forEach(ruin -> assertEquals(1, WorldCiphers.taughtBy(ruin).size(), ruin));
    }

    /** The sheet is read with the words of the game, and the Cipher is kept with those of the file. */
    @Test
    void theirWordsAreTheSameInTheGameAndInTheFile() throws Exception {
        for (String language : List.of("en_us", "pt_br")) {
            JsonObject words = JsonParser.parseString(Files.readString(RESOURCES.resolve("assets/mathmod/lang/" + language + ".json"))).getAsJsonObject();
            files().forEach((name, json) -> {
                assertEquals(json.getAsJsonObject("name").get(language), words.get("cipher.world.mathmod." + name));
                assertEquals(json.getAsJsonObject("author").get(language), words.get("cipher.world.mathmod." + name + ".author"));
            });
        }
    }

    @Test
    void aBadFileIsRefused() throws Exception {
        assertEquals("Maré", changed(json -> json).names().get("pt_br"));
        for (UnaryOperator<String> mistake : List.<UnaryOperator<String>>of(
                json -> json.replace("\"schema_version\":1", "\"schema_version\":2"),
                json -> json.replace("\"sold\"", "\"sells\""),
                json -> json.replace("\"en_us\"", "\"fr_fr\""),
                json -> json.replace("Tide", "A name that is far too long"),
                json -> json.replace("\"push\"", "\"explode\""),
                json -> json.replace("\"up\"", "\"heal\""),
                json -> json.replace("\"how_much\",\"type\"", "\"state\",\"type\""),
                json -> json.replace("#", "."),
                json -> json.replace("triangulation", "nowhere"),
                json -> json.replace("\"emeralds\":8", "\"emeralds\":0"),
                json -> json.replace("\"emeralds\":3", "\"emeralds\":65"))) {
            assertThrows(IllegalArgumentException.class, () -> changed(json -> {
                assertTrue(!mistake.apply(json).equals(json), "the mistake is made");
                return mistake.apply(json);
            }));
        }
    }

    @Test
    void theLastValidOneStaysInThePlaceOfABadOne() throws Exception {
        List<String> warnings = new ArrayList<>();
        WorldCipher tide = changed(json -> json);
        WorldCiphers.publish(Map.of("mathmod:tide", new WorldCiphers.Read(tide, null)), warnings::add);
        WorldCiphers.publish(Map.of("mathmod:tide", new WorldCiphers.Read(null, "a mistake"), "mathmod:other", new WorldCiphers.Read(null, "another")), warnings::add);
        assertEquals(List.of(tide), WorldCiphers.all());
        assertEquals(2, warnings.size());
        // Another one with the same drawing could not be known beside it.
        WorldCipher twin = WorldCipher.parse("pack:twin", JsonParser.parseString(files().get("tide").toString().replace("Tide", "Twin").replace("Maré", "Par")), RUINS);
        WorldCiphers.publish(Map.of("mathmod:tide", new WorldCiphers.Read(tide, null), "pack:twin", new WorldCiphers.Read(twin, null)), warnings::add);
        assertEquals(List.of(tide), WorldCiphers.all());
        assertEquals(3, warnings.size());
        WorldCiphers.publish(Map.of(), warnings::add);
        assertEquals(List.of(), WorldCiphers.all(), "a file that is gone takes its Cipher with it");
    }

    @Test
    void oneThatSpeaksOfItsPlaceIsNotSoldFolded() throws Exception {
        JsonObject count = files().get("census");
        assertTrue(read("census", count).folded().isEmpty() && read("tide", files().get("tide")).folded().isPresent());
        count.add("sold_folded", new JsonObject());
        assertTrue(assertThrows(IllegalArgumentException.class, () -> read("census", count)).getMessage().startsWith("sold_folded"));
    }

    @Test
    void aSheetKeepsItsCopyWhole() throws Exception {
        Cipher tide = changed(json -> json).cipher();
        SheetCipher sheet = SheetCipher.of(tide, false).orElseThrow();
        assertEquals(Optional.of(tide), sheet.cipher(), "with its gaps and whoever made it");
        assertEquals(Optional.empty(), new SheetCipher(sheet.text().replace("\"circle\"", "\"itself\""), false).cipher(), "a later version may read it");
    }

    @Test
    void whoeverLearnsACipherHasTheOnesInsideOfIt() throws Exception {
        Cipher inside = changed(json -> json).cipher();
        ChalkFunction first = ChalkFunction.FIRST;
        Cipher whole = new Cipher("whole", "Whole", "Ada", Optional.empty(), List.of(), new ChalkFunction(first.phrases(), first.frames(), 0.0D, 0.0D, Optional.empty(), CipherText.of(inside)));
        CipherBook book = CipherBook.NONE.with(whole);
        assertTrue(book.holds(whole) && book.holds(inside) && !book.knows(inside), "it can write them, and does not know them by themselves");
        Cipher forged = new Cipher(inside.id(), inside.name(), inside.author(), inside.drawn(), List.of(), first);
        assertTrue(!book.holds(forged), "another function under the same name is another one");
    }
}
