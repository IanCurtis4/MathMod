package com.mathmod.registry;

import com.mathmod.block.AccumulatorBlock;
import com.mathmod.MathMod;
import com.mathmod.block.AlloyBlock;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.CipherPixelBlock;
import com.mathmod.block.DemonstrationTableBlock;
import com.mathmod.block.GnomonBlock;
import com.mathmod.block.HoleWheelBlock;
import com.mathmod.block.RollerPlateBlock;
import com.mathmod.block.TracerCrankBlock;
import com.mathmod.block.GreatArcBlock;
import com.mathmod.block.NetworkBoardBlock;
import com.mathmod.block.PlaceSigilBlock;
import com.mathmod.block.RemainderCisternBlock;
import com.mathmod.block.RitualSheetBlock;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.SolidPieceBlock;
import com.mathmod.block.SurfaceChalkBlock;
import com.mathmod.block.WitnessPedestalBlock;
import com.mathmod.block.WitnessPressBlock;
import com.mathmod.seal.SealedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MathMod.MOD_ID);

    public static final DeferredBlock<RuneAnchorBlock> RUNE_ANCHOR = BLOCKS.register(
            "rune_anchor",
            () -> new RuneAnchorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(0.8F)
                    .lightLevel(state -> state.getValue(RuneAnchorBlock.LIT) ? 12 : 0)
                    .noOcclusion())
    );

    public static final DeferredBlock<DemonstrationTableBlock> DEMONSTRATION_TABLE = BLOCKS.register(
            "demonstration_table",
            () -> new DemonstrationTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD))
    );

    public static final DeferredBlock<GnomonBlock> GNOMON = BLOCKS.register(
            "gnomon",
            () -> new GnomonBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(1.5F)
                    .sound(SoundType.DEEPSLATE)
                    .noOcclusion())
    );

    public static final DeferredBlock<RemainderCisternBlock> REMAINDER_CISTERN = BLOCKS.register(
            "remainder_cistern",
            () -> new RemainderCisternBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F)
                    .sound(SoundType.COPPER))
    );

    public static final DeferredBlock<AccumulatorBlock> ACCUMULATOR = BLOCKS.register(
            "accumulator",
            () -> new AccumulatorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(1.5F)
                    .sound(SoundType.COPPER)
                    .lightLevel(state -> state.getValue(AccumulatorBlock.FILL) * 2))
    );

    public static final DeferredBlock<WitnessPedestalBlock> WITNESS_PEDESTAL = BLOCKS.register(
            "witness_pedestal",
            () -> new WitnessPedestalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(1.5F)
                    .sound(SoundType.DEEPSLATE)
                    .noOcclusion())
    );

    public static final DeferredBlock<WitnessPressBlock> WITNESS_PRESS = BLOCKS.register(
            "witness_press",
            () -> new WitnessPressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(1.5F)
                    .sound(SoundType.DEEPSLATE)
                    .noOcclusion())
    );

    public static final DeferredBlock<ChalkGlyphBlock> CHALK_GLYPH = BLOCKS.register(
            "chalk_glyph",
            () -> new ChalkGlyphBlock(BlockBehaviour.Properties.of()
                    .noCollission()
                    .instabreak()
                    .randomTicks()
                    .sound(SoundType.CALCITE)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable())
    );

    /** The same line on a wall or a ceiling. */
    public static final DeferredBlock<SurfaceChalkBlock> SURFACE_CHALK = BLOCKS.register(
            "surface_chalk",
            () -> new SurfaceChalkBlock(BlockBehaviour.Properties.of()
                    .noCollission()
                    .instabreak()
                    .randomTicks()
                    .sound(SoundType.CALCITE)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable())
    );

    /** A piece of an arc. Chalk makes it out of blocks that stand, so it has no item. */
    public static final DeferredBlock<GreatArcBlock> GREAT_ARC = BLOCKS.register(
            "great_arc",
            () -> new GreatArcBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(1.5F)
                    .noOcclusion()
                    .dynamicShape()
                    .pushReaction(PushReaction.BLOCK)
                    .noLootTable())
    );

    public static final DeferredBlock<TracerCrankBlock> TRACER_CRANK = BLOCKS.register(
            "tracer_crank",
            () -> new TracerCrankBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion())
    );

    public static final DeferredBlock<HoleWheelBlock> HOLE_WHEEL = BLOCKS.register(
            "hole_wheel",
            () -> new HoleWheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion())
    );

    public static final DeferredBlock<RollerPlateBlock> ROLLER_PLATE = BLOCKS.register(
            "roller_plate",
            () -> new RollerPlateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(1.5F)
                    .sound(SoundType.STONE)
                    .noOcclusion())
    );

    /** Pressed chalk, for the edges of a piece in the air. */
    public static final DeferredBlock<Block> CHALK_BAR = BLOCKS.register("chalk_bar", () -> new com.mathmod.block.ChalkBarBlock(pressedChalk()));

    /** Pressed mineral chalk, for a path that goes through blocks. */
    public static final DeferredBlock<Block> MINERAL_BAR = BLOCKS.register("mineral_bar", () -> new com.mathmod.block.MineralBarBlock(pressedChalk()));

    /** Pressed chalk, for the corners of a piece in the air. */
    public static final DeferredBlock<Block> CHALK_NODE = BLOCKS.register("chalk_node", () -> new com.mathmod.block.ChalkBarBlock(pressedChalk()));

    /** Nine dregs in a heap. A place beside it is in disorder. */
    public static final DeferredBlock<Block> DREGS_HEAP = BLOCKS.register("dregs_heap", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BROWN)
            .strength(0.6F)
            .sound(net.minecraft.world.level.block.SoundType.GRAVEL)));

    /** A block of a piece in the air. A plumb line makes it out of chalk that stands, so it has no item. */
    public static final DeferredBlock<SolidPieceBlock> SOLID_PIECE = BLOCKS.register(
            "solid_piece",
            () -> new SolidPieceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(0.5F)
                    .noOcclusion()
                    .dynamicShape()
                    .pushReaction(PushReaction.BLOCK)
                    .noLootTable())
    );

    /** Stuck on the side of another block. */
    public static final DeferredBlock<CipherPixelBlock> CIPHER_PIXEL = BLOCKS.register(
            "cipher_pixel",
            () -> new CipherPixelBlock(BlockBehaviour.Properties.of()
                    .noCollission()
                    .instabreak()
                    .randomTicks()
                    .sound(SoundType.CALCITE)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable())
    );
    public static final DeferredBlock<PlaceSigilBlock> PLACE_SIGIL = BLOCKS.register(
            "place_sigil",
            () -> new PlaceSigilBlock(BlockBehaviour.Properties.of()
                    .noCollission()
                    .instabreak()
                    .sound(SoundType.CALCITE)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable())
    );
    public static final DeferredBlock<RitualSheetBlock> RITUAL_SHEET = BLOCKS.register(
            "ritual_sheet",
            () -> new RitualSheetBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .noCollission()
                    .strength(0.2F)
                    .sound(SoundType.CHERRY_LEAVES)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY))
    );

    /** What a chest or a machine is while it is sealed. Chalk that magic closed around it breaks at one blow, and at nothing else. */
    public static final DeferredBlock<SealedBlock> SEALED_BLOCK = BLOCKS.register(
            "sealed_block",
            () -> new SealedBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(0.0F, 3_600_000.0F)
                    .sound(SoundType.CALCITE)
                    .noOcclusion()
                    .dynamicShape()
                    .pushReaction(PushReaction.BLOCK)
                    .noLootTable())
    );

    /** Shows a network of items. */
    public static final DeferredBlock<NetworkBoardBlock> NETWORK_BOARD = BLOCKS.register(
            "network_board",
            () -> new NetworkBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(1.5F)
                    .sound(SoundType.DEEPSLATE)
                    .noOcclusion())
    );

    /** Nine ingots of an alloy. What it is made of says how hard it is. */
    public static final DeferredBlock<AlloyBlock> ALLOY_BLOCK = BLOCKS.register(
            "alloy_block",
            () -> new AlloyBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL))
    );

    private static BlockBehaviour.Properties pressedChalk() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.5F).sound(SoundType.CALCITE);
    }

    private ModBlocks() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
