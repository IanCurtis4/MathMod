package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.drawing.Sign;
import com.mathmod.item.NodeScribe;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks the server to draw the symbol chosen for a node, with the name of a point for *toward*. The server checks the node, the symbol, the chalk and the distance. */
public record DrawNodePayload(BlockPos node, Sign sign, int dots, String name) implements CustomPacketPayload {
    private static final int MOST_LETTERS = 64;
    public static final Type<DrawNodePayload> TYPE = new Type<>(MathMod.id("draw_node"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DrawNodePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DrawNodePayload::node, NeoForgeStreamCodecs.enumCodec(Sign.class), DrawNodePayload::sign,
            ByteBufCodecs.VAR_INT, DrawNodePayload::dots, ByteBufCodecs.stringUtf8(MOST_LETTERS), DrawNodePayload::name, DrawNodePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DrawNodePayload payload, IPayloadContext context) {
        NodeScribe.draw((ServerPlayer) context.player(), payload.node(), payload.sign(), payload.dots(), payload.name());
    }
}
