package com.mathmod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Holds one catalyst that serves the proofs cast around it, near a Demonstration Table or a Rune Anchor. */
public class WitnessPedestalBlock extends BaseEntityBlock {
    public static final MapCodec<WitnessPedestalBlock> CODEC = simpleCodec(WitnessPedestalBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 3.0D, 14.0D),
            Block.box(5.0D, 3.0D, 5.0D, 11.0D, 11.0D, 11.0D),
            Block.box(3.0D, 11.0D, 3.0D, 13.0D, 14.0D, 13.0D)
    );

    public WitnessPedestalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal && !pedestal.item().isEmpty() ? 15 : 0;
    }

    /** Places a held catalyst. Anything else falls through to {@link #useWithoutItem}. */
    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal)
                || !pedestal.item().isEmpty() || WitnessPedestals.catalyst(stack).isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            pedestal.setItem(stack.consumeAndReturn(1, player));
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            int reach = WitnessPedestals.reach(level);
            player.displayClientMessage(WitnessPedestals.hasPlace(level, pos)
                    ? Component.translatable("block.mathmod.witness_pedestal.ready", reach)
                    : Component.translatable("block.mathmod.witness_pedestal.no_place", reach).withStyle(ChatFormatting.GOLD), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Takes the catalyst back, or says what an empty pedestal is for. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal) {
            ItemStack held = pedestal.item();
            if (held.isEmpty()) {
                player.displayClientMessage(Component.translatable("block.mathmod.witness_pedestal.needs_catalyst"), true);
            } else {
                pedestal.setItem(ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(held);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), pedestal.item());
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WitnessPedestalBlockEntity(pos, state);
    }
}
