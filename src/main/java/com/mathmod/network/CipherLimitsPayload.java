package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.cipher.CipherLimits;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the numbers about Ciphers here, on login and after the data is loaded again. */
public record CipherLimitsPayload(CipherLimits limits) implements CustomPacketPayload {
    public static final Type<CipherLimitsPayload> TYPE = new Type<>(MathMod.id("cipher_limits"));
    public static final StreamCodec<ByteBuf, CipherLimitsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CipherLimits::fewestPixels, ByteBufCodecs.VAR_INT, CipherLimits::leastDifference, ByteBufCodecs.VAR_INT, CipherLimits::most,
            ByteBufCodecs.VAR_INT, CipherLimits::chalkPerPixel, ByteBufCodecs.VAR_INT, CipherLimits::chalkSmall, CipherLimits::new).map(CipherLimitsPayload::new, CipherLimitsPayload::limits);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CipherLimitsPayload payload, IPayloadContext context) {
        CipherLimits.publish(payload.limits());
    }
}
