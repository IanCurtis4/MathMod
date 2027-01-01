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
import com.mathmod.cipher.Cipher;
import com.mathmod.item.HeldButton;
import com.mathmod.program.CipherValues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A plate with a roller on it. A touch moves the roller one notch, or back while sneaking. String ties the roller to its own way,
 * and a sheet with a Cipher from a number to a number cuts the edge of the plate.
 */
public class RollerPlateBlock extends Block implements TracerPieceBlock, EntityBlock {
    /** From -8 to 8, with 8 more. */
    public static final IntegerProperty NOTCH = IntegerProperty.create("notch", 0, 2 * Machine.NOTCHES);
    public static final BooleanProperty TIED = BooleanProperty.create("tied");
    public static final BooleanProperty CUT = BooleanProperty.create("cut");
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);

    public RollerPlateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NOTCH, Machine.NOTCHES + 4).setValue(TIED, false).setValue(CUT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NOTCH, TIED, CUT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RollerPlateBlockEntity(pos, state);
    }

    @Override
    public Optional<Machine.Piece> piece(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.getValue(CUT)) {
            return level.getBlockEntity(pos) instanceof RollerPlateBlockEntity plate ? plate.edge().map(edge -> edge) : Optional.empty();
        }
        return Optional.of(new Machine.Plate(state.getValue(NOTCH) - Machine.NOTCHES, state.getValue(TIED)));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.STRING)) {
            return TracerPieceBlock.hand(stack, hand);
        }
        if (state.getValue(CUT)) {
            TracerPieceBlock.tell(player, "cut_first");
        } else if (TracerPieceBlock.set(level, pos, state.cycle(TIED), player).consumesAction() && !level.isClientSide) {
            if (state.getValue(TIED)) {
                popResource(level, pos, new ItemStack(Items.STRING));
            } else {
                stack.consume(1, player);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Whole again, with the roller where it was.
        return TracerPieceBlock.set(level, pos, state.getValue(CUT) ? state.setValue(CUT, false)
                : state.setValue(NOTCH, Math.floorMod(state.getValue(NOTCH) + (player.isSecondaryUseActive() ? -1 : 1), 2 * Machine.NOTCHES + 1)), player);
    }

    /** Asks the Cipher once for each number, here and now. The sheet stays in the hand. */
    public static void cut(ServerLevel level, BlockPos pos, Player player, Cipher cipher) {
        if (HeldButton.repeats(player) || !player.getAbilities().mayBuild || !level.mayInteract(player, pos)) {
            return;
        }
        if (!cipher.isFunction()) {
            TracerPieceBlock.tell(player, "no_function", cipher.name());
            return;
        }
        List<Integer> heights = new ArrayList<>();
        for (int number = 0; number <= Machine.NOTCHES; number++) {
            heights.add(cipher.of(number, counts -> CipherValues.of(counts, level, pos)));
        }
        BlockState state = level.getBlockState(pos);
        if (state.getValue(TIED)) {
            popResource(level, pos, new ItemStack(Items.STRING));
        }
        level.setBlockAndUpdate(pos, state.setValue(CUT, true).setValue(TIED, false));
        if (level.getBlockEntity(pos) instanceof RollerPlateBlockEntity plate) {
            plate.cut(new Machine.Cam(heights), cipher.name());
        }
        level.playSound(null, pos, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.7F, 1.0F);
        TracerPieceBlock.tell(player, "cut", cipher.name(), com.mathmod.ritual.Tracer.heights(heights));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && state.getValue(TIED)) {
            popResource(level, pos, new ItemStack(Items.STRING));
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
