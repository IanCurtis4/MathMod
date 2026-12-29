package com.mathmod.alloy;

import com.mathmod.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** An ingot of any alloy. Its name and its tooltip say what it is made of, until somebody gives it another name. */
public class AlloyIngotItem extends Item {
    public AlloyIngotItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        return content == null ? super.getName(stack) : AlloyWords.name(content);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        if (content != null) {
            AlloyWords.content(content).forEach(line -> lines.add(line.copy().withStyle(ChatFormatting.GRAY)));
        }
    }
}
