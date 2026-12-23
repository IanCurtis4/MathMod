package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.program.AnchorProgramPreset;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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

import java.util.List;

/** Draws lines on the floor, and inscribes the chosen theorem on an anchor. Sneaking erases either one. */
public class ChalkItem extends ItemNameBlockItem {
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
        if (onLine && context.getClickedFace() == Direction.UP) {
            return InteractionResult.FAIL;
        }
        InteractionResult drawn = place(new BlockPlaceContext(context));
        if (!drawn.consumesAction() && !level.isClientSide && player != null) {
            player.displayClientMessage(Component.translatable("item.mathmod.chalk.draw_hint"), true);
        }
        return drawn;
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
