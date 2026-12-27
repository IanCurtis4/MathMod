package com.mathmod.cipher;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.drawing.ChalkDrawing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Optional;

/**
 * What everybody sees of the Cipher on an Anchor, which is all that clients are told: its pixels, or the circle of one that
 * is drawn with ruler and compass. Whoever does not know the pixels learns nothing else about them.
 */
public record CipherLook(Optional<CipherPixels> pixels, ChalkDrawing circle, boolean large) {
    private static final String PIXELS_TAG = "pixels";
    private static final String CIRCLE_TAG = "circle";
    private static final String LARGE_TAG = "large";

    public static CipherLook of(WrittenCipher written) {
        Cipher cipher = written.cipher().orElse(null);
        return cipher == null ? new CipherLook(Optional.of(CipherPixels.EMPTY), ChalkDrawing.EMPTY, written.large())
                : new CipherLook(cipher.drawn(), cipher.drawn().isPresent() ? ChalkDrawing.EMPTY : cipher.circle(), written.large());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        pixels.ifPresent(drawn -> tag.putLong(PIXELS_TAG, drawn.mask()));
        if (!circle.isEmpty()) {
            tag.put(CIRCLE_TAG, AnchorDrawing.save(circle));
        }
        tag.putBoolean(LARGE_TAG, large);
        return tag;
    }

    public static CipherLook load(CompoundTag tag) {
        return new CipherLook(tag.contains(PIXELS_TAG) ? Optional.of(new CipherPixels(tag.getLong(PIXELS_TAG))) : Optional.empty(),
                AnchorDrawing.load(tag.getList(CIRCLE_TAG, Tag.TAG_COMPOUND)), tag.getBoolean(LARGE_TAG));
    }
}
