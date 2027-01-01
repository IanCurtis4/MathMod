package com.mathmod.block;

import com.mathmod.ritual.Tracer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The crank of a Tracer, with its rows of pieces around it and on top. Chalk turns it, and that is in {@code ChalkItem}. */
public class TracerCrankBlock extends Block {
    /** True when it goes half a turn to each side of its rest. */
    public static final BooleanProperty BOTH = BooleanProperty.create("both");
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D), Block.box(6.0D, 8.0D, 6.0D, 10.0D, 16.0D, 10.0D));

    public TracerCrankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BOTH, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BOTH);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return TracerPieceBlock.hand(stack, hand);
    }

    /** Says the machine, and while sneaking changes how far the crank goes. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) {
            InteractionResult set = TracerPieceBlock.set(level, pos, state.cycle(BOTH), player);
            if (set.consumesAction() && !level.isClientSide) {
                TracerPieceBlock.tell(player, state.getValue(BOTH) ? "ahead" : "both");
            }
            return set;
        }
        if (player instanceof ServerPlayer reader) {
            Tracer.describe(reader, pos).forEach(reader::sendSystemMessage);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
