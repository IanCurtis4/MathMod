package com.mathmod.block;

import com.mathmod.ritual.NetworkCenters;
import com.mathmod.screen.NetworkBoardMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** Hangs on a wall and shows the network that it is in: what the store has, and how each drawing goes. */
public class NetworkBoardBlock extends Block {
    /** Away from the wall. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, box(0.0D, 0.0D, 13.0D, 16.0D, 16.0D, 16.0D),
            Direction.SOUTH, box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 3.0D),
            Direction.WEST, box(13.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D),
            Direction.EAST, box(0.0D, 0.0D, 0.0D, 3.0D, 16.0D, 16.0D));

    public NetworkBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** On the wall that was clicked. From above or below, it faces the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        return defaultBlockState().setValue(FACING, side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            if (NetworkCenters.of(serverLevel, pos).isEmpty()) {
                player.displayClientMessage(Component.translatable("block.mathmod.network_board.no_network"), true);
            } else {
                serverPlayer.openMenu(new SimpleMenuProvider(
                        (id, inventory, opener) -> new NetworkBoardMenu(id, inventory, pos),
                        Component.translatable("block.mathmod.network_board")), pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
