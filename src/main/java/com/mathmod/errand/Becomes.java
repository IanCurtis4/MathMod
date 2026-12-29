package com.mathmod.errand;

import com.mathmod.program.ProgramResources;
import com.mathmod.block.RemainderSettings;
import com.mathmod.tables.Prices;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * All that one item can become by recipes that take nothing else: a block of iron is nine ingots, and stone is stairs. Whoever makes
 * an item out of energy pays for the best of these, so that no recipe turns the difference into a gift.
 */
final class Becomes {
    /** Steps from one item to the next. More of them than this are a ring in somebody's recipes. */
    private static final int STEPS = 6;
    private static final List<RecipeType<?>> WAYS = List.of(RecipeType.CRAFTING, RecipeType.STONECUTTING, RecipeType.SMELTING, RecipeType.BLASTING);
    /** The collection is another one after the recipes are loaded again. */
    private static final Map<Collection<RecipeHolder<?>>, Map<Item, List<Step>>> KNOWN = new WeakHashMap<>();

    /** @param each how many of it come out of one */
    private record Step(Item made, double each) {
    }

    private record Way(Item item, int steps) {
    }

    private Becomes() {
    }

    /** How many of each item one of this can become, itself among them. */
    static Map<Item, Double> of(ServerLevel level, Item item) {
        Map<Item, List<Step>> steps = KNOWN.computeIfAbsent(level.getRecipeManager().getRecipes(), recipes -> steps(level, recipes));
        Map<Item, Double> most = new HashMap<>(Map.of(item, 1.0D));
        Deque<Way> open = new ArrayDeque<>(List.of(new Way(item, 0)));
        while (!open.isEmpty()) {
            Way way = open.poll();
            if (way.steps == STEPS) {
                continue;
            }
            for (Step step : steps.getOrDefault(way.item, List.of())) {
                double many = most.get(way.item) * step.each;
                if (many > most.getOrDefault(step.made, 0.0D)) {
                    most.put(step.made, many);
                    open.add(new Way(step.made, way.steps + 1));
                }
            }
        }
        return most;
    }

    private static Map<Item, List<Step>> steps(ServerLevel level, Collection<RecipeHolder<?>> recipes) {
        Map<Item, List<Step>> steps = new HashMap<>();
        for (RecipeHolder<?> holder : recipes) {
            Recipe<?> recipe = holder.value();
            List<Ingredient> takes = recipe.isSpecial() || !WAYS.contains(recipe.getType()) ? List.of() : recipe.getIngredients().stream().filter(ingredient -> !ingredient.isEmpty()).toList();
            ItemStack made = takes.isEmpty() ? ItemStack.EMPTY : recipe.getResultItem(level.registryAccess());
            if (made.isEmpty()) {
                continue;
            }
            Arrays.stream(takes.getFirst().getItems()).filter(stack -> takes.stream().allMatch(other -> other.test(stack))).map(ItemStack::getItem).distinct()
                    .forEach(item -> steps.computeIfAbsent(item, any -> new ArrayList<>()).add(new Step(made.getItem(), made.getCount() / (double) takes.size())));
        }
        return steps;
    }

    /** The most points of magic that one of these pays for, in any way. */
    static double points(ServerLevel level, Item item) {
        return of(level, item).entrySet().stream().mapToDouble(entry -> entry.getValue() * pays(entry.getKey())).max().orElse(0.0D);
    }

    private static int pays(Item item) {
        int most = ProgramResources.materialsMatching(new ItemStack(item)).stream().mapToInt(material -> material.attributes().values().stream().mapToInt(Integer::intValue).sum()).max().orElse(0);
        return item == Items.AMETHYST_SHARD ? Math.max(most, RemainderSettings.current().amethystPrice()) : most;
    }

    /** The most energy that one of these gives, undone or burned. */
    static double energy(ServerLevel level, Item item) {
        return of(level, item).entrySet().stream().mapToDouble(entry -> {
            Item one = entry.getKey();
            double undone = one instanceof BlockItem block ? MatterEngine.energy(block.getBlock()) : 0.0D;
            return entry.getValue() * Math.max(undone, (double) new ItemStack(one).getBurnTime(RecipeType.SMELTING) * Prices.ENGINE_PER_TICK.count());
        }).max().orElse(0.0D);
    }
}
