package com.mathmod.client;

import com.mathmod.block.ChalkPowderBlockEntity;
import com.mathmod.item.ChalkPowder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.BlockAndTintGetter;
import java.util.OptionalInt;
import com.mathmod.fold.FoldedMagic;
import com.mathmod.MathMod;
import com.mathmod.block.AlloyBlockEntity;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.client.screen.CipherPictureTooltip;
import com.mathmod.client.screen.ProofDeskScreen;
import com.mathmod.client.screen.RuneProgrammerScreen;
import com.mathmod.client.screen.TalismanResourcesScreen;
import com.mathmod.client.screen.FieldLedgerScreen;
import com.mathmod.client.screen.ManuscriptReaderScreen;
import com.mathmod.client.screen.NetworkBoardScreen;
import com.mathmod.item.CipherPicture;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModMenus;
import com.mathmod.screen.RuneProgrammerMenu;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.jetbrains.annotations.Nullable;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = MathMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MathModClient {
    private MathModClient() {
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.RUNE_PROGRAMMER.get(), MathModClient::proofScreen);
        event.register(ModMenus.TALISMAN_RESOURCES.get(), TalismanResourcesScreen::new);
        event.register(ModMenus.FIELD_LEDGER.get(), FieldLedgerScreen::new);
        event.register(ModMenus.NETWORK_BOARD.get(), NetworkBoardScreen::new);
        event.register(ModMenus.MANUSCRIPT_READER.get(), ManuscriptReaderScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.WITNESS_PEDESTAL.get(), WitnessPedestalRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PLACE_SIGIL.get(), PlaceSigilRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RITUAL_SHEET.get(), RitualSheetRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RUNE_ANCHOR.get(), RuneAnchorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SOLID_PIECE.get(), SolidPieceRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SEALED_BLOCK.get(), SealedBlockRenderer::new);
    }

    @SubscribeEvent
    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Nullable
            private SealedBlockRenderer.Item renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new SealedBlockRenderer.Item();
                }
                return renderer;
            }
        }, ModItems.SEALED_BLOCK.get());
    }

    /** An arc gets its look from the blocks that it was made of. */
    @SubscribeEvent
    public static void bendArcs(ModelEvent.ModifyBakingResult event) {
        event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(ModBlocks.GREAT_ARC.get().defaultBlockState()), (place, plain) -> new GreatArcModel(plain));
        event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(ModBlocks.SOLID_PIECE.get().defaultBlockState()), (place, plain) -> new SolidPieceModel(plain));
    }

    /** A folded sheet looks like a letter, so that nobody takes it for one that teaches. */
    @SubscribeEvent
    public static void registerItemLooks(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.ALLOY_INGOT.get(), MathMod.id("crystal"),
                (stack, level, holder, seed) -> stack.has(ModDataComponents.ALLOY.get()) && stack.get(ModDataComponents.ALLOY.get()).crystal() ? 1.0F : 0.0F));
        event.enqueueWork(() -> ItemProperties.register(ModItems.RITUAL_SHEET.get(), ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, "folded"),
                (stack, level, holder, seed) -> FoldedMagic.isOn(stack) ? 1.0F : 0.0F));
    }

    /** The metal of an alloy has the color of what is in it. */
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 0 && stack.has(ModDataComponents.ALLOY.get()) ? 0xFF000000 | stack.get(ModDataComponents.ALLOY.get()).sheet().color() : -1, ModItems.ALLOY_INGOT.get(), ModItems.ALLOY_BLOCK.get(),
                ModItems.ALLOY_PICKAXE.get(), ModItems.ALLOY_AXE.get(), ModItems.ALLOY_SHOVEL.get(), ModItems.ALLOY_SWORD.get());
        event.register((stack, layer) -> layer == 0 ? ChalkPowder.in(stack).map(powder -> chalky(powder.color())).orElse(-1) : -1, ModItems.MINERAL_CHALK.get(), ModItems.MINERAL_BAR.get());
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, layer) -> layer == 0 && level != null && pos != null && level.getBlockEntity(pos) instanceof AlloyBlockEntity block
                ? block.content().map(content -> content.sheet().color()).orElse(-1) : -1, ModBlocks.ALLOY_BLOCK.get());
        event.register((state, level, pos, layer) -> state.getValue(ChalkGlyphBlock.WAX) == ChalkGlyphBlock.Wax.NONE ? -1 : powder(level, pos).orElse(ChalkFloor.WAX), ModBlocks.CHALK_GLYPH.get());
        event.register((state, level, pos, layer) -> powder(level, pos).orElse(level != null && pos != null && level.getBlockEntity(pos) instanceof ChalkPowderBlockEntity line && line.waxed() ? ChalkFloor.WAX : -1), ModBlocks.SURFACE_CHALK.get(), ModBlocks.MINERAL_BAR.get());
    }

    /** The color of a mineral chalk, lighter than its material, so that a dark one is still seen on stone. */
    private static OptionalInt powder(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        return level == null || pos == null ? OptionalInt.empty()
                : ChalkPowderBlockEntity.in(level, pos).map(powder -> OptionalInt.of(chalky(powder.color()))).orElse(OptionalInt.empty());
    }

    private static int chalky(int color) {
        return FastColor.ARGB32.lerp(0.3F, 0xFF000000 | color, 0xFFFFFFFF);
    }

    @SubscribeEvent
    public static void registerTooltips(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(CipherPicture.class, CipherPictureTooltip::new);
    }

    /** The Proof Desk. The previews of the older screen still open it directly. */
    private static AbstractContainerScreen<RuneProgrammerMenu> proofScreen(
            RuneProgrammerMenu menu, Inventory inventory, Component title) {
        return UiPreviewHarness.active() || VisualCheckHarness.showsLaboratory()
                ? new RuneProgrammerScreen(menu, inventory, title)
                : new ProofDeskScreen(menu, inventory, title);
    }
}
