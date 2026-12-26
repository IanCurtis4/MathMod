package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SheetDrawing;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.errand.NetworkWords;
import com.mathmod.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Optional;

/** Paper that takes the copy of a drawing from an Anchor, and then sticks to any block. */
public class RitualSheetItem extends BlockItem {
    public RitualSheetItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static Optional<Errand> errand(ItemStack stack) {
        return SheetDrawing.errand(stack.getOrDefault(ModDataComponents.SHEET_DRAWING.get(), CustomData.EMPTY));
    }

    /** Before the block answers, because most blocks that a sheet is for open a screen. Sneaking leaves the block the use. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (level.getBlockEntity(context.getClickedPos()) instanceof RuneAnchorBlockEntity anchor) {
            if (!level.isClientSide) {
                player.displayClientMessage(copy(anchor, player, stack), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        return errand(stack).isPresent() ? place(new BlockPlaceContext(context)) : InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (errand(context.getItemInHand()).isEmpty()) {
            if (!context.getLevel().isClientSide && context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(Component.translatable("item.mathmod.ritual_sheet.blank"), true);
            }
            return InteractionResult.FAIL;
        }
        return super.useOn(context);
    }

    /** Copies onto one sheet of the stack. @return what to tell the player */
    private static Component copy(RuneAnchorBlockEntity anchor, Player player, ItemStack stack) {
        NetworkReading reading = anchor.network();
        if (reading.trouble() != null) {
            return NetworkWords.refusal(reading.trouble());
        }
        if (reading.errands().size() != 1) {
            return Component.translatable("item.mathmod.ritual_sheet." + (reading.found() ? "one_only" : "nothing"));
        }
        Errand errand = reading.errands().getFirst();
        if (errand.kind() == Errand.Kind.COUNT && !(errand.result() instanceof Errand.Result.Named)) {
            // Redstone and chalk both start on the floor.
            return Component.translatable("item.mathmod.ritual_sheet.name_only");
        }
        if (errand.gathers()) {
            // Its circle is on the floor.
            return Component.translatable("item.mathmod.ritual_sheet.floor_only");
        }
        ItemStack copy = stack.copyWithCount(1);
        copy.set(ModDataComponents.SHEET_DRAWING.get(), SheetDrawing.save(anchor.drawing()));
        if (!ItemStack.isSameItemSameComponents(copy, stack)) {
            stack.consume(1, player);
            player.getInventory().placeItemBackInInventory(copy);
        }
        anchor.getLevel().playSound(null, anchor.getBlockPos(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.0F);
        return Component.translatable("item.mathmod.ritual_sheet.copied", NetworkWords.errand(errand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Optional<Errand> errand = errand(stack);
        if (errand.isPresent()) {
            lines.add(ItemTooltipStyles.identity(NetworkWords.errand(errand.get())));
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.stick")));
        } else {
            lines.add(ItemTooltipStyles.identity(Component.translatable("item.mathmod.ritual_sheet.tooltip.blank")));
        }
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.copy")));
    }
}
