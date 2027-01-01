package com.mathmod.block;

import com.mathmod.drawing.Machine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Optional;

/** A wheel with one hole. A touch on a side turns the hole to there, and one on top moves it away from the middle, or back while sneaking. */
public class HoleWheelBlock extends Block implements TracerPieceBlock {
    public static final IntegerProperty HOLE = IntegerProperty.create("hole", 0, Machine.NOTCHES);
    /** Where the hole is while the crank rests. */
    public static final DirectionProperty SIDE = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);

    public HoleWheelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HOLE, 4).setValue(SIDE, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HOLE, SIDE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public Optional<Machine.Piece> piece(BlockGetter level, BlockPos pos, BlockState state) {
        return Optional.of(new Machine.Wheel(state.getValue(HOLE), switch (state.getValue(SIDE)) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        }));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return TracerPieceBlock.hand(stack, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return TracerPieceBlock.set(level, pos, TracerPieceBlock.onTop(hit)
                ? state.setValue(HOLE, Math.floorMod(state.getValue(HOLE) + (player.isSecondaryUseActive() ? -1 : 1), Machine.NOTCHES + 1))
                : state.setValue(SIDE, hit.getDirection()), player);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(SIDE, rotation.rotate(state.getValue(SIDE)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(SIDE, mirror.mirror(state.getValue(SIDE)));
    }
}
