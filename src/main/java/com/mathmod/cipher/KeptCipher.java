package com.mathmod.cipher;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;

import java.util.Optional;

/**
 * A Cipher as it was saved. What a later version wrote is kept as it is, says nothing here, and is there again for the
 * version that can read it.
 */
public record KeptCipher(Dynamic<?> written, Optional<Cipher> cipher) {
    public static final Codec<KeptCipher> CODEC = Codec.PASSTHROUGH.xmap(KeptCipher::read, KeptCipher::written);

    public static KeptCipher of(Cipher cipher) {
        return new KeptCipher(new Dynamic<>(JsonOps.INSTANCE, Cipher.CODEC.encodeStart(JsonOps.INSTANCE, cipher).getOrThrow()), Optional.of(cipher));
    }

    private static KeptCipher read(Dynamic<?> written) {
        return new KeptCipher(written, Cipher.CODEC.parse(written).result());
    }
}
