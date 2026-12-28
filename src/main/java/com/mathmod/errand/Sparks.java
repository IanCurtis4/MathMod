package com.mathmod.errand;

import com.mathmod.block.AccumulatorBlockEntity;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.ritual.NetworkCenters;
import com.mathmod.tables.Prices;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The energy that a figure in the chalk of Energy can be paid with: Accumulators as near as a Cistern would have to be, the
 * nearest first, and then all that the network of the place holds. Energy is Energy already, so it pays for nothing else.
 */
public final class Sparks {
    private final List<Vessel> batteries;

    private Sparks(List<Vessel> batteries) {
        this.batteries = batteries;
    }

    /** In loaded chunks only. */
    public static Sparks near(ServerLevel level, BlockPos anchor) {
        int reach = RemainderCisternBlockEntity.reach(level);
        List<AccumulatorBlockEntity> beside = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(anchor.offset(-reach, -reach, -reach), anchor.offset(reach, reach, reach))) {
            if (level.isLoaded(pos) && level.getBlockState(pos).hasBlockEntity() && level.getBlockEntity(pos) instanceof AccumulatorBlockEntity accumulator) {
                beside.add(accumulator);
            }
        }
        beside.sort(Comparator.comparingDouble(accumulator -> accumulator.getBlockPos().distSqr(anchor)));
        List<Vessel> batteries = new ArrayList<>(beside.stream().map(accumulator -> new Vessel.Battery(accumulator.energy())).toList());
        NetworkCenters.of(level, anchor).ifPresent(center -> batteries.addAll(center.store().vessels(level, Substance.SPARK)));
        // One that stands beside the Anchor may belong to the network too.
        return new Sparks(batteries.stream().distinct().toList());
    }

    /** The points that it pays now. */
    public int points() {
        return (int) Math.min(Integer.MAX_VALUE, Pourer.count(batteries, any -> true) / Prices.SPARK_POINT.count());
    }

    /** @return false when a battery did not give what it has, and then nothing is gone */
    public boolean spend(int points, boolean simulate) {
        return points == 0 || Refiner.burn(batteries, Math.multiplyExact(points, Prices.SPARK_POINT.count()), simulate);
    }
}
