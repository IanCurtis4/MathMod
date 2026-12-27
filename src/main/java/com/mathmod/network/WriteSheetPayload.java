package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.item.CipherSheets;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a Cipher of the player goes on the blank sheet in that hand. */
public record WriteSheetPayload(boolean offHand, String id) implements CustomPacketPayload {
    public static final Type<WriteSheetPayload> TYPE = new Type<>(MathMod.id("write_sheet"));
    public static final StreamCodec<ByteBuf, WriteSheetPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, WriteSheetPayload::offHand, ByteBufCodecs.stringUtf8(64), WriteSheetPayload::id, WriteSheetPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WriteSheetPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            CipherSheets.write(player, payload.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, payload.id());
        }
    }
}
