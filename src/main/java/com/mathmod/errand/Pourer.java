package com.mathmod.errand;

import com.mathmod.errand.Vessel.Tank;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/** Carries what has no pieces from some vessels to others, as {@link Carrier} does with items: the destination is asked first. */
public final class Pourer {
    private Pourer() {
    }

    /** The parameters are those of {@link Carrier#carry}. What a vessel promised and then refuses goes back to its source. */
    public static Carrier.Load carry(List<Vessel> from, List<Vessel> to, Predicate<FluidStack> what, int most, IntUnaryOperator afford) {
        int moved = 0;
        boolean found = false;
        boolean fits = false;
        for (Vessel source : from) {
            for (FluidStack kind : kinds(source, what)) {
                int offered = moved < most ? source.draw(kind, most - moved, true) : 0;
                if (offered <= 0) {
                    continue;
                }
                found = true;
                int room = pour(to, kind, offered, true);
                if (room <= 0) {
                    continue;
                }
                int paid = Math.min(room, afford.applyAsInt(moved + room) - moved);
                if (paid <= 0) {
                    return new Carrier.Load(moved, true, true);
                }
                // A cauldron only gives and takes all at once, so the smaller part is asked for again on both sides.
                int part = source.draw(kind, paid, true);
                if (part <= 0 || pour(to, kind, part, true) < part) {
                    fits |= paid < room;
                    continue;
                }
                fits = true;
                int drawn = source.draw(kind, part, false);
                int poured = pour(to, kind, drawn, false);
                if (poured < drawn) {
                    source.pour(kind, drawn - poured, false);
                }
                moved += poured;
            }
        }
        return new Carrier.Load(moved, found, fits);
    }

    /** What a vessel has, each kind once. */
    private static List<FluidStack> kinds(Vessel vessel, Predicate<FluidStack> what) {
        List<FluidStack> kinds = new ArrayList<>();
        for (Tank tank : vessel.tanks()) {
            if (tank.amount() > 0 && what.test(tank.kind()) && kinds.stream().noneMatch(kind -> same(kind, tank.kind()))) {
                kinds.add(tank.kind());
            }
        }
        return kinds;
    }

    static boolean same(FluidStack one, FluidStack other) {
        return one.isEmpty() ? other.isEmpty() : FluidStack.isSameFluidSameComponents(one, other);
    }

    /** First onto more of the same, and then into what is empty. @return how much fitted */
    private static int pour(List<Vessel> to, FluidStack kind, int amount, boolean simulate) {
        List<Vessel> same = new ArrayList<>();
        List<Vessel> others = new ArrayList<>();
        for (Vessel vessel : to) {
            (vessel.tanks().stream().anyMatch(tank -> tank.amount() > 0 && same(tank.kind(), kind)) ? same : others).add(vessel);
        }
        same.addAll(others);
        int left = amount;
        for (Vessel vessel : same) {
            left -= left > 0 ? vessel.pour(kind, left, simulate) : 0;
        }
        return amount - left;
    }

    public static long count(List<Vessel> vessels, Predicate<FluidStack> what) {
        return vessels.stream().flatMap(vessel -> vessel.tanks().stream())
                .filter(tank -> tank.amount() > 0 && what.test(tank.kind())).mapToLong(Tank::amount).sum();
    }

    /** The most that they could hold. */
    public static long room(List<Vessel> vessels) {
        return vessels.stream().flatMap(vessel -> vessel.tanks().stream()).mapToLong(Tank::capacity).sum();
    }
}
