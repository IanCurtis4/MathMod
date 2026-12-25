package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.item.LaidInstrument;
import com.mathmod.scene.RitualEdits;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: another symbol, or other dots, for a corner of the drawing on the screen. The server checks all of it. */
public record RitualMarkPayload(BlockPos pos, Mark mark) implements CustomPacketPayload {
    public static final Type<RitualMarkPayload> TYPE = new Type<>(MathMod.id("ritual_mark"));
    private static final StreamCodec<RegistryFriendlyByteBuf, Mark> MARK = StreamCodec.composite(
            LaidInstrument.SPOT, Mark::spot,
            NeoForgeStreamCodecs.enumCodec(Sign.class), Mark::sign,
            ByteBufCodecs.VAR_INT, Mark::dots,
            ByteBufCodecs.stringUtf8(DrawSignPayload.MAX_MATTER), Mark::matter,
            Mark::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, RitualMarkPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RitualMarkPayload::pos, MARK, RitualMarkPayload::mark, RitualMarkPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RitualMarkPayload payload, IPayloadContext context) {
        Spot spot = payload.mark().spot();
        if (context.player() instanceof ServerPlayer player && !player.isSpectator() && Double.isFinite(spot.x()) && Double.isFinite(spot.z())) {
            RitualEdits.mark(player, payload.pos(), payload.mark());
        }
    }
}
