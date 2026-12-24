package com.mathmod.registry;

import com.mathmod.MathMod;
import com.mathmod.block.GnomonBlockEntity;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPedestalBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MathMod.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RuneAnchorBlockEntity>> RUNE_ANCHOR =
            BLOCK_ENTITIES.register("rune_anchor", () -> new BlockEntityType<>(
                    RuneAnchorBlockEntity::new,
                    Set.of(ModBlocks.RUNE_ANCHOR.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GnomonBlockEntity>> GNOMON =
            BLOCK_ENTITIES.register("gnomon", () -> new BlockEntityType<>(
                    GnomonBlockEntity::new,
                    Set.of(ModBlocks.GNOMON.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RemainderCisternBlockEntity>> REMAINDER_CISTERN =
            BLOCK_ENTITIES.register("remainder_cistern", () -> new BlockEntityType<>(
                    RemainderCisternBlockEntity::new,
                    Set.of(ModBlocks.REMAINDER_CISTERN.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WitnessPedestalBlockEntity>> WITNESS_PEDESTAL =
            BLOCK_ENTITIES.register("witness_pedestal", () -> new BlockEntityType<>(
                    WitnessPedestalBlockEntity::new,
                    Set.of(ModBlocks.WITNESS_PEDESTAL.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RitualSheetBlockEntity>> RITUAL_SHEET =
            BLOCK_ENTITIES.register("ritual_sheet", () -> new BlockEntityType<>(
                    RitualSheetBlockEntity::new,
                    Set.of(ModBlocks.RITUAL_SHEET.get()),
                    null
            ));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
