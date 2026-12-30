package com.mathmod.item;

import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModRecipes;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** Some chalk and one block of any material with a sheet. A pack may ask for other chalk, or give more for it. */
public final class MineralChalkRecipe extends CustomRecipe {
    private final Ingredient chalk;
    private final int count;

    public MineralChalkRecipe(CraftingBookCategory category, Ingredient chalk, int count) {
        super(category);
        this.chalk = chalk;
        this.count = count;
    }

    private Optional<ItemStack> block(CraftingInput input) {
        List<ItemStack> there = input.items().stream().filter(stack -> !stack.isEmpty()).toList();
        if (there.size() != 2) {
            return Optional.empty();
        }
        ItemStack first = there.getFirst();
        ItemStack second = there.getLast();
        ItemStack block = chalk.test(first) ? second : chalk.test(second) ? first : ItemStack.EMPTY;
        return Optional.of(block).filter(stack -> !stack.isEmpty());
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return block(input).flatMap(ChalkPowder::of).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return block(input).flatMap(block -> ChalkPowder.of(block).map(powder -> made(powder, block, count))).orElse(ItemStack.EMPTY);
    }

    /** @param block that the powder is of. An alloy also gives its name */
    public static ItemStack made(ChalkPowder powder, ItemStack block, int count) {
        ItemStack made = new ItemStack(ModItems.MINERAL_CHALK.get(), count);
        made.set(ModDataComponents.CHALK_POWDER.get(), powder);
        if (block.has(ModDataComponents.ALLOY.get())) {
            made.set(ModDataComponents.ALLOY.get(), block.get(ModDataComponents.ALLOY.get()));
        }
        return made;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, chalk);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.MINERAL_CHALK.get();
    }

    public static final class Serializer implements RecipeSerializer<MineralChalkRecipe> {
        private static final MapCodec<MineralChalkRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(CustomRecipe::category),
                Ingredient.CODEC_NONEMPTY.fieldOf("chalk").forGetter(recipe -> recipe.chalk),
                ExtraCodecs.intRange(1, 64).optionalFieldOf("count", 1).forGetter(recipe -> recipe.count)).apply(instance, MineralChalkRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, MineralChalkRecipe> STREAM_CODEC = StreamCodec.composite(
                CraftingBookCategory.STREAM_CODEC, CustomRecipe::category, Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.chalk, ByteBufCodecs.VAR_INT, recipe -> recipe.count, MineralChalkRecipe::new);

        @Override
        public MapCodec<MineralChalkRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MineralChalkRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
