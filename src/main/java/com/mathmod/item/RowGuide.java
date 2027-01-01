package com.mathmod.item;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Optional;

/**
 * What a ruler shows in the air.
 *
 * @param from the node that it was laid on
 * @param to   the other node, or nothing while the ruler waits for it
 */
public record RowGuide(BlockPos from, Optional<BlockPos> to) {
    public static final StreamCodec<ByteBuf, RowGuide> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RowGuide::from, ByteBufCodecs.optional(BlockPos.STREAM_CODEC), RowGuide::to, RowGuide::new);

    public boolean waits() {
        return to.isEmpty();
    }
}
