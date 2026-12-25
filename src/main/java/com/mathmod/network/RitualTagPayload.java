package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.library.RitualTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: a player puts a tag of their own on a ritual, or takes it off.
 *
 * @param color of the tag, which nobody asks for when it comes off
 */
public record RitualTagPayload(BlockPos pos, String name, ChalkColor color, boolean on) implements CustomPacketPayload {
    public static final Type<RitualTagPayload> TYPE = new Type<>(MathMod.id("ritual_tag"));
    public static final StreamCodec<FriendlyByteBuf, RitualTagPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RitualTagPayload::pos, ByteBufCodecs.stringUtf8(RitualTags.MOST_LETTERS), RitualTagPayload::name,
            NeoForgeStreamCodecs.enumCodec(ChalkColor.class), RitualTagPayload::color, ByteBufCodecs.BOOL, RitualTagPayload::on, RitualTagPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RitualTagPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator()) {
            RitualTags.change(player, payload.pos(), payload.name(), payload.color(), payload.on());
        }
    }
}
