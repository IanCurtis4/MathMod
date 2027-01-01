package com.mathmod.block;

import com.mathmod.drawing.Machine;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Optional;

/** A piece in a row of a Tracer. An empty hand sets it, and a hand with a block puts the next piece beside it. */
public interface TracerPieceBlock {
    /** What it does there, or nothing when it is not known yet. */
    Optional<Machine.Piece> piece(BlockGetter level, BlockPos pos, BlockState state);

    /** Only an empty hand sets a piece. */
    static ItemInteractionResult hand(ItemStack stack, InteractionHand hand) {
        return stack.isEmpty() && hand == InteractionHand.MAIN_HAND ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** Sets it, and says above the hotbar what it does now. */
    static InteractionResult set(Level level, BlockPos pos, BlockState next, Player player) {
        if (!player.getAbilities().mayBuild || !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, next);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.7F, 1.2F);
            if (next.getBlock() instanceof TracerPieceBlock block) {
                block.piece(level, pos, next).ifPresent(piece -> player.displayClientMessage(com.mathmod.ritual.Tracer.words(piece), true));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static void tell(Player player, String message, Object... arguments) {
        player.displayClientMessage(Component.translatable(com.mathmod.ritual.Tracer.KEY + message, arguments), true);
    }

    /** The height of the place that was touched, from 0 to 1. */
    static boolean onTop(BlockHitResult hit) {
        return hit.getDirection().getAxis().isVertical();
    }
}
