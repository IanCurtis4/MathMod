package com.mathmod.block;

import com.mathmod.block.GreatArcBlockEntity.Piece;
import com.mathmod.great.GreatProfile;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A piece of the arc that stands over a great figure. It looks like one bent beam, and in everything else it is the block that
 * it was made of. To take one piece gives all the others back.
 */
public class GreatArcBlock extends BaseEntityBlock {
    public static final MapCodec<GreatArcBlock> CODEC = BlockBehaviour.simpleCodec(GreatArcBlock::new);
    /** Half the width of the beam, in blocks. */
    public static final double HALF = 0.375D;
    /** Boxes to each side of a block that its shape is made of. */
    private static final int BOXES = 8;

    private static final Map<Bend, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    /** What the shape of a piece depends on. */
    private record Bend(GreatProfile profile, GreatProfile.Cell cell) {
    }

    public GreatArcBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GreatArcBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!(level.getBlockEntity(pos) instanceof GreatArcBlockEntity arc) || arc.piece() == null) {
            return Shapes.block();
        }
        Piece piece = arc.piece();
        return SHAPES.computeIfAbsent(new Bend(piece.profile().with(GreatProfile.Drawn.NOTHING), piece.cell()), GreatArcBlock::shape);
    }

    /** The boxes of the block that the beam goes through. */
    private static VoxelShape shape(Bend bend) {
        VoxelShape shape = Shapes.empty();
        double size = 1.0D / BOXES;
        double near = 0.5D - HALF;
        double far = 0.5D + HALF;
        for (int up = 0; up < BOXES; up++) {
            for (int across = 0; across < BOXES; across++) {
                double x = bend.cell().across() - 0.5D + (across + 0.5D) * size;
                double y = bend.cell().up() - 0.5D + (up + 0.5D) * size;
                if (Math.abs(bend.profile().away(x, y)) <= HALF) {
                    double from = across * size;
                    double bottom = up * size;
                    shape = Shapes.joinUnoptimized(shape, bend.profile().alongX() ? Shapes.box(from, bottom, near, from + size, bottom + size, far)
                            : Shapes.box(near, bottom, from, far, bottom + size, from + size), BooleanOp.OR);
                }
            }
        }
        return shape.isEmpty() ? Shapes.block() : shape.optimize();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        GreatArcBlockEntity arc = state.is(newState.getBlock()) ? null : level.getBlockEntity(pos) instanceof GreatArcBlockEntity found ? found : null;
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (arc != null && level instanceof ServerLevel serverLevel) {
            GreatArcs.broken(serverLevel, pos, arc);
        }
    }

    // ---- everything else is as in the block that it was

    private static BlockState block(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof GreatArcBlockEntity arc ? arc.block() : Blocks.STONE.defaultBlockState();
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof GreatArcBlockEntity arc && arc.piece() != null
                ? arc.block().getDrops(params) : List.of();
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return block(level, pos).getDestroyProgress(player, level, pos);
    }

    @Override
    public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return EventHooks.doPlayerHarvestCheck(player, block(level, pos), level, pos);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return block(level, pos).getExplosionResistance(level, pos, explosion);
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return block(level, pos).getSoundType(level, pos, entity);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return block(level, pos).getCloneItemStack(target, level, pos, player);
    }
}
