package com.mathmod.client.screen;

import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.errand.ErrandReport.State;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkBoardTest {
    @Test
    void aCountIsShortAndNeverTooMuch() {
        assertEquals("7", StockList.shortCount(7));
        assertEquals("999", StockList.shortCount(999));
        assertEquals("1k", StockList.shortCount(1_000));
        assertEquals("1.2k", StockList.shortCount(1_299));
        assertEquals("9.9k", StockList.shortCount(9_999));
        assertEquals("10k", StockList.shortCount(10_999));
        assertEquals("999k", StockList.shortCount(999_999));
        assertEquals("1M", StockList.shortCount(1_000_000));
        assertEquals("2.1G", StockList.shortCount(Integer.MAX_VALUE));
    }

    /** The first word of a reason and its color must agree. */
    @Test
    void everyStateHasItsWordsInBothLanguages() throws Exception {
        for (String locale : new String[]{"pt_br", "en_us"}) {
            String lang = Files.readString(Path.of("src/main/resources/assets/mathmod/lang/" + locale + ".json"));
            for (State state : State.values()) {
                String key = "\"errand.mathmod.state." + state.name().toLowerCase(Locale.ROOT) + "\": \"";
                assertTrue(lang.contains(key), locale + " " + state);
                String words = lang.substring(lang.indexOf(key) + key.length());
                Mood mood = state.mood();
                assertEquals(words.startsWith("Espera:") || words.startsWith("Waits:"), mood == Mood.WAITS && state != State.WAITS, locale + " " + state);
                assertTrue(!words.startsWith("Parada:") && !words.startsWith("Stopped:") || mood == Mood.STOPPED, locale + " " + state);
            }
        }
    }
}
