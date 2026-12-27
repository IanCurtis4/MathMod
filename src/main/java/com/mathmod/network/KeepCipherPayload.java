package com.mathmod.network;

import com.mathmod.cipher.Gap;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.MathMod;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.item.CipherScribe;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Optional;

/**
 * Client to server: keep the circle around an Anchor under this symbol, or give one that the player knows another one.
 *
 * @param id     nothing for a new one
 * @param pixels empty for one that looks like its circle
 * @param gaps   the questions that stay open
 */
public record KeepCipherPayload(BlockPos anchor, String id, String name, Optional<Long> pixels, List<Gap> gaps) implements CustomPacketPayload {
    public static final Type<KeepCipherPayload> TYPE = new Type<>(MathMod.id("keep_cipher"));
    public static final StreamCodec<ByteBuf, KeepCipherPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, KeepCipherPayload::anchor, ByteBufCodecs.stringUtf8(64), KeepCipherPayload::id, ByteBufCodecs.stringUtf8(64), KeepCipherPayload::name,
            ByteBufCodecs.optional(ByteBufCodecs.VAR_LONG), KeepCipherPayload::pixels,
            ByteBufCodecs.fromCodec(Gap.CODEC.listOf(0, CipherLimits.MOST_GAPS_EVER)), KeepCipherPayload::gaps, KeepCipherPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(KeepCipherPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            CipherScribe.keep(player, payload.anchor(), payload.id(), payload.name(), payload.pixels().map(CipherPixels::new), payload.gaps());
        }
    }
}
