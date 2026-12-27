package com.mathmod.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Supplier;

/** Block item with one line that says what the block is for: {@code <block key>.tooltip}. */
public class DescribedBlockItem extends BlockItem {
    private final Supplier<Object[]> numbers;

    public DescribedBlockItem(Block block, Properties properties) {
        this(block, properties, () -> new Object[0]);
    }

    /** @param numbers what the line quotes, asked for each time, because a data pack may change it */
    public DescribedBlockItem(Block block, Properties properties, Supplier<Object[]> numbers) {
        super(block, properties);
        this.numbers = numbers;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(ItemTooltipStyles.identity(Component.translatable(getDescriptionId() + ".tooltip", numbers.get())));
    }
}
