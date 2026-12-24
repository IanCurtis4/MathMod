package com.mathmod.errand;

import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.WitnessPedestalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * A side of a block, where an inventory, a tank or a battery may open. A furnace, for one, opens another inventory on each side.
 *
 * @param sheet true when a sheet is stuck there. Only a sheet reaches a Witness Pedestal, so nothing takes a ritual apart by chance
 */
public record ItemPlace(BlockPos pos, Direction side, boolean sheet) {
    public ItemPlace(BlockPos pos, Direction side) {
        this(pos, side, false);
    }

    /** The blocks that touch this one, each on the side that does. */
    public static List<ItemPlace> around(BlockPos pos) {
        return Arrays.stream(Direction.values()).map(way -> new ItemPlace(pos.relative(way), way.getOpposite())).toList();
    }

    /** The inventory on this side, or nothing. */
    public List<IItemHandler> open(Level level) {
        return open(level, List.of(this));
    }

    static List<IItemHandler> open(Level level, List<ItemPlace> places) {
        return places.stream().filter(place -> level.isLoaded(place.pos)).map(place -> place.items(level)).filter(Objects::nonNull).toList();
    }

    @Nullable
    private IItemHandler items(Level level) {
        return sheet && level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal ? pedestal.handler()
                : level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
    }

    /** What holds a substance on these sides. */
    static List<Vessel> vessels(Level level, List<ItemPlace> places, Substance substance) {
        return places.stream().filter(place -> level.isLoaded(place.pos)).map(place -> place.vessel(level, substance)).filter(Objects::nonNull).toList();
    }

    @Nullable
    private Vessel vessel(Level level, Substance substance) {
        return switch (substance) {
            case LIQUID -> {
                IFluidHandler tanks = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
                yield tanks == null ? null : new Vessel.Liquid(tanks);
            }
            case SPARK -> {
                IEnergyStorage battery = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side);
                yield battery == null ? null : new Vessel.Battery(battery);
            }
            case REMAINDER -> level.getBlockEntity(pos) instanceof RemainderCisternBlockEntity cistern ? new Vessel.Cistern(cistern) : null;
        };
    }

    /** True when it can be a part of a store. */
    public boolean holds(Level level) {
        return !open(level).isEmpty() || Arrays.stream(Substance.values()).anyMatch(substance -> !vessels(level, List.of(this), substance).isEmpty());
    }

    /** The most that these inventories could hold. */
    static int room(List<IItemHandler> places) {
        return places.stream().mapToInt(place -> {
            int room = 0;
            for (int slot = 0; slot < place.getSlots(); slot++) {
                room += Math.min(64, place.getSlotLimit(slot));
            }
            return room;
        }).sum();
    }

    /** The same for both halves of a large chest, which are one inventory. */
    BlockPos home(Level level) {
        BlockState state = level.isLoaded(pos) ? level.getBlockState(pos) : null;
        if (state == null || !(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
            return pos;
        }
        BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
        return other.compareTo(pos) < 0 ? other : pos;
    }
}
