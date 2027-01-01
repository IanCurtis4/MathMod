package com.mathmod.block;

import com.mathmod.figure.ChalkTrigger;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.InstrumentItem;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ritual.NetworkCenters;
import com.mathmod.ritual.PathBook;
import com.mathmod.ritual.PathWords;
import java.util.Optional;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.item.Items;
import net.minecraft.util.StringRepresentable;
import net.minecraft.tags.FluidTags;
import net.minecraft.sounds.SoundEvent;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;

/**
 * A chalk line on the floor. It joins the lines around it and the Anchors beside it, can be a corner of a figure or,
 * with redstone, a trigger. Rain, water and fire erase it. A waxed one only burns, and can stand in still water.
 */
public class ChalkGlyphBlock extends Block implements LiquidBlockContainer, BucketPickup, EntityBlock {
    public static final MapCodec<ChalkGlyphBlock> CODEC = simpleCodec(ChalkGlyphBlock::new);
    /** One link per side and corner, in the order of {@link Direction8}. */
    public static final List<BooleanProperty> LINKS = Arrays.stream(Direction8.values())
            .map(side -> BooleanProperty.create(side.name().toLowerCase(Locale.ROOT)))
            .toList();
    /** Marked by hand as a corner of the figure around an Anchor. */
    public static final BooleanProperty CORNER = BooleanProperty.create("corner");
    /** Redstone was used on it, so a step on it, or a signal, enacts the Anchors of the line. */
    public static final BooleanProperty TRIGGER = BooleanProperty.create("trigger");
    /** A trigger that gets a signal. Only the moment at which it starts does something. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final EnumProperty<Wax> WAX = EnumProperty.create("wax", Wax.class);
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D);

    /** What chalk a line is made of, and where it is. */
    public enum Wax implements StringRepresentable {
        NONE, DRY,
        /** In a block full of still water. */
        WET;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public ChalkGlyphBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (BooleanProperty link : LINKS) {
            state = state.setValue(link, false);
        }
        registerDefaultState(state.setValue(CORNER, false).setValue(TRIGGER, false).setValue(POWERED, false).setValue(WAX, Wax.NONE));
    }

    @Override
    protected MapCodec<? extends ChalkGlyphBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        LINKS.forEach(builder::add);
        builder.add(CORNER, TRIGGER, POWERED, WAX);
    }

    public static boolean linked(BlockState state, Direction8 side) {
        return state.getValue(LINKS.get(side.ordinal()));
    }

    /** Only what no rain washes off has something to remember. */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(WAX) == Wax.NONE ? null : new ChalkPowderBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof ChalkPowderBlockEntity line) {
            line.drawnWith(stack);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Wax wax = ChalkItem.stays(context.getItemInHand()) ? Wax.DRY : Wax.NONE;
        FluidState liquid = context.getLevel().getFluidState(pos);
        if (!liquid.isEmpty()) {
            if (wax == Wax.NONE || liquid.getType() != Fluids.WATER) {
                return null;
            }
            wax = Wax.WET;
        }
        return link(defaultBlockState().setValue(WAX, wax), context.getLevel(), pos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WAX) == Wax.WET ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    /** Water runs into a plain line, and carries it away. A waxed one lets still water stand over it, and stops what runs. */
    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return !fluid.is(FluidTags.WATER) || state.getValue(WAX) == Wax.NONE || state.getValue(WAX) == Wax.DRY && fluid == Fluids.WATER;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (!canPlaceLiquid(null, level, pos, state, fluid.getType())) {
            return false;
        }
        if (!level.isClientSide()) {
            boolean stays = fluid.is(FluidTags.WATER) && state.getValue(WAX) != Wax.NONE;
            level.setBlock(pos, stays ? state.setValue(WAX, Wax.WET) : fluid.createLegacyBlock(), Block.UPDATE_ALL);
            level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
        }
        return true;
    }

    @Override
    public ItemStack pickupBlock(@Nullable Player player, LevelAccessor level, BlockPos pos, BlockState state) {
        if (state.getValue(WAX) != Wax.WET) {
            return ItemStack.EMPTY;
        }
        level.setBlock(pos, state.setValue(WAX, Wax.DRY), Block.UPDATE_ALL);
        return new ItemStack(Items.WATER_BUCKET);
    }

    @Override
    public Optional<SoundEvent> getPickupSound() {
        return Fluids.WATER.getPickupSound();
    }

    /** A finger does not rub wax off. Chalk does. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(WAX) != Wax.NONE && ChalkItem.held(player).isEmpty() ? 0.0F : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                && Direction.Plane.HORIZONTAL.stream().noneMatch(side -> level.getBlockState(pos.relative(side)).is(BlockTags.FIRE));
    }

    @Override
    protected BlockState updateShape(
            BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WAX) == Wax.WET) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return state.canSurvive(level, pos) ? link(state, level, pos) : Blocks.AIR.defaultBlockState();
    }

    /** Blocks only tell their six neighbours about a change, so the four corners are told here. */
    @Override
    protected void updateIndirectNeighbourShapes(BlockState state, LevelAccessor level, BlockPos pos, int flags, int recursionLeft) {
        for (Direction8 side : Direction8.values()) {
            BlockPos corner = pos.offset(side.getStepX(), 0, side.getStepZ());
            if (isCorner(side) && level.getBlockState(corner).is(this)) {
                Direction toward = side.getStepX() > 0 ? Direction.WEST : Direction.EAST;
                BlockPos between = corner.relative(toward);
                level.neighborShapeChanged(toward, level.getBlockState(between), corner, between, flags, recursionLeft);
            }
        }
        ChalkSurface.tellBends(level, pos, flags, recursionLeft);
    }

    /** A corner is joined only when no line already goes around it, so filled areas do not become a web. */
    BlockState link(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction8 side : Direction8.values()) {
            boolean joined = isCorner(side)
                    ? isLine(level, pos, side.getStepX(), side.getStepZ())
                            && !isLine(level, pos, side.getStepX(), 0) && !isLine(level, pos, 0, side.getStepZ())
                    : isLine(level, pos, side.getStepX(), side.getStepZ())
                            || level.getBlockState(pos.offset(side.getStepX(), 0, side.getStepZ())).is(ModBlocks.RUNE_ANCHOR.get())
                            || !ChalkSurface.bends(level, pos, Direction.DOWN, Direction.fromDelta(side.getStepX(), 0, side.getStepZ())).isEmpty();
            state = state.setValue(LINKS.get(side.ordinal()), joined);
        }
        return state;
    }

    private boolean isLine(BlockGetter level, BlockPos pos, int x, int z) {
        return level.getBlockState(pos.offset(x, 0, z)).is(this);
    }

    private static boolean isCorner(Direction8 side) {
        return side.getStepX() != 0 && side.getStepZ() != 0;
    }

    /** Redstone makes a line a trigger. Used again it spends nothing and tells once more which Anchors the line has. */
    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof InstrumentItem) {
            // It is laid on the line, which then has nothing to tell.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!stack.is(Tags.Items.DUSTS_REDSTONE) || !player.getAbilities().mayBuild) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (!state.getValue(TRIGGER)) {
                // A signal that is already there does not start now.
                level.setBlockAndUpdate(pos, state.setValue(TRIGGER, true).setValue(POWERED, level.hasNeighborSignal(pos)));
                level.playSound(null, pos, SoundEvents.CALCITE_HIT, SoundSource.BLOCKS, 1.0F, 0.8F);
                stack.consume(1, player);
            }
            int anchors = ChalkTrigger.anchors(serverLevel, pos).size();
            // In the chat, where a long line wraps instead of being cut.
            player.displayClientMessage(Component.translatable("block.mathmod.chalk_glyph."
                    + (anchors == 0 ? "trigger_loose" : level.hasNeighborSignal(pos) ? "trigger_powered" : "trigger_joined"), anchors), false);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A line in a network tells the value that it brings. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            Optional<Component> arrives = PathWords.arrives(serverLevel, pos);
            if (arrives.isPresent()) {
                player.displayClientMessage(arrives.get(), true);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            OptionalInt value = NetworkCenters.of(serverLevel, pos).map(center -> center.values().wire(serverLevel, pos)).orElse(OptionalInt.empty());
            if (value.isEmpty()) {
                return InteractionResult.PASS;
            }
            player.displayClientMessage(Component.translatable("block.mathmod.chalk_glyph.value", value.getAsInt()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A network follows its wires again when one of them changes. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !before.is(this)) {
            PathBook.changed(serverLevel, pos);
            NetworkCenters.changed(serverLevel, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !next.is(this)) {
            if (state.getValue(CORNER)) {
                AnchorDrawing.forgetSigns(level, pos);
            }
            PathBook.changed(serverLevel, pos);
            NetworkCenters.changed(serverLevel, pos);
        }
        super.onRemove(state, level, pos, next, movedByPiston);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (state.getValue(TRIGGER) && level instanceof ServerLevel serverLevel && ChalkTrigger.touch(serverLevel, pos, entity)) {
            // Answered between two moves, so that a proof never acts on a creature halfway through its own step.
            level.scheduleTick(pos.immutable(), this, 1);
        }
    }

    /** A signal wakes the line once, when it starts, as one step would. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        if (level instanceof ServerLevel serverLevel && neighborPos.equals(pos.below())) {
            // It may be a node now, or not any more.
            PathBook.changed(serverLevel, pos);
        }
        if (level.isClientSide || !state.getValue(TRIGGER)) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (powered) {
                // Answered at the end of this tick, when no block is in the middle of a change and no creature in the middle of a step.
                level.blockEvent(pos, this, 0, 0);
            }
        }
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        if (level instanceof ServerLevel serverLevel && state.getValue(TRIGGER)) {
            ChalkTrigger.wake(serverLevel, pos);
        }
        // Clients have nothing to do for it.
        return false;
    }

    /** Dust points at a trigger, so that it brings its signal there. */
    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction != null && state.getValue(TRIGGER);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(TRIGGER)) {
            ChalkTrigger.answer(level, pos);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(WAX) == Wax.NONE && level.isRainingAt(pos)) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (int side = 0; side < LINKS.size(); side++) {
            turned = turned.setValue(LINKS.get(rotation.rotate(side, LINKS.size())), state.getValue(LINKS.get(side)));
        }
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState flipped = state;
        for (int side = 0; side < LINKS.size(); side++) {
            flipped = flipped.setValue(LINKS.get(mirror.mirror(side, LINKS.size())), state.getValue(LINKS.get(side)));
        }
        return flipped;
    }
}
