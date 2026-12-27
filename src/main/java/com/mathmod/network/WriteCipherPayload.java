package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.item.CipherScribe;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: write a Cipher that the player knows on an Anchor, or around it. */
public record WriteCipherPayload(BlockPos anchor, String id, boolean large) implements CustomPacketPayload {
    public static final Type<WriteCipherPayload> TYPE = new Type<>(MathMod.id("write_cipher"));
    public static final StreamCodec<ByteBuf, WriteCipherPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, WriteCipherPayload::anchor, ByteBufCodecs.stringUtf8(64), WriteCipherPayload::id, ByteBufCodecs.BOOL, WriteCipherPayload::large, WriteCipherPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WriteCipherPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            CipherScribe.write(player, payload.anchor(), payload.id(), payload.large());
        }
    }
}
