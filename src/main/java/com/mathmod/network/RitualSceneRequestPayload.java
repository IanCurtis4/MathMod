package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.scene.RitualScenes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: asks for the scene of a drawing. An open screen asks again now and then, so the server has nothing to
 * remember about it.
 *
 * @param ask what the screen needs
 */
public record RitualSceneRequestPayload(BlockPos pos, Ask ask) implements CustomPacketPayload {
    public enum Ask {
        /** The whole scene, and a screen for it, as for a line of a board. */
        OPEN,
        /** The whole scene, for a screen that is open. */
        SCENE,
        /** Only how the ritual goes. */
        STATE,
        /** The rituals around the player. The place says nothing. */
        LIBRARY,
        /** The way of a wave from this Anchor, shown in the world to the player who asks. */
        REHEARSE
    }

    public static final Type<RitualSceneRequestPayload> TYPE = new Type<>(MathMod.id("ritual_scene_request"));
    public static final StreamCodec<FriendlyByteBuf, RitualSceneRequestPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RitualSceneRequestPayload::pos, NeoForgeStreamCodecs.enumCodec(Ask.class), RitualSceneRequestPayload::ask, RitualSceneRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RitualSceneRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator()) {
            switch (payload.ask()) {
                case OPEN, SCENE -> RitualScenes.send(player, payload.pos(), payload.ask() == Ask.OPEN);
                case STATE -> RitualScenes.sendState(player, payload.pos());
                case LIBRARY -> RitualScenes.sendLibrary(player, false);
                case REHEARSE -> RitualScenes.rehearse(player, payload.pos());
            }
        }
    }
}
