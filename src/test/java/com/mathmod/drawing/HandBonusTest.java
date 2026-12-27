package com.mathmod.drawing;

import com.google.gson.JsonParser;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.program.CircleProgram;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandBonusTest {
    private static final double SAME = 1.0E-9D;

    @AfterEach
    void usual() {
        HandBonus.publish(HandBonus.DEFAULT);
    }

    @Test
    void thePushIsStrongerButNeverPastTheLastDot() {
        assertEquals(1, HandBonus.current().dots());
        for (int dots = 0; dots <= 8; dots++) {
            Phrase push = phrase(Kind.PUSH, true, symbol(Sign.SELF, 0), symbol(Sign.UP, 0), symbol(Sign.IMPULSE, dots));
            int usual = dots == 0 ? 4 : dots;
            assertEquals(Math.min(8, usual + 1), push.dots(Question.HOW_MUCH, 4));
            assertEquals(usual, push.plain().dots(Question.HOW_MUCH, 4), "without the hand");
        }
        assertEquals(5, phrase(Kind.PUSH, true, symbol(Sign.SELF, 0), symbol(Sign.UP, 0), new Answer.Usual()).dots(Question.HOW_MUCH, 4), "an empty corner is the usual amount");
    }

    @Test
    void aStateLastsLongerAndIsAsStrongAsBefore() {
        Phrase state = phrase(Kind.KEEP, true, symbol(Sign.SELF, 0), symbol(Sign.SWIFTNESS, 0), symbol(Sign.AMOUNT, 4), symbol(Sign.TIME, 4));
        assertEquals(CircleProgram.seconds(state.plain()) * 5.0D / 4.0D, CircleProgram.seconds(state), SAME);
        assertEquals(1, CircleProgram.level(state), "one dot more would be the second level");
    }

    @Test
    void whatHasNoStrengthAndNoTimeGainsNothing() {
        assertFalse(HandBonus.gains(phrase(Kind.KEEP, true, symbol(Sign.SELF, 0), symbol(Sign.HEAL, 0), symbol(Sign.AMOUNT, 4), new Answer.Usual())));
        assertFalse(HandBonus.gains(phrase(Kind.CARRY, true, symbol(Sign.SELF, 0), symbol(Sign.GAZE, 4))));
        assertFalse(HandBonus.gains(phrase(Kind.PUSH, false, symbol(Sign.SELF, 0), symbol(Sign.UP, 0), symbol(Sign.IMPULSE, 4))));
    }

    @Test
    void theHandIsNotPartOfTheProofThatIsPaidFor() {
        Phrase push = phrase(Kind.PUSH, true, symbol(Sign.SELF, 0), symbol(Sign.UP, 0), symbol(Sign.IMPULSE, 4));
        CircleReading hand = new CircleReading(List.of(push), List.of(), 0.0D, 0.0D, null);
        CircleReading exact = new CircleReading(List.of(push.plain()), List.of(), 0.0D, 0.0D, null);
        assertEquals(exact, hand.plain());
        assertNotEquals(CircleProgram.of(exact), CircleProgram.of(hand));
        assertEquals(CircleProgram.of(exact), CircleProgram.of(hand.plain()));
    }

    @Test
    void theFileOfTheModIsTheDefaultAndABadOneIsRefused() throws IOException {
        assertEquals(HandBonus.DEFAULT, HandBonus.parse(JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/mathmod/mathmod/hand_drawing.json")))));
        assertEquals(3, HandBonus.parse(JsonParser.parseString("{\"schema_version\": 1, \"bonus_dots\": 3}")).dots());
        for (String bad : List.of("[]", "{}", "{\"schema_version\": 2}", "{\"schema_version\": 1, \"bonus_dots\": -1}", "{\"schema_version\": 1, \"bonus_dots\": 9}",
                "{\"schema_version\": 1, \"bonus_dots\": 1.5}", "{\"schema_version\": 1, \"bonus_dots\": \"1\"}", "{\"schema_version\": 1, \"bonus\": 1}")) {
            assertThrows(IllegalArgumentException.class, () -> HandBonus.parse(JsonParser.parseString(bad)), bad);
        }
    }

    @Test
    void aPackCanTakeTheBonusAway() {
        HandBonus.publish(new HandBonus(0));
        Phrase push = phrase(Kind.PUSH, true, symbol(Sign.SELF, 0), symbol(Sign.UP, 0), symbol(Sign.IMPULSE, 4));
        assertTrue(!HandBonus.gains(push) && push.dots(Question.HOW_MUCH, 4) == 4);
    }

    private static Answer symbol(Sign sign, int dots) {
        return new Answer.Symbol(sign, dots);
    }

    private static Phrase phrase(Kind kind, boolean byHand, Answer... answers) {
        return new Phrase(kind, Spot.CENTER, Arrays.asList(answers), null, ChalkColor.WHITE, byHand);
    }
}
