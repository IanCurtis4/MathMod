package com.mathmod.registry;

import com.mathmod.MathMod;
import com.mathmod.alloy.AlloyContent;
import com.mathmod.item.LaidInstrument;
import com.mathmod.item.BlueprintGuide;
import com.mathmod.item.RowGuide;
import com.mathmod.program.GuidedWorkspaceState;
import com.mathmod.program.ResourceSelection;
import com.mathmod.program.ScopedSourceEnvelope;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramGraphStreamCodecs;
import com.mathmod.cipher.SheetCipher;
import com.mathmod.item.ChalkPowder;
import com.mathmod.item.ChalkStore;
import com.mathmod.seal.SealedContent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.GlobalPos;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MathMod.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ProgramGraph>> PROGRAM =
            DATA_COMPONENTS.registerComponentType("program", builder -> builder
                    .persistent(ProgramGraph.CODEC)
                    .networkSynchronized(ProgramGraphStreamCodecs.NETWORK)
                    .cacheEncoding());

    /** The theorem that chalk held before the Anchor had a list. Only here so that old chalk loads; {@code ChalkPresetStorage} takes it off. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CHALK_PRESET =
            DATA_COMPONENTS.registerComponentType("chalk_preset", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PROGRAM_NAME =
            DATA_COMPONENTS.registerComponentType("program_name", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MANUSCRIPT_ID =
            DATA_COMPONENTS.registerComponentType("manuscript_id", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MATHEMAGICIAN_TRADE =
            DATA_COMPONENTS.registerComponentType("mathemagician_trade", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<ResourceSelection>>> PROGRAM_RESOURCES =
            DATA_COMPONENTS.registerComponentType("program_resources", builder -> builder
                    .persistent(ResourceSelection.CODEC.listOf())
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(ResourceSelection.CODEC.listOf()))
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<String>>> PROGRAM_CUSTOM_ACTIONS =
            DATA_COMPONENTS.registerComponentType("program_custom_actions", builder -> builder
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Codec.STRING.listOf()))
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GuidedWorkspaceState>> PROGRAM_GUIDED_WORKSPACE =
            DATA_COMPONENTS.registerComponentType("program_guided_workspace", builder -> builder
                    .persistent(GuidedWorkspaceState.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(GuidedWorkspaceState.CODEC))
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ScopedSourceEnvelope>> PROGRAM_SCOPED_SOURCE =
            DATA_COMPONENTS.registerComponentType("program_scoped_source", builder -> builder
                    .persistent(ScopedSourceEnvelope.CODEC)
                    .cacheEncoding());

    /** Optional and advisory: absent on talismans inscribed before costs were recorded. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mathmod.program.InscriptionCost>> PROGRAM_INSCRIPTION_COST =
            DATA_COMPONENTS.registerComponentType("program_inscription_cost", builder -> builder
                    .persistent(com.mathmod.program.InscriptionCost.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(com.mathmod.program.InscriptionCost.CODEC))
                    .cacheEncoding());

    /** Where an instrument was laid first. It is not kept with the world, because the drawing may have changed. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LaidInstrument>> LAID_INSTRUMENT =
            DATA_COMPONENTS.registerComponentType("laid_instrument", builder -> builder
                    .networkSynchronized(LaidInstrument.STREAM_CODEC));

    /** Where a cord begins, until it is laid on another place. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> CORD_END =
            DATA_COMPONENTS.registerComponentType("cord_end", builder -> builder
                    .networkSynchronized(GlobalPos.STREAM_CODEC));

    /** True for a cord that reads order instead of heat. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> CORD_READS_ORDER =
            DATA_COMPONENTS.registerComponentType("cord_reads_order", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    /** Blocks of line that the chalk in use has drawn. Whole chalk has none, so it stacks. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHALK_USED =
            DATA_COMPONENTS.registerComponentType("chalk_used", builder -> builder
                    .persistent(Codec.intRange(1, Integer.MAX_VALUE))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ChalkPowder>> CHALK_POWDER =
            DATA_COMPONENTS.registerComponentType("chalk_powder", builder -> builder
                    .persistent(ChalkPowder.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(ChalkPowder.CODEC))
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ChalkStore>> CHALK_STORE =
            DATA_COMPONENTS.registerComponentType("chalk_store", builder -> builder
                    .persistent(ChalkStore.CODEC)
                    .networkSynchronized(ChalkStore.STREAM_CODEC));

    /** The upright drawing in a pocket mould, and how far it is carried. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> POCKET_PROFILE =
            DATA_COMPONENTS.registerComponentType("pocket_profile", builder -> builder
                    .persistent(CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG));

    /** The row of bars that a ruler shows in the air. It is not kept with the world either. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RowGuide>> ROW_GUIDE =
            DATA_COMPONENTS.registerComponentType("row_guide", builder -> builder
                    .networkSynchronized(RowGuide.STREAM_CODEC));

    /** The form of a work on a ritual sheet. Such a sheet has nothing else on it. {@code BlueprintSheets} reads it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> BLUEPRINT =
            DATA_COMPONENTS.registerComponentType("blueprint", builder -> builder
                    .persistent(CustomData.CODEC)
                    .networkSynchronized(CustomData.STREAM_CODEC)
                    .cacheEncoding());

    /** The pieces of a machine that a pocket Tracer keeps, as {@code Machine} writes them. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> TRACER_MACHINE =
            DATA_COMPONENTS.registerComponentType("tracer_machine", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .cacheEncoding());

    /** Where such a sheet shows its form, and how. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlueprintGuide>> BLUEPRINT_GUIDE =
            DATA_COMPONENTS.registerComponentType("blueprint_guide", builder -> builder
                    .persistent(BlueprintGuide.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(BlueprintGuide.CODEC))
                    .cacheEncoding());

    /** The figure that a compass draws. Without it, a circle. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> COMPASS_SHAPE =
            DATA_COMPONENTS.registerComponentType("compass_shape", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .cacheEncoding());

    /** Which Chamber a sealed one was. The world has its items under this number. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHAMBER_NUMBER =
            DATA_COMPONENTS.registerComponentType("chamber_number", builder -> builder
                    .persistent(ExtraCodecs.POSITIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Which sealed block this is, and what it looks like. The world has what it keeps under its number. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SealedContent>> SEALED_BLOCK =
            DATA_COMPONENTS.registerComponentType("sealed_block", builder -> builder
                    .persistent(SealedContent.CODEC)
                    .networkSynchronized(SealedContent.STREAM_CODEC)
                    .cacheEncoding());

    /** The copy of a drawing on a ritual sheet. Without it the sheet is blank. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> SHEET_DRAWING =
            DATA_COMPONENTS.registerComponentType("sheet_drawing", builder -> builder
                    .persistent(CustomData.CODEC)
                    .networkSynchronized(CustomData.STREAM_CODEC)
                    .cacheEncoding());

    /** The Cipher that a ritual sheet teaches. Such a sheet has no drawing. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SheetCipher>> SHEET_CIPHER =
            DATA_COMPONENTS.registerComponentType("sheet_cipher", builder -> builder
                    .persistent(SheetCipher.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(SheetCipher.CODEC))
                    .cacheEncoding());

    /** The magic that a folded sheet carries. {@code FoldedMagic} reads it, and one of a later version stays as it is. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> FOLDED_MAGIC =
            DATA_COMPONENTS.registerComponentType("folded_magic", builder -> builder
                    .persistent(CustomData.CODEC)
                    .networkSynchronized(CustomData.STREAM_CODEC)
                    .cacheEncoding());

    /** What an alloy is made of and what it is like. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AlloyContent>> ALLOY =
            DATA_COMPONENTS.registerComponentType("alloy", builder -> builder
                    .persistent(AlloyContent.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(AlloyContent.CODEC))
                    .cacheEncoding());

    /** How many of the lives of an alloy a pedestal has used up. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ALLOY_WORN =
            DATA_COMPONENTS.registerComponentType("alloy_worn", builder -> builder
                    .persistent(ExtraCodecs.POSITIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModDataComponents() {
    }

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }
}
