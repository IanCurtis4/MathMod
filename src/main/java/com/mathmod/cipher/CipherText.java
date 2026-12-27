package com.mathmod.cipher;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Phrase;
import com.mojang.serialization.JsonOps;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A Cipher inside of a drawing: the whole copy as text, which is what the symbol on the floor names. The same Cipher always
 * has the same text, so two drawings with it are equal.
 */
public final class CipherText {
    /** Longer ones cannot stand in a drawing. */
    public static final int MOST_LETTERS = 4096;
    private static final int KEPT = 256;
    /** A floor is read again and again, and its copies hardly ever change. */
    private static final Map<String, Optional<Cipher>> READ = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Optional<Cipher>> eldest) {
            return size() > KEPT;
        }
    };

    private CipherText() {
    }

    /** Its gaps are closed with what they have, because nobody could fill them in there. */
    public static String of(Cipher cipher) {
        Cipher closed = cipher.gaps().isEmpty() ? cipher : new Cipher(cipher.id(), cipher.name(), cipher.author(), cipher.drawn(), List.of(), cipher.function());
        return open(closed);
    }

    /** With its gaps, for a place that fills them. */
    public static String open(Cipher cipher) {
        return Cipher.CODEC.encodeStart(JsonOps.INSTANCE, cipher).getOrThrow().toString();
    }

    /** One without gaps. Empty for what this version cannot read. */
    public static Optional<Cipher> read(String text) {
        return any(text).filter(cipher -> cipher.gaps().isEmpty());
    }

    /** One that makes a number of another number. */
    public static Optional<Cipher> function(String text) {
        return any(text).filter(Cipher::isFunction);
    }

    /** One that acts on each creature of a list. */
    public static Optional<Cipher> acting(String text) {
        return any(text).filter(Cipher::actsOnEach);
    }

    /** With gaps or without them. */
    public static Optional<Cipher> any(String text) {
        return text.isEmpty() || text.length() > MOST_LETTERS ? Optional.empty() : known(text);
    }

    /** Of any length. */
    static Optional<Cipher> known(String text) {
        synchronized (READ) {
            Optional<Cipher> known = READ.get(text);
            if (known != null) {
                return known;
            }
        }
        // Outside of the lock, because it reads the ones inside of it.
        Optional<Cipher> cipher = parse(text);
        synchronized (READ) {
            READ.put(text, cipher);
        }
        return cipher;
    }

    private static Optional<Cipher> parse(String text) {
        try {
            JsonElement json = JsonParser.parseString(text);
            return Cipher.CODEC.parse(JsonOps.INSTANCE, json).result().filter(cipher -> open(cipher).equals(text));
        } catch (JsonParseException exception) {
            return Optional.empty();
        }
    }

    /** One that still has a floor over it. */
    public static Optional<Cipher> inside(String text) {
        return read(text).filter(cipher -> floors(cipher.function()) < CipherLimits.MOST_FLOORS);
    }

    /** How many are one inside of the other, with this one. */
    public static int floors(ChalkFunction function) {
        return 1 + inside(function).mapToInt(cipher -> floors(cipher.function())).max().orElse(0);
    }

    /** The Ciphers that are written in a function, and not those inside of them. */
    public static Stream<Cipher> inside(ChalkFunction function) {
        return Stream.concat(Stream.of(function.call()), copies(function.phrases())).flatMap(text -> read(text).stream());
    }

    /** The copies on the corners. */
    public static Stream<String> copies(List<Phrase> phrases) {
        return phrases.stream().flatMap(phrase -> phrase.kind().questions().stream().map(phrase::cipher)).filter(text -> !text.isEmpty());
    }

    public static String name(String text) {
        return any(text).map(Cipher::name).orElse("");
    }
}
