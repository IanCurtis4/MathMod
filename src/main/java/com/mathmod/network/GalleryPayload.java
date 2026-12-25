package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.GalleryRehearsal;
import com.mathmod.great.Gallery;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the way that a drill would take, before anybody lets it dig. */
public record GalleryPayload(BlockPos middle, Gallery gallery) implements CustomPacketPayload {
    public static final Type<GalleryPayload> TYPE = new Type<>(MathMod.id("gallery"));
    private static final StreamCodec<ByteBuf, Gallery> GALLERY = StreamCodec.composite(ByteBufCodecs.DOUBLE, Gallery::start, ByteBufCodecs.DOUBLE, Gallery::reach,
            ByteBufCodecs.DOUBLE, Gallery::step, ByteBufCodecs.DOUBLE, Gallery::from, Gallery::new);
    public static final StreamCodec<ByteBuf, GalleryPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, GalleryPayload::middle, GALLERY, GalleryPayload::gallery, GalleryPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client. */
    public static void handle(GalleryPayload payload, IPayloadContext context) {
        GalleryRehearsal.start(payload.middle(), payload.gallery(), false);
    }
}
