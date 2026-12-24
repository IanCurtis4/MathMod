package com.mathmod.errand;

import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenCustomHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * What a store has, one entry for each kind of item. Items with other data, such as another name, are another kind.
 *
 * @param kinds the number of each kind. The stacks hold one item
 * @param slots how many slots there are
 * @param used  how many of them have something
 */
public record ItemStock(Object2IntMap<ItemStack> kinds, int slots, int used) {
    /** @param count 0 for a kind that is gone */
    public record Kind(ItemStack item, int count) {
    }

    public static ItemStock empty() {
        return new ItemStock(new Object2IntLinkedOpenCustomHashMap<>(ItemStackLinkedSet.TYPE_AND_TAG), 0, 0);
    }

    public static ItemStock of(List<IItemHandler> places) {
        Object2IntMap<ItemStack> kinds = empty().kinds;
        int slots = 0;
        int used = 0;
        for (IItemHandler place : places) {
            slots += place.getSlots();
            for (int slot = 0; slot < place.getSlots(); slot++) {
                ItemStack stack = place.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    used++;
                    int before = kinds.getInt(stack);
                    kinds.put(before == 0 ? stack.copyWithCount(1) : stack, (int) Math.min(Integer.MAX_VALUE, (long) before + stack.getCount()));
                }
            }
        }
        return new ItemStock(kinds, slots, used);
    }

    public long count(Predicate<ItemStack> what) {
        return kinds.object2IntEntrySet().stream().filter(kind -> what.test(kind.getKey())).mapToLong(Object2IntMap.Entry::getIntValue).sum();
    }

    /** What has to be told to someone who knows an earlier stock. */
    public List<Kind> since(ItemStock before) {
        List<Kind> changes = new ArrayList<>();
        kinds.object2IntEntrySet().forEach(kind -> {
            if (before.kinds.getInt(kind.getKey()) != kind.getIntValue()) {
                changes.add(new Kind(kind.getKey(), kind.getIntValue()));
            }
        });
        before.kinds.keySet().stream().filter(kind -> !kinds.containsKey(kind)).forEach(kind -> changes.add(new Kind(kind, 0)));
        return changes;
    }
}
