package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.PlaceValuesScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: white chalk was used away from any Anchor, so the player may see what the place knows, and add to it. */
public record OpenPlaceValuesPayload() implements CustomPacketPayload {
    public static final Type<OpenPlaceValuesPayload> TYPE = new Type<>(MathMod.id("open_place_values"));
    public static final StreamCodec<ByteBuf, OpenPlaceValuesPayload> STREAM_CODEC = StreamCodec.unit(new OpenPlaceValuesPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(OpenPlaceValuesPayload payload, IPayloadContext context) {
        PlaceValuesScreen.open();
    }
}
