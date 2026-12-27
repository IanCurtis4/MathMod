package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.drawing.HandBonus;
import com.mathmod.drawing.Mark;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: what a figure drawn by hand is worth here, on login and after the data is loaded again. */
public record HandBonusPayload(int dots) implements CustomPacketPayload {
    public static final Type<HandBonusPayload> TYPE = new Type<>(MathMod.id("hand_bonus"));
    public static final StreamCodec<ByteBuf, HandBonusPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(HandBonusPayload::new, HandBonusPayload::dots);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HandBonusPayload payload, IPayloadContext context) {
        HandBonus.publish(new HandBonus(Math.clamp(payload.dots(), 0, Mark.MOST_DOTS)));
    }
}
