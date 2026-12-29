package com.mathmod.errand;

import com.mathmod.MathMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;
import java.util.function.Consumer;

/** Finds heat in a store: fuel, or else energy in batteries. */
public final class Burner {
    static final TagKey<Item> FUEL = TagKey.create(Registries.ITEM, MathMod.id("disc_fuel"));

    private Burner() {
    }

    /**
     * @param lost gets fuel that has no way back, which only happens with an inventory that breaks its word
     * @return false when there is not enough, and then nothing is gone
     */
    public static boolean burn(Level level, ItemStore store, int fuel, int energy, boolean simulate, Consumer<ItemStack> lost) {
        List<IItemHandler> inventories = store.open(level);
        ItemStock stock = ItemStock.of(inventories);
        ItemStack kind = stock.kinds().keySet().stream().filter(stack -> stack.is(FUEL) && stock.kinds().getInt(stack) >= fuel).findFirst().orElse(null);
        if (kind == null) {
            List<Vessel> batteries = store.vessels(level, Substance.SPARK);
            return Refiner.burn(batteries, energy, true) && (simulate || Refiner.burn(batteries, energy, false));
        }
        if (simulate) {
            return true;
        }
        ItemStack burnt = Carrier.take(inventories, kind, fuel);
        if (burnt.getCount() >= fuel) {
            return true;
        }
        ItemStack left = Carrier.put(inventories, burnt);
        if (!left.isEmpty()) {
            lost.accept(left);
        }
        return false;
    }
}
