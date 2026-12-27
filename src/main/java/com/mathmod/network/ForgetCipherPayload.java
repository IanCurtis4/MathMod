package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.item.CipherScribe;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: forget a Cipher. The ones that are written somewhere stay. */
public record ForgetCipherPayload(String id) implements CustomPacketPayload {
    public static final Type<ForgetCipherPayload> TYPE = new Type<>(MathMod.id("forget_cipher"));
    public static final StreamCodec<ByteBuf, ForgetCipherPayload> STREAM_CODEC = ByteBufCodecs.stringUtf8(64).map(ForgetCipherPayload::new, ForgetCipherPayload::id);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ForgetCipherPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            CipherScribe.forget(player, payload.id());
        }
    }
}
