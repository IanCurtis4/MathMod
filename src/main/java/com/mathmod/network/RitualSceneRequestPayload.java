package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.scene.RitualScenes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: asks for the scene of a drawing. An open screen asks again now and then, so the server has nothing to
 * remember about it.
 *
 * @param open true to open the screen, as for a line of a board
 */
public record RitualSceneRequestPayload(BlockPos pos, boolean open) implements CustomPacketPayload {
    public static final Type<RitualSceneRequestPayload> TYPE = new Type<>(MathMod.id("ritual_scene_request"));
    public static final StreamCodec<ByteBuf, RitualSceneRequestPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RitualSceneRequestPayload::pos, ByteBufCodecs.BOOL, RitualSceneRequestPayload::open, RitualSceneRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RitualSceneRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator()) {
            RitualScenes.send(player, payload.pos(), payload.open());
        }
    }
}
