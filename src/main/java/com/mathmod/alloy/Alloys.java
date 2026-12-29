package com.mathmod.alloy;

import com.mathmod.registry.ModDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.stream.IntStream;

/** Takes an alloy apart again. Eight ingots hold eight parts, and one of them never comes back. */
public final class Alloys {
    private Alloys() {
    }

    /** False also for one whose materials are not all in this game any more. */
    public static boolean isIn(ItemStack stack) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        return content != null && content.shares().stream().allMatch(share -> BuiltInRegistries.ITEM.containsKey(share.item()));
    }

    /** What eight of these give. The material that there is the most of loses a part. */
    public static List<ItemStack> parts(ItemStack stack) {
        List<AlloyContent.Share> shares = stack.get(ModDataComponents.ALLOY.get()).shares();
        return IntStream.range(0, shares.size()).mapToObj(i -> new ItemStack(BuiltInRegistries.ITEM.get(shares.get(i).item()), shares.get(i).eighths() - (i == 0 ? 1 : 0)))
                .filter(part -> !part.isEmpty()).toList();
    }
}
