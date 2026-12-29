package com.mathmod.registry;

import com.mathmod.MathMod;
import com.mathmod.alloy.AlloyRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MathMod.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, AlloyRecipe.Serializer> ALLOY_SHAPED = SERIALIZERS.register("alloy_shaped", AlloyRecipe.Serializer::new);

    private ModRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }
}
