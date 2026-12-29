package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.network.OpenNodePayload;
import com.mathmod.solid.Overhead;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

/** Chalk on a node of a piece in the air. */
public final class NodeScribe {
    private NodeScribe() {
    }

    static void use(ServerPlayer player, BlockPos pos, boolean erases) {
        RuneAnchorBlockEntity anchor = anchor(player, pos);
        if (anchor == null) {
            ChalkItem.tell(player, "node_only");
        } else if (!erases) {
            PacketDistributor.sendToPlayer(player, new OpenNodePayload(pos));
        } else if (anchor.solid().orElseThrow().marks().containsKey(piece(player, pos).piece().at())) {
            anchor.writeNode(piece(player, pos).piece().at(), null);
            player.level().playSound(null, pos, SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 0.6F, 1.4F);
        }
    }

    /** What the window asks for. */
    public static void draw(ServerPlayer player, BlockPos pos, Sign sign, int dots) {
        if (!ChalkItem.mayChalk(player, pos) || !Overhead.takes(sign)) {
            return;
        }
        RuneAnchorBlockEntity anchor = anchor(player, pos);
        if (anchor == null) {
            ChalkItem.tell(player, "sign_lost");
            return;
        }
        Mark mark = new Mark(Spot.CENTER, sign, dots);
        SolidPieceBlockEntity.Piece piece = piece(player, pos).piece();
        Mark before = anchor.solid().orElseThrow().marks().get(piece.at());
        // Dots are only a touch of the same chalk.
        if (mark.equals(before) || (before == null || before.sign() != sign) && !ChalkItem.paySymbol(player, ChalkItem.held(player))) {
            return;
        }
        anchor.writeNode(piece.at(), mark);
        player.level().playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    private static SolidPieceBlockEntity piece(ServerPlayer player, BlockPos pos) {
        return (SolidPieceBlockEntity) player.level().getBlockEntity(pos);
    }

    /** The Anchor of the node there, or {@code null} for an edge and for anything else. */
    private static RuneAnchorBlockEntity anchor(ServerPlayer player, BlockPos pos) {
        return player.level().getBlockEntity(pos) instanceof SolidPieceBlockEntity piece && piece.piece() != null && piece.piece().edges().isEmpty()
                && player.level().mayInteract(player, piece.piece().middle(pos)) && player.level().isLoaded(piece.piece().middle(pos))
                && player.level().getBlockEntity(piece.piece().middle(pos)) instanceof RuneAnchorBlockEntity anchor && anchor.solid().isPresent() ? anchor : null;
    }
}
