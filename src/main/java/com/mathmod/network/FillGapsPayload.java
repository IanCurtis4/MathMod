package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Sign;
import com.mathmod.item.CipherScribe;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** Client to server: the answers for the gaps of the Cipher on an Anchor, in their order. */
public record FillGapsPayload(BlockPos anchor, List<Answer.Symbol> fills) implements CustomPacketPayload {
    public static final Type<FillGapsPayload> TYPE = new Type<>(MathMod.id("fill_gaps"));
    private static final StreamCodec<ByteBuf, Answer.Symbol> FILL = StreamCodec.composite(
            ByteBufCodecs.idMapper(id -> Sign.values()[Math.floorMod(id, Sign.values().length)], Sign::ordinal), Answer.Symbol::sign,
            ByteBufCodecs.VAR_INT.map(dots -> Math.clamp(dots, 0, Mark.MOST_DOTS), dots -> dots), Answer.Symbol::dots,
            ByteBufCodecs.stringUtf8(PlaceGlyph.MOST_LETTERS), Answer.Symbol::matter, Answer.Symbol::new);
    public static final StreamCodec<ByteBuf, FillGapsPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FillGapsPayload::anchor, FILL.apply(ByteBufCodecs.list(CipherLimits.MOST_GAPS_EVER)), FillGapsPayload::fills, FillGapsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FillGapsPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            CipherScribe.fill(player, payload.anchor(), payload.fills());
        }
    }
}
