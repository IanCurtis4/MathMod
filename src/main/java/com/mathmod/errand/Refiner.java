package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.alloy.Alloys;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Parts raw matter and its entropy: what a furnace would make of 8, and more for each eighth of entropy in the disc. What was taken
 * away does not vanish, so each batch also leaves dregs. A batch happens as a whole or not at all.
 *
 * @param times how many times the Remainder of chalk it costs
 */
record Refiner(Level level, ItemStore store, Purse purse, Consumer<ItemStack> lost, int times) {
    /** Raw items in one batch, as many as eighths in the disc. */
    static final int BATCH = 8;
    /** Raw matter that a pack keeps out, such as one that something makes out of ingots again. */
    private static final TagKey<Item> NOT_PURIFIED = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, "not_purified"));

    ErrandReport part(Errand errand) {
        int most = Ranges.DISC_ORDER.count();
        if (errand.order() > most) {
            return new ErrandReport(State.TOO_PURE, most);
        }
        List<IItemHandler> inventories = store.open(level);
        ItemStock stock = ItemStock.of(inventories);
        Predicate<ItemStack> what = ErrandPost.matter(errand.what());
        List<ItemStack> named = stock.kinds().keySet().stream().filter(what).toList();
        if (named.isEmpty()) {
            return ErrandReport.missing(errand.what().matter());
        }
        // The kind that there is the most of, so that a group takes turns.
        ItemStack raw = named.stream().filter(kind -> result(level, kind).isPresent() || Alloys.isIn(kind)).max(Comparator.comparingInt(stock.kinds()::getInt)).orElse(null);
        if (raw == null) {
            return ErrandReport.of(State.NOT_RAW);
        }
        if (stock.kinds().getInt(raw) < BATCH) {
            return new ErrandReport(State.TOO_FEW, stock.kinds().getInt(raw));
        }
        int remainder = Prices.DISC_REMAINDER.count() * errand.order() * errand.order() * times;
        if (!purse.covers(remainder)) {
            return new ErrandReport(State.NO_ORDER, remainder);
        }
        List<ItemStack> out = new ArrayList<>(Alloys.isIn(raw) ? Alloys.parts(raw) : more(result(level, raw).orElseThrow(), errand.order()));
        int made = out.stream().mapToInt(ItemStack::getCount).sum();
        out.add(new ItemStack(ModItems.DREGS.get()));
        // Everything is asked for a place before anything is taken.
        if (!Carrier.fits(inventories, out)) {
            return ErrandReport.of(State.NO_ROOM);
        }
        ItemStack fuel = stock.kinds().keySet().stream().filter(kind -> kind.is(Burner.FUEL) && stock.kinds().getInt(kind) >= Prices.DISC_FUEL.count()).findFirst().orElse(null);
        List<Vessel> batteries = fuel == null ? store.vessels(level, Substance.SPARK) : List.of();
        if (fuel == null && !burn(batteries, Prices.DISC_ENERGY.count(), true)) {
            return ErrandReport.of(State.NO_HEAT);
        }
        ItemStack taken = Carrier.take(inventories, raw, BATCH);
        ItemStack burnt = fuel == null ? ItemStack.EMPTY : Carrier.take(inventories, fuel, Prices.DISC_FUEL.count());
        if (taken.getCount() < BATCH || (fuel == null ? !burn(batteries, Prices.DISC_ENERGY.count(), false) : burnt.getCount() < Prices.DISC_FUEL.count())) {
            // An inventory showed what it does not give. Everything goes back.
            put(inventories, taken);
            put(inventories, burnt);
            return ErrandReport.missing(errand.what().matter());
        }
        purse.pay(remainder);
        out.forEach(stack -> put(inventories, stack));
        return new ErrandReport(State.PARTED, made);
    }

    private static List<ItemStack> more(ItemStack one, int order) {
        List<ItemStack> out = new ArrayList<>();
        for (int left = one.getCount() * (BATCH + order * Ranges.DISC_MORE.count()); left > 0; left -= one.getMaxStackSize()) {
            out.add(one.copyWithCount(Math.min(left, one.getMaxStackSize())));
        }
        return out;
    }

    private void put(List<IItemHandler> inventories, ItemStack stack) {
        ItemStack left = Carrier.put(inventories, stack);
        if (!left.isEmpty()) {
            lost.accept(left);
        }
    }

    /**
     * Takes the heat of a batch out of the batteries. Many give only a little at a time, so each is asked again until it has given all.
     *
     * @return false when they do not have it, and then nothing is gone
     */
    static boolean burn(List<Vessel> batteries, int needed, boolean simulate) {
        if (simulate) {
            return batteries.stream().filter(battery -> battery.draw(FluidStack.EMPTY, needed, true) > 0)
                    .flatMap(battery -> battery.tanks().stream()).mapToLong(Vessel.Tank::amount).sum() >= needed;
        }
        int[] drawn = new int[batteries.size()];
        int left = needed;
        for (int i = 0; i < drawn.length; i++) {
            for (int more = 1; more > 0 && left > 0; left -= more) {
                more = batteries.get(i).draw(FluidStack.EMPTY, left, false);
                drawn[i] += more;
            }
        }
        if (left <= 0) {
            return true;
        }
        for (int i = 0; i < drawn.length; i++) {
            for (int back = 1; back > 0 && drawn[i] > 0; drawn[i] -= back) {
                back = batteries.get(i).pour(FluidStack.EMPTY, drawn[i], false);
            }
        }
        return false;
    }

    /** What a furnace makes of one, when it is raw. Dust and ingots went through another machine already. */
    private static Optional<ItemStack> result(Level level, ItemStack kind) {
        if (!kind.is(Tags.Items.RAW_MATERIALS) || kind.is(NOT_PURIFIED) || !kind.getComponentsPatch().isEmpty()) {
            return Optional.empty();
        }
        SingleRecipeInput input = new SingleRecipeInput(kind.copyWithCount(1));
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).filter(stack -> !stack.isEmpty());
    }

    /** What would come out of what the store has now, and the dregs. */
    static List<Mark> results(Level level, ItemStore store, Mark what) {
        List<Mark> all = new ArrayList<>();
        ItemStock.of(store.open(level)).kinds().keySet().stream().filter(ErrandPost.matter(what))
                .map(kind -> Alloys.isIn(kind) ? Alloys.parts(kind) : result(level, kind).stream().toList())
                .filter(made -> !made.isEmpty()).findFirst().ifPresent(made -> made.forEach(stack -> all.add(mark(stack.getItem()))));
        all.add(mark(ModItems.DREGS.get()));
        return all;
    }

    private static Mark mark(Item item) {
        return new Mark(Spot.CENTER, Sign.MATTER, 0, BuiltInRegistries.ITEM.getKey(item).toString());
    }
}
