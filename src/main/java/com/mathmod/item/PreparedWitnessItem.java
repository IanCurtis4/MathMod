package com.mathmod.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** One point of one quantity, made at the Witness Press. */
public class PreparedWitnessItem extends Item {
    public PreparedWitnessItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(ItemTooltipStyles.detail(Component.translatable("item.mathmod.prepared_witness.tooltip")));
    }
}
