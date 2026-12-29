package com.mathmod.alloy;

import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModRecipes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** A shaped recipe whose alloy is one and the same, and goes on into what it makes. A pack writes it like any other. */
public final class AlloyRecipe extends ShapedRecipe {
    private final ShapedRecipe plain;

    public AlloyRecipe(ShapedRecipe plain) {
        super(plain.getGroup(), plain.category(), new ShapedRecipePattern(plain.getWidth(), plain.getHeight(), plain.getIngredients(), Optional.empty()),
                plain.getResultItem(null), plain.showNotification());
        this.plain = plain;
    }

    /** The alloy of all that is of one, unless there are two, or one that a pedestal has worn. */
    private static Optional<AlloyContent> alloy(CraftingInput input) {
        List<ItemStack> metal = metal(input);
        List<Optional<AlloyContent>> found = metal.stream().map(stack -> Optional.ofNullable(stack.get(ModDataComponents.ALLOY.get()))).distinct().toList();
        return found.size() != 1 || metal.stream().anyMatch(stack -> stack.has(ModDataComponents.ALLOY_WORN.get())) ? Optional.empty() : found.getFirst();
    }

    private static List<ItemStack> metal(CraftingInput input) {
        return input.items().stream().filter(stack -> stack.is(ModItems.ALLOY_INGOT.get()) || stack.is(ModItems.ALLOY_BLOCK.get()) || stack.has(ModDataComponents.ALLOY.get())).toList();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return super.matches(input, level) && alloy(input).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack made = super.assemble(input, registries);
        alloy(input).ifPresent(content -> AlloyTools.of(made, content));
        // A name that somebody gave to all of it stays.
        List<Optional<Component>> names = metal(input).stream().map(stack -> Optional.ofNullable(stack.get(DataComponents.CUSTOM_NAME))).distinct().toList();
        if (names.size() == 1) {
            names.getFirst().ifPresent(name -> made.set(DataComponents.CUSTOM_NAME, name));
        }
        return made;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ALLOY_SHAPED.get();
    }

    public static final class Serializer implements RecipeSerializer<AlloyRecipe> {
        private static final MapCodec<AlloyRecipe> CODEC = ShapedRecipe.Serializer.CODEC.xmap(AlloyRecipe::new, recipe -> recipe.plain);
        private static final StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> STREAM_CODEC = ShapedRecipe.Serializer.STREAM_CODEC.map(AlloyRecipe::new, recipe -> recipe.plain);

        @Override
        public MapCodec<AlloyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
