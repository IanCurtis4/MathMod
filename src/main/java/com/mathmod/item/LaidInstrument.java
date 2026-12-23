package com.mathmod.item;

import com.mathmod.drawing.Spot;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * An instrument waiting for its second spot.
 *
 * @param anchor the Anchor of the drawing
 * @param first where the ruler starts, the middle of the compass, or one spot of the line under the set square
 * @param second another spot of that line. The same as the first one for the other instruments
 */
public record LaidInstrument(BlockPos anchor, Spot first, Spot second) {
    private static final StreamCodec<ByteBuf, Spot> SPOT = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Spot::x, ByteBufCodecs.DOUBLE, Spot::z, Spot::new);
    public static final StreamCodec<ByteBuf, LaidInstrument> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LaidInstrument::anchor, SPOT, LaidInstrument::first, SPOT, LaidInstrument::second, LaidInstrument::new);
}
