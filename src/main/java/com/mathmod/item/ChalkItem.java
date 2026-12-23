package com.mathmod.item;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.program.AnchorProgramPreset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Draws lines on the floor, marks their corners, and inscribes the chosen theorem on an anchor. Sneaking erases. */
public class ChalkItem extends ItemNameBlockItem {
    /** Holding the button repeats the use every 4 ticks. */
    private static final int HELD_TICKS = 5;
    private static final Map<Player, Long> LAST_USE = new WeakHashMap<>();

    public ChalkItem(Block line, Properties properties) {
        super(line, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!level.isClientSide) {
            AnchorProgramPreset nextPreset = ChalkPresetStorage.cycle(stack);
            player.displayClientMessage(Component.translatable(
                    "item.mathmod.chalk.mode_changed",
                    Component.translatable(nextPreset.displayNameKey())
            ), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** A refused use returns FAIL, because PASS would go on to change the theorem in the air. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (level.getBlockEntity(context.getClickedPos()) instanceof RuneAnchorBlockEntity anchor) {
            if (!level.isClientSide && player != null) {
                inscribeOrErase(anchor, player, context.getItemInHand());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        boolean onLine = level.getBlockState(context.getClickedPos()).is(getBlock());
        if (context.isSecondaryUseActive()) {
            if (!onLine) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                level.destroyBlock(context.getClickedPos(), false, player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        boolean held = !level.isClientSide && player != null && held(player);
        if (onLine && context.getClickedFace() == Direction.UP) {
            if (held) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                markCorner(level, context.getClickedPos(), player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        InteractionResult drawn = place(new BlockPlaceContext(context));
        if (!drawn.consumesAction() && !level.isClientSide && player != null) {
            player.displayClientMessage(Component.translatable("item.mathmod.chalk.draw_hint"), true);
        }
        return drawn;
    }

    /** True while the button stays down, so that drawing a line does not also mark its blocks as corners. */
    private static boolean held(Player player) {
        long now = player.level().getGameTime();
        Long last = LAST_USE.put(player, now);
        return last != null && now >= last && now - last <= HELD_TICKS;
    }

    private static void markCorner(Level level, BlockPos pos, Player player) {
        BlockState marked = level.getBlockState(pos).cycle(ChalkGlyphBlock.CORNER);
        level.setBlockAndUpdate(pos, marked);
        level.playSound(null, pos, SoundEvents.CALCITE_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
        if (player != null) {
            player.displayClientMessage(Component.translatable(marked.getValue(ChalkGlyphBlock.CORNER)
                    ? "item.mathmod.chalk.corner_marked" : "item.mathmod.chalk.corner_cleared"), true);
        }
    }

    private static void inscribeOrErase(RuneAnchorBlockEntity anchor, Player player, ItemStack stack) {
        String messageKey;
        if (player.isSecondaryUseActive()) {
            messageKey = anchor.clearProgram() ? "item.mathmod.chalk.anchor_cleared" : "item.mathmod.chalk.anchor_clear_empty";
        } else {
            AnchorProgramPreset preset = ChalkPresetStorage.get(stack);
            messageKey = anchor.setProgram(preset) ? preset.saveMessageKey() : "item.mathmod.chalk.anchor_invalid";
        }
        player.displayClientMessage(Component.translatable(messageKey), true);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            List<Component> tooltipComponents,
            TooltipFlag tooltipFlag
    ) {
        AnchorProgramPreset preset = ChalkPresetStorage.get(stack);
        tooltipComponents.add(ItemTooltipStyles.identity(Component.translatable(
                "item.mathmod.chalk.tooltip.mode",
                Component.translatable(preset.displayNameKey())
        )));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.draw")
        ));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.mark")
        ));
        tooltipComponents.add(ItemTooltipStyles.secondaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.cycle")
        ));
        tooltipComponents.add(ItemTooltipStyles.primaryAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.inscribe")
        ));
        tooltipComponents.add(ItemTooltipStyles.destructiveAction(
                Component.translatable("item.mathmod.chalk.tooltip.action.erase")
        ));
    }
}
