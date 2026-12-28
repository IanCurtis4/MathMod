package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Turns energy into heat for furnaces, without a loss. What spreads out gets weaker: at twice the distance a furnace gets a quarter.
 * So a drawing sends out as much as its farthest furnace needs, and those that are closer live on the same heat.
 */
final class Heater {
    /** What a furnace is kept hot for when nobody says more. A beat is one second, and the second one is for a late beat. */
    private static final int USUAL_TICKS = 40;
    private static final int TICKS_IN_A_BEAT = 20;
    /** What the game itself keeps about a furnace, by its place in {@link ContainerData}. */
    private static final int BURNS_FOR = 0;
    private static final int BURNS_OF = 1;
    private static final Field DATA = ObfuscationReflectionHelper.findField(AbstractFurnaceBlockEntity.class, "dataAccess");

    private Heater() {
    }

    /** @param ticks how long each furnace should stay hot, or 0 for no more than it needs */
    static ErrandReport heat(Level level, BlockPos pos, List<ItemPlace> places, ItemStore store, int ticks) {
        List<AbstractFurnaceBlockEntity> all = places.stream().filter(place -> level.isLoaded(place.pos()))
                .map(place -> level.getBlockEntity(place.pos())).filter(AbstractFurnaceBlockEntity.class::isInstance).map(AbstractFurnaceBlockEntity.class::cast).toList();
        if (all.isEmpty()) {
            return ErrandReport.of(State.NO_FURNACE);
        }
        List<AbstractFurnaceBlockEntity> busy = all.stream().filter(furnace -> cooks(level, furnace)).toList();
        if (busy.isEmpty()) {
            return ErrandReport.of(State.NOTHING_COOKS);
        }
        int goal = Math.max(ticks, USUAL_TICKS);
        // As much as the farthest one needs leaves, or as much as all of them get when they are close.
        double sent = 0.0D;
        double got = 0.0D;
        for (AbstractFurnaceBlockEntity furnace : busy) {
            double needs = needs(furnace, goal);
            sent = Math.max(sent, needs * weaker(pos, furnace));
            got += needs;
        }
        double wanted = Math.max(sent, got);
        if (wanted <= 0.0D) {
            return new ErrandReport(State.HEATING, busy.size());
        }
        List<Vessel> batteries = store.vessels(level, Substance.SPARK);
        double most = Math.min(Math.min(wanted, Ranges.HEAT_PACE.count()), Pourer.count(batteries, any -> true));
        int spent = (int) Math.ceil(most);
        if (spent <= 0 || !Refiner.burn(batteries, spent, true) || !Refiner.burn(batteries, spent, false)) {
            return ErrandReport.of(State.NO_POWER);
        }
        double left = most;
        int warm = 0;
        for (AbstractFurnaceBlockEntity furnace : busy) {
            double gets = Math.min(left, Math.min(needs(furnace, goal), most / weaker(pos, furnace)));
            left -= gets;
            warm(level, furnace, (int) (gets / price(furnace)));
            warm += burnsFor(furnace) >= TICKS_IN_A_BEAT ? 1 : 0;
        }
        return warm > 0 ? new ErrandReport(State.HEATING, warm) : ErrandReport.of(most < wanted && most < Ranges.HEAT_PACE.count() ? State.NO_POWER : State.TOO_FAR);
    }

    /** Heat that comes from a beam, which does not spread. @return how much of the energy it used */
    static int needs(Level level, AbstractFurnaceBlockEntity furnace) {
        return cooks(level, furnace) ? needs(furnace, USUAL_TICKS) : 0;
    }

    static void give(Level level, AbstractFurnaceBlockEntity furnace, int energy) {
        warm(level, furnace, energy / price(furnace));
    }

    private static int needs(AbstractFurnaceBlockEntity furnace, int goal) {
        return Math.max(0, goal - burnsFor(furnace)) * price(furnace);
    }

    /** How many times weaker the heat is there. What touches the drawing gets all of it. */
    private static double weaker(BlockPos pos, AbstractFurnaceBlockEntity furnace) {
        return Math.max(1.0D, furnace.getBlockPos().distSqr(pos));
    }

    /** One that works twice as fast burns twice as fast. */
    private static int price(AbstractFurnaceBlockEntity furnace) {
        return Prices.HEAT_PER_TICK.count() * (type(furnace) == RecipeType.SMELTING ? 1 : 2);
    }

    /** True when there is something to cook, and room for what comes out. */
    private static boolean cooks(Level level, AbstractFurnaceBlockEntity furnace) {
        ItemStack in = furnace.getItem(0);
        if (in.isEmpty()) {
            return false;
        }
        SingleRecipeInput input = new SingleRecipeInput(in);
        ItemStack out = level.getRecipeManager().getRecipeFor(type(furnace), input, level).map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        ItemStack there = furnace.getItem(2);
        return !out.isEmpty() && (there.isEmpty() || ItemStack.isSameItemSameComponents(there, out) && there.getCount() + out.getCount() <= there.getMaxStackSize());
    }

    private static RecipeType<? extends AbstractCookingRecipe> type(AbstractFurnaceBlockEntity furnace) {
        return furnace instanceof BlastFurnaceBlockEntity ? RecipeType.BLASTING : furnace instanceof SmokerBlockEntity ? RecipeType.SMOKING : RecipeType.SMELTING;
    }

    private static int burnsFor(AbstractFurnaceBlockEntity furnace) {
        return data(furnace).get(BURNS_FOR);
    }

    private static void warm(Level level, AbstractFurnaceBlockEntity furnace, int ticks) {
        if (ticks <= 0) {
            return;
        }
        ContainerData data = data(furnace);
        int burns = data.get(BURNS_FOR) + ticks;
        data.set(BURNS_FOR, burns);
        data.set(BURNS_OF, Math.max(burns, data.get(BURNS_OF)));
        // The furnace only looks at its own fire when it changes by itself.
        BlockState state = furnace.getBlockState();
        if (state.hasProperty(AbstractFurnaceBlock.LIT) && !state.getValue(AbstractFurnaceBlock.LIT)) {
            level.setBlockAndUpdate(furnace.getBlockPos(), state.setValue(AbstractFurnaceBlock.LIT, true));
        }
        furnace.setChanged();
    }

    private static ContainerData data(AbstractFurnaceBlockEntity furnace) {
        try {
            return (ContainerData) DATA.get(furnace);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(MathMod.MOD_ID + " cannot read a furnace", exception);
        }
    }
}
