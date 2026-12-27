package com.mathmod.seal;

import com.mathmod.item.ItemTooltipStyles;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Optional;

/** A sealed block on its way. It has only a number and a look: what it keeps stays with the world. */
public class SealedBlockItem extends BlockItem {
    public SealedBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            Optional<Component> away = SealWork.away(level, SealedContent.of(context.getItemInHand()).number(), null);
            if (away.isPresent()) {
                if (context.getPlayer() instanceof ServerPlayer player) {
                    player.displayClientMessage(away.get(), true);
                    // The player already saw it go out of the hand.
                    player.inventoryMenu.sendAllDataToRemote();
                }
                return InteractionResult.FAIL;
            }
        }
        return super.place(context);
    }

    @Override
    public Component getName(ItemStack stack) {
        SealedContent content = SealedContent.of(stack);
        return content.shown().isEmpty() ? super.getName(stack) : Component.translatable("block.mathmod.sealed_block.of", content.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        SealedContent content = SealedContent.of(stack);
        if (content.number() == 0) {
            lines.add(ItemTooltipStyles.identity(SealWork.message("empty")));
            return;
        }
        lines.add(ItemTooltipStyles.identity(switch (content.items()) {
            case SealedContent.UNOPENED -> SealWork.message("unopened", content.number());
            case SealedContent.UNCOUNTED -> SealWork.message("uncounted", content.number());
            default -> SealWork.message("items", content.number(), content.items());
        }));
        lines.add(ItemTooltipStyles.primaryAction(SealWork.message("use")));
    }

    /** It waits on the ground for as long as it takes. */
    @Override
    public int getEntityLifespan(ItemStack stack, Level level) {
        return Integer.MAX_VALUE;
    }

    /** Only the void and commands destroy it. */
    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
