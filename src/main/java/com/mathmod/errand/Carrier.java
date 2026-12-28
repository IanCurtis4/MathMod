package com.mathmod.errand;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/**
 * Carries items from some inventories to others. The destination is asked before anything leaves its place, so that nothing
 * is ever on the way.
 */
public final class Carrier {
    /**
     * @param moved how many items changed places
     * @param found true when the source had something to carry
     * @param fits  true when the destination had room for a part of it
     */
    public record Load(int moved, boolean found, boolean fits) {
    }

    private Carrier() {
    }

    /**
     * @param most   how many items at most
     * @param afford how many of so many items can be paid for now, for the whole load
     * @param lost   gets what neither place takes any more, which only happens with an inventory that breaks its word
     */
    public static Load carry(List<IItemHandler> from, List<IItemHandler> to, Predicate<ItemStack> what, int most,
                             IntUnaryOperator afford, Consumer<ItemStack> lost) {
        int moved = 0;
        boolean found = false;
        boolean fits = false;
        for (IItemHandler source : from) {
            for (int slot = 0; slot < source.getSlots() && moved < most; slot++) {
                ItemStack there = source.getStackInSlot(slot);
                if (there.isEmpty() || !what.test(there)) {
                    continue;
                }
                ItemStack offered = source.extractItem(slot, most - moved, true);
                if (offered.isEmpty()) {
                    continue;
                }
                found = true;
                int room = offered.getCount() - insert(to, offered, true).getCount();
                if (room <= 0) {
                    continue;
                }
                fits = true;
                // The whole load is paid for at the end, so what moved before counts too.
                int paid = Math.min(room, afford.applyAsInt(moved + room) - moved);
                if (paid <= 0) {
                    return new Load(moved, true, true);
                }
                ItemStack taken = source.extractItem(slot, paid, false);
                ItemStack left = insert(to, taken, false);
                moved += taken.getCount() - left.getCount();
                if (!left.isEmpty()) {
                    ItemStack homeless = insert(List.of(source), left, false);
                    if (!homeless.isEmpty()) {
                        lost.accept(homeless);
                    }
                } else if (taken.getCount() == offered.getCount() && !source.getStackInSlot(slot).isEmpty()) {
                    // A Chamber has more of it than one stack, and gives one at a time.
                    slot--;
                }
            }
        }
        return new Load(moved, found, fits);
    }

    /** Puts a stack where more of the same is first, and then anywhere. @return what does not fit */
    private static ItemStack insert(List<IItemHandler> to, ItemStack stack, boolean simulate) {
        ItemStack left = stack.copy();
        for (IItemHandler place : to) {
            if (!left.isEmpty() && holds(place, left)) {
                left = fill(place, left, simulate);
            }
        }
        for (IItemHandler place : to) {
            // Those of the first round are full of it by now. In a rehearsal they still look empty, so they are left out.
            if (!left.isEmpty() && (!simulate || !holds(place, left))) {
                left = fill(place, left, simulate);
            }
        }
        return left;
    }

    /** Puts a stack in a store. @return what does not fit */
    public static ItemStack put(List<IItemHandler> to, ItemStack stack) {
        return stack.isEmpty() ? ItemStack.EMPTY : insert(to, stack, false);
    }

    /** How many of a stack would not fit. */
    static int rest(List<IItemHandler> to, ItemStack stack) {
        return insert(to, stack, true).getCount();
    }

    /** True when all of these, each another stack, have a place at once. */
    static boolean fits(List<IItemHandler> to, List<ItemStack> stacks) {
        List<ItemStack> apart = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (rest(to, stack) > 0) {
                return false;
            }
            int beside = 0;
            for (IItemHandler place : to) {
                for (int slot = 0; slot < place.getSlots(); slot++) {
                    if (ItemStack.isSameItemSameComponents(place.getStackInSlot(slot), stack)) {
                        beside += stack.getCount() - place.insertItem(slot, stack, true).getCount();
                    }
                }
            }
            int same = stacks.stream().filter(other -> ItemStack.isSameItemSameComponents(other, stack)).mapToInt(ItemStack::getCount).sum();
            if (beside < same) {
                apart.add(stack);
            }
        }
        // Those that need an empty slot could all be promised the same one.
        return apart.stream().allMatch(stack -> free(to, stack) >= apart.size());
    }

    /** How many empty slots would take all of a stack. */
    static int free(List<IItemHandler> to, ItemStack stack) {
        int free = 0;
        for (IItemHandler place : to) {
            for (int slot = 0; slot < place.getSlots(); slot++) {
                if (place.getStackInSlot(slot).isEmpty() && place.insertItem(slot, stack, true).isEmpty()) {
                    free++;
                }
            }
        }
        return free;
    }

    /** Takes one kind of item from a store, up to a number. */
    public static ItemStack take(List<IItemHandler> from, ItemStack kind, int most) {
        int taken = 0;
        for (IItemHandler place : from) {
            for (int slot = 0; slot < place.getSlots() && taken < most; slot++) {
                if (ItemStack.isSameItemSameComponents(place.getStackInSlot(slot), kind)) {
                    int before;
                    do {
                        before = taken;
                        // A Chamber gives no more than one stack at a time.
                        taken += place.extractItem(slot, most - taken, false).getCount();
                    } while (taken > before && taken < most && !place.getStackInSlot(slot).isEmpty());
                }
            }
        }
        return kind.copyWithCount(taken);
    }

    private static boolean holds(IItemHandler place, ItemStack stack) {
        for (int slot = 0; slot < place.getSlots(); slot++) {
            if (ItemStack.isSameItemSameComponents(place.getStackInSlot(slot), stack)) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack fill(IItemHandler place, ItemStack stack, boolean simulate) {
        ItemStack left = stack;
        for (int round = 0; round < 2; round++) {
            for (int slot = 0; slot < place.getSlots() && !left.isEmpty(); slot++) {
                // First onto what is there, and then into empty slots.
                if (place.getStackInSlot(slot).isEmpty() == (round == 1)) {
                    left = place.insertItem(slot, left, simulate);
                }
            }
        }
        return left;
    }

    public static int count(List<IItemHandler> places, Predicate<ItemStack> what) {
        int count = 0;
        for (IItemHandler place : places) {
            for (int slot = 0; slot < place.getSlots(); slot++) {
                ItemStack stack = place.getStackInSlot(slot);
                if (!stack.isEmpty() && what.test(stack)) {
                    count += stack.getCount();
                }
            }
        }
        return count;
    }
}
