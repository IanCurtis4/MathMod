package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.tables.Balance;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Server to client: every price and range in force, on login and after the data is loaded again. */
public record BalancePayload(double[] prices, double[] ranges) implements CustomPacketPayload {
    public static final Type<BalancePayload> TYPE = new Type<>(MathMod.id("balance"));
    public static final StreamCodec<ByteBuf, BalancePayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                write(buffer, payload.prices);
                write(buffer, payload.ranges);
            }, buffer -> new BalancePayload(read(buffer, Prices.values().length), read(buffer, Ranges.values().length)));

    public static BalancePayload now() {
        return new BalancePayload(Balance.prices(), Balance.ranges());
    }

    private static void write(ByteBuf buffer, double[] numbers) {
        for (double number : numbers) {
            buffer.writeDouble(number);
        }
    }

    private static double[] read(ByteBuf buffer, int many) {
        double[] numbers = new double[many];
        for (int i = 0; i < many; i++) {
            numbers[i] = buffer.readDouble();
        }
        return numbers;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** In a world of this game the server has already put them in force for both sides. */
    public static void handle(BalancePayload payload, IPayloadContext context) {
        if (ServerLifecycleHooks.getCurrentServer() == null) {
            Balance.publish(payload.prices(), payload.ranges());
        }
    }
}
