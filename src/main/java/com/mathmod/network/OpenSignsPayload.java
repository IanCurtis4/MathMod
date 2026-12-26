package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.SignPaletteScreen;
import com.mathmod.drawing.Spot;
import com.mathmod.item.LaidInstrument;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: chalk was used on a spot of the drawing around an Anchor, or on the Anchor itself, so the player may
 * choose what goes there.
 *
 * @param theorem the ready theorem that the Anchor has now, or nothing. Clients do not know it otherwise
 */
public record OpenSignsPayload(BlockPos anchor, Spot spot, String theorem) implements CustomPacketPayload {
    public static final Type<OpenSignsPayload> TYPE = new Type<>(MathMod.id("open_signs"));
    public static final StreamCodec<ByteBuf, OpenSignsPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenSignsPayload::anchor, LaidInstrument.SPOT, OpenSignsPayload::spot,
            ByteBufCodecs.stringUtf8(InscribeAnchorPayload.MAX_THEOREM), OpenSignsPayload::theorem, OpenSignsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(OpenSignsPayload payload, IPayloadContext context) {
        SignPaletteScreen.open(payload.anchor(), payload.spot(), payload.theorem());
    }
}
