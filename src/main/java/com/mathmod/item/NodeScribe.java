package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.SheetCipher;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.network.OpenNodePayload;
import com.mathmod.place.PlaceValues;
import com.mathmod.program.ChoirCast;
import com.mathmod.ritual.NodeSense;
import com.mathmod.solid.Overhead;
import com.mathmod.solid.Solid;
import com.mathmod.world.OwnWorlds;
import net.minecraft.world.item.BlockItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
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
    public static void draw(ServerPlayer player, BlockPos pos, Sign sign, int dots, String name) {
        // The copy of a Cipher comes on a sheet.
        if (!ChalkItem.mayChalk(player, pos) || !Overhead.takes(sign) || sign == Sign.CIPHER) {
            return;
        }
        RuneAnchorBlockEntity anchor = anchor(player, pos);
        if (anchor == null) {
            ChalkItem.tell(player, "sign_lost");
            return;
        }
        if (sign == Sign.TOWARD && PlaceValues.named(player.serverLevel(), anchor.getBlockPos(), name).isEmpty()) {
            ChalkItem.tell(player, "node_no_point");
            return;
        }
        if (sign == Sign.BLOCK) {
            // What the other hand holds, so that nobody types a name.
            if (!(player.getOffhandItem().getItem() instanceof BlockItem block) || !block.getBlock().defaultBlockState().is(OwnWorlds.GROUND)) {
                ChalkItem.tell(player, "node_no_block");
                return;
            }
            name = BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString();
        }
        Mark mark = new Mark(Spot.CENTER, sign, dots, name);
        SolidPieceBlockEntity.Piece piece = piece(player, pos).piece();
        Mark before = anchor.solid().orElseThrow().marks().get(piece.at());
        // Dots are only a touch of the same chalk.
        if (mark.equals(before) || (before == null || before.sign() != sign) && !ChalkItem.paySymbol(player, ChalkItem.held(player))) {
            return;
        }
        anchor.writeNode(piece.at(), mark);
        player.level().playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    /** A sheet goes on the node, with a Cipher that counts there or, on a closed piece, acts from there. */
    static void sheet(ServerPlayer player, BlockPos pos, ItemStack stack) {
        RuneAnchorBlockEntity anchor = anchor(player, pos);
        Cipher cipher = CipherSheets.on(stack).flatMap(SheetCipher::cipher).orElse(null);
        if (anchor == null) {
            ChalkItem.tell(player, "node_only");
        } else if (cipher == null || !cipher.counts() && !(closed(anchor) && ChoirCast.sings(cipher))) {
            ChalkItem.tell(player, closed(anchor) ? "node_sings" : "node_counts");
        } else if (CipherText.of(cipher).length() > CipherText.MOST_LETTERS) {
            ChalkItem.tell(player, "node_long");
        } else {
            anchor.writeNode(piece(player, pos).piece().at(), new Mark(Spot.CENTER, Sign.CIPHER, 0, CipherText.of(cipher)));
            stack.consume(1, player);
            player.level().playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    /** Only a node of a closed piece is pointed, and has a strength of its own. */
    private static boolean closed(RuneAnchorBlockEntity anchor) {
        return anchor.solid().map(form -> form.reading().solid()).filter(Solid::closed).isPresent();
    }

    /** The plumb line hangs from that node. @return false when nothing there can take it */
    static boolean hang(ServerPlayer player, BlockPos pos) {
        RuneAnchorBlockEntity anchor = anchor(player, pos);
        if (anchor == null) {
            return false;
        }
        boolean found = NodeSense.below(player.serverLevel(), anchor.getBlockPos(), pos).or(() -> NodeSense.signed(player.serverLevel(), anchor.getBlockPos(), pos)).isPresent();
        if (found) {
            anchor.writeNode(piece(player, pos).piece().at(), new Mark(Spot.CENTER, Sign.PLUMB, 0));
            player.level().playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        Component said = Component.translatable("item.mathmod.plumb.node_" + (found ? "hangs" : "nothing"), NodeSense.THREAD);
        Solid solid = anchor.solid().orElseThrow().reading().solid();
        if (solid != null && solid.closed()) {
            double strength = solid.strength(piece(player, pos).piece().at());
            String kind = Math.abs(strength) < 0.05D ? "flat" : strength < 0.0D ? "saddle" : "points";
            Component points = Component.translatable("item.mathmod.plumb.node_" + kind, PlumbItem.points(Math.abs(strength)));
            said = found ? Component.empty().append(said).append(" ").append(points) : points;
        }
        player.displayClientMessage(said, true);
        return true;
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
