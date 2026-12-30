package com.mathmod.block;

import com.mathmod.ritual.PathBook;
import com.mathmod.ritual.PathWords;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Optional;

/** Pressed chalk: a bar or a node of a piece in the air, and of a path that goes through blocks. */
public final class ChalkBarBlock extends Block {
    public ChalkBarBlock(Properties properties) {
        super(properties);
    }

    /** A path tells what arrives here. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            Optional<Component> arrives = PathWords.arrives(serverLevel, pos);
            arrives.ifPresent(line -> player.displayClientMessage(line, true));
            return arrives.isPresent() ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !before.is(this)) {
            PathBook.changed(serverLevel, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !next.is(this)) {
            PathBook.changed(serverLevel, pos);
        }
        super.onRemove(state, level, pos, next, movedByPiston);
    }
}
