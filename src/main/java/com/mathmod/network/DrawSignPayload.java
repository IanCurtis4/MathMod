package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.LaidInstrument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks the server to draw the symbol chosen for a spot. The server checks the spot, the floor, the chalk and the distance. */
public record DrawSignPayload(BlockPos anchor, Spot spot, Sign sign, int dots, String matter) implements CustomPacketPayload {
    /** Longer ids are refused. */
    public static final int MAX_MATTER = 256;
    public static final Type<DrawSignPayload> TYPE = new Type<>(MathMod.id("draw_sign"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DrawSignPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DrawSignPayload::anchor,
            LaidInstrument.SPOT, DrawSignPayload::spot,
            NeoForgeStreamCodecs.enumCodec(Sign.class), DrawSignPayload::sign,
            ByteBufCodecs.VAR_INT, DrawSignPayload::dots,
            ByteBufCodecs.stringUtf8(MAX_MATTER), DrawSignPayload::matter,
            DrawSignPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DrawSignPayload payload, IPayloadContext context) {
        ChalkItem.drawSign((ServerPlayer) context.player(), payload.anchor(), payload.spot(), payload.sign(), payload.dots(), payload.matter());
    }
}
