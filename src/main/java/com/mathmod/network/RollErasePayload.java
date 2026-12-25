package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.great.Roll;
import com.mathmod.scene.RitualScenes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Client to server: the owner of a Roll takes a signature away. The server checks who asks. */
public record RollErasePayload(BlockPos pos, UUID person) implements CustomPacketPayload {
    public static final Type<RollErasePayload> TYPE = new Type<>(MathMod.id("roll_erase"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RollErasePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RollErasePayload::pos, UUIDUtil.STREAM_CODEC, RollErasePayload::person, RollErasePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RollErasePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            erase(player, payload.pos(), payload.person());
        }
    }

    /** @return true when the signature is gone */
    public static boolean erase(ServerPlayer player, BlockPos pos, UUID person) {
        if (player.isSpectator() || !RitualScenes.reaches(player, pos) || !(player.serverLevel().getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor)) {
            return false;
        }
        Roll next = anchor.roll().without(person, player.getUUID());
        boolean gone = !next.equals(anchor.roll());
        if (gone) {
            anchor.setRoll(next);
            RitualScenes.send(player, pos, false);
        }
        return gone;
    }
}
