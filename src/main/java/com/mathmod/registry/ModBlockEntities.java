package com.mathmod.registry;

import com.mathmod.block.AccumulatorBlockEntity;
import com.mathmod.MathMod;
import com.mathmod.block.AlloyBlockEntity;
import com.mathmod.block.ChalkPowderBlockEntity;
import com.mathmod.block.GnomonBlockEntity;
import com.mathmod.block.GreatArcBlockEntity;
import com.mathmod.block.PlaceSigilBlockEntity;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RollerPlateBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.block.WitnessPressBlockEntity;
import com.mathmod.seal.SealedBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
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

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RollerPlateBlockEntity>> ROLLER_PLATE =
            BLOCK_ENTITIES.register("roller_plate", () -> new BlockEntityType<>(
                    RollerPlateBlockEntity::new,
                    Set.of(ModBlocks.ROLLER_PLATE.get()),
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

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlaceSigilBlockEntity>> PLACE_SIGIL =
            BLOCK_ENTITIES.register("place_sigil", () -> new BlockEntityType<>(
                    PlaceSigilBlockEntity::new,
                    Set.of(ModBlocks.PLACE_SIGIL.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AccumulatorBlockEntity>> ACCUMULATOR =
            BLOCK_ENTITIES.register("accumulator", () -> new BlockEntityType<>(
                    AccumulatorBlockEntity::new,
                    Set.of(ModBlocks.ACCUMULATOR.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RitualSheetBlockEntity>> RITUAL_SHEET =
            BLOCK_ENTITIES.register("ritual_sheet", () -> new BlockEntityType<>(
                    RitualSheetBlockEntity::new,
                    Set.of(ModBlocks.RITUAL_SHEET.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WitnessPressBlockEntity>> WITNESS_PRESS =
            BLOCK_ENTITIES.register("witness_press", () -> new BlockEntityType<>(
                    WitnessPressBlockEntity::new,
                    Set.of(ModBlocks.WITNESS_PRESS.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GreatArcBlockEntity>> GREAT_ARC =
            BLOCK_ENTITIES.register("great_arc", () -> new BlockEntityType<>(
                    GreatArcBlockEntity::new,
                    Set.of(ModBlocks.GREAT_ARC.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SealedBlockEntity>> SEALED_BLOCK =
            BLOCK_ENTITIES.register("sealed_block", () -> new BlockEntityType<>(
                    SealedBlockEntity::new,
                    Set.of(ModBlocks.SEALED_BLOCK.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolidPieceBlockEntity>> SOLID_PIECE =
            BLOCK_ENTITIES.register("solid_piece", () -> new BlockEntityType<>(
                    SolidPieceBlockEntity::new,
                    Set.of(ModBlocks.SOLID_PIECE.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlloyBlockEntity>> ALLOY_BLOCK =
            BLOCK_ENTITIES.register("alloy_block", () -> new BlockEntityType<>(
                    AlloyBlockEntity::new,
                    Set.of(ModBlocks.ALLOY_BLOCK.get()),
                    null
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChalkPowderBlockEntity>> CHALK_POWDER =
            BLOCK_ENTITIES.register("chalk_powder", () -> new BlockEntityType<>(
                    ChalkPowderBlockEntity::new,
                    Set.of(ModBlocks.CHALK_GLYPH.get(), ModBlocks.SURFACE_CHALK.get(), ModBlocks.MINERAL_BAR.get()),
                    null
            ));

    private ModBlockEntities() {
    }

    /** What hoppers, pipes and networks reach. An Anchor has its offerings or, as a Chamber, what it keeps. The Cistern stays closed, because Remainder is not an item. */
    private static void open(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, WITNESS_PRESS.get(), (press, side) -> press.handler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RUNE_ANCHOR.get(), (anchor, side) -> anchor.items());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ACCUMULATOR.get(), (battery, side) -> battery.energy());
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
        modEventBus.addListener(ModBlockEntities::open);
    }
}
