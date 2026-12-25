package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.RitualSceneScreen;
import com.mathmod.scene.RitualScene;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: what a drawing says and what stands around it.
 *
 * @param open false for news about a screen that may be closed by now
 */
public record RitualScenePayload(RitualScene scene, boolean open) implements CustomPacketPayload {
    public static final Type<RitualScenePayload> TYPE = new Type<>(MathMod.id("ritual_scene"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RitualScenePayload> STREAM_CODEC = StreamCodec.composite(
            RitualScene.STREAM_CODEC, RitualScenePayload::scene, ByteBufCodecs.BOOL, RitualScenePayload::open, RitualScenePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(RitualScenePayload payload, IPayloadContext context) {
        RitualSceneScreen.show(payload.scene(), payload.open());
    }
}
