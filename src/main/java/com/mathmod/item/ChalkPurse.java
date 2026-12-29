package com.mathmod.item;

import com.mathmod.registry.ModDataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** All the chalk that a player carries: what lies in the inventory, and then what is in a case. */
public final class ChalkPurse {
    private ChalkPurse() {
    }

    public static int count(Player player, Item kind) {
        return player.getInventory().countItem(kind) + cases(player).stream().mapToInt(chalk -> ChalkCaseItem.store(chalk).count(kind)).sum();
    }

    /** Takes this much, which has to be there. */
    public static void take(Player player, Item kind, int amount) {
        // With 0 it would only count.
        int left = amount <= 0 ? 0 : amount - player.getInventory().clearOrCountMatchingItems(item -> item.is(kind), amount, player.inventoryMenu.getCraftSlots());
        for (ItemStack box : cases(player)) {
            int taken = Math.min(left, ChalkCaseItem.store(box).count(kind));
            if (taken > 0) {
                box.set(ModDataComponents.CHALK_STORE.get(), ChalkCaseItem.store(box).with((ChalkItem) kind, -taken));
                left -= taken;
            }
        }
    }

    /** Those that work for this player. */
    private static List<ItemStack> cases(Player player) {
        List<ItemStack> cases = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.getItem() instanceof ChalkCaseItem box && box.isLearned(player)) {
                cases.add(stack);
            }
        }
        return cases;
    }
}
