package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.item.ChalkItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks the server to inscribe the theorem of the chalk in the hand, from the palette of an Anchor with a drawing around it. */
public record InscribeAnchorPayload(BlockPos anchor) implements CustomPacketPayload {
    public static final Type<InscribeAnchorPayload> TYPE = new Type<>(MathMod.id("inscribe_anchor"));
    public static final StreamCodec<ByteBuf, InscribeAnchorPayload> STREAM_CODEC =
            BlockPos.STREAM_CODEC.map(InscribeAnchorPayload::new, InscribeAnchorPayload::anchor);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InscribeAnchorPayload payload, IPayloadContext context) {
        ChalkItem.inscribe((ServerPlayer) context.player(), payload.anchor());
    }
}
