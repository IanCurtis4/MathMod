package com.mathmod.registry;

import com.mathmod.MathMod;
import com.mathmod.alloy.AlloyBlockItem;
import com.mathmod.alloy.AlloyIngotItem;
import com.mathmod.alloy.AlloyTools;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.item.BuilderHandItem;
import com.mathmod.item.ChalkCaseItem;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.CordItem;
import com.mathmod.item.DescribedBlockItem;
import com.mathmod.item.DregsItem;
import com.mathmod.item.FieldManuscriptItem;
import com.mathmod.item.FieldLedgerItem;
import com.mathmod.item.FieldLensItem;
import com.mathmod.item.InstrumentItem;
import com.mathmod.item.MineralBarItem;
import com.mathmod.item.MineralChalkItem;
import com.mathmod.item.PlumbItem;
import com.mathmod.item.PocketMouldItem;
import com.mathmod.item.PreparedWitnessItem;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.item.RitualSheetItem;
import com.mathmod.item.RuneAnchorItem;
import com.mathmod.item.SealedChamberItem;
import com.mathmod.item.TracerItem;
import com.mathmod.program.PreparedWitnesses;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.seal.SealedBlockItem;
import com.mathmod.tables.Fields;
import com.mathmod.tables.Prices;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MathMod.MOD_ID);

    public static final DeferredItem<ProgrammedTalismanItem> PROGRAMMED_TALISMAN = ITEMS.register(
            "programmed_talisman",
            () -> new ProgrammedTalismanItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<ChalkItem> CHALK = ITEMS.register(
            "chalk",
            () -> new ChalkItem(ModBlocks.CHALK_GLYPH.get(), ChalkColor.WHITE, false, new Item.Properties())
    );

    /** Chalk in the colour of each quantity, in presentation order. */
    public static final Map<ChalkColor, DeferredItem<ChalkItem>> DYED_CHALK = dyedChalk();

    /** The same colours, white first, with wax. */
    public static final Map<ChalkColor, DeferredItem<ChalkItem>> WAXED_CHALK = waxedChalk();

    /** White chalk with the powder of any gem or metal. */
    public static final DeferredItem<MineralChalkItem> MINERAL_CHALK = ITEMS.register("mineral_chalk", () -> new MineralChalkItem(ModBlocks.CHALK_GLYPH.get(), new Item.Properties()));

    public static ChalkItem chalk(ChalkColor color, boolean waxed) {
        return waxed ? WAXED_CHALK.get(color).get() : color == ChalkColor.WHITE ? CHALK.get() : DYED_CHALK.get(color).get();
    }

    public static final DeferredItem<InstrumentItem> RULER = instrument("ruler", InstrumentItem.Kind.RULER);
    public static final DeferredItem<InstrumentItem> DRAWING_COMPASS = instrument("drawing_compass", InstrumentItem.Kind.COMPASS);
    public static final DeferredItem<InstrumentItem> SET_SQUARE = instrument("set_square", InstrumentItem.Kind.SET_SQUARE);
    public static final DeferredItem<InstrumentItem> MARKING_STRING = instrument("marking_string", InstrumentItem.Kind.STRING);
    public static final DeferredItem<InstrumentItem> TOOTHED_WHEEL = instrument("toothed_wheel", InstrumentItem.Kind.GEAR);

    public static final DeferredItem<PlumbItem> PLUMB = ITEMS.register("plumb", () -> new PlumbItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<CordItem> CORD = ITEMS.register("cord", () -> new CordItem(new Item.Properties()));
    public static final DeferredItem<FieldLensItem> FIELD_LENS = ITEMS.register("field_lens", () -> new FieldLensItem(new Item.Properties()));
    public static final DeferredItem<ChalkCaseItem> CHALK_CASE = ITEMS.register("chalk_case", () -> new ChalkCaseItem(new Item.Properties()));
    public static final DeferredItem<PocketMouldItem> POCKET_MOULD = ITEMS.register("pocket_mould", () -> new PocketMouldItem(new Item.Properties()));

    public static final DeferredItem<DescribedBlockItem> TRACER_CRANK = ITEMS.register(
            "tracer_crank",
            () -> new DescribedBlockItem(ModBlocks.TRACER_CRANK.get(), new Item.Properties())
    );

    public static final DeferredItem<DescribedBlockItem> HOLE_WHEEL = ITEMS.register(
            "hole_wheel",
            () -> new DescribedBlockItem(ModBlocks.HOLE_WHEEL.get(), new Item.Properties())
    );

    public static final DeferredItem<DescribedBlockItem> ROLLER_PLATE = ITEMS.register(
            "roller_plate",
            () -> new DescribedBlockItem(ModBlocks.ROLLER_PLATE.get(), new Item.Properties())
    );

    public static final DeferredItem<TracerItem> POCKET_TRACER = ITEMS.register("pocket_tracer", () -> new TracerItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BuilderHandItem> BUILDERS_HAND = ITEMS.register("builders_hand", () -> new BuilderHandItem(new Item.Properties()));

    public static final DeferredItem<DescribedBlockItem> CHALK_BAR = ITEMS.register(
            "chalk_bar",
            () -> new DescribedBlockItem(ModBlocks.CHALK_BAR.get(), new Item.Properties())
    );

    public static final DeferredItem<MineralBarItem> MINERAL_BAR = ITEMS.register("mineral_bar", () -> new MineralBarItem(ModBlocks.MINERAL_BAR.get(), new Item.Properties()));

    public static final DeferredItem<DescribedBlockItem> CHALK_NODE = ITEMS.register(
            "chalk_node",
            () -> new DescribedBlockItem(ModBlocks.CHALK_NODE.get(), new Item.Properties())
    );

    public static final DeferredItem<DescribedBlockItem> DREGS_HEAP = ITEMS.register(
            "dregs_heap",
            () -> new DescribedBlockItem(ModBlocks.DREGS_HEAP.get(), new Item.Properties())
    );

    public static final DeferredItem<RuneAnchorItem> RUNE_ANCHOR = ITEMS.register(
            "rune_anchor",
            () -> new RuneAnchorItem(ModBlocks.RUNE_ANCHOR.get(), new Item.Properties())
    );

    public static final DeferredItem<RitualSheetItem> RITUAL_SHEET = ITEMS.register(
            "ritual_sheet",
            () -> new RitualSheetItem(ModBlocks.RITUAL_SHEET.get(), new Item.Properties())
    );

    /** Only a Chamber with something in it leaves one. There is no recipe. */
    public static final DeferredItem<SealedChamberItem> SEALED_CHAMBER = ITEMS.register(
            "sealed_chamber",
            () -> new SealedChamberItem(new Item.Properties().stacksTo(1).fireResistant())
    );

    /** Only the Seal makes one, out of a block that keeps something. There is no recipe. */
    public static final DeferredItem<SealedBlockItem> SEALED_BLOCK = ITEMS.register(
            "sealed_block",
            () -> new SealedBlockItem(ModBlocks.SEALED_BLOCK.get(), new Item.Properties().stacksTo(1).fireResistant())
    );

    public static final DeferredItem<DescribedBlockItem> NETWORK_BOARD = ITEMS.register(
            "network_board",
            () -> new DescribedBlockItem(ModBlocks.NETWORK_BOARD.get(), new Item.Properties())
    );

    public static final DeferredItem<DescribedBlockItem> DEMONSTRATION_TABLE = ITEMS.register(
            "demonstration_table",
            () -> new DescribedBlockItem(ModBlocks.DEMONSTRATION_TABLE.get(), new Item.Properties())
    );

    public static final DeferredItem<DescribedBlockItem> GNOMON = ITEMS.register(
            "gnomon",
            () -> new DescribedBlockItem(ModBlocks.GNOMON.get(), new Item.Properties())
    );

    public static final DeferredItem<DescribedBlockItem> REMAINDER_CISTERN = ITEMS.register(
            "remainder_cistern",
            () -> new DescribedBlockItem(ModBlocks.REMAINDER_CISTERN.get(), new Item.Properties())
    );

    public static final DeferredItem<DescribedBlockItem> ACCUMULATOR = ITEMS.register(
            "accumulator",
            () -> new DescribedBlockItem(ModBlocks.ACCUMULATOR.get(), new Item.Properties())
    );

    public static final DeferredItem<DescribedBlockItem> WITNESS_PEDESTAL = ITEMS.register(
            "witness_pedestal",
            () -> new DescribedBlockItem(ModBlocks.WITNESS_PEDESTAL.get(), new Item.Properties())
    );

    public static final DeferredItem<DescribedBlockItem> WITNESS_PRESS = ITEMS.register(
            "witness_press",
            () -> new DescribedBlockItem(ModBlocks.WITNESS_PRESS.get(), new Item.Properties(), () -> new Object[]{Fields.plain(Prices.PRESS_TICKS.now() / 20.0D)})
    );

    public static final DeferredItem<FieldManuscriptItem> FIELD_MANUSCRIPT = ITEMS.register(
            "field_manuscript",
            () -> new FieldManuscriptItem(new Item.Properties()
                    .stacksTo(16)
                    .component(
                            ModDataComponents.MANUSCRIPT_ID.get(),
                            "mathmod:rotated_horizon"
                    ))
    );

    public static final DeferredItem<FieldLedgerItem> FIELD_LEDGER = ITEMS.register(
            "field_ledger",
            () -> new FieldLedgerItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<Item> VITAL_SALT = reagent("vital_salt");
    public static final DeferredItem<Item> MERCURIAL_DRAUGHT = reagent("mercurial_draught");
    public static final DeferredItem<Item> UMBRAL_POWDER = reagent("umbral_powder");
    public static final DeferredItem<Item> NOCTILUCENT_LENS = reagent("noctilucent_lens");
    public static final DeferredItem<Item> GRAVE_SALT = reagent("grave_salt");
    public static final DeferredItem<Item> BINDING_RESIN = reagent("binding_resin");
    public static final DeferredItem<Item> HOMUNCULAR_MATRIX = reagent("homuncular_matrix");
    public static final DeferredItem<Item> AXIOMATIC_INK = reagent("axiomatic_ink");
    public static final DeferredItem<Item> RECURSIVE_SEAL = reagent("recursive_seal");

    /** What is left of raw matter when a disc took its entropy away. It ages what it is put on. */
    public static final DeferredItem<DregsItem> DREGS = ITEMS.register("dregs", () -> new DregsItem(new Item.Properties()));

    /** What the crucible pours. The stack says of what. */
    public static final DeferredItem<AlloyIngotItem> ALLOY_INGOT = ITEMS.register("alloy_ingot", () -> new AlloyIngotItem(new Item.Properties()));

    public static final DeferredItem<AlloyBlockItem> ALLOY_BLOCK = ITEMS.register("alloy_block", () -> new AlloyBlockItem(ModBlocks.ALLOY_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<AlloyTools.Pickaxe> ALLOY_PICKAXE = ITEMS.register("alloy_pickaxe", AlloyTools.Pickaxe::new);
    public static final DeferredItem<AlloyTools.Axe> ALLOY_AXE = ITEMS.register("alloy_axe", AlloyTools.Axe::new);
    public static final DeferredItem<AlloyTools.Shovel> ALLOY_SHOVEL = ITEMS.register("alloy_shovel", AlloyTools.Shovel::new);
    public static final DeferredItem<AlloyTools.Sword> ALLOY_SWORD = ITEMS.register("alloy_sword", AlloyTools.Sword::new);

    /** What the Witness Press makes, by quantity, in presentation order. */
    public static final Map<String, DeferredItem<PreparedWitnessItem>> PREPARED_WITNESSES = preparedWitnesses();

    private ModItems() {
    }

    private static Map<ChalkColor, DeferredItem<ChalkItem>> dyedChalk() {
        Map<ChalkColor, DeferredItem<ChalkItem>> chalk = new EnumMap<>(ChalkColor.class);
        ChalkColor.DYED.forEach(color -> chalk.put(color, ITEMS.register(
                color.id() + "_chalk", () -> new ChalkItem(ModBlocks.CHALK_GLYPH.get(), color, false, new Item.Properties()))));
        return Collections.unmodifiableMap(chalk);
    }

    private static Map<ChalkColor, DeferredItem<ChalkItem>> waxedChalk() {
        Map<ChalkColor, DeferredItem<ChalkItem>> chalk = new EnumMap<>(ChalkColor.class);
        for (ChalkColor color : ChalkColor.values()) {
            chalk.put(color, ITEMS.register(color == ChalkColor.WHITE ? "waxed_chalk" : "waxed_" + color.id() + "_chalk",
                    () -> new ChalkItem(ModBlocks.CHALK_GLYPH.get(), color, true, new Item.Properties())));
        }
        return Collections.unmodifiableMap(chalk);
    }

    private static Map<String, DeferredItem<PreparedWitnessItem>> preparedWitnesses() {
        Map<String, DeferredItem<PreparedWitnessItem>> witnesses = new LinkedHashMap<>();
        ProgramQuantities.canonicalIds().forEach(quantity ->
                witnesses.put(quantity, ITEMS.register(
                        PreparedWitnesses.id(quantity), () -> new PreparedWitnessItem(new Item.Properties()))));
        return Collections.unmodifiableMap(witnesses);
    }

    private static DeferredItem<InstrumentItem> instrument(String id, InstrumentItem.Kind kind) {
        return ITEMS.register(id, () -> new InstrumentItem(kind, new Item.Properties().stacksTo(1)));
    }

    private static DeferredItem<Item> reagent(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
