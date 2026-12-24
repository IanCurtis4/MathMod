package com.mathmod.errand;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The inventories that belong to a network. Errands bring things there and take them from there. */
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

    public List<IItemHandler> open(Level level) {
        return ItemPlace.open(level, places);
    }
}
