package com.mathmod.block;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import com.mathmod.item.ChalkItem;
import com.mathmod.registry.ModItems;
import com.mathmod.ritual.PathBook;
import com.mathmod.ritual.PathWords;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A chalk line on a wall or a ceiling. It takes a path on over them, and is no part of any drawing. */
public class SurfaceChalkBlock extends BaseEntityBlock implements LiquidBlockContainer {
    public static final MapCodec<SurfaceChalkBlock> CODEC = simpleCodec(SurfaceChalkBlock::new);
    /** The side of its block on which it lies. A line on a floor is a {@link ChalkGlyphBlock}. */
    public static final DirectionProperty FACE = DirectionProperty.create("face", side -> side != Direction.DOWN);
    /** Where the line goes down into a corner. The block there has its own line on the other side, so this one is drawn on over it. */
    public static final EnumProperty<Reach> REACH = EnumProperty.create("reach", Reach.class);
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.UP, Block.box(0.0D, 15.0D, 0.0D, 16.0D, 16.0D, 16.0D), Direction.NORTH, Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 1.0D),
            Direction.SOUTH, Block.box(0.0D, 0.0D, 15.0D, 16.0D, 16.0D, 16.0D), Direction.WEST, Block.box(0.0D, 0.0D, 0.0D, 1.0D, 16.0D, 16.0D),
            Direction.EAST, Block.box(15.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D));

    /** One of the four ways, in the order of {@link ChalkSurface#ways}. Between two corners only the first is drawn. */
    public enum Reach implements StringRepresentable {
        NONE, NORTH, EAST, SOUTH, WEST;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public SurfaceChalkBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(FACE, Direction.NORTH).setValue(REACH, Reach.NONE);
        for (var link : ChalkGlyphBlock.LINKS) {
            state = state.setValue(link, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, REACH);
        ChalkGlyphBlock.LINKS.forEach(builder::add);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** The line that chalk would draw on this side of the block, or nothing where it cannot stay. */
    public static Optional<BlockState> on(BlockState plain, LevelReader level, BlockPos pos, Direction face) {
        if (face == Direction.DOWN || !level.getFluidState(pos).isEmpty()) {
            return Optional.empty();
        }
        BlockState state = plain.setValue(FACE, face);
        return state.canSurvive(level, pos) ? Optional.of(link(state, level, pos)) : Optional.empty();
    }

    /** As on a floor, a corner is joined only when no line already goes around it. */
    static BlockState link(BlockState state, BlockGetter level, BlockPos pos) {
        Direction face = state.getValue(FACE);
        List<Direction> ways = ChalkSurface.ways(face);
        BlockState linked = state.setValue(REACH, Reach.NONE);
        for (int side = 0; side < ways.size(); side++) {
            Direction way = ways.get(side);
            Direction next = ways.get((side + 1) % ways.size());
            boolean here = lies(level, pos.relative(way), face);
            if (linked.getValue(REACH) == Reach.NONE && lies(level, pos.relative(way), way)) {
                linked = linked.setValue(REACH, Reach.values()[side + 1]);
            }
            linked = linked.setValue(ChalkGlyphBlock.LINKS.get(2 * side), here || !ChalkSurface.bends(level, pos, face, way).isEmpty())
                    .setValue(ChalkGlyphBlock.LINKS.get(2 * side + 1), !here && !lies(level, pos.relative(next), face) && lies(level, pos.relative(way).relative(next), face));
        }
        return linked;
    }

    private static boolean lies(BlockGetter level, BlockPos pos, Direction face) {
        return ChalkSurface.face(level.getBlockState(pos)) == face;
    }

    /** The place that one of the eight links leads to in the same plane. */
    static BlockPos beside(BlockPos pos, Direction face, Direction8 side) {
        List<Direction> ways = ChalkSurface.ways(face);
        BlockPos first = pos.relative(ways.get(side.ordinal() / 2));
        return side.ordinal() % 2 == 0 ? first : first.relative(ways.get((side.ordinal() / 2 + 1) % ways.size()));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(FACE);
        BlockPos ground = pos.relative(face);
        return level.getBlockState(ground).isFaceSturdy(level, ground, face.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.canSurvive(level, pos) ? link(state, level, pos) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void updateIndirectNeighbourShapes(BlockState state, LevelAccessor level, BlockPos pos, int flags, int recursionLeft) {
        ChalkSurface.tellBends(level, pos, flags, recursionLeft);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChalkPowderBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof ChalkPowderBlockEntity line) {
            line.drawnWith(stack);
        }
    }

    /** True when neither rain nor a finger takes it away. */
    private static boolean stays(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ChalkPowderBlockEntity line && (line.waxed() || line.powder().isPresent());
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return stays(level, pos) && ChalkItem.held(player).isEmpty() ? 0.0F : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isRainingAt(pos) && !stays(level, pos)) {
            level.removeBlock(pos, false);
        }
    }

    /** Water carries plain chalk away, and stops at any other. */
    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return !stays(level, pos);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (stays(level, pos)) {
            return false;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, fluid.createLegacyBlock(), Block.UPDATE_ALL);
            level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
        }
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            Optional<Component> arrives = PathWords.arrives(serverLevel, pos);
            if (arrives.isEmpty()) {
                return InteractionResult.PASS;
            }
            player.displayClientMessage(arrives.get(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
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

    /** What it is drawn on may be a node now, or not any more. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        if (level instanceof ServerLevel serverLevel && neighborPos.equals(pos.relative(state.getValue(FACE)))) {
            PathBook.changed(serverLevel, pos);
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(ModItems.CHALK.get());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACE));
    }

    /** Its links are found again where it stands. */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACE, rotation.rotate(state.getValue(FACE)));
    }
}
