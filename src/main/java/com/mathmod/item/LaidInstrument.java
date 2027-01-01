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
 * @param wheels for the toothed wheel on a line of chalk blocks: how many wheels lie there. 0 anywhere else
 * @param line   true for the string on a nail and a straight line, where the second spot is the place of that line before the nail
 */
public record LaidInstrument(BlockPos anchor, Spot first, Spot second, boolean line, int wheels) {
    public static final StreamCodec<ByteBuf, Spot> SPOT = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Spot::x, ByteBufCodecs.DOUBLE, Spot::z, Spot::new);
    public static final StreamCodec<ByteBuf, LaidInstrument> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LaidInstrument::anchor, SPOT, LaidInstrument::first, SPOT, LaidInstrument::second, ByteBufCodecs.BOOL, LaidInstrument::line, ByteBufCodecs.VAR_INT, LaidInstrument::wheels, LaidInstrument::new);

    public LaidInstrument(BlockPos anchor, Spot first, Spot second) {
        this(anchor, first, second, false);
    }

    public LaidInstrument(BlockPos anchor, Spot first, Spot second, boolean line) {
        this(anchor, first, second, line, 0);
    }

    /** @param touched a block of the line */
    public LaidInstrument(BlockPos anchor, Spot touched, int wheels) {
        this(anchor, touched, touched, false, wheels);
    }

    /** True for a string with one end on a nail, and the other one still in the hand. */
    public boolean isHalf() {
        return !line && first.same(second);
    }
}
