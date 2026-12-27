package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.cipher.Cipher;
import com.mathmod.client.screen.CipherGapsScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: what the Cipher on an Anchor asks, for a player who knows it. Clients do not know what is written there. */
public record OpenGapsPayload(BlockPos anchor, Cipher cipher) implements CustomPacketPayload {
    public static final Type<OpenGapsPayload> TYPE = new Type<>(MathMod.id("open_gaps"));
    public static final StreamCodec<ByteBuf, OpenGapsPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenGapsPayload::anchor, ByteBufCodecs.fromCodec(Cipher.CODEC), OpenGapsPayload::cipher, OpenGapsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(OpenGapsPayload payload, IPayloadContext context) {
        CipherGapsScreen.open(payload.anchor(), payload.cipher());
    }
}
