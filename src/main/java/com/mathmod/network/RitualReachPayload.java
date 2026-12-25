package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.scene.RitualEdits;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: another radius for the outer circle of the drawing on the screen, in blocks. */
public record RitualReachPayload(BlockPos pos, int radius) implements CustomPacketPayload {
    public static final Type<RitualReachPayload> TYPE = new Type<>(MathMod.id("ritual_reach"));
    public static final StreamCodec<ByteBuf, RitualReachPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RitualReachPayload::pos, ByteBufCodecs.VAR_INT, RitualReachPayload::radius, RitualReachPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RitualReachPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator()) {
            RitualEdits.reach(player, payload.pos(), payload.radius());
        }
    }
}
