package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.NetworkBoardScreen;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport;
import com.mathmod.errand.ItemStock;
import com.mathmod.errand.ItemStore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * What changed in the network of a board that is open.
 *
 * @param changes the kinds of items with another number than before. All of them, the first time
 */
public record NetworkBoardPayload(int containerId, State state, List<ItemStock.Kind> changes) implements CustomPacketPayload {
    /** The most errands on a board. */
    public static final int MOST_LINES = 128;
    /** The most liquids on a board. */
    public static final int MOST_TANKED = 64;
    private static final StreamCodec<RegistryFriendlyByteBuf, Mark> WHAT = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Sign.class), Mark::sign,
            ByteBufCodecs.stringUtf8(DrawSignPayload.MAX_MATTER), Mark::matter,
            (sign, matter) -> new Mark(Spot.CENTER, sign, 0, matter));
    private static final StreamCodec<RegistryFriendlyByteBuf, ItemStore.Tanked> TANKED = StreamCodec.composite(
            WHAT, ItemStore.Tanked::what,
            ByteBufCodecs.VAR_LONG, ItemStore.Tanked::amount,
            ByteBufCodecs.VAR_LONG, ItemStore.Tanked::room,
            ItemStore.Tanked::new);
    public static final Type<NetworkBoardPayload> TYPE = new Type<>(MathMod.id("network_board"));

    /**
     * @param lit    false when the center went out while the board was open
     * @param places inventories in the store
     * @param slots  slots in all of them
     * @param used   slots with something
     * @param tanked what the store has that is no item
     */
    public record State(boolean lit, int places, int slots, int used, List<Line> lines, List<ItemStore.Tanked> tanked) {
        private static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, State::lit,
                ByteBufCodecs.VAR_INT, State::places,
                ByteBufCodecs.VAR_INT, State::slots,
                ByteBufCodecs.VAR_INT, State::used,
                Line.STREAM_CODEC.apply(ByteBufCodecs.list(MOST_LINES)), State::lines,
                TANKED.apply(ByteBufCodecs.list(MOST_TANKED)), State::tanked,
                State::new);
    }

    /**
     * One errand.
     *
     * @param brief what it does, in a few words
     * @param words the same, as the drawing itself says it
     * @param sheet true on a sheet, false on the floor around an Anchor
     * @param ordered how many more a player asked it to make, or {@link #NO_ORDERS}
     * @param dots  of its amount, or 0 when nothing there can be changed
     */
    public record Line(BlockPos pos, int index, boolean sheet, Mark what, Component brief, Component words, ErrandReport report, boolean off, int dots, int ordered) {
        /** For what makes nothing. */
        public static final int NO_ORDERS = -1;

        private static final StreamCodec<RegistryFriendlyByteBuf, Line> STREAM_CODEC = StreamCodec.ofMember(Line::write, Line::read);

        private void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeBlockPos(pos);
            buffer.writeVarInt(index);
            buffer.writeBoolean(sheet);
            WHAT.encode(buffer, what);
            ComponentSerialization.STREAM_CODEC.encode(buffer, brief);
            ComponentSerialization.STREAM_CODEC.encode(buffer, words);
            buffer.writeEnum(report.state());
            buffer.writeVarInt(report.number());
            buffer.writeUtf(report.matter());
            buffer.writeBoolean(off);
            buffer.writeVarInt(dots);
            buffer.writeVarInt(ordered + 1);
        }

        private static Line read(RegistryFriendlyByteBuf buffer) {
            return new Line(buffer.readBlockPos(), buffer.readVarInt(), buffer.readBoolean(),
                    WHAT.decode(buffer),
                    ComponentSerialization.STREAM_CODEC.decode(buffer), ComponentSerialization.STREAM_CODEC.decode(buffer),
                    new ErrandReport(buffer.readEnum(ErrandReport.State.class), buffer.readVarInt(), buffer.readUtf()), buffer.readBoolean(), buffer.readVarInt(), buffer.readVarInt() - 1);
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, NetworkBoardPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NetworkBoardPayload::containerId,
            State.STREAM_CODEC, NetworkBoardPayload::state,
            StreamCodec.composite(ItemStack.STREAM_CODEC, ItemStock.Kind::item, ByteBufCodecs.VAR_INT, ItemStock.Kind::count, ItemStock.Kind::new)
                    .apply(ByteBufCodecs.list()), NetworkBoardPayload::changes,
            NetworkBoardPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(NetworkBoardPayload payload, IPayloadContext context) {
        NetworkBoardScreen.update(payload);
    }
}
