package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.NodeSignScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: chalk was used on a node of a piece in the air, so the player may choose what goes there. */
public record OpenNodePayload(BlockPos node) implements CustomPacketPayload {
    public static final Type<OpenNodePayload> TYPE = new Type<>(MathMod.id("open_node"));
    public static final StreamCodec<ByteBuf, OpenNodePayload> STREAM_CODEC = BlockPos.STREAM_CODEC.map(OpenNodePayload::new, OpenNodePayload::node);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(OpenNodePayload payload, IPayloadContext context) {
        NodeSignScreen.open(payload.node());
    }
}
