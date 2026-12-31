package com.mathmod.item;

import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModRecipes;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.Optional;

/** One mineral chalk goes over every bar beside it in the grid. It wears as much as by a line of as many blocks, and what is left of it stays. */
public final class MineralBarRecipe extends CustomRecipe {
    private final Ingredient bar;
    private final int blocks;

    /** @param blocks of line that each bar takes out of the chalk */
    public MineralBarRecipe(CraftingBookCategory category, Ingredient bar, int blocks) {
        super(category);
        this.bar = bar;
        this.blocks = blocks;
    }

    private record Grid(ItemStack chalk, int bars) {
    }

    private Optional<Grid> grid(CraftingInput input) {
        ItemStack chalk = ItemStack.EMPTY;
        int bars = 0;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (bar.test(stack)) {
                bars++;
            } else if (chalk.isEmpty() && ChalkPowder.in(stack).isPresent() && stack.is(ModItems.MINERAL_CHALK.get())) {
                chalk = stack;
            } else {
                return Optional.empty();
            }
        }
        return chalk.isEmpty() || bars == 0 || bars * blocks > ChalkPurse.left(chalk) ? Optional.empty() : Optional.of(new Grid(chalk, bars));
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return grid(input).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return grid(input).map(grid -> made(ChalkPowder.in(grid.chalk()).orElseThrow(), grid.bars())).orElse(ItemStack.EMPTY);
    }

    public static ItemStack made(ChalkPowder powder, int count) {
        ItemStack made = new ItemStack(ModItems.MINERAL_BAR.get(), count);
        made.set(ModDataComponents.CHALK_POWDER.get(), powder);
        return made;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> left = super.getRemainingItems(input);
        grid(input).ifPresent(grid -> {
            for (int slot = 0; slot < input.size(); slot++) {
                if (input.getItem(slot) == grid.chalk()) {
                    left.set(slot, ChalkPurse.worn(grid.chalk(), grid.bars() * blocks));
                }
            }
        });
        return left;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, Ingredient.of(ModItems.MINERAL_CHALK.get()), bar);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.MINERAL_BAR.get();
    }

    public static final class Serializer implements RecipeSerializer<MineralBarRecipe> {
        private static final MapCodec<MineralBarRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(CustomRecipe::category),
                Ingredient.CODEC_NONEMPTY.fieldOf("bar").forGetter(recipe -> recipe.bar),
                ExtraCodecs.intRange(1, 64).optionalFieldOf("blocks", 1).forGetter(recipe -> recipe.blocks)).apply(instance, MineralBarRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, MineralBarRecipe> STREAM_CODEC = StreamCodec.composite(
                CraftingBookCategory.STREAM_CODEC, CustomRecipe::category, Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.bar, ByteBufCodecs.VAR_INT, recipe -> recipe.blocks, MineralBarRecipe::new);

        @Override
        public MapCodec<MineralBarRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MineralBarRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
