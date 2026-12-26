package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.item.PlaceScribe;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: rub out a sigil within reach. */
public record ErasePlaceValuePayload(BlockPos sigil) implements CustomPacketPayload {
    public static final Type<ErasePlaceValuePayload> TYPE = new Type<>(MathMod.id("erase_place_value"));
    public static final StreamCodec<ByteBuf, ErasePlaceValuePayload> STREAM_CODEC = BlockPos.STREAM_CODEC.map(ErasePlaceValuePayload::new, ErasePlaceValuePayload::sigil);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ErasePlaceValuePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator()) {
            PlaceScribe.erase(player, payload.sigil());
        }
    }
}
