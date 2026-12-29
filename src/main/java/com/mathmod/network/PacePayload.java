package com.mathmod.network;

import com.mathmod.MathMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** How fast the clock of something in sight goes. Said again and again while it is not the usual one. */
public record PacePayload(int entity, double pace) implements CustomPacketPayload {
    public static final Type<PacePayload> TYPE = new Type<>(MathMod.id("pace"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PacePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PacePayload::entity, ByteBufCodecs.DOUBLE, PacePayload::pace, PacePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PacePayload payload, IPayloadContext context) {
        com.mathmod.client.SeenPaces.hear(payload.entity(), payload.pace());
    }
}
