package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.DimensionConstantsServices;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Server to client: every dimension profile, on login and after a datapack reload. */
public record DimensionConstantsPayload(List<DimensionConstants> profiles) implements CustomPacketPayload {
    public static final Type<DimensionConstantsPayload> TYPE = new Type<>(MathMod.id("dimension_constants"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DimensionConstantsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.fromCodecWithRegistries(DimensionConstants.CODEC.listOf(0, 512)),
                    DimensionConstantsPayload::profiles,
                    DimensionConstantsPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DimensionConstantsPayload payload, IPayloadContext context) {
        Map<String, DimensionConstants> profiles = payload.profiles().stream()
                .collect(Collectors.toMap(DimensionConstants::dimensionId, Function.identity(), (first, ignored) -> first));
        DimensionConstantsServices.publishClient(profiles);
    }
}
