package com.mathmod.cipher;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.drawing.ChalkDrawing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * What everybody sees of the Cipher on an Anchor, which is all that clients are told: its pixels, or the circle of one that
 * is drawn with ruler and compass, and what is chosen in its gaps. Whoever does not know the pixels learns nothing else about them.
 */
public record CipherLook(Optional<CipherPixels> pixels, ChalkDrawing circle, boolean large, List<Integer> fills) {
    private static final String PIXELS_TAG = "pixels";
    private static final String CIRCLE_TAG = "circle";
    private static final String LARGE_TAG = "large";
    private static final String FILLS_TAG = "fills";
    /** For an answer that is no number. */
    public static final int WAY = -1;

    public static CipherLook of(WrittenCipher written) {
        Cipher cipher = written.cipher().orElse(null);
        return cipher == null ? new CipherLook(Optional.of(CipherPixels.EMPTY), ChalkDrawing.EMPTY, written.large(), List.of())
                : new CipherLook(cipher.drawn(), cipher.drawn().isPresent() ? ChalkDrawing.EMPTY : cipher.circle(), written.large(),
                        cipher.gaps().stream().map(gap -> gap.isNumber() ? gap.answer(cipher.function()).dots() : WAY).toList());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        pixels.ifPresent(drawn -> tag.putLong(PIXELS_TAG, drawn.mask()));
        if (!circle.isEmpty()) {
            tag.put(CIRCLE_TAG, AnchorDrawing.save(circle));
        }
        tag.putBoolean(LARGE_TAG, large);
        tag.putIntArray(FILLS_TAG, fills);
        return tag;
    }

    public static CipherLook load(CompoundTag tag) {
        return new CipherLook(tag.contains(PIXELS_TAG) ? Optional.of(new CipherPixels(tag.getLong(PIXELS_TAG))) : Optional.empty(),
                AnchorDrawing.load(tag.getList(CIRCLE_TAG, Tag.TAG_COMPOUND)), tag.getBoolean(LARGE_TAG),
                Arrays.stream(tag.getIntArray(FILLS_TAG)).boxed().toList());
    }
}
