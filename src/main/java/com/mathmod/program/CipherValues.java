package com.mathmod.program;

import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.PlaceRead;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.Senses;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import com.mathmod.tables.TurnedOffRunes;

/**
 * What says how much only at the moment in which the circle acts: Ciphers, which count by their own circles and figures around
 * the same Anchor, and readings of the place. The value is then a number of dots as any other. Nothing of a program is made or
 * kept for that.
 */
public final class CipherValues {
    private CipherValues() {
    }

    public static boolean has(CircleReading circle) {
        return CipherText.copies(circle.phrases()).findAny().isPresent() || readings(circle).findAny().isPresent();
    }

    private static Stream<PlaceRead> readings(CircleReading circle) {
        return circle.phrases().stream().flatMap(phrase -> phrase.kind().questions().stream().flatMap(question -> phrase.reading(question).stream())).distinct();
    }

    /** Everything that the circle reads from the place, with its value now. */
    public static Map<PlaceRead, Integer> places(CircleReading circle, ServerLevel level, BlockPos anchor) {
        Map<PlaceRead, Integer> all = new LinkedHashMap<>();
        readings(circle).forEach(read -> all.put(read, Senses.read(level, read, anchor)));
        return all;
    }

    /** From 0 to 8, without what is left of a dot. A Cipher with a rune that the server turned off counts nothing. */
    public static int of(Cipher cipher, ServerLevel level, BlockPos anchor) {
        if (TurnedOffRunes.refusal(cipher.reading(false)).isPresent()) {
            return 0;
        }
        return (int) Math.clamp(Math.floor(ProgramExecutor.measured(cipher.reading(false), level, anchor)), 0.0D, Mark.MOST_DOTS);
    }

    /** Every one in a circle, with its value now. */
    public static Map<Cipher, Integer> all(CircleReading circle, ServerLevel level, BlockPos anchor) {
        Map<Cipher, Integer> all = new LinkedHashMap<>();
        CipherText.copies(circle.phrases()).distinct().flatMap(text -> CipherText.read(text).stream()).forEach(cipher -> all.put(cipher, of(cipher, level, anchor)));
        return all;
    }

    /** The circle with the values in their places. Empty when one of them is 0, because then there is nothing to do. */
    public static Optional<CircleReading> now(CircleReading circle, ServerLevel level, BlockPos anchor) {
        if (!has(circle)) {
            return Optional.of(circle);
        }
        Map<Cipher, Integer> values = all(circle, level, anchor);
        Map<PlaceRead, Integer> places = places(circle, level, anchor);
        if (values.containsValue(0) || places.containsValue(0)) {
            return Optional.empty();
        }
        List<Phrase> phrases = new ArrayList<>();
        for (Phrase phrase : circle.phrases()) {
            List<Answer> answers = new ArrayList<>();
            for (Question question : phrase.kind().questions()) {
                Cipher cipher = CipherText.read(phrase.cipher(question)).orElse(null);
                Integer value = cipher != null ? values.get(cipher) : phrase.reading(question).map(places::get).orElse(null);
                answers.add(value == null ? phrase.answer(question) : new Answer.Symbol(question == Question.HOW_MUCH ? Sign.IMPULSE : question == Question.HOW_LONG ? Sign.TIME : Sign.AMOUNT, value));
            }
            phrases.add(new Phrase(phrase.kind(), phrase.center(), answers, phrase.becomes(), phrase.color(), phrase.byHand()));
        }
        return Optional.of(new CircleReading(phrases, circle.frames(), circle.until(), circle.from(), circle.trouble(), circle.slice(), circle.notice(), circle.call()));
    }
}
