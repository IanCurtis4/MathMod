package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.screen.RuneProgrammerMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a Cipher of the player goes on the talisman of the open Proof Desk. */
public record InscribeCipherPayload(String id) implements CustomPacketPayload {
    public static final Type<InscribeCipherPayload> TYPE = new Type<>(MathMod.id("inscribe_cipher"));
    public static final StreamCodec<ByteBuf, InscribeCipherPayload> STREAM_CODEC = ByteBufCodecs.stringUtf8(64).map(InscribeCipherPayload::new, InscribeCipherPayload::id);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InscribeCipherPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof RuneProgrammerMenu menu) {
            menu.inscribeCipher(context.player(), payload.id());
        }
    }
}
