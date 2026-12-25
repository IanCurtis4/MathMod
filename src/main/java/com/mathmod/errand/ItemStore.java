package com.mathmod.errand;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** The inventories, tanks and batteries that belong to a network. Errands bring things there and take them from there. */
public record ItemStore(List<ItemPlace> places) {
    public static final ItemStore EMPTY = new ItemStore(List.of());

    public ItemStore {
        places = List.copyOf(places);
    }

    /** One place for each inventory, the first that names it. */
    public static ItemStore of(Level level, List<ItemPlace> places) {
        Set<BlockPos> homes = new HashSet<>();
        return new ItemStore(places.stream().filter(place -> homes.add(place.home(level))).toList());
    }

    boolean has(Level level, ItemPlace place) {
        BlockPos home = place.home(level);
        return places.stream().anyMatch(kept -> kept.home(level).equals(home));
    }

    /** The nearest place that has something, or else the nearest one. */
    public Optional<BlockPos> nearest(Level level, BlockPos to, Mark what) {
        Substance substance = Substance.of(what);
        Predicate<ItemStack> right = ErrandPost.matter(what);
        List<ItemPlace> near = places.stream().filter(place -> level.isLoaded(place.pos())
                && !(substance == null ? place.open(level) : ItemPlace.vessels(level, List.of(place), substance)).isEmpty())
                .sorted(Comparator.comparingDouble(place -> place.pos().distSqr(to))).toList();
        return near.stream().filter(place -> substance == null ? Carrier.count(place.open(level), right) > 0
                        : Pourer.count(ItemPlace.vessels(level, List.of(place), substance), ErrandPost.fluid(what)) > 0).findFirst()
                .or(() -> near.stream().findFirst()).map(ItemPlace::pos);
    }

    public List<IItemHandler> open(Level level) {
        return ItemPlace.open(level, places);
    }

    List<Vessel> vessels(Level level, Substance substance) {
        return ItemPlace.vessels(level, places, substance);
    }

    /** How much of something the store has. @param stock its items, only asked for when it is about them */
    public long count(Level level, Mark what, Supplier<ItemStock> stock) {
        Substance substance = Substance.of(what);
        return substance == null ? stock.get().count(ErrandPost.matter(what)) : Pourer.count(vessels(level, substance), ErrandPost.fluid(what));
    }

    /**
     * Everything it has that is not an item.
     *
     * @param what one symbol for each liquid, and one for energy and for Remainder
     * @param room of all the tanks where it is, together
     */
    public record Tanked(Mark what, long amount, long room) {
    }

    public List<Tanked> tanked(Level level) {
        List<Tanked> all = new ArrayList<>();
        for (Substance substance : Substance.values()) {
            Map<Mark, long[]> kinds = new LinkedHashMap<>();
            for (Vessel vessel : vessels(level, substance)) {
                for (Vessel.Tank tank : vessel.tanks()) {
                    if (substance != Substance.LIQUID || tank.amount() > 0) {
                        String id = substance == Substance.LIQUID ? BuiltInRegistries.FLUID.getKey(tank.kind().getFluid()).toString() : "";
                        long[] sum = kinds.computeIfAbsent(new Mark(Spot.CENTER, Sign.valueOf(substance.name()), 0, id), any -> new long[2]);
                        sum[0] += tank.amount();
                        sum[1] += tank.capacity();
                    }
                }
            }
            kinds.forEach((what, sum) -> all.add(new Tanked(what, sum[0], sum[1])));
        }
        return all;
    }
}
