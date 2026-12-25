package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.RitualSceneScreen;
import com.mathmod.scene.Gauge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** Server to client: how a ritual goes now, for a screen that shows it. It is much smaller than a whole scene. */
public record RitualStatePayload(BlockPos pos, List<Gauge> gauges) implements CustomPacketPayload {
    public static final Type<RitualStatePayload> TYPE = new Type<>(MathMod.id("ritual_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RitualStatePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RitualStatePayload::pos, Gauge.LIST, RitualStatePayload::gauges, RitualStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(RitualStatePayload payload, IPayloadContext context) {
        RitualSceneScreen.show(payload.pos(), payload.gauges());
    }
}
