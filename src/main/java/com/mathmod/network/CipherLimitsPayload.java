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
    public static final StreamCodec<ByteBuf, CipherLimitsPayload> STREAM_CODEC = StreamCodec.ofMember(CipherLimitsPayload::write, CipherLimitsPayload::read);

    private void write(ByteBuf buffer) {
        for (int number : new int[]{limits.fewestPixels(), limits.leastDifference(), limits.most(), limits.chalkPerPixel(), limits.chalkSmall(), limits.mostGaps(), limits.chalkFill()}) {
            ByteBufCodecs.VAR_INT.encode(buffer, number);
        }
    }

    private static CipherLimitsPayload read(ByteBuf buffer) {
        int[] numbers = new int[7];
        for (int i = 0; i < numbers.length; i++) {
            numbers[i] = ByteBufCodecs.VAR_INT.decode(buffer);
        }
        return new CipherLimitsPayload(new CipherLimits(numbers[0], numbers[1], numbers[2], numbers[3], numbers[4], numbers[5], numbers[6]));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CipherLimitsPayload payload, IPayloadContext context) {
        CipherLimits.publish(payload.limits());
    }
}
