package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.List;

/** Server to client: the rituals that are turned off here, so that the guide can say it before anybody builds one. */
public record RitualsPayload(List<RitualSwitch> off) implements CustomPacketPayload {
    public static final Type<RitualsPayload> TYPE = new Type<>(MathMod.id("rituals"));
    public static final StreamCodec<FriendlyByteBuf, RitualsPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeCollection(payload.off, FriendlyByteBuf::writeEnum),
            buffer -> new RitualsPayload(buffer.readList(in -> in.readEnum(RitualSwitch.class))));

    public static RitualsPayload now() {
        return new RitualsPayload(RitualSwitch.off());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** In a world of this game the server has already put them in force for both sides. */
    public static void handle(RitualsPayload payload, IPayloadContext context) {
        if (ServerLifecycleHooks.getCurrentServer() == null) {
            RitualSwitch.turnOff(payload.off());
        }
    }
}
