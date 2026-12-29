package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.errand.Orders;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** What a field lens shows now. Said again and again while somebody holds it. */
public record LensPayload(List<Orders.Arrow> arrows) implements CustomPacketPayload {
    public static final Type<LensPayload> TYPE = new Type<>(MathMod.id("lens"));
    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> PLACE = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    private static final StreamCodec<RegistryFriendlyByteBuf, Orders.Arrow> ARROW = StreamCodec.composite(
            PLACE, Orders.Arrow::from, PLACE, Orders.Arrow::way, ByteBufCodecs.DOUBLE, Orders.Arrow::order, Orders.Arrow::new);
    /** A lens never shows more than 16 blocks in steps of 3. */
    private static final int MOST = 121;
    public static final StreamCodec<RegistryFriendlyByteBuf, LensPayload> STREAM_CODEC = ARROW.apply(ByteBufCodecs.list(MOST)).map(LensPayload::new, LensPayload::arrows);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LensPayload payload, IPayloadContext context) {
        com.mathmod.client.LensArrows.hear(payload.arrows());
    }
}
