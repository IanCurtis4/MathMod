package com.mathmod.cipher;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * The Cipher on an Anchor. It is the copy of whoever drew it, so what they change later changes nothing here.
 *
 * @param large  true for the one on the floor, whose middle is the Anchor, and false for the one on the Anchor itself
 * @param byHand true for a large one that was drawn block by block
 */
public record WrittenCipher(KeptCipher kept, boolean large, boolean byHand) {
    public static final Codec<WrittenCipher> CODEC = RecordCodecBuilder.create(written -> written.group(
            KeptCipher.CODEC.fieldOf("cipher").forGetter(WrittenCipher::kept),
            Codec.BOOL.optionalFieldOf("large", false).forGetter(WrittenCipher::large),
            Codec.BOOL.optionalFieldOf("by_hand", false).forGetter(WrittenCipher::byHand)).apply(written, WrittenCipher::new));
    private static final CircleReading NOTHING = CircleReading.of(ChalkDrawing.EMPTY);

    /** Empty for one of a later version, which says nothing here. */
    public Optional<Cipher> cipher() {
        return kept.cipher();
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
