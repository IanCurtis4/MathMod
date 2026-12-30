package com.mathmod.item;

import com.mathmod.ritual.PathWords;
import com.mathmod.alloy.AlloyContent;
import com.mathmod.alloy.AlloyWords;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.item.ItemTooltipStyles;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Map;

/** Chalk with the powder of a block in it. On a path it carries the force farther, and everywhere else it is white chalk. */
public class MineralChalkItem extends ChalkItem {
    public MineralChalkItem(Block line, Properties properties) {
        super(line, ChalkColor.WHITE, false, properties);
    }

    /** The plain one stays the item of a line. */
    @Override
    public void registerBlocks(Map<Block, Item> items, Item item) {
    }

    @Override
    public Component getName(ItemStack stack) {
        AlloyContent alloy = stack.get(ModDataComponents.ALLOY.get());
        return ChalkPowder.in(stack).<Component>map(powder -> Component.translatable(getDescriptionId() + ".of", alloy != null ? AlloyWords.name(alloy)
                : BuiltInRegistries.ITEM.getOptional(powder.item()).map(Item::getDescription).orElseGet(() -> Component.literal(powder.item().toString())))).orElseGet(() -> super.getName(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return ChalkPowder.in(stack).map(ChalkPowder::color).orElseGet(() -> super.getBarColor(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ChalkPowder.in(stack).ifPresent(powder -> {
            lines.add(ItemTooltipStyles.detail(Component.translatable(getDescriptionId() + ".carries", PathWords.number(powder.half()), powder.reach())));
            lines.add(ItemTooltipStyles.detail(Component.translatable(getDescriptionId() + ".stays")));
        });
        super.appendHoverText(stack, context, lines, flag);
    }
}
