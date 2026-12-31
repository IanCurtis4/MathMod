package com.mathmod.block;

import com.mathmod.errand.NetworkWords;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.ritual.NetworkCenters;
import com.mathmod.scene.RitualScenes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** A copy of one errand, stuck on a side of a block. Its "here" is that side. */
public class RitualSheetBlock extends BaseEntityBlock {
    public static final MapCodec<RitualSheetBlock> CODEC = simpleCodec(RitualSheetBlock::new);
    /** Away from the block that it is stuck on. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.UP, Block.box(1.0D, 0.0D, 1.0D, 15.0D, 1.0D, 15.0D),
            Direction.DOWN, Block.box(1.0D, 15.0D, 1.0D, 15.0D, 16.0D, 15.0D),
            Direction.NORTH, Block.box(1.0D, 1.0D, 15.0D, 15.0D, 15.0D, 16.0D),
            Direction.SOUTH, Block.box(1.0D, 1.0D, 0.0D, 15.0D, 15.0D, 1.0D),
            Direction.WEST, Block.box(15.0D, 1.0D, 1.0D, 16.0D, 15.0D, 15.0D),
            Direction.EAST, Block.box(0.0D, 1.0D, 1.0D, 1.0D, 15.0D, 15.0D));

    public RitualSheetBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    /** Any block with a body carries it, because chests and machines often have no firm side. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos under = pos.relative(state.getValue(FACING).getOpposite());
        BlockState carrier = level.getBlockState(under);
        return !(carrier.getBlock() instanceof RitualSheetBlock) && !carrier.getShape(level, under).isEmpty() && !carrier.canBeReplaced();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction way, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return way == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState() : super.updateShape(state, way, other, level, pos, otherPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    /** Says the errand in words, and how it goes. Sneaking, shows the drawing that was copied. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && player.isSecondaryUseActive()) {
            RitualScenes.open(serverPlayer, pos);
        } else if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof RitualSheetBlockEntity sheet) {
            sheet.errand().ifPresent(errand -> {
                player.sendSystemMessage(NetworkWords.errand(errand));
                AnchorCircle.luck(sheet.luck(), 1).forEach(player::sendSystemMessage);
                if (!errand.stores()) {
                    player.sendSystemMessage(NetworkWords.report(serverLevel, pos, 0, errand).line());
                }
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof RitualSheetBlockEntity sheet ? sheet.signalPower() : 0;
    }

    /** Through its own block, like a button. */
    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction == state.getValue(FACING) ? getSignal(state, level, pos, direction) : 0;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof RitualSheetBlockEntity sheet) {
            sheet.rest(level);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        boolean gone = !state.is(newState.getBlock());
        boolean spoke = gone && getSignal(state, level, pos, Direction.UP) > 0;
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (level instanceof ServerLevel serverLevel && gone) {
            if (spoke) {
                level.updateNeighborsAt(pos, this);
                level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), this);
            }
            NetworkCenters.changed(serverLevel, pos);
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RitualSheetBlockEntity(pos, state);
    }
}
