package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.CiphersScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: a blank sheet was used, so the player may choose what goes on it. */
public record OpenSheetPayload(boolean offHand) implements CustomPacketPayload {
    public static final Type<OpenSheetPayload> TYPE = new Type<>(MathMod.id("open_sheet"));
    public static final StreamCodec<ByteBuf, OpenSheetPayload> STREAM_CODEC = ByteBufCodecs.BOOL.map(OpenSheetPayload::new, OpenSheetPayload::offHand);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(OpenSheetPayload payload, IPayloadContext context) {
        CiphersScreen.open(payload.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
    }
}
