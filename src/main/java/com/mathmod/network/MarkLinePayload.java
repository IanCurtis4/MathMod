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

/** Asks the server to make a chalk line a corner, or a plain line again. The server checks the line, the chalk and the distance. */
public record MarkLinePayload(BlockPos line, boolean corner) implements CustomPacketPayload {
    public static final Type<MarkLinePayload> TYPE = new Type<>(MathMod.id("mark_line"));
    public static final StreamCodec<ByteBuf, MarkLinePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MarkLinePayload::line, ByteBufCodecs.BOOL, MarkLinePayload::corner, MarkLinePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MarkLinePayload payload, IPayloadContext context) {
        ChalkItem.markLine((ServerPlayer) context.player(), payload.line(), payload.corner());
    }
}
