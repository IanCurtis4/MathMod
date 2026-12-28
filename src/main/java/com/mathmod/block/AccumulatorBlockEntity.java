package com.mathmod.block;

import com.mathmod.registry.ModBlockEntities;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Holds energy as a number. A pack may lower the capacity below what is stored, and then it only gives. */
public class AccumulatorBlockEntity extends BlockEntity {
    private static final String ENERGY_TAG = "energy";

    private int stored;
    private final IEnergyStorage energy = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int most, boolean simulate) {
            int taken = Math.clamp(most, 0, Math.max(0, getMaxEnergyStored() - stored));
            if (!simulate) {
                set(stored + taken);
            }
            return taken;
        }

        @Override
        public int extractEnergy(int most, boolean simulate) {
            int given = Math.clamp(most, 0, stored);
            if (!simulate) {
                set(stored - given);
            }
            return given;
        }

        @Override
        public int getEnergyStored() {
            return stored;
        }

        @Override
        public int getMaxEnergyStored() {
            return Ranges.ACCUMULATOR.count();
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };

    public AccumulatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ACCUMULATOR.get(), pos, state);
    }

    public IEnergyStorage energy() {
        return energy;
    }

    /** How full it is, from 0 to so many steps. Anything at all is one step. */
    int filled(int steps) {
        return (int) Math.min(steps, Math.ceilDiv((long) stored * steps, energy.getMaxEnergyStored()));
    }

    private void set(int next) {
        if (next == stored) {
            return;
        }
        int before = filled(15);
        stored = next;
        setChanged();
        if (level != null) {
            BlockState shown = getBlockState().setValue(AccumulatorBlock.FILL, filled(4));
            if (shown != getBlockState()) {
                level.setBlock(worldPosition, shown, 2);
            }
            if (filled(15) != before) {
                level.updateNeighbourForOutputSignal(worldPosition, shown.getBlock());
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stored = Math.max(0, tag.getInt(ENERGY_TAG));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(ENERGY_TAG, stored);
    }
}
