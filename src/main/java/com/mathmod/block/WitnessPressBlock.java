package com.mathmod.block;

import com.mathmod.program.PreparedWitnesses;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.program.ProgramResources;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.registry.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** Turns one item that proofs spend into witnesses of single quantities, with the same total value (E4.6). */
public class WitnessPressBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<WitnessPressBlock> CODEC = simpleCodec(WitnessPressBlock::new);
    /** The plate is lowered for a moment after each item. */
    public static final BooleanProperty PRESSING = BooleanProperty.create("pressing");
    private static final int PRESSING_TICKS = 6;
    private static final VoxelShape BASE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 4.0D, 15.0D);
    private static final VoxelShape FRAME_ALONG_X = Shapes.or(BASE, Block.box(1.0D, 4.0D, 6.0D, 15.0D, 16.0D, 10.0D));
    private static final VoxelShape FRAME_ALONG_Z = Shapes.or(BASE, Block.box(6.0D, 4.0D, 1.0D, 10.0D, 16.0D, 15.0D));

    public WitnessPressBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PRESSING, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PRESSING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? FRAME_ALONG_X : FRAME_ALONG_Z;
    }

    /** Presses one unit. Anything else falls through to {@link #useWithoutItem}. */
    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Map<String, Integer> made = WitnessPressBlockEntity.witnesses(stack);
        if (made.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel serverLevel) {
            press(serverLevel, pos, state, stack);
            // Given out before the item is taken, so they never land in the hand that is still pressing.
            made.forEach((quantity, amount) -> player.getInventory().placeItemBackInInventory(
                    new ItemStack(ModItems.PREPARED_WITNESSES.get(quantity).get(), amount)));
            stack.consume(1, player);
            player.displayClientMessage(Component.translatable("block.mathmod.witness_press.pressed",
                    ProgramMessageComponents.attributes(made)), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Shows and sounds that one of these items is pressed. */
    static void press(ServerLevel level, BlockPos pos, BlockState state, ItemStack stack) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)),
                pos.getX() + 0.5D, pos.getY() + 0.4D, pos.getZ() + 0.5D, 8, 0.15D, 0.05D, 0.15D, 0.05D);
        level.setBlockAndUpdate(pos, state.setValue(PRESSING, true));
        level.scheduleTick(pos, state.getBlock(), PRESSING_TICKS);
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.5F, 1.2F);
    }

    /** Says what the Press takes, or why it refuses the held item. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            var held = ProgramResources.materialsMatching(player.getMainHandItem()).stream().findFirst();
            String reason = held.isEmpty() ? "needs_witness"
                    : PreparedWitnesses.isPrepared(held.get()) ? "already_pressed"
                    : held.get().consumed() ? "foreign" : "catalyst";
            player.displayClientMessage(Component.translatable("block.mathmod.witness_press." + reason), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WitnessPressBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != ModBlockEntities.WITNESS_PRESS.get() ? null : (BlockEntityTicker<T>) (BlockEntityTicker<WitnessPressBlockEntity>)
                (tickLevel, pos, tickState, press) -> WitnessPressBlockEntity.serverTick((ServerLevel) tickLevel, pos, tickState, press);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WitnessPressBlockEntity press) {
            for (int slot = 0; slot < press.items().getSlots(); slot++) {
                popResource(level, pos, press.items().getStackInSlot(slot));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(PRESSING)) {
            level.setBlockAndUpdate(pos, state.setValue(PRESSING, false));
        }
    }
}
