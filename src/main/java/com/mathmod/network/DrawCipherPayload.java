package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.drawing.Spot;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.LaidInstrument;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a Cipher of the player goes in the middle of a circle that rolls along a list. The server has the Cipher itself. */
public record DrawCipherPayload(BlockPos anchor, Spot spot, String id) implements CustomPacketPayload {
    public static final Type<DrawCipherPayload> TYPE = new Type<>(MathMod.id("draw_cipher"));
    public static final StreamCodec<ByteBuf, DrawCipherPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DrawCipherPayload::anchor, LaidInstrument.SPOT, DrawCipherPayload::spot, ByteBufCodecs.stringUtf8(64), DrawCipherPayload::id, DrawCipherPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DrawCipherPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            ChalkItem.drawCipher(player, payload.anchor(), payload.spot(), payload.id());
        }
    }
}
