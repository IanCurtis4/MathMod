package com.mathmod.block;

import com.mathmod.program.PreparedWitnesses;
import com.mathmod.program.ProgramResources;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Prices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.Map;

/** Presses by itself what hoppers and networks put in, one item at a time. A player who presses by hand never waits for it. */
public class WitnessPressBlockEntity extends BlockEntity {
    /** Ticks for one item. */
    private static final int INPUT = 0;
    private static final int OUTPUTS = 9;
    private static final String ITEMS_TAG = "items";

    private final ItemStackHandler items = new ItemStackHandler(1 + OUTPUTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == INPUT && !witnesses(stack).isEmpty();
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    /** The same on every side: things go into the first slot, and come out of the others. */
    private final IItemHandler open = new IItemHandler() {
        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == INPUT ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack);
        }
    };
    private int worked;

    public WitnessPressBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WITNESS_PRESS.get(), pos, state);
    }

    /** What one of these items becomes, by quantity. Empty for what the Press refuses. */
    public static Map<String, Integer> witnesses(ItemStack stack) {
        return ProgramResources.materialsMatching(stack).stream().map(PreparedWitnesses::press)
                .filter(witnesses -> !witnesses.isEmpty()).findFirst().orElse(Map.of());
    }

    public IItemHandler handler() {
        return open;
    }

    ItemStackHandler items() {
        return items;
    }

    static void serverTick(ServerLevel level, BlockPos pos, BlockState state, WitnessPressBlockEntity press) {
        ItemStack stack = press.items.getStackInSlot(INPUT);
        if (stack.isEmpty()) {
            press.worked = 0;
            return;
        }
        if (++press.worked < Prices.PRESS_TICKS.count()) {
            return;
        }
        press.worked = 0;
        Map<String, Integer> made = witnesses(stack);
        if (made.isEmpty() || !press.store(made, true)) {
            return;
        }
        WitnessPressBlock.press(level, pos, state, stack);
        press.store(made, false);
        press.items.setStackInSlot(INPUT, stack.copyWithCount(stack.getCount() - 1));
    }

    /** All of it or nothing. */
    private boolean store(Map<String, Integer> made, boolean simulate) {
        ItemStackHandler room = simulate ? new ItemStackHandler(OUTPUTS) : null;
        for (int slot = 0; simulate && slot < OUTPUTS; slot++) {
            room.setStackInSlot(slot, items.getStackInSlot(INPUT + 1 + slot).copy());
        }
        for (Map.Entry<String, Integer> witness : made.entrySet()) {
            ItemStack stack = new ItemStack(ModItems.PREPARED_WITNESSES.get(witness.getKey()).get(), witness.getValue());
            if (simulate) {
                if (!ItemHandlerHelper.insertItemStacked(room, stack, false).isEmpty()) {
                    return false;
                }
            } else {
                put(stack);
            }
        }
        return true;
    }

    private void put(ItemStack stack) {
        int left = stack.getCount();
        for (int round = 0; round < 2; round++) {
            for (int slot = INPUT + 1; slot <= OUTPUTS && left > 0; slot++) {
                ItemStack there = items.getStackInSlot(slot);
                if (round == 0 ? ItemStack.isSameItemSameComponents(there, stack) : there.isEmpty()) {
                    int part = Math.min(left, stack.getMaxStackSize() - there.getCount());
                    items.setStackInSlot(slot, stack.copyWithCount(there.getCount() + part));
                    left -= part;
                }
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(ITEMS_TAG)) {
            items.deserializeNBT(registries, tag.getCompound(ITEMS_TAG));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(ITEMS_TAG, items.serializeNBT(registries));
    }
}
