package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.ChalkFunctionScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: white chalk was used on an Anchor, so the player may build the function that goes around it.
 *
 * @param theorem the ready theorem that the Anchor has now, or nothing. Clients do not know it otherwise
 */
public record OpenFunctionPayload(BlockPos anchor, String theorem) implements CustomPacketPayload {
    public static final Type<OpenFunctionPayload> TYPE = new Type<>(MathMod.id("open_function"));
    public static final StreamCodec<ByteBuf, OpenFunctionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenFunctionPayload::anchor,
            ByteBufCodecs.stringUtf8(InscribeAnchorPayload.MAX_THEOREM), OpenFunctionPayload::theorem, OpenFunctionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(OpenFunctionPayload payload, IPayloadContext context) {
        ChalkFunctionScreen.open(payload.anchor(), payload.theorem());
    }
}
