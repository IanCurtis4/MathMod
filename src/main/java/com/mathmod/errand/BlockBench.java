package com.mathmod.errand;

import com.mathmod.drawing.Mark;
import com.mathmod.item.Matters;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.common.Tags;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A crafting table, a stonecutter or a furnace that knows how one block becomes another one. Only recipes that take a single thing
 * count, because a block that stands in the world is a single thing.
 */
public final class BlockBench {
    private static final int FUEL = 1;

    /**
     * What becomes of one block.
     *
     * @param after what stands there
     * @param left  what the recipe makes beside that, or nothing
     * @param heat  ticks of fire that it takes, or 0
     */
    public record Turned(BlockState after, ItemStack left, int heat) {
    }

    private final Level level;
    private final BlockPos pos;
    private final BlockItem made;
    private final List<Recipe<?>> recipes;
    private final Map<BlockState, Optional<Turned>> known = new HashMap<>();

    private BlockBench(Level level, BlockPos pos, BlockItem made, List<Recipe<?>> recipes) {
        this.level = level;
        this.pos = pos;
        this.made = made;
        this.recipes = recipes;
    }

    /** True when one of these is a bench at all, whatever it knows. */
    public static boolean any(Level level, List<ItemPlace> places) {
        return places.stream().anyMatch(place -> type(level, place.pos()) != null);
    }

    /** The first one that can make this of such blocks. */
    public static Optional<BlockBench> of(Level level, List<ItemPlace> places, Mark from, BlockItem made) {
        Predicate<BlockState> right = Matters.block(from);
        for (ItemPlace place : places) {
            RecipeType<?> type = type(level, place.pos());
            List<Recipe<?>> recipes = type == null ? List.of() : Maker.recipes(level, type, made).stream()
                    .filter(recipe -> single(recipe).filter(ingredient -> takes(ingredient, right)).isPresent()).toList();
            if (!recipes.isEmpty()) {
                return Optional.of(new BlockBench(level, place.pos(), made, recipes));
            }
        }
        return Optional.empty();
    }

    private static RecipeType<?> type(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        return state.is(Tags.Blocks.PLAYER_WORKSTATIONS_CRAFTING_TABLES) ? RecipeType.CRAFTING
                : state.is(Blocks.STONECUTTER) ? RecipeType.STONECUTTING
                : level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace ? Maker.heat(furnace) : null;
    }

    /** The only thing that a recipe takes, or empty when it takes more. */
    private static Optional<Ingredient> single(Recipe<?> recipe) {
        List<Ingredient> all = recipe.getIngredients().stream().filter(ingredient -> !ingredient.isEmpty()).toList();
        return all.size() == 1 ? Optional.of(all.getFirst()) : Optional.empty();
    }

    private static boolean takes(Ingredient ingredient, Predicate<BlockState> right) {
        return Arrays.stream(ingredient.getItems()).anyMatch(stack -> stack.getItem() instanceof BlockItem item && right.test(item.getBlock().defaultBlockState()));
    }

    public BlockPos pos() {
        return pos;
    }

    /** What a block becomes here, or empty when no recipe takes it, or when it is that already. */
    public Optional<Turned> turn(BlockState state) {
        return known.computeIfAbsent(state, this::find);
    }

    private Optional<Turned> find(BlockState state) {
        Item item = state.getBlock().asItem();
        if (item == Items.AIR || item == made) {
            return Optional.empty();
        }
        ItemStack stack = new ItemStack(item);
        for (Recipe<?> recipe : recipes) {
            ItemStack result = result(recipe, stack);
            if (!result.is(made) || !result.getComponentsPatch().isEmpty()) {
                continue;
            }
            // A pillar stays as it lies, and stairs still go up on the same side.
            BlockState after = made.getBlock().withPropertiesOf(state);
            if (whole(state) && (!whole(after) || result.getCount() > 1)) {
                // These are two slabs, and one of them would be lost.
                continue;
            }
            return Optional.of(new Turned(after, result.copyWithCount(result.getCount() - 1), recipe instanceof AbstractCookingRecipe cooking ? cooking.getCookingTime() : 0));
        }
        return Optional.empty();
    }

    private static boolean whole(BlockState state) {
        return state.getOptionalValue(BlockStateProperties.SLAB_TYPE).filter(type -> type == SlabType.DOUBLE).isPresent();
    }

    private ItemStack result(Recipe<?> recipe, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        return switch (recipe) {
            case CraftingRecipe crafting -> {
                CraftingInput grid = CraftingInput.of(1, 1, List.of(stack));
                // What it would give back beside the result has no place to be asked for.
                yield crafting.matches(grid, level) && crafting.getRemainingItems(grid).stream().allMatch(ItemStack::isEmpty)
                        ? crafting.assemble(grid, level.registryAccess()) : ItemStack.EMPTY;
            }
            case StonecutterRecipe cutting when cutting.matches(input, level) -> cutting.assemble(input, level.registryAccess());
            case AbstractCookingRecipe cooking when cooking.matches(input, level) -> cooking.assemble(input, level.registryAccess());
            default -> ItemStack.EMPTY;
        };
    }

    // ---- fire

    /** Ticks of fire in the fuel that lies in it. */
    public int fuel() {
        return level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace ? each(furnace) * furnace.getItem(FUEL).getCount() : 0;
    }

    /** Burns one piece of its fuel. @return the ticks of fire that this gives, or 0 without fuel */
    public int burn() {
        if (!(level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace)) {
            return 0;
        }
        int heat = each(furnace);
        if (heat > 0) {
            ItemStack fuel = furnace.getItem(FUEL);
            // The bucket stays, as when the furnace burns it.
            ItemStack rest = fuel.getCraftingRemainingItem();
            fuel.shrink(1);
            if (fuel.isEmpty()) {
                furnace.setItem(FUEL, rest);
            }
            furnace.setChanged();
        }
        return heat;
    }

    /** A blast furnace and a smoker are twice as fast, with half of the fire from each piece. */
    private static int each(AbstractFurnaceBlockEntity furnace) {
        RecipeType<?> type = Maker.heat(furnace);
        int heat = furnace.getItem(FUEL).getBurnTime(type);
        return type == RecipeType.SMELTING ? heat : heat / 2;
    }
}
