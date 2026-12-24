package com.mathmod.block;

import com.mathmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** One item, sent to clients so they can draw it and predict costs. Hoppers cannot reach it, and a ritual sheet can. */
public class WitnessPedestalBlockEntity extends BlockEntity {
    private static final String ITEM_TAG = "witness";

    private ItemStack item = ItemStack.EMPTY;

    public WitnessPedestalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WITNESS_PEDESTAL.get(), pos, state);
    }

    public ItemStack item() {
        return item;
    }

    public void setItem(ItemStack next) {
        item = next;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    /** The one item, for a sheet that is stuck on the pedestal. */
    public IItemHandler handler() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 1;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return item;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (stack.isEmpty() || !item.isEmpty()) {
                    return stack;
                }
                if (!simulate) {
                    setItem(stack.copyWithCount(1));
                }
                return stack.copyWithCount(stack.getCount() - 1);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                ItemStack taken = amount > 0 ? item.copy() : ItemStack.EMPTY;
                if (!simulate && !taken.isEmpty()) {
                    setItem(ItemStack.EMPTY);
                }
                return taken;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return true;
            }
        };
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        item = ItemStack.parseOptional(registries, tag.getCompound(ITEM_TAG));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!item.isEmpty()) {
            tag.put(ITEM_TAG, item.save(registries));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
