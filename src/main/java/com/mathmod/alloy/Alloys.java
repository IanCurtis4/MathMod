package com.mathmod.alloy;

import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.stream.IntStream;

/** Takes an alloy apart again. Eight ingots hold eight parts, and one of them never comes back. */
public final class Alloys {
    private Alloys() {
    }

    /** False also for one that a pedestal has worn, or whose materials are not all in this game any more. */
    public static boolean isIn(ItemStack stack) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        return content != null && !stack.has(ModDataComponents.ALLOY_WORN.get()) && stack.is(ModItems.ALLOY_INGOT.get()) && content.shares().stream().allMatch(share -> BuiltInRegistries.ITEM.containsKey(share.item()));
    }

    /** What eight of these give. The material that there is the most of loses a part. */
    public static List<ItemStack> parts(ItemStack stack) {
        List<AlloyContent.Share> shares = stack.get(ModDataComponents.ALLOY.get()).shares();
        return IntStream.range(0, shares.size()).mapToObj(i -> new ItemStack(BuiltInRegistries.ITEM.get(shares.get(i).item()), shares.get(i).eighths() - (i == 0 ? 1 : 0)))
                .filter(part -> !part.isEmpty()).toList();
    }

    /** The materials that there is enough of in it to count, the largest part first. */
    public static List<Item> main(ItemStack stack) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        return content == null ? List.of() : content.shares().stream().filter(share -> share.eighths() >= Mixture.ASPECT)
                .flatMap(share -> BuiltInRegistries.ITEM.getOptional(share.item()).stream()).toList();
    }

    /** What is left of a catalyst that a pedestal has used up once: nothing, or an alloy with one life less. */
    public static ItemStack worn(ItemStack stack) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        int worn = 1 + stack.getOrDefault(ModDataComponents.ALLOY_WORN.get(), 0);
        if (content == null || worn >= ToolFigures.lives(content.sheet())) {
            return ItemStack.EMPTY;
        }
        ItemStack left = stack.copy();
        left.set(ModDataComponents.ALLOY_WORN.get(), worn);
        return left;
    }
}
