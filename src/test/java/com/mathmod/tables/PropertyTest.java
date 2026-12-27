package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.cipher.Cipher;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The files of properties: what they mean, how far a pack may go, and what it hears when it goes too far. */
class PropertyTest {
    private static final String FALL = """
            {"schema_version": 1, "way": "effect", "effect": "slow_falling", "name": "Pluma", "icon": "feather", "most": 60, "most_level": 3,
             "price": {"quantity": "space", "per_point": 10}}""";

    @AfterEach
    void shipped() {
        PropertyTable.reset();
    }

    private static Property read(String text) {
        return Property.parse("pack:fall", JsonParser.parseString(text));
    }

    private static void refused(String words, String text) {
        String message = assertThrows(IllegalArgumentException.class, () -> read(text)).getMessage();
        assertTrue(message.contains(words), message);
    }

    @Test
    void theModListsEveryFileThatItShips() throws IOException {
        try (var files = Files.list(Path.of("src/main/resources/data/mathmod", Property.FOLDER))) {
            assertEquals(PropertyTable.SHIPPED.stream().sorted().toList(), files.map(file -> file.getFileName().toString().replace(".json", "")).sorted().toList());
        }
        assertEquals(List.of("mathmod:breath", "mathmod:fire", "mathmod:growth", "mathmod:wound"), PropertyTable.given().stream().map(Property::id).toList());
        assertTrue(PropertyTable.find("mathmod:wound").orElseThrow().harms() && PropertyTable.find("mathmod:fire").orElseThrow().harms());
        assertFalse(PropertyTable.find("mathmod:crop").orElseThrow().writes(), "a network pays nothing for what it changes");
    }

    @Test
    void aFileNeedsOnlyWhatItsWayAsksFor() {
        Property fall = read(FALL);
        assertEquals("minecraft:slow_falling", fall.of());
        assertEquals("minecraft:feather", fall.icon());
        assertEquals("Pluma", fall.name());
        assertTrue(fall.lasts() && fall.hasLevel() && fall.writes() && !fall.harms());
        assertEquals("property.pack.fall", read(FALL.replace("\"name\": \"Pluma\", ", "")).name());
        assertNull(read(FALL.replace("\"most\"", "\"enabled\": false, \"most\"")));
        Property reach = read("{\"schema_version\": 1, \"way\": \"attribute\", \"attribute\": \"generic.armor\", \"icon\": \"shield\", \"most\": 20}");
        assertFalse(reach.writes());
        Property lamp = read("{\"schema_version\": 1, \"way\": \"block_state\", \"blocks\": \"#minecraft:candles\", \"state\": \"lit\", \"icon\": \"candle\", \"writes\": true}");
        assertTrue(lamp.ofBlocks() && lamp.writes());
    }

    @Test
    void aMistakeSaysWhereItIs() {
        refused("way must be one of effect, wound", FALL.replace("\"effect\", \"effect\"", "\"magic\", \"effect\""));
        refused("needs the field price", FALL.replaceAll(",\\s+\"price.*}}", "}"));
        refused("needs the field icon", FALL.replace("\"icon\": \"feather\", ", ""));
        refused("must be one of the 8 quantities", FALL.replace("space", "money"));
        refused("most must be between 1 and 600", FALL.replace("60", "601"));
        refused("most must be between 1 and 120", FALL.replace("60", "121").replace("\"most\"", "\"harms\": true, \"most\""));
        refused("most_level must be between 1 and 5", FALL.replace("\"most_level\": 3", "\"most_level\": 6"));
        refused("price.per_point must be between 0.01", FALL.replace("10}", "0}"));
        refused("the way effect has no field blocks", FALL.replace("\"most\"", "\"blocks\": \"stone\", \"most\""));
        refused("unknown field speed", FALL.replace("\"most\"", "\"speed\": 1, \"most\""));
        refused("effect must be an id", FALL.replace("slow_falling", "Slow Falling"));
        refused("can only write a switch", "{\"schema_version\": 1, \"way\": \"block_state\", \"blocks\": \"wheat\", \"state\": \"age\", \"icon\": \"wheat\", \"writes\": true}");
        assertThrows(IllegalArgumentException.class, () -> Property.parse("pack:" + "a".repeat(Property.LONGEST_ID), JsonParser.parseString(FALL)));
    }

    @Test
    void nothingIsFreeAndMoreCostsMore() {
        for (Property property : List.of(read(FALL), PropertyTable.find("mathmod:wound").orElseThrow(), PropertyTable.find("mathmod:growth").orElseThrow())) {
            double before = 0.0D;
            for (int dots = 1; dots <= Property.DOTS; dots++) {
                double points = property.points(property.level(dots), property.seconds(dots));
                assertTrue(points >= Math.max(1.0D, before), property.id() + " at " + dots);
                before = points;
            }
            assertEquals(property.points(property.level(8), property.seconds(8)), property.points(1.0E9D, 1.0E9D), "past the most there is nothing to pay for");
        }
        assertEquals(6.0D * 3.0D, read(FALL).points(3.0D, 60.0D));
        assertEquals(List.of(1.0D, 1.0D, 1.0D, 2.0D, 2.0D, 2.0D, 3.0D, 3.0D), java.util.stream.IntStream.rangeClosed(1, 8).mapToObj(read(FALL)::level).toList());
        assertEquals(120.0D, read(FALL.replace("60", "600")).harmful().most(), "what harms never lasts longer");
    }

    private static ChalkFunction gives(Sign who, Answer level, Answer time) {
        return new ChalkFunction(List.of(new Phrase(Kind.KEEP, Spot.CENTER, List.of(new Answer.Symbol(who, 0), new Answer.Symbol(Sign.PROPERTY, 0, "pack:fall"), level, time), null)),
                List.of(), 0.0D, 0.0D, Optional.empty());
    }

    /** One file more is one state more, without any code. */
    @Test
    void aNewFileIsAStateOfTheCircle() {
        ChalkFunction function = gives(Sign.CREATURES, new Answer.Usual(), new Answer.Usual());
        assertEquals(CircleReading.Problem.UNKNOWN_PROPERTY, CircleReading.of(function.drawing()).trouble().problem());
        PropertyTable.publish(List.of(read(FALL)));
        assertTrue(function.fits());
        assertTrue(gives(Sign.SELF, new Answer.Symbol(Sign.AMOUNT, 8), new Answer.Symbol(Sign.TIME, 2)).fits());
        PropertyTable.publish(List.of(read(FALL).harmful()));
        assertEquals(CircleReading.Problem.WRONG_TARGET, CircleReading.of(gives(Sign.SELF, new Answer.Usual(), new Answer.Usual()).drawing()).trouble().problem());
        PropertyTable.publish(List.of(read(FALL.replace("\"most_level\": 3, ", "").replace("\"most_level\": 3,", ""))));
        assertEquals(CircleReading.Problem.NOT_ASKED, CircleReading.of(gives(Sign.SELF, new Answer.Symbol(Sign.AMOUNT, 8), new Answer.Usual()).drawing()).trouble().problem());
    }

    /** Whoever keeps a Cipher does not lose it when a pack goes away or changes. */
    @Test
    void aSavedCipherOutlivesItsFile() {
        PropertyTable.publish(List.of(read(FALL)));
        ChalkFunction function = gives(Sign.CREATURES, new Answer.Symbol(Sign.AMOUNT, 8), new Answer.Usual());
        List<com.mathmod.cipher.Gap> gaps = new ArrayList<>(com.mathmod.cipher.Gap.of(function));
        assertTrue(gaps.stream().anyMatch(gap -> gap.question() == Question.LEVEL));
        Cipher cipher = new Cipher("falls", "Pluma", "Ada", Optional.empty(), gaps.subList(0, 1), function);
        var saved = Cipher.CODEC.encodeStart(JsonOps.INSTANCE, cipher).getOrThrow();
        for (List<Property> now : List.of(List.<Property>of(), List.of(read(FALL.replace("\"most_level\": 3,", ""))), List.of(read(FALL).harmful()))) {
            PropertyTable.publish(now);
            assertEquals(cipher, Cipher.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
        }
        PropertyTable.publish(List.of());
        assertFalse(cipher.actsOnEach(), "it says nothing until the file is back");
    }
}
