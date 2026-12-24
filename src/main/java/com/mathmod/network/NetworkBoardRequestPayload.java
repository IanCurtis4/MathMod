package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.screen.NetworkBoardMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * What a player asks for at a board that is open. The server looks at the store again and trusts nothing here.
 *
 * @param kind  the item to take, or an empty stack
 * @param of    where the errand is written, for what is about one
 * @param index which errand of that drawing
 */
public record NetworkBoardRequestPayload(int containerId, NetworkBoardMenu.Request request, ItemStack kind, BlockPos of, int index)
        implements CustomPacketPayload {
    public static final Type<NetworkBoardRequestPayload> TYPE = new Type<>(MathMod.id("network_board_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NetworkBoardRequestPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NetworkBoardRequestPayload::containerId,
            NeoForgeStreamCodecs.enumCodec(NetworkBoardMenu.Request.class), NetworkBoardRequestPayload::request,
            ItemStack.validatedStreamCodec(ItemStack.OPTIONAL_STREAM_CODEC), NetworkBoardRequestPayload::kind,
            BlockPos.STREAM_CODEC, NetworkBoardRequestPayload::of,
            ByteBufCodecs.VAR_INT, NetworkBoardRequestPayload::index,
            NetworkBoardRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(NetworkBoardRequestPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof NetworkBoardMenu menu && menu.containerId == payload.containerId()
                && !context.player().isSpectator() && menu.stillValid(context.player())) {
            menu.ask(payload.request(), payload.kind(), payload.of(), payload.index());
        }
    }
}
