package com.mathmod;

import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.RemainderSettingsReloadListener;
import com.mathmod.errand.LooseItems;
import com.mathmod.figure.ChalkWave;
import com.mathmod.cipher.CipherReloadListener;
import com.mathmod.cipher.WorldCipherReloadListener;
import com.mathmod.figure.HandBonusReloadListener;
import com.mathmod.integration.patchouli.FieldManualOpenScheduler;
import com.mathmod.program.ConstructFlightManager;
import com.mathmod.knowledge.KnowledgeCommands;
import com.mathmod.dimension.DimensionConstantsReloadListener;
import com.mathmod.knowledge.KnowledgeEvents;
import com.mathmod.knowledge.KnowledgeDefinitions;
import com.mathmod.knowledge.KnowledgeDefinitionReloadListener;
import com.mathmod.manuscript.ManuscriptDefinitionReloadListener;
import com.mathmod.network.ManuscriptTitlesPayload;
import com.mathmod.physics.PhysicalProfileReloadListener;
import com.mathmod.environment.EnvironmentalFieldReloadListener;
import com.mathmod.network.ModNetworking;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModCreativeTabs;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModLootModifiers;
import com.mathmod.registry.ModRecipes;
import com.mathmod.registry.ModMenus;
import com.mathmod.registry.ModMobEffects;
import com.mathmod.registry.ModPoiTypes;
import com.mathmod.registry.ModVillagers;
import com.mathmod.registry.ModStructures;
import com.mathmod.registry.ModStructurePieces;
import com.mathmod.structure.StructureRuleReloadListener;
import com.mathmod.acquisition.MathemagicianTrades;
import com.mathmod.acquisition.RuinMapSettingsReloadListener;
import com.mathmod.ruin.GreatRuinReloadListener;
import com.mathmod.acquisition.RuinMaps;
import com.mathmod.acquisition.MathemagicianOfferReconciler;
import com.mathmod.knowledge.ExperienceReloadListener;
import com.mathmod.ruin.RuinRarityReloadListener;
import com.mathmod.ruin.SmallRuins;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.ritual.NetworkCalls;
import com.mathmod.seal.SealCommand;
import com.mathmod.seal.SealWork;
import com.mathmod.tables.BalanceReloadListener;
import com.mathmod.tables.PropertyReloadListener;
import com.mathmod.tables.MagicTablesReloadListener;
import com.mathmod.tables.RitualReloadListener;
import com.mathmod.tables.TheoremCommand;
import com.mathmod.tables.TheoremReloadListener;
import com.mathmod.tables.TradeReloadListener;
import com.mathmod.worldgen.VillageHouses;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

@Mod(MathMod.MOD_ID)
public final class MathMod {
    public static final String MOD_ID = "mathmod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MathMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, MathModServerConfig.SPEC);
        ModAttachments.register(modEventBus);
        ModDataComponents.register(modEventBus);
        ModMobEffects.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModPoiTypes.register(modEventBus);
        ModVillagers.register(modEventBus);
        ModStructures.register(modEventBus);
        ModStructurePieces.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModRecipes.register(modEventBus);
        ModLootModifiers.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(MathModServerConfig::onConfigLoading);
        modEventBus.addListener(MathModServerConfig::onConfigReloading);
        modEventBus.addListener(ModNetworking::register);
        NeoForge.EVENT_BUS.addListener(FieldManualOpenScheduler::onServerTick);
        NeoForge.EVENT_BUS.addListener(ConstructFlightManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(ChalkWave::onLevelTick);
        NeoForge.EVENT_BUS.addListener(LooseItems::onDrops);
        NeoForge.EVENT_BUS.addListener(SealWork::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(KnowledgeCommands::register);
        NeoForge.EVENT_BUS.addListener(MathemagicianTrades::onVillagerTrades);
        NeoForge.EVENT_BUS.addListener(MathemagicianOfferReconciler::onServerTick);
        NeoForge.EVENT_BUS.addListener(RuinMaps::onTalk);
        NeoForge.EVENT_BUS.addListener(RuinMapSettingsReloadListener::register);
        NeoForge.EVENT_BUS.addListener(RuinMapSettingsReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(RuinMaps::onServerStopped);
        // Before the ones that ask whether a rune exists.
        NeoForge.EVENT_BUS.addListener(MagicTablesReloadListener::register);
        NeoForge.EVENT_BUS.addListener(MagicTablesReloadListener::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(MagicTablesReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(BalanceReloadListener::register);
        NeoForge.EVENT_BUS.addListener(BalanceReloadListener::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(BalanceReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(PropertyReloadListener::register);
        NeoForge.EVENT_BUS.addListener(PropertyReloadListener::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(PropertyReloadListener::onServerStopped);
        // After the runes, which theorems are made of, and before what teaches theorems.
        NeoForge.EVENT_BUS.addListener(TheoremReloadListener::register);
        NeoForge.EVENT_BUS.addListener(TheoremReloadListener::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(TheoremReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(TheoremCommand::register);
        NeoForge.EVENT_BUS.addListener(SealCommand::register);
        NeoForge.EVENT_BUS.addListener(NetworkCalls::register);
        NeoForge.EVENT_BUS.addListener(NetworkCalls::onServerTick);
        NeoForge.EVENT_BUS.addListener(NetworkCalls::onServerStopped);
        NeoForge.EVENT_BUS.addListener(RitualReloadListener::register);
        NeoForge.EVENT_BUS.addListener(RitualReloadListener::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(RitualReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(SmallRuins::register);
        NeoForge.EVENT_BUS.addListener(RuinRarityReloadListener::register);
        NeoForge.EVENT_BUS.addListener(SmallRuins::onServerStopped);
        NeoForge.EVENT_BUS.addListener(TradeReloadListener::register);
        NeoForge.EVENT_BUS.addListener(TradeReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(GreatRuinReloadListener::register);
        NeoForge.EVENT_BUS.addListener(GreatRuinReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(VillageHouses::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(KnowledgeEvents::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(KnowledgeEvents::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener(KnowledgeDefinitionReloadListener::register);
        NeoForge.EVENT_BUS.addListener(ManuscriptDefinitionReloadListener::register);
        NeoForge.EVENT_BUS.addListener(ManuscriptTitlesPayload::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(PhysicalProfileReloadListener::register);
        NeoForge.EVENT_BUS.addListener(EnvironmentalFieldReloadListener::register);
        NeoForge.EVENT_BUS.addListener(DimensionConstantsReloadListener::register);
        NeoForge.EVENT_BUS.addListener(DimensionConstantsReloadListener::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(DimensionConstantsReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(HandBonusReloadListener::register);
        NeoForge.EVENT_BUS.addListener(HandBonusReloadListener::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(HandBonusReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(CipherReloadListener::register);
        NeoForge.EVENT_BUS.addListener(CipherReloadListener::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(CipherReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(WorldCipherReloadListener::register);
        NeoForge.EVENT_BUS.addListener(ExperienceReloadListener::register);
        NeoForge.EVENT_BUS.addListener(WorldCipherReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(RemainderSettingsReloadListener::register);
        NeoForge.EVENT_BUS.addListener(RemainderSettingsReloadListener::onServerStopped);
        NeoForge.EVENT_BUS.addListener(StructureRuleReloadListener::register);
        NeoForge.EVENT_BUS.addListener(StructureRuleReloadListener::onServerStopped);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            MathModRuneBootstrap.bootstrap();
            KnowledgeDefinitions.validateRuntime(MathModRuneBootstrap.registry());
            LOGGER.info("Registered {} MathMod rune definitions", MathModRuneBootstrap.registry().definitions().size());
        });
    }
}
