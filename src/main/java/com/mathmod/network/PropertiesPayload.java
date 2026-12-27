package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.List;

/** Server to client: every property that magic can read and write here, on login and after the data is loaded again. */
public record PropertiesPayload(List<Property> properties) implements CustomPacketPayload {
    public static final Type<PropertiesPayload> TYPE = new Type<>(MathMod.id("properties"));
    public static final StreamCodec<FriendlyByteBuf, PropertiesPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeCollection(payload.properties, PropertiesPayload::write),
            buffer -> new PropertiesPayload(buffer.readList(PropertiesPayload::read)));

    public static PropertiesPayload now() {
        return new PropertiesPayload(List.copyOf(PropertyTable.all()));
    }

    private static void write(FriendlyByteBuf buffer, Property property) {
        buffer.writeUtf(property.id());
        buffer.writeEnum(property.way());
        buffer.writeUtf(property.of());
        buffer.writeUtf(property.state());
        buffer.writeUtf(property.name());
        buffer.writeUtf(property.icon());
        buffer.writeBoolean(property.harms());
        buffer.writeDouble(property.most());
        buffer.writeVarInt(property.mostLevel());
        buffer.writeUtf(property.quantity());
        buffer.writeDouble(property.perPoint());
        buffer.writeBoolean(property.writes());
    }

    private static Property read(FriendlyByteBuf buffer) {
        return new Property(buffer.readUtf(), buffer.readEnum(Property.Way.class), buffer.readUtf(), buffer.readUtf(), buffer.readUtf(), buffer.readUtf(),
                buffer.readBoolean(), buffer.readDouble(), buffer.readVarInt(), buffer.readUtf(), buffer.readDouble(), buffer.readBoolean());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** In a world of this game the server has already put them in force for both sides. */
    public static void handle(PropertiesPayload payload, IPayloadContext context) {
        if (ServerLifecycleHooks.getCurrentServer() == null) {
            PropertyTable.publish(payload.properties());
        }
    }
}
