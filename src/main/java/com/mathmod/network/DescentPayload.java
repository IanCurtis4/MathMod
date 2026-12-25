package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.GalleryRehearsal;
import com.mathmod.great.Descent;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the first sheet that a drill of Riemann would go through, before anybody bets on it. */
public record DescentPayload(BlockPos middle, Descent descent) implements CustomPacketPayload {
    public static final Type<DescentPayload> TYPE = new Type<>(MathMod.id("descent"));
    private static final StreamCodec<ByteBuf, Descent> DESCENT = StreamCodec.composite(ByteBufCodecs.DOUBLE, Descent::start, ByteBufCodecs.DOUBLE, Descent::reach, Descent::new);
    public static final StreamCodec<ByteBuf, DescentPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DescentPayload::middle, DESCENT, DescentPayload::descent, DescentPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client. */
    public static void handle(DescentPayload payload, IPayloadContext context) {
        GalleryRehearsal.start(payload.middle(), payload.descent(), false);
    }
}
