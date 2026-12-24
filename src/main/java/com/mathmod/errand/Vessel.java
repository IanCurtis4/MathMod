package com.mathmod.errand;

import com.mathmod.block.RemainderCisternBlockEntity;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;

/** Something that holds a {@link Substance}. Only liquids are of many kinds, so for the others the kind is always empty. */
public interface Vessel {
    /**
     * One tank.
     *
     * @param kind one unit of the liquid in it, or an empty stack
     */
    record Tank(FluidStack kind, int amount, int capacity) {
    }

    List<Tank> tanks();

    /** Takes some out. @return how much */
    int draw(FluidStack kind, int amount, boolean simulate);

    /** Puts some in. @return how much fitted */
    int pour(FluidStack kind, int amount, boolean simulate);

    record Liquid(IFluidHandler handler) implements Vessel {
        @Override
        public List<Tank> tanks() {
            List<Tank> tanks = new ArrayList<>();
            for (int tank = 0; tank < handler.getTanks(); tank++) {
                FluidStack fluid = handler.getFluidInTank(tank);
                tanks.add(new Tank(fluid.isEmpty() ? FluidStack.EMPTY : fluid.copyWithAmount(1), fluid.getAmount(), handler.getTankCapacity(tank)));
            }
            return tanks;
        }

        @Override
        public int draw(FluidStack kind, int amount, boolean simulate) {
            return handler.drain(kind.copyWithAmount(amount), action(simulate)).getAmount();
        }

        @Override
        public int pour(FluidStack kind, int amount, boolean simulate) {
            return handler.fill(kind.copyWithAmount(amount), action(simulate));
        }

        private static IFluidHandler.FluidAction action(boolean simulate) {
            return simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE;
        }
    }

    record Battery(IEnergyStorage storage) implements Vessel {
        @Override
        public List<Tank> tanks() {
            return List.of(new Tank(FluidStack.EMPTY, storage.getEnergyStored(), storage.getMaxEnergyStored()));
        }

        @Override
        public int draw(FluidStack kind, int amount, boolean simulate) {
            return storage.canExtract() ? storage.extractEnergy(amount, simulate) : 0;
        }

        @Override
        public int pour(FluidStack kind, int amount, boolean simulate) {
            return storage.canReceive() ? storage.receiveEnergy(amount, simulate) : 0;
        }
    }

    record Cistern(RemainderCisternBlockEntity cistern) implements Vessel {
        @Override
        public List<Tank> tanks() {
            return List.of(new Tank(FluidStack.EMPTY, cistern.amount(), cistern.amount() + cistern.room()));
        }

        @Override
        public int draw(FluidStack kind, int amount, boolean simulate) {
            int drawn = Math.min(amount, cistern.amount());
            return simulate || cistern.take(drawn) ? drawn : 0;
        }

        @Override
        public int pour(FluidStack kind, int amount, boolean simulate) {
            return simulate ? Math.min(amount, cistern.room()) : cistern.add(amount);
        }
    }
}
