package com.mathmod.cipher;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * The Cipher on a sheet, which teaches it to whoever reads it. It is the whole copy as text, so one of a later version stays
 * as it is.
 *
 * @param world true for one that no player wrote. Its name and its maker are then words that a language can change
 */
public record SheetCipher(String text, boolean world) {
    /** Longer ones do not fit. It keeps an item small enough to be sent. */
    public static final int MOST_LETTERS = 16_384;
    public static final Codec<SheetCipher> CODEC = RecordCodecBuilder.create(sheet -> sheet.group(
            Codec.string(1, MOST_LETTERS).fieldOf("text").forGetter(SheetCipher::text),
            Codec.BOOL.optionalFieldOf("world", false).forGetter(SheetCipher::world)).apply(sheet, SheetCipher::new));

    /** Empty for one that is too long. */
    public static Optional<SheetCipher> of(Cipher cipher, boolean world) {
        String text = CipherText.open(cipher);
        return text.length() > MOST_LETTERS ? Optional.empty() : Optional.of(new SheetCipher(text, world));
    }

    /** Empty for one that this version cannot read. */
    public Optional<Cipher> cipher() {
        return CipherText.known(text);
    }
}
