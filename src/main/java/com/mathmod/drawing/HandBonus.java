package com.mathmod.drawing;

import com.mathmod.util.Nearest;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Set;

/**
 * What a figure drawn block by block is worth more than the same one of ruler and compass: some dots more on how strong a
 * push is, or on how long a state lasts. It is balance, a starting point, and this is the only place that knows it.
 *
 * <p>It never goes past the last dot, never changes the price, and goes away with the drawing: a copy, or the window, writes
 * the figure without it.
 *
 * @param dots how many dots more
 */
public record HandBonus(int dots) {
    public static final HandBonus DEFAULT = new HandBonus(1);
    private static final Set<String> FIELDS = Set.of("schema_version", "bonus_dots");
    private static volatile HandBonus current = DEFAULT;

    public HandBonus {
        if (dots < 0 || dots > Mark.MOST_DOTS) {
            throw new IllegalArgumentException("bonus_dots must be between 0 and " + Mark.MOST_DOTS + ", got " + dots);
        }
    }

    public static HandBonus current() {
        return current;
    }

    /** From the data of the server, and on a client from what the server told. */
    public static void publish(HandBonus next) {
        current = next;
    }

    /** The dots that count on a corner, with what the hand and a fall add. */
    static int counted(Phrase phrase, Phrase.Question question, int dots) {
        int more = (phrase.byHand() ? current.dots : 0) + phrase.support();
        return more > 0 && question == asked(phrase) ? Math.max(dots, Math.min(Mark.MOST_DOTS, dots + more)) : dots;
    }

    /** True for a phrase that the hand makes stronger or longer. */
    public static boolean gains(Phrase phrase) {
        return phrase.byHand() && current.dots > 0 && asked(phrase) != null;
    }

    /** The corner that the hand or a fall helps, or {@code null}. */
    public static Phrase.Question asked(Phrase phrase) {
        return switch (phrase.kind()) {
            // What a wave or a smaller figure adds up to is no number of dots.
            case PUSH -> phrase.reading(Phrase.Question.HOW_MUCH).isPresent() || phrase.answer(Phrase.Question.HOW_MUCH) instanceof Phrase.Answer.Symbol || phrase.answer(Phrase.Question.HOW_MUCH) instanceof Phrase.Answer.Usual
                    ? Phrase.Question.HOW_MUCH : null;
            // These two happen at once.
            case KEEP -> !phrase.given().lasts() ? null : Phrase.Question.HOW_LONG;
            default -> null;
        };
    }

    /** Strict reader: an unknown field or a bad value refuses the file. A field left out keeps its default. */
    public static HandBonus parse(JsonElement element) {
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
        return new HandBonus(whole(json, "bonus_dots", DEFAULT.dots));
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
