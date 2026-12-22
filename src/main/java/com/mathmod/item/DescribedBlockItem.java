package com.mathmod.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Block item with one line that says what the block is for: {@code <block key>.tooltip}. */
public class DescribedBlockItem extends BlockItem {
    public DescribedBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(ItemTooltipStyles.identity(Component.translatable(getDescriptionId() + ".tooltip")));
    }
}
