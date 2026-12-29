package com.mathmod.alloy;

import com.mathmod.block.WitnessPedestals;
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
            AlloyTools.tooltip(stack, lines);
            WitnessPedestals.catalyst(stack).ifPresent(found -> {
                int lives = ToolFigures.lives(content.sheet());
                Component item = Alloys.main(stack).stream().filter(part -> WitnessPedestals.catalyst(new ItemStack(part)).filter(found::equals).isPresent()).findFirst().orElse(this).getDescription();
                lines.add(Component.translatable(AlloyWords.KEY + "catalyst", item, lives - stack.getOrDefault(ModDataComponents.ALLOY_WORN.get(), 0), lives).withStyle(ChatFormatting.GRAY));
            });
        }
    }
}
