package com.mathmod.registry;

import com.mathmod.MathMod;
import com.mathmod.world.FormulaGenerator;
import com.mathmod.worldgen.GreatRuinStructure;
import com.mathmod.worldgen.MathemagicianHouseStructure;
import com.mathmod.worldgen.MathemagicianVillageElement;
import com.mathmod.worldgen.SmallRuinStructure;
import net.minecraft.world.level.chunk.ChunkGenerator;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MathMod.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<MathemagicianHouseStructure>> MATHEMAGICIAN_HOUSE =
            STRUCTURE_TYPES.register("mathemagician_house", () -> () -> MathemagicianHouseStructure.CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<SmallRuinStructure>> SMALL_RUIN =
            STRUCTURE_TYPES.register("small_ruin", () -> () -> SmallRuinStructure.CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<GreatRuinStructure>> GREAT_RUIN =
            STRUCTURE_TYPES.register("great_ruin", () -> () -> GreatRuinStructure.CODEC);

    public static final DeferredRegister<StructurePoolElementType<?>> POOL_ELEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_POOL_ELEMENT, MathMod.MOD_ID);

    public static final DeferredHolder<StructurePoolElementType<?>, StructurePoolElementType<MathemagicianVillageElement>> MATHEMAGICIAN_IN_VILLAGE =
            POOL_ELEMENTS.register("mathemagician_house", () -> () -> MathemagicianVillageElement.CODEC);

    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, MathMod.MOD_ID);

    static {
        GENERATORS.register("formula", () -> FormulaGenerator.CODEC);
    }

    private ModStructures() {
    }

    public static void register(IEventBus modEventBus) {
        STRUCTURE_TYPES.register(modEventBus);
        POOL_ELEMENTS.register(modEventBus);
        GENERATORS.register(modEventBus);
    }
}
