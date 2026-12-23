package com.mathmod.block;

import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Slow Remainder generator. A comparator reads the local field strength. */
public class GnomonBlock extends BaseEntityBlock {
    public static final MapCodec<GnomonBlock> CODEC = simpleCodec(GnomonBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0D, 0.0D, 1.0D, 15.0D, 3.0D, 15.0D), Block.box(7.0D, 3.0D, 7.0D, 9.0D, 15.0D, 9.0D));

    public GnomonBlock(Properties properties) {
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
        return level.getBlockEntity(pos) instanceof GnomonBlockEntity gnomon ? gnomon.lastStrength() : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof GnomonBlockEntity gnomon) {
            player.displayClientMessage(Component.translatable(
                    gnomon.cistern(serverLevel).isPresent()
                            ? "block.mathmod.gnomon.status"
                            : "block.mathmod.gnomon.status_no_cistern",
                    ProgramMessageComponents.number(RemainderSettings.current().unitsPerHour(gnomon.strength(serverLevel))),
                    serverLevel.getChunkAt(pos).getData(ModAttachments.GNOMON_CLOCK).percent(),
                    RemainderCisternBlockEntity.reach(serverLevel)
            ), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GnomonBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.GNOMON.get(),
                (tickLevel, pos, tickState, gnomon) -> GnomonBlockEntity.serverTick((ServerLevel) tickLevel, pos, gnomon));
    }
}
