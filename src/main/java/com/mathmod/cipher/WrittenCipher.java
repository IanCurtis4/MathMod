package com.mathmod.cipher;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Optional;

/**
 * The Cipher on an Anchor. It is the copy of whoever drew it, so what they change later changes nothing here.
 *
 * @param large  true for the one on the floor, whose middle is the Anchor, and false for the one on the Anchor itself
 * @param byHand true for a large one that was drawn block by block
 * @param turn   how many quarters of a turn, clockwise, a large one has. Its way turns with it
 * @param fills  what its gaps have here, in their order. Those that are not told have what the Cipher says
 */
public record WrittenCipher(KeptCipher kept, boolean large, boolean byHand, int turn, List<Phrase.Answer.Symbol> fills) {
    public static final Codec<WrittenCipher> CODEC = RecordCodecBuilder.create(written -> written.group(
            KeptCipher.CODEC.fieldOf("cipher").forGetter(WrittenCipher::kept),
            Codec.BOOL.optionalFieldOf("large", false).forGetter(WrittenCipher::large),
            Codec.BOOL.optionalFieldOf("by_hand", false).forGetter(WrittenCipher::byHand),
            Codec.intRange(0, 3).optionalFieldOf("turn", 0).forGetter(WrittenCipher::turn),
            FunctionCodec.SYMBOL.codec().listOf(0, CipherLimits.MOST_GAPS_EVER).optionalFieldOf("fills", List.of()).forGetter(WrittenCipher::fills)).apply(written, WrittenCipher::new));
    private static final CircleReading NOTHING = CircleReading.of(ChalkDrawing.EMPTY);

    public WrittenCipher(KeptCipher kept, boolean large, boolean byHand) {
        this(kept, large, byHand, 0, List.of());
    }

    public WrittenCipher(KeptCipher kept, boolean large, boolean byHand, int turn) {
        this(kept, large, byHand, turn, List.of());
    }

    public WrittenCipher {
        fills = List.copyOf(fills);
    }

    /** With its gaps filled, and turned as it is here. Empty for one of a later version, which says nothing here. */
    public Optional<Cipher> cipher() {
        return kept.cipher().map(cipher -> (fills.isEmpty() ? cipher : cipher.filled(fills)).turned(turn));
    }

    /** The same one with other answers in its gaps. */
    public WrittenCipher filled(List<Phrase.Answer.Symbol> next) {
        return new WrittenCipher(kept, large, byHand, turn, next);
    }

    /** The pixels on the floor. Empty for a small one. */
    public Optional<CipherPixels> floor() {
        return large ? cipher().flatMap(Cipher::drawn) : Optional.empty();
    }

    /** @param whole false while a pixel is missing, and then it says nothing */
    public CircleReading reading(boolean whole) {
        return whole ? cipher().map(cipher -> cipher.reading(byHand)).orElse(NOTHING) : NOTHING;
    }

    public ChalkDrawing said(boolean whole) {
        return whole ? cipher().map(Cipher::circle).orElse(ChalkDrawing.EMPTY) : ChalkDrawing.EMPTY;
    }
}
