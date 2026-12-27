package com.mathmod.cipher;

import com.google.gson.JsonParser;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.ChalkFunction.Ask;
import com.mathmod.drawing.ChalkFunction.Choice;
import com.mathmod.drawing.ChalkFunction.Slot;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.CircleReading.Notice;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.place.PlaceTypes;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ciphers in other circles, and questions that they leave open. */
class CipherInsideTest {
    private static final CipherPixels HOOK = CipherPixels.parse(List.of("#######", "#......", "#......", "#..#...", "#......", ".......", ".......")).getOrThrow();
    private static final Cipher COUNT = cipher("count", new ChalkFunction(List.of(new Phrase(Kind.MEASURE, Spot.CENTER,
            List.of(symbol(Sign.CREATURES, 0), symbol(Sign.COUNT, 0), new Answer.Usual(), new Answer.Usual(), new Answer.Usual()), Sign.SIGNAL)), List.of(), 6.0D, 0.0D, Optional.empty()));
    private static final Cipher LIFT = cipher("lift", push(symbol(Sign.UP, 0), symbol(Sign.IMPULSE, 4), 0.0D));

    private static Answer.Symbol symbol(Sign sign, int dots) {
        return new Answer.Symbol(sign, dots);
    }

    private static ChalkFunction push(Answer where, Answer much, double until) {
        return new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER, List.of(symbol(Sign.CREATURES, 0), where, much), null)), List.of(), until, 0.0D, Optional.empty());
    }

    private static Cipher cipher(String id, ChalkFunction function, Gap... gaps) {
        return new Cipher(id, id, "Ada", Optional.of(HOOK), List.of(gaps), function);
    }

    private static ChalkFunction calling(ChalkFunction function, Cipher cipher) {
        return new ChalkFunction(function.phrases(), function.frames(), function.until(), function.from(), function.notice(), CipherText.of(cipher));
    }

    private static Cipher again(Cipher cipher) {
        return Cipher.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Cipher.CODEC.encodeStart(JsonOps.INSTANCE, cipher).getOrThrow().toString())).getOrThrow();
    }

    private static List<String> offered(ChalkFunction function, Slot slot, Cipher... known) {
        return function.choices(slot, List.of(), List.of(known)).stream().filter(choice -> choice.sign() == Sign.CIPHER).map(Choice::matter).toList();
    }

    @Test
    void oneThatCountsSaysHowMuch() {
        ChalkFunction bare = push(symbol(Sign.UP, 0), new Answer.Usual(), 0.0D);
        Slot much = bare.slots().stream().filter(slot -> slot.question() == Question.HOW_MUCH).findFirst().orElseThrow();
        assertEquals(List.of(CipherText.of(COUNT)), offered(bare, much, LIFT, COUNT), "only one that counts goes there");
        ChalkFunction function = bare.choices(much, List.of(), List.of(COUNT)).stream().filter(choice -> choice.sign() == Sign.CIPHER).findFirst().orElseThrow().then();
        assertTrue(function.fits());
        assertEquals(CipherText.of(COUNT), function.phrases().getFirst().cipher(Question.HOW_MUCH));
        assertEquals(8, function.phrases().getFirst().dots(Question.HOW_MUCH, 4), "until it counts, it is the most");
        assertEquals(0.0D, CircleReading.of(function.drawing()).until(), "its own circle stays its own");
        Cipher outer = cipher("outer", function);
        assertEquals(outer, again(outer));
        assertEquals(CipherText.of(outer), CipherText.of(again(outer)), "the same one has the same text");
        Slot where = bare.slots().stream().filter(slot -> slot.question() == Question.WHERE).findFirst().orElseThrow();
        assertTrue(offered(bare, where, LIFT, COUNT).isEmpty(), "a number is no direction");
    }

    @Test
    void aStateAsksForItsLevelAndTime() {
        ChalkFunction state = new ChalkFunction(List.of(new Phrase(Kind.KEEP, Spot.CENTER, List.of(symbol(Sign.SELF, 0), symbol(Sign.SWIFTNESS, 0),
                new Answer.Symbol(Sign.CIPHER, 0, CipherText.of(COUNT)), new Answer.Symbol(Sign.CIPHER, 0, CipherText.of(COUNT))), null)), List.of(), 0.0D, 0.0D, Optional.empty());
        assertTrue(state.fits());
        assertEquals(state, again(cipher("state", state)).function());
    }

    @Test
    void oneThatActsStandsInTheMiddle() {
        ChalkFunction ring = push(symbol(Sign.AHEAD, 0), symbol(Sign.IMPULSE, 2), 5.0D);
        Slot call = ring.slots().stream().filter(slot -> slot.ask() == Ask.CALL).findFirst().orElseThrow();
        assertEquals(List.of(CipherText.of(LIFT)), offered(ring, call, LIFT, COUNT));
        ChalkFunction both = calling(ring, LIFT);
        assertTrue(both.fits());
        CircleReading reading = CircleReading.of(both.drawing());
        assertEquals(2, reading.phrases().size());
        assertEquals(5.0D, reading.until(), "the circle outside counts for both");
        assertEquals(Optional.of(both), ChalkFunction.of(both.drawing()));
        assertEquals(both, again(cipher("both", both)).function());
        assertEquals(2, cipher("both", both).reading(false).phrases().size());

        ChalkFunction wide = calling(push(symbol(Sign.UP, 0), symbol(Sign.IMPULSE, 2), 0.0D), cipher("near", ring));
        assertEquals(5.0D, CircleReading.of(wide.drawing()).until(), "without one, that of the Cipher does");
        assertEquals(0.0D, ChalkFunction.of(wide.drawing()).orElseThrow().until(), "and the drawing still has none");

        assertFalse(calling(ring, COUNT).fits(), "a count does nothing");
        assertFalse(calling(ring, cipher("tells", new ChalkFunction(LIFT.function().phrases(), List.of(), 0.0D, 0.0D, Optional.of(new Notice(0))))).fits(), "nor may it tell others");
        assertFalse(new ChalkFunction(ring.phrases(), List.of(), 5.0D, 0.0D, Optional.of(new Notice(0)), CipherText.of(LIFT)).fits(), "the note stands in the same place");
    }

    @Test
    void aStepInsideWalksOnTheFigureOutside() {
        ChalkFunction steps = new ChalkFunction(push(symbol(Sign.STEP, 0), symbol(Sign.IMPULSE, 4), 0.0D).phrases(), List.of(new Frame(6, 1)), 0.0D, 0.0D, Optional.empty());
        CircleReading own = CircleReading.of(calling(LIFT.function(), cipher("steps", steps)).drawing());
        assertEquals(List.of(new Frame(6, 1)), own.frames());
        ChalkFunction outside = new ChalkFunction(LIFT.function().phrases(), List.of(new Frame(5, 2)), 0.0D, 0.0D, Optional.empty(), CipherText.of(cipher("steps", steps)));
        assertEquals(List.of(new Frame(5, 2)), CircleReading.of(outside.drawing()).frames());
    }

    @Test
    void threeFloorsAreTheMost() {
        Cipher two = cipher("two", calling(LIFT.function(), LIFT));
        Cipher three = cipher("three", calling(LIFT.function(), two));
        assertEquals(CipherLimits.MOST_FLOORS, CipherText.floors(three.function()));
        assertTrue(three.function().fits());
        assertEquals(3, three.reading(false).phrases().size());
        assertEquals(three, again(three));
        assertFalse(calling(LIFT.function(), three).fits());
        // A count at the bottom is a floor too.
        Cipher counted = cipher("counted", push(symbol(Sign.UP, 0), new Answer.Symbol(Sign.CIPHER, 0, CipherText.of(COUNT)), 0.0D));
        Cipher over = cipher("over", calling(LIFT.function(), counted));
        assertTrue(over.function().fits());
        assertFalse(calling(LIFT.function(), over).fits());
    }

    @Test
    void whatIsNoCopyIsNotRead() {
        for (String text : List.of("", "x", "{}", "[[[[", CipherText.of(LIFT) + " ", CipherText.of(LIFT).replace("\"dots\":4", "\"dots\":40"), "a".repeat(CipherText.MOST_LETTERS + 1))) {
            assertTrue(CipherText.read(text).isEmpty(), text);
            assertFalse(new ChalkFunction(LIFT.function().phrases(), List.of(), 0.0D, 0.0D, Optional.empty(), text).fits() && !text.isEmpty());
        }
        assertEquals(Optional.of(LIFT), CipherText.read(CipherText.of(LIFT)));
    }

    @Test
    void aGapTakesOnlyItsType() {
        List<Gap> asks = Gap.of(LIFT.function());
        Gap way = asks.stream().filter(gap -> gap.question() == Question.WHERE).findFirst().orElseThrow();
        Gap much = asks.stream().filter(gap -> gap.question() == Question.HOW_MUCH).findFirst().orElseThrow();
        assertEquals(PlaceTypes.DIRECTION, way.type());
        assertEquals(PlaceTypes.NUMBER, much.type());
        Cipher open = cipher("open", LIFT.function(), way, much);
        assertEquals(open, again(open));
        assertEquals(List.of(symbol(Sign.UP, 0), symbol(Sign.IMPULSE, 4)), open.fills());
        assertEquals(8, much.choices(open.function(), List.of()).size());
        Answer.Symbol home = new Answer.Symbol(Sign.TOWARD, 0, "casa");
        assertTrue(way.choices(open.function(), List.of("casa")).contains(home), "a point is a way too");

        Cipher filled = open.filled(List.of(home, symbol(Sign.IMPULSE, 7)));
        assertEquals(List.of(home, symbol(Sign.IMPULSE, 7)), filled.fills());
        assertEquals(7, filled.reading(false).phrases().getFirst().dots(Question.HOW_MUCH, 4));
        assertEquals(open.fills(), open.filled(List.of(symbol(Sign.IMPULSE, 7), symbol(Sign.UP, 0))).fills(), "nothing of another type goes in");

        Cipher toHome = cipher("home", push(home, symbol(Sign.IMPULSE, 4), 0.0D));
        Gap point = Gap.of(toHome.function()).stream().filter(gap -> gap.question() == Question.WHERE).findFirst().orElseThrow();
        assertEquals(PlaceTypes.POINT, point.type());
        assertFalse(point.takes(toHome.function(), symbol(Sign.UP, 0)), "a direction is no point");
        assertTrue(point.takes(toHome.function(), new Answer.Symbol(Sign.TOWARD, 0, "mina")));
    }

    @Test
    void anOpenCornerIsAGapWithTheUsualNumber() {
        ChalkFunction bare = push(symbol(Sign.UP, 0), new Answer.Usual(), 0.0D);
        Gap much = Gap.of(bare).stream().filter(gap -> gap.question() == Question.HOW_MUCH).findFirst().orElseThrow();
        assertEquals(symbol(Sign.IMPULSE, 4), much.answer(bare));
        assertEquals(2, cipher("bare", bare, much).filled(List.of(symbol(Sign.IMPULSE, 2))).reading(false).phrases().getFirst().dots(Question.HOW_MUCH, 4));
        assertTrue(Gap.of(push(symbol(Sign.UP, 0), new Answer.Symbol(Sign.CIPHER, 0, CipherText.of(COUNT)), 0.0D)).stream().noneMatch(gap -> gap.question() == Question.HOW_MUCH), "what counts by itself asks nobody");
    }

    @Test
    void aFilledOneKeepsItsColours() {
        ChalkFunction yellow = new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER, List.of(symbol(Sign.CREATURES, 0), symbol(Sign.UP, 0), symbol(Sign.IMPULSE, 4)), null, ChalkColor.ENERGY)), List.of(), 0.0D, 0.0D, Optional.empty());
        Gap much = Gap.of(yellow).stream().filter(Gap::isNumber).findFirst().orElseThrow();
        assertEquals(ChalkColor.ENERGY, cipher("yellow", yellow, much).filled(List.of(symbol(Sign.IMPULSE, 6))).reading(false).phrases().getFirst().color());
    }

    @Test
    void aGapThatItsCircleDoesNotAskIsNotRead() {
        Gap time = new Gap(0, false, Question.HOW_LONG, PlaceTypes.NUMBER);
        assertTrue(Cipher.CODEC.parse(JsonOps.INSTANCE, Cipher.CODEC.encodeStart(JsonOps.INSTANCE, cipher("bad", LIFT.function(), time)).result().orElse(JsonParser.parseString("{}"))).isError());
        assertTrue(CipherText.read(CipherText.of(cipher("open", LIFT.function(), Gap.of(LIFT.function()).getFirst()))).orElseThrow().gaps().isEmpty(), "inside of another one nobody could fill it in");
    }

    @Test
    void everyGapHasItsNameInBothLanguages() throws java.io.IOException {
        for (String language : List.of("pt_br", "en_us")) {
            String texts = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/assets/mathmod/lang/" + language + ".json"));
            for (Question question : List.of(Question.WHERE, Question.HOW_FAR, Question.HOW_MUCH, Question.LEVEL, Question.HOW_LONG, Question.HOW_MANY, Question.TIMES)) {
                assertTrue(texts.contains("\"screen.mathmod.chalk_function.gap." + question.name().toLowerCase(java.util.Locale.ROOT) + "\""), language + " " + question);
            }
        }
    }

    @Test
    void theLimitsOfGapsAreRead() {
        assertEquals(3, CipherLimits.DEFAULT.mostGaps());
        assertEquals(1, CipherLimits.parse(JsonParser.parseString("{\"schema_version\":1,\"most_gaps\":1}")).mostGaps());
        for (String bad : List.of("{\"schema_version\":1,\"most_gaps\":5}", "{\"schema_version\":1,\"chalk_fill\":0}")) {
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> CipherLimits.parse(JsonParser.parseString(bad)));
        }
    }
}
