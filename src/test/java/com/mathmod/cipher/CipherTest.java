package com.mathmod.cipher;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Chord;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.CircleReading.Notice;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CipherTest {
    private static final CipherPixels HOOK = pixels("#######", "#......", "#......", "#..#...", "#......", ".......", ".......");
    private static final CipherPixels FORK = pixels("#.....#", ".#...#.", "..#.#..", "...#...", "...#...", "...#...", "...#...");

    static CipherPixels pixels(String... rows) {
        return CipherPixels.parse(List.of(rows)).getOrThrow();
    }

    private static Phrase phrase(Kind kind, ChalkColor color, Answer... answers) {
        return new Phrase(kind, Spot.CENTER, List.of(answers), null, color);
    }

    private static Answer.Symbol symbol(Sign sign, int dots) {
        return new Answer.Symbol(sign, dots);
    }

    private static ChalkFunction lift(int dots) {
        return new ChalkFunction(List.of(phrase(Kind.PUSH, ChalkColor.WHITE, symbol(Sign.CREATURES, 0), symbol(Sign.UP, 0), symbol(Sign.IMPULSE, dots))),
                List.of(), 6.0D, 0.0D, Optional.empty());
    }

    private static Cipher cipher(String id, String name, CipherPixels drawn, ChalkFunction function) {
        return new Cipher(id, name, "Ada", Optional.ofNullable(drawn), List.of(), function);
    }

    private static Cipher again(Cipher cipher) {
        return Cipher.CODEC.parse(JsonOps.INSTANCE, Cipher.CODEC.encodeStart(JsonOps.INSTANCE, cipher).getOrThrow()).getOrThrow();
    }

    @Test
    void theAnchorIsAlwaysThePixelInTheMiddle() {
        assertTrue(CipherPixels.EMPTY.has(0, 0) && CipherPixels.EMPTY.with(0, 0, false).has(0, 0));
        assertEquals(1, CipherPixels.EMPTY.count());
        assertEquals(HOOK.count() - 1, HOOK.blocks());
        assertEquals(HOOK, pixels(HOOK.rows().toArray(String[]::new)));
        assertEquals(HOOK.count(), HOOK.runs().stream().mapToInt(run -> run.length()).sum());
        assertTrue(CipherPixels.parse(List.of("#")).isError() && CipherPixels.parse(List.of("#######", "#######", "#######", "#######", "#######", "#######", "####x##")).isError());
    }

    @Test
    void theFirstWrongPixelIsFound() {
        assertEquals(Optional.empty(), HOOK.wrong(HOOK));
        assertEquals(Optional.of(new CipherPixels.Pixel(2, -2)), HOOK.with(2, -2, true).wrong(HOOK));
        assertEquals(Optional.of(new CipherPixels.Pixel(-3, -3)), HOOK.with(-3, -3, false).wrong(HOOK));
    }

    @Test
    void anEvenOutlineIsAFigureAndAnythingElseIsNot() {
        assertTrue(pixels("#######", "#.....#", "#.....#", "#..#..#", "#.....#", "#.....#", "#######").readsAsFigure(), "a square");
        assertTrue(pixels("...#...", "..#.#..", ".#...#.", "#..#..#", ".#...#.", "..#.#..", "...#...").readsAsFigure(), "a square on its corner");
        assertTrue(pixels("..###..", ".#...#.", "#.....#", "#..#..#", "#.....#", ".#...#.", "..###..").readsAsFigure(), "a circle");
        assertFalse(HOOK.readsAsFigure());
        assertFalse(FORK.readsAsFigure());
        assertFalse(CipherPixels.EMPTY.readsAsFigure());
        assertFalse(pixels("#######", "#.....#", "#.....#", "#..#..#", "#.....#", "#.....#", "####...").readsAsFigure(), "a square with a gap");
    }

    @Test
    void aCipherIsReadBackAsItWas() {
        List<ChalkFunction> functions = List.of(ChalkFunction.FIRST, lift(4),
                new ChalkFunction(List.of(phrase(Kind.PUSH, ChalkColor.WHITE, symbol(Sign.SELF, 0), symbol(Sign.STEP, 0), new Answer.Gathered(4, 0, 4))), List.of(new Frame(6, 1)), 0.0D, 0.0D, Optional.of(new Notice(3))),
                new ChalkFunction(List.of(phrase(Kind.CARRY, ChalkColor.WHITE, symbol(Sign.SELF, 0), symbol(Sign.GAZE, 4))), List.of(), 0.0D, 0.0D, Optional.empty()));
        for (ChalkFunction function : functions) {
            assertTrue(function.fits(), () -> "chalk says it: " + function);
            // All that the window offers from here, a measure in a measure and more than one phrase among them.
            function.slots().stream().flatMap(slot -> function.choices(slot, List.of("Casa")).stream()).map(ChalkFunction.Choice::then)
                    .forEach(next -> assertEquals(next, again(cipher("c", "Outra", null, next)).function()));
            Cipher drawn = cipher("a", "Erguer", HOOK, function);
            assertEquals(drawn, again(drawn));
            Cipher built = cipher("b", "Erguer", null, function);
            assertEquals(built, again(built));
            assertEquals(ChalkFunction.of(function.drawing()), ChalkFunction.dyed(built.reading(false)).map(ChalkFunction::plain));
        }
    }

    @Test
    void everyQuestionIsSavedByItself() {
        JsonObject saved = Cipher.CODEC.encodeStart(JsonOps.INSTANCE, cipher("a", "Erguer", HOOK, lift(4))).getOrThrow().getAsJsonObject();
        assertEquals(JsonParser.parseString("""
                {"version": 1, "id": "a", "name": "Erguer", "author": "Ada",
                 "look": {"type": "drawn", "pixels": ["#######", "#......", "#......", "#..#...", "#......", ".......", "......."]},
                 "function": {"type": "circle", "until": 6.0, "phrases": [{"does": "push", "answers": {
                   "who": {"type": "symbol", "symbol": "creatures"}, "where": {"type": "symbol", "symbol": "up"},
                   "how_much": {"type": "symbol", "symbol": "impulse", "dots": 4}}}]}}"""), saved);
    }

    @Test
    void whatALaterVersionWroteIsKeptAsItIs() {
        String good = Cipher.CODEC.encodeStart(JsonOps.INSTANCE, cipher("a", "Erguer", HOOK, lift(4))).getOrThrow().toString();
        for (String later : List.of(
                good.replace("\"type\":\"circle\"", "\"type\":\"itself\""),
                good.replace("{\"symbol\":\"up\",\"type\":\"symbol\"}", "{\"type\":\"itself\",\"half\":true}"),
                good.replace("\"version\":1", "\"version\":2"),
                good.replace("\"type\":\"drawn\"", "\"type\":\"carved\""),
                good.replace("\"look\"", "\"gaps\":[{\"name\":\"n\",\"type\":{\"kind\":\"function\",\"parameter_type\":{\"kind\":\"value\",\"rune_type\":\"number\"},\"result_type\":{\"kind\":\"value\",\"rune_type\":\"number\"}}}],\"look\""))) {
            assertFalse(later.equals(good), later);
            JsonElement both = JsonParser.parseString("[" + later + "," + good + "]");
            CipherBook book = CipherBook.CODEC.parse(JsonOps.INSTANCE, both).getOrThrow();
            assertEquals(1, book.ciphers().size(), later);
            assertEquals(1, book.unread());
            CipherBook next = book.with(cipher("b", "Outra", FORK, lift(2)));
            assertEquals(JsonParser.parseString(later), CipherBook.CODEC.encodeStart(JsonOps.INSTANCE, next).getOrThrow().getAsJsonArray().get(0));
        }
    }

    @Test
    void aFunctionThatChalkCannotSayIsNotRead() {
        JsonObject saved = Cipher.CODEC.encodeStart(JsonOps.INSTANCE, cipher("a", "Erguer", HOOK, lift(4))).getOrThrow().getAsJsonObject();
        String text = saved.toString();
        assertTrue(Cipher.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(text.replace("\"who\":", "\"state\":"))).isError());
        assertTrue(Cipher.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(text.replace("\"dots\":4", "\"dots\":400"))).isError());
        assertTrue(Cipher.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(text.replace("\"until\":6.0", "\"until\":4000.0"))).isError());
        assertTrue(Cipher.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(text.replace("Erguer", "A name with far more than eighteen letters"))).isError());
    }

    @Test
    void colorsStayAndTheHandAddsItsOwnMark() {
        ChalkFunction yellow = new ChalkFunction(List.of(phrase(Kind.PUSH, ChalkColor.ENERGY, symbol(Sign.CREATURES, 0), symbol(Sign.UP, 0), symbol(Sign.IMPULSE, 4))),
                List.of(), 6.0D, 0.0D, Optional.empty());
        Cipher cipher = again(cipher("a", "Erguer", HOOK, yellow));
        assertEquals(ChalkColor.ENERGY, cipher.reading(false).phrases().getFirst().color());
        assertTrue(cipher.dyed() && !cipher("a", "Erguer", HOOK, lift(4)).dyed());
        assertFalse(cipher.reading(false).phrases().getFirst().byHand());
        assertTrue(cipher.reading(true).phrases().getFirst().byHand());
        assertEquals(6.0D, cipher.reading(true).until());
        assertEquals(Question.HOW_MUCH, cipher.function().phrases().getFirst().kind().questions().get(2));
    }

    @Test
    void aBuiltOneIsKnownByItsProportions() {
        Cipher built = cipher("a", "Erguer", null, lift(4));
        assertTrue(built.isLike(lift(4)));
        assertTrue(built.isLike(new ChalkFunction(lift(4).phrases(), List.of(), 3.0D, 0.0D, Optional.empty())));
        assertFalse(built.isLike(lift(5)));
        assertFalse(built.isLike(new ChalkFunction(lift(4).phrases(), List.of(), 6.0D, 3.0D, Optional.empty())));
        assertFalse(built.isLike(new ChalkFunction(lift(4).phrases(), List.of(), 0.0D, 0.0D, Optional.empty())));
    }

    @Test
    void aBookRefusesWhatCouldBeMistaken() {
        CipherLimits limits = CipherLimits.DEFAULT;
        CipherBook book = CipherBook.NONE.with(cipher("a", "Erguer", HOOK, lift(4)));
        assertEquals(CipherBook.Refusal.NO_NAME, book.problem("", "", Optional.of(FORK), limits).orElseThrow().refusal());
        assertEquals(new CipherBook.Problem(CipherBook.Refusal.TAKEN, "Erguer"), book.problem("", "ERGUER", Optional.of(FORK), limits).orElseThrow());
        assertEquals(CipherBook.Refusal.TOO_FEW, book.problem("", "Outra", Optional.of(pixels("######.", ".......", ".......", "...#...", ".......", ".......", ".......")), limits).orElseThrow().refusal());
        assertEquals(new CipherBook.Problem(CipherBook.Refusal.TOO_ALIKE, "Erguer"), book.problem("", "Outra", Optional.of(HOOK.with(3, 3, true).with(2, 3, true).with(1, 3, true)), limits).orElseThrow());
        assertTrue(book.problem("", "Outra", Optional.of(HOOK.with(3, 3, true).with(2, 3, true).with(1, 3, true).with(0, 3, true)), limits).isEmpty(), "four pixels apart are enough");
        assertEquals(CipherBook.Refusal.FIGURE, book.problem("", "Outra", Optional.of(pixels("#######", "#.....#", "#.....#", "#..#..#", "#.....#", "#.....#", "#######")), limits).orElseThrow().refusal());
        assertTrue(book.problem("", "Outra", Optional.of(FORK), limits).isEmpty());
        assertTrue(book.problem("a", "Erguer", Optional.of(HOOK.with(3, 3, true)), limits).isEmpty(), "it may look almost as it did itself");
        assertEquals(CipherBook.Refusal.FULL, book.problem("", "Outra", Optional.of(FORK), new CipherLimits(8, 4, 1, 1, 1, 3, 1)).orElseThrow().refusal());
    }

    @Test
    void aFloorMeansTheNearestOne() {
        CipherBook book = CipherBook.NONE.with(cipher("a", "Erguer", HOOK, lift(4))).with(cipher("b", "Outra", FORK, lift(2)));
        assertEquals("a", book.meant(HOOK, 4).orElseThrow().cipher().id());
        assertEquals("a", book.meant(HOOK.with(3, 3, true), 4).orElseThrow().cipher().id());
        assertEquals("b", book.meant(FORK.with(0, 3, false), 4).orElseThrow().cipher().id());
        assertTrue(book.meant(CipherPixels.EMPTY, 4).isEmpty());
        assertTrue(book.knows(cipher("a", "x", FORK, lift(4))) && book.knows(cipher("z", "x", HOOK, lift(4))) && !book.knows(cipher("z", "x", HOOK, lift(5))));
        assertEquals(List.of("b"), book.without("a").ciphers().stream().map(Cipher::id).toList());
        assertEquals(List.of("Novo", "Outra"), book.with(cipher("a", "Novo", HOOK, lift(4))).ciphers().stream().map(Cipher::name).toList());
    }

    /** A large symbol that is drawn turned is the same one, and what it does goes the turned way. */
    @Test
    void aTurnedSymbolTurnsTheWayOfItsMagic() {
        ChalkFunction east = new ChalkFunction(List.of(new Phrase(Phrase.Kind.PUSH, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0),
                new Phrase.Answer.Along(Chord.toward(Math.PI / 2.0D)), new Phrase.Answer.Symbol(Sign.BEARING, 8)), null)), List.of(), 5.0D, 0.0D, Optional.empty());
        assertTrue(east.fits(), "" + east.drawing());
        CipherBook book = CipherBook.NONE.with(cipher("a", "Vento", HOOK, east));
        for (int turn = 0; turn < 4; turn++) {
            CipherPixels floor = HOOK.turned(turn);
            assertEquals(floor, HOOK.turned(turn - 4));
            CipherBook.Meant meant = book.meant(floor, 4).orElseThrow();
            assertEquals(turn, meant.turn());
            WrittenCipher written = new WrittenCipher(KeptCipher.of(meant.cipher()), true, true, turn);
            assertEquals(floor, written.floor().orElseThrow());
            Phrase says = written.reading(true).phrases().getFirst();
            double way = says.chord().flatMap(Chord::direction).orElseThrow();
            assertEquals(0.0D, Math.IEEEremainder(way - Math.PI / 2.0D * (turn + 1), Math.PI * 2.0D), 0.05D, "turn " + turn);
            assertEquals(new Phrase.Answer.Symbol(Sign.BEARING, turn == 0 ? 8 : 2 * turn), says.answer(Phrase.Question.HOW_MUCH));
        }
        CipherPixels even = pixels("...#...", "...#...", "...#...", "#######", "...#...", "...#...", "...#...");
        assertEquals(0, CipherBook.NONE.with(cipher("b", "Cruz", even, east)).meant(even, 4).orElseThrow().turn(), "one that a turn does not change looks to the north");
    }

    @Test
    void theLimitsComeFromAFileThatIsReadStrictly() throws Exception {
        assertEquals(CipherLimits.DEFAULT, CipherLimits.parse(JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/mathmod/mathmod/ciphers.json")))));
        assertEquals(12, CipherLimits.parse(JsonParser.parseString("{\"schema_version\": 1, \"fewest_pixels\": 12}")).fewestPixels());
        for (String bad : List.of("[]", "{}", "{\"schema_version\": 2}", "{\"schema_version\": 1, \"fewest\": 3}", "{\"schema_version\": 1, \"chalk_small\": 0}",
                "{\"schema_version\": 1, \"chalk_per_pixel\": 1.5}", "{\"schema_version\": 1, \"most_known\": 100000}", "{\"schema_version\": 1, \"least_difference\": 0}")) {
            assertThrows(IllegalArgumentException.class, () -> CipherLimits.parse(JsonParser.parseString(bad)), bad);
        }
    }
}
