package com.mathmod.item;

import com.mathmod.ritual.PathWords;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** A bar that says of what material its chalk is, and how far a force goes in it. */
public class MineralBarItem extends DescribedBlockItem {
    public MineralBarItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return ChalkPowder.in(stack).<Component>map(powder -> Component.translatable(getDescriptionId() + ".of",
                BuiltInRegistries.ITEM.getOptional(powder.item()).map(Item::getDescription).orElseGet(() -> Component.literal(powder.item().toString())))).orElseGet(() -> super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        ChalkPowder.in(stack).ifPresent(powder -> lines.add(ItemTooltipStyles.detail(Component.translatable("item.mathmod.mineral_chalk.carries", PathWords.number(powder.half()), powder.reach()))));
    }
}
