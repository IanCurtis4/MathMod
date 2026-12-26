package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.ChalkLineScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: chalk was used on a line drawn block by block, so the player may choose whether it is a corner. */
public record OpenLinePayload(BlockPos line) implements CustomPacketPayload {
    public static final Type<OpenLinePayload> TYPE = new Type<>(MathMod.id("open_line"));
    public static final StreamCodec<ByteBuf, OpenLinePayload> STREAM_CODEC =
            BlockPos.STREAM_CODEC.map(OpenLinePayload::new, OpenLinePayload::line);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(OpenLinePayload payload, IPayloadContext context) {
        ChalkLineScreen.open(payload.line());
    }
}
