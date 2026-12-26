package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.item.ChalkItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks the server to inscribe the theorem chosen from the list of an Anchor. The server checks the theorem, the chalk and the distance. */
public record InscribeAnchorPayload(BlockPos anchor, String theorem) implements CustomPacketPayload {
    /** Longer ids are refused. */
    public static final int MAX_THEOREM = 64;
    public static final Type<InscribeAnchorPayload> TYPE = new Type<>(MathMod.id("inscribe_anchor"));
    public static final StreamCodec<ByteBuf, InscribeAnchorPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, InscribeAnchorPayload::anchor,
            ByteBufCodecs.stringUtf8(MAX_THEOREM), InscribeAnchorPayload::theorem,
            InscribeAnchorPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InscribeAnchorPayload payload, IPayloadContext context) {
        ChalkItem.inscribe((ServerPlayer) context.player(), payload.anchor(), payload.theorem());
    }
}
