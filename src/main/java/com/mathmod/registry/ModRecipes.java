package com.mathmod.registry;

import com.mathmod.MathMod;
import com.mathmod.alloy.AlloyRecipe;
import com.mathmod.item.MineralBarRecipe;
import com.mathmod.item.MineralChalkRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MathMod.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, AlloyRecipe.Serializer> ALLOY_SHAPED = SERIALIZERS.register("alloy_shaped", AlloyRecipe.Serializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, MineralChalkRecipe.Serializer> MINERAL_CHALK = SERIALIZERS.register("mineral_chalk", MineralChalkRecipe.Serializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, MineralBarRecipe.Serializer> MINERAL_BAR = SERIALIZERS.register("mineral_bar", MineralBarRecipe.Serializer::new);

    private ModRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }
}
