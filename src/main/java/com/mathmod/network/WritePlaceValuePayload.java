package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.item.PlaceScribe;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: keep a point under this name. It has no coordinates in it, because the server finds them.
 *
 * @param looking true for the block in view, false for the one under the feet
 */
public record WritePlaceValuePayload(boolean looking, String name) implements CustomPacketPayload {
    public static final Type<WritePlaceValuePayload> TYPE = new Type<>(MathMod.id("write_place_value"));
    public static final StreamCodec<ByteBuf, WritePlaceValuePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, WritePlaceValuePayload::looking,
            ByteBufCodecs.stringUtf8(PlaceGlyph.MOST_LETTERS), WritePlaceValuePayload::name, WritePlaceValuePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WritePlaceValuePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator()) {
            PlaceScribe.write(player, payload.looking(), payload.name());
        }
    }
}
