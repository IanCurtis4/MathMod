package com.mathmod.item;

import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** What is left of a Chamber when its Anchor is broken. It has only a number: the items stay with the world. */
public class SealedChamberItem extends Item {
    public SealedChamberItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(int number) {
        ItemStack stack = new ItemStack(ModItems.SEALED_CHAMBER.get());
        stack.set(ModDataComponents.CHAMBER_NUMBER.get(), number);
        return stack;
    }

    /** 0 for one that a command made. */
    public static int number(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CHAMBER_NUMBER.get(), 0);
    }

    /** It waits on the ground for as long as it takes. */
    @Override
    public int getEntityLifespan(ItemStack stack, Level level) {
        return Integer.MAX_VALUE;
    }

    /** A Chamber in a Chamber would have no end. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(ItemTooltipStyles.identity(Component.translatable("item.mathmod.sealed_chamber.tooltip", number(stack))));
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.sealed_chamber.tooltip.use")));
    }
}
