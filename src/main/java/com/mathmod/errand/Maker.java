package com.mathmod.errand;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.State;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Makes one item for a network, with what the network has. A crafting table and a stonecutter work at once. A furnace gets
 * what it has to smelt, and later the result is taken out. Any other machine does the same, when the figure says what goes in.
 *
 * @param made    the item to make
 * @param from    what it has to be made of, or {@code null} for whatever the recipes of the game say
 * @param atOnce  the most to make, or to have in a machine, on one beat
 * @param ofEach  how many of {@code from} to keep in a machine whose recipes nobody knows
 * @param goal    how many the network should have
 * @param ordered how many more a player asked for, even with the goal met
 */
record Maker(Level level, ItemStore store, Item made, @Nullable Mark from, int atOnce, int ofEach, int goal, int ordered,
             Purse purse, Consumer<ItemStack> lost) {
    /** The most of one item in one beat, as for every errand. */
    private static final int MOST = ErrandPost.MOST_ITEMS;
    private static final int INPUT = 0;
    private static final int FUEL = 1;
    private static final int OUTPUT = 2;
    /** Recipes by what they make. The collection is another one after the recipes are loaded again. */
    private static final Map<Collection<RecipeHolder<?>>, Map<Key, List<Recipe<?>>>> KNOWN = new WeakHashMap<>();

    private record Key(RecipeType<?> type, Item made) {
    }

    /** @param kinds how many of each item one time takes */
    private record Plan(ItemStack result, List<ItemStack> left, Map<ItemStack, Integer> kinds) {
        private int items() {
            return kinds.values().stream().mapToInt(Integer::intValue).sum() + result.getCount();
        }
    }

    ErrandReport make(List<ItemPlace> places) {
        State otherwise = State.NO_BENCH;
        for (ItemPlace place : places) {
            BlockPos pos = place.pos();
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(Tags.Blocks.PLAYER_WORKSTATIONS_CRAFTING_TABLES)) {
                return atBench(RecipeType.CRAFTING);
            }
            if (state.is(Blocks.STONECUTTER)) {
                return atBench(RecipeType.STONECUTTING);
            }
            if (store.has(level, place)) {
                otherwise = State.IN_STORE;
                continue;
            }
            if (level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace) {
                return inFurnace(pos, furnace, state);
            }
            if (!place.open(level).isEmpty()) {
                if (from != null) {
                    return inMachine(place);
                }
                otherwise = State.NO_SOURCE;
            }
        }
        return ErrandReport.of(otherwise);
    }

    /** The block that {@link #make} would use, what goes in and what comes out. */
    static ErrandPost.Route route(Level level, ItemStore store, Mark what, Item made, @Nullable Mark from, List<ItemPlace> places) {
        Maker maker = new Maker(level, store, made, from, 1, 1, 1, 0, null, null);
        for (ItemPlace place : places) {
            BlockState state = level.getBlockState(place.pos());
            RecipeType<?> type = state.is(Tags.Blocks.PLAYER_WORKSTATIONS_CRAFTING_TABLES) ? RecipeType.CRAFTING
                    : state.is(Blocks.STONECUTTER) ? RecipeType.STONECUTTING
                    : store.has(level, place) ? null
                    : level.getBlockEntity(place.pos()) instanceof AbstractFurnaceBlockEntity furnace ? heat(furnace) : null;
            if (type != null) {
                return new ErrandPost.Route(List.of(place.pos()), maker.ingredients(type), List.of(what));
            }
            if (from != null && !store.has(level, place) && !place.open(level).isEmpty()) {
                return new ErrandPost.Route(List.of(place.pos()), List.of(from), List.of(what));
            }
        }
        return new ErrandPost.Route(List.of(), List.of(), List.of());
    }

    /** Each thing that a recipe takes, of the kind that the network has the most of. The recipe is one that it can make now, or else the first. */
    private List<Mark> ingredients(RecipeType<?> type) {
        ItemStock stock = ItemStock.of(store.open(level));
        List<Mark> first = null;
        for (Recipe<?> recipe : recipes(type)) {
            List<Mark> all = new ArrayList<>();
            boolean ready = true;
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty() || ingredient.getItems().length == 0) {
                    continue;
                }
                Predicate<ItemStack> fits = narrowed(ingredient);
                Optional<ItemStack> kind = stock.kinds().keySet().stream().filter(fits).max(Comparator.comparingInt(stock.kinds()::getInt));
                ready &= kind.isPresent();
                Mark mark = new Mark(Spot.CENTER, Sign.MATTER, 0, BuiltInRegistries.ITEM.getKey(kind.orElse(ingredient.getItems()[0]).getItem()).toString());
                if (!all.contains(mark)) {
                    all.add(mark);
                }
            }
            if (ready) {
                return all;
            }
            first = first == null ? all : first;
        }
        return first == null ? List.of() : first;
    }

    static RecipeType<?> heat(AbstractFurnaceBlockEntity furnace) {
        return furnace instanceof BlastFurnaceBlockEntity ? RecipeType.BLASTING : furnace instanceof SmokerBlockEntity ? RecipeType.SMOKING : RecipeType.SMELTING;
    }

    private int has() {
        return Carrier.count(store.open(level), stack -> stack.is(made));
    }

    /** How many are still to be made. */
    private int wanted(int has, int out) {
        return Math.max(goal - has, ordered - out);
    }

    // ---- at once

    private ErrandReport atBench(RecipeType<?> type) {
        List<Recipe<?>> recipes = recipes(type);
        if (recipes.isEmpty()) {
            return ErrandReport.of(State.NO_RECIPE);
        }
        int has = has();
        int wanted = wanted(has, 0);
        if (wanted <= 0) {
            return new ErrandReport(State.ENOUGH, has);
        }
        List<IItemHandler> inventories = store.open(level);
        ItemStock stock = ItemStock.of(inventories);
        List<Ingredient> fewest = null;
        for (Recipe<?> recipe : recipes) {
            List<Ingredient> missing = new ArrayList<>();
            Plan plan = plan(recipe, stock, missing);
            if (plan != null) {
                return make(plan, stock, inventories, wanted);
            }
            if (!missing.isEmpty() && (fewest == null || missing.size() < fewest.size())) {
                fewest = missing;
            }
        }
        return fewest == null ? ErrandReport.of(State.NO_RECIPE) : missing(fewest.getFirst());
    }

    /** What one time takes and gives, or {@code null}. Then {@code missing} has what the network lacks. */
    private Plan plan(Recipe<?> recipe, ItemStock stock, List<Ingredient> missing) {
        Map<ItemStack, Integer> kinds = new LinkedHashMap<>();
        List<ItemStack> grid = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) {
                grid.add(ItemStack.EMPTY);
                continue;
            }
            Predicate<ItemStack> fits = narrowed(ingredient);
            // Of the kinds that fit, the one that the network has the most of.
            ItemStack kind = stock.kinds().keySet().stream()
                    .filter(stored -> fits.test(stored) && stock.kinds().getInt(stored) > kinds.getOrDefault(stored, 0))
                    .max(Comparator.comparingInt(stored -> stock.kinds().getInt(stored) - kinds.getOrDefault(stored, 0))).orElse(null);
            if (kind == null) {
                missing.add(ingredient);
            } else {
                kinds.merge(kind, 1, Integer::sum);
                grid.add(kind.copyWithCount(1));
            }
        }
        if (!missing.isEmpty() || kinds.isEmpty()) {
            return null;
        }
        if (recipe instanceof CraftingRecipe crafting) {
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            while (grid.size() % width != 0) {
                grid.add(ItemStack.EMPTY);
            }
            CraftingInput input = CraftingInput.of(width, grid.size() / width, grid);
            return crafting.matches(input, level) ? plan(crafting.assemble(input, level.registryAccess()), crafting.getRemainingItems(input), kinds) : null;
        }
        if (recipe instanceof StonecutterRecipe cutting) {
            SingleRecipeInput input = new SingleRecipeInput(grid.getFirst());
            return cutting.matches(input, level) ? plan(cutting.assemble(input, level.registryAccess()), List.of(), kinds) : null;
        }
        return null;
    }

    private Plan plan(ItemStack result, List<ItemStack> left, Map<ItemStack, Integer> kinds) {
        return result.is(made) ? new Plan(result, together(left), kinds) : null;
    }

    /** The same things as one stack each. */
    private static List<ItemStack> together(List<ItemStack> left) {
        List<ItemStack> all = new ArrayList<>();
        for (ItemStack stack : left) {
            all.stream().filter(other -> ItemStack.isSameItemSameComponents(other, stack)).findFirst()
                    .ifPresentOrElse(other -> other.grow(stack.getCount()), () -> all.add(stack.copy()));
        }
        return all.stream().filter(stack -> !stack.isEmpty()).toList();
    }

    private ErrandReport make(Plan plan, ItemStock stock, List<IItemHandler> inventories, int wanted) {
        int each = plan.result.getCount();
        int times = Math.max(1, Math.min(times(Math.min(wanted, atOnce), each), MOST / each));
        for (Map.Entry<ItemStack, Integer> kind : plan.kinds.entrySet()) {
            times = Math.min(times, stock.kinds().getInt(kind.getKey()) / kind.getValue());
        }
        // The result is asked for a place before anything is taken.
        int homeless = parts(plan.result, times).stream().mapToInt(part -> Carrier.rest(inventories, part)).sum();
        times -= times(homeless, each);
        // Several stacks could all be promised the same slot, so then each one needs an empty slot of its own.
        while (times > 0 && !apart(plan, times, inventories)) {
            times--;
        }
        if (times <= 0) {
            return ErrandReport.of(State.NO_ROOM);
        }
        times = Math.min(times, purse.afford(times * plan.items()) / plan.items());
        if (times <= 0) {
            return ErrandReport.of(State.UNPAID);
        }
        List<ItemStack> taken = new ArrayList<>();
        for (Map.Entry<ItemStack, Integer> kind : plan.kinds.entrySet()) {
            int asked = kind.getValue() * times;
            ItemStack got = Carrier.take(inventories, kind.getKey(), asked);
            taken.add(got);
            if (got.getCount() < asked) {
                // An inventory showed what it does not give. Everything goes back.
                taken.forEach(stack -> store(inventories, stack, 1));
                return missing(got.isEmpty() ? kind.getKey() : got);
            }
        }
        store(inventories, plan.result, times);
        int all = times;
        plan.left.forEach(stack -> store(inventories, stack, all));
        purse.spend(times * plan.items());
        return new ErrandReport(State.MADE, times * each);
    }

    private static boolean apart(Plan plan, int times, List<IItemHandler> inventories) {
        List<ItemStack> all = new ArrayList<>(parts(plan.result, times));
        plan.left.forEach(stack -> all.addAll(parts(stack, times)));
        return all.size() == 1 || all.stream().allMatch(stack -> Carrier.free(inventories, stack) >= all.size());
    }

    private void store(List<IItemHandler> inventories, ItemStack stack, int times) {
        for (ItemStack part : parts(stack, times)) {
            ItemStack left = Carrier.put(inventories, part);
            if (!left.isEmpty()) {
                lost.accept(left);
            }
        }
    }

    /** So many times a stack, in stacks that are not too large. */
    private static List<ItemStack> parts(ItemStack stack, int times) {
        List<ItemStack> parts = new ArrayList<>();
        for (int left = stack.getCount() * times; left > 0; left -= stack.getMaxStackSize()) {
            parts.add(stack.copyWithCount(Math.min(left, stack.getMaxStackSize())));
        }
        return parts;
    }

    /** How many times something that gives so many has to be done. */
    private static int times(int items, int each) {
        return (items + each - 1) / each;
    }

    // ---- in a machine

    private ErrandReport inFurnace(BlockPos pos, AbstractFurnaceBlockEntity furnace, BlockState state) {
        List<Recipe<?>> recipes = recipes(heat(furnace));
        if (recipes.isEmpty()) {
            return ErrandReport.of(State.NO_RECIPE);
        }
        Container slots = furnace;
        Carrier.Load out = takeOut(new ItemPlace(pos, Direction.DOWN).open(level));
        if (out.found() && out.moved() == 0) {
            return ErrandReport.of(out.fits() ? State.UNPAID : State.NO_ROOM);
        }
        Predicate<ItemStack> smelts = stack -> recipes.stream().anyMatch(recipe -> narrowed(recipe.getIngredients().getFirst()).test(stack));
        int each = recipes.getFirst().getResultItem(level.registryAccess()).getCount();
        ItemStack inside = slots.getItem(INPUT);
        if (!inside.isEmpty() && !smelts.test(inside)) {
            return out.moved() > 0 ? new ErrandReport(State.MADE, out.moved()) : ErrandReport.of(State.BUSY);
        }
        int has = has();
        int coming = inside.getCount() * each + (slots.getItem(OUTPUT).is(made) ? slots.getItem(OUTPUT).getCount() : 0);
        int wanted = wanted(has, out.moved()) - coming;
        Carrier.Load in = null;
        int room = times(atOnce, each) - inside.getCount();
        if (wanted > 0 && room > 0) {
            in = bring(new ItemPlace(pos, Direction.UP).open(level), smelts, Math.min(times(wanted, each), room));
        }
        if (out.moved() > 0) {
            return new ErrandReport(State.MADE, out.moved());
        }
        if (!slots.getItem(INPUT).isEmpty()) {
            boolean lit = state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
            return !lit && slots.getItem(FUEL).isEmpty() ? ErrandReport.of(State.NO_FUEL)
                    : new ErrandReport(State.MAKING, slots.getItem(INPUT).getCount());
        }
        if (in == null) {
            return new ErrandReport(State.ENOUGH, has);
        }
        if (!in.found()) {
            return recipes.size() == 1 || from != null ? missing(recipes.getFirst().getIngredients().getFirst()) : ErrandReport.of(State.NO_INPUT);
        }
        return ErrandReport.of(in.fits() ? State.UNPAID : State.NO_ROOM);
    }

    /** Puts in by the side of the figure, and takes the result out by any side. */
    private ErrandReport inMachine(ItemPlace place) {
        int moved = 0;
        Carrier.Load out = new Carrier.Load(0, false, false);
        for (Direction side : Direction.values()) {
            out = takeOut(new ItemPlace(place.pos(), side).open(level));
            moved += out.moved();
            if (out.found()) {
                break;
            }
        }
        if (out.found() && moved == 0) {
            return ErrandReport.of(out.fits() ? State.UNPAID : State.NO_ROOM);
        }
        Predicate<ItemStack> what = ErrandPost.matter(from).and(Maker::plain);
        List<IItemHandler> machine = place.open(level);
        int inside = Carrier.count(machine, what);
        int has = has();
        Carrier.Load in = null;
        if (wanted(has, moved) > 0 && inside < ofEach) {
            in = bring(machine, what, ofEach - inside);
        }
        if (moved > 0) {
            return new ErrandReport(State.MADE, moved);
        }
        if (in == null || in.moved() > 0) {
            return inside > 0 || in != null ? new ErrandReport(State.MAKING, inside + (in == null ? 0 : in.moved())) : new ErrandReport(State.ENOUGH, has);
        }
        return inside > 0 ? new ErrandReport(State.MAKING, inside)
                : !in.found() ? ErrandReport.missing(from.matter()) : ErrandReport.of(in.fits() ? State.UNPAID : State.NO_ROOM);
    }

    private Carrier.Load takeOut(List<IItemHandler> machine) {
        return paid(Carrier.carry(machine, store.open(level), stack -> stack.is(made), MOST, purse::afford, lost));
    }

    private Carrier.Load bring(List<IItemHandler> machine, Predicate<ItemStack> what, int most) {
        return paid(Carrier.carry(store.open(level), machine, what, Math.min(MOST, most), purse::afford, lost));
    }

    private Carrier.Load paid(Carrier.Load load) {
        purse.spend(load.moved());
        return load;
    }

    // ---- recipes

    /** The recipes of a kind that make the item, of the right thing. */
    private List<Recipe<?>> recipes(RecipeType<?> type) {
        return recipes(level, type, made).stream().filter(recipe -> from == null || recipe.getIngredients().stream().anyMatch(this::takesFrom)).toList();
    }

    /** The recipes of a kind that make the item. */
    static List<Recipe<?>> recipes(Level level, RecipeType<?> type, Item made) {
        Collection<RecipeHolder<?>> all = level.getRecipeManager().getRecipes();
        return KNOWN.computeIfAbsent(all, any -> new HashMap<>()).computeIfAbsent(new Key(type, made), key -> all.stream()
                        .filter(holder -> holder.value().getType() == type && !holder.value().isSpecial() && !holder.value().getIngredients().isEmpty()
                                && holder.value().getResultItem(level.registryAccess()).is(made))
                        .sorted(Comparator.comparing(RecipeHolder::id)).<Recipe<?>>map(RecipeHolder::value).toList());
    }

    private boolean takesFrom(Ingredient ingredient) {
        Predicate<ItemStack> right = ErrandPost.matter(from);
        return Arrays.stream(ingredient.getItems()).anyMatch(right);
    }

    /** What an ingredient accepts here: of the right thing, when the figure says one, and nothing with a name, a spell or a scratch. */
    private Predicate<ItemStack> narrowed(Ingredient ingredient) {
        Predicate<ItemStack> fits = ingredient.isSimple() ? stack -> plain(stack) && ingredient.test(stack) : ingredient;
        return from != null && takesFrom(ingredient) ? fits.and(ErrandPost.matter(from)) : fits;
    }

    private static boolean plain(ItemStack stack) {
        return stack.getComponentsPatch().isEmpty();
    }

    private ErrandReport missing(Ingredient ingredient) {
        if (from != null && takesFrom(ingredient)) {
            return ErrandReport.missing(from.matter());
        }
        if (!ingredient.isCustom() && ingredient.getValues().length == 1 && ingredient.getValues()[0] instanceof Ingredient.TagValue group) {
            TagKey<Item> tag = group.tag();
            return ErrandReport.missing("#" + tag.location());
        }
        return ingredient.getItems().length == 0 ? ErrandReport.of(State.NO_RECIPE) : missing(ingredient.getItems()[0]);
    }

    private static ErrandReport missing(ItemStack stack) {
        return ErrandReport.missing(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }
}
