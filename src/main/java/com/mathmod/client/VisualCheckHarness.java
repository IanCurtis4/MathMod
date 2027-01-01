package com.mathmod.client;

import com.mathmod.item.MineralChalkRecipe;
import com.mathmod.item.ChalkPowder;
import com.mathmod.cipher.KeptCipher;
import com.mathmod.cipher.WrittenCipher;
import com.google.gson.JsonParser;
import net.minecraft.world.item.component.CustomData;
import com.mathmod.fold.FoldedMagic;
import com.mathmod.great.Roll;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.animal.Pig;
import java.util.Optional;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.client.screen.CipherGapsScreen;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.Gap;
import com.mathmod.registry.ModAttachments;
import com.mathmod.item.CipherScribe;
import com.mathmod.item.CipherTalisman;
import com.mathmod.client.screen.KeepCipherScreen;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.cipher.CipherBook;
import com.mathmod.cipher.Cipher;
import com.mathmod.block.PlaceSigilBlockEntity;
import com.mathmod.drawing.FallLine;
import com.mathmod.drawing.AlloyDisc;
import com.mathmod.client.screen.NodeSignScreen;
import com.mathmod.block.SolidPieces;
import com.mathmod.errand.PropertyWords;
import com.mathmod.place.PlaceValues;
import com.mathmod.place.PlaceValue;
import com.mathmod.client.screen.PlaceValuesScreen;
import org.jetbrains.annotations.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.core.component.DataComponents;
import com.mathmod.worldgen.VillageHouses;
import com.mathmod.worldgen.MathemagicianVillageElement;
import com.mathmod.ruin.ProofHouse;
import com.mathmod.ruin.SanctuaryPlan;
import com.mathmod.ritual.SunCourse;
import com.mathmod.ritual.RitualAltar;
import com.mathmod.MathMod;
import com.mathmod.client.screen.CiphersScreen;
import com.mathmod.acquisition.MathemagicianOfferReconciler;
import com.mathmod.cipher.WorldCiphers;
import com.mathmod.item.CipherSheets;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.alloy.AlloyContent;
import com.mathmod.alloy.AlloyTools;
import com.mathmod.alloy.Sheets;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.ChalkPowderBlockEntity;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.NetworkBoardBlock;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RitualSheetBlock;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.block.WitnessPressBlock;
import com.mathmod.client.screen.ChalkFunctionScreen;
import com.mathmod.client.screen.GuideScreen;
import com.mathmod.client.screen.ManuscriptReaderScreen;
import com.mathmod.client.screen.NetworkBoardScreen;
import com.mathmod.client.screen.ProofDeskScreen;
import com.mathmod.client.screen.RitualSceneScreen;
import com.mathmod.client.screen.RuneProgrammerScreen;
import com.mathmod.client.screen.SignPaletteScreen;
import com.mathmod.client.screen.TalismanResourcesScreen;
import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.figure.ChalkWave;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatShell;
import com.mathmod.great.Motion;
import com.mathmod.great.Outline;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.Lessons;
import com.mathmod.guide.Step;
import com.mathmod.item.InstrumentItem;
import com.mathmod.item.LaidInstrument;
import com.mathmod.block.PlaceSigilBlockEntity;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.ChalkPieces;
import com.mathmod.item.ChalkScribe;
import com.mathmod.item.ChalkStore;
import com.mathmod.item.HeldButton;
import com.mathmod.item.LearnedShapes;
import com.mathmod.item.MineralBarRecipe;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.item.SealedChamberItem;
import com.mathmod.knowledge.Experience;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.knowledge.Notebook;
import com.mathmod.knowledge.PlayerKnowledge;
import com.mathmod.library.Target;
import com.mathmod.network.RitualMarkPayload;
import com.mathmod.network.RitualReachPayload;
import com.mathmod.network.RitualSceneRequestPayload;
import com.mathmod.network.RitualTagPayload;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.InscriptionCost;
import com.mathmod.program.ItemSelectors;
import com.mathmod.program.PlayerProgramCosts;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.TalismanPreset;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModVillagers;
import com.mathmod.ritual.ChamberRule;
import com.mathmod.ritual.PeopleRule;
import com.mathmod.ruin.Ruin;
import com.mathmod.ruin.GreatRuin;
import com.mathmod.ruin.GreatRuinPlan;
import com.mathmod.ruin.RuinPlan;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.RuneAspect;
import com.mathmod.scene.RitualLink.Role;
import com.mathmod.scene.RitualScenes;
import com.mathmod.solid.Node;
import com.mathmod.structure.Cell;
import com.mathmod.structure.StructureScan;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import com.mathmod.util.NamespacedId;
import com.mojang.serialization.JsonOps;
import com.mathmod.worldgen.GreatRuinPiece;
import com.mathmod.worldgen.SmallRuinPiece;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.Collection;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

import org.lwjgl.glfw.GLFW;

import java.util.stream.IntStream;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * One client session that captures screens, manual pages and placed blocks in a new flat world.
 * Disabled unless {@code MATHMOD_VISUAL_CHECK} holds a locale. See {@code docs/UI_PREVIEWS.md}.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
public final class VisualCheckHarness {
    private static final String LOCALE = env("MATHMOD_VISUAL_CHECK");
    /**
     * Comma-separated groups: desk, spells, resources, programmer, manual, world, chalk, figures, triggers, circles, learned, signs,
     * readings, colors, altars, rituals, items, villager, datapack. Empty means all.
     */
    private static final String GROUPS = env("MATHMOD_VISUAL_CHECK_GROUPS");
    /** The seed of a world with its own land instead of the flat one. */
    private static final String SEED = env("MATHMOD_VISUAL_CHECK_SEED");
    private static final int[][] SIZES = {{1024, 800}, {640, 480}};
    private static final BlockPos STAGE = new BlockPos(0, 200, 0);

    private static final List<BooleanSupplier> STEPS = new ArrayList<>();
    private static int step;
    private static int waited;
    private static boolean started;
    private static volatile boolean languageReady;
    private static volatile boolean serverDone;
    private static String pendingShot;
    private static boolean shotDone;
    private static boolean laboratoryScene;

    private VisualCheckHarness() {
    }

    /** The older screen's captures open it directly instead of the Proof Desk. */
    static boolean showsLaboratory() {
        return laboratoryScene;
    }

    private static String env(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value.trim();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (LOCALE.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!started) {
            if (minecraft.screen instanceof TitleScreen && minecraft.getOverlay() == null) {
                started = true;
                buildSteps(minecraft);
            }
            return;
        }
        if (step >= STEPS.size()) {
            return;
        }
        waited++;
        if (STEPS.get(step).getAsBoolean()) {
            step++;
            waited = 0;
            if (step == STEPS.size()) {
                MathMod.LOGGER.info("Visual check finished");
                minecraft.stop();
            }
        } else if (waited > (SEED.isEmpty() ? 1_200 : 12_000)) {
            MathMod.LOGGER.error("Visual check stuck at step {}, screen {}", step, minecraft.screen);
            step = STEPS.size();
            minecraft.stop();
        }
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Post event) {
        if (pendingShot == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        String name = "visual-check/" + pendingShot + ".png";
        pendingShot = null;
        new File(minecraft.gameDirectory, "screenshots/visual-check").mkdirs();
        RenderSystem.disableScissor();
        Screenshot.grab(minecraft.gameDirectory, name, minecraft.getMainRenderTarget(),
                message -> minecraft.execute(() -> {
                    MathMod.LOGGER.info("Visual check: {}", message.getString());
                    shotDone = true;
                }));
    }

    private static void buildSteps(Minecraft minecraft) {
        HarmlessMouse.install(minecraft);
        minecraft.options.pauseOnLostFocus = false;
        minecraft.getTutorial().setStep(TutorialSteps.NONE);
        minecraft.options.languageCode = LOCALE;
        minecraft.getLanguageManager().setSelected(LOCALE);
        minecraft.reloadResourcePacks().thenRun(() -> languageReady = true);
        STEPS.add(() -> languageReady && minecraft.getOverlay() == null);
        run(0, () -> createWorld(minecraft));
        STEPS.add(() -> minecraft.player != null && minecraft.level != null && minecraft.screen == null && waited > 60);
        server(minecraft, player -> {
            player.setGameMode(GameType.SURVIVAL);
            player.setInvulnerable(true);
            player.getServer().getGameRules().getRule(GameRules.RULE_SENDCOMMANDFEEDBACK).set(false, player.getServer());
        });
        if (!SEED.isEmpty()) {
            if (wanted("land")) {
                land(minecraft);
            }
            if (wanted("giants")) {
                greatLand(minecraft);
            }
            if (wanted("village")) {
                villages(minecraft);
            }
            return;
        }
        // Only one group is about somebody who did nothing yet.
        server(minecraft, ChalkPieces::learnAll);
        if (wanted("desk")) {
            desk(minecraft);
        }
        if (wanted("resources")) {
            resources(minecraft);
        }
        if (wanted("programmer")) {
            programmer(minecraft);
        }
        if (wanted("manual")) {
            manual(minecraft);
        }
        if (wanted("world")) {
            world(minecraft);
        }
        if (wanted("chalk")) {
            chalk(minecraft);
        }
        if (wanted("figures")) {
            figures(minecraft);
        }
        if (wanted("triggers")) {
            triggers(minecraft);
        }
        if (wanted("circles")) {
            circles(minecraft);
        }
        if (wanted("learned")) {
            learned(minecraft);
        }
        if (wanted("signs")) {
            signs(minecraft);
        }
        if (wanted("hand")) {
            hand(minecraft);
        }
        if (wanted("window")) {
            window(minecraft);
        }
        if (wanted("values")) {
            values(minecraft);
        }
        if (wanted("ciphers")) {
            ciphers(minecraft);
        }
        if (wanted("carried")) {
            carried(minecraft);
        }
        if (wanted("acting")) {
            acting(minecraft);
        }
        if (wanted("contour")) {
            contour(minecraft);
        }
        if (wanted("tracer")) {
            tracer(minecraft);
        }
        if (wanted("wheels")) {
            wheels(minecraft);
        }
        if (wanted("rebound")) {
            rebound(minecraft);
        }
        if (wanted("open-curves")) {
            openCurves(minecraft);
        }
        if (wanted("curves")) {
            curves(minecraft);
        }
        if (wanted("chords")) {
            chords(minecraft);
        }
        if (wanted("places")) {
            places(minecraft);
        }
        if (wanted("sums")) {
            sums(minecraft);
        }
        if (wanted("fall")) {
            fall(minecraft);
        }
        if (wanted("luck")) {
            luck(minecraft);
        }
        if (wanted("instruments")) {
            instruments(minecraft);
        }
        if (wanted("order")) {
            order(minecraft);
        }
        if (wanted("learning")) {
            learning(minecraft);
        }
        if (wanted("waxed")) {
            waxed(minecraft);
        }
        if (wanted("paths")) {
            paths(minecraft);
        }
        if (wanted("properties")) {
            properties(minecraft);
        }
        if (wanted("passed")) {
            passed(minecraft);
        }
        if (wanted("sun")) {
            sun(minecraft);
        }
        if (wanted("alloy")) {
            alloy(minecraft);
        }
        if (wanted("disc")) {
            disc(minecraft);
        }
        if (wanted("engine")) {
            engine(minecraft);
        }
        if (wanted("height")) {
            height(minecraft);
        }
        if (wanted("matter")) {
            matter(minecraft);
        }
        if (wanted("heat")) {
            heat(minecraft);
        }
        if (wanted("folded")) {
            folded(minecraft);
        }
        if (wanted("fitting")) {
            fitting(minecraft);
        }
        if (wanted("readings")) {
            readings(minecraft);
        }
        if (wanted("colors")) {
            colors(minecraft);
        }
        if (wanted("altars")) {
            altars(minecraft);
        }
        if (wanted("rituals")) {
            rituals(minecraft);
            stations(minecraft);
            choir(minecraft);
            gnomon(minecraft);
            lathe(minecraft);
        }
        if (wanted("network")) {
            network(minecraft);
        }
        if (wanted("scenes")) {
            scenes(minecraft);
        }
        if (wanted("library")) {
            library(minecraft);
        }
        if (wanted("links")) {
            links(minecraft);
        }
        if (wanted("great")) {
            great(minecraft);
        }
        if (wanted("ward")) {
            ward(minecraft);
        }
        if (wanted("motion")) {
            motion(minecraft);
        }
        if (wanted("spread")) {
            spread(minecraft);
        }
        if (wanted("rows")) {
            rows(minecraft);
        }
        if (wanted("plans")) {
            plans(minecraft);
        }
        if (wanted("plotter")) {
            plotter(minecraft);
        }
        if (wanted("builder")) {
            builder(minecraft);
        }
        if (wanted("solid")) {
            solid(minecraft);
        }
        if (wanted("above")) {
            above(minecraft);
        }
        if (wanted("heeds")) {
            heeds(minecraft);
        }
        if (wanted("rewrites")) {
            rewrites(minecraft);
        }
        if (wanted("itself")) {
            itself(minecraft);
        }
        if (wanted("solidchoir")) {
            solidChoir(minecraft);
        }
        if (wanted("solidring")) {
            solidRing(minecraft);
        }
        if (wanted("fractals")) {
            fractals(minecraft);
        }
        if (wanted("doorway")) {
            doorway(minecraft);
        }
        if (wanted("shoal")) {
            shoal(minecraft);
        }
        if (wanted("rooms")) {
            rooms(minecraft);
        }
        if (wanted("ownworld")) {
            ownWorld(minecraft);
        }
        if (wanted("structure")) {
            structure(minecraft);
        }
        if (wanted("outline")) {
            outline(minecraft);
        }
        if (wanted("chamber")) {
            chamber(minecraft);
        }
        if (wanted("melting")) {
            melting(minecraft);
        }
        if (wanted("drill")) {
            drill(minecraft);
        }
        if (wanted("riemann")) {
            riemann(minecraft);
        }
        if (wanted("lists")) {
            lists(minecraft);
        }
        if (wanted("maybe")) {
            maybe(minecraft);
        }
        if (wanted("haul")) {
            haul(minecraft);
        }
        if (wanted("turn")) {
            turn(minecraft);
        }
        if (wanted("senses")) {
            senses(minecraft);
        }
        if (wanted("calls")) {
            calls(minecraft);
        }
        if (wanted("manuscripts")) {
            manuscriptNames(minecraft);
        }
        if (wanted("ruins")) {
            ruins(minecraft);
        }
        if (wanted("giants")) {
            greatRuins(minecraft);
        }
        if (wanted("house")) {
            house(minecraft);
        }
        if (wanted("guide")) {
            guide(minecraft);
        }
        if (wanted("spells")) {
            spells(minecraft);
        }
        if (wanted("casting")) {
            casting(minecraft);
        }
        if (wanted("terrain")) {
            terrain(minecraft);
        }
        if (wanted("seal")) {
            seal(minecraft);
        }
        if (wanted("sealline")) {
            sealLine(minecraft);
        }
        if (wanted("sealsquare")) {
            sealSquare(minecraft);
        }
        if (wanted("items")) {
            items(minecraft);
        }
        if (wanted("villager")) {
            villager(minecraft);
        }
        if (wanted("tables")) {
            tables(minecraft);
        }
        if (wanted("balance")) {
            balance(minecraft);
        }
        if (wanted("variants")) {
            variants(minecraft);
        }
        if (wanted("datapack")) {
            datapack(minecraft);
        }
    }

    private static boolean wanted(String group) {
        return GROUPS.isEmpty() || Arrays.stream(GROUPS.split(",")).anyMatch(part -> part.equals(group) || part.startsWith(group + "/"));
    }

    /** For {@code manual/network_blocks}, only that entry of the manual. */
    private static boolean wantedPart(String group, String part) {
        List<String> groups = List.of(GROUPS.split(","));
        return GROUPS.isEmpty() || groups.contains(group) || groups.contains(group + "/" + part);
    }

    private static void createWorld(Minecraft minecraft) {
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        String name = "mathmod-visual-check-" + System.currentTimeMillis();
        minecraft.createWorldOpenFlows().createFreshLevel(
                name,
                new LevelSettings(name, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT),
                new WorldOptions(SEED.isEmpty() ? 1L : Long.parseLong(SEED), !SEED.isEmpty(), false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(SEED.isEmpty() ? WorldPresets.FLAT : WorldPresets.NORMAL).value().createWorldDimensions(),
                minecraft.screen
        );
    }

    // ---- groups

    /** The nearest ruin of each kind in a world with its own land, as it is found and after its repair. */
    private static void land(Minecraft minecraft) {
        resize(minecraft, SIZES[0]);
        for (Ruin ruin : Ruin.values()) {
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(3_000L);
                ruinAt = null;
                Holder<Structure> structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, MathMod.id("small_ruin_" + ruin.getSerializedName())));
                var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), BlockPos.ZERO, 40, false);
                if (found == null) {
                    MathMod.LOGGER.info("Visual check: there is no {} near", ruin);
                    return;
                }
                level.getChunk(found.getFirst()).getAllStarts().values().stream().flatMap(start -> start.getPieces().stream())
                        .filter(SmallRuinPiece.class::isInstance).map(SmallRuinPiece.class::cast).findFirst().ifPresent(piece -> ruinAt = piece.origin());
                MathMod.LOGGER.info("Visual check: {} at {} in {}", ruin, ruinAt, level.getBiome(ruinAt).getRegisteredName());
            });
            ruinView(minecraft, ruin, "land-" + ruin.getSerializedName() + "-broken", 200);
            server(minecraft, player -> mend(player.serverLevel(), ruin, player));
            // Whoever only looks builds nothing, so the Lathe turns first.
            run(60, () -> { });
            ruinView(minecraft, ruin, "land-" + ruin.getSerializedName() + "-mended", 100);
        }
    }

    /** Where the house of the moment is, and how it stands. */
    private static volatile PoolElementStructurePiece houseAt;
    /** Where the cross of the bought map is. */
    private static volatile BlockPos crossAt;

    /**
     * The nearest village of each land where a Mathemagician lives: from above, the house from its street, the sanctuary, and the
     * resident. Then somebody buys the map to a ruin and goes where it says.
     */
    private static void villages(Minecraft minecraft) {
        resize(minecraft, SIZES[0]);
        for (String village : VillageHouses.VILLAGES) {
            if (!wantedPart("village", village)) {
                continue;
            }
            server(minecraft, player -> {
                player.setGameMode(GameType.SPECTATOR);
                player.serverLevel().setDayTime(3_000L);
                houseAt = house(player.serverLevel(), village);
                MathMod.LOGGER.info("Visual check: the house in the {} is {}", village, houseAt);
            });
            BlockPos anchor = SanctuaryPlan.ANCHOR;
            houseView(minecraft, "village-" + village + "-above", 260, new Vec3(7.5D, 30.0D, -20.0D), new Vec3(7.5D, 0.0D, 6.0D));
            houseView(minecraft, "village-" + village + "-street", 60, new Vec3(6.5D, 5.0D, -8.5D), new Vec3(7.5D, 2.0D, 4.0D));
            houseView(minecraft, "village-" + village + "-yard", 60, new Vec3(17.5D, 6.5D, -3.5D), new Vec3(8.0D, 2.0D, 4.5D));
            // The mould of the Lathe stands around its Anchor.
            houseView(minecraft, "village-" + village + "-anchor", 60, village.equals("taiga") ? new Vec3(7.6D, 3.4D, 0.8D) : new Vec3(10.5D, 4.2D, 0.2D), new Vec3(10.5D, village.equals("taiga") ? 2.8D : 1.0D, 4.8D));
            houseView(minecraft, "village-" + village + "-signs", 40, new Vec3(4.0D, 2.6D, -2.2D), new Vec3(4.0D, 2.4D, 1.0D));
            server(minecraft, player -> {
                if (houseAt == null) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                RuneAnchorBlockEntity stands = (RuneAnchorBlockEntity) level.getBlockEntity(SanctuaryPlan.at(anchor, houseAt.getPosition(), houseAt.getRotation()));
                MathMod.LOGGER.info("Visual check: sanctuary of the {}: whole {}, shines {}, residents {}", village, stands != null && stands.altar(level).filter(RitualAltar::complete).isPresent(),
                        stands != null && stands.getBlockState().getValue(RuneAnchorBlock.LIT),
                        level.getEntitiesOfClass(Villager.class, new AABB(houseAt.getPosition()).inflate(80.0D)).stream().map(villager -> villager.getVillagerData().getProfession().name()).toList());
            });
            houseView(minecraft, "village-" + village + "-inside", 40, new Vec3(1.6D, 3.3D, 6.4D), new Vec3(2.6D, 1.2D, 2.0D));
            if (village.equals("snowy")) {
                houseView(minecraft, "village-snowy-works", 40, new Vec3(1.6D, 3.3D, 2.4D), new Vec3(3.4D, 1.9D, 6.5D));
                houseView(minecraft, "village-snowy-forge", 60, new Vec3(2.5D, 3.2D, 12.0D), new Vec3(2.8D, 1.6D, 8.5D));
                houseView(minecraft, "village-snowy-sealed", 40, new Vec3(3.6D, 2.9D, 4.5D), new Vec3(1.5D, 1.3D, 4.5D));
                houseView(minecraft, "village-snowy-board", 40, new Vec3(3.2D, 2.7D, 5.0D), new Vec3(4.4D, 2.3D, 2.0D));
            }
            map(minecraft, village);
            if (village.equals("snowy")) {
                // Last, because whoever sleeps sells nothing.
                server(minecraft, player -> player.serverLevel().setDayTime(18_000L));
                houseView(minecraft, "village-snowy-night", 80, new Vec3(3.5D, 4.0D, -6.5D), new Vec3(3.0D, 2.0D, 1.0D));
                server(minecraft, player -> player.serverLevel().setDayTime(3_000L));
            }
        }
    }

    /** The nearest village of this land with the house, among those that the world will make. */
    @Nullable
    private static PoolElementStructurePiece house(ServerLevel level, String village) {
        var access = level.registryAccess();
        Structure structure = access.registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.withDefaultNamespace("village_" + village));
        var generator = level.getChunkSource().getGenerator();
        var placement = (RandomSpreadStructurePlacement) access.registryOrThrow(Registries.STRUCTURE_SET).get(ResourceLocation.withDefaultNamespace("villages")).placement();
        long seed = level.getSeed();
        for (int ring = 0; ring < 40; ring++) {
            for (int x = -ring; x <= ring; x++) {
                for (int z = -ring; z <= ring; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != ring) {
                        continue;
                    }
                    ChunkPos chunk = placement.getPotentialStructureChunk(seed, x * placement.spacing(), z * placement.spacing());
                    var start = structure.generate(access, generator, generator.getBiomeSource(), level.getChunkSource().randomState(), level.getStructureManager(), seed, chunk, 0, level,
                            structure.biomes()::contains);
                    for (StructurePiece piece : start.getPieces()) {
                        if (piece instanceof PoolElementStructurePiece house && house.getElement() instanceof MathemagicianVillageElement
                                && !MathemagicianVillageElement.givesWay(start.getPieces(), house.getPosition())) {
                            return house;
                        }
                    }
                }
            }
        }
        return null;
    }

    /** Looks from one place of the house to another, both as the plan counts them, however the house is turned. */
    private static void houseView(Minecraft minecraft, String name, int settle, Vec3 from, Vec3 to) {
        server(minecraft, player -> {
            if (houseAt != null) {
                Vec3 eye = turned(from);
                Vec3 way = turned(to).subtract(eye);
                player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)),
                        (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
            }
        });
        run(settle, () -> { });
        shot(name);
    }

    private static Vec3 turned(Vec3 place) {
        return StructureTemplate.transform(place, Mirror.NONE, houseAt.getRotation(), BlockPos.ZERO).add(Vec3.atLowerCornerOf(houseAt.getPosition()));
    }

    /** A resident who learned enough offers the map. Somebody buys it, goes to the cross, and finds a ruin. */
    private static void map(Minecraft minecraft, String village) {
        Villager[] merchant = new Villager[1];
        server(minecraft, player -> {
            crossAt = null;
            merchant[0] = houseAt == null ? null : player.serverLevel().getEntitiesOfClass(Villager.class, new AABB(houseAt.getPosition()).inflate(80.0D),
                    villager -> villager.getVillagerData().getProfession() == ModVillagers.MATHEMAGICIAN.get()).stream().findFirst().orElse(null);
            if (merchant[0] != null) {
                merchant[0].setNoAi(true);
                merchant[0].setVillagerData(merchant[0].getVillagerData().setLevel(3));
                merchant[0].setVillagerXp(70);
                player.setGameMode(GameType.SURVIVAL);
                player.setInvulnerable(true);
                player.getInventory().clearContent();
                player.getInventory().add(new ItemStack(Items.EMERALD, 12));
                player.getInventory().add(new ItemStack(Items.COMPASS));
                player.connection.teleport(merchant[0].getX(), merchant[0].getY(), merchant[0].getZ(), 0.0F, 0.0F);
            }
        });
        run(130, () -> { });
        server(minecraft, player -> {
            if (merchant[0] != null) {
                player.interactOn(merchant[0], InteractionHand.MAIN_HAND);
            }
        });
        run(20, () -> { });
        shot("village-" + village + "-map-offer");
        server(minecraft, player -> {
            if (!(player.containerMenu instanceof MerchantMenu menu)) {
                MathMod.LOGGER.error("Visual check: nobody sells in the {}", village);
                return;
            }
            int offer = IntStream.range(0, menu.getOffers().size()).filter(i -> menu.getOffers().get(i).getResult().is(Items.FILLED_MAP)).findFirst().orElse(-1);
            if (offer < 0) {
                MathMod.LOGGER.info("Visual check: no map in the {}: {}", village, merchant[0].getPersistentData());
                return;
            }
            menu.setSelectionHint(offer);
            menu.tryMoveItems(offer);
            menu.quickMoveStack(player, 2);
            player.closeContainer();
            int slot = player.getInventory().findSlotMatchingItem(player.getInventory().items.stream().filter(stack -> stack.is(Items.FILLED_MAP)).findFirst().orElse(ItemStack.EMPTY));
            ItemStack map = player.getInventory().removeItemNoUpdate(slot);
            player.getInventory().selected = 0;
            player.setItemInHand(InteractionHand.MAIN_HAND, map);
            var cross = map.get(DataComponents.MAP_DECORATIONS).decorations().values().iterator().next();
            crossAt = BlockPos.containing(cross.x(), 0.0D, cross.z());
            MathMod.LOGGER.info("Visual check: bought {} for the {}, {} emeralds and {} compasses left, {} blocks away", map.getHoverName().getString(), village,
                    player.getInventory().countItem(Items.EMERALD), player.getInventory().countItem(Items.COMPASS), Math.round(Math.sqrt(crossAt.atY(player.getBlockY()).distSqr(player.blockPosition()))));
        });
        close(minecraft);
        server(minecraft, player -> player.setXRot(60.0F));
        run(30, () -> { });
        server(minecraft, player -> {
            if (crossAt != null) {
                ServerLevel level = player.serverLevel();
                level.getChunk(crossAt);
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, crossAt);
                BlockPos ruin = BlockPos.betweenClosedStream(ground.offset(-12, -12, -12), ground.offset(12, 6, 12)).filter(pos -> level.getBlockState(pos).is(ModBlocks.RUNE_ANCHOR.get()))
                        .findFirst().map(BlockPos::immutable).orElse(null);
                MathMod.LOGGER.info("Visual check: the map of the {} leads to {}, and an Anchor stands at {}", village, crossAt, ruin);
                BlockPos at = ruin == null ? ground : ruin;
                player.getAbilities().mayfly = true;
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.connection.teleport(at.getX() + 0.5D, at.getY() + 8.0D, at.getZ() + 14.5D, 180.0F, 34.0F);
            }
        });
        run(700, () -> { });
        shot("village-" + village + "-map-followed");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.setGameMode(GameType.SPECTATOR);
        });
    }

    /** Where the ruin of the moment stands. */
    private static volatile BlockPos ruinAt;

    /** From the side of its signs, and from above. */
    private static void ruinView(Minecraft minecraft, Ruin ruin, String name, int settle) {
        double away = ruinSide(ruin) * 14.0D;
        server(minecraft, player -> {
            if (ruinAt != null) {
                player.setGameMode(GameType.SPECTATOR);
                player.connection.teleport(ruinAt.getX() + 0.5D, ruinAt.getY() + 8.0D, ruinAt.getZ() + 0.5D + away, away > 0.0D ? 180.0F : 0.0F, 38.0F);
            }
        });
        run(settle, () -> { });
        shot(name);
    }

    /** 1 when one reads its signs from the south, or else -1. */
    private static int ruinSide(Ruin ruin) {
        return ruin == Ruin.LATHE || ruin == Ruin.TRIANGULATION ? -1 : 1;
    }

    /** What its second sign says, done at once, and then a touch. */
    private static void mend(ServerLevel level, Ruin ruin, ServerPlayer player) {
        if (ruinAt == null) {
            return;
        }
        BlockPos at = ruinAt;
        BlockPos touched = at;
        player.setGameMode(GameType.CREATIVE);
        switch (ruin) {
            case CORRESPONDENCE -> witnesses(level, at, Items.QUARTZ);
            case CHOIR -> level.setBlockAndUpdate(at.offset(4, 2, 4), level.getBlockState(at.offset(4, 2, 4)).setValue(NoteBlock.NOTE, 7));
            case GNOMON -> {
                level.setBlockAndUpdate(at.offset(0, 5, -4), Blocks.AIR.defaultBlockState());
                RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(at);
                anchor.gnomon().forget();
                for (long time : new long[]{2_213L, 6_000L}) {
                    level.setDayTime(time);
                    anchor.beat(level);
                }
            }
            case LATHE -> level.setBlockAndUpdate(at.offset(RuinPlan.mistake()), Blocks.AIR.defaultBlockState());
            case NETWORK -> RuinPlan.fallen().forEach((cell, state) -> level.setBlockAndUpdate(at.offset(cell), Block.updateFromNeighbourShapes(state, level, at.offset(cell))));
            case TRIANGULATION -> {
                BlockPos thin = at.offset(0, 0, 2);
                for (int z = 3; z >= -3; z--) {
                    level.removeBlockEntity(thin.offset(0, 0, z));
                    for (int y = 0; y <= 4; y++) {
                        BlockPos from = thin.offset(0, y, z);
                        BlockState state = RuinPlan.of(ruin).at(from.subtract(at));
                        level.setBlockAndUpdate(from, Blocks.AIR.defaultBlockState());
                        if (state != null) {
                            level.setBlockAndUpdate(from.south(MOVED), state);
                        }
                    }
                }
                touched = thin.south(MOVED);
                for (int z : new int[]{-2, 2}) {
                    ((WitnessPedestalBlockEntity) level.getBlockEntity(touched.offset(0, 0, z))).setItem(new ItemStack(Items.QUARTZ));
                }
                ((RuneAnchorBlockEntity) level.getBlockEntity(touched)).setDrawing(RuinPlan.sightLine());
                touch(level, at.west(5), player);
                touch(level, at.east(5), player);
            }
        }
        touch(level, touched, player);
    }

    /** Blocks to the south that the third corner goes. */
    private static final int MOVED = 4;

    private static void touch(ServerLevel level, BlockPos anchor, ServerPlayer player) {
        level.getBlockState(anchor).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false));
    }

    /** Each small ruin on flat ground: as it is found, its signs, what a touch says, its screen, and after the repair. Then their manuscripts. */
    private static void ruins(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        for (Ruin ruin : Ruin.values()) {
            String name = "ruins-" + ruin.getSerializedName();
            BlockPos at = new BlockPos(48 * ruin.ordinal() + 40, -60, 80);
            resize(minecraft, SIZES[0]);
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(3_000L);
                ruinAt = at;
                RuinPlan plan = RuinPlan.of(ruin);
                BlockPos.betweenClosed(at.offset(-20, 0, -20), at.offset(20, 0, 20)).forEach(level::getBlockState);
                plan.place(level, at, plan.box(at).inflatedBy(16), RandomSource.create(1L));
            });
            ruinView(minecraft, ruin, name + "-broken", 80);
            int side = ruinSide(ruin);
            for (int[] size : SIZES) {
                resize(minecraft, size);
                server(minecraft, player -> {
                    player.setGameMode(GameType.SURVIVAL);
                    player.connection.teleport(at.getX() + 0.5D, at.getY() + (ruin == Ruin.LATHE ? 1 : 0), at.getZ() + RuinPlan.chest(ruin).getZ() + 0.5D + side * (ruin == Ruin.LATHE ? 4.0D : 3.4D), side > 0 ? 180.0F : 0.0F, 25.0F);
                });
                run(20, () -> { });
                shot(name + "-signs-" + size[0]);
            }
            resize(minecraft, SIZES[0]);
            BlockPos anchor = ruin == Ruin.TRIANGULATION ? at.offset(0, 0, 2) : at;
            server(minecraft, player -> {
                if (ruin == Ruin.TRIANGULATION) {
                    touch(player.serverLevel(), at.west(5), player);
                    touch(player.serverLevel(), at.east(5), player);
                }
                touch(player.serverLevel(), anchor, player);
            });
            run(15, () -> { });
            shot(name + "-touched");
            for (int[] size : SIZES) {
                resize(minecraft, size);
                server(minecraft, player -> {
                    player.connection.teleport(anchor.getX() + 1.5D, anchor.getY(), anchor.getZ() + 1.5D, 180.0F, 30.0F);
                });
                server(minecraft, player -> {
                    player.setShiftKeyDown(true);
                    touch(player.serverLevel(), anchor, player);
                    player.setShiftKeyDown(false);
                });
                STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
                shot(name + "-screen-" + size[0]);
                close(minecraft);
            }
            resize(minecraft, SIZES[0]);
            run(4, () -> minecraft.gui.getChat().clearMessages(false));
            server(minecraft, player -> mend(player.serverLevel(), ruin, player));
            // Whoever only looks builds nothing, so the Lathe turns first.
            run(60, () -> { });
            ruinView(minecraft, ruin, name + "-mended", 60);
            server(minecraft, player -> {
                player.setGameMode(GameType.SURVIVAL);
                player.connection.teleport(at.getX() + 0.5D, at.getY() + (ruin == Ruin.LATHE ? 1 : 0), at.getZ() + RuinPlan.chest(ruin).getZ() + 0.5D + side * (ruin == Ruin.LATHE ? 4.0D : 3.4D), side > 0 ? 180.0F : 0.0F, 15.0F);
            });
        }
        manuscripts(minecraft, "ruins", List.of("four_witnesses", "divided_string", "well_at_noon", "slice_by_slice", "fallen_wall", "three_sides"));
    }

    /** The name and the lines of manuscripts in a pocket: two that teach by being read, two of villages and two of ruins. */
    private static void manuscriptNames(Minecraft minecraft) {
        List<String> shown = List.of("rotated_horizon", "bound_measure", "weighted_gathering", "three_sides", "fallen_wall", "nameless_star");
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            for (int slot = 0; slot < shown.size(); slot++) {
                ItemStack stack = new ItemStack(ModItems.FIELD_MANUSCRIPT.get());
                stack.set(ModDataComponents.MANUSCRIPT_ID.get(), MathMod.MOD_ID + ":" + shown.get(slot));
                player.getInventory().setItem(slot, stack);
            }
        });
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        for (int slot = 0; slot < shown.size(); slot++) {
            int index = 36 + slot;
            run(6, () -> hoverSlot(minecraft, index));
            run(6, () -> hoverSlot(minecraft, index));
            shot("manuscripts-tooltip-" + slot);
        }
        close(minecraft);
    }

    /** Every page of these after the first one. */
    private static void manuscripts(Minecraft minecraft, String group, List<String> manuscripts) {
        for (String manuscript : manuscripts) {
            for (int[] size : SIZES) {
                resize(minecraft, size);
                server(minecraft, player -> {
                    ItemStack stack = new ItemStack(ModItems.FIELD_MANUSCRIPT.get());
                    stack.set(ModDataComponents.MANUSCRIPT_ID.get(), MathMod.MOD_ID + ":" + manuscript);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    stack.use(player.serverLevel(), player, InteractionHand.MAIN_HAND);
                });
                STEPS.add(() -> minecraft.screen instanceof ManuscriptReaderScreen && waited > 10);
                for (int page = 2; page <= 3; page++) {
                    run(4, () -> minecraft.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                            .filter(button -> button.getMessage().equals(Component.translatable("screen.mathmod.manuscript_reader.next"))).forEach(Button::onPress));
                    shot(group + "-manuscript-" + manuscript + "-" + page + "-" + size[0]);
                }
                close(minecraft);
            }
        }
    }

    /** How far a giant ruin is seen from: a little more than it is wide or high. */
    private static double far(GreatRuinPlan plan) {
        return 24.0D + Math.max(plan.shape().reach(), plan.shape().height()) * 1.3D;
    }

    /** From this far to the south, or to the north when it is less than 0, looking at the middle of its height. */
    private static void greatView(Minecraft minecraft, GreatRuin ruin, String name, double away, double up, int settle) {
        server(minecraft, player -> {
            if (ruinAt != null) {
                double look = Math.min(up, new GreatRuinPlan(ruin, ruin.shipped()).shape().height() / 2.5D);
                player.setGameMode(GameType.SPECTATOR);
                player.connection.teleport(ruinAt.getX() + 0.5D + away * 0.45D, ruinAt.getY() + up, ruinAt.getZ() + 0.5D + away * 0.9D,
                        away > 0.0D ? 153.4F : -26.6F, (float) Math.toDegrees(Math.atan2(up - look, Math.abs(away))));
            }
        });
        run(settle, () -> { });
        shot(name);
    }

    /** The floor in the middle, from beside its signs. */
    private static void greatCourt(Minecraft minecraft, String name) {
        server(minecraft, player -> {
            if (ruinAt != null) {
                player.setGameMode(GameType.SPECTATOR);
                player.connection.teleport(ruinAt.getX() + 0.5D, ruinAt.getY() + 3.0D, ruinAt.getZ() + 8.6D, 180.0F, 32.0F);
            }
        });
        run(30, () -> { });
        shot(name);
    }

    /** What its second sign says, done at once, and then a touch. */
    private static void greatMend(ServerPlayer player, GreatRuin ruin) {
        if (ruinAt == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(ruinAt);
        player.setGameMode(GameType.CREATIVE);
        player.connection.teleport(ruinAt.getX() + 2.5D, ruinAt.getY(), ruinAt.getZ() + 1.5D, 90.0F, 30.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get()));
        switch (ruin) {
            case DOME -> anchor.drawing().markAt(GreatRuinPlan.ODD.spot(), Spot.SAME).ifPresent(odd -> anchor.setDrawing(anchor.drawing().without(odd)));
            case MERIDIANS -> {
                level.setBlockAndUpdate(ruinAt.offset(7, 0, 0), ModBlocks.PLACE_SIGIL.get().defaultBlockState());
                ((PlaceSigilBlockEntity) level.getBlockEntity(ruinAt.offset(7, 0, 0))).write(new PlaceValue(GreatRuinPlan.LOST, new PlaceValue.Point(ruinAt.offset(7, 0, 0), level.dimension())));
            }
            case SUM -> ChalkItem.markLine(player, ruinAt.offset(GreatRuinPlan.CORNERS.getLast()), true);
            case TOWERS -> ChalkScribe.write(player, ruinAt, GreatRuinPlan.stepping(), true);
            case HOURGLASS -> {
                BlockState line = Block.updateFromNeighbourShapes(ModBlocks.CHALK_GLYPH.get().defaultBlockState(), level, ruinAt.offset(GreatRuinPlan.GAP));
                level.setBlockAndUpdate(ruinAt.offset(GreatRuinPlan.GAP), line);
            }
        }
        level.addFreshEntity(new ItemEntity(level, ruinAt.getX() + 1.5D, ruinAt.getY(), ruinAt.getZ() - 0.5D, new ItemStack(Items.AMETHYST_SHARD, 16), 0.0D, 0.0D, 0.0D));
        touch(level, ruinAt, player);
    }

    /** Where the Center of the {@link ProofHouse} stands. */
    private static final BlockPos HOUSE = new BlockPos(ProofHouse.IN_CHUNK, 200, ProofHouse.IN_CHUNK - 400);

    /** The house that only magic runs: from outside, each of its works, the board, the door, the night, and without its roof. */
    private static void house(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.setGameMode(GameType.SPECTATOR);
            player.getInventory().clearContent();
            player.serverLevel().setDayTime(3_000L);
            player.connection.teleport(HOUSE.getX(), HOUSE.getY() + 12.0D, HOUSE.getZ(), 0.0F, 0.0F);
        });
        run(100, () -> { });
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            ProofHouse.plan().build(level, HOUSE);
            ProofHouse.cistern(level, HOUSE.offset(ProofHouse.CISTERN)).add(64);
            Container chest = (Container) level.getBlockEntity(HOUSE.offset(ProofHouse.CHEST));
            List<ItemStack> kept = List.of(new ItemStack(Items.RAW_IRON, 12), new ItemStack(Items.COAL, 40), new ItemStack(Items.OAK_LOG, 16), new ItemStack(Items.WHEAT, 24));
            for (int slot = 0; slot < kept.size(); slot++) {
                chest.setItem(slot, kept.get(slot));
            }
            player.setGameMode(GameType.SURVIVAL);
            player.setInvulnerable(true);
            for (BlockPos touched : List.of(ProofHouse.CENTER, ProofHouse.ROLL)) {
                ProofHouse.anchor(level, HOUSE.offset(touched)).execute(level, player);
            }
            player.setGameMode(GameType.SPECTATOR);
        });
        run(200, () -> { });
        server(minecraft, player -> {
            player.setGameMode(GameType.SURVIVAL);
            ProofHouse.anchor(player.serverLevel(), HOUSE.offset(ProofHouse.ALTAR)).execute(player.serverLevel(), player);
            player.setGameMode(GameType.SPECTATOR);
        });
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        homeView(minecraft, "house-outside", 60, new Vec3(-20.0D, 7.0D, 22.0D), new Vec3(0.0D, 1.0D, 6.0D));
        homeView(minecraft, "house-center", 40, new Vec3(-5.5D, 3.5D, 7.0D), new Vec3(1.0D, 0.5D, 0.0D));
        homeView(minecraft, "house-altar", 40, new Vec3(14.0D, 3.8D, 7.5D), new Vec3(9.5D, 0.5D, 0.0D));
        homeView(minecraft, "house-remainder", 40, new Vec3(5.4D, 2.6D, 6.6D), new Vec3(5.0D, 0.0D, 1.0D));
        homeView(minecraft, "house-kitchen", 40, new Vec3(3.6D, 2.6D, 7.6D), new Vec3(4.2D, 0.9D, 12.5D));
        homeView(minecraft, "house-gather", 40, new Vec3(6.0D, 3.6D, 6.0D), new Vec3(10.0D, 0.0D, 9.5D));
        homeView(minecraft, "house-guard", 40, new Vec3(-14.5D, 3.6D, 14.0D), new Vec3(-9.5D, 0.5D, 9.0D));
        server(minecraft, player -> {
            player.setGameMode(GameType.SURVIVAL);
            player.connection.teleport(HOUSE.getX() + 4.5D, HOUSE.getY(), HOUSE.getZ() - 3.0D, 180.0F, 0.0F);
        });
        run(30, () -> { });
        server(minecraft, player -> {
            BlockPos board = HOUSE.offset(ProofHouse.BOARD);
            player.serverLevel().getBlockState(board).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(board), Direction.SOUTH, board, false));
        });
        STEPS.add(() -> minecraft.screen instanceof NetworkBoardScreen && waited > 25);
        shot("house-board");
        run(4, () -> ((NetworkBoardScreen) minecraft.screen).showErrands());
        run(20, () -> { });
        shot("house-board-errands");
        close(minecraft);
        // From inside, first with nobody near and then with somebody who signed.
        homeView(minecraft, "house-door-closed", 60, new Vec3(-1.5D, 1.62D, 9.5D), new Vec3(-6.5D, 1.2D, 9.5D));
        server(minecraft, player -> {
            player.setGameMode(GameType.SURVIVAL);
            player.connection.teleport(HOUSE.getX() - 3.5D, HOUSE.getY(), HOUSE.getZ() + 9.5D, 90.0F, 8.0F);
        });
        run(60, () -> { });
        shot("house-door-open");
        server(minecraft, player -> player.serverLevel().setDayTime(18_000L));
        homeView(minecraft, "house-night", 80, new Vec3(-5.0D, 4.0D, 6.0D), new Vec3(8.0D, 1.0D, 9.0D));
        homeView(minecraft, "house-night-outside", 40, new Vec3(-20.0D, 7.0D, 22.0D), new Vec3(0.0D, 1.0D, 6.0D));
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(3_000L);
            BlockPos.betweenClosed(HOUSE.offset(ProofHouse.LOW).atY(HOUSE.getY() + ProofHouse.HIGH.getY()), HOUSE.offset(ProofHouse.HIGH))
                    .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        });
        homeView(minecraft, "house-above", 60, new Vec3(4.5D, 25.0D, 14.0D), new Vec3(4.5D, 0.0D, 3.5D));
        server(minecraft, player -> player.setGameMode(GameType.SURVIVAL));
        goTo(minecraft, Level.OVERWORLD);
    }

    /** Looks from one place of the house to another, both counted from its Center. */
    private static void homeView(Minecraft minecraft, String name, int settle, Vec3 from, Vec3 to) {
        server(minecraft, player -> {
            Vec3 eye = from.add(Vec3.atLowerCornerOf(HOUSE));
            Vec3 way = to.subtract(from);
            player.setGameMode(GameType.SPECTATOR);
            player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
        });
        run(settle, () -> { });
        shot(name);
    }

    /** Each giant ruin on flat ground: from afar on both sides, its floor and signs, what a touch says, and after the repair. Then their manuscripts. */
    private static void greatRuins(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        for (GreatRuin ruin : GreatRuin.values()) {
            if (!wantedPart("giants", ruin.id())) {
                continue;
            }
            String name = "giants-" + ruin.id();
            BlockPos at = new BlockPos(240 * ruin.ordinal() + 40, -60, 400);
            resize(minecraft, SIZES[0]);
            GreatRuinPlan plan = new GreatRuinPlan(ruin, ruin.shipped());
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(3_000L);
                ruinAt = at;
                plan.place(level, at, plan.box(at), RandomSource.create(1L), List.of());
            });
            greatView(minecraft, ruin, name + "-far", far(plan), plan.shape().height() * 0.6D, 160);
            greatView(minecraft, ruin, name + "-far-behind", -far(plan), plan.shape().height() * 0.6D, 100);
            greatCourt(minecraft, name + "-court");
            for (int[] size : SIZES) {
                resize(minecraft, size);
                server(minecraft, player -> {
                    player.setGameMode(GameType.SURVIVAL);
                    player.connection.teleport(at.getX() + 0.5D, at.getY(), at.getZ() + GreatRuinPlan.CHEST.getZ() + 3.4D, 180.0F, 25.0F);
                });
                run(20, () -> { });
                shot(name + "-signs-" + size[0]);
            }
            resize(minecraft, SIZES[0]);
            server(minecraft, player -> touch(player.serverLevel(), at, player));
            run(15, () -> { });
            shot(name + "-touched");
            run(4, () -> minecraft.gui.getChat().clearMessages(false));
            server(minecraft, player -> greatMend(player, ruin));
            run(12, () -> { });
            shot(name + "-epiphany");
            greatCourt(minecraft, name + "-mended");
        }
        if (wantedPart("giants", "manuscripts")) {
            manuscripts(minecraft, "giants", List.of("inside_and_outside", "nameless_star", "half_of_a_half", "floor_for_floor", "what_fell_is_here"));
        }
    }

    /** The nearest giant ruin of each kind in a world with its own land. */
    private static void greatLand(Minecraft minecraft) {
        resize(minecraft, SIZES[0]);
        for (GreatRuin ruin : GreatRuin.values()) {
            if (!wantedPart("giants", ruin.id())) {
                continue;
            }
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(3_000L);
                ruinAt = null;
                Holder<Structure> structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, MathMod.id("great_ruin_" + ruin.id())));
                var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), BlockPos.ZERO, 12, false);
                if (found == null) {
                    MathMod.LOGGER.info("Visual check: there is no {} near", ruin);
                    return;
                }
                level.getChunk(found.getFirst()).getAllStarts().values().stream().flatMap(start -> start.getPieces().stream())
                        .filter(GreatRuinPiece.class::isInstance).map(GreatRuinPiece.class::cast).findFirst().ifPresent(piece -> ruinAt = piece.origin());
                MathMod.LOGGER.info("Visual check: {} at {} in {}", ruin, ruinAt, level.getBiome(ruinAt).getRegisteredName());
            });
            GreatRuinPlan plan = new GreatRuinPlan(ruin, ruin.shipped());
            greatView(minecraft, ruin, "land-giant-" + ruin.id() + "-far", far(plan), plan.shape().height() * 1.6D, 500);
            greatView(minecraft, ruin, "land-giant-" + ruin.id() + "-far-behind", -far(plan), plan.shape().height() * 1.6D, 300);
            greatCourt(minecraft, "land-giant-" + ruin.id() + "-court");
            server(minecraft, player -> greatMend(player, ruin));
            run(12, () -> { });
            shot("land-giant-" + ruin.id() + "-mended");
        }
    }

    private static void resources(Minecraft minecraft) {
        resourcesScene(minecraft, "blink-overworld", Level.OVERWORLD, () -> talisman(ProgramPresets.blink()));
        resourcesScene(minecraft, "blink-nether", Level.NETHER, () -> talisman(ProgramPresets.blink()));
        resourcesScene(minecraft, "targets-end", Level.END, () -> talisman(ProgramPresets.liftNearbyEntities()));
        resourcesScene(minecraft, "cost-changed", Level.OVERWORLD, () -> {
            ItemStack stack = talisman(ProgramPresets.vectorWave());
            Map<String, Integer> older = new TreeMap<>(InscriptionCost.of(ProgramPresets.vectorWave()).attributes());
            older.replaceAll((attribute, amount) -> Math.max(1, amount / 2));
            stack.set(ModDataComponents.PROGRAM_INSCRIPTION_COST.get(),
                    new InscriptionCost(InscriptionCost.CURRENT_VERSION, older, Map.of()));
            return stack;
        });
        resourcesScene(minecraft, "cost-unknown", Level.OVERWORLD, () -> {
            ItemStack stack = talisman(ProgramPresets.conservationLemma());
            stack.remove(ModDataComponents.PROGRAM_INSCRIPTION_COST.get());
            return stack;
        });
        blockKineticInTheEnd(true);
        resourcesScene(minecraft, "forbidden-end", Level.END, () -> talisman(ProgramPresets.hop()));
        blockKineticInTheEnd(false);
    }

    private static void resourcesScene(
            Minecraft minecraft, String name, ResourceKey<Level> dimension, java.util.function.Supplier<ItemStack> stack) {
        goTo(minecraft, dimension);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            server(minecraft, player -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, stack.get());
                player.inventoryMenu.broadcastChanges();
                ProgrammedTalismanItem.openResources(player, InteractionHand.MAIN_HAND);
            });
            STEPS.add(() -> minecraft.screen instanceof TalismanResourcesScreen && waited > 12);
            scrolledShots(minecraft, "resources-" + name + "-" + size[0], "leftScroll", "LEFT_X", "PANEL_Y");
            close(minecraft);
        }
    }

    /** Formulas of every kind, a new formula being written, and the whole path from inscribing to casting. */
    private static void desk(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            openDesk(minecraft);
            for (String theorem : List.of("hop", "blink", "quadrature_leap", "ore_centroid", "lift", "arc_leap",
                    "harmonic_step", "resistance_lemma", "alchemical_mantle", "cavalieri_projectile", "euclidean_bore", "seal")) {
                run(8, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:" + theorem));
                shot("desk-" + theorem + "-" + size[0]);
            }
            // The same screen through the mouse: hover a cost, pick a part, step it with the wheel, scroll the spells.
            run(8, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:blink"));
            run(8, () -> hoverWidget(minecraft, "screen.mathmod.proof_desk.title.effect"));
            shot("desk-mouse-tooltip-" + size[0]);
            run(8, () -> {
                AbstractWidget reach = widget(minecraft, "screen.mathmod.proof_desk.title.amount.sight");
                double x = reach.getX() + reach.getWidth() / 2.0D;
                double y = reach.getY() + reach.getHeight() / 2.0D;
                minecraft.screen.mouseClicked(x, y, 0);
                minecraft.screen.mouseReleased(x, y, 0);
            });
            run(8, () -> {
                AbstractWidget more = widget(minecraft, "screen.mathmod.proof_desk.more");
                minecraft.screen.mouseScrolled(more.getX() + 4, more.getY() + 4, 0.0D, 1.0D);
            });
            run(8, () -> {
                AbstractWidget next = widget(minecraft, "screen.mathmod.proof_desk.next");
                minecraft.screen.mouseScrolled(next.getX() - 30, next.getY() + 4, 0.0D, -1.0D);
            });
            shot("desk-mouse-wheel-" + size[0]);
            // At a table: what the table says, and the ledger lines behind a cost and behind the runes.
            run(8, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:lift"));
            hoverDesk(minecraft, 14, 13);
            shot("desk-table-hint-" + size[0]);
            hoverDesk(minecraft, 20, -46);
            shot("desk-table-cost-" + size[0]);
            hoverDesk(minecraft, -25, -87);
            shot("desk-table-runes-" + size[0]);
            // The quartz of the same proof on a Witness Pedestal.
            pedestal(minecraft, STAGE.offset(-2, 0, 2), new ItemStack(Items.QUARTZ));
            hoverDesk(minecraft, 131, -46);
            shot("desk-pedestal-" + size[0]);
            server(minecraft, player -> player.serverLevel().setBlockAndUpdate(
                    STAGE.offset(-2, 0, 2), Blocks.AIR.defaultBlockState()));
            // What the proof leaves over, without a Cistern and then with one.
            hoverDesk(minecraft, 207, -46);
            shot("desk-remainder-lost-" + size[0]);
            cistern(minecraft, true);
            hoverDesk(minecraft, 207, -46);
            shot("desk-remainder-stored-" + size[0]);
            cistern(minecraft, false);
            // Inscribed without witnesses; once they are at hand, Prepare puts them in place of the iron.
            pressWidget(minecraft, "screen.mathmod.proof_desk.inscribe");
            server(minecraft, player -> {
                player.getInventory().add(new ItemStack(Items.IRON_INGOT));
                player.getInventory().add(new ItemStack(ModItems.PREPARED_WITNESSES.get("energy").get(), 8));
                player.inventoryMenu.broadcastChanges();
            });
            run(20, () -> hoverWidget(minecraft, "screen.mathmod.proof_desk.prepare"));
            shot("desk-press-again-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.proof_desk.prepare");
            run(20, () -> { });
            hoverDesk(minecraft, 90, -46);
            shot("desk-press-recipe-" + size[0]);
            run(8, () -> moveCursor(minecraft, 1.0D, 1.0D));
            run(8, () -> ((ProofDeskScreen) minecraft.screen).showNewFormula());
            shot("desk-new-1-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.proof_desk.effect.heal");
            shot("desk-new-2-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.proof_desk.target.nearby");
            pressWidget(minecraft, "screen.mathmod.proof_desk.less");
            shot("desk-new-3-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.proof_desk.inscribe");
            run(20, () -> { });
            shot("desk-new-4-inscribed-" + size[0]);
            close(minecraft);
            openDesk(minecraft);
            pressWidget(minecraft, "screen.mathmod.proof_desk.more");
            pressWidget(minecraft, "screen.mathmod.proof_desk.inscribe");
            run(20, () -> { });
            shot("desk-hop-inscribed-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.proof_desk.cast");
            STEPS.add(() -> minecraft.screen == null && waited > 4);
            shot("desk-hop-cast-" + size[0]);
            run(60, () -> { });
            // Without a table: higher tiers are marked and explain where they are inscribed.
            openDesk(minecraft, false);
            run(8, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:lift"));
            hoverDesk(minecraft, 45, -14);
            shot("desk-in-hand-" + size[0]);
            close(minecraft);
            // A cast that leaves something in the Cistern beside the caster.
            cistern(minecraft, true);
            server(minecraft, player -> {
                ItemStack stack = talisman(ProgramPresets.conservationLemma());
                player.getInventory().clearContent();
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                for (var item : List.of(ModItems.AXIOMATIC_INK.get(), ModItems.RECURSIVE_SEAL.get(), Items.COPPER_INGOT)) {
                    player.getInventory().add(new ItemStack(item, 6));
                }
                player.getCooldowns().removeCooldown(stack.getItem());
                ProgrammedTalismanItem.castAndReport(stack, player);
                player.removeAllEffects();
            });
            shot("desk-remainder-cast-" + size[0]);
            cistern(minecraft, false);
        }
    }

    /** Hovers a point of the desk, from its left and top edges, or from the right and bottom ones when negative. */
    private static void hoverDesk(Minecraft minecraft, int x, int y) {
        run(8, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            int right = screen instanceof ProofDeskScreen desk ? desk.deskWidth() : screen.getXSize();
            moveCursor(minecraft, screen.getGuiLeft() + (x < 0 ? right + x : x),
                    screen.getGuiTop() + (y < 0 ? screen.getYSize() + y : y));
        });
    }

    private static void openDesk(Minecraft minecraft) {
        openDesk(minecraft, true);
    }

    private static void openDesk(Minecraft minecraft, boolean atTable) {
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
            for (var item : List.of(Items.FEATHER, Items.AMETHYST_SHARD, Items.QUARTZ, Items.ENDER_PEARL)) {
                player.getInventory().add(new ItemStack(item, 6));
            }
            player.inventoryMenu.broadcastChanges();
            BlockPos table = STAGE.offset(-2, 0, 0);
            player.serverLevel().setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
            ProgrammedTalismanItem.openProgrammer(player, InteractionHand.MAIN_HAND, atTable ? table : null);
        });
        STEPS.add(() -> minecraft.screen instanceof ProofDeskScreen && waited > 12);
    }

    /** What the talisman's model shows: each kind of effect at its end, a number that changes it, and a cave. */
    private static void spells(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            meadow(level);
            level.getEntities(EntityType.PIG, new AABB(STAGE).inflate(40.0D), pig -> true).forEach(pig -> pig.discard());
            for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(-3, 0, 17), STAGE.offset(3, 3, 17))) {
                level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
            }
            pig(level, STAGE.offset(-3, 0, 11));
            pig(level, STAGE.offset(2, 0, 13));
            pig(level, STAGE.offset(4, 0, 7));
        });
        stand(minecraft, new Vec3(0.5D, 200.0D, 8.5D), 0.0F, 12.0F);
        for (int[] size : new int[][]{SIZES[0], SIZES[1], {1400, 800}}) {
            resize(minecraft, size);
            openDesk(minecraft, false);
            for (String theorem : List.of("hop", "arc_leap", "blink", "ray_marker", "ore_centroid", "lift", "hostile_lift", "vector_wave", "alchemical_mantle", "cavalieri_projectile", "euclidean_bore", "seal")) {
                run(20, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:" + theorem));
                run(10, () -> ((ProofDeskScreen) minecraft.screen).showEffect(0.5D));
                shot("spells-" + theorem + "-" + size[0]);
            }
            run(20, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:lift"));
            run(10, () -> ((ProofDeskScreen) minecraft.screen).showEffect(0.1D));
            shot("spells-lift-start-" + size[0]);
            run(10, () -> {
                double[] pig = ((ProofDeskScreen) minecraft.screen).pointAtTarget();
                moveCursor(minecraft, pig[0], pig[1]);
            });
            shot("spells-lift-tooltip-" + size[0]);
            run(4, () -> moveCursor(minecraft, 1.0D, 1.0D));
            run(20, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:hop"));
            for (int press = 0; press < 6; press++) {
                pressWidget(minecraft, "screen.mathmod.proof_desk.more");
            }
            run(20, () -> { });
            shot("spells-hop-stronger-" + size[0]);
            run(10, () -> ((ProofDeskScreen) minecraft.screen).showNewFormula());
            shot("spells-new-" + size[0]);
            close(minecraft);
        }
        // Under a low roof, with ore and a chest in the rock.
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(-14, -4, -4), STAGE.offset(14, 6, 24))) {
                boolean room = pos.getY() >= STAGE.getY() && pos.getY() < STAGE.getY() + 3 && Math.abs(pos.getX()) < 4 && pos.getZ() > 5 && pos.getZ() < 13;
                boolean gem = (pos.getX() + pos.getZ() * 3 + pos.getY() * 5) % 7 == 0;
                level.setBlockAndUpdate(pos, room ? Blocks.AIR.defaultBlockState() : gem ? Blocks.DIAMOND_ORE.defaultBlockState() : Blocks.STONE.defaultBlockState());
            }
            level.setBlockAndUpdate(STAGE.offset(6, 1, 9), Blocks.CHEST.defaultBlockState());
        });
        resize(minecraft, SIZES[0]);
        openDesk(minecraft, false);
        run(20, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:lift"));
        run(10, () -> ((ProofDeskScreen) minecraft.screen).showEffect(1.0D));
        shot("spells-cave");
        close(minecraft);
        server(minecraft, player -> {
            for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(-14, -4, -4), STAGE.offset(14, 6, 24))) {
                player.serverLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            meadow(player.serverLevel());
        });
        run(20, () -> { });
    }

    /** A talisman that pushes and cures: what it says to somebody in full health, and to somebody who is hurt. */
    private static void casting(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        Phrase push = new Phrase(Phrase.Kind.PUSH, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.SELF, 0), new Phrase.Answer.Usual(), new Phrase.Answer.Usual()), null);
        Phrase cure = new Phrase(Phrase.Kind.KEEP, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.SELF, 0), new Phrase.Answer.Symbol(Sign.HEAL, 0), new Phrase.Answer.Usual(), new Phrase.Answer.Usual()), null);
        ChalkFunction both = new ChalkFunction(List.of(push, cure), List.of(), 0.0D, 0.0D, Optional.empty());
        server(minecraft, player -> meadow(player.serverLevel()));
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(0.5D, 200.0D, 8.5D), 0.0F, 12.0F);
            for (boolean hurt : new boolean[]{false, true}) {
                run(20, () -> { });
                server(minecraft, player -> {
                    player.getInventory().clearContent();
                    ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
                    CipherTalisman.inscribe(player, talisman, new Cipher("casting", "Teste", "Ada", Optional.empty(), List.of(), both));
                    player.setItemInHand(InteractionHand.MAIN_HAND, talisman);
                    ProgramStorage.get(talisman).ifPresent(graph -> PlayerProgramCosts.planFor(player, graph, ProgramResources.get(talisman)).lines()
                            .forEach(line -> player.getInventory().add(new ItemStack(ItemSelectors.exactItem(line.selector()), line.quantity() * 2))));
                    player.setHealth(hurt ? 8.0F : player.getMaxHealth());
                    ProgrammedTalismanItem.castAndReport(talisman, player);
                });
                shot("casting-" + (hurt ? "hurt-" : "whole-") + size[0]);
            }
        }
        server(minecraft, player -> player.getInventory().clearContent());
        resize(minecraft, SIZES[0]);
    }

    /** The Euclidean Bore: its price, its model, the tunnel that it digs, and why it digs none. */
    private static void terrain(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            meadow(level);
            hill(level, true);
        });
        stand(minecraft, new Vec3(0.5D, 200.0D, 2.5D), 0.0F, 0.0F);
        for (int[] size : new int[][]{SIZES[0], SIZES[1]}) {
            resize(minecraft, size);
            openDesk(minecraft, false);
            run(20, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:euclidean_bore"));
            shot("terrain-formula-" + size[0]);
            run(10, () -> ((ProofDeskScreen) minecraft.screen).showEffect(0.1D));
            shot("terrain-before-" + size[0]);
            run(10, () -> ((ProofDeskScreen) minecraft.screen).showEffect(0.8D));
            shot("terrain-after-" + size[0]);
            server(minecraft, player -> player.serverLevel().setBlockAndUpdate(new BlockPos(0, 201, 6), Blocks.TORCH.defaultBlockState()));
            run(20, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:euclidean_bore"));
            run(10, () -> ((ProofDeskScreen) minecraft.screen).showEffect(0.1D));
            shot("terrain-refused-" + size[0]);
            server(minecraft, player -> hill(player.serverLevel(), true));
            close(minecraft);
        }
        resourcesScene(minecraft, "bore", Level.OVERWORLD, () -> talisman(ProgramPresets.euclideanBore()));
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(0.5D, 200.0D, 2.5D), 0.0F, 0.0F);
        shot("terrain-hill");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            ItemStack talisman = talisman(ProgramPresets.euclideanBore());
            player.setGameMode(GameType.CREATIVE);
            player.setItemInHand(InteractionHand.MAIN_HAND, talisman);
            ProgrammedTalismanItem.castAndReport(talisman, player);
            player.setGameMode(GameType.SURVIVAL);
        });
        STEPS.add(() -> waited > 10);
        shot("terrain-tunnel");
        server(minecraft, player -> {
            hill(player.serverLevel(), false);
            player.getInventory().clearContent();
            meadow(player.serverLevel());
        });
        run(20, () -> { });
    }

    /** The Seal: its price and its model, what a chest and other blocks look like with it, the item, and one that opens elsewhere. */
    private static void seal(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        List<Block> kinds = List.of(Blocks.CHEST, Blocks.FURNACE, Blocks.BARREL, Blocks.HOPPER, Blocks.BREWING_STAND, Blocks.RED_SHULKER_BOX, Blocks.LECTERN, Blocks.CAMPFIRE, Blocks.DECORATED_POT);
        BlockPos one = new BlockPos(0, 201, 5);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            meadow(level);
            level.setBlockAndUpdate(one.below(), Blocks.STONE_BRICKS.defaultBlockState());
            level.setBlockAndUpdate(one, front(Blocks.CHEST));
            ((Container) level.getBlockEntity(one)).setItem(0, new ItemStack(Items.IRON_INGOT, 40));
        });
        stand(minecraft, new Vec3(0.5D, 200.0D, 2.5D), 0.0F, 2.0F);
        for (int[] size : new int[][]{SIZES[0], SIZES[1]}) {
            resize(minecraft, size);
            openDesk(minecraft, false);
            run(20, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:seal"));
            shot("seal-formula-" + size[0]);
            run(10, () -> ((ProofDeskScreen) minecraft.screen).showEffect(0.1D));
            shot("seal-before-" + size[0]);
            run(10, () -> ((ProofDeskScreen) minecraft.screen).showEffect(0.8D));
            shot("seal-after-" + size[0]);
            server(minecraft, player -> player.serverLevel().setBlockAndUpdate(one, Blocks.STONE.defaultBlockState()));
            run(20, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:seal"));
            shot("seal-refused-" + size[0]);
            server(minecraft, player -> {
                player.serverLevel().setBlockAndUpdate(one, front(Blocks.CHEST));
                ((Container) player.serverLevel().getBlockEntity(one)).setItem(0, new ItemStack(Items.IRON_INGOT, 40));
            });
            close(minecraft);
        }
        resourcesScene(minecraft, "seal", Level.OVERWORLD, () -> talisman(ProgramPresets.seal()));
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(0.5D, 200.0D, 2.5D), 0.0F, 2.0F);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            ItemStack talisman = talisman(ProgramPresets.seal());
            player.setGameMode(GameType.CREATIVE);
            player.setItemInHand(InteractionHand.MAIN_HAND, talisman);
            ProgrammedTalismanItem.castAndReport(talisman, player);
            player.setGameMode(GameType.SURVIVAL);
        });
        STEPS.add(() -> waited > 10);
        shot("seal-done");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setBlockAndUpdate(one, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(one.below(), Blocks.AIR.defaultBlockState());
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(STAGE).inflate(16.0D)).forEach(item -> item.discard());
            player.getInventory().clearContent();
            for (int i = 0; i < kinds.size(); i++) {
                level.setBlockAndUpdate(new BlockPos(i - 4, 200, 7), front(kinds.get(i)));
            }
        });
        stand(minecraft, new Vec3(0.5D, 200.0D, 2.0D), 0.0F, 14.0F);
        run(20, () -> { });
        shot("seal-row-before");
        server(minecraft, player -> {
            for (int i = 0; i < kinds.size(); i++) {
                BlockPos pos = new BlockPos(i - 4, 200, 7);
                var refused = com.mathmod.seal.SealWork.seal(player.serverLevel(), player, pos).refusal();
                if (refused.isPresent()) {
                    throw new IllegalStateException(kinds.get(i) + " was not sealed: " + refused);
                }
            }
        });
        run(20, () -> { });
        shot("seal-row");
        stand(minecraft, new Vec3(-2.5D, 200.0D, 4.5D), 10.0F, 25.0F);
        shot("seal-near");
        stand(minecraft, new Vec3(0.5D, 200.0D, 10.5D), 180.0F, 14.0F);
        shot("seal-behind");
        server(minecraft, player -> {
            for (int i = 0; i < kinds.size(); i++) {
                BlockPos pos = new BlockPos(i - 4, 200, 7);
                player.gameMode.destroyBlock(pos);
                var fallen = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(1.0D));
                for (var item : fallen) {
                    player.getInventory().add(item.getItem().copy());
                    item.discard();
                }
            }
        });
        stand(minecraft, new Vec3(0.5D, 200.0D, 2.0D), 0.0F, 14.0F);
        run(20, () -> { });
        shot("seal-hand");
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17 + 18, screen.getGuiTop() + 151);
        });
        shot("seal-tooltip");
        close(minecraft);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            for (int i = 0; i < 3; i++) {
                BlockPos pos = new BlockPos(2 * i - 2, 200, 5);
                ItemStack stack = player.getInventory().getItem(i);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false));
            }
            player.getInventory().clearContent();
            BlockPos pos = new BlockPos(0, 200, 5);
            level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        });
        run(20, () -> { });
        shot("seal-opened");
        server(minecraft, player -> {
            for (int i = 0; i < 3; i++) {
                player.serverLevel().setBlockAndUpdate(new BlockPos(2 * i - 2, 200, 5), Blocks.AIR.defaultBlockState());
            }
            player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(STAGE).inflate(16.0D)).forEach(item -> item.discard());
            player.getInventory().clearContent();
            meadow(player.serverLevel());
        });
        run(20, () -> { });
    }

    /** The square that seals the barrels around it, all with one touch. */
    private static void sealSquare(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 8);
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 32);
        Lesson lesson = Lessons.of("seal_square");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            drawn(level, anchor, lesson.steps().getLast().after());
            for (int i = 0; i < 8; i++) {
                BlockPos barrel = anchor.offset(i % 2 == 0 ? 3 : -3, i / 4, i % 4 < 2 ? 3 : -3);
                level.setBlockAndUpdate(barrel, front(Blocks.BARREL));
                ((Container) level.getBlockEntity(barrel)).setItem(i, new ItemStack(Items.IRON_INGOT, 40));
            }
            level.setBlockAndUpdate(anchor.offset(4, 0, 0), front(Blocks.CHEST));
            level.setBlockAndUpdate(anchor.west(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(anchor.west())).add(60);
        });
        for (int[] size : SIZES) {
            wardScene(minecraft, anchor, "sealsquare", size);
        }
        resize(minecraft, SIZES[0]);
        effect(minecraft, anchor, "sealsquare", 0.2D, 0.8D);
        server(minecraft, player -> RitualScenes.open(player, anchor));
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("sealsquare-function");
        close(minecraft);
        ritual(minecraft, anchor, "sealsquare-words", VisualCheckHarness::inspect);
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 206.0D, anchor.getZ() - 6.5D), 0.0F, 42.0F);
        run(10, () -> minecraft.gui.getChat().clearMessages(false));
        shot("sealsquare-before");
        use(minecraft, anchor);
        run(10, () -> { });
        shot("sealsquare-after");
        use(minecraft, anchor);
        shot("sealsquare-none");

        for (int[] size : SIZES) {
            resize(minecraft, size);
            near(minecraft, anchor);
            useItem(minecraft, anchor, chalk);
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
            slot(minecraft, Component.translatable(Sign.SEALED.translationKey()));
            shot("sealsquare-window-seal-" + size[0]);
            slot(minecraft, Blocks.BARREL.getName());
            shot("sealsquare-window-block-" + size[0]);
            close(minecraft);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "sealsquare-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> tiles(player.serverLevel()));
    }

    /** The chalk line that takes sealed blocks: alone, and from corner to corner of a triangle. */
    private static void sealLine(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 8);
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 32);
        List<BlockPos> beside = List.of(anchor.offset(2, 0, 0), anchor.offset(2, 0, 1), anchor.offset(2, 1, 0));
        List<Block> kinds = List.of(Blocks.CHEST, Blocks.BARREL, Blocks.FURNACE);
        ChalkDrawing taught = Lessons.of("sealed_line").steps().getLast().after();
        Consumer<ServerPlayer> build = player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            drawn(level, anchor, taught);
            for (int i = 0; i < kinds.size(); i++) {
                sealed(player, beside.get(i), kinds.get(i));
            }
            level.setBlockAndUpdate(anchor.west(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(anchor.west())).add(40);
            drop(level, anchor, Items.ENDER_PEARL, 1);
        };
        server(minecraft, build);
        for (int[] size : SIZES) {
            wardScene(minecraft, anchor, "sealline", size);
        }
        resize(minecraft, SIZES[0]);
        effect(minecraft, anchor, "sealline", 0.2D, 0.8D);
        server(minecraft, player -> RitualScenes.open(player, anchor));
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("sealline-function");
        close(minecraft);
        ritual(minecraft, anchor, "sealline-words", VisualCheckHarness::inspect);
        // To the right of the Anchor, on the floor. Where the other shots stood there are barriers in the air.
        stand(minecraft, new Vec3(anchor.getX() - 2.5D, 200.0D, anchor.getZ() - 4.5D), 25.0F, 24.0F);
        run(10, () -> minecraft.gui.getChat().clearMessages(false));
        shot("sealline-before");
        use(minecraft, anchor);
        run(10, () -> { });
        shot("sealline-after");
        use(minecraft, anchor);
        shot("sealline-none");

        for (int[] size : SIZES) {
            resize(minecraft, size);
            near(minecraft, anchor);
            useItem(minecraft, anchor, chalk);
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
            slot(minecraft, Component.translatable(Sign.SEALED.translationKey()));
            shot("sealline-window-" + size[0]);
            close(minecraft);
            Spot mark = new Spot(0.0D, 2.0D);
            aim(minecraft, anchor, new Spot(1.5D, -3.0D), mark, chalk);
            useInstrument(minecraft, anchor, mark);
            STEPS.add(() -> minecraft.screen instanceof SignPaletteScreen && waited > 12);
            shot("sealline-palette-" + size[0]);
            close(minecraft);
            Lesson lesson = Lessons.of("sealed_line");
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "sealline-" + size[0] + "-" + (step + 1));
            }
            step(minecraft, lesson.steps().size() - 1, 0.4D, "sealline-" + size[0] + "-way");
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);

        BlockPos near = STAGE.offset(0, 0, 4);
        List<BlockPos> corners = List.of(near, STAGE.offset(-12, 0, 15), STAGE.offset(12, 0, 15));
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            for (BlockPos corner : corners) {
                station(level, corner, Items.QUARTZ);
                offering(level, corner, 32);
                drop(level, corner, Items.ENDER_PEARL, 1);
            }
            ChalkDrawing line = ((RuneAnchorBlockEntity) level.getBlockEntity(near)).drawing();
            drawn(level, near, new ChalkDrawing(line.strokes(), line.marks().stream().map(mark -> mark.sign() == Sign.SELF ? new Mark(mark.spot(), Sign.SEALED, 0) : mark).toList()));
            sealed(player, near.offset(2, 0, -2), Blocks.CHEST);
            sealed(player, near.offset(2, 1, -2), Blocks.BARREL);
        });
        corners.forEach(corner -> use(minecraft, corner));
        run(80, () -> { });
        ritual(minecraft, near, "sealline-closed", VisualCheckHarness::inspect);
        for (int[] size : SIZES) {
            wardScene(minecraft, near, "sealline-station", size);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(near.getX() + 0.5D, 212.0D, near.getZ() - 11.5D), 0.0F, 34.0F);
        run(20, () -> minecraft.gui.getChat().clearMessages(false));
        shot("sealline-net-before");
        server(minecraft, player -> player.setYRot(-45.0F));
        use(minecraft, near);
        stand(minecraft, new Vec3(near.getX() + 0.5D, 212.0D, near.getZ() - 11.5D), 0.0F, 34.0F);
        run(20, () -> { });
        shot("sealline-net-after");
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(near).inflate(24.0D)).forEach(ItemEntity::discard);
        });
    }

    /** A block with something in it, closed by the Seal. */
    private static void sealed(ServerPlayer player, BlockPos pos, Block block) {
        ServerLevel level = player.serverLevel();
        level.setBlockAndUpdate(pos, front(block));
        ((Container) level.getBlockEntity(pos)).setItem(0, new ItemStack(Items.IRON_INGOT, 40));
        com.mathmod.seal.SealWork.seal(level, player, pos).refusal().ifPresent(why -> {
            throw new IllegalStateException(block + " was not sealed: " + why);
        });
    }

    /** With its front to the north, where the player stands. */
    private static net.minecraft.world.level.block.state.BlockState front(Block block) {
        return com.mathmod.seal.SealedContent.facing(block.defaultBlockState(), Direction.NORTH);
    }

    /** Earth over stone, with ore in it, right before the caster. */
    private static void hill(ServerLevel level, boolean there) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-6, 200, 6), new BlockPos(6, 206, 15))) {
            int over = pos.getY() - 200;
            boolean ore = (pos.getX() * 3 + pos.getZ() * 5 + over * 7 & 15) == 0;
            level.setBlockAndUpdate(pos, (!there ? Blocks.AIR : over == 6 ? Blocks.GRASS_BLOCK : over == 5 ? Blocks.DIRT
                    : ore ? Blocks.COAL_ORE : over < 2 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState());
        }
    }

    /** Presses the active widget with that name, as Enter would. */
    private static void pressWidget(Minecraft minecraft, String translationKey) {
        // The server opens some screens, and after a slow frame its word may come later than a few ticks.
        STEPS.add(() -> minecraft.screen != null && named(minecraft, translationKey).isPresent());
        run(10, () -> widget(minecraft, translationKey).keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0));
    }

    private static void hoverSlot(Minecraft minecraft, int index) {
        InventoryScreen screen = (InventoryScreen) minecraft.screen;
        var slot = screen.getMenu().getSlot(index);
        moveCursor(minecraft, screen.getGuiLeft() + slot.x + 8.0D, screen.getGuiTop() + slot.y + 8.0D);
    }

    private static void hoverWidget(Minecraft minecraft, String translationKey) {
        AbstractWidget widget = widget(minecraft, translationKey);
        moveCursor(minecraft, widget.getX() + widget.getWidth() / 2.0D, widget.getY() + widget.getHeight() / 2.0D);
    }

    private static AbstractWidget widget(Minecraft minecraft, String translationKey) {
        return named(minecraft, translationKey).orElseThrow(() -> new IllegalStateException("No active widget named "
                + Component.translatable(translationKey).getString()));
    }

    private static java.util.Optional<AbstractWidget> named(Minecraft minecraft, String translationKey) {
        String name = Component.translatable(translationKey).getString();
        return minecraft.screen.children().stream()
                .filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast)
                .filter(candidate -> candidate.active && candidate.getMessage().getString().equals(name))
                .findFirst();
    }

    private static void programmer(Minecraft minecraft) {
        run(1, () -> laboratoryScene = true);
        programmerScene(minecraft, "blink-nether", Level.NETHER, "mathmod:blink");
        programmerScene(minecraft, "targets-end", Level.END, "mathmod:lift");
        blockKineticInTheEnd(true);
        programmerScene(minecraft, "forbidden-end", Level.END, "mathmod:hop");
        blockKineticInTheEnd(false);
        run(1, () -> laboratoryScene = false);
    }

    private static void programmerScene(Minecraft minecraft, String name, ResourceKey<Level> dimension, String preset) {
        goTo(minecraft, dimension);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            server(minecraft, player -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
                player.inventoryMenu.broadcastChanges();
                ProgrammedTalismanItem.openProgrammer(player, InteractionHand.MAIN_HAND);
            });
            STEPS.add(() -> minecraft.screen instanceof RuneProgrammerScreen && waited > 12);
            run(6, () -> {
                TalismanPreset selected = ProgramPresets.talismanPresets().stream()
                        .filter(candidate -> candidate.id().equals(preset)).findFirst().orElseThrow();
                try {
                    Method assemble = RuneProgrammerScreen.class.getDeclaredMethod("assemblePreset", TalismanPreset.class);
                    assemble.setAccessible(true);
                    assemble.invoke(minecraft.screen, selected);
                } catch (ReflectiveOperationException exception) {
                    throw new IllegalStateException(exception);
                }
            });
            scrolledShots(minecraft, "programmer-" + name + "-" + size[0], "graphScroll", "GRAPH_X", "PANEL_TOP");
            close(minecraft);
        }
    }

    private static void manual(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        if (wantedPart("manual", "experiments")) {
            server(minecraft, player -> player.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2),
                    "open-patchouli-book " + player.getGameProfile().getName() + " mathmod:field_manual mathmod:environment/experiments 6"));
            STEPS.add(() -> minecraft.screen != null && minecraft.screen.getClass().getName().contains("patchouli") && waited > 15);
            shot("manual-experiments-before");
            close(minecraft);
        }
        // With the pages that only somebody who compared can read.
        server(minecraft, player -> player.server.getAdvancements().getAllAdvancements().stream().filter(page -> page.id().getPath().startsWith("experience/"))
                .forEach(page -> page.value().criteria().keySet().forEach(criterion -> player.getAdvancements().award(page, criterion))));
        resize(minecraft, SIZES[0]);
        // Entries changed since E1, first page of each spread.
        Map<String, int[]> spreads = new TreeMap<>(Map.ofEntries(
                Map.entry("basics/can_i_make_spell", new int[]{2, 6, 8}),
                Map.entry("basics/current_state", new int[]{0}),
                Map.entry("basics/world_anchors", new int[]{0, 4, 6}),
                Map.entry("environment/altar", new int[]{0, 2, 4, 6}),
                Map.entry("environment/chalk_lines", new int[]{0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20}),
                Map.entry("environment/chalk_window", new int[]{0, 2, 4, 6}),
                Map.entry("environment/ciphers", new int[]{0, 2, 4, 6, 8, 10}),
                Map.entry("environment/order", new int[]{0, 2, 4}),
                Map.entry("environment/luck", new int[]{0, 2, 4}),
                Map.entry("environment/experiments", new int[]{0, 2, 4, 6, 8, 10, 12, 14, 16, 18}),
                Map.entry("environment/pocket_instruments", new int[]{0, 2, 4, 6, 8}),
                Map.entry("environment/circles", new int[]{0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20}),
                Map.entry("environment/constructions", new int[]{0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24}),
                Map.entry("environment/solid_choir", new int[]{0, 2, 4}),
                Map.entry("environment/paths", new int[]{0, 2, 4, 6, 8, 10}),
                Map.entry("environment/solids", new int[]{0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 32, 34, 36, 38, 40, 42}),
                Map.entry("environment/dyed_chalk", new int[]{0, 2, 4, 6, 8}),
                Map.entry("environment/local_constants", new int[]{0, 2, 4}),
                Map.entry("environment/remainder", new int[]{0, 2, 4, 6}),
                Map.entry("lore/four_witnesses", new int[]{0}),
                Map.entry("lore/three_sides", new int[]{0}),
                Map.entry("lore/divided_string", new int[]{0}),
                Map.entry("lore/well_at_noon", new int[]{0}),
                Map.entry("lore/slice_by_slice", new int[]{0}),
                Map.entry("lore/small_ruins", new int[]{0, 2}),
                Map.entry("lore/great_ruins", new int[]{0, 2}),
                Map.entry("lore/mathemagician", new int[]{0, 2, 4}),
                Map.entry("lore/witnesses", new int[]{0, 2, 4}),
                Map.entry("programming/alchemical_effects", new int[]{2, 12, 16}),
                Map.entry("programming/beta_theorems", new int[]{6}),
                Map.entry("programming/mathematical_runes", new int[]{6}),
                Map.entry("programming/budget", new int[]{0}),
                Map.entry("programming/constructs", new int[]{4}),
                Map.entry("programming/undoing_blocks", new int[]{0, 2, 4}),
                Map.entry("programming/sealing_blocks", new int[]{0, 2, 4, 6, 8}),
                Map.entry("programming/kubejs", new int[]{0, 2, 6, 8, 10, 12}),
                Map.entry("programming/metamagic", new int[]{0, 2, 4, 6}),
                Map.entry("programming/resource_costs", new int[]{4, 6, 8}),
                Map.entry("rituals/ritual_scene", new int[]{0, 2, 4, 6, 8, 10, 12}),
                Map.entry("rituals/correspondence_altar", new int[]{0, 2, 4, 6}),
                Map.entry("rituals/triangulation", new int[]{0, 2, 4, 6}),
                Map.entry("rituals/harmonic_choir", new int[]{0, 2, 4, 6}),
                Map.entry("rituals/eratosthenes_gnomon", new int[]{0, 2, 4, 6}),
                Map.entry("rituals/cavalieri_lathe", new int[]{0, 2, 4, 6, 8}),
                Map.entry("rituals/network_center", new int[]{0, 2, 4, 6, 8}),
                Map.entry("rituals/network_logic", new int[]{0, 2, 4, 6, 8, 10, 12, 14, 16}),
                Map.entry("rituals/network_recipes", new int[]{0, 2, 4}),
                Map.entry("rituals/network_blocks", new int[]{0, 2, 4, 6, 8}),
                Map.entry("rituals/network_senses", new int[]{0, 2, 4, 6}),
                Map.entry("rituals/network_union", new int[]{0, 2}),
                Map.entry("rituals/block_haul", new int[]{0, 2, 4}),
                Map.entry("rituals/block_turn", new int[]{0, 2, 4}),
                Map.entry("rituals/folded_sheet", new int[]{0, 2, 4}),
                Map.entry("environment/plans", new int[]{0, 2, 4}),
                Map.entry("environment/plotter", new int[]{0, 2, 4, 6}),
                Map.entry("environment/tracer", new int[]{0, 2, 4, 6, 8}),
                Map.entry("environment/builder", new int[]{0, 2, 4}),
                Map.entry("rituals/hour_of_day", new int[]{0, 2}),
                Map.entry("rituals/disc", new int[]{0, 2, 4, 6}),
                Map.entry("rituals/melting", new int[]{0, 2, 4, 6, 8}),
                Map.entry("rituals/engine", new int[]{0, 2, 4}),
                Map.entry("rituals/heat_and_light", new int[]{0, 2, 4, 6}),
                Map.entry("rituals/magic_house", new int[]{0, 2, 4}),
                Map.entry("rituals/great_figures", new int[]{0, 2, 4, 6, 8, 10, 12, 14}),
                Map.entry("rituals/chambers", new int[]{0, 2, 4, 6}),
                Map.entry("rituals/drill", new int[]{0, 2, 4}),
                Map.entry("rituals/descent", new int[]{0, 2, 4})
        ));
        spreads.entrySet().removeIf(spread -> !wantedPart("manual", spread.getKey().substring(spread.getKey().indexOf('/') + 1)));
        spreads.forEach((entry, pages) -> {
            for (int page : pages) {
                server(minecraft, player -> player.getServer().getCommands().performPrefixedCommand(
                        player.createCommandSourceStack().withPermission(2),
                        "open-patchouli-book " + player.getGameProfile().getName()
                                + " mathmod:field_manual mathmod:" + entry + " " + page));
                STEPS.add(() -> minecraft.screen != null
                        && minecraft.screen.getClass().getName().contains("patchouli") && waited > 15);
                shot("manual-" + entry.substring(entry.indexOf('/') + 1) + "-p" + page);
                close(minecraft);
            }
        });
    }

    private static void world(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(3_000L);
            player.getInventory().clearContent();
            for (int x = -5; x <= 5; x++) {
                for (int z = 0; z <= 8; z++) {
                    level.setBlockAndUpdate(STAGE.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
            Block[] row = {ModBlocks.GNOMON.get(), ModBlocks.REMAINDER_CISTERN.get(), ModBlocks.REMAINDER_CISTERN.get(),
                    ModBlocks.REMAINDER_CISTERN.get(), ModBlocks.RUNE_ANCHOR.get()};
            int[] amounts = {0, 0, 32, 64, 0};
            for (int i = 0; i < row.length; i++) {
                BlockPos pos = STAGE.offset(4 - 2 * i, 0, 6);
                level.setBlockAndUpdate(pos, row[i].defaultBlockState());
                if (level.getBlockEntity(pos) instanceof RemainderCisternBlockEntity cistern) {
                    cistern.add(amounts[i]);
                }
                if (level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor) {
                    anchor.setProgram(AnchorProgramPreset.SACRIFICE_PULSE);
                }
            }
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(0.5D, 200.0D, 1.0D), 0.0F, 15.0F);
            shot("world-row-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(4.5D, 201.0D, 3.9D), 0.0F, 48.0F);
        shot("world-gnomon-close");
        stand(minecraft, new Vec3(6.5D, 200.0D, 4.5D), 45.0F, 35.0F);
        shot("world-gnomon-side");
        stand(minecraft, new Vec3(-0.5D, 201.0D, 3.6D), 0.0F, 40.0F);
        shot("world-cisterns-top");
        // Messages above the hotbar, at both sizes.
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(0.5D, 200.0D, 2.0D), 0.0F, 15.0F);
            use(minecraft, STAGE.offset(4, 0, 6));
            shot("message-gnomon-" + size[0]);
            use(minecraft, STAGE.offset(0, 0, 6));
            shot("message-cistern-" + size[0]);
            use(minecraft, STAGE.offset(-4, 0, 6));
            shot("message-anchor-paid-" + size[0]);
            server(minecraft, player -> {
                for (int x : new int[]{2, 0, -2}) {
                    var cistern = (RemainderCisternBlockEntity) player.serverLevel().getBlockEntity(STAGE.offset(x, 0, 6));
                    cistern.take(cistern.amount());
                }
            });
            use(minecraft, STAGE.offset(-4, 0, 6));
            shot("message-anchor-missing-" + size[0]);
            server(minecraft, player -> {
                for (int x : new int[]{2, 0, -2}) {
                    ((RemainderCisternBlockEntity) player.serverLevel().getBlockEntity(STAGE.offset(x, 0, 6))).add(64);
                }
            });
            use(minecraft, STAGE.offset(4, 0, 6));
            shot("message-gnomon-no-cistern-" + size[0]);
            server(minecraft, player -> ((RemainderCisternBlockEntity) player.serverLevel()
                    .getBlockEntity(STAGE.offset(0, 0, 6))).take(32));
        }
        // The Demonstration Table, used without a talisman.
        resize(minecraft, SIZES[0]);
        BlockPos table = STAGE.offset(0, 0, 3);
        server(minecraft, player -> player.serverLevel().setBlockAndUpdate(
                table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState()));
        stand(minecraft, new Vec3(1.6D, 201.0D, 1.0D), 28.0F, 45.0F);
        use(minecraft, table);
        shot("world-table");
        pedestal(minecraft, STAGE.offset(1, 0, 3), new ItemStack(ModItems.NOCTILUCENT_LENS.get()));
        pedestal(minecraft, STAGE.offset(-1, 0, 3), ItemStack.EMPTY);
        use(minecraft, STAGE.offset(-1, 0, 3));
        shot("world-pedestals");
        // The Witness Press, beside one with its plate down, and what it says.
        BlockPos press = STAGE.offset(0, 0, 3);
        server(minecraft, player -> {
            player.serverLevel().setBlockAndUpdate(press, ModBlocks.WITNESS_PRESS.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(press.west(), ModBlocks.WITNESS_PRESS.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST)
                    .setValue(WitnessPressBlock.PRESSING, true));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(1.6D, 200.0D, 1.0D), 28.0F, 30.0F);
            useItem(minecraft, press, new ItemStack(Items.AMETHYST_SHARD, 8));
            shot("world-press-" + size[0]);
            useItem(minecraft, press, new ItemStack(Items.QUARTZ));
            shot("world-press-catalyst-" + size[0]);
        }
    }

    /** Lines drawn with the item itself, on three floors, and what it says when it cannot draw. */
    private static void chalk(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        String[] figures = {
                "..xxxxx...x..",
                ".x.....x.....",
                ".x.....x...x.",
                "x.......x.x.x",
                "x...A...x.x.x",
                "x.......x..x.",
                ".x.....x.....",
                ".x.....x.xxxx",
                "..xxxxx..xxxx"};
        BlockPos corner = STAGE.offset(6, 0, 1);
        BlockPos leaves = STAGE.offset(-3, 0, 1);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(3_000L);
            for (int x = -9; x <= 9; x++) {
                for (int z = 0; z <= 11; z++) {
                    Block ground = z == 0 || z > 9 ? Blocks.GRASS_BLOCK : x > 0 ? Blocks.SMOOTH_STONE
                            : x > -4 ? Blocks.QUARTZ_BLOCK : Blocks.DEEPSLATE_TILES;
                    level.setBlockAndUpdate(STAGE.offset(x, -1, z), ground.defaultBlockState());
                    for (int y = 0; y <= 3; y++) {
                        level.setBlockAndUpdate(STAGE.offset(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                }
            }
            for (int z = 0; z < figures.length; z++) {
                for (int x = 0; x < figures[z].length(); x++) {
                    BlockPos pos = corner.offset(-x, 0, z);
                    if (figures[z].charAt(x) == 'x') {
                        useChalk(player, pos.below());
                    } else if (figures[z].charAt(x) == 'A') {
                        level.setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
                    }
                }
            }
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(0.5D, 207.0D, 0.5D), 0.0F, 58.0F);
            shot("chalk-above-" + size[0]);
            stand(minecraft, new Vec3(2.5D, 200.0D, 0.5D), 0.0F, 25.0F);
            shot("chalk-standing-" + size[0]);
            server(minecraft, player -> {
                player.serverLevel().setBlockAndUpdate(leaves, Blocks.OAK_LEAVES.defaultBlockState());
                useChalk(player, leaves);
            });
            shot("chalk-refused-" + size[0]);
            server(minecraft, player -> player.serverLevel().setBlockAndUpdate(leaves, Blocks.AIR.defaultBlockState()));
        }
        BlockPos anchor = corner.offset(-4, 0, 4);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(2.5D, 200.0D, 2.5D), 0.0F, 35.0F);
            useItem(minecraft, anchor, new ItemStack(ModItems.CHALK.get(), 32));
            pressWidget(minecraft, "screen.mathmod.chalk_function.theorems");
            shot("chalk-theorems-" + size[0]);
            pressWidget(minecraft, AnchorProgramPreset.OFFERING_SPARK.displayNameKey());
            shot("chalk-theorem-inscribed-" + size[0]);
            useItem(minecraft, anchor, new ItemStack(ModItems.CHALK.get(), 32));
            pressWidget(minecraft, "screen.mathmod.chalk_function.theorems");
            shot("chalk-theorems-again-" + size[0]);
            close(minecraft);
            server(minecraft, player -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(anchor)).clearProgram());
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(-3.5D, 201.0D, 1.5D), 0.0F, 55.0F);
        shot("chalk-close");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.CHALK.get(), 32));
        });
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
        });
        shot("chalk-tooltip");
        close(minecraft);
    }

    /** A hexagon and a star, each around an Anchor: what the Anchor says of them, and the sweep that uses them. */
    private static void figures(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        String[] hexagon = {
                "..oxxxo..",
                ".x.....x.",
                ".x.....x.",
                "x.......x",
                "o.......o",
                "x.......x",
                ".x.....x.",
                ".x.....x.",
                "..oxxxo.."};
        String[] star = {
                "......o......",
                "......x......",
                ".....x.x.....",
                ".....x.x.....",
                "oxxxxxxxxxxxo",
                ".xx.x...x.xx.",
                "...xx...xx...",
                "...xx...xx...",
                "...x.xxx.x...",
                "...x.x.x.x...",
                "..xxx...xxx..",
                "..o.......o..",
                "............."};
        BlockPos six = STAGE.offset(5, 0, 6);
        BlockPos five = STAGE.offset(-8, 0, 8);
        BlockPos gap = six.offset(0, 0, -4);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(3_000L);
            for (int x = -15; x <= 10; x++) {
                for (int z = 0; z <= 15; z++) {
                    level.setBlockAndUpdate(STAGE.offset(x, -1, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    for (int y = 0; y <= 3; y++) {
                        level.setBlockAndUpdate(STAGE.offset(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                }
            }
            drawFigure(level, six, hexagon);
            drawFigure(level, five, star);
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(-2.0D, 213.0D, 1.5D), 0.0F, 62.0F);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            shot("figures-above-" + size[0]);
            stand(minecraft, new Vec3(5.5D, 200.0D, 0.5D), 0.0F, 30.0F);
            inspect(minecraft, six);
            shot("figures-six-" + size[0]);
            inspect(minecraft, five);
            shot("figures-star-" + size[0]);
            server(minecraft, player -> player.serverLevel().removeBlock(gap, false));
            inspect(minecraft, six);
            shot("figures-open-" + size[0]);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            use(minecraft, six);
            shot("figures-refused-" + size[0]);
            // The first use draws the missing line, and a new press asks whether it is a corner.
            server(minecraft, player -> useChalk(player, gap.below()));
            run(10, () -> { });
            server(minecraft, player -> useChalk(player, gap));
            shot("figures-line-palette-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.chalk_line.corner");
            shot("figures-marked-" + size[0]);
            server(minecraft, player -> useChalk(player, gap));
            shot("figures-line-palette-marked-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.chalk_line.plain");
            run(10, () -> expect(!minecraft.level.getBlockState(gap).getValue(ChalkGlyphBlock.CORNER), "the palette takes the corner away"));
            shot("figures-unmarked-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(5.5D, 203.0D, -0.5D), 0.0F, 35.0F);
        server(minecraft, player -> {
            for (int[] spot : new int[][]{{-2, 1}, {1, -2}, {2, 2}}) {
                var pig = EntityType.PIG.create(player.serverLevel());
                pig.moveTo(six.getX() + spot[0] + 0.5D, six.getY(), six.getZ() + spot[1] + 0.5D);
                player.serverLevel().addFreshEntity(pig);
            }
            player.serverLevel().addFreshEntity(new ItemEntity(player.serverLevel(), six.getX() + 0.5D, six.getY() + 1.0D,
                    six.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD), 0.0D, 0.0D, 0.0D));
        });
        shot("figures-sweep-before");
        use(minecraft, six);
        shot("figures-sweep-after");
    }

    /** A hexagon that throws whoever walks onto it, and a line that carries a step to an Anchor farther away. */
    private static void triggers(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        String[] hexagon = {
                "..oxxxo..",
                ".x.....x.",
                ".x.....x.",
                "x.......x",
                "o.......o",
                "x.......x",
                ".x.....x.",
                ".x.....x.",
                "..oxxxo.."};
        BlockPos six = STAGE.offset(4, 0, 7);
        BlockPos far = STAGE.offset(-8, 0, 9);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(3_000L);
            for (int x = -13; x <= 10; x++) {
                for (int z = 0; z <= 15; z++) {
                    level.setBlockAndUpdate(STAGE.offset(x, -1, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    for (int y = 0; y <= 3; y++) {
                        level.setBlockAndUpdate(STAGE.offset(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                }
            }
            drawFigure(level, six, hexagon);
            level.setBlockAndUpdate(far, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            ((RuneAnchorBlockEntity) level.getBlockEntity(far)).setProgram(AnchorProgramPreset.SACRIFICE_PULSE);
            for (int z = 2; z <= 8; z++) {
                useChalk(player, STAGE.offset(-8, -1, z));
            }
            useChalk(player, STAGE.offset(-4, -1, 3));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(-1.5D, 212.0D, 1.0D), 0.0F, 62.0F);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            useItem(minecraft, six.offset(0, 0, -4), new ItemStack(Items.REDSTONE, 8));
            useItem(minecraft, STAGE.offset(-8, 0, 2), new ItemStack(Items.REDSTONE, 8));
            shot("triggers-joined-" + size[0]);
            useItem(minecraft, STAGE.offset(-4, 0, 3), new ItemStack(Items.REDSTONE, 8));
            shot("triggers-loose-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(4.5D, 200.0D, 0.5D), 0.0F, 35.0F);
        useItem(minecraft, six.offset(0, 0, -4), new ItemStack(Items.REDSTONE, 8));
        shot("triggers-close");
        stand(minecraft, new Vec3(4.5D, 203.0D, 0.5D), 0.0F, 35.0F);
        // A creature with its own movement, dropped just above the trigger, with nothing to pay for the proof.
        server(minecraft, player -> {
            var pig = EntityType.PIG.create(player.serverLevel());
            pig.moveTo(six.getX() + 0.5D, six.getY() + 0.5D, six.getZ() - 3.5D);
            player.serverLevel().addFreshEntity(pig);
        });
        shot("triggers-refused");
        inspect(minecraft, six);
        shot("triggers-reason");
        server(minecraft, player -> {
            var pig = EntityType.PIG.create(player.serverLevel());
            pig.moveTo(six.getX() + 0.5D, six.getY() + 0.5D, six.getZ() - 3.5D);
            player.serverLevel().addFreshEntity(pig);
            player.serverLevel().addFreshEntity(new ItemEntity(player.serverLevel(), six.getX() + 0.5D, six.getY() + 1.0D,
                    six.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 2), 0.0D, 0.0D, 0.0D));
        });
        shot("triggers-swept");
        run(20, () -> { });
        shot("triggers-swept-later");
        woken(minecraft);
        chained(minecraft);
    }

    /** The three Anchors of the lesson: without chalk, in a rehearsal, refused, and with a foe between them. Then an altar that nobody lit. */
    private static void chained(Minecraft minecraft) {
        BlockPos third = STAGE.offset(4, 0, 10);
        BlockPos second = third.west(4);
        BlockPos first = third.west(8);
        Lesson lesson = Lessons.of("chain");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            level.getEntitiesOfClass(Entity.class, new AABB(second).inflate(20.0D), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
            drawn(level, first, lesson.steps().get(2).after());
            drawn(level, second, lesson.steps().get(5).after());
            drawn(level, third, lesson.steps().get(8).after());
            level.setBlockAndUpdate(third.east(), Blocks.REDSTONE_LAMP.defaultBlockState());
            player.setGameMode(GameType.SURVIVAL);
            player.setInvulnerable(true);
            player.removeAllEffects();
            // In a peaceful world the foe would be gone at once.
            player.getServer().setDifficulty(Difficulty.EASY, true);
        });
        stand(minecraft, second.getCenter().add(0.0D, 4.0D, -8.0D), 0.0F, 38.0F);
        inspect(minecraft, first);
        shot("chain-no-wire");
        server(minecraft, player -> {
            for (BlockPos anchor : List.of(first, second)) {
                BlockPos.betweenClosed(anchor.east(1), anchor.east(3)).forEach(pos -> player.serverLevel().setBlockAndUpdate(pos, ModBlocks.CHALK_GLYPH.get().defaultBlockState()));
            }
        });
        useItem(minecraft, first, ItemStack.EMPTY);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        shot("chain-counts-nothing");
        server(minecraft, player -> {
            Mob foe = EntityType.HUSK.create(player.serverLevel());
            foe.setPersistenceRequired();
            foe.setInvulnerable(true);
            foe.moveTo(second.getX() + 2.5D, second.getY(), second.getZ() + 3.5D, 180.0F, 0.0F);
            foe.setNoAi(true);
            player.serverLevel().addFreshEntity(foe);
            for (BlockPos anchor : List.of(first, third)) {
                ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(anchor)).offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 32));
            }
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> minecraft.gui.getChat().clearMessages(false));
            server(minecraft, player -> ChalkWave.rehearse(player, (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(first)));
            run(9, () -> { });
            shot("chain-rehearsal-" + size[0]);
            run(20, () -> { });
            shot("chain-rehearsed-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        useItem(minecraft, first, ItemStack.EMPTY);
        run(12, () -> { });
        shot("chain-stopped");
        for (int[] size : SIZES) {
            wardScene(minecraft, second, "chain", size);
            stand(minecraft, second.getCenter().add(0.0D, 1.5D, -5.5D), 0.0F, 30.0F);
            scene(minecraft, second, "chain-model", size, 1.0D);
            if (size != SIZES[0]) {
                run(4, () -> ((Button) widget(minecraft, "screen.mathmod.ritual_scene.formula")).onPress());
            }
            run(4, () -> ((RitualSceneScreen) minecraft.screen).toLink(Role.WAKER));
            shot("scenes-chain-links-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, second.getCenter().add(0.0D, 4.0D, -8.0D), 0.0F, 38.0F);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            ((RuneAnchorBlockEntity) level.getBlockEntity(second)).offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 32));
            level.getEntitiesOfClass(Mob.class, new AABB(second).inflate(8.0D)).forEach(foe -> foe.setNoAi(false));
        });
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        useItem(minecraft, first, ItemStack.EMPTY);
        run(12, () -> { });
        shot("chain-alarm");
        inspect(minecraft, first);
        shot("chain-warned");

        // An altar that redstone lit, where the server asks for a signature too.
        BlockPos altar = STAGE.offset(0, 0, 10);
        ModConfigSpec.EnumValue<PeopleRule> people = MathModServerConfig.SPEC.getValues().get("automatic_magic.automaticMagicOnPeople");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            level.getEntitiesOfClass(Entity.class, new AABB(second).inflate(20.0D), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
            player.setInvulnerable(false);
            player.setGameMode(GameType.CREATIVE);
            player.getServer().setDifficulty(Difficulty.PEACEFUL, true);
            correspondence(level, altar);
            drawn(level, altar, Lessons.of("wake").steps().getLast().after());
            witnesses(level, altar, Items.QUARTZ);
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(altar);
            anchor.offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 64));
            people.set(PeopleRule.ALTAR_AND_SIGNATURE);
            anchor.trigger(level, null);
        });
        for (int[] size : SIZES) {
            wardScene(minecraft, altar, "people-altar", size);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, altar.getCenter().add(-3.0D, 4.0D, -8.0D), 0.0F, 38.0F);
        inspect(minecraft, altar);
        shot("people-altar-says");
        server(minecraft, player -> {
            people.set(PeopleRule.NOBODY);
            ServerLevel level = player.serverLevel();
            tiles(level);
            drawn(level, altar, Lessons.of("jump").steps().getLast().after());
            ((RuneAnchorBlockEntity) level.getBlockEntity(altar)).trigger(level, null);
        });
        inspect(minecraft, altar);
        shot("people-circle-says");
        server(minecraft, player -> {
            people.set(PeopleRule.USUAL);
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(altar)).trigger(player.serverLevel(), null);
        });
        run(8, () -> { });
        server(minecraft, player -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(altar)).trigger(player.serverLevel(), null));
        inspect(minecraft, altar);
        shot("people-circle-usual");

        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + (size == SIZES[0] ? "-" : "-small-") + (step + 1));
            }
            run(2, () -> ((GuideScreen) minecraft.screen).list());
            shot("guide-topics-chain-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A night and a morning beside an altar with a light sensor, and what its Anchor and its comparator say. */
    private static void woken(Minecraft minecraft) {
        BlockPos altar = STAGE.offset(0, 0, 10);
        BlockPos trigger = altar.west(6);
        Lesson lesson = Lessons.of("wake");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            level.getEntitiesOfClass(ItemEntity.class, new AABB(altar).inflate(12.0D)).forEach(Entity::discard);
            correspondence(level, altar);
            drawn(level, altar, lesson.steps().getLast().after());
            witnesses(level, altar, Items.QUARTZ);
            for (int x = 1; x <= 6; x++) {
                level.setBlockAndUpdate(altar.west(x), ModBlocks.CHALK_GLYPH.get().defaultBlockState());
            }
            BlockPos.betweenClosed(altar.west(6), altar.west(1)).forEach(pos -> level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos)));
            level.setBlockAndUpdate(altar.east(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
            level.setBlockAndUpdate(altar.east(2), Blocks.REDSTONE_WIRE.defaultBlockState());
            level.setBlockAndUpdate(trigger.west(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.POWERED, true));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, altar.getCenter().add(-3.0D, 4.0D, -8.0D), 0.0F, 38.0F);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            useItem(minecraft, trigger, new ItemStack(Items.REDSTONE, 8));
            shot("wake-powered-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.serverLevel().setDayTime(18_000L);
            player.serverLevel().setBlockAndUpdate(trigger.west(), Blocks.DAYLIGHT_DETECTOR.defaultBlockState());
        });
        run(30, () -> { });
        useItem(minecraft, trigger, new ItemStack(Items.REDSTONE, 8));
        shot("wake-night");
        server(minecraft, player -> player.serverLevel().setDayTime(24_500L));
        run(50, () -> { });
        shot("wake-morning-unpaid");
        inspect(minecraft, altar);
        shot("wake-unpaid-reason");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            ((RuneAnchorBlockEntity) level.getBlockEntity(altar)).offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 64));
            level.setDayTime(42_000L);
        });
        run(50, () -> { });
        server(minecraft, player -> player.serverLevel().setDayTime(48_500L));
        run(50, () -> minecraft.gui.getChat().clearMessages(false));
        shot("wake-morning-lit");
        for (int[] size : SIZES) {
            wardScene(minecraft, altar, "wake-lit", size);
        }
        resize(minecraft, SIZES[0]);
        run(4, () -> GuideScreen.open(lesson));
        for (int step = 0; step < lesson.steps().size(); step++) {
            step(minecraft, step, 1.0D, lesson.id() + "-" + (step + 1));
        }
        close(minecraft);
        resize(minecraft, SIZES[1]);
        run(4, () -> GuideScreen.open(lesson));
        step(minecraft, 3, 1.0D, lesson.id() + "-small-4");
        close(minecraft);
        resize(minecraft, SIZES[0]);
    }

    /** A whole circle drawn with ruler and compass, and what a player with each instrument sees while drawing. */
    private static void circles(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos whole = STAGE.offset(0, 0, 10);
        BlockPos begun = STAGE.offset(-16, 0, 9);
        Spot north = new Spot(0.0D, -4.0D);
        Spot next = Spot.CENTER.at(4.0D, Math.PI / 3.0D);
        ChalkDrawing full = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -6.0D), false).drawing()
                .circle(Spot.CENTER, new Spot(0.0D, -3.0D), false).drawing();
        for (int side = 0; side < 6; side++) {
            full = full.line(Spot.CENTER.at(6.0D, Math.PI * side / 3.0D), Spot.CENTER.at(6.0D, Math.PI * (side + 2) / 3.0D), false).drawing();
        }
        for (int side = 0; side < 4; side++) {
            full = full.line(Spot.CENTER.at(3.0D, Math.PI * side / 2.0D), Spot.CENTER.at(3.0D, Math.PI * (side + 1) / 2.0D), false).drawing();
        }
        ChalkDrawing finished = full;
        ChalkDrawing started = ChalkDrawing.EMPTY.circle(Spot.CENTER, north, false).drawing()
                .circle(north, Spot.CENTER, true).drawing().circle(new Spot(0.0D, 4.0D), Spot.CENTER, true).drawing()
                .line(north, next, false).drawing();
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(3_000L);
            for (int x = -25; x <= 9; x++) {
                for (int z = 0; z <= 19; z++) {
                    level.setBlockAndUpdate(STAGE.offset(x, -1, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    for (int y = 0; y <= 3; y++) {
                        level.setBlockAndUpdate(STAGE.offset(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                }
            }
            for (BlockPos anchor : List.of(whole, begun)) {
                level.setBlockAndUpdate(anchor, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            }
            ((RuneAnchorBlockEntity) level.getBlockEntity(whole)).setDrawing(finished);
            ((RuneAnchorBlockEntity) level.getBlockEntity(begun)).setDrawing(started);
            player.getInventory().clearContent();
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 32));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(0.5D, 212.0D, 4.5D), 0.0F, 66.0F);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            shot("circles-above-" + size[0]);
            stand(minecraft, new Vec3(0.5D, 200.0D, 1.5D), 0.0F, 25.0F);
            inspect(minecraft, whole);
            shot("circles-standing-" + size[0]);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            aim(minecraft, begun, new Spot(2.0D, -4.8D), next, laid(ModItems.RULER.get(), begun, Spot.CENTER.at(4.0D, Math.PI * 2.0D / 3.0D)));
            shot("circles-ruler-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        aim(minecraft, begun, new Spot(1.5D, -2.8D), new Spot(3.0D, 0.0D), laid(ModItems.DRAWING_COMPASS.get(), begun, Spot.CENTER));
        shot("circles-compass");
        useInstrument(minecraft, begun, new Spot(3.0D, 0.0D));
        shot("circles-compass-drawn");
        aim(minecraft, begun, new Spot(1.0D, -5.5D), north.toward(next, 0.5D), new ItemStack(ModItems.SET_SQUARE.get()));
        shot("circles-square-line");
        useInstrument(minecraft, begun, north.toward(next, 0.5D));
        aim(minecraft, begun, new Spot(1.0D, -5.5D), new Spot(0.0D, -2.0D), null);
        shot("circles-square-spot");
        useInstrument(minecraft, begun, new Spot(0.0D, -2.0D));
        shot("circles-square-drawn");
        stand(minecraft, new Vec3(-15.5D, 210.0D, 4.5D), 0.0F, 66.0F);
        shot("circles-begun-above");
        server(minecraft, player -> player.getInventory().setItem(player.getInventory().selected, ItemStack.EMPTY));
        shot("circles-begun-hands-free");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.RULER.get()));
            player.getInventory().setItem(1, new ItemStack(ModItems.DRAWING_COMPASS.get()));
            player.getInventory().setItem(2, new ItemStack(ModItems.SET_SQUARE.get()));
        });
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        for (int slot = 0; slot < 3; slot++) {
            int column = slot;
            run(6, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 17 + column * 18, screen.getGuiTop() + 151);
            });
            shot("circles-tooltip-" + slot);
        }
        close(minecraft);
        // Rain takes one stroke at a time. The faster random ticks only shorten the wait.
        server(minecraft, player -> {
            player.serverLevel().getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(40, player.getServer());
            player.serverLevel().setWeatherParameters(0, 6_000, true, false);
        });
        stand(minecraft, new Vec3(0.5D, 212.0D, 4.5D), 0.0F, 66.0F);
        run(120, () -> { });
        shot("circles-rain");
        server(minecraft, player -> {
            player.serverLevel().getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(3, player.getServer());
            player.serverLevel().setWeatherParameters(6_000, 0, false, false);
        });
    }

    /** The ruler closes a triangle, and then the compass draws learned figures at once. */
    private static void learned(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        Spot north = new Spot(0.0D, -4.0D);
        Spot last = corner(3, 4.0D, 0.0D, 2);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            drawn(level, anchor, ring(4.0D).line(north, corner(3, 4.0D, 0.0D, 1), false).drawing()
                    .line(corner(3, 4.0D, 0.0D, 1), last, false).drawing());
            player.getInventory().clearContent();
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 32));
        });
        resize(minecraft, SIZES[0]);
        aim(minecraft, anchor, new Spot(0.5D, -8.0D), north, laid(ModItems.RULER.get(), anchor, last));
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        useInstrument(minecraft, anchor, north);
        shot("learned-triangle");
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DRAWING_COMPASS.get())));
        server(minecraft, player -> player.getMainHandItem().use(player.serverLevel(), player, InteractionHand.MAIN_HAND));
        shot("learned-chosen");
        server(minecraft, player -> {
            Shape.ALL.forEach(shape -> LearnedShapes.learn(player, shape));
            drawn(player.serverLevel(), anchor, ring(6.0D));
        });
        ItemStack compass = laid(ModItems.DRAWING_COMPASS.get(), anchor, Spot.CENTER);
        compass.set(ModDataComponents.COMPASS_SHAPE.get(), new Shape(5, 2).id());
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, anchor, new Spot(0.5D, -8.0D), new Spot(0.0D, -6.0D), compass);
            shot("learned-star-before-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        useInstrument(minecraft, anchor, new Spot(0.0D, -6.0D));
        shot("learned-star");
        stand(minecraft, new Vec3(0.5D, 211.0D, 4.0D), 0.0F, 66.0F);
        shot("learned-star-above");
        server(minecraft, player -> {
            ItemStack stack = player.getMainHandItem().copy();
            player.getInventory().clearContent();
            player.getInventory().setItem(0, stack);
        });
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
        });
        shot("learned-compass-tooltip");
        close(minecraft);
    }

    /** Three circles with symbols, and the palette that puts them there. */
    private static void signs(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos sweep = STAGE.offset(0, 0, 10);
        BlockPos ore = STAGE.offset(-16, 0, 10);
        BlockPos mantle = STAGE.offset(16, 0, 10);
        Spot empty = Spot.CENTER.at(4.0D, Math.PI * 1.6D);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            drawn(level, sweep, sweepCircle());
            drawn(level, ore, oreCircle());
            drawn(level, mantle, mantleCircle());
            player.getInventory().clearContent();
        });
        resize(minecraft, SIZES[0]);
        for (var circle : Map.of("sweep", 0.5D, "ore", -15.5D, "mantle", 16.5D).entrySet()) {
            stand(minecraft, new Vec3(circle.getValue(), 210.0D, 5.5D), 0.0F, 66.0F);
            shot("signs-above-" + circle.getKey());
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(-15.5D, 200.0D, 2.5D), 0.0F, 25.0F);
            inspect(minecraft, ore);
            shot("signs-inspected-" + size[0]);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            aim(minecraft, ore, empty.toward(Spot.CENTER, -0.5D), empty, new ItemStack(ModItems.CHALK.get(), 32));
            shot("signs-empty-spot-" + size[0]);
            useInstrument(minecraft, ore, empty);
            shot("signs-palette-" + size[0]);
            run(5, () -> hoverWidget(minecraft, Sign.WAVE.translationKey()));
            shot("signs-palette-tooltip-" + size[0]);
            pressWidget(minecraft, Sign.IMPULSE.translationKey());
            shot("signs-dots-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        useInstrument(minecraft, ore, empty);
        pressWidget(minecraft, Sign.IMPULSE.translationKey());
        run(10, () -> minecraft.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_4, 0, 0));
        shot("signs-drawn");
        useInstrument(minecraft, ore, empty);
        shot("signs-palette-again");
        close(minecraft);
        aim(minecraft, ore, new Spot(0.0D, 2.0D), Spot.CENTER, null);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.getBlockState(ore).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(ore), Direction.UP, ore, false));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            shot("signs-palette-middle-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.sign_palette.theorems");
            shot("signs-palette-theorems-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.sign_palette.signs");
        }
        resize(minecraft, SIZES[0]);
        close(minecraft);
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
        });
        shot("signs-chalk-tooltip");
        close(minecraft);
    }

    /** A triangle and a square drawn block by block: the palette on a line, a corner that is missing, what the Anchor says, its screen, the window, and the lesson. */
    private static void hand(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos triangle = STAGE.offset(0, 0, 10);
        BlockPos square = STAGE.offset(-14, 0, 10);
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        BlockPos who = triangle.offset(0, 0, -4);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            byHand(level, triangle, new int[][]{{0, -4}, {3, 2}, {-3, 2}}, Sign.SELF, Sign.UP, Sign.IMPULSE);
            byHand(level, square, new int[][]{{1, -4}, {4, 1}, {-1, 4}, {-4, -1}}, Sign.SELF, Sign.SWIFTNESS, Sign.AMOUNT, Sign.TIME);
            player.getInventory().clearContent();
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            near(minecraft, triangle);
            server(minecraft, player -> useChalk(player, who));
            run(10, () -> expect(minecraft.screen instanceof SignPaletteScreen, "chalk on the line opens the palette"));
            shot("hand-palette-" + size[0]);
            close(minecraft);
            inspect(minecraft, triangle);
            shot("hand-says-" + size[0]);
            useItem(minecraft, triangle, chalk);
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "a figure drawn by hand opens the window"));
            shot("hand-window-" + size[0]);
            close(minecraft);
            server(minecraft, player -> RitualScenes.open(player, triangle));
            run(30, () -> { });
            shot("hand-screen-" + size[0]);
            close(minecraft);
            inspect(minecraft, square);
            shot("hand-square-says-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        above(minecraft, triangle);
        shot("hand-triangle");
        above(minecraft, square);
        shot("hand-square");
        BlockPos crooked = STAGE.offset(14, 0, 10);
        server(minecraft, player -> byHand(player.serverLevel(), crooked, new int[][]{{0, -6}, {4, 3}, {-1, 3}}, Sign.SELF, Sign.UP, Sign.ANGLE));
        for (int[] size : SIZES) {
            resize(minecraft, size);
            near(minecraft, crooked);
            server(minecraft, player -> useChalk(player, crooked.offset(-1, 0, 3)));
            shot("hand-shapes-" + size[0]);
            close(minecraft);
            inspect(minecraft, crooked);
            shot("hand-crooked-says-" + size[0]);
            useItem(minecraft, crooked, chalk);
            shot("hand-crooked-window-" + size[0]);
            close(minecraft);
            server(minecraft, player -> RitualScenes.open(player, crooked));
            run(30, () -> { });
            shot("hand-crooked-screen-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        above(minecraft, crooked);
        shot("hand-crooked");
        near(minecraft, triangle);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            ChalkItem.markLine(player, triangle.offset(-3, 0, 2), false);
            use(level, player, triangle);
        });
        shot("hand-missing-corner");
        useItem(minecraft, triangle, chalk);
        shot("hand-half-made");
        close(minecraft);
        for (Lesson lesson : List.of(Lessons.of("hand"), Lessons.of("crooked"))) {
            for (int[] size : SIZES) {
                resize(minecraft, size);
                run(4, () -> GuideScreen.open(lesson));
                for (int step = 0; step < lesson.steps().size(); step++) {
                    step(minecraft, step, 1.0D, lesson.id() + (size == SIZES[0] ? "-" : "-small-") + (step + 1));
                }
                close(minecraft);
            }
        }
    }

    private static void use(ServerLevel level, ServerPlayer player, BlockPos pos) {
        level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    /** Lines of blocks from corner to corner, with a symbol on each. */
    private static void byHand(ServerLevel level, BlockPos anchor, int[][] corners, Sign... signs) {
        ChalkDrawing marks = ChalkDrawing.EMPTY;
        Set<BlockPos> line = new HashSet<>();
        for (int i = 0; i < corners.length; i++) {
            Spot from = new Spot(corners[i][0], corners[i][1]);
            Spot to = new Spot(corners[(i + 1) % corners.length][0], corners[(i + 1) % corners.length][1]);
            int blocks = (int) Math.max(Math.abs(to.x() - from.x()), Math.abs(to.z() - from.z()));
            for (int block = 0; block < blocks; block++) {
                Spot at = from.toward(to, (double) block / blocks);
                line.add(anchor.offset((int) Math.round(at.x()), 0, (int) Math.round(at.z())));
            }
            marks = marks.mark(new Mark(from, signs[i], signs[i] == Sign.IMPULSE || signs[i] == Sign.AMOUNT || signs[i] == Sign.TIME ? 4 : 0)).drawing();
        }
        line.forEach(pos -> level.setBlockAndUpdate(pos, ModBlocks.CHALK_GLYPH.get().defaultBlockState()));
        line.forEach(pos -> level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos)));
        for (int[] corner : corners) {
            BlockPos pos = anchor.offset(corner[0], 0, corner[1]);
            level.setBlockAndUpdate(pos, level.getBlockState(pos).setValue(ChalkGlyphBlock.CORNER, true));
        }
        drawn(level, anchor, marks);
    }

    /** The chalk window: a function built from nothing, its guide, its chalk, what is in the way, and drawings made by hand. */
    private static void window(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos fresh = STAGE.offset(0, 0, 10);
        BlockPos sweep = STAGE.offset(-16, 0, 10);
        BlockPos ore = STAGE.offset(16, 0, 10);
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            drawn(level, fresh, ChalkDrawing.EMPTY);
            drawn(level, sweep, sweepCircle());
            drawn(level, ore, oreCircle());
            player.getInventory().clearContent();
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            near(minecraft, fresh);
            useItem(minecraft, fresh, chalk);
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
            shot("window-first-" + size[0]);
            for (int i = 0; i < 6; i++) {
                run(2, () -> minecraft.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_TAB, 0, 0));
            }
            shot("window-keyboard-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        useItem(minecraft, fresh, chalk);
        option(minecraft, Component.translatable(Sign.CREATURES.translationKey()));
        slot(minecraft, Component.translatable("screen.mathmod.chalk_function.until.usual"));
        option(minecraft, Component.translatable("screen.mathmod.chalk_function.blocks", 6));
        slot(minecraft, Component.translatable(Sign.UP.translationKey()));
        option(minecraft, Component.translatable(Sign.STEP.translationKey()));
        slot(minecraft, Component.literal("1/6"));
        shot("window-frame-1024");
        slot(minecraft, Component.translatable("screen.mathmod.chalk_function.gap.how_much"));
        shot("window-open-slot-1024");
        option(minecraft, Component.translatable(Sign.IMPULSE.translationKey()));
        run(4, () -> minecraft.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_7, 0, 0));
        run(5, () -> hover(minecraft, last(minecraft, Component.translatable("screen.mathmod.chalk_function.measured").getString())));
        shot("window-tooltip-1024");
        slot(minecraft, Component.translatable("screen.mathmod.chalk_function.notice.nothing"));
        option(minecraft, Component.translatable("screen.mathmod.chalk_function.notice.tells"));
        run(4, () -> minecraft.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_2, 0, 0));
        shot("window-built-1024");
        pressWidget(minecraft, "screen.mathmod.chalk_function.guide");
        shot("window-guided-1024");
        close(minecraft);
        above(minecraft, fresh);
        shot("window-world-guide");
        near(minecraft, fresh);
        useItem(minecraft, fresh, chalk);
        shot("window-again-1024");
        pressWidget(minecraft, "screen.mathmod.chalk_function.write");
        run(10, () -> expect(!((RuneAnchorBlockEntity) minecraft.level.getBlockEntity(fresh)).drawing().isEmpty(), "the window draws on the floor"));
        shot("window-written-1024");
        close(minecraft);
        above(minecraft, fresh);
        shot("window-world-chalk");
        near(minecraft, fresh);
        useItem(minecraft, fresh, chalk);
        // Another verb needs another figure, and the old one is in the way.
        slot(minecraft, Component.translatable("screen.mathmod.chalk_function.verb.push"));
        shot("window-verbs-1024");
        option(minecraft, Component.translatable("screen.mathmod.chalk_function.does.keep"));
        for (int[] size : SIZES) {
            resize(minecraft, size);
            if (size[0] < 1000) {
                pressWidget(minecraft, "screen.mathmod.chalk_function.tab.floor");
            }
            shot("window-leftover-" + size[0]);
        }
        close(minecraft);
        for (int[] size : new int[][]{{1024, 800, 2}, {640, 480, 2}, {1280, 960, 3}, {1280, 960, 4}, {854, 480, 2}}) {
            String name = "-" + size[0] + "x" + size[2];
            resize(minecraft, size);
            run(6, () -> {
                minecraft.options.guiScale().set(size[2]);
                minecraft.resizeDisplay();
            });
            near(minecraft, sweep);
            useItem(minecraft, sweep, chalk);
            shot("window-sweep" + name);
            if (size[0] / size[2] < 400) {
                pressWidget(minecraft, "screen.mathmod.chalk_function.tab.floor");
                shot("window-sweep-floor" + name);
            }
            close(minecraft);
            near(minecraft, ore);
            useItem(minecraft, ore, chalk);
            shot("window-ore" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(sweep)).setProgram(AnchorProgramPreset.OFFERING_SPARK));
        near(minecraft, sweep);
        useItem(minecraft, sweep, chalk);
        shot("window-silent-1024");
        run(4, () -> minecraft.screen.mouseScrolled(minecraft.getWindow().getGuiScaledWidth() / 2.0D - 200.0D, minecraft.getWindow().getGuiScaledHeight() / 2.0D, 0.0D, -20.0D));
        shot("window-silent-end-1024");
        close(minecraft);
    }

    /** A circle that has worked is kept as a symbol, and the symbol is written small, large and as a miniature. */
    private static void ciphers(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos first = STAGE.offset(0, 0, 10);
        BlockPos large = first.offset(10, 0, 0);
        BlockPos small = first.offset(8, 0, -5);
        BlockPos built = first.offset(10, 0, -5);
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        CipherPixels arrow = CipherPixels.parse(Lessons.ARROW).getOrThrow();
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.setData(ModAttachments.CIPHERS, CipherBook.NONE);
            drawn(player.serverLevel(), first, Lessons.of("cipher").steps().get(2).after());
            for (BlockPos pos : List.of(large, small, built)) {
                drawn(player.serverLevel(), pos, ChalkDrawing.EMPTY);
            }
            player.getInventory().clearContent();
        });
        near(minecraft, first);
        useItem(minecraft, first, chalk);
        pressWidget(minecraft, "screen.mathmod.chalk_function.ciphers");
        shot("ciphers-unproved-1024");
        close(minecraft);
        server(minecraft, player -> {
            // Alone it only throws the player a little, and the camera must not move.
            ItemEntity offering = new ItemEntity(player.serverLevel(), first.getX() + 0.5D, first.getY() + 1.0D, first.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64));
            player.serverLevel().addFreshEntity(offering);
            expect(((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(first)).execute(player.serverLevel(), player).success(), "the circle works");
            offering.discard();
            player.setDeltaMovement(Vec3.ZERO);
        });
        for (int[] size : new int[][]{{1024, 800, 2}, {640, 480, 2}, {1280, 960, 4}, {854, 480, 2}}) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            near(minecraft, first);
            useItem(minecraft, first, chalk);
            shot("ciphers-window" + name);
            pressWidget(minecraft, "screen.mathmod.chalk_function.ciphers");
            shot("ciphers-none" + name);
            pressWidget(minecraft, "screen.mathmod.ciphers.keep");
            run(4, () -> ((KeepCipherScreen) minecraft.screen).paint(CipherPixels.EMPTY.with(1, 0, true).with(2, 0, true), "Erguer"));
            shot("ciphers-few" + name);
            run(4, () -> ((KeepCipherScreen) minecraft.screen).paint(arrow, "Erguer"));
            shot("ciphers-arrow" + name);
            pressWidget(minecraft, "screen.mathmod.ciphers.tab.circle");
            shot("ciphers-built" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        for (int i = 0; i < 2; i++) {
            boolean paints = i == 0;
            near(minecraft, first);
            useItem(minecraft, first, chalk);
            pressWidget(minecraft, "screen.mathmod.chalk_function.ciphers");
            pressWidget(minecraft, "screen.mathmod.ciphers.keep");
            if (!paints) {
                pressWidget(minecraft, "screen.mathmod.ciphers.tab.circle");
            }
            run(4, () -> ((KeepCipherScreen) minecraft.screen).paint(arrow, paints ? "Erguer" : "Salto em miniatura"));
            pressWidget(minecraft, "screen.mathmod.ciphers.keep.do");
            run(10, () -> expect(CipherScribe.book(minecraft.player).ciphers().size() == (paints ? 1 : 2), "the Cipher is kept"));
            close(minecraft);
        }
        server(minecraft, player -> {
            List<Cipher> known = CipherScribe.book(player).ciphers();
            player.setItemInHand(InteractionHand.MAIN_HAND, chalk.copy());
            player.connection.teleport(large.getX() + 0.5D, 203.0D, large.getZ() - 2.0D, 0.0F, 60.0F);
            CipherScribe.write(player, large, known.get(0).id(), true);
            CipherScribe.write(player, small, known.get(0).id(), false);
            CipherScribe.write(player, built, known.get(1).id(), false);
            expect(((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(small)).hasCipher(), "the small one is written");
            expect(((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(large)).hasCipher(), "the large one is written");
            expect(((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(built)).hasCipher(), "the miniature is written");
        });
        stand(minecraft, new Vec3(large.getX() + 0.5D, 206.0D, large.getZ() + 6.0D), 180.0F, 52.0F);
        shot("ciphers-world-large");
        stand(minecraft, new Vec3(small.getX() + 1.5D, 201.0D, small.getZ() - 1.8D), 0.0F, 45.0F);
        shot("ciphers-world-small");
        near(minecraft, large);
        useItem(minecraft, large, ItemStack.EMPTY);
        shot("ciphers-world-touch");
        server(minecraft, player -> RitualScenes.open(player, large));
        run(40, () -> { });
        shot("ciphers-scene-1024");
        close(minecraft);
        server(minecraft, player -> {
            player.serverLevel().removeBlock(large.offset(0, 0, -3), false);
            use(player.serverLevel(), player, large);
        });
        shot("ciphers-world-broken");
        for (int[] size : new int[][]{{1024, 800, 2}, {640, 480, 2}, {1280, 960, 4}, {854, 480, 2}}) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            near(minecraft, first);
            useItem(minecraft, first, chalk);
            pressWidget(minecraft, "screen.mathmod.chalk_function.ciphers");
            shot("ciphers-list" + name);
            close(minecraft);
            useAir(minecraft, new ItemStack(ModItems.FIELD_LEDGER.get()));
            shot("ciphers-notebook" + name);
            pressWidget(minecraft, "screen.mathmod.field_ledger.tab.ciphers");
            shot("ciphers-ledger" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            Cipher known = CipherScribe.book(player).ciphers().getFirst();
            player.setData(ModAttachments.CIPHERS, CipherBook.NONE);
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(small);
            expect(anchor.hides(player) && known.drawn().isPresent(), "a stranger is told nothing");
        });
        near(minecraft, small);
        useItem(minecraft, small, ItemStack.EMPTY);
        run(4, () -> { });
        inspect(minecraft, small);
        shot("ciphers-world-stranger");
        close(minecraft);
        Lesson lesson = Lessons.of("cipher");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + (size == SIZES[0] ? "-" : "-small-") + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** Ciphers in the corner and in the middle of another circle, and the gaps of one. */
    private static void fitting(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos fresh = STAGE.offset(0, 0, 10);
        BlockPos proved = fresh.offset(-10, 0, 0);
        BlockPos open = fresh.offset(10, 0, 0);
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        ChalkFunction lift = ChalkFunction.of(Lessons.of("cipher").steps().get(2).after()).orElseThrow();
        ChalkFunction count = ChalkFunction.of(Lessons.of("fitting").steps().get(2).after()).orElseThrow();
        CipherPixels arrow = CipherPixels.parse(Lessons.ARROW).getOrThrow();
        List<Gap> gaps = Gap.of(lift);
        Cipher counts = new Cipher("counts", "Contar", "", Optional.of(CipherPixels.parse(Lessons.FORK).getOrThrow()), List.of(), count);
        Cipher lifts = new Cipher("lifts", "Erguer", "", Optional.of(arrow), gaps.subList(gaps.size() - 2, gaps.size()), lift);
        List<Pig> pigs = new ArrayList<>();
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(counts));
            for (BlockPos pos : List.of(fresh, open)) {
                drawn(player.serverLevel(), pos, ChalkDrawing.EMPTY);
            }
            drawn(player.serverLevel(), proved, lift.drawing());
            BlockPos home = open.offset(-3, 0, -4);
            player.serverLevel().setBlockAndUpdate(home, ModBlocks.PLACE_SIGIL.get().defaultBlockState());
            ((PlaceSigilBlockEntity) player.serverLevel().getBlockEntity(home)).write(new PlaceValue("casa", new PlaceValue.Point(home, Level.OVERWORLD)));
            player.getInventory().clearContent();
        });
        near(minecraft, proved);
        server(minecraft, player -> {
            ItemEntity offering = new ItemEntity(player.serverLevel(), proved.getX() + 0.5D, proved.getY() + 1.0D, proved.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64));
            player.serverLevel().addFreshEntity(offering);
            expect(((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(proved)).execute(player.serverLevel(), player).success(), "the circle works");
            offering.discard();
            player.setDeltaMovement(Vec3.ZERO);
        });
        int[][] sizes = {{1024, 800, 2}, {640, 480, 2}, {1280, 960, 4}, {854, 480, 2}};
        for (int[] size : sizes) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            near(minecraft, proved);
            useItem(minecraft, proved, chalk);
            pressWidget(minecraft, "screen.mathmod.chalk_function.ciphers");
            pressWidget(minecraft, "screen.mathmod.ciphers.keep");
            run(4, () -> ((KeepCipherScreen) minecraft.screen).paint(arrow, "Erguer"));
            typed(minecraft, "where", "direction");
            typed(minecraft, "how_much", "number");
            shot("fitting-keep" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(counts).with(lifts)));
        for (int[] size : sizes) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            near(minecraft, fresh);
            useItem(minecraft, fresh, chalk);
            option(minecraft, Component.translatable(Sign.SELF.translationKey()));
            slot(minecraft, Component.translatable("screen.mathmod.chalk_function.gap.how_much"));
            option(minecraft, Component.literal("Contar"));
            shot("fitting-count" + name);
            slot(minecraft, Component.translatable("screen.mathmod.chalk_function.call.nothing"));
            option(minecraft, Component.literal("Erguer"));
            shot("fitting-call" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, chalk.copy());
            ChalkFunction self = new ChalkFunction(List.of(new Phrase(Phrase.Kind.PUSH, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.SELF, 0), new Phrase.Answer.Symbol(Sign.UP, 0),
                    new Phrase.Answer.Symbol(Sign.CIPHER, 0, CipherText.of(counts))), null)), List.of(), 0.0D, 0.0D, Optional.empty(), CipherText.of(lifts));
            player.connection.teleport(fresh.getX() + 0.5D, 200.0D, fresh.getZ() + 2.5D, 180.0F, 40.0F);
            ChalkScribe.write(player, fresh, self, true);
            expect(self.isSaidBy(((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(fresh)).drawing()), "both Ciphers are written");
            for (int[] at : new int[][]{{-4, 1}, {4, 2}, {3, -3}}) {
                Pig pig = EntityType.PIG.create(player.serverLevel());
                pig.setNoAi(true);
                pig.moveTo(fresh.getX() + at[0] + 0.5D, fresh.getY(), fresh.getZ() + at[1] + 0.5D);
                player.serverLevel().addFreshEntity(pig);
                pigs.add(pig);
            }
        });
        stand(minecraft, new Vec3(fresh.getX() + 0.5D, 205.0D, fresh.getZ() + 6.0D), 180.0F, 48.0F);
        shot("fitting-world");
        near(minecraft, fresh);
        inspect(minecraft, fresh);
        shot("fitting-touch");
        server(minecraft, player -> RitualScenes.open(player, fresh));
        run(40, () -> { });
        shot("fitting-scene");
        close(minecraft);
        near(minecraft, open);
        server(minecraft, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, chalk.copy());
            CipherScribe.write(player, open, lifts.id(), false);
        });
        run(10, () -> expect(minecraft.screen instanceof CipherGapsScreen, "a written one asks for what it needs"));
        close(minecraft);
        for (int[] size : sizes) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            near(minecraft, open);
            useItem(minecraft, open, chalk);
            run(10, () -> expect(minecraft.screen instanceof CipherGapsScreen, "chalk opens the gaps"));
            option(minecraft, Component.literal("7"));
            shot("fitting-gaps" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        useItem(minecraft, open, chalk);
        run(10, () -> expect(minecraft.screen instanceof CipherGapsScreen, "chalk opens the gaps"));
        option(minecraft, Component.literal("7"));
        run(10, () -> minecraft.screen.children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast)
                .filter(widget -> widget.getMessage().getString().equals(Component.translatable("screen.mathmod.ciphers.fill.do", CipherLimits.current().chalkFill()).getString())).findFirst().orElseThrow()
                .keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0));
        server(minecraft, player -> expect(((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(open)).cipherLook().orElseThrow().fills().contains(7), "the gap is filled"));
        stand(minecraft, new Vec3(open.getX() + 1.5D, 201.0D, open.getZ() - 1.8D), 0.0F, 45.0F);
        shot("fitting-world-gaps");
        for (int[] size : sizes) {
            scaled(minecraft, size);
            near(minecraft, open);
            useAir(minecraft, new ItemStack(ModItems.FIELD_LEDGER.get()));
            pressWidget(minecraft, "screen.mathmod.field_ledger.tab.ciphers");
            slot(minecraft, Component.literal("Erguer"));
            shot("fitting-ledger-" + size[0] + "x" + size[2]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> pigs.forEach(Pig::discard));
        Lesson lesson = Lessons.of("fitting");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + (size == SIZES[0] ? "-" : "-small-") + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A Cipher for each one on a list, and Ciphers that go along on a talisman. */
    private static void carried(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos center = STAGE.offset(0, 0, 10);
        BlockPos list = STAGE.offset(-13, 0, 10);
        Spot each = new Spot(2.0D, -5.0D);
        Lesson lesson = Lessons.of("through");
        ChalkDrawing taught = lesson.steps().getLast().after();
        ChalkFunction lift = ChalkFunction.of(Lessons.of("cipher").steps().get(2).after()).orElseThrow();
        Cipher lifts = new Cipher("lifts", "Erguer", "", CipherPixels.parse(Lessons.ARROW).result(), List.of(), lift);
        Cipher known = CipherText.any(taught.markAt(each, Spot.SAME).orElseThrow().matter()).orElseThrow();
        Cipher counts = new Cipher("counts", known.name(), "", known.drawn(), known.gaps(), known.function());
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        List<Pig> pigs = new ArrayList<>();
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(lifts));
            correspondence(level, center);
            drawn(level, center, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
            fill(level, center.below(), Items.RAW_IRON, 24, Items.RAW_COPPER, 16);
            drawn(level, list, taught);
            witnesses(level, center, Items.QUARTZ);
            ((RuneAnchorBlockEntity) level.getBlockEntity(center)).execute(level);
            for (int[] at : new int[][]{{-4, 2}, {4, 2}}) {
                Pig pig = EntityType.PIG.create(level);
                pig.setNoAi(true);
                pig.moveTo(list.getX() + at[0] + 0.5D, list.getY(), list.getZ() + at[1] + 0.5D);
                level.addFreshEntity(pig);
                pigs.add(pig);
            }
        });
        aim(minecraft, list, new Spot(4.5D, -5.0D), each, chalk);
        useInstrument(minecraft, list, each);
        run(12, () -> expect(minecraft.screen instanceof SignPaletteScreen, "chalk in the middle opens the palette"));
        shot("carried-none");
        close(minecraft);
        server(minecraft, player -> player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(lifts).with(counts)));
        int[][] sizes = {{1024, 800, 2}, {640, 480, 2}, {1280, 960, 4}, {854, 480, 2}};
        for (int[] size : sizes) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            aim(minecraft, list, new Spot(4.5D, -5.0D), each, chalk);
            useInstrument(minecraft, list, each);
            run(12, () -> expect(minecraft.screen instanceof SignPaletteScreen, "chalk in the middle opens the palette"));
            shot("carried-palette" + name);
            pressWidget(minecraft, "screen.mathmod.sign_palette.signs");
            shot("carried-symbols" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(list.getX() + 0.5D, 206.0D, list.getZ() - 12.5D), 0.0F, 42.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        shot("carried-floor");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            wardScene(minecraft, list, "carried-list", size);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> RitualScenes.open(player, list));
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        for (int i = 0; i < 20; i++) {
            run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
        }
        shot("carried-function");
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(false));
        for (int i = 0; i < 20; i++) {
            run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
        }
        shot("carried-words");
        close(minecraft);
        for (int[] size : sizes) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            openDesk(minecraft, false);
            shot("carried-desk" + name);
            pressWidget(minecraft, "screen.mathmod.ciphers.title");
            slot(minecraft, Component.literal("Contar"));
            shot("carried-place" + name);
            slot(minecraft, Component.literal("Erguer"));
            shot("carried-fits" + name);
            pressWidget(minecraft, "screen.mathmod.ciphers.carry");
            run(20, () -> expect(minecraft.screen instanceof ProofDeskScreen && ProgramStorage.get(minecraft.player.getMainHandItem()).isPresent(), "the talisman has it"));
            shot("carried-inscribed" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> pigs.forEach(Pig::discard));
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + (size == SIZES[0] ? "-" : "-small-") + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** An ellipse with two nails and a string, as an edge and as a path. */
    private static void curves(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        Spot west = new Spot(-3.0D, 0.0D);
        Spot east = new Spot(3.0D, 0.0D);
        Spot north = new Spot(0.0D, -4.0D);
        Lesson edge = Lessons.of("ellipse");
        Lesson path = Lessons.of("bend");
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 32));
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY);
        });
        aim(minecraft, anchor, new Spot(1.5D, 3.0D), west, new ItemStack(ModItems.MARKING_STRING.get()));
        useInstrument(minecraft, anchor, west);
        shot("curves-nail");
        aim(minecraft, anchor, new Spot(4.5D, 2.5D), east, null);
        shot("curves-second-nail");
        useInstrument(minecraft, anchor, east);
        aim(minecraft, anchor, new Spot(2.0D, -6.5D), north, null);
        shot("curves-aim");
        useInstrument(minecraft, anchor, north);
        shot("curves-drawn");
        above(minecraft, anchor);
        shot("curves-above");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.MARKING_STRING.get()));
        });
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
        });
        shot("curves-tooltip");
        close(minecraft);
        for (Lesson lesson : List.of(edge, path)) {
            String name = "curves-" + lesson.id();
            server(minecraft, player -> drawn(player.serverLevel(), anchor, lesson.steps().getLast().after()));
            for (int[] size : SIZES) {
                wardScene(minecraft, anchor, name, size);
            }
            resize(minecraft, SIZES[0]);
            actingWords(minecraft, anchor, name);
            for (int[] size : SIZES) {
                resize(minecraft, size);
                run(4, () -> GuideScreen.open(lesson));
                for (int step = 0; step < lesson.steps().size(); step++) {
                    step(minecraft, step, 1.0D, lesson.id() + "-" + size[0] + "-" + (step + 1));
                }
                close(minecraft);
            }
            resize(minecraft, SIZES[0]);
        }
    }

    /** Wheels on a line by hand, one and then more, and what the Anchor says of them. */
    private static void contour(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        Lesson lesson = Lessons.of("contour");
        List<BlockPos> line = new ArrayList<>();
        for (int i = -5; i <= 5; i++) {
            line.addAll(List.of(anchor.offset(i, 0, Math.abs(i) - 6), anchor.offset(i, 0, 4)));
        }
        for (int i = 0; i < 4; i++) {
            line.addAll(List.of(anchor.offset(-5, 0, i), anchor.offset(5, 0, i)));
        }
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY);
            line.forEach(pos -> player.serverLevel().setBlockAndUpdate(pos, ModBlocks.CHALK_GLYPH.get().defaultBlockState()));
            line.forEach(pos -> player.serverLevel().setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(player.serverLevel().getBlockState(pos), player.serverLevel(), pos)));
        });
        for (int wheels : new int[]{1, 2, 5, 12}) {
            above(minecraft, anchor);
            server(minecraft, player -> {
                ItemStack wheel = new ItemStack(ModItems.TOOTHED_WHEEL.get());
                for (int i = 0; i < wheels; i++) {
                    com.mathmod.item.HeldButton.release(player);
                    wheel.useOn(new UseOnContext(player.serverLevel(), player, InteractionHand.MAIN_HAND, wheel, new BlockHitResult(Vec3.atBottomCenterOf(line.getLast()), Direction.UP, line.getLast(), false)));
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, wheel);
            });
            shot("contour-" + wheels);
        }
        server(minecraft, player -> {
            com.mathmod.item.HeldButton.release(player);
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false)));
        });
        shot("contour-drawn");
        actingWords(minecraft, anchor, "contour");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.TOOTHED_WHEEL.get()));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            run(6, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
            });
            shot("contour-tooltip-" + size[0]);
            close(minecraft);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "contour-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            line.forEach(pos -> player.serverLevel().removeBlock(pos, false));
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY);
            player.getInventory().clearContent();
        });
    }

    /** The pieces of a Tracer, what they say while somebody looks at them, and what the chalk leaves. */
    private static void tracer(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        BlockPos crank = anchor.offset(0, 0, 9);
        Lesson lesson = Lessons.of("tracer");
        net.minecraft.world.level.block.state.BlockState plate = ModBlocks.ROLLER_PLATE.get().defaultBlockState();
        net.minecraft.world.level.block.state.BlockState wheel = ModBlocks.HOLE_WHEEL.get().defaultBlockState();
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
            drawn(level, anchor, ChalkDrawing.EMPTY);
            level.setBlockAndUpdate(crank, ModBlocks.TRACER_CRANK.get().defaultBlockState());
            level.setBlockAndUpdate(crank.east(), plate.setValue(com.mathmod.block.RollerPlateBlock.NOTCH, 16));
            level.setBlockAndUpdate(crank.north(), wheel.setValue(com.mathmod.block.HoleWheelBlock.HOLE, 3).setValue(com.mathmod.block.HoleWheelBlock.SIDE, Direction.EAST));
            level.setBlockAndUpdate(crank.north(2), plate.setValue(com.mathmod.block.RollerPlateBlock.NOTCH, 10).setValue(com.mathmod.block.RollerPlateBlock.TIED, true));
            level.setBlockAndUpdate(crank.west(3), plate.setValue(com.mathmod.block.RollerPlateBlock.CUT, true));
            level.setBlockAndUpdate(crank.west(4), ModBlocks.TRACER_CRANK.get().defaultBlockState().setValue(com.mathmod.block.TracerCrankBlock.BOTH, false));
        });
        stand(minecraft, crank.getCenter().add(-1.0D, 0.5D, 1.6D), 180.0F, 50.0F);
        shot("tracer-pieces");
        stand(minecraft, crank.getCenter().add(0.0D, 0.0D, 1.0D), 180.0F, 34.0F);
        shot("tracer-look");
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            player.serverLevel().setBlockAndUpdate(crank.north(2), plate.setValue(com.mathmod.block.RollerPlateBlock.NOTCH, 10));
            com.mathmod.ritual.Tracer.describe(player, crank).forEach(player::sendSystemMessage);
        });
        shot("tracer-words");
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> com.mathmod.ritual.Tracer.turn(player, crank, false));
        above(minecraft, anchor);
        shot("tracer-drawn");
        actingWords(minecraft, anchor, "tracer");
        server(minecraft, player -> {
            ItemStack pocket = new ItemStack(ModItems.POCKET_TRACER.get());
            pocket.set(ModDataComponents.TRACER_MACHINE.get(), "ahead e=w6e,p3 s=w6s,p2 u=p1");
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY);
            player.getInventory().clearContent();
            player.getInventory().setItem(1, new ItemStack(ModItems.TRACER_CRANK.get()));
            player.getInventory().setItem(2, new ItemStack(ModItems.HOLE_WHEEL.get()));
            player.getInventory().setItem(3, new ItemStack(ModItems.ROLLER_PLATE.get()));
            player.setItemInHand(InteractionHand.MAIN_HAND, pocket);
        });
        aim(minecraft, anchor, new Spot(3.0D, 5.0D), new Spot(1.0D, 3.0D), null);
        shot("tracer-pocket");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            for (int slot : new int[]{0, 1, 2, 3}) {
                run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
                run(6, () -> {
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                    moveCursor(minecraft, screen.getGuiLeft() + 17 + 18 * slot, screen.getGuiTop() + 151);
                });
                shot("tracer-tooltip-" + size[0] + "-" + slot);
                close(minecraft);
            }
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, lesson.steps().get(step).tool() == Step.Tool.CHALK ? 0.7D : 1.0D, "tracer-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            BlockPos.betweenClosed(crank.west(4).north(2), crank.east()).forEach(pos -> player.serverLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY);
            player.getInventory().clearContent();
        });
    }

    /** A toothed wheel in a ring: where it may lie, how it rolls, and what the chalk leaves. */
    private static void wheels(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        Spot touch = new Spot(8.0D, 0.0D);
        Lesson lesson = Lessons.of("wheels");
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY.circle(Spot.CENTER, touch, true).drawing());
        });
        aim(minecraft, anchor, new Spot(7.0D, 2.5D), touch, new ItemStack(ModItems.TOOTHED_WHEEL.get()));
        useInstrument(minecraft, anchor, touch);
        aim(minecraft, anchor, new Spot(4.5D, 3.0D), new Spot(5.0D, 0.0D), null);
        shot("wheels-middle");
        useInstrument(minecraft, anchor, new Spot(5.0D, 0.0D));
        aim(minecraft, anchor, new Spot(6.0D, 3.2D), new Spot(7.0D, 0.0D), null);
        shot("wheels-hole");
        useInstrument(minecraft, anchor, new Spot(7.0D, 0.0D));
        shot("wheels-drawn");
        above(minecraft, anchor);
        shot("wheels-above");
        actingWords(minecraft, anchor, "wheels");
        server(minecraft, player -> drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY.circle(Spot.CENTER, touch, true).drawing()));
        aim(minecraft, anchor, new Spot(7.0D, 2.5D), touch, new ItemStack(ModItems.TOOTHED_WHEEL.get()));
        useInstrument(minecraft, anchor, touch);
        aim(minecraft, anchor, new Spot(4.5D, 3.0D), new Spot(4.0D, 0.0D), null);
        useInstrument(minecraft, anchor, new Spot(4.0D, 0.0D));
        aim(minecraft, anchor, new Spot(6.0D, 3.2D), new Spot(6.0D, 0.0D), null);
        useInstrument(minecraft, anchor, new Spot(6.0D, 0.0D));
        shot("wheels-known");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.TOOTHED_WHEEL.get()));
            drawn(player.serverLevel(), anchor, lesson.steps().getLast().after());
        });
        above(minecraft, anchor);
        shot("wheels-outside");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            run(6, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
            });
            shot("wheels-tooltip-" + size[0]);
            close(minecraft);
            server(minecraft, player -> RitualScenes.open(player, anchor));
            shot("wheels-screen-" + size[0]);
            close(minecraft);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, lesson.steps().get(step).tool() == Step.Tool.GEAR ? 0.6D : 1.0D, "wheels-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY);
            player.getInventory().clearContent();
        });
    }

    /** A parabola and a hyperbola that send what is thrown at them to a hopper in the floor. */
    private static void rebound(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        Spot middle = new Spot(0.0D, -2.0D);
        ChalkDrawing both = Lessons.of("mirrors").steps().getLast().after();
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.CHALK.get(), 32));
            drawn(player.serverLevel(), anchor, both);
        });
        above(minecraft, anchor);
        shot("rebound-floor");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(6, () -> SignPaletteScreen.open(anchor, middle, ""));
            shot("rebound-palette-" + size[0]);
            close(minecraft);
            server(minecraft, player -> RitualScenes.open(player, anchor));
            shot("rebound-screen-" + size[0]);
            close(minecraft);
            for (Lesson lesson : List.of(Lessons.of("rebound"), Lessons.of("mirrors"))) {
                run(4, () -> GuideScreen.open(lesson));
                for (int step = 0; step < lesson.steps().size(); step++) {
                    step(minecraft, step, 0.6D, lesson.id() + "-" + size[0] + "-" + (step + 1));
                }
                close(minecraft);
            }
        }
        resize(minecraft, SIZES[0]);
        above(minecraft, anchor);
        server(minecraft, player -> {
            player.serverLevel().setBlockAndUpdate(anchor.offset(0, -1, -4), Blocks.HOPPER.defaultBlockState());
            ItemEntity offering = new ItemEntity(player.serverLevel(), anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD), 0.0D, 0.0D, 0.0D);
            offering.setNeverPickUp();
            player.serverLevel().addFreshEntity(offering);
            for (double x : new double[]{-3.75D, -3.25D, -2.75D, 2.75D, 3.25D, 3.75D}) {
                ItemEntity thrown = new ItemEntity(player.serverLevel(), anchor.getX() + 0.5D + x, anchor.getY() + 1.0D, anchor.getZ() + 0.5D + x * x / 8.0D - 0.2D, new ItemStack(x < 0.0D ? Items.IRON_INGOT : Items.GOLD_INGOT), 0.0D, 0.1D, -0.3D);
                thrown.setNeverPickUp();
                player.serverLevel().addFreshEntity(thrown);
            }
        });
        run(14, () -> { });
        shot("rebound-thrown");
        server(minecraft, player -> {
            player.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(anchor).inflate(12.0D)).forEach(ItemEntity::discard);
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY);
            player.getInventory().clearContent();
            tiles(player.serverLevel());
        });
    }

    /** A parabola with a wall, and a hyperbola with a ruler beside the string. */
    private static void openCurves(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        Spot foot = new Spot(0.0D, -4.0D);
        Spot wall = new Spot(1.4D, -4.0D);
        Spot until = new Spot(4.0D, 0.0D);
        Spot other = new Spot(0.0D, 4.0D);
        Spot through = new Spot(0.0D, -2.0D);
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 32));
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY.line(new Spot(-5.0D, -4.0D), new Spot(5.0D, -4.0D), true).drawing());
        });
        aim(minecraft, anchor, new Spot(1.0D, 4.0D), Spot.CENTER, new ItemStack(ModItems.MARKING_STRING.get()));
        useInstrument(minecraft, anchor, Spot.CENTER);
        aim(minecraft, anchor, new Spot(3.0D, -1.0D), wall, null);
        shot("open-curves-wall");
        useInstrument(minecraft, anchor, wall);
        aim(minecraft, anchor, new Spot(5.0D, 3.0D), until, null);
        shot("open-curves-aim");
        useInstrument(minecraft, anchor, until);
        above(minecraft, anchor);
        shot("open-curves-parabola");
        server(minecraft, player -> {
            drawn(player.serverLevel(), anchor, ChalkDrawing.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.RULER.get()));
        });
        aim(minecraft, anchor, new Spot(3.0D, -2.0D), foot, null);
        useInstrument(minecraft, anchor, foot);
        aim(minecraft, anchor, new Spot(3.0D, 2.0D), other, null);
        useInstrument(minecraft, anchor, other);
        aim(minecraft, anchor, new Spot(3.5D, 1.0D), through, null);
        shot("open-curves-ruler");
        useInstrument(minecraft, anchor, through);
        above(minecraft, anchor);
        shot("open-curves-hyperbola");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.MARKING_STRING.get()));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            run(6, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
            });
            shot("open-curves-tooltip-" + size[0]);
            close(minecraft);
            for (Lesson lesson : List.of(Lessons.of("parabola"), Lessons.of("hyperbola"))) {
                run(4, () -> GuideScreen.open(lesson));
                for (int step = 0; step < lesson.steps().size(); step++) {
                    step(minecraft, step, 1.0D, lesson.id() + "-" + size[0] + "-" + (step + 1));
                }
                close(minecraft);
            }
        }
        resize(minecraft, SIZES[0]);
    }

    /** Pigs that go around a circle, and what a corner of a square says. */
    private static void chords(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        Lesson lesson = Lessons.of("path");
        ChalkDrawing done = lesson.steps().getLast().after();
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            drawn(player.serverLevel(), anchor, lesson.steps().get(3).after());
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, anchor, new Spot(6.5D, -1.5D), new Spot(5.0D, 0.0D), chalk);
            useInstrument(minecraft, anchor, new Spot(5.0D, 0.0D));
            STEPS.add(() -> minecraft.screen instanceof SignPaletteScreen && waited > 12);
            run(12, () -> hoverWidget(minecraft, Sign.REFINE.translationKey()));
            shot("chords-palette-" + size[0]);
            close(minecraft);
        }
        server(minecraft, player -> drawn(player.serverLevel(), anchor, done));
        for (int[] size : SIZES) {
            wardScene(minecraft, anchor, "chords", size);
        }
        resize(minecraft, SIZES[0]);
        actingWords(minecraft, anchor, "chords");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "path-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A push that is as strong as the place is hot, beside magma. */
    private static void places(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        Lesson lesson = Lessons.of("place");
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        Spot number = Spot.CENTER.at(3.0D, Math.PI * 4.0D / 3.0D);
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            drawn(player.serverLevel(), anchor, lesson.steps().getLast().after());
            player.serverLevel().setBlockAndUpdate(anchor.north(), Blocks.MAGMA_BLOCK.defaultBlockState());
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, anchor, new Spot(-4.5D, 0.5D), number, chalk);
            useInstrument(minecraft, anchor, number);
            STEPS.add(() -> minecraft.screen instanceof SignPaletteScreen && waited > 12);
            run(12, () -> hoverWidget(minecraft, Sign.ORDER.translationKey()));
            shot("places-palette-" + size[0]);
            close(minecraft);
            near(minecraft, anchor);
            // Two touches in a row would be one held button.
            run(20, () -> { });
            useItem(minecraft, anchor, chalk);
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
            slot(minecraft, Component.translatable(Sign.HEAT.translationKey()));
            shot("places-window-" + size[0]);
            close(minecraft);
            wardScene(minecraft, anchor, "places", size);
        }
        resize(minecraft, SIZES[0]);
        actingWords(minecraft, anchor, "places");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "place-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A push whose strength is the sum along a line, half of it over magma. */
    private static void sums(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        Lesson lesson = Lessons.of("sum");
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            for (int x = 2; x <= 4; x++) {
                player.serverLevel().setBlockAndUpdate(anchor.offset(x, -1, x - 6), Blocks.MAGMA_BLOCK.defaultBlockState());
            }
            drawn(player.serverLevel(), anchor, lesson.steps().getLast().after());
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            near(minecraft, anchor);
            run(20, () -> { });
            useItem(minecraft, anchor, chalk);
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
            slot(minecraft, Component.translatable("screen.mathmod.chalk_function.sum", Component.translatable(Sign.HEAT.translationKey())));
            shot("sums-window-" + size[0]);
            close(minecraft);
            wardScene(minecraft, anchor, "sums", size);
        }
        resize(minecraft, SIZES[0]);
        actingWords(minecraft, anchor, "sums");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "sum-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A push beside a line from magma to blue ice, then to ice, and with only the air on one end. */
    private static void order(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        Lesson lesson = Lessons.of("order");
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            drawn(player.serverLevel(), anchor, lesson.steps().getLast().after());
            player.serverLevel().setBlockAndUpdate(anchor.offset(0, 0, -9), ModBlocks.DREGS_HEAP.get().defaultBlockState());
            for (int[] pillar : Lessons.ORDER_PILLARS) {
                for (int y = 0; y < 4; y++) {
                    player.serverLevel().setBlockAndUpdate(anchor.offset(pillar[0], y, pillar[1]), Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        });
        above(minecraft, anchor);
        shot("order-world");
        actingWords(minecraft, anchor, "order");
        server(minecraft, player -> {
            // A block on chalk wipes it away.
            for (int[] pillar : Lessons.ORDER_PILLARS) {
                for (int y = 0; y < 4; y++) {
                    player.serverLevel().setBlockAndUpdate(anchor.offset(pillar[0], y, pillar[1]), Blocks.AIR.defaultBlockState());
                }
            }
            player.serverLevel().setBlockAndUpdate(anchor.offset(0, 0, -9), Blocks.AIR.defaultBlockState());
            drawn(player.serverLevel(), anchor, Lessons.of("climb").steps().getLast().after());
        });
        near(minecraft, anchor);
        run(20, () -> { });
        actingWords(minecraft, anchor, "climb");
        for (int[] size : SIZES) {
            wardScene(minecraft, anchor, "climb", size);
            near(minecraft, anchor);
            run(20, () -> { });
            useItem(minecraft, anchor, new ItemStack(ModItems.CHALK.get(), 64));
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
            slot(minecraft, Component.translatable("screen.mathmod.chalk_function.climb", Component.translatable(Sign.ORDER.translationKey())));
            shot("climb-window-" + size[0]);
            close(minecraft);
            for (String name : List.of("climb", "order", "order_square")) {
                resize(minecraft, size);
                run(4, () -> GuideScreen.open(Lessons.of(name)));
                for (int step = 0; step < Lessons.of(name).steps().size(); step++) {
                    step(minecraft, step, 1.0D, name + "-" + size[0] + "-" + (step + 1));
                }
                close(minecraft);
            }
        }
        resize(minecraft, SIZES[0]);
    }

    /** The cord, the lens, the case and the mould: before their epiphanies, and at work. */
    private static void instruments(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        List<Item> all = List.of(ModItems.CORD.get(), ModItems.FIELD_LENS.get(), ModItems.CHALK_CASE.get(), ModItems.POCKET_MOULD.get());
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            KnowledgeService.replace(player, PlayerKnowledge.empty());
            player.serverLevel().setBlockAndUpdate(anchor.north(8), Blocks.MAGMA_BLOCK.defaultBlockState());
            player.serverLevel().setBlockAndUpdate(anchor.east(8), Blocks.BLUE_ICE.defaultBlockState());
        });
        near(minecraft, anchor);
        useAir(minecraft, new ItemStack(ModItems.FIELD_LENS.get()));
        run(4, () -> minecraft.setScreen(new net.minecraft.client.gui.screens.ChatScreen("")));
        shot("instruments-unlearned");
        close(minecraft);
        for (boolean learned : new boolean[]{false, true}) {
            server(minecraft, player -> {
                player.getInventory().clearContent();
                for (int slot = 0; slot < all.size(); slot++) {
                    player.getInventory().setItem(slot, new ItemStack(all.get(slot)));
                }
                if (learned) {
                    for (String experience : List.of("node", "isolate", "exchange", "limit")) {
                        KnowledgeService.replace(player, KnowledgeService.get(player).grant(KnowledgeKind.EPIPHANY, NamespacedId.parse("mathmod:experience/" + experience)));
                    }
                    ItemStack box = player.getInventory().getItem(2);
                    box.set(ModDataComponents.CHALK_STORE.get(), new ChalkStore(Map.of("white", 512, "energy", 128, "space", 64, "white_waxed", 32)));
                }
            });
            run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            for (int slot = 0; slot < all.size(); slot++) {
                int column = slot;
                run(6, () -> {
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                    moveCursor(minecraft, screen.getGuiLeft() + 17 + column * 18, screen.getGuiTop() + 151);
                });
                shot("instruments-tooltip-" + (learned ? "learned-" : "") + slot);
            }
            close(minecraft);
        }
        for (BlockPos end : List.of(anchor.north(6), anchor.east(6))) {
            useOn(minecraft, end.below(), ModItems.CORD.get());
        }
        server(minecraft, player -> {
            drawn(player.serverLevel(), anchor, Lessons.of("fall").steps().getLast().after());
            player.serverLevel().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(player.serverLevel(), anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D,
                    new ItemStack(BuiltInRegistries.ITEM.get(MathMod.id("energy_witness")), 16)));
            player.getInventory().setItem(player.getInventory().selected, ItemStack.EMPTY);
            ItemStack box = new ItemStack(ModItems.CHALK_CASE.get());
            box.set(ModDataComponents.CHALK_STORE.get(), new ChalkStore(Map.of("white", 512, "energy", 128)));
            player.getInventory().setItem(player.getInventory().selected, box);
            HeldButton.release(player);
            box.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false)));
        });
        run(4, () -> minecraft.setScreen(new net.minecraft.client.gui.screens.ChatScreen("")));
        shot("instruments-words");
        close(minecraft);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FIELD_LENS.get()));
        });
        stand(minecraft, new Vec3(0.5D, 204.0D, -4.5D), 0.0F, 22.0F);
        run(45, () -> { });
        shot("instruments-lens");
        GreatProfile circle = new GreatProfile(true, 5);
        server(minecraft, player -> {
            ItemStack mould = new ItemStack(ModItems.POCKET_MOULD.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, mould);
            RuneAnchorBlockEntity from = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(anchor);
            from.setProfile(circle);
            HeldButton.release(player);
            mould.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false)));
            from.setProfile(null);
        });
        run(10, () -> { });
        stand(minecraft, new Vec3(0.5D, 206.0D, -8.5D), 0.0F, 12.0F);
        run(160, () -> minecraft.player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(minecraft.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(anchor.below()), Direction.UP, anchor.below(), false))));
        shot("instruments-mould");
        run(1, ShellRehearsal::stop);
    }

    private static void useOn(Minecraft minecraft, BlockPos pos, Item item) {
        server(minecraft, player -> {
            if (!player.getMainHandItem().is(item)) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            }
            HeldButton.release(player);
            player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos).add(0.0D, 0.5D, 0.0D), Direction.UP, pos, false)));
        });
    }

    /** A push that comes one time in four, then one of two figures: on the floor, on the ritual screen, in the window and the palette, in words, and the lesson. */
    private static void luck(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        Lesson lesson = Lessons.of("luck");
        ChalkDrawing one = lesson.steps().getLast().after();
        ChalkFunction up = ChalkFunction.of(one).orElseThrow();
        ChalkFunction two = up.choices(luckSlot(up, ChalkFunction.Ask.MORE)).stream().filter(choice -> choice.kind() == Phrase.Kind.KEEP).findFirst().orElseThrow().then();
        ChalkDrawing either = two.choices(luckSlot(two, ChalkFunction.Ask.CHOICE)).stream().filter(choice -> "5:3".equals(choice.matter())).findFirst().orElseThrow().then().drawing();
        for (Map.Entry<String, ChalkDrawing> drawn : List.of(Map.entry("luck", one), Map.entry("luck-either", either))) {
            String name = drawn.getKey();
            server(minecraft, player -> {
                tiles(player.serverLevel());
                player.getInventory().clearContent();
                drawn(player.serverLevel(), anchor, drawn.getValue());
            });
            resize(minecraft, SIZES[0]);
            above(minecraft, anchor);
            shot(name + "-world");
            for (int[] size : SIZES) {
                wardScene(minecraft, anchor, name, size);
                near(minecraft, anchor);
                run(20, () -> { });
                useItem(minecraft, anchor, new ItemStack(ModItems.CHALK.get(), 64));
                run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
                shot(name + "-window-" + size[0]);
                close(minecraft);
            }
            resize(minecraft, SIZES[0]);
            actingWords(minecraft, anchor, name);
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8)));
            run(10, () -> SignPaletteScreen.open(anchor, new Spot(7.0D, 0.0D), ""));
            shot("luck-palette-" + size[0]);
            close(minecraft);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "luck-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    private static ChalkFunction.Slot luckSlot(ChalkFunction function, ChalkFunction.Ask ask) {
        return function.slots().stream().filter(slot -> slot.ask() == ask).findFirst().orElseThrow();
    }

    private static void fall(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        Lesson lesson = Lessons.of("fall");
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            drawn(player.serverLevel(), anchor, lesson.steps().getLast().after());
            player.serverLevel().setBlockAndUpdate(anchor.north(8), Blocks.MAGMA_BLOCK.defaultBlockState());
            player.serverLevel().setBlockAndUpdate(anchor.east(8), Blocks.BLUE_ICE.defaultBlockState());
        });
        above(minecraft, anchor);
        shot("fall-world");
        for (int[] size : SIZES) {
            wardScene(minecraft, anchor, "fall", size);
            near(minecraft, anchor);
            run(20, () -> { });
            useItem(minecraft, anchor, new ItemStack(ModItems.CHALK.get(), 64));
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
            shot("fall-window-" + size[0]);
            if (size == SIZES[0]) {
                pressWidget(minecraft, "experience.mathmod.value.color.white");
                shot("fall-window-color");
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        actingWords(minecraft, anchor, "fall");
        server(minecraft, player -> player.serverLevel().setBlockAndUpdate(anchor.east(8), Blocks.AIR.defaultBlockState()));
        actingWords(minecraft, anchor, "fall-little");
        server(minecraft, player -> {
            player.setData(ModAttachments.NOTEBOOK, new Notebook(List.of(), Map.of("mathmod:fall", new Experience.Note("fall_heat", "6/4", "6/1", "strength", "4", "6"))));
            KnowledgeService.replace(player, KnowledgeService.get(player).grant(KnowledgeKind.EPIPHANY, NamespacedId.parse("mathmod:experience/fall")));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            useAir(minecraft, new ItemStack(ModItems.FIELD_LEDGER.get()));
            pressWidget(minecraft, "screen.mathmod.field_ledger.tab.epiphanies");
            shot("fall-ledger-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "fall-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** The window of the chalk for somebody who did nothing yet, after a first push, and after a bigger circle. */
    private static void learning(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos fresh = STAGE.offset(0, 0, 10);
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            ChalkPieces.forget(player);
            drawn(player.serverLevel(), fresh, ChalkDrawing.EMPTY);
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            near(minecraft, fresh);
            useItem(minecraft, fresh, chalk);
            run(6, () -> expect(minecraft.screen instanceof GuideScreen, "white chalk opens the lesson"));
            shot("learning-lesson-" + size[0]);
            pressWidget(minecraft, "screen.mathmod.chalk_function.signs");
            run(4, () -> expect(minecraft.screen instanceof SignPaletteScreen, "the palette is within reach"));
            shot("learning-palette-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            drawn(player.serverLevel(), fresh, Lessons.of("jump").steps().getLast().after());
            ChalkFunction.of(Lessons.of("jump").steps().getLast().after()).ifPresent(function -> ChalkPieces.learn(player, function));
        });
        run(6, () -> { });
        shot("learning-opened");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            useItem(minecraft, fresh, chalk);
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "the window is open"));
            slot(minecraft, Component.translatable(Sign.UP.translationKey()));
            shot("learning-window-" + size[0]);
            run(5, () -> hover(minecraft, last(minecraft, Component.translatable(Sign.AHEAD.translationKey()).getString())));
            shot("learning-tooltip-" + size[0]);
            option(minecraft, Component.translatable(Sign.AHEAD.translationKey()));
            run(2, () -> expect(((ChalkFunctionScreen) minecraft.screen).function().phrases().getFirst().where() == Sign.UP, "what was not used cannot be chosen"));
            slot(minecraft, Component.translatable("screen.mathmod.chalk_function.verb.push"));
            shot("learning-verbs-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            ChalkFunction.of(Lessons.of("sweep").steps().getLast().after()).ifPresent(function -> ChalkPieces.learn(player, function));
            drawn(player.serverLevel(), fresh, ChalkDrawing.EMPTY);
        });
        useItem(minecraft, fresh, chalk);
        run(4, () -> { });
        shot("learning-more");
        close(minecraft);
        server(minecraft, ChalkPieces::learnAll);
    }

    /** A push in waxed chalk beside the same fall, on land and then on the floor of a pool, with lines by hand. */
    private static void waxed(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        ChalkDrawing plain = Lessons.of("fall").steps().getLast().after();
        ChalkDrawing waxed = new ChalkDrawing(plain.strokes().stream().<Stroke>map(stroke -> switch (stroke) {
            case Stroke.Line line -> new Stroke.Line(line.from(), line.to(), line.guide(), line.color(), true);
            case Stroke.Circle circle -> new Stroke.Circle(circle.center(), circle.radius(), circle.guide(), circle.color(), true);
            case Stroke.Bend bend -> new Stroke.Bend(bend.curve(), bend.guide(), bend.color(), true);
        }).toList(), plain.marks());
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.getInventory().clearContent();
            drawn(player.serverLevel(), anchor, plain);
            player.serverLevel().setBlockAndUpdate(anchor.north(8), Blocks.MAGMA_BLOCK.defaultBlockState());
            player.serverLevel().setBlockAndUpdate(anchor.east(8), Blocks.BLUE_ICE.defaultBlockState());
        });
        above(minecraft, anchor);
        shot("waxed-plain");
        server(minecraft, player -> drawn(player.serverLevel(), anchor, waxed));
        above(minecraft, anchor);
        shot("waxed-land");
        actingWords(minecraft, anchor, "waxed");
        List<BlockPos> pool = new ArrayList<>();
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            for (int x = -9; x <= 9; x++) {
                for (int z = -9; z <= 9; z++) {
                    for (int y = 0; y < 2; y++) {
                        BlockPos pos = anchor.offset(x, y, z);
                        if (level.getBlockState(pos).isAir()) {
                            boolean rim = Math.max(Math.abs(x), Math.abs(z)) == 9;
                            level.setBlock(pos, (rim ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                            pool.add(pos);
                        }
                    }
                }
            }
            ItemStack chalk = new ItemStack(ModItems.WAXED_CHALK.get(ChalkColor.WHITE).get(), 64);
            player.setItemInHand(InteractionHand.MAIN_HAND, chalk);
            for (int x = -7; x <= -2; x++) {
                BlockPos floor = anchor.offset(x, -1, 7);
                player.moveTo(floor.getX() + 0.5D, floor.getY() + 1.0D, floor.getZ() - 0.5D);
                player.gameMode.useItemOn(player, level, chalk, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0.0D, 0.5D, 0.0D), Direction.UP, floor, false));
            }
        });
        above(minecraft, anchor);
        shot("waxed-pool-above");
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, anchor.getY(), anchor.getZ() - 5.5D), 0.0F, 25.0F);
        shot("waxed-pool-inside");
        server(minecraft, player -> pool.forEach(pos -> player.serverLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)));
        server(minecraft, player -> {
            player.getInventory().clearContent();
            int slot = 0;
            for (var chalk : ModItems.WAXED_CHALK.values()) {
                player.getInventory().setItem(slot++, new ItemStack(chalk.get(), 8));
            }
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            for (int slot = 0; slot < 2; slot++) {
                int hovered = slot;
                run(6, () -> {
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                    moveCursor(minecraft, screen.getGuiLeft() + 17 + 18 * hovered, screen.getGuiTop() + 151);
                });
                shot("waxed-tooltip-" + slot + "-" + size[0]);
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** As a hand does it, one click for each block. */
    private static void chalks(ServerPlayer player, ItemStack chalk, Direction side, BlockPos... blocks) {
        for (BlockPos block : blocks) {
            player.setItemInHand(InteractionHand.MAIN_HAND, chalk.copy());
            Vec3 point = Vec3.atCenterOf(block).relative(side, 0.5D);
            Vec3 feet = point.relative(side, side.getAxis().isVertical() ? 0.0D : 2.0D);
            player.moveTo(feet.x, block.getY() - (side == Direction.DOWN ? 3.0D : 0.0D) + (side == Direction.UP ? 1.0D : 0.0D), feet.z);
            player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, side, block, false));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static ItemStack mineral(Item block) {
        return MineralChalkRecipe.made(ChalkPowder.of(new ItemStack(block)).orElseThrow(), ItemStack.EMPTY, 1);
    }

    /** A belt with a switch, up a wall in amethyst, a row of bars in the floor, and lines each way on a wall and under a ceiling. */
    private static ItemStack bars(Item block) {
        return MineralBarRecipe.made(ChalkPowder.of(new ItemStack(block)).orElseThrow(), 8);
    }

    private static void paths(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        BlockPos anchor = STAGE.offset(-16, 0, 10);
        List<BlockPos> built = new ArrayList<>();
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            for (int y = 0; y < 4; y++) {
                for (int z = 8; z <= 12; z++) {
                    for (int x = 0; x <= 3; x++) {
                        built.add(STAGE.offset(x, y, z));
                    }
                }
                for (int x = 7; x <= 19; x++) {
                    built.add(STAGE.offset(x, y, 14));
                }
            }
            for (int x = 7; x <= 19; x++) {
                for (int z = 9; z <= 13; z++) {
                    built.add(STAGE.offset(x, 4, z));
                }
            }
            built.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState()));
            BlockPos node = anchor.offset(6, -1, 0);
            level.setBlockAndUpdate(node, ModBlocks.CHALK_NODE.get().defaultBlockState());
            ItemStack white = new ItemStack(ModItems.CHALK.get(), 4);
            for (int x = 3; x <= 6; x++) {
                chalks(player, white, Direction.UP, anchor.offset(x, -1, 0));
            }
            for (int z = 1; z <= 6; z++) {
                chalks(player, white, Direction.UP, node.north(z));
            }
            // The second way goes down into the floor.
            for (int z = 7; z <= 9; z++) {
                BlockPos bar = node.offset(z - 7, 0, -6);
                level.setBlockAndUpdate(bar, (z == 8 ? ModBlocks.CHALK_BAR : ModBlocks.MINERAL_BAR).get().defaultBlockState());
                if (level.getBlockEntity(bar) instanceof ChalkPowderBlockEntity mineral) {
                    mineral.applyComponentsFromItemStack(bars(z == 7 ? Items.AMETHYST_BLOCK : Items.GOLD_BLOCK));
                }
            }
            ItemStack amethyst = mineral(Items.AMETHYST_BLOCK);
            for (int x = 7; x <= 15; x++) {
                chalks(player, amethyst, Direction.UP, anchor.offset(x, -1, 0));
            }
            for (int y = 1; y < 4; y++) {
                chalks(player, amethyst, Direction.WEST, STAGE.offset(0, y, 10));
            }
            for (int x = 0; x <= 3; x++) {
                chalks(player, amethyst, Direction.UP, STAGE.offset(x, 3, 10));
            }
            // A square on its corner, with a line up through it.
            ItemStack[] kinds = {mineral(Items.GOLD_BLOCK), mineral(Items.COPPER_BLOCK), mineral(Items.EMERALD_BLOCK), mineral(Items.DIAMOND_BLOCK), white};
            int[][] square = {{0, 1}, {1, 2}, {2, 1}, {1, 0}};
            for (int kind = 0; kind < 4; kind++) {
                for (int[] at : square) {
                    chalks(player, kinds[kind], Direction.NORTH, STAGE.offset(7 + 3 * kind + at[0], at[1], 14));
                    chalks(player, kinds[kind], Direction.DOWN, STAGE.offset(7 + 3 * kind + at[0], 4, 10 + at[1]));
                }
            }
            for (int x = 7; x <= 18; x++) {
                chalks(player, white, Direction.NORTH, STAGE.offset(x, 3, 14));
            }
            ChalkDrawing push = signed(polygon(ring(3.0D), 3, 2.0D, 0.0D), 2.0D, 0.0D, new Mark(Spot.CENTER, Sign.CREATURES, 0), new Mark(Spot.CENTER, Sign.CHORD, 0), new Mark(Spot.CENTER, Sign.IMPULSE, 8));
            for (Mark mark : List.of(new Mark(new Spot(4.0D, 0.0D), Sign.HERE, 0), new Mark(new Spot(5.0D, 0.0D), Sign.REFINE, 0), new Mark(new Spot(6.0D, -2.0D), Sign.FOES, 0))) {
                BlockPos at = anchor.offset((int) mark.spot().x(), 0, (int) mark.spot().z());
                level.setBlockAndUpdate(at, level.getBlockState(at).setValue(ChalkGlyphBlock.CORNER, true));
                push = new ChalkDrawing(push.strokes(), java.util.stream.Stream.concat(push.marks().stream(), java.util.stream.Stream.of(mark)).toList());
            }
            drawn(level, anchor, push);
            player.getInventory().clearContent();
        });
        stand(minecraft, new Vec3(anchor.getX() + 5.5D, 207.0D, anchor.getZ() - 8.5D), 0.0F, 45.0F);
        shot("paths-floor");
        stand(minecraft, new Vec3(anchor.getX() + 7.5D, 203.0D, anchor.getZ() - 5.5D), -50.0F, 15.0F);
        shot("paths-climb");
        stand(minecraft, new Vec3(STAGE.getX() - 3.5D, 200.0D, STAGE.getZ() + 7.5D), -50.0F, 15.0F);
        shot("paths-foot");
        stand(minecraft, new Vec3(STAGE.getX() + 13.0D, 200.0D, STAGE.getZ() + 7.5D), 0.0F, 0.0F);
        shot("paths-wall");
        stand(minecraft, new Vec3(STAGE.getX() + 13.0D, 200.0D, STAGE.getZ() + 7.5D), 0.0F, -35.0F);
        shot("paths-ceiling");
        actingWords(minecraft, anchor, "paths");
        server(minecraft, player -> {
            player.getInventory().setItem(9, mineral(Items.AMETHYST_BLOCK));
            player.getInventory().setItem(10, mineral(Items.DIAMOND_BLOCK));
            player.getInventory().setItem(18, bars(Items.GOLD_BLOCK));
            player.getInventory().setItem(11, mineral(Items.GOLD_BLOCK));
            player.getInventory().setItem(12, mineral(Items.COPPER_BLOCK));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            run(6, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 93);
            });
            shot("paths-tooltip-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            built.forEach(pos -> player.serverLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            BlockPos.betweenClosed(STAGE.offset(-1, 0, 7), STAGE.offset(20, 5, 15)).forEach(pos -> player.serverLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        });
    }

    /** Ciphers that act on each one: monsters that go away, and whoever signed a Roll and is hurt. */
    private static void acting(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos center = STAGE.offset(0, 0, 10);
        BlockPos foes = STAGE.offset(-12, 0, 10);
        BlockPos people = STAGE.offset(12, 0, 9);
        BlockPos roll = STAGE.offset(12, 0, 15);
        BlockPos corner = STAGE.offset(-14, 0, 17);
        Spot middle = new Spot(-2.0D, -3.0D);
        Lesson lesson = Lessons.of("act");
        ChalkDrawing taught = lesson.steps().getLast().after();
        Cipher heals = CipherText.any(taught.markAt(middle, Spot.SAME).orElseThrow().matter()).orElseThrow();
        Cipher away = new Cipher("away", "Afastar", "", CipherPixels.parse(Lessons.FORK).result(), List.of(), new ChalkFunction(List.of(new Phrase(Phrase.Kind.PUSH, Spot.CENTER,
                List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0), new Phrase.Answer.Symbol(Sign.AWAY, 0), new Phrase.Answer.Symbol(Sign.IMPULSE, 4)), null)), List.of(), 0.0D, 0.0D, Optional.empty()));
        ChalkDrawing pushes = ChalkDrawing.EMPTY.line(Spot.CENTER, new Spot(0.0D, -7.0D), false).drawing().circle(middle, new Spot(0.0D, -3.0D), false).drawing()
                .mark(new Mark(new Spot(0.0D, -7.0D), Sign.FOES, 0)).drawing().mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing();
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        List<Zombie> zombies = new ArrayList<>();
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.getServer().setDifficulty(Difficulty.EASY, true);
            tiles(level);
            player.getInventory().clearContent();
            player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(heals).with(away));
            correspondence(level, center);
            drawn(level, center, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
            drawn(level, foes, pushes);
            // As the lesson has it just before the symbol, with the guides that find the middle.
            drawn(level, people, lesson.steps().get(8).after());
            drawn(level, roll, Lessons.of("people").steps().get(1).after());
            drawn(level, corner, polygon(ChalkDrawing.EMPTY, 3, 2.0D, 0.0D));
            ((RuneAnchorBlockEntity) level.getBlockEntity(roll)).setRoll(new Roll(List.of(new Roll.Signature(player.getUUID(), player.getScoreboardName()))));
            witnesses(level, center, Items.QUARTZ);
            ((RuneAnchorBlockEntity) level.getBlockEntity(center)).execute(level);
            for (int i = 0; i < 10; i++) {
                Zombie zombie = EntityType.ZOMBIE.create(level);
                double turn = Math.PI * 2.0D * i / 10.0D;
                zombie.setNoAi(true);
                zombie.setBaby(false);
                zombie.setSilent(true);
                zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                zombie.moveTo(foes.getX() + 0.5D + 2.6D * Math.cos(turn), foes.getY(), foes.getZ() + 0.5D + 2.6D * Math.sin(turn), (float) Math.toDegrees(turn) + 90.0F, 0.0F);
                level.addFreshEntity(zombie);
                zombies.add(zombie);
            }
        });
        int[][] sizes = {{1024, 800, 2}, {640, 480, 2}, {1280, 960, 4}, {854, 480, 2}};
        for (int[] size : sizes) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            aim(minecraft, corner, new Spot(-3.0D, 0.0D), corner(3, 2.0D, 0.0D, 1), chalk);
            useInstrument(minecraft, corner, corner(3, 2.0D, 0.0D, 1));
            STEPS.add(() -> minecraft.screen instanceof SignPaletteScreen && waited > 12);
            shot("acting-away" + name);
            close(minecraft);
            aim(minecraft, people, new Spot(-4.5D, -3.0D), middle, chalk);
            useInstrument(minecraft, people, middle);
            STEPS.add(() -> minecraft.screen instanceof SignPaletteScreen && waited > 12);
            pressWidget(minecraft, "screen.mathmod.sign_palette.ciphers");
            shot("acting-palette" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            drawn(player.serverLevel(), foes, pushes.mark(new Mark(middle, Sign.CIPHER, 0, CipherText.open(away))).drawing());
            drawn(player.serverLevel(), people, taught);
            player.getFoodData().setFoodLevel(10);
            player.setHealth(7.0F);
        });
        for (int[] size : SIZES) {
            wardScene(minecraft, foes, "acting-foes", size);
            wardScene(minecraft, people, "acting-people", size);
        }
        resize(minecraft, SIZES[0]);
        actingWords(minecraft, foes, "acting-foes");
        actingWords(minecraft, people, "acting-people");
        stand(minecraft, new Vec3(people.getX() - 1.5D, people.getY(), people.getZ() + 2.5D), -135.0F, 40.0F);
        useAnchor(minecraft, people);
        shot("acting-people-unpaid");
        server(minecraft, player -> {
            shardsBeside(player.serverLevel(), people);
            shardsBeside(player.serverLevel(), foes);
        });
        useAnchor(minecraft, people);
        shot("acting-people-healed");
        server(minecraft, player -> player.setGameMode(GameType.CREATIVE));
        stand(minecraft, new Vec3(foes.getX() + 0.5D, 206.0D, foes.getZ() - 9.5D), 0.0F, 35.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        shot("acting-foes-before");
        server(minecraft, 1, player -> {
            zombies.forEach(zombie -> zombie.setNoAi(false));
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(foes)).trigger(player.serverLevel(), null);
        });
        run(3, () -> { });
        shot("acting-foes-away");
        server(minecraft, player -> {
            zombies.forEach(Zombie::discard);
            player.serverLevel().getServer().setDifficulty(Difficulty.PEACEFUL, true);
            player.setGameMode(GameType.SURVIVAL);
            player.setHealth(20.0F);
            player.getFoodData().setFoodLevel(20);
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + (size == SIZES[0] ? "-" : "-small-") + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** What a file tells about creatures: read on the line of a list, and written by a square. One of the files is of a pack. */
    private static void properties(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos center = STAGE.offset(0, 0, 10);
        BlockPos young = STAGE.offset(-12, 0, 10);
        BlockPos empty = STAGE.offset(-20, 0, 10);
        BlockPos foes = STAGE.offset(12, 0, 10);
        Lesson lesson = Lessons.of("property");
        Spot east = corner(4, 3.0D, 0.0D, 1);
        Spot line = new Spot(0.0D, -5.0D);
        ChalkDrawing list = ChalkDrawing.EMPTY.line(Spot.CENTER, new Spot(0.0D, -7.0D), false).drawing().circle(new Spot(-2.0D, -3.0D), new Spot(0.0D, -3.0D), false).drawing()
                .mark(new Mark(new Spot(0.0D, -7.0D), Sign.FOES, 0)).drawing().mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing()
                .mark(new Mark(new Spot(-2.0D, -3.0D), Sign.GREATEST, 0)).drawing().mark(new Mark(new Spot(-2.0D, -1.0D), Sign.COIL, 0)).drawing()
                .mark(new Mark(new Spot(-4.0D, -3.0D), Sign.GAP, 0)).drawing();
        Cipher breath = new Cipher("breath", "Folego", "", CipherPixels.parse(Lessons.FORK).result(), List.of(), new ChalkFunction(List.of(new Phrase(Phrase.Kind.KEEP, Spot.CENTER,
                List.of(new Phrase.Answer.Symbol(Sign.SELF, 0), new Phrase.Answer.Symbol(Sign.PROPERTY, 0, "mathmod:breath"), new Phrase.Answer.Usual(), new Phrase.Answer.Usual()), null)), List.of(), 0.0D, 0.0D, Optional.empty()));
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        List<LivingEntity> creatures = new ArrayList<>();
        Collection<Property> shipped = PropertyTable.all();
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.getServer().setDifficulty(Difficulty.EASY, true);
            tiles(level);
            List<Property> more = new ArrayList<>(shipped);
            more.add(Property.parse("pack:feather", JsonParser.parseString("{'schema_version': 1, 'way': 'effect', 'effect': 'minecraft:slow_falling', 'name': 'Pluma', 'icon': 'minecraft:feather', 'most': 60, 'price': {'quantity': 'space', 'per_point': 10}}")));
            more.add(Property.parse("pack:speed", JsonParser.parseString("{'schema_version': 1, 'way': 'attribute', 'attribute': 'minecraft:generic.movement_speed', 'name': 'Ligeireza', 'icon': 'minecraft:rabbit_foot', 'most': 0.5}")));
            PropertyTable.publish(more);
            player.getInventory().clearContent();
            player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(breath));
            correspondence(level, center);
            drawn(level, center, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
            drawn(level, empty, polygon(ChalkDrawing.EMPTY, 4, 3.0D, 0.0D).mark(new Mark(corner(4, 3.0D, 0.0D, 0), Sign.CREATURES, 0)).drawing());
            drawn(level, young, lesson.steps().getLast().after());
            drawn(level, foes, list);
            witnesses(level, center, Items.QUARTZ);
            ((RuneAnchorBlockEntity) level.getBlockEntity(center)).execute(level);
            for (int i = 0; i < 3; i++) {
                Husk husk = EntityType.HUSK.create(level);
                husk.setNoAi(true);
                husk.setBaby(false);
                husk.setSilent(true);
                husk.moveTo(foes.getX() + 2.5D + i, foes.getY(), foes.getZ() + 2.5D, 180.0F, 0.0F);
                level.addFreshEntity(husk);
                creatures.add(husk);
                Pig pig = EntityType.PIG.create(level);
                pig.setNoAi(true);
                pig.setAge(i == 2 ? 0 : -6000);
                pig.moveTo(young.getX() - 0.5D + i, young.getY(), young.getZ() + 1.5D, 180.0F, 0.0F);
                level.addFreshEntity(pig);
                creatures.add(pig);
            }
        });
        int[][] sizes = {{1024, 800, 2}, {640, 480, 2}, {1280, 960, 4}, {854, 480, 2}};
        for (int[] size : sizes) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            aim(minecraft, empty, new Spot(4.5D, 0.0D), east, chalk);
            useInstrument(minecraft, empty, east);
            STEPS.add(() -> minecraft.screen instanceof SignPaletteScreen && waited > 12);
            shot("properties-palette" + name);
            pressWidget(minecraft, "screen.mathmod.sign_palette.properties");
            shot("properties-given" + name);
            close(minecraft);
            aim(minecraft, foes, new Spot(1.5D, -5.0D), line, chalk);
            useInstrument(minecraft, foes, line);
            STEPS.add(() -> minecraft.screen instanceof SignPaletteScreen && waited > 12);
            shot("properties-line" + name);
            pressWidget(minecraft, "screen.mathmod.sign_palette.properties");
            shot("properties-read" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> drawn(player.serverLevel(), foes, list.mark(new Mark(line, Sign.PROPERTY, 0, "mathmod:fire")).drawing()));
        for (int[] size : SIZES) {
            wardScene(minecraft, young, "properties-young", size);
            wardScene(minecraft, foes, "properties-foes", size);
        }
        resize(minecraft, SIZES[0]);
        actingWords(minecraft, young, "properties-young");
        actingWords(minecraft, foes, "properties-foes");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            near(minecraft, young);
            useItem(minecraft, young, chalk);
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
            shot("properties-window-" + size[0]);
            slot(minecraft, PropertyWords.name(PropertyTable.find("mathmod:growth").orElseThrow()));
            shot("properties-choices-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        stand(minecraft, new Vec3(young.getX() + 0.5D, 203.5D, young.getZ() - 4.5D), 0.0F, 38.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        shot("properties-young-before");
        useAnchor(minecraft, young);
        shot("properties-young-unpaid");
        server(minecraft, player -> shardsBeside(player.serverLevel(), young));
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        useAnchor(minecraft, young);
        shot("properties-young-after");
        useAnchor(minecraft, young);
        shot("properties-young-nobody");
        server(minecraft, player -> creatures.stream().filter(Husk.class::isInstance).findFirst().orElseThrow().setRemainingFireTicks(2000));
        stand(minecraft, new Vec3(foes.getX() + 0.5D, 205.0D, foes.getZ() - 10.5D), 0.0F, 35.0F);
        run(40, () -> { });
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        shot("properties-foes-burn");
        // Beside the table that the desk needs.
        stand(minecraft, new Vec3(0.5D, 200.0D, 0.5D), 0.0F, 20.0F);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            openDesk(minecraft);
            pressWidget(minecraft, "screen.mathmod.ciphers.title");
            slot(minecraft, Component.literal("Folego"));
            pressWidget(minecraft, "screen.mathmod.ciphers.carry");
            run(20, () -> expect(minecraft.screen instanceof ProofDeskScreen && ProgramStorage.get(minecraft.player.getMainHandItem()).isPresent(), "the talisman has it"));
            shot("properties-inscribed-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            creatures.forEach(LivingEntity::discard);
            PropertyTable.publish(shipped);
            player.serverLevel().getServer().setDifficulty(Difficulty.PEACEFUL, true);
            player.getInventory().clearContent();
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + (size == SIZES[0] ? "-" : "-small-") + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** What a sneaking hand without chalk reads: who would get it, who is left out and the price. */
    private static void actingWords(Minecraft minecraft, BlockPos anchor, String name) {
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(true);
            player.serverLevel().getBlockState(anchor).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.NORTH, anchor, false));
            player.setShiftKeyDown(false);
        });
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        for (int i = 0; i < 20; i++) {
            run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
        }
        shot(name + "-told");
        run(12, () -> ((RitualSceneScreen) minecraft.screen).showEffect(0.6D));
        shot(name + "-effect");
        close(minecraft);
    }

    private static void useAnchor(Minecraft minecraft, BlockPos anchor) {
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.serverLevel().getBlockState(anchor).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.NORTH, anchor, false));
        });
        run(4, () -> { });
    }

    private static void shardsBeside(ServerLevel level, BlockPos anchor) {
        ItemEntity shards = new ItemEntity(level, anchor.getX() + 1.5D, anchor.getY(), anchor.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64), 0.0D, 0.0D, 0.0D);
        shards.setNeverPickUp();
        level.addFreshEntity(shards);
    }

    /** A Cipher from one player to another: the window of a blank sheet, the sheet, what a villager sells, what a reader is told, and the lesson. */
    private static void passed(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        Lesson lesson = Lessons.of("pass");
        ChalkFunction lift = ChalkFunction.of(Lessons.of("cipher").steps().get(2).after()).orElseThrow();
        Cipher lifts = new Cipher("lifts", "Erguer", "Hipátia", CipherPixels.parse(Lessons.ARROW).result(), List.of(), lift);
        int[][] sizes = {{1024, 800, 2}, {640, 480, 2}, {1280, 960, 4}, {854, 480, 2}};
        for (int[] size : sizes) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            server(minecraft, player -> {
                player.getInventory().clearContent();
                player.setData(ModAttachments.CIPHERS, CipherBook.NONE);
            });
            sheetWindow(minecraft);
            shot("passed-none" + name);
            close(minecraft);
            server(minecraft, player -> player.setData(ModAttachments.CIPHERS, CipherBook.NONE.with(lifts).with(told("mathmod:tide", player))));
            sheetWindow(minecraft);
            slot(minecraft, Component.literal("Erguer"));
            shot("passed-window" + name);
            pressWidget(minecraft, "screen.mathmod.ciphers.sheet.phrase");
            shot("passed-phrase" + name);
            pressWidget(minecraft, "screen.mathmod.ciphers.sheet.cipher");
            slot(minecraft, Component.literal("Erguer"));
            pressWidget(minecraft, "screen.mathmod.ciphers.sheet.write");
            run(20, () -> expect(minecraft.screen == null, "the window closes when the sheet is written"));
            shot("passed-written" + name);
            server(minecraft, player -> {
                expect(player.getInventory().items.stream().filter(stack -> CipherSheets.on(stack).isPresent()).count() == 1, "one sheet has it");
                player.getInventory().clearContent();
                player.getInventory().setItem(0, new ItemStack(ModItems.RITUAL_SHEET.get()));
                player.getInventory().setItem(1, CipherSheets.sheet(lifts, false).orElseThrow());
                player.getInventory().setItem(2, CipherSheets.sheet(WorldCiphers.byId("mathmod:vigor").orElseThrow().cipher(), true).orElseThrow());
            });
            run(6, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            for (int slot = 0; slot < 3; slot++) {
                int column = slot;
                run(8, () -> {
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                    moveCursor(minecraft, screen.getGuiLeft() + 16 + column * 18, screen.getGuiTop() + 150);
                });
                shot("passed-tooltip-" + List.of("blank", "player", "world").get(slot) + name);
            }
            close(minecraft);
            server(minecraft, player -> {
                player.getInventory().clearContent();
                player.getInventory().add(new ItemStack(Items.EMERALD, 64));
                ServerLevel level = player.serverLevel();
                Villager merchant = mathemagician(level, 2);
                MathemagicianOfferReconciler.reconcile(merchant);
                stage(level, merchant, 0.5D, 180.0F);
                merchant.setTradingPlayer(player);
                merchant.openTradingScreen(player, merchant.getDisplayName(), 2);
            });
            STEPS.add(() -> minecraft.screen instanceof MerchantScreen && waited > 12);
            shot("passed-trades" + name);
            close(minecraft);
            server(minecraft, player -> {
                player.serverLevel().getEntitiesOfClass(Villager.class, new AABB(STAGE).inflate(12.0D)).forEach(Villager::discard);
                player.setData(ModAttachments.CIPHERS, CipherBook.NONE);
                player.getInventory().clearContent();
                player.setItemInHand(InteractionHand.MAIN_HAND, CipherSheets.sheet(lifts, false).orElseThrow().copyWithCount(2));
                player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            });
            shot("passed-learned" + name);
            server(minecraft, player -> player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND));
            shot("passed-known" + name);
        }
        resize(minecraft, SIZES[0]);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + (size == SIZES[0] ? "-" : "-small-") + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A magic on a sheet: the blank one, the choir that is folded, its sheet beside others, what a villager sells, the push far away, and the lesson. */
    private static void folded(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        Lesson lesson = Lessons.of("fold");
        ItemStack[] sheets = new ItemStack[4];
        server(minecraft, player -> {
            tiles(player.serverLevel());
            noteBlocks(player.serverLevel(), anchor, 0, 7, 4, 11);
            drawn(player.serverLevel(), anchor, waveCircle(Sign.SELF));
            offering(player.serverLevel(), anchor, 64);
        });
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 207.0D, anchor.getZ() - 9.5D), 0.0F, 36.0F);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get(), 3));
            useSheet(player, anchor);
        });
        shot("folded-out-of-tune");
        server(minecraft, player -> {
            noteBlocks(player.serverLevel(), anchor, 0, 7, 4, 12);
            minecraft.execute(() -> minecraft.gui.getChat().clearMessages(false));
            useSheet(player, anchor);
            sheets[0] = player.getInventory().items.stream().filter(FoldedMagic::isOn).findFirst().orElseThrow().copy();
        });
        shot("folded-choir");
        server(minecraft, player -> {
            sheets[1] = FoldedMagic.sheet(WorldCiphers.byId("mathmod:tide").orElseThrow().cipher()).orElseThrow();
            sheets[2] = new ItemStack(ModItems.RITUAL_SHEET.get());
            CompoundTag later = new CompoundTag();
            later.putInt("version", 99);
            sheets[3] = new ItemStack(ModItems.RITUAL_SHEET.get());
            sheets[3].set(ModDataComponents.FOLDED_MAGIC.get(), CustomData.of(later));
        });
        for (int[] size : new int[][]{{1024, 800, 2}, {640, 480, 2}, {1280, 960, 4}}) {
            String name = "-" + size[0] + "x" + size[2];
            scaled(minecraft, size);
            server(minecraft, player -> {
                player.getInventory().clearContent();
                for (int slot = 0; slot < sheets.length; slot++) {
                    player.getInventory().setItem(slot, sheets[slot].copy());
                }
            });
            run(6, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            for (int slot = 0; slot < sheets.length; slot++) {
                int column = slot;
                run(8, () -> {
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                    moveCursor(minecraft, screen.getGuiLeft() + 16 + column * 18, screen.getGuiTop() + 150);
                });
                shot("folded-tooltip-" + List.of("choir", "sold", "blank", "later").get(slot) + name);
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.EMERALD, 64));
            ServerLevel level = player.serverLevel();
            Villager merchant = mathemagician(level, 2);
            MathemagicianOfferReconciler.reconcile(merchant);
            stage(level, merchant, 0.5D, 180.0F);
            merchant.setTradingPlayer(player);
            merchant.openTradingScreen(player, merchant.getDisplayName(), 2);
        });
        STEPS.add(() -> minecraft.screen instanceof MerchantScreen && waited > 12);
        shot("folded-trades");
        close(minecraft);
        // Far from the choir, on a floor of its own.
        stand(minecraft, new Vec3(anchor.getX() + 90.5D, 204.0D, anchor.getZ() + 0.5D), 90.0F, 10.0F);
        server(minecraft, player -> {
            player.serverLevel().getEntitiesOfClass(Villager.class, new AABB(STAGE).inflate(12.0D)).forEach(Villager::discard);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, sheets[0].copy());
            player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            expect(player.getMainHandItem().isEmpty() && player.getDeltaMovement().y > 2.0D, "the sheet is spent, and pushes as the choir does");
        });
        shot("folded-cast");
        server(minecraft, player -> player.setGameMode(GameType.CREATIVE));
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 4; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + (size == SIZES[0] ? "-" : "-small-") + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    private static void useSheet(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static Cipher told(String id, ServerPlayer player) {
        return WorldCiphers.byId(id).map(known -> known.told(known.cipher(), player.clientInformation().language())).orElseThrow();
    }

    /** As a player does: a blank sheet, used in the air. */
    private static void sheetWindow(Minecraft minecraft) {
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get(), 3)));
        // The window closes by itself while the client does not know of the sheet in the hand.
        STEPS.add(() -> CipherSheets.isBlank(minecraft.player.getMainHandItem()));
        server(minecraft, player -> player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND));
        STEPS.add(() -> minecraft.screen instanceof CiphersScreen && waited > 12);
    }

    /** Opens or closes a gap, by its question and its type. */
    private static void typed(Minecraft minecraft, String question, String type) {
        option(minecraft, Component.translatable("screen.mathmod.chalk_function.typed", Component.translatable("screen.mathmod.chalk_function.gap." + question),
                Component.translatable("place_value.mathmod.type." + type)));
    }

    private static void scaled(Minecraft minecraft, int[] size) {
        resize(minecraft, size);
        run(6, () -> {
            minecraft.options.guiScale().set(size[2]);
            minecraft.resizeDisplay();
        });
    }

    /** What a place knows by a name: a point kept from the floor, the list of them, a circle that goes to one, and what it says when the point is gone. */
    private static void values(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos fresh = STAGE.offset(0, 0, 10);
        BlockPos home = fresh.offset(-3, 0, -3);
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        Component toward = Component.translatable(Sign.TOWARD.translationKey() + ".named", "casa");
        server(minecraft, player -> {
            tiles(player.serverLevel());
            drawn(player.serverLevel(), fresh, ChalkDrawing.EMPTY);
            player.getInventory().clearContent();
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, Vec3.atBottomCenterOf(home), 0.0F, 45.0F);
            useAir(minecraft, chalk);
            run(4, () -> expect(minecraft.screen instanceof PlaceValuesScreen, "white chalk in the air shows what the place knows"));
            shot("values-nothing-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        useAir(minecraft, chalk);
        run(6, () -> minecraft.screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().setValue("casa"));
        shot("values-named-1024");
        pressWidget(minecraft, "screen.mathmod.place_values.write");
        run(10, () -> expect(PlaceValues.named(minecraft.level, home, "casa").isPresent(), "the sigil keeps the point"));
        shot("values-kept-1024");
        close(minecraft);
        server(minecraft, player -> {
            String[] names = {"mina", "portão do norte", "Torre 2", "poço", "WWWWWWWWWWWWWWWWWW", "horta", "ninho", "farol"};
            for (int i = 0; i < names.length; i++) {
                BlockPos at = fresh.offset(-7 + 2 * i, 0, -5);
                player.serverLevel().setBlockAndUpdate(at, ModBlocks.PLACE_SIGIL.get().defaultBlockState());
                ((PlaceSigilBlockEntity) player.serverLevel().getBlockEntity(at)).write(new PlaceValue(names[i], new PlaceValue.Point(at, Level.OVERWORLD)));
            }
        });
        stand(minecraft, new Vec3(home.getX() + 0.5D, 203.0D, home.getZ() - 5.0D), 0.0F, 50.0F);
        shot("values-world-sigils");
        for (int[] size : new int[][]{{1024, 800, 2}, {640, 480, 2}, {1280, 960, 3}, {1280, 960, 4}, {854, 480, 2}}) {
            String name = "-" + size[0] + "x" + size[2];
            resize(minecraft, size);
            run(6, () -> {
                minecraft.options.guiScale().set(size[2]);
                minecraft.resizeDisplay();
            });
            near(minecraft, fresh);
            useItem(minecraft, fresh, chalk);
            pressWidget(minecraft, "screen.mathmod.chalk_function.values");
            pressWidget(minecraft, "screen.mathmod.place_values.look");
            shot("values-list" + name);
            pressWidget(minecraft, "screen.mathmod.place_values.function");
            slot(minecraft, Component.translatable(Sign.UP.translationKey()));
            shot("values-where" + name);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        near(minecraft, fresh);
        useItem(minecraft, fresh, chalk);
        slot(minecraft, Component.translatable(Sign.UP.translationKey()));
        option(minecraft, toward);
        shot("values-toward-1024");
        pressWidget(minecraft, "screen.mathmod.chalk_function.write");
        run(10, () -> expect(!((RuneAnchorBlockEntity) minecraft.level.getBlockEntity(fresh)).drawing().isEmpty(), "a circle toward a point is drawn"));
        shot("values-written-1024");
        close(minecraft);
        above(minecraft, fresh);
        shot("values-world-circle");
        near(minecraft, fresh);
        inspect(minecraft, fresh);
        shot("values-screen-1024");
        close(minecraft);
        server(minecraft, player -> player.serverLevel().removeBlock(home, false));
        useItem(minecraft, fresh, chalk);
        slot(minecraft, toward);
        shot("values-forgotten-1024");
        close(minecraft);
        useItem(minecraft, fresh, ItemStack.EMPTY);
        shot("values-forgotten-world");
    }

    private static void useAir(Minecraft minecraft, ItemStack stack) {
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy()));
        // As in a real game, the client knows what is in the hand before it is used.
        run(6, () -> expect(ItemStack.isSameItem(minecraft.player.getMainHandItem(), stack), "the chalk is in the hand"));
        server(minecraft, player -> {
            player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        });
    }

    /** Where chalk reaches the Anchor. */
    private static void near(Minecraft minecraft, BlockPos anchor) {
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 202.0D, anchor.getZ() - 2.5D), 0.0F, 45.0F);
    }

    private static void above(Minecraft minecraft, BlockPos anchor) {
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 208.0D, anchor.getZ() - 5.5D), 0.0F, 58.0F);
    }

    /** The steps come before the options, so a name that both have is a slot first. */
    private static void slot(Minecraft minecraft, Component name) {
        run(6, () -> minecraft.screen.children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast)
                .filter(widget -> widget.getMessage().getString().equals(name.getString())).findFirst()
                .orElseThrow(() -> new IllegalStateException("No slot named " + name.getString())).keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0));
    }

    private static void option(Minecraft minecraft, Component name) {
        run(6, () -> last(minecraft, name.getString()).keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0));
    }

    private static AbstractWidget last(Minecraft minecraft, String name) {
        return minecraft.screen.children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast)
                .filter(widget -> widget.getMessage().getString().equals(name)).reduce((one, other) -> other)
                .orElseThrow(() -> new IllegalStateException("No option named " + name));
    }

    private static void hover(Minecraft minecraft, AbstractWidget widget) {
        moveCursor(minecraft, widget.getX() + widget.getWidth() / 2.0D, widget.getY() + widget.getHeight() / 2.0D);
    }

    /** What the Anchor says of a circle, what it answers when something is missing, and two circles taking effect. */
    private static void readings(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos sweep = STAGE.offset(0, 0, 10);
        BlockPos wrong = STAGE.offset(-16, 0, 10);
        BlockPos mantle = STAGE.offset(16, 0, 10);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            drawn(level, sweep, sweepCircle());
            // The time stands on the corner that asks how much.
            drawn(level, wrong, signed(polygon(ring(6.0D), 3, 4.0D, 0.0D), 4.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.SELF, 0), new Mark(Spot.CENTER, Sign.UP, 0), new Mark(Spot.CENTER, Sign.TIME, 2)));
            drawn(level, mantle, mantleCircle());
            player.getInventory().clearContent();
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            for (var circle : Map.of("sweep", sweep, "wrong", wrong, "mantle", mantle).entrySet()) {
                stand(minecraft, new Vec3(circle.getValue().getX() + 0.5D, 204.0D, 0.5D), 0.0F, 38.0F);
                inspect(minecraft, circle.getValue());
                shot("readings-" + circle.getKey() + "-" + size[0]);
            }
            stand(minecraft, new Vec3(mantle.getX() + 0.5D, 204.0D, 0.5D), 0.0F, 38.0F);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            use(minecraft, mantle);
            shot("readings-unpaid-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(sweep.getX() + 0.5D, 204.0D, 0.5D), 0.0F, 38.0F);
        server(minecraft, player -> {
            pigs(player.serverLevel(), sweep);
            offering(player.serverLevel(), sweep, 8);
        });
        shot("readings-swept-before");
        use(minecraft, sweep);
        shot("readings-swept");
        stand(minecraft, new Vec3(mantle.getX() + 0.5D, 200.0D, 5.5D), 0.0F, 30.0F);
        server(minecraft, player -> offering(player.serverLevel(), mantle, 8));
        use(minecraft, mantle);
        shot("readings-mantled");
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        shot("readings-mantled-effects");
        close(minecraft);
        server(minecraft, player -> player.removeAllEffects());
    }

    /** Three pigs near the Anchor, and no others. */
    /** Also the ones still in the air. */
    private static void noPigs(ServerLevel level, BlockPos anchor) {
        level.getEntities(EntityType.PIG, new AABB(anchor).inflate(16.0D, 80.0D, 16.0D), pig -> true).forEach(pig -> pig.discard());
    }

    private static void pigs(ServerLevel level, BlockPos anchor) {
        noPigs(level, anchor);
        for (int[] spot : new int[][]{{-2, 1}, {1, -2}, {2, 2}}) {
            var pig = EntityType.PIG.create(level);
            pig.moveTo(anchor.getX() + spot[0] + 0.5D, anchor.getY(), anchor.getZ() + spot[1] + 0.5D);
            level.addFreshEntity(pig);
        }
    }

    /** Circles in dyed chalk, the ruler with that chalk in the other hand, and a circle that takes feathers. */
    private static void colors(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos sweep = STAGE.offset(0, 0, 10);
        BlockPos mantle = STAGE.offset(16, 0, 10);
        BlockPos fresh = STAGE.offset(-16, 0, 10);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            drawn(level, sweep, dyed(sweepCircle(), 3, 4.0D, 0.0D, ChalkColor.ENERGY));
            drawn(level, mantle, dyed(dyed(mantleCircle(), 4, 5.0D, 0.0D, ChalkColor.ENERGY), 4, 5.0D, 45.0D, ChalkColor.INFORMATION));
            drawn(level, fresh, ring(4.0D));
            player.getInventory().clearContent();
        });
        resize(minecraft, SIZES[0]);
        for (var circle : Map.of("sweep", sweep, "mantle", mantle).entrySet()) {
            stand(minecraft, new Vec3(circle.getValue().getX() + 0.5D, 210.0D, 5.5D), 0.0F, 66.0F);
            shot("colors-above-" + circle.getKey());
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            for (var circle : Map.of("sweep", sweep, "mantle", mantle).entrySet()) {
                stand(minecraft, new Vec3(circle.getValue().getX() + 0.5D, 204.0D, 0.5D), 0.0F, 38.0F);
                inspect(minecraft, circle.getValue());
                shot("colors-inspected-" + circle.getKey() + "-" + size[0]);
            }
        }
        resize(minecraft, SIZES[0]);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        stand(minecraft, new Vec3(sweep.getX() + 0.5D, 204.0D, 0.5D), 0.0F, 38.0F);
        server(minecraft, player -> {
            pigs(player.serverLevel(), sweep);
            drop(player.serverLevel(), sweep, Items.FEATHER, 16);
            offering(player.serverLevel(), sweep, 8);
        });
        use(minecraft, sweep);
        shot("colors-paid");

        Spot north = new Spot(0.0D, -4.0D);
        Spot east = new Spot(4.0D, 0.0D);
        server(minecraft, player -> player.setItemInHand(InteractionHand.OFF_HAND,
                new ItemStack(ModItems.DYED_CHALK.get(ChalkColor.VITALITY).get(), 32)));
        aim(minecraft, fresh, new Spot(6.0D, 2.0D), east, laid(ModItems.RULER.get(), fresh, north));
        shot("colors-ruler-before");
        useInstrument(minecraft, fresh, east);
        shot("colors-ruler");
        server(minecraft, player -> {
            int slot = 0;
            for (ChalkColor color : ChalkColor.DYED) {
                Spot from = Spot.CENTER.at(1.5D, Math.PI / 4.0D * slot);
                drawn(player.serverLevel(), fresh, ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(fresh)).drawing()
                        .line(from, Spot.CENTER.at(7.0D, Math.PI / 4.0D * slot), false, color).drawing());
                slot++;
            }
        });
        stand(minecraft, new Vec3(fresh.getX() + 0.5D, 210.0D, 5.5D), 0.0F, 66.0F);
        shot("colors-all");
        aim(minecraft, fresh, new Spot(-2.0D, -6.0D), new Spot(-2.0D, -4.5D), new ItemStack(ModItems.DYED_CHALK.get(ChalkColor.SPACE).get(), 32));
        useInstrument(minecraft, fresh, new Spot(-2.0D, -5.5D));
        shot("colors-by-hand");

        server(minecraft, player -> {
            player.getInventory().clearContent();
            int slot = 0;
            player.getInventory().setItem(slot++, new ItemStack(ModItems.RULER.get()));
            for (var chalk : ModItems.DYED_CHALK.values()) {
                player.getInventory().setItem(slot++, new ItemStack(chalk.get(), 8));
            }
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            for (int slot = 0; slot < 2; slot++) {
                int hovered = slot;
                run(6, () -> {
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                    moveCursor(minecraft, screen.getGuiLeft() + 17 + 18 * hovered, screen.getGuiTop() + 151);
                });
                shot("colors-tooltip-" + (slot == 0 ? "ruler-" : "chalk-") + size[0]);
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** Altars around a table: what it asks for while they are built, and what the desk accepts there. */
    private static void altars(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos table = STAGE.offset(0, 0, 10);
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            meadow(player.serverLevel());
            player.getInventory().clearContent();
            player.serverLevel().setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        });
        measured(minecraft, table, "bare");
        deskAt(minecraft, table, "bare");

        server(minecraft, player -> {
            pinwheel(player.serverLevel(), table);
            player.serverLevel().setBlockAndUpdate(table.offset(3, 3, 3), Blocks.AIR.defaultBlockState());
            player.serverLevel().setBlockAndUpdate(table.offset(-3, 0, -2), Blocks.QUARTZ_BRICKS.defaultBlockState());
            player.serverLevel().setBlockAndUpdate(table.offset(1, 0, 3), Blocks.OAK_PLANKS.defaultBlockState());
        });
        measured(minecraft, table, "odd");
        server(minecraft, player -> {
            meadow(player.serverLevel());
            pinwheel(player.serverLevel(), table);
        });
        measured(minecraft, table, "three");
        deskAt(minecraft, table, "three");

        server(minecraft, player -> {
            meadow(player.serverLevel());
            temple(player.serverLevel(), table);
        });
        measured(minecraft, table, "temple");
        server(minecraft, player -> {
            meadow(player.serverLevel());
            archive(player.serverLevel(), table);
        });
        measured(minecraft, table, "four");
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        run(5, () -> minecraft.options.hideGui = true);
        stand(minecraft, new Vec3(table.getX() + 8.5D, 206.0D, table.getZ() - 7.5D), 45.0F, 29.0F);
        shot("altars-four-corner");
        run(5, () -> minecraft.options.hideGui = false);
        // The first drawing of the manual, projected on the floor through the eye on its page.
        server(minecraft, player -> meadow(player.serverLevel()));
        pressEye(minecraft);
        stand(minecraft, new Vec3(table.getX() + 0.5D, 207.0D, table.getZ() - 9.5D), 0.0F, 36.0F);
        run(20, () -> minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(table.below()).relative(Direction.UP, 0.5D), Direction.UP, table.below(), false)));
        shot("altars-projected");
        pressEye(minecraft);

        // The same altar where magic reaches half as far, one that fits there, and an odd block where it reaches twice as far.
        goTo(minecraft, Level.END);
        server(minecraft, player -> {
            meadow(player.serverLevel());
            pinwheel(player.serverLevel(), table);
        });
        measured(minecraft, table, "end-too-wide");
        server(minecraft, player -> {
            meadow(player.serverLevel());
            compact(player.serverLevel(), table);
        });
        measured(minecraft, table, "end");
        goTo(minecraft, Level.NETHER);
        server(minecraft, player -> {
            meadow(player.serverLevel());
            pinwheel(player.serverLevel(), table);
            player.serverLevel().setBlockAndUpdate(table.offset(6, 0, 1), Blocks.QUARTZ_BRICKS.defaultBlockState());
        });
        measured(minecraft, table, "nether");
        goTo(minecraft, Level.OVERWORLD);
    }

    /** The Altar of Correspondence: unfinished, with an odd block, ready, lit, waiting for payment and broken. */
    private static void rituals(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            correspondence(level, anchor);
            drawn(level, anchor, sightCircle());
        });
        ritual(minecraft, anchor, "empty", VisualCheckHarness::use);
        server(minecraft, player -> {
            witnesses(player.serverLevel(), anchor, ModItems.HOMUNCULAR_MATRIX.get());
            ((WitnessPedestalBlockEntity) player.serverLevel().getBlockEntity(anchor.offset(3, 0, 3))).setItem(new ItemStack(Items.QUARTZ));
            player.serverLevel().setBlockAndUpdate(anchor.offset(-4, 3, 4), Blocks.AIR.defaultBlockState());
        });
        ritual(minecraft, anchor, "odd", VisualCheckHarness::use);
        server(minecraft, player -> {
            correspondence(player.serverLevel(), anchor);
            drawn(player.serverLevel(), anchor, sightCircle());
            witnesses(player.serverLevel(), anchor, ModItems.HOMUNCULAR_MATRIX.get());
        });
        ritual(minecraft, anchor, "ready", VisualCheckHarness::inspect);
        server(minecraft, player -> offering(player.serverLevel(), anchor, 16));
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 207.0D, anchor.getZ() - 9.5D), 0.0F, 36.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        use(minecraft, anchor);
        shot("rituals-lit");
        ritual(minecraft, anchor, "burns", VisualCheckHarness::inspect);

        server(minecraft, player -> player.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(anchor).inflate(10.0D)).forEach(ItemEntity::discard));
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        run(5, () -> minecraft.options.hideGui = true);
        stand(minecraft, new Vec3(anchor.getX() + 8.5D, 205.0D, anchor.getZ() - 7.5D), 45.0F, 24.0F);
        shot("rituals-corner");
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 201.0D, anchor.getZ() - 5.5D), 0.0F, 14.0F);
        shot("rituals-inside");
        run(5, () -> minecraft.options.hideGui = false);
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        shot("rituals-effects");
        close(minecraft);

        server(minecraft, player -> {
            CompoundTag spent = ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(anchor)).ritual().save();
            spent.putInt("paid", 0);
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(anchor)).ritual().load(spent);
        });
        run(40, () -> { });
        ritual(minecraft, anchor, "unpaid", VisualCheckHarness::inspect);
        server(minecraft, player -> player.serverLevel().setBlockAndUpdate(anchor.offset(-4, 3, 4), Blocks.AIR.defaultBlockState()));
        run(120, () -> { });
        ritual(minecraft, anchor, "broken", VisualCheckHarness::inspect);
        server(minecraft, player -> player.removeAllEffects());
    }

    /** A network: its center without witnesses and lit, a furnace with three sheets, a drawing on the floor, and the palette with an item. */
    private static void network(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        BlockPos furnace = STAGE.offset(9, 1, 6);
        BlockPos floor = STAGE.offset(-11, 0, 8);
        Mark here = new Mark(Spot.CENTER, Sign.HERE, 0);
        Mark there = new Mark(Spot.CENTER, Sign.NETWORK, 0);
        Mark all = new Mark(Spot.CENTER, Sign.ANYTHING, 0);
        Mark ore = new Mark(Spot.CENTER, Sign.MATTER, 0, "#c:raw_materials");
        ChalkDrawing store = signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, all, there, null, null);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            correspondence(level, anchor);
            drawn(level, anchor, store);
            level.setBlockAndUpdate(anchor.below(), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(anchor.below(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(anchor.below(2))).add(12);
            fill(level, anchor.below(), Items.RAW_IRON, 40, Items.COAL, 30);
            drawn(level, floor, signed(polygon(ChalkDrawing.EMPTY, 3, 2.5D, 0.0D), 2.5D, 0.0D,
                    new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:raw_iron"), here, new Mark(Spot.CENTER, Sign.AMOUNT, 2)));
            level.setBlockAndUpdate(floor.above(), Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(furnace, Blocks.FURNACE.defaultBlockState());
            level.setBlockAndUpdate(furnace.east(), Blocks.BARREL.defaultBlockState());
            sheet(level, furnace, Direction.UP, signed(ChalkDrawing.EMPTY.line(new Spot(0.0D, -2.0D), new Spot(0.0D, 2.0D), false).drawing(), 2.0D, 0.0D, ore, here));
            sheet(level, furnace, Direction.WEST, signed(polygon(ChalkDrawing.EMPTY, 4, 2.0D, 0.0D), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:coal"), here, new Mark(Spot.CENTER, Sign.AMOUNT, 1), null));
            sheet(level, furnace, Direction.DOWN, signed(ChalkDrawing.EMPTY.line(new Spot(0.0D, -2.0D), new Spot(0.0D, 2.0D), false).drawing(), 2.0D, 0.0D, all, there));
            sheet(level, furnace.east(), Direction.NORTH, store);
        });
        for (int[] size : SIZES) {
            network(minecraft, anchor, "untouched", size, VisualCheckHarness::use);
            network(minecraft, anchor, "not-ready", size, VisualCheckHarness::inspect);
        }
        server(minecraft, player -> {
            witnesses(player.serverLevel(), anchor, Items.QUARTZ);
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(anchor)).execute(player.serverLevel());
        });
        run(100, () -> { });
        for (int[] size : SIZES) {
            network(minecraft, anchor, "lit", size, VisualCheckHarness::inspect);
            stand(minecraft, new Vec3(floor.getX() + 0.5D, 204.0D, floor.getZ() - 5.5D), 0.0F, 42.0F);
            inspect(minecraft, floor);
            shot("network-floor-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(furnace.getX() - 1.7D, 201.0D, furnace.getZ() - 1.7D), -45.0F, 24.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        use(minecraft, furnace.west());
        use(minecraft, furnace.above());
        use(minecraft, furnace.below());
        use(minecraft, furnace.east().north());
        shot("network-sheets");
        stand(minecraft, new Vec3(furnace.getX() - 1.7D, 200.0D, furnace.getZ() - 1.7D), -45.0F, -8.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        shot("network-sheets-low");
        logic(minecraft);
        board(minecraft, anchor, floor);
        workshop(minecraft, anchor);
        vessels(minecraft, anchor);
        union(minecraft, anchor, store);

        Spot free = Spot.CENTER.at(2.5D, 0.0D);
        server(minecraft, player -> {
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(floor)).setDrawing(polygon(ChalkDrawing.EMPTY, 3, 2.5D, 0.0D));
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.RAW_IRON));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, floor, free.toward(Spot.CENTER, -0.5D), free, new ItemStack(ModItems.CHALK.get(), 32));
            useInstrument(minecraft, floor, free);
            shot("network-palette-" + size[0]);
            run(5, () -> hoverWidget(minecraft, "item.minecraft.raw_iron"));
            shot("network-palette-tooltip-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            ItemStack copy = new ItemStack(ModItems.RITUAL_SHEET.get());
            copy.applyComponents(player.serverLevel().getBlockEntity(furnace.west()).collectComponents());
            player.getInventory().setItem(0, copy);
            player.inventoryMenu.broadcastChanges();
        });
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
        });
        shot("network-sheet-tooltip");
        close(minecraft);
    }

    /** A judgement about an item and about a count, the wire between them, and the palette in the middle of a circle. */
    private static void logic(Minecraft minecraft) {
        BlockPos judges = STAGE.offset(-6, 0, -2);
        BlockPos counts = judges.offset(12, 0, 0);
        Spot west = new Spot(-1.5D, 0.0D);
        Spot east = new Spot(1.5D, 0.0D);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            // North of the usual stage there is no floor.
            BlockPos.betweenClosed(STAGE.offset(-14, -1, -12), STAGE.offset(12, -1, -1)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            ChalkDrawing judgement = ring(5.5D).circle(west, west.at(3.0D, 0.0D), false).drawing().circle(east, east.at(3.0D, 0.0D), false).drawing();
            for (Mark mark : List.of(new Mark(west, Sign.MATTER, 2, "minecraft:raw_iron"), new Mark(new Spot(-3.5D, 0.0D), Sign.SIGNAL, 0),
                    new Mark(new Spot(0.0D, -4.0D), Sign.SIGNAL, 0))) {
                judgement = judgement.mark(mark).drawing();
            }
            drawn(level, judges, judgement);
            drawn(level, counts, signed(polygon(ChalkDrawing.EMPTY, 5, 2.5D, 0.0D), 2.5D, 0.0D, new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:coal"),
                    null, null, new Mark(Spot.CENTER, Sign.COUNT, 1), null).mark(new Mark(Spot.CENTER, Sign.NOTE, 0)).drawing());
            // From beside the count to the line of the east circle.
            for (int x = 4; x < 12; x++) {
                level.setBlockAndUpdate(judges.east(x), Block.updateFromNeighbourShapes(ModBlocks.CHALK_GLYPH.get().defaultBlockState(), level, judges.east(x)));
            }
        });
        run(100, () -> { });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(judges.getX() + 4.5D, 207.0D, judges.getZ() - 8.5D), 0.0F, 42.0F);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            shot("network-logic-floor-" + size[0]);
            inspect(minecraft, judges);
            shot("network-logic-judgement-" + size[0]);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            inspect(minecraft, counts);
            shot("network-logic-count-" + size[0]);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            use(minecraft, judges.east(8));
            shot("network-logic-wire-" + size[0]);
        }
        server(minecraft, player -> player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.RAW_IRON)));
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, judges, west.toward(Spot.CENTER, -0.5D), west, new ItemStack(ModItems.CHALK.get(), 32));
            useInstrument(minecraft, judges, west);
            shot("network-logic-palette-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> player.getInventory().clearContent());
    }

    /** The board on its wall, its items with a tooltip and a search, then its errands: one works, one is off, one has no place. */
    private static void board(Minecraft minecraft, BlockPos anchor, BlockPos floor) {
        BlockPos wall = STAGE.offset(5, 2, 3);
        BlockPos nowhere = STAGE.offset(-9, 1, 2);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            BlockPos.betweenClosed(wall.offset(-1, -1, 1), wall.offset(1, 1, 1)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            level.setBlockAndUpdate(wall, ModBlocks.NETWORK_BOARD.get().defaultBlockState().setValue(NetworkBoardBlock.FACING, Direction.NORTH));
            Container store = (Container) level.getBlockEntity(anchor.below());
            List<Item> some = List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.REDSTONE, Items.OAK_LOG, Items.GLASS, Items.DIAMOND, Items.BREAD,
                    Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE,
                    Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE);
            for (int i = 0; i < some.size(); i++) {
                store.setItem(4 + i, new ItemStack(some.get(i), i < 7 ? 7 * i + 3 : 64));
            }
            level.setBlockAndUpdate(nowhere, Blocks.STONE.defaultBlockState());
            sheet(level, nowhere, Direction.UP, signed(ChalkDrawing.EMPTY.line(new Spot(0.0D, -2.0D), new Spot(0.0D, 2.0D), false).drawing(), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:bread"), new Mark(Spot.CENTER, Sign.NETWORK, 0)));
            ((RuneAnchorBlockEntity) level.getBlockEntity(anchor)).center().turn(floor, 0);
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(Items.TORCH, 32));
        });
        run(120, () -> { });
        stand(minecraft, new Vec3(wall.getX() + 0.5D, wall.getY() - 1.0D, wall.getZ() - 1.6D), 0.0F, 4.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        shot("network-board-wall");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            use(minecraft, wall);
            STEPS.add(() -> minecraft.screen instanceof NetworkBoardScreen && waited > 15);
            shot("network-board-items-" + size[0]);
            run(4, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 19, screen.getGuiTop() + 53);
            });
            shot("network-board-item-tooltip-" + size[0]);
            run(4, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).forEach(box -> box.setValue("iron"));
                moveCursor(minecraft, 1, 1);
            });
            shot("network-board-search-" + size[0]);
            run(4, () -> {
                NetworkBoardScreen screen = (NetworkBoardScreen) minecraft.screen;
                screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).forEach(box -> box.setValue(""));
                screen.showErrands();
            });
            shot("network-board-errands-" + size[0]);
            run(4, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 60, screen.getGuiTop() + 58);
            });
            shot("network-board-errand-tooltip-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.serverLevel().removeBlock(nowhere.above(), false);
            player.serverLevel().removeBlock(nowhere, false);
        });
    }

    /** A drawing beside a crafting table, sheets on another and on a furnace, and what the board says of them. */
    private static void workshop(Minecraft minecraft, BlockPos anchor) {
        BlockPos floor = STAGE.offset(-11, 0, 15);
        BlockPos table = STAGE.offset(3, 0, 1);
        BlockPos wall = STAGE.offset(5, 2, 3);
        Mark goal = new Mark(Spot.CENTER, Sign.AMOUNT, 2);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            drawn(level, floor, hexagon("minecraft:chest", null));
            level.setBlockAndUpdate(floor.above(), Blocks.CRAFTING_TABLE.defaultBlockState());
            level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
            level.setBlockAndUpdate(table.west(2), Blocks.FURNACE.defaultBlockState());
            sheet(level, table, Direction.UP, hexagon("minecraft:oak_planks", goal));
            sheet(level, table, Direction.NORTH, hexagon("minecraft:piston", goal));
            sheet(level, table.west(2), Direction.UP, hexagon("minecraft:iron_ingot", null));
            ((RuneAnchorBlockEntity) level.getBlockEntity(anchor)).center().order(table.north(), 0, 24);
        });
        run(100, () -> { });
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(floor.getX() + 0.5D, 204.0D, floor.getZ() - 5.5D), 0.0F, 42.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        inspect(minecraft, floor);
        shot("network-recipes-floor");
        stand(minecraft, new Vec3(table.getX() - 0.5D, 201.0D, table.getZ() - 2.5D), 0.0F, 30.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        use(minecraft, table.above());
        use(minecraft, table.north());
        use(minecraft, table.west(2).above());
        shot("network-recipes-sheets");
        stand(minecraft, new Vec3(wall.getX() + 0.5D, wall.getY() - 1.0D, wall.getZ() - 1.6D), 0.0F, 4.0F);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            use(minecraft, wall);
            STEPS.add(() -> minecraft.screen instanceof NetworkBoardScreen && waited > 15);
            run(4, () -> {
                NetworkBoardScreen screen = (NetworkBoardScreen) minecraft.screen;
                screen.showErrands();
                String makes = Component.translatable("errand.mathmod.make", "", "", "").getString().split(" ")[0];
                screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).forEach(box -> box.setValue(makes));
            });
            shot("network-recipes-board-" + size[0]);
            run(5, () -> hoverWidget(minecraft, "screen.mathmod.network_board.order"));
            shot("network-recipes-order-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** The line that joins centers, alone and with two more in a triangle. */
    private static void union(Minecraft minecraft, BlockPos anchor, ChalkDrawing store) {
        Spot from = new Spot(6.0D, -2.0D);
        Spot to = new Spot(6.0D, 2.0D);
        ChalkDrawing joins = store.line(from, to, false).drawing().mark(new Mark(from, Sign.ANYTHING, 0)).drawing().mark(new Mark(to, Sign.GAZE, 4)).drawing();
        List<BlockPos> others = List.of(anchor.offset(40, 0, 8), anchor.offset(16, 0, 40));
        server(minecraft, player -> {
            RuneAnchorBlockEntity center = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(anchor);
            center.setDrawing(joins);
            if (!center.center().lit()) {
                center.execute(player.serverLevel());
            }
        });
        run(60, () -> { });
        network(minecraft, anchor, "union-alone", SIZES[0], VisualCheckHarness::inspect);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            for (BlockPos other : others) {
                // Chalk goes with the floor under it, and the line lies near the edge.
                BlockPos.betweenClosed(other.offset(-9, -1, -9), other.offset(9, -1, 9)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
                correspondence(level, other);
                drawn(level, other, joins);
                witnesses(level, other, Items.QUARTZ);
                ((RuneAnchorBlockEntity) level.getBlockEntity(other)).execute(level);
            }
        });
        run(120, () -> { });
        for (int[] size : SIZES) {
            network(minecraft, anchor, "union-joined", size, VisualCheckHarness::inspect);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> others.forEach(other -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(other)).execute(player.serverLevel())));
    }

    /** The screen of a drawing: every ritual, a network, a sheet and a line of the board, all without code of their own in it. */
    private static void scenes(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            correspondence(level, anchor);
            drawn(level, anchor, sightCircle());
            witnesses(level, anchor, ModItems.HOMUNCULAR_MATRIX.get());
            ((WitnessPedestalBlockEntity) level.getBlockEntity(anchor.offset(3, 0, 3))).setItem(new ItemStack(Items.QUARTZ));
            level.setBlockAndUpdate(anchor.offset(-4, 3, 4), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(anchor.offset(4, 3, 4), Blocks.GLASS.defaultBlockState());
        });
        for (int[] size : SIZES) {
            scene(minecraft, anchor, "altar-odd", size, 1.0D);
        }
        run(4, () -> {
            minecraft.screen.mouseClicked(minecraft.screen.width / 3.0D, minecraft.screen.height / 2.0D, 0);
            minecraft.screen.mouseDragged(minecraft.screen.width / 3.0D, minecraft.screen.height / 2.0D, 0, 90.0D, 60.0D);
            minecraft.screen.mouseReleased(minecraft.screen.width / 3.0D, minecraft.screen.height / 2.0D, 0);
        });
        shot("scenes-altar-turned");
        run(4, () -> ((Button) widget(minecraft, "screen.mathmod.ritual_scene.formula")).onPress());
        shot("scenes-altar-words");
        close(minecraft);
        server(minecraft, player -> {
            correspondence(player.serverLevel(), anchor);
            drawn(player.serverLevel(), anchor, sightCircle());
            witnesses(player.serverLevel(), anchor, ModItems.HOMUNCULAR_MATRIX.get());
        });
        for (double share : new double[]{0.1D, 0.45D, 0.8D, 1.0D}) {
            scene(minecraft, anchor, "altar-writes-" + Math.round(share * 100), SIZES[0], share);
        }
        run(4, () -> {
            RitualSceneScreen screen = (RitualSceneScreen) minecraft.screen;
            for (int y = 0; y < screen.height; y += 4) {
                for (int x = 0; x < screen.width; x += 4) {
                    if (screen.symbolAt(x, y).filter(mark -> mark.sign() == Sign.TIME).isPresent()) {
                        moveCursor(minecraft, x + 4.0D, y + 4.0D);
                        return;
                    }
                }
            }
            throw new IllegalStateException("no symbol of time on the model");
        });
        shot("scenes-altar-tooltip");
        run(4, () -> moveCursor(minecraft, 1.0D, 1.0D));
        Mark[] chosen = new Mark[1];
        run(4, () -> {
            RitualSceneScreen screen = (RitualSceneScreen) minecraft.screen;
            chosen[0] = ((RuneAnchorBlockEntity) minecraft.level.getBlockEntity(anchor)).drawing().marks().stream()
                    .filter(mark -> mark.sign() == Sign.TIME).findFirst().orElseThrow();
            screen.choose(chosen[0].spot());
        });
        shot("scenes-formula-dots");
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("scenes-formula-function");
        run(4, () -> {
            Mark state = ((RuneAnchorBlockEntity) minecraft.level.getBlockEntity(anchor)).drawing().marks().stream()
                    .filter(mark -> mark.sign().group() == Sign.Group.STATE).findFirst().orElseThrow();
            ((RitualSceneScreen) minecraft.screen).choose(state.spot());
            PacketDistributor.sendToServer(new RitualMarkPayload(anchor, new Mark(state.spot(), Sign.INVISIBILITY, 0)));
            PacketDistributor.sendToServer(new RitualReachPayload(anchor, 7));
        });
        run(30, () -> { });
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(false));
        planShows();
        shot("scenes-formula-planned");
        run(4, () -> ((RitualSceneScreen) minecraft.screen).chooseReach());
        shot("scenes-formula-reach");
        close(minecraft);
        planShows();
        shot("scenes-guide-on-the-floor");
        close(minecraft);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            RuneAnchorBlockEntity altar = (RuneAnchorBlockEntity) level.getBlockEntity(anchor);
            altar.setPlan(ChalkPlan.NONE);
            level.setBlockAndUpdate(anchor.below(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(anchor.below())).add(200);
            MathMod.LOGGER.info("Altar for the state: {}", altar.execute(level));
        });
        run(100, () -> { });
        scene(minecraft, anchor, "state", SIZES[0], 1.0D);
        close(minecraft);
        shot("scenes-state-on-the-floor");
        server(minecraft, player -> {
            pig(player.serverLevel(), anchor.offset(6, 0, 1));
            pig(player.serverLevel(), anchor.offset(-3, 0, 5));
        });
        effect(minecraft, anchor, "altar", 0.2D, 0.6D);
        server(minecraft, player -> {
            noPigs(player.serverLevel(), anchor);
            tiles(player.serverLevel());
            drawn(player.serverLevel(), anchor, sweepCircle());
            pig(player.serverLevel(), anchor.offset(2, 0, 1));
            pig(player.serverLevel(), anchor.offset(-3, 0, 3));
            pig(player.serverLevel(), anchor.offset(-2, 0, -3));
        });
        effect(minecraft, anchor, "push", 0.1D, 0.45D, 1.0D);
        server(minecraft, player -> noPigs(player.serverLevel(), anchor));

        server(minecraft, player -> {
            tiles(player.serverLevel());
            station(player.serverLevel(), anchor, Items.QUARTZ);
        });
        scene(minecraft, anchor, "station", SIZES[0], 1.0D);
        close(minecraft);
        server(minecraft, player -> {
            tiles(player.serverLevel());
            noteBlocks(player.serverLevel(), anchor, 0, 12, 18, 24);
            drawn(player.serverLevel(), anchor, waveCircle(Sign.CREATURES));
        });
        scene(minecraft, anchor, "choir", SIZES[0], 1.0D);
        close(minecraft);
        server(minecraft, player -> {
            tiles(player.serverLevel());
            needle(player.serverLevel(), anchor);
        });
        scene(minecraft, anchor, "gnomon", SIZES[0], 1.0D);
        close(minecraft);
        server(minecraft, player -> {
            clearing(player.serverLevel(), anchor);
            bench(player.serverLevel(), anchor);
            domeMould(player.serverLevel(), anchor);
            drawn(player.serverLevel(), anchor, ring(2.0D));
        });
        scene(minecraft, anchor, "lathe", SIZES[0], 1.0D);
        close(minecraft);

        BlockPos chest = STAGE.offset(6, 1, 4);
        BlockPos board = STAGE.offset(-6, 2, 3);
        networkStage(minecraft, anchor, chest, board);
        scene(minecraft, anchor, "network", SIZES[0], 1.0D);
        close(minecraft);
        shot("scenes-network-on-the-floor");
        scene(minecraft, chest.north(), "sheet", SIZES[0], 1.0D);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("scenes-sheet-function");
        close(minecraft);
        effect(minecraft, chest.north(), "stock", 0.4D);
        effect(minecraft, anchor, "network", 0.6D);
        BlockPos table = STAGE.offset(8, 0, 8);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            ((Container) level.getBlockEntity(anchor.below())).setItem(1, new ItemStack(Items.OAK_LOG, 32));
            level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
            sheet(level, table, Direction.NORTH, hexagon("minecraft:oak_planks", null));
        });
        run(60, () -> { });
        effect(minecraft, table.north(), "make", 0.12D, 0.82D);
        stand(minecraft, new Vec3(board.getX() + 0.5D, board.getY() - 1.0D, board.getZ() - 1.6D), 0.0F, 4.0F);
        use(minecraft, board);
        STEPS.add(() -> minecraft.screen instanceof NetworkBoardScreen && waited > 25);
        run(4, () -> ((NetworkBoardScreen) minecraft.screen).showErrands());
        run(4, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            screen.mouseClicked(screen.getGuiLeft() + 60.0D, screen.getGuiTop() + 60.0D, 0);
        });
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 25);
        shot("scenes-from-board");
        run(30, () -> minecraft.screen.onClose());
        shot("scenes-back-to-board");
        close(minecraft);
    }

    /** A lit network with coal, a furnace that asks for some on a sheet, and a board. */
    private static void networkStage(Minecraft minecraft, BlockPos anchor, BlockPos chest, BlockPos board) {
        Mark here = new Mark(Spot.CENTER, Sign.HERE, 0);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            correspondence(level, anchor);
            drawn(level, anchor, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            level.setBlockAndUpdate(anchor.below(), Blocks.BARREL.defaultBlockState());
            ((Container) level.getBlockEntity(anchor.below())).setItem(0, new ItemStack(Items.COAL, 64));
            level.setBlockAndUpdate(anchor.below(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(anchor.below(2))).add(60);
            witnesses(level, anchor, Items.QUARTZ);
            level.setBlockAndUpdate(chest.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            level.setBlockAndUpdate(chest, Blocks.FURNACE.defaultBlockState());
            sheet(level, chest, Direction.NORTH, signed(polygon(ChalkDrawing.EMPTY, 4, 2.0D, 0.0D), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:coal"), here, new Mark(Spot.CENTER, Sign.AMOUNT, 1), null));
            level.setBlockAndUpdate(board, ModBlocks.NETWORK_BOARD.get().defaultBlockState().setValue(NetworkBoardBlock.FACING, Direction.NORTH));
            ((RuneAnchorBlockEntity) level.getBlockEntity(anchor)).execute(level);
        });
        run(100, () -> { });
    }

    /** The rituals around a table, one of them for every furnace in its circle, and the tags of the player. */
    private static void library(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        networkStage(minecraft, anchor, STAGE.offset(6, 1, 4), STAGE.offset(-6, 2, 3));
        BlockPos furnaces = STAGE.offset(-12, 0, 10);
        BlockPos wrong = STAGE.offset(-22, 0, 4);
        BlockPos push = STAGE.offset(17, 0, 10);
        BlockPos table = STAGE.offset(-7, 0, 2);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            drawn(level, furnaces, signed(polygon(ring(6.0D), 4, 2.5D, 0.0D), 2.5D, 0.0D, new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:coal"),
                    new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:furnace"), new Mark(Spot.CENTER, Sign.AMOUNT, 1), null));
            // Not on the chalk, which would break.
            for (int x : new int[]{-4, 0, 4}) {
                level.setBlockAndUpdate(furnaces.offset(x, 0, x == 0 ? 4 : 2), Blocks.FURNACE.defaultBlockState());
            }
            drawn(level, wrong, signed(polygon(ring(3.0D), 3, 2.0D, 0.0D), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.SELF, 0), new Mark(Spot.CENTER, Sign.UP, 0), new Mark(Spot.CENTER, Sign.TIME, 2)));
            drawn(level, push, sweepCircle());
            level.setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        });
        Spot free = Spot.CENTER.at(2.5D, 0.0D);
        BlockPos next = STAGE.offset(-22, 0, 14);
        server(minecraft, player -> {
            drawn(player.serverLevel(), next, polygon(ChalkDrawing.EMPTY, 3, 2.5D, 0.0D));
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.FURNACE));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, next, free.toward(Spot.CENTER, -0.5D), free, new ItemStack(ModItems.CHALK.get(), 32));
            useInstrument(minecraft, next, free);
            shot("scenes-library-palette-" + size[0]);
            close(minecraft);
        }
        server(minecraft, player -> player.getInventory().clearContent());
        resize(minecraft, SIZES[0]);
        run(60, () -> { });
        effect(minecraft, furnaces, "named-blocks", 0.5D);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(table.getX() + 0.5D, 201.0D, table.getZ() - 1.5D), 0.0F, 30.0F);
            server(minecraft, player -> {
                player.setShiftKeyDown(true);
                player.serverLevel().getBlockState(table).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(table), Direction.NORTH, table, false));
                player.setShiftKeyDown(false);
            });
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen screen && screen.lists() && waited > 15);
            run(20, () -> {
                PacketDistributor.sendToServer(new RitualTagPayload(furnaces, "casa", ChalkColor.DURATION, true));
                PacketDistributor.sendToServer(new RitualTagPayload(anchor, "casa", ChalkColor.DURATION, true));
                PacketDistributor.sendToServer(new RitualTagPayload(furnaces, "ferraria", ChalkColor.VITALITY, true));
                PacketDistributor.sendToServer(new RitualTagPayload(push, "defesa", ChalkColor.INFORMATION, true));
            });
            shot("scenes-library-" + size[0]);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).list("TARGET", "PROBLEMS", false));
            shot("scenes-library-by-target-" + size[0]);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).list("NONE", "NEAR", true));
            shot("scenes-library-filters-" + size[0]);
            run(4, () -> {
                ((RitualSceneScreen) minecraft.screen).listOnly(Target.FURNACES);
                ((RitualSceneScreen) minecraft.screen).list("TAG", "NAME", false);
            });
            shot("scenes-library-furnaces-" + size[0]);
            run(4, () -> {
                double[] place = ((RitualSceneScreen) minecraft.screen).placeOf(furnaces);
                moveCursor(minecraft, place[0], place[1]);
            });
            shot("scenes-library-tooltip-" + size[0]);
            run(4, () -> {
                double[] place = ((RitualSceneScreen) minecraft.screen).placeOf(furnaces);
                moveCursor(minecraft, 1.0D, 1.0D);
                minecraft.screen.mouseClicked(place[0], place[1], 0);
                minecraft.screen.mouseReleased(place[0], place[1], 0);
            });
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen screen && screen.shows(furnaces) && waited > 15);
            run(2, () -> ((RitualSceneScreen) minecraft.screen).typeTag("oficina"));
            shot("scenes-library-chosen-" + size[0]);
            close(minecraft);
        }
    }

    /** From a Center into one of its phrases and back, and what would fit on the empty corner of its triangle. */
    private static void links(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        BlockPos chest = STAGE.offset(6, 1, 4);
        BlockPos other = STAGE.offset(-21, 0, 10);
        BlockPos counts = STAGE.offset(-10, 0, 10);
        BlockPos judges = STAGE.offset(-10, 0, 2);
        networkStage(minecraft, anchor, chest, STAGE.offset(-6, 2, 3));
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            RuneAnchorBlockEntity center = (RuneAnchorBlockEntity) level.getBlockEntity(anchor);
            Spot from = new Spot(6.0D, -2.0D);
            Spot to = new Spot(6.0D, 2.0D);
            center.setDrawing(center.drawing().line(from, to, false).drawing().mark(new Mark(from, Sign.ANYTHING, 0)).drawing().mark(new Mark(to, Sign.GAZE, 4)).drawing());
            if (!center.center().lit()) {
                MathMod.LOGGER.info("Center for the links: {}", center.execute(level));
            }
            drawn(level, counts, signed(polygon(ChalkDrawing.EMPTY, 5, 2.5D, 0.0D), 2.5D, 0.0D, new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:coal"), null, null,
                    new Mark(Spot.CENTER, Sign.AMOUNT, 8), null).mark(new Mark(Spot.CENTER, Sign.NOTE, 0)).drawing());
            drawn(level, judges, ChalkDrawing.EMPTY.circle(new Spot(0.0D, 1.0D), new Spot(2.0D, 1.0D), false).drawing().mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing());
            for (int z = -1; z > -6; z--) {
                BlockPos wire = counts.offset(0, 0, z);
                level.setBlockAndUpdate(wire, Block.updateFromNeighbourShapes(ModBlocks.CHALK_GLYPH.get().defaultBlockState(), level, wire));
            }
            BlockPos.betweenClosed(other.offset(-6, -1, -6), other.offset(6, -1, 6)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            correspondence(level, other);
            drawn(level, other, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            witnesses(level, other, Items.QUARTZ);
        });
        run(100, () -> { });
        for (int[] size : SIZES) {
            scene(minecraft, anchor, "links-center", size, 1.0D);
            if (size != SIZES[0]) {
                run(4, () -> ((Button) widget(minecraft, "screen.mathmod.ritual_scene.formula")).onPress());
            }
            run(4, () -> {
                double[] place = ((RitualSceneScreen) minecraft.screen).toLink(Role.PHRASE);
                moveCursor(minecraft, place[0], place[1]);
            });
            shot("scenes-links-phrases-tooltip-" + size[0]);
            run(4, () -> {
                moveCursor(minecraft, 1.0D, 1.0D);
                ((RitualSceneScreen) minecraft.screen).enter(Role.PHRASE);
            });
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen screen && !screen.shows(anchor) && waited > 15);
            shot("scenes-links-inside-" + size[0]);
            run(20, () -> minecraft.screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0));
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen screen && screen.shows(anchor) && waited > 15);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).toLink(Role.EMPTY));
            shot("scenes-links-empty-" + size[0]);
            run(30, () -> ((RitualSceneScreen) minecraft.screen).enter(Role.EMPTY));
            shot("scenes-links-fits-" + size[0]);
            run(4, () -> {
                double[] place = ((RitualSceneScreen) minecraft.screen).placeOf(other);
                minecraft.screen.mouseClicked(place[0], place[1], 0);
                minecraft.screen.mouseReleased(place[0], place[1], 0);
            });
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen screen && screen.shows(other) && waited > 15);
            shot("scenes-links-picked-" + size[0]);
            run(4, () -> minecraft.screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0));
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen screen && screen.shows(anchor) && waited > 15);
            close(minecraft);
            scene(minecraft, judges, "links-judgement", size, 1.0D);
            if (size != SIZES[0]) {
                run(4, () -> ((Button) widget(minecraft, "screen.mathmod.ritual_scene.formula")).onPress());
            }
            run(4, () -> {
                ((RitualSceneScreen) minecraft.screen).choose(new Spot(0.0D, 1.0D));
                ((RitualSceneScreen) minecraft.screen).enter(Role.NETWORK);
            });
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen screen && screen.shows(anchor) && waited > 15);
            run(4, () -> minecraft.screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0));
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen screen && screen.shows(judges) && waited > 15);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).choose(new Spot(0.0D, 1.0D)));
            shot("scenes-links-source-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A square between Anchors: what the compass would open, its guide, a wrong corner, and the screen with every corner. */
    private static void great(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = STAGE.offset(0, 0, 22);
        GreatFigure guide = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -15));
        BlockPos north = GreatFigures.place(middle, guide, 0);
        BlockPos east = GreatFigures.place(middle, guide, 1);
        BlockPos south = GreatFigures.place(middle, guide, 2);
        BlockPos west = GreatFigures.place(middle, guide, 3);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            BlockPos.betweenClosed(middle.offset(-22, -1, -22), middle.offset(22, -1, 22)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            BlockPos.betweenClosed(middle.offset(-22, 0, -22), middle.offset(22, 4, 22)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            drawn(level, middle, ChalkDrawing.EMPTY);
            drawn(level, north, ChalkDrawing.EMPTY);
            player.getInventory().clearContent();
            LearnedShapes.learn(player, new Shape(4, 1));
        });
        ItemStack compass = laid(ModItems.DRAWING_COMPASS.get(), middle, Spot.CENTER);
        compass.set(ModDataComponents.COMPASS_SHAPE.get(), new Shape(4, 1).id());
        resize(minecraft, SIZES[0]);
        aim(minecraft, north, new Spot(2.5D, 3.5D), Spot.CENTER, compass);
        shot("great-compass");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle)).setGreat(guide);
        });
        stand(minecraft, new Vec3(0.5D, 214.0D, -4.0D), 0.0F, 32.0F);
        shot("great-guide");
        scene(minecraft, middle, "great-guide", SIZES[0], 1.0D);
        close(minecraft);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            drawn(level, east, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.CREATURES, 0), new Mark(Spot.CENTER, Sign.RESISTANCE, 0), null, null));
            drawn(level, south, oreCircle());
            level.setBlockAndUpdate(west, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).setGreat(guide.with(0).with(1));
        });
        stand(minecraft, new Vec3(0.5D, 214.0D, -4.0D), 0.0F, 32.0F);
        shot("great-half");
        use(minecraft, middle);
        shot("great-touch");
        for (int[] size : SIZES) {
            scene(minecraft, middle, "great", size, 1.0D);
            if (size != SIZES[0]) {
                run(4, () -> ((Button) widget(minecraft, "screen.mathmod.ritual_scene.formula")).onPress());
            }
            run(4, () -> ((RitualSceneScreen) minecraft.screen).choose(guide.corner(1)));
            shot("scenes-great-corner-" + size[0]);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
            shot("scenes-great-function-" + size[0]);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).read(false));
            run(4, () -> ((RitualSceneScreen) minecraft.screen).enter(Role.CORNER));
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen screen && !screen.shows(middle) && waited > 15);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).toLink(Role.WHOLE));
            shot("scenes-great-inside-" + size[0]);
            close(minecraft);
        }
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            drawn(level, west, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.CREATURES, 0), new Mark(Spot.CENTER, Sign.RESISTANCE, 0), null, null));
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).setGreat(new GreatFigure(guide.shape(), guide.first(), Set.of(0, 1, 2, 3)));
        });
        scene(minecraft, middle, "great-wrong", SIZES[0], 1.0D);
        close(minecraft);
        arc(minecraft, middle);
        server(minecraft, player -> BlockPos.betweenClosed(middle.offset(-22, 0, -22), middle.offset(22, 12, 22)).forEach(pos -> player.serverLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())));
    }

    /** The circle over the middle: what the compass aims at, its guide with some blocks, half an arc, a whole one, and the shell that it makes. */
    private static void arc(Minecraft minecraft, BlockPos middle) {
        GreatProfile circle = new GreatProfile(true, 5);
        Vec3 before = new Vec3(0.0D, 3.0D, 14.0D);
        stand(minecraft, middle.getCenter().add(before), 180.0F, -22.0F);
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, laid(ModItems.DRAWING_COMPASS.get(), middle, Spot.CENTER)));
        run(12, () -> { });
        shot("arc-aim");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).setProfile(circle);
            circle.cells(GreatProfile.Drawn.FIRST).stream().filter(cell -> cell.up() < 6).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, circle, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
        });
        stand(minecraft, middle.getCenter().add(before), 180.0F, -6.0F);
        shot("arc-guide");
        scene(minecraft, middle, "arc-guide", SIZES[0], 1.0D);
        close(minecraft);
        for (GreatProfile.Drawn part : new GreatProfile.Drawn[]{GreatProfile.Drawn.FIRST, GreatProfile.Drawn.ALL}) {
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
                anchor.undoArc();
                circle.cells(part).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, circle, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
                GreatArcs.fuse(level, anchor, part, player);
            });
            shot("arc-" + part.name().toLowerCase(Locale.ROOT));
        }
        for (int[] size : SIZES) {
            scene(minecraft, middle, "arc", size, 1.0D);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(9.0D, 4.0D, 13.0D), 145.0F, -8.0F);
        shot("arc-side");
        STEPS.add(() -> {
            ShellRehearsal.start(minecraft.level, middle, GreatShell.of(circle.with(GreatProfile.Drawn.ALL), new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -15))));
            return true;
        });
        run(20, () -> { });
        shot("arc-turns");
        stand(minecraft, middle.getCenter().add(60.0D, 45.0D, 130.0D), 155.0F, 18.0F);
        STEPS.add(() -> waited > 60);
        shot("arc-shell");
        // On the ground of the flat world, near -60, for the line of chalk where the shell cuts it.
        BlockPos field = new BlockPos(0, 0, 200);
        stand(minecraft, new Vec3(0.5D, 7.0D, 100.5D), 0.0F, 38.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(field.offset(0, 0, 75)) && waited > 60);
        STEPS.add(() -> {
            BlockPos ground = minecraft.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, field);
            ShellRehearsal.start(minecraft.level, ground, GreatShell.of(circle.with(GreatProfile.Drawn.ALL), new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12))));
            return true;
        });
        STEPS.add(() -> waited > 130);
        shot("arc-ground");
        run(1, ShellRehearsal::stop);
    }

    /** A Roll that somebody signs, and a Ward on the ground of the flat world: ready, forming, in force, at rest, without payment and broken. */
    private static void ward(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        // The ground of this world, where nothing else was built.
        int y = -60;
        BlockPos middle = new BlockPos(0, y, 260);
        GreatFigure figure = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2, 3));
        GreatProfile circle = new GreatProfile(true, 3);
        BlockPos roll = GreatFigures.place(middle, figure, 0);
        BlockPos state = GreatFigures.place(middle, figure, 1);
        BlockPos store = GreatFigures.place(middle, figure, 3);
        Vec3 near = middle.getCenter().add(0.0D, 7.0D, -26.0D);
        resize(minecraft, SIZES[0]);
        stand(minecraft, near, 0.0F, 20.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 50)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            BlockPos.betweenClosed(middle.offset(-18, -1, -18), middle.offset(18, -1, 18)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            drawn(level, roll, ring(3.0D));
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 32));
        });
        stand(minecraft, roll.getCenter().add(0.0D, 2.0D, -3.5D), 0.0F, 50.0F);
        server(minecraft, player -> player.serverLevel().getBlockState(roll).useItemOn(player.getMainHandItem(), player.serverLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(roll), Direction.UP, roll, false)));
        run(12, () -> hoverWidget(minecraft, Sign.ROLL.translationKey()));
        shot("ward-palette");
        close(minecraft);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            drawn(player.serverLevel(), roll, Lessons.of("roll").steps().getLast().after());
        });
        use(minecraft, roll);
        shot("ward-roll-signed");
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(roll);
            anchor.setRoll(anchor.roll().signed(new UUID(0L, 7L), "Hipatia").signed(new UUID(0L, 8L), "Ramanujan"));
        });
        for (int[] size : SIZES) {
            wardScene(minecraft, roll, "ward-roll", size);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            drawn(level, state, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.SELF, 0), new Mark(Spot.CENTER, Sign.SWIFTNESS, 0), null, null));
            level.setBlockAndUpdate(store, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(store)).add(12);
            drawn(level, middle, ChalkDrawing.EMPTY);
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            anchor.setGreat(figure);
            anchor.setProfile(circle);
            circle.cells().forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, circle, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            GreatArcs.fuse(level, anchor, GreatProfile.Drawn.ALL, player);
        });
        wardScene(minecraft, middle, "ward-ready", SIZES[0]);
        stand(minecraft, near, 0.0F, 20.0F);
        use(minecraft, middle, 2);
        STEPS.add(() -> waited > 25);
        shot("ward-turns");
        STEPS.add(() -> waited > 50);
        shot("ward-grows");
        Vec3 above = middle.getCenter().add(0.0D, 28.0D, 0.0D);
        stand(minecraft, above, 0.0F, 48.0F);
        STEPS.add(() -> waited > 140);
        shot("ward-in-force");
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "ward-in-force", size);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(0.0D, 12.0D, -60.0D), 0.0F, 14.0F);
        STEPS.add(() -> waited > 40);
        shot("ward-rests");
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
            ((RemainderCisternBlockEntity) player.serverLevel().getBlockEntity(store)).take(11);
            CompoundTag late = anchor.ward().save();
            late.putInt("paid", 0);
            anchor.ward().load(late);
        });
        stand(minecraft, above, 0.0F, 48.0F);
        STEPS.add(() -> waited > 60);
        shot("ward-unpaid");
        wardScene(minecraft, middle, "ward-unpaid", SIZES[0]);
        server(minecraft, player -> {
            ((RemainderCisternBlockEntity) player.serverLevel().getBlockEntity(store)).add(5);
            player.serverLevel().setBlockAndUpdate(roll, Blocks.AIR.defaultBlockState());
        });
        STEPS.add(() -> waited > 30);
        wardScene(minecraft, middle, "ward-broken", SIZES[0]);
        for (Lesson lesson : List.of(Lessons.of("roll"), Lessons.of("ward"))) {
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + "-" + (step + 1));
            }
            run(2, () -> ((GuideScreen) minecraft.screen).list());
            shot("guide-topics-" + lesson.id());
            close(minecraft);
        }
    }

    /** A Chamber on its way from the ruler to a full one, sealed and locked, and then the Nexus with that Chamber on a corner. */
    /** The outline that the ruler puts together: its first corner, a cone, a side that the compass bends, what stands, and the shell of a Ward. */
    private static void outline(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(0, -60, 330);
        GreatFigure figure = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2, 3));
        GreatProfile first = GreatProfile.free(true, new Outline(List.of(new Outline.Corner(0, 1, 0), new Outline.Corner(5, 1, 0)), true));
        GreatProfile cone = GreatProfile.free(true, new Outline(List.of(new Outline.Corner(0, 1, 0), new Outline.Corner(5, 1, 0), new Outline.Corner(0, 7, 0)), false));
        GreatProfile bell = GreatProfile.free(true, new Outline(List.of(new Outline.Corner(0, 1, 0), new Outline.Corner(5, 1, 0), new Outline.Corner(0, 7, -3)), false));
        Vec3 before = middle.getCenter().add(0.0D, 2.0D, -11.0D);
        resize(minecraft, SIZES[0]);
        stand(minecraft, before, 0.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-18, -1, -18), middle.offset(18, -1, 18)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).setGreat(figure);
        });
        outlineAim(minecraft, middle, before, null, ModItems.RULER.get(), new Vec3(-5.0D, 1.0D, 0.0D), "outline-first");
        outlineAim(minecraft, middle, before, first, ModItems.RULER.get(), new Vec3(0.0D, 7.0D, 0.0D), "outline-cone");
        outlineAim(minecraft, middle, before, cone, ModItems.DRAWING_COMPASS.get(), new Vec3(-2.0D, 3.0D, 0.0D), "outline-bend");
        for (GreatProfile profile : List.of(bell, cone)) {
            String name = profile == bell ? "outline-bell" : "outline-stands";
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                player.getInventory().clearContent();
                RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
                anchor.undoArc();
                BlockPos.betweenClosed(middle.offset(-6, 1, 0), middle.offset(6, 9, 0)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
                anchor.setProfile(profile);
                GreatProfile.Drawn part = profile == bell ? GreatProfile.Drawn.ALL : GreatProfile.Drawn.FIRST;
                profile.cells(part).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, profile, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
                GreatArcs.fuse(level, anchor, part, player);
            });
            stand(minecraft, before, 0.0F, -6.0F);
            shot(name);
        }
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "outline", size);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        actingWords(minecraft, middle, "outline");
        stand(minecraft, middle.getCenter().add(-60.0D, 40.0D, -95.0D), -32.0F, 14.0F);
        STEPS.add(() -> {
            ShellRehearsal.start(minecraft.level, middle, GreatShell.of(cone.with(GreatProfile.Drawn.FIRST), figure));
            return true;
        });
        STEPS.add(() -> waited > 60);
        shot("outline-turns");
        STEPS.add(() -> waited > 160);
        shot("outline-shell");
        run(1, ShellRehearsal::stop);
        Lesson lesson = Lessons.of("outline");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "outline-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** An icosahedron of chalk with corners of diamond, as blocks and as one piece, from far and from near. */
    /** The guide of a ruler in the air: an aim at the floor, a row that lacks bars, one with a stone in the way, a short one, and the tooltip. */
    private static void rows(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(64, -60, 480);
        BlockPos low = middle.above();
        BlockPos east = middle.offset(-6, 7, 0);
        BlockPos top = middle.offset(0, 13, 0);
        List<BlockPos> nodes = List.of(low, east, top, middle.offset(6, 7, 0), middle.offset(0, 7, -6), middle.offset(0, 7, 6), middle.offset(3, 1, 0));
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(-3.0D, 3.0D, -12.0D), 0.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 30)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-9, -1, -9), middle.offset(9, -1, 9)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            nodes.forEach(node -> level.setBlockAndUpdate(node, ModBlocks.CHALK_NODE.get().defaultBlockState()));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RULER.get()));
        });
        layRuler(minecraft, low);
        stand(minecraft, middle.getCenter().add(-4.0D, -0.5D, -5.0D), 0.0F, 42.0F);
        shot("rows-aim");
        stand(minecraft, middle.getCenter().add(-3.0D, 3.0D, -12.0D), 0.0F, 0.0F);
        layRuler(minecraft, east);
        shot("rows-guide");
        server(minecraft, player -> {
            player.getInventory().setItem(20, player.getMainHandItem().copy());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK_BAR.get(), 32));
            List<Node> row = Node.between(new Node(0, 1, 0), new Node(-6, 7, 0));
            player.serverLevel().setBlockAndUpdate(SolidPieces.place(middle, row.get(0)), ModBlocks.CHALK_BAR.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(SolidPieces.place(middle, row.get(1)), ModBlocks.CHALK_BAR.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(SolidPieces.place(middle, row.get(3)), Blocks.STONE.defaultBlockState());
        });
        STEPS.add(() -> waited > 20);
        shot("rows-blocked");
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RULER.get())));
        layRuler(minecraft, low);
        layRuler(minecraft, middle.offset(3, 1, 0));
        shot("rows-short");
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.RULER.get()));
        });
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
        });
        shot("rows-tooltip");
        close(minecraft);
    }

    /** The form of a passage over an empty Anchor: whole, half built, and twice as large. Then an arc with its figure, and the words. */
    private static void plans(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(160, -60, 480);
        List<Node> nodes = List.of(new Node(0, 1, 0), new Node(0, 13, 0), new Node(0, 7, -6), new Node(6, 7, 0), new Node(0, 7, 6), new Node(-6, 7, 0));
        List<com.mathmod.solid.Edge> edges = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            edges.add(new com.mathmod.solid.Edge(nodes.get(2 + i), nodes.get(0)));
            edges.add(new com.mathmod.solid.Edge(nodes.get(2 + i), nodes.get(1)));
            edges.add(new com.mathmod.solid.Edge(nodes.get(2 + i), nodes.get(2 + (i + 1) % 4)));
        }
        com.mathmod.structure.Blueprint passage = new com.mathmod.structure.Blueprint(nodes, edges, Optional.empty(), Optional.empty());
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(-4.0D, 5.0D, -15.0D), -12.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 30)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-9, -1, -9), middle.offset(9, -1, 9)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, plan(passage));
        });
        usePlan(minecraft, middle);
        shot("plans-guide");
        server(minecraft, player -> {
            player.getInventory().setItem(20, player.getMainHandItem().copy());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK_BAR.get(), 32));
            nodes.forEach(node -> player.serverLevel().setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
            edges.subList(0, 5).forEach(edge -> edge.row().forEach(bar -> player.serverLevel().setBlockAndUpdate(SolidPieces.place(middle, bar), ModBlocks.CHALK_BAR.get().defaultBlockState())));
            player.serverLevel().setBlockAndUpdate(SolidPieces.place(middle, edges.get(8).row().get(2)), Blocks.STONE.defaultBlockState());
        });
        STEPS.add(() -> waited > 20);
        shot("plans-built");
        openAgain(minecraft);
        STEPS.add(() -> minecraft.level != null && minecraft.player != null && minecraft.screen == null && minecraft.level.hasChunkAt(middle.offset(0, 0, 30)) && waited > 200);
        shot("plans-built-opened-again");
        BlockPos other = middle.offset(48, 0, 0);
        stand(minecraft, other.getCenter().add(-6.0D, 8.0D, -28.0D), -10.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(other.offset(0, 0, 20)) && waited > 40);
        server(minecraft, player -> {
            player.serverLevel().setBlockAndUpdate(other, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            ItemStack large = plan(passage);
            large.set(ModDataComponents.BLUEPRINT_GUIDE.get(), new com.mathmod.item.BlueprintGuide(Optional.empty(), 0, 2));
            player.setItemInHand(InteractionHand.MAIN_HAND, large);
        });
        usePlan(minecraft, other);
        shot("plans-large");
        BlockPos figure = middle.offset(0, 0, 60);
        stand(minecraft, figure.getCenter().add(-9.0D, 9.0D, -19.0D), -25.0F, 25.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(figure.offset(0, 0, 20)) && waited > 40);
        server(minecraft, player -> {
            player.serverLevel().setBlockAndUpdate(figure, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, plan(com.mathmod.structure.Blueprint.of(new GreatProfile(true, 4), Optional.of(new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12))))));
        });
        usePlan(minecraft, figure);
        shot("plans-figure");
        for (int slot = 0; slot < 2; slot++) {
            boolean blank = slot == 1;
            server(minecraft, player -> {
                ItemStack shown = blank ? new ItemStack(ModItems.RITUAL_SHEET.get()) : player.getMainHandItem().copy();
                player.getInventory().clearContent();
                player.getInventory().setItem(0, shown);
            });
            run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            run(6, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
            });
            shot("plans-tooltip-" + (blank ? "blank" : "figure"));
            close(minecraft);
        }
    }

    /** Closes the world, which saves it, and opens it from the disk. */
    private static void openAgain(Minecraft minecraft) {
        String[] name = new String[1];
        run(4, () -> {
            name[0] = minecraft.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).normalize().getFileName().toString();
            minecraft.level.disconnect();
            minecraft.disconnect(new net.minecraft.client.gui.screens.TitleScreen());
        });
        run(20, () -> minecraft.createWorldOpenFlows().openWorld(name[0], () -> {
        }));
    }

    /** The rehearsal of a cube with sides of seven blocks, the cube half built before and after the world was closed, and the lesson. */
    private static void plotter(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(320, -60, 480);
        BlockPos work = middle.offset(6, 0, 6);
        List<Node> nodes = new ArrayList<>();
        List<com.mathmod.solid.Edge> edges = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            nodes.add(new Node((i & 1) * 6 - 3, 2 + (i >> 1 & 1) * 6, (i >> 2) * 6 - 3));
        }
        for (int i = 0; i < 8; i++) {
            for (int bit = 1; bit < 8; bit *= 2) {
                if ((i & bit) == 0) {
                    edges.add(new com.mathmod.solid.Edge(nodes.get(i), nodes.get(i | bit)));
                }
            }
        }
        com.mathmod.structure.Blueprint cube = new com.mathmod.structure.Blueprint(nodes, edges, Optional.empty(), Optional.empty());
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(-7.0D, 5.0D, -9.0D), -38.0F, 8.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 30)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-3, -1, -3), middle.offset(12, -1, 12)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            level.setBlockAndUpdate(work, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            for (int i = 1; i <= 9; i++) {
                level.setBlockAndUpdate(middle.offset(i, 0, 0), ModBlocks.CHALK_BAR.get().defaultBlockState());
                level.setBlockAndUpdate(middle.offset(0, 0, i), ModBlocks.CHALK_BAR.get().defaultBlockState());
                level.setBlockAndUpdate(middle.above(i), ModBlocks.CHALK_BAR.get().defaultBlockState());
            }
            level.setBlockAndUpdate(middle.west(), Blocks.CHEST.defaultBlockState());
            net.minecraft.world.level.block.entity.ChestBlockEntity chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(middle.west());
            chest.setItem(0, new ItemStack(ModItems.CHALK_BAR.get(), 36));
            chest.setItem(1, new ItemStack(ModBlocks.CHALK_NODE.get(), 4));
            chest.setItem(2, new ItemStack(Items.AMETHYST_BLOCK, 4));
            player.setItemInHand(InteractionHand.MAIN_HAND, plan(cube));
        });
        usePlan(minecraft, work);
        usePlan(minecraft, middle);
        shot("plotter-rehearsal");
        server(minecraft, player -> tell(player, middle));
        STEPS.add(() -> waited > 10);
        shot("plotter-lacking");
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getAbilities().instabuild = false;
            // What is learned is kept with the world, unlike an option that nobody wrote to its file.
            com.mathmod.knowledge.Experiments.note(player, com.mathmod.structure.Likeness.of(cube));
            com.mathmod.knowledge.Experiments.note(player, com.mathmod.structure.Likeness.of(cube.larger(2)));
            player.serverLevel().setBlockAndUpdate(middle.offset(-1, 0, -2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) player.serverLevel().getBlockEntity(middle.offset(-1, 0, -2))).add(20);
        });
        STEPS.add(() -> waited > 10);
        shot("plotter-scale");
        server(minecraft, player -> tell(player, middle));
        STEPS.add(() -> waited > 160);
        shot("plotter-waits");
        openAgain(minecraft);
        STEPS.add(() -> minecraft.level != null && minecraft.player != null && minecraft.screen == null && minecraft.level.hasChunkAt(middle.offset(0, 0, 30)) && waited > 200);
        shot("plotter-opened-again");
        server(minecraft, player -> ((net.minecraft.world.level.block.entity.ChestBlockEntity) player.serverLevel().getBlockEntity(middle.west())).setItem(3, new ItemStack(ModItems.CHALK_BAR.get(), 30)));
        STEPS.add(() -> waited > 200);
        shot("plotter-done");
        server(minecraft, player -> player.getAbilities().instabuild = true);
        Lesson lesson = Lessons.of("plotter");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 0.6D, "plotter-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A Builder's hand on a cube of a plan, on a great arc and in the bag of somebody who has not earned it, and its lesson. */
    private static void builder(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(416, -60, 480);
        com.mathmod.great.GreatProfile arc = new com.mathmod.great.GreatProfile(true, 8);
        List<Node> nodes = new ArrayList<>();
        List<com.mathmod.solid.Edge> edges = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            nodes.add(new Node((i & 1) * 6 - 3, 2 + (i >> 1 & 1) * 6, (i >> 2) * 6 - 3));
        }
        for (int i = 0; i < 8; i++) {
            for (int bit = 1; bit < 8; bit *= 2) {
                if ((i & bit) == 0) {
                    edges.add(new com.mathmod.solid.Edge(nodes.get(i), nodes.get(i | bit)));
                }
            }
        }
        com.mathmod.structure.Blueprint cube = new com.mathmod.structure.Blueprint(nodes, edges, Optional.empty(), Optional.empty());
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(-5.0D, -0.5D, -10.0D), -26.0F, -14.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 30)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            player.getAbilities().instabuild = false;
            BlockPos.betweenClosed(middle.offset(-12, -1, -12), middle.offset(12, -1, 12)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, plan(cube));
        });
        usePlan(minecraft, middle);
        server(minecraft, player -> {
            player.getInventory().setItem(20, player.getMainHandItem().copy());
            player.getInventory().setItem(21, new ItemStack(ModItems.CHALK_BAR.get(), 12));
            player.getInventory().setItem(22, new ItemStack(ModBlocks.CHALK_NODE.get(), 8));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BUILDERS_HAND.get()));
            player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        });
        STEPS.add(() -> waited > 20);
        shot("builder-lacking");
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, com.mathmod.knowledge.Helpers::finishedWork);
        STEPS.add(() -> waited > 20);
        shot("builder-earned");
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        for (int i = 0; i < 3; i++) {
            Node aimed = edges.get(new int[]{1, 0, 5}[i]).row().get(2);
            lookAt(minecraft, com.mathmod.block.SolidPieces.place(middle, aimed));
            shot("builder-aim-" + (i + 1));
            server(minecraft, 20, player -> player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND));
            STEPS.add(() -> waited > 20);
            shot("builder-plan-" + (i + 1));
        }
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            BlockPos.betweenClosed(middle.offset(-4, 1, -4), middle.offset(4, 10, 4)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BUILDERS_HAND.get()));
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Blocks.STONE_BRICKS, 40));
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            anchor.setGreat(new com.mathmod.great.GreatFigure(new com.mathmod.drawing.Shape(4, 1), new DrawnPixels.Cell(0, -12)));
            anchor.setProfile(arc);
        });
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        List<BlockPos> places = arc.cells().stream().map(cell -> com.mathmod.block.GreatArcs.place(middle, arc, cell)).toList();
        BlockPos top = places.stream().max(java.util.Comparator.comparingInt(BlockPos::getY)).orElseThrow();
        stand(minecraft, middle.getCenter().add(-3.0D, -0.5D, -17.0D), -10.0F, -18.0F);
        lookAt(minecraft, top);
        STEPS.add(() -> waited > 10);
        shot("builder-arc");
        server(minecraft, player -> player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND));
        STEPS.add(() -> waited > 50);
        shot("builder-arc-filled");
        Lesson lesson = Lessons.of("builder");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            run(6, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
            });
            shot("builder-tooltip-" + size[0]);
            close(minecraft);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "builder-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        server(minecraft, player -> player.getAbilities().instabuild = true);
        resize(minecraft, SIZES[0]);
    }

    /** Turns the head of the player of this client, and the one of the server with it. */
    private static void lookAt(Minecraft minecraft, BlockPos pos) {
        run(4, () -> minecraft.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, pos.getCenter()));
        STEPS.add(() -> waited > 10);
    }

    /** What a touch with an empty hand says. */
    private static void tell(ServerPlayer player, BlockPos pos) {
        player.sendSystemMessage(com.mathmod.program.ProgramMessageComponents.executionResult(((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(pos)).execute(player.serverLevel(), player)));
    }

    private static ItemStack plan(com.mathmod.structure.Blueprint form) {
        ItemStack sheet = new ItemStack(ModItems.RITUAL_SHEET.get());
        sheet.set(ModDataComponents.BLUEPRINT.get(), net.minecraft.world.item.component.CustomData.of(com.mathmod.item.BlueprintSheets.save(form)));
        return sheet;
    }

    private static void usePlan(Minecraft minecraft, BlockPos anchor) {
        server(minecraft, 20, player -> player.getMainHandItem().onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(anchor.getCenter(), Direction.NORTH, anchor, false))));
        STEPS.add(() -> waited > 20);
    }

    private static void layRuler(Minecraft minecraft, BlockPos node) {
        run(10, () -> { });
        server(minecraft, 20, player -> player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(node.getCenter(), Direction.NORTH, node, false))));
    }

    private static void solid(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(0, -60, 480);
        List<Node> nodes = new ArrayList<>();
        for (int one = -5; one <= 5; one += 10) {
            for (int other = -8; other <= 8; other += 16) {
                nodes.addAll(List.of(new Node(0, 12 + one, other), new Node(one, 12 + other, 0), new Node(other, 12, one)));
            }
        }
        Set<Node> bars = new HashSet<>();
        nodes.forEach(from -> nodes.stream().filter(to -> !to.equals(from) && from.to(to).length() < 11.0D).forEach(to -> bars.addAll(Node.between(from, to))));
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(0.0D, 6.0D, -24.0D), 0.0F, -10.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            bars.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
            nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), (node.y() == 20 ? Blocks.DIAMOND_BLOCK : ModBlocks.CHALK_NODE.get()).defaultBlockState()));
        });
        STEPS.add(() -> waited > 20);
        shot("solid-blocks");
        server(minecraft, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PLUMB.get()));
            player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(middle.getCenter(), Direction.UP, middle, false));
        });
        STEPS.add(() -> waited > 20);
        shot("solid-piece");
        stand(minecraft, middle.getCenter().add(-3.0D, 17.0D, -9.0D), -20.0F, -5.0F);
        STEPS.add(() -> waited > 20);
        shot("solid-near");
        server(minecraft, player -> {
            BlockPos node = SolidPieces.place(middle, nodes.iterator().next());
            player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(node.getCenter(), Direction.UP, node, false));
        });
        STEPS.add(() -> waited > 10);
        shot("solid-strength");
        lighthouse(minecraft);
    }

    /** A hexagon over a circle: its symbols, the window, the words, the sheet that comes out, and the lesson. */
    private static void rewrites(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(0, -60, 640);
        Lesson lesson = Lessons.of("rewrites");
        List<Node> nodes = List.of(new Node(-6, 5, 0), new Node(-3, 5, -5), new Node(3, 5, -5), new Node(6, 5, 0), new Node(3, 5, 5), new Node(-3, 5, 5));
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(0.0D, 6.0D, -11.0D), 0.0F, 24.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-9, -1, -9), middle.offset(9, -1, 9)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            drawn(level, middle, lesson.steps().getLast().after());
            for (int i = 0; i < nodes.size(); i++) {
                Node.between(nodes.get(i), nodes.get((i + 1) % nodes.size())).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
            }
            nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_WAY, 0));
            anchor.writeNode(nodes.get(3), new Mark(Spot.CENTER, Sign.AWAY, 0));
            anchor.writeNode(nodes.get(1), new Mark(Spot.CENTER, Sign.PART_STRENGTH, 0));
            anchor.writeNode(nodes.get(4), new Mark(Spot.CENTER, Sign.AMOUNT, 7));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get()));
        });
        STEPS.add(() -> waited > 20);
        shot("rewrites-piece");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            for (int node = 3; node < 5; node++) {
                BlockPos at = SolidPieces.place(middle, nodes.get(node));
                run(4, () -> NodeSignScreen.open(at));
                shot("rewrites-window-" + size[0] + "-" + node);
                close(minecraft);
            }
        }
        resize(minecraft, SIZES[0]);
        actingWords(minecraft, middle, "rewrites");
        close(minecraft);
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        stand(minecraft, middle.getCenter().add(0.0D, 6.0D, -11.0D), 0.0F, 24.0F);
        server(minecraft, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get(), 2));
            player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(middle.getCenter(), Direction.UP, middle, false));
        });
        STEPS.add(() -> waited > 10);
        shot("rewrites-sheet");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 0.6D, "rewrites-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A stone floor under two pieces with *itself*, as it is when the work is done, the window, the words and the lesson. */
    private static void itself(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        Lesson lesson = Lessons.of("itself");
        List<Node> eight = List.of(new Node(-6, 4, -6), new Node(0, 4, -6), new Node(6, 4, -6), new Node(6, 4, 0), new Node(6, 4, 6), new Node(0, 4, 6), new Node(-6, 4, 6), new Node(-6, 4, 0));
        List<Node> four = List.of(new Node(-6, 4, -6), new Node(6, 4, -6), new Node(6, 4, 6), new Node(-6, 4, 6));
        resize(minecraft, SIZES[0]);
        for (boolean thirds : new boolean[] {true, false}) {
            BlockPos middle = new BlockPos(0, -60, thirds ? 720 : 800);
            List<Node> nodes = thirds ? eight : four;
            stand(minecraft, middle.getCenter().add(0.0D, 26.0D, -18.0D), 0.0F, 58.0F);
            STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                player.getInventory().clearContent();
                BlockPos.betweenClosed(middle.offset(-17, -1, -17), middle.offset(17, -1, 17)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState()));
                drawn(level, middle, lesson.steps().getLast().after());
                level.setBlockAndUpdate(middle.east(), Blocks.STONECUTTER.defaultBlockState());
                level.setBlockAndUpdate(middle.below(), Blocks.BARREL.defaultBlockState());
                level.setBlockAndUpdate(middle.below(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
                ((RemainderCisternBlockEntity) level.getBlockEntity(middle.below(2))).add(64);
                for (int i = 0; i < nodes.size(); i++) {
                    Node.between(nodes.get(i), nodes.get((i + 1) % nodes.size())).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
                }
                nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
                RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
                SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
                nodes.subList(0, thirds ? 8 : 3).forEach(node -> anchor.writeNode(node, new Mark(Spot.CENTER, Sign.ITSELF, thirds ? 3 : 0)));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get()));
                anchor.execute(level, player);
            });
            STEPS.add(() -> waited > 60);
            shot("itself-chat-" + (thirds ? "thirds" : "halves"));
            server(minecraft, player -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle)).execute(player.serverLevel(), player));
            server(minecraft, player -> {
                RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
                for (int beat = 0; beat < 200 && anchor.ground().digs(); beat++) {
                    anchor.beat(player.serverLevel());
                }
            });
            STEPS.add(() -> waited > 20);
            run(4, () -> minecraft.gui.getChat().clearMessages(false));
            shot("itself-" + (thirds ? "thirds" : "halves"));
            if (thirds) {
                for (int[] size : SIZES) {
                    resize(minecraft, size);
                    run(4, () -> NodeSignScreen.open(SolidPieces.place(middle, nodes.getFirst())));
                    shot("itself-window-" + size[0]);
                    close(minecraft);
                }
                resize(minecraft, SIZES[0]);
            }
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 0.6D, "itself-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A Lathe under two pieces in the air: what goes up, and what the Anchor says of it before. */
    private static Cipher lifting(String name, Sign way) {
        return new Cipher(name, name, "Ada", Optional.empty(), List.of(), new ChalkFunction(List.of(new Phrase(Phrase.Kind.PUSH, Spot.CENTER,
                List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0), new Phrase.Answer.Symbol(way, 0), new Phrase.Answer.Symbol(Sign.IMPULSE, 6)), null)), List.of(), 5.0D, 0.0D, Optional.empty()));
    }

    /** A cube with the same magic on each node, then with another one on one of them. */
    private static void solidChoir(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        BlockPos middle = new BlockPos(0, -60, 1200);
        List<Node> nodes = new ArrayList<>();
        for (int bits = 0; bits < 8; bits++) {
            nodes.add(new Node((bits & 1) * 8 - 4, 3 + (bits >> 1 & 1) * 8, (bits >> 2 & 1) * 8 - 4));
        }
        stand(minecraft, middle.getCenter().add(0.5D, 5.0D, -17.0D), 0.0F, 8.0F);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            BlockPos.betweenClosed(middle.offset(-10, -1, -10), middle.offset(10, -1, 10)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            for (int bits = 0; bits < 8; bits++) {
                for (int bit = 1; bit < 8; bit *= 2) {
                    if ((bits & bit) == 0) {
                        Node.between(nodes.get(bits), nodes.get(bits | bit)).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
                    }
                }
            }
            nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
            nodes.forEach(node -> {
                anchor.writeNode(node, new Mark(Spot.CENTER, Sign.CIPHER, 0, CipherText.of(lifting("Erguer", Sign.UP))));
                Pig pig = EntityType.PIG.create(level);
                pig.setNoAi(true);
                pig.moveTo(middle.getX() + node.x() * 0.8D + 0.5D, middle.getY(), middle.getZ() + node.z() * 0.8D + 0.5D);
                level.addFreshEntity(pig);
            });
            RuneAnchorBlock.describe(player, anchor).forEach(player::sendSystemMessage);
        });
        run(20, () -> { });
        shot("solidchoir-alike");
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
            anchor.writeNode(nodes.getFirst(), new Mark(Spot.CENTER, Sign.CIPHER, 0, CipherText.of(lifting("Afastar", Sign.AWAY))));
            RuneAnchorBlock.describe(player, anchor).forEach(player::sendSystemMessage);
        });
        run(20, () -> { });
        shot("solidchoir-split");
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            player.serverLevel().getEntitiesOfClass(Pig.class, new net.minecraft.world.phys.AABB(middle).inflate(16.0D)).forEach(Pig::discard);
            player.setGameMode(GameType.SURVIVAL);
        });
    }

    /** A frame with eight alike magics that loses a bar, and the same one mended. */
    private static void solidRing(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        BlockPos middle = new BlockPos(0, -60, 1300);
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            int half = i < 8 ? 9 : 4;
            nodes.add(new Node(i % 4 == 0 || i % 4 == 3 ? -half : half, i / 4 == 1 || i / 4 == 2 ? 10 : 4, i % 4 < 2 ? -half : half));
        }
        BlockPos gap = SolidPieces.place(middle, Node.between(nodes.get(0), nodes.get(1)).getFirst());
        stand(minecraft, middle.getCenter().add(0.5D, 11.0D, -25.0D), 0.0F, 18.0F);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            BlockPos.betweenClosed(middle.offset(-14, -1, -14), middle.offset(14, -1, 14)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            for (int i = 0; i < 16; i++) {
                Node.between(nodes.get(i), nodes.get(i / 4 * 4 + (i + 1) % 4)).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
                Node.between(nodes.get(i), nodes.get((i + 4) % 16)).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
            }
            nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
            nodes.subList(0, 8).forEach(node -> anchor.writeNode(node, new Mark(Spot.CENTER, Sign.CIPHER, 0, CipherText.of(lifting("Erguer", Sign.UP)))));
            level.destroyBlock(gap, false);
            RuneAnchorBlock.describe(player, anchor).forEach(player::sendSystemMessage);
        });
        run(20, () -> { });
        shot("solidring-hurt");
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            level.setBlockAndUpdate(gap, ModBlocks.CHALK_BAR.get().defaultBlockState());
            SolidPieces.mend(level, anchor, player);
            RuneAnchorBlock.describe(player, anchor).forEach(player::sendSystemMessage);
        });
        run(20, () -> { });
        shot("solidring-mended");
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> player.setGameMode(GameType.SURVIVAL));
    }

    private static void fractals(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        for (boolean sponge : new boolean[]{true, false}) {
            BlockPos middle = new BlockPos(0, -60, sponge ? 1000 : 1100);
            int low = sponge ? 32 : 36;
            List<Node> nodes = new ArrayList<>();
            Set<Node> bars = new HashSet<>();
            if (sponge) {
                for (int i = 0; i < 27; i++) {
                    Node node = new Node(6 * (i % 3) - 6, low + 6 * (i / 9), 6 * (i / 3 % 3) - 6);
                    if ((i % 3 == 1 ? 1 : 0) + (i / 3 % 3 == 1 ? 1 : 0) + (i / 9 == 1 ? 1 : 0) < 2) {
                        nodes.add(node);
                    }
                }
                nodes.forEach(one -> nodes.stream().filter(other -> Math.abs(one.x() - other.x()) + Math.abs(one.y() - other.y()) + Math.abs(one.z() - other.z()) == 6)
                        .forEach(other -> bars.addAll(Node.between(one, other))));
            } else {
                nodes.addAll(List.of(new Node(-6, low, -6), new Node(6, low, -6), new Node(6, low, 6), new Node(-6, low, 6), new Node(0, low + 10, 0)));
                for (int i = 0; i < 4; i++) {
                    bars.addAll(Node.between(nodes.get(i), nodes.get((i + 1) % 4)));
                    bars.addAll(Node.between(nodes.get(i), nodes.get(4)));
                }
            }
            stand(minecraft, middle.getCenter().add(30.0D, 24.0D, -34.0D), 41.0F, 18.0F);
            STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                BlockPos.betweenClosed(middle.offset(-18, -1, -18), middle.offset(18, -1, 18)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
                bench(level, middle);
                BlockPos.betweenClosed(middle.offset(0, 1, -4), middle.offset(0, 8, 4)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
                BlockPos.betweenClosed(middle.offset(0, 1, -4), middle.offset(0, sponge ? 7 : 5, 0)).forEach(pos -> level.setBlockAndUpdate(pos, (sponge ? Blocks.PRISMARINE_BRICKS : Blocks.CUT_SANDSTONE).defaultBlockState()));
                double corner = sponge ? 3.0D : 5.0D;
                drawn(level, middle, ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(corner, -corner), false, ChalkColor.WHITE).drawing());
                bars.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
                nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
                RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
                SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
                nodes.forEach(node -> anchor.writeNode(node, new Mark(Spot.CENTER, Sign.ITSELF, sponge ? 3 : 0)));
                RuneAnchorBlock.describe(player, anchor).forEach(player::sendSystemMessage);
            });
            run(20, () -> { });
            shot("fractals-words-" + (sponge ? "sponge" : "pyramid"));
            server(minecraft, player -> {
                RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
                anchor.execute(player.serverLevel(), player);
                for (int beat = 0; beat < 400 && anchor.lathe().turns(); beat++) {
                    anchor.beat(player.serverLevel());
                }
            });
            run(60, () -> minecraft.gui.getChat().clearMessages(false));
            run(5, () -> minecraft.options.hideGui = true);
            shot("fractals-" + (sponge ? "sponge" : "pyramid"));
            run(5, () -> minecraft.options.hideGui = false);
        }
        server(minecraft, player -> player.setGameMode(GameType.SURVIVAL));
    }

    /** Two octahedra, one of them in the Nether, a walk from there, the words and the lesson. */
    private static void doorway(Minecraft minecraft) {
        BlockPos here = new BlockPos(0, -60, 880);
        BlockPos there = new BlockPos(0, 200, 24);
        Lesson lesson = Lessons.of("doorway");
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        stand(minecraft, here.getCenter().add(0.0D, 4.0D, -17.0D), 0.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(here.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> octahedron(player, here, Blocks.DEEPSLATE_TILES));
        STEPS.add(() -> waited > 20);
        shot("doorway-alone");
        goTo(minecraft, Level.NETHER);
        stand(minecraft, there.getCenter().add(0.0D, 4.0D, -17.0D), 0.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(there.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> octahedron(player, there, Blocks.NETHER_BRICKS));
        STEPS.add(() -> waited > 20);
        shot("doorway-nether");
        server(minecraft, player -> RuneAnchorBlock.describe(player, (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(there)).forEach(player::sendSystemMessage));
        STEPS.add(() -> waited > 10);
        shot("doorway-words");
        server(minecraft, player -> player.connection.teleport(0.5D, 206.0D, 21.5D, 0.0F, 0.0F));
        STEPS.add(() -> minecraft.level != null && minecraft.level.dimension() == Level.OVERWORLD && minecraft.screen == null && waited > 40);
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        shot("doorway-out");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 0.6D, "doorway-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** Two arrows that left together, one of them in a shoal, with pigs and an item, then what the Anchor says, the window and the lesson. */
    private static void shoal(Minecraft minecraft) {
        BlockPos middle = new BlockPos(0, -60, 1700);
        Node top = new Node(0, 7, 0);
        List<Node> base = List.of(new Node(-4, 2, -4), new Node(4, 2, -4), new Node(4, 2, 4), new Node(-4, 2, 4));
        Lesson lesson = Lessons.of("shoal");
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(0.0D, 7.0D, -18.0D), 0.0F, 15.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-20, -1, -12), middle.offset(20, -1, 12)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            level.setBlockAndUpdate(middle.north(3), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(middle.north(3))).add(64);
            for (int i = 0; i < 4; i++) {
                level.setBlockAndUpdate(SolidPieces.place(middle, base.get(i)), Blocks.DIAMOND_BLOCK.defaultBlockState());
                for (Node end : List.of(top, base.get((i + 1) % 4))) {
                    Node.between(base.get(i), end).forEach(bar -> level.setBlockAndUpdate(SolidPieces.place(middle, bar), ModBlocks.CHALK_BAR.get().defaultBlockState()));
                }
            }
            level.setBlockAndUpdate(SolidPieces.place(middle, top), Blocks.DIAMOND_BLOCK.defaultBlockState());
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
            anchor.writeNode(top, new Mark(Spot.CENTER, Sign.OUTSIDE, 0));
            anchor.writeNode(base.get(0), new Mark(Spot.CENTER, Sign.CREATURES, 0));
            anchor.writeNode(base.get(1), new Mark(Spot.CENTER, Sign.AMOUNT, 7));
            anchor.execute(level, player);
        });
        STEPS.add(() -> waited > 20);
        server(minecraft, player -> {
            for (double z : new double[]{-5.0D, -11.0D}) {
                net.minecraft.world.entity.projectile.Arrow arrow = new net.minecraft.world.entity.projectile.Arrow(net.minecraft.world.entity.EntityType.ARROW, player.serverLevel());
                arrow.setPos(middle.getCenter().add(5.0D, 2.0D, z));
                arrow.setNoGravity(true);
                arrow.setDeltaMovement(-0.4D, 0.0D, 0.0D);
                player.serverLevel().addFreshEntity(arrow);
            }
        });
        STEPS.add(() -> waited > 20);
        shot("shoal-arrows");
        server(minecraft, player -> RuneAnchorBlock.describe(player, (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle)).forEach(player::sendSystemMessage));
        STEPS.add(() -> waited > 10);
        shot("shoal-words");
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8)));
        STEPS.add(() -> waited > 10);
        run(4, () -> NodeSignScreen.open(SolidPieces.place(middle, base.get(0))));
        shot("shoal-window");
        close(minecraft);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 0.6D, "shoal-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(Lessons.of("twins")));
            for (int step = 0; step < Lessons.of("twins").steps().size(); step++) {
                step(minecraft, step, 0.6D, "twins-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    private static RuneAnchorBlockEntity cubeOver(ServerLevel level, BlockPos middle, List<Node> low, List<Node> high, ServerPlayer player) {
        for (int i = 0; i < 4; i++) {
            for (Node node : List.of(low.get(i), high.get(i))) {
                level.setBlockAndUpdate(SolidPieces.place(middle, node), Blocks.DIAMOND_BLOCK.defaultBlockState());
            }
            java.util.stream.Stream.of(Node.between(low.get(i), low.get((i + 1) % 4)), Node.between(high.get(i), high.get((i + 1) % 4)), Node.between(low.get(i), high.get(i))).flatMap(List::stream)
                    .forEach(bar -> level.setBlockAndUpdate(SolidPieces.place(middle, bar), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        }
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
        return anchor;
    }

    /** The outside of a cube: the first room, the way through a door as somebody walks it, and the lesson. */
    private static void rooms(Minecraft minecraft) {
        BlockPos middle = new BlockPos(0, -60, 1500);
        List<Node> low = List.of(new Node(-3, 2, -3), new Node(3, 2, -3), new Node(3, 2, 3), new Node(-3, 2, 3));
        List<Node> high = low.stream().map(node -> new Node(node.x(), 8, node.z())).toList();
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(8.0D, 6.0D, -14.0D), 30.0F, 15.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            level.setBlockAndUpdate(middle.north(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(middle.north(2))).add(64);
            RuneAnchorBlockEntity anchor = cubeOver(level, middle, low, high, player);
            anchor.writeNode(high.get(0), new Mark(Spot.CENTER, Sign.OUTSIDE, 0));
            anchor.writeNode(high.get(1), new Mark(Spot.CENTER, Sign.PLACE, 0));
            anchor.writeNode(high.get(2), new Mark(Spot.CENTER, Sign.TURN_2, 0));
            RuneAnchorBlock.describe(player, anchor).forEach(player::sendSystemMessage);
        });
        STEPS.add(() -> waited > 20);
        shot("rooms-words");
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle)).execute(player.serverLevel(), player));
        STEPS.add(() -> minecraft.level != null && minecraft.screen == null && com.mathmod.world.OwnWorlds.isOne(minecraft.level) && waited > 100);
        server(minecraft, player -> player.teleportTo(player.serverLevel(), 2.0D, 65.0D, 0.5D, -90.0F, 5.0F));
        STEPS.add(() -> waited > 20);
        shot("rooms-first");
        for (int door = 1; door <= 4; door++) {
            double[] last = {Double.NaN, 0.0D};
            // A step that is much longer than a step is a door.
            STEPS.add(() -> {
                // The game lets go of all keys while its window is not in front.
                minecraft.options.keyUp.setDown(true);
                boolean through = !Double.isNaN(last[0]) && Math.abs(minecraft.player.getX() - last[0]) + Math.abs(minecraft.player.getZ() - last[1]) > 5.0D;
                last[0] = minecraft.player.getX();
                last[1] = minecraft.player.getZ();
                return through || waited > 200;
            });
            STEPS.add(() -> {
                minecraft.options.keyUp.setDown(true);
                return waited > 8;
            });
            run(10, () -> {
                minecraft.options.keyUp.setDown(false);
                MathMod.LOGGER.info("Rooms: at {}, looking {}", minecraft.player.blockPosition(), minecraft.player.getYRot());
            });
            shot("rooms-door-" + door);
        }
        server(minecraft, player -> com.mathmod.world.OwnWorlds.leave(player));
        STEPS.add(() -> minecraft.level != null && minecraft.screen == null && minecraft.level.dimension() == Level.OVERWORLD && waited > 60);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(Lessons.of("rooms")));
            for (int step = 0; step < Lessons.of("rooms").steps().size(); step++) {
                step(minecraft, step, 0.6D, "guide-rooms-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** Two worlds out of one cube, then the game is closed and opened again in the second one. */
    private static void ownWorld(Minecraft minecraft) {
        BlockPos middle = new BlockPos(0, -60, 1400);
        List<Node> low = List.of(new Node(-3, 2, -3), new Node(3, 2, -3), new Node(3, 2, 3), new Node(-3, 2, 3));
        List<Node> high = low.stream().map(node -> new Node(node.x(), 8, node.z())).toList();
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(8.0D, 6.0D, -14.0D), 30.0F, 15.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            level.setBlockAndUpdate(middle.north(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(middle.north(2))).add(64);
            RuneAnchorBlockEntity anchor = cubeOver(level, middle, low, high, player);
            anchor.writeNode(high.get(0), new Mark(Spot.CENTER, Sign.OUTSIDE, 0));
            anchor.writeNode(high.get(1), new Mark(Spot.CENTER, Sign.TURN_2, 0));
            anchor.writeNode(high.get(2), new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:dirt"));
            anchor.writeNode(high.get(3), new Mark(Spot.CENTER, Sign.ITSELF, 0));
            anchor.writeNode(low.get(0), new Mark(Spot.CENTER, Sign.WAVE, 4));
            anchor.writeNode(low.get(1), new Mark(Spot.CENTER, Sign.WAVE, 3));
            anchor.writeNode(low.get(2), new Mark(Spot.CENTER, Sign.PLACE, 0));
            RuneAnchorBlock.describe(player, anchor).forEach(player::sendSystemMessage);
        });
        STEPS.add(() -> waited > 20);
        shot("world-cube");
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8)));
        STEPS.add(() -> waited > 10);
        run(4, () -> NodeSignScreen.open(SolidPieces.place(middle, high.get(3))));
        shot("world-window");
        close(minecraft);
        server(minecraft, player -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle)).execute(player.serverLevel(), player));
        STEPS.add(() -> minecraft.level != null && minecraft.screen == null && com.mathmod.world.OwnWorlds.isOne(minecraft.level) && waited > 200);
        server(minecraft, player -> player.serverLevel().setBlockAndUpdate(player.blockPosition().south(3), Blocks.GOLD_BLOCK.defaultBlockState()));
        shot("world-ground");
        run(4, () -> minecraft.player.setXRot(25.0F));
        server(minecraft, player -> player.teleportTo(player.getX(), player.getY() + 40.0D, player.getZ()));
        shot("world-ground-above");
        server(minecraft, player -> {
            // The rooms of the group before count too.
            com.mathmod.world.OwnWorlds.disown(player.getServer());
            com.mathmod.world.OwnWorlds.leave(player);
        });
        STEPS.add(() -> minecraft.level != null && minecraft.screen == null && minecraft.level.dimension() == Level.OVERWORLD && waited > 60);
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
            low.forEach(node -> anchor.writeNode(node, new Mark(Spot.CENTER, Sign.WAVE, 3)));
            anchor.writeNode(high.get(2), new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:end_stone"));
            anchor.writeNode(high.get(3), null);
            anchor.execute(player.serverLevel(), player);
        });
        STEPS.add(() -> minecraft.level != null && minecraft.screen == null && com.mathmod.world.OwnWorlds.isOne(minecraft.level) && waited > 200);
        server(minecraft, player -> player.serverLevel().setBlockAndUpdate(player.blockPosition().south(3), Blocks.GOLD_BLOCK.defaultBlockState()));
        shot("world-volume");
        openAgain(minecraft);
        STEPS.add(() -> minecraft.level != null && minecraft.player != null && minecraft.screen == null && com.mathmod.world.OwnWorlds.isOne(minecraft.level) && waited > 200);
        shot("world-opened-again");
        server(minecraft, player -> com.mathmod.world.OwnWorlds.leave(player));
        STEPS.add(() -> minecraft.level != null && minecraft.screen == null && minecraft.level.dimension() == Level.OVERWORLD && waited > 60);
        shot("world-back");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(Lessons.of("world")));
            for (int step = 0; step < Lessons.of("world").steps().size(); step++) {
                step(minecraft, step, 0.6D, "guide-world-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A small house that is shown where it would go, then goes there, twists, and the window of a node and the lesson. */
    private static void structure(Minecraft minecraft) {
        BlockPos middle = new BlockPos(0, -60, 1600);
        BlockPos low = middle.offset(9, 0, -3);
        List<Node> nodes = List.of(new Node(-5, 2, 0), new Node(5, 2, 0), new Node(0, 12, -5), new Node(0, 12, 5));
        Lesson lesson = Lessons.of("structure");
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(0.0D, 14.0D, -24.0D), 0.0F, 25.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-20, -1, -12), middle.offset(20, -1, 12)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            level.setBlockAndUpdate(middle.north(3), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(middle.north(3))).add(64);
            for (int i = 0; i < 4; i++) {
                level.setBlockAndUpdate(SolidPieces.place(middle, nodes.get(i)), Blocks.DIAMOND_BLOCK.defaultBlockState());
                for (int j = i + 1; j < 4; j++) {
                    Node.between(nodes.get(i), nodes.get(j)).forEach(bar -> level.setBlockAndUpdate(SolidPieces.place(middle, bar), ModBlocks.CHALK_BAR.get().defaultBlockState()));
                }
            }
            for (BlockPos pos : BlockPos.betweenClosed(low, low.offset(6, 5, 6))) {
                int x = pos.getX() - low.getX();
                int y = pos.getY() - low.getY();
                int z = pos.getZ() - low.getZ();
                boolean wall = x == 0 || x == 6 || z == 0 || z == 6;
                boolean corner = (x == 0 || x == 6) && (z == 0 || z == 6);
                if (y == 0 || y == 5 || wall) {
                    level.setBlockAndUpdate(pos.immutable(), (corner ? Blocks.OAK_LOG : y == 5 ? Blocks.BRICKS : y == 0 ? Blocks.COBBLESTONE : x == 0 ? Blocks.RED_WOOL : y == 2 && wall ? Blocks.GLASS : Blocks.OAK_PLANKS).defaultBlockState());
                }
            }
            Map<String, BlockPos> points = Map.of("a", low, "b", low.offset(6, 5, 6), "casa", middle.offset(-13, 0, 0));
            int at = -2;
            for (Map.Entry<String, BlockPos> point : points.entrySet()) {
                BlockPos sigil = middle.offset(at++ * 2, 0, -7);
                level.setBlockAndUpdate(sigil, ModBlocks.PLACE_SIGIL.get().defaultBlockState());
                ((PlaceSigilBlockEntity) level.getBlockEntity(sigil)).write(new PlaceValue(point.getKey(), new PlaceValue.Point(point.getValue(), level.dimension())));
            }
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.TOWARD, 0, "a"));
            anchor.writeNode(nodes.get(1), new Mark(Spot.CENTER, Sign.TOWARD, 0, "b"));
            anchor.writeNode(nodes.get(2), new Mark(Spot.CENTER, Sign.TOWARD, 0, "casa"));
            anchor.writeNode(nodes.get(3), new Mark(Spot.CENTER, Sign.TURN_1, 0));
        });
        STEPS.add(() -> waited > 20);
        server(minecraft, player -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle)).execute(player.serverLevel(), player));
        STEPS.add(() -> waited > 8);
        shot("structure-look");
        STEPS.add(() -> waited > 40);
        server(minecraft, player -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle)).execute(player.serverLevel(), player));
        STEPS.add(() -> waited > 60);
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        shot("structure-turned");
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8)));
        STEPS.add(() -> waited > 10);
        run(4, () -> NodeSignScreen.open(SolidPieces.place(middle, nodes.get(2))));
        shot("structure-window");
        close(minecraft);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 0.6D, "structure-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    private static void octahedron(ServerPlayer player, BlockPos middle, Block floor) {
        ServerLevel level = player.serverLevel();
        player.getInventory().clearContent();
        BlockPos.betweenClosed(middle.offset(-9, -1, -9), middle.offset(9, -1, 9)).forEach(pos -> level.setBlockAndUpdate(pos, floor.defaultBlockState()));
        level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        level.setBlockAndUpdate(middle.east(3), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        ((RemainderCisternBlockEntity) level.getBlockEntity(middle.east(3))).add(64);
        List<Node> ends = List.of(new Node(0, 1, 0), new Node(0, 13, 0));
        List<Node> around = List.of(new Node(0, 7, -6), new Node(6, 7, 0), new Node(0, 7, 6), new Node(-6, 7, 0));
        for (int i = 0; i < around.size(); i++) {
            Node node = around.get(i);
            List.of(ends.get(0), ends.get(1), around.get((i + 1) % around.size())).forEach(end -> Node.between(node, end)
                    .forEach(bar -> level.setBlockAndUpdate(SolidPieces.place(middle, bar), ModBlocks.CHALK_BAR.get().defaultBlockState())));
        }
        ends.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
        around.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), Blocks.AMETHYST_BLOCK.defaultBlockState()));
        around.stream().filter(node -> !SolidPieces.isPrecious(level.getBlockState(SolidPieces.place(middle, node))))
                .forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), Blocks.DIAMOND_BLOCK.defaultBlockState()));
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
        anchor.writeNode(ends.get(1), new Mark(Spot.CENTER, Sign.STEP, 0));
        anchor.execute(level, player);
    }

    /** A push under a square that listens to a count which does not reach it, as a model and in the window of the chalk. */
    private static void above(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(0, -60, 760);
        BlockPos eye = middle.offset(5, 0, -5);
        List<Node> nodes = List.of(new Node(-5, 4, -5), new Node(5, 4, -5), new Node(5, 4, 5), new Node(-5, 4, 5));
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(0.0D, 0.0D, 3.5D), 180.0F, 30.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 20)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-14, -1, -14), middle.offset(14, -1, 14)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            drawn(level, eye, signed(polygon(ring(4.0D), 5, 2.0D, 0.0D), 2.0D, 0.0D, new Mark(Spot.CENTER, Sign.FOES, 0), new Mark(Spot.CENTER, Sign.COUNT, 0), null, null, null)
                    .mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing());
            drawn(level, middle, Lessons.of("heeds").steps().getLast().after());
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            for (int i = 0; i < nodes.size(); i++) {
                Node.between(nodes.get(i), nodes.get((i + 1) % nodes.size())).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
            }
            nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
            SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_STRENGTH, 0));
            anchor.writeNode(nodes.get(1), new Mark(Spot.CENTER, Sign.PLUMB, 0));
            anchor.writeNode(nodes.get(2), new Mark(Spot.CENTER, Sign.AMOUNT, 3));
            anchor.writeNode(nodes.get(3), new Mark(Spot.CENTER, Sign.TIME, 2));
            level.getServer().setDifficulty(Difficulty.EASY, true);
            Zombie zombie = EntityType.ZOMBIE.create(level);
            zombie.moveTo(eye.getX() + 2.5D, eye.getY(), eye.getZ() + 0.5D, 180.0F, 0.0F);
            zombie.setNoAi(true);
            level.addFreshEntity(zombie);
        });
        run(60, () -> { });
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "above", size, 3.5D);
        }
        resize(minecraft, SIZES[0]);
        aboveScene(minecraft, middle);
        run(2, () -> ((RitualSceneScreen) minecraft.screen).chooseNode(SolidPieces.place(middle, nodes.get(1))));
        shot("above-node");
        run(2, () -> ((RitualSceneScreen) minecraft.screen).chooseNode(SolidPieces.place(middle, nodes.get(0))));
        shot("above-part");
        run(2, () -> ((RitualSceneScreen) minecraft.screen).showAir(false));
        shot("above-floor");
        close(minecraft);
        aboveLesson(minecraft);
        // The one that is read shows who reads it.
        aboveScene(minecraft, eye);
        shot("above-read");
        close(minecraft);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get())));
            run(10, () -> ChalkFunctionScreen.open(middle, ""));
            run(30, () -> { });
            shot("above-chalk-steps-" + size[0]);
            run(4, () -> ((ChalkFunctionScreen) minecraft.screen).showAir(true));
            shot("above-chalk-" + size[0]);
            for (int i = 0; i < 12; i++) {
                run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D - 150.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
            }
            shot("above-chalk-end-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.serverLevel().getEntitiesOfClass(Zombie.class, new AABB(middle).inflate(60.0D)).forEach(Zombie::discard);
            player.getServer().setDifficulty(Difficulty.PEACEFUL, true);
        });
    }

    private static void aboveLesson(Minecraft minecraft) {
        Lesson lesson = Lessons.of("heeds");
        run(4, () -> GuideScreen.open(lesson));
        for (int step : new int[]{0, 2, 7}) {
            step(minecraft, step, 0.6D, "above-lesson-" + (step + 1));
        }
        close(minecraft);
    }

    private static void aboveScene(Minecraft minecraft, BlockPos pos) {
        run(2, () -> PacketDistributor.sendToServer(new RitualSceneRequestPayload(pos, RitualSceneRequestPayload.Ask.OPEN)));
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(2, () -> ((RitualSceneScreen) minecraft.screen).showWriting(1.0D));
    }

    /** A Ward under a square, first with nobody hostile and then with four, and the lesson. */
    private static void heeds(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(0, -60, 580);
        BlockPos eye = middle.offset(4, 0, -4);
        GreatFigure figure = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2, 3));
        GreatProfile circle = new GreatProfile(true, 3);
        List<Node> nodes = List.of(new Node(-4, 7, -4), new Node(4, 7, -4), new Node(4, 7, 4), new Node(-4, 7, 4));
        Vec3 before = middle.getCenter().add(0.0D, 7.0D, -22.0D);
        resize(minecraft, SIZES[0]);
        stand(minecraft, before, 0.0F, 12.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 50)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-18, -1, -18), middle.offset(18, -1, 18)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            BlockPos roll = GreatFigures.place(middle, figure, 0);
            drawn(level, roll, Lessons.of("roll").steps().getLast().after());
            ((RuneAnchorBlockEntity) level.getBlockEntity(roll)).execute(level, player);
            drawn(level, eye, signed(polygon(ring(4.0D), 5, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.FOES, 0), new Mark(Spot.CENTER, Sign.COUNT, 0), null, null, null)
                    .mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing());
            drawn(level, middle, ChalkDrawing.EMPTY);
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            anchor.setGreat(figure);
            anchor.setProfile(circle);
            circle.cells().forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, circle, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            GreatArcs.fuse(level, anchor, GreatProfile.Drawn.ALL, player);
            for (int i = 0; i < nodes.size(); i++) {
                Node.between(nodes.get(i), nodes.get((i + 1) % nodes.size())).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
            }
            nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
            SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_REACH, 0));
            anchor.writeNode(nodes.get(1), new Mark(Spot.CENTER, Sign.PLUMB, 0));
            anchor.writeNode(nodes.get(2), new Mark(Spot.CENTER, Sign.AMOUNT, 8));
            anchor.writeNode(nodes.get(3), new Mark(Spot.CENTER, Sign.TIME, 4));
            level.getServer().setDifficulty(Difficulty.EASY, true);
            level.setBlockAndUpdate(GreatFigures.place(middle, figure, 3), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(GreatFigures.place(middle, figure, 3))).add(12);
            anchor.execute(level, player);
        });
        STEPS.add(() -> waited > 170);
        shot("heeds-nobody");
        actingWords(minecraft, middle, "heeds");
        close(minecraft);
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            for (int i = 0; i < 4; i++) {
                Zombie zombie = EntityType.ZOMBIE.create(level);
                zombie.moveTo(eye.getX() + 0.5D + 1.5D * Math.sin(1.57D * i), eye.getY(), eye.getZ() + 0.5D + 1.5D * Math.cos(1.57D * i), 180.0F, 0.0F);
                zombie.setNoAi(true);
                level.addFreshEntity(zombie);
            }
        });
        stand(minecraft, before, 0.0F, 12.0F);
        STEPS.add(() -> waited > 45);
        shot("heeds-grows");
        STEPS.add(() -> waited > 120);
        shot("heeds-half");
        actingWords(minecraft, middle, "heeds-half");
        close(minecraft);
        run(4, () -> minecraft.gui.getChat().clearMessages(false));
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "heeds", size);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get()));
            player.serverLevel().getEntitiesOfClass(Zombie.class, new AABB(middle).inflate(60.0D)).forEach(Zombie::discard);
            player.getServer().setDifficulty(Difficulty.PEACEFUL, true);
        });
        stand(minecraft, before.add(0.0D, -2.0D, 12.0D), 0.0F, 0.0F);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> NodeSignScreen.open(SolidPieces.place(middle, nodes.get(1))));
            shot("heeds-window-" + size[0]);
            close(minecraft);
        }
        server(minecraft, player -> ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle)).execute(player.serverLevel(), player));
        Lesson lesson = Lessons.of("heeds");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 0.6D, "heeds-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A triangle whose way goes around, over a push: the window of a node, its symbols, what the Anchor says, and two moments of it. */
    private static void lighthouse(Minecraft minecraft) {
        BlockPos middle = new BlockPos(0, -60, 520);
        Lesson lesson = Lessons.of("lighthouse");
        List<Node> nodes = List.of(new Node(-4, 4, -3), new Node(4, 4, -3), new Node(0, 4, 4));
        Vec3 before = middle.getCenter().add(0.0D, 2.0D, -11.0D);
        stand(minecraft, before, 0.0F, -8.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-9, -1, -9), middle.offset(9, -1, 9)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            anchor.setDrawing(lesson.steps().getLast().after());
            for (int i = 0; i < nodes.size(); i++) {
                Node.between(nodes.get(i), nodes.get((i + 1) % nodes.size())).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
            }
            nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PLUMB.get()));
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(middle.getCenter(), Direction.UP, middle, false));
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_WAY, 0));
            anchor.writeNode(nodes.get(1), new Mark(Spot.CENTER, Sign.TIME, 6));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get()));
        });
        STEPS.add(() -> waited > 20);
        shot("node-signs");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            for (int node = 0; node < 2; node++) {
                BlockPos at = SolidPieces.place(middle, nodes.get(node));
                run(4, () -> NodeSignScreen.open(at));
                shot("node-window-" + size[0] + "-" + node);
                close(minecraft);
            }
        }
        resize(minecraft, SIZES[0]);
        actingWords(minecraft, middle, "node");
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_WHO, 0));
            anchor.writeNode(nodes.get(2), new Mark(Spot.CENTER, Sign.AMOUNT, 2));
        });
        STEPS.add(() -> waited > 10);
        shot("node-who");
        actingWords(minecraft, middle, "node-who");
        close(minecraft);
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_WAY, 0));
            anchor.writeNode(nodes.get(2), null);
        });
        close(minecraft);
        stand(minecraft, middle.getCenter().add(0.0D, 9.0D, -11.0D), 0.0F, 38.0F);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            for (int i = 0; i < 6; i++) {
                Pig pig = EntityType.PIG.create(level);
                pig.moveTo(middle.getX() + 0.5D + 3.0D * Math.sin(i), middle.getY(), middle.getZ() + 0.5D + 3.0D * Math.cos(i), 0.0F, 0.0F);
                level.addFreshEntity(pig);
            }
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).execute(level, player);
        });
        STEPS.add(() -> waited > 10);
        shot("node-turns-1");
        STEPS.add(() -> waited > 30);
        shot("node-turns-2");
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
            anchor.execute(player.serverLevel(), player);
            player.serverLevel().getEntitiesOfClass(Pig.class, new AABB(middle).inflate(40.0D)).forEach(Pig::discard);
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 0.6D, "lighthouse-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A circle beside the axis: its middle, its size, where the set square takes it, the scene, and the shells of one arm and of two. */
    private static void motion(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(0, -60, 430);
        GreatFigure figure = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2, 3));
        GreatProfile ring = GreatProfile.free(true, Outline.ring(5, 3, 1, false));
        GreatProfile helix = ring.moving(new Motion(2, 0, 4, 0));
        Vec3 before = middle.getCenter().add(0.0D, 3.5D, -14.0D);
        resize(minecraft, SIZES[0]);
        stand(minecraft, before, 0.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-18, -1, -18), middle.offset(18, -1, 18)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).setGreat(figure);
        });
        outlineAim(minecraft, middle, before, GreatProfile.free(true, Outline.ring(5, 3, 1, true)), ModItems.DRAWING_COMPASS.get(), new Vec3(-7.0D, 3.0D, 0.0D), "motion-ring");
        outlineAim(minecraft, middle, before, ring, ModItems.SET_SQUARE.get(), new Vec3(-5.0D, 7.0D, 0.0D), "motion-up");
        outlineAim(minecraft, middle, before, helix, ModItems.SET_SQUARE.get(), new Vec3(-5.0D, 7.0D, 0.0D), "motion-again");
        outlineAim(minecraft, middle, before, ring, ModItems.SET_SQUARE.get(), new Vec3(-8.0D, 3.0D, 0.0D), "motion-away");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            anchor.setProfile(helix);
            helix.cells().forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, helix, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            GreatArcs.fuse(level, anchor, GreatProfile.Drawn.ALL, player);
        });
        stand(minecraft, before, 0.0F, 0.0F);
        shot("motion-stands");
        wardScene(minecraft, middle, "motion", SIZES[0]);
        close(minecraft);
        actingWords(minecraft, middle, "motion");
        stand(minecraft, middle.getCenter().add(-90.0D, 60.0D, -125.0D), -35.0F, 12.0F);
        for (GreatProfile.Drawn part : List.of(GreatProfile.Drawn.SECOND, GreatProfile.Drawn.ALL)) {
            STEPS.add(() -> {
                ShellRehearsal.start(minecraft.level, middle, GreatShell.of(helix.with(part), figure));
                return true;
            });
            STEPS.add(() -> waited > 90);
            shot("motion-turns-" + part.name().toLowerCase(Locale.ROOT));
            STEPS.add(() -> waited > 200);
            shot("motion-shell-" + part.name().toLowerCase(Locale.ROOT));
            run(1, ShellRehearsal::stop);
        }
        Lesson lesson = Lessons.of("motion");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "motion-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A Cipher in the middle of a triangle: the scene, what it says, and the lesson. */
    private static void spread(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(0, -60, 500);
        GreatFigure figure = new GreatFigure(new Shape(3, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2));
        GreatProfile arc = new GreatProfile(true, 3);
        Vec3 before = middle.getCenter().add(0.0D, 5.5D, -14.0D);
        Cipher jump = new Cipher("spread", "Salto", "Ada", CipherPixels.parse(Lessons.ARROW).result(), List.of(), new ChalkFunction(List.of(new Phrase(Phrase.Kind.PUSH, Spot.CENTER,
                List.of(new Phrase.Answer.Symbol(Sign.SELF, 0), new Phrase.Answer.Symbol(Sign.UP, 0), new Phrase.Answer.Symbol(Sign.IMPULSE, 4)), null)), List.of(), 0.0D, 0.0D, Optional.empty()));
        resize(minecraft, SIZES[0]);
        stand(minecraft, before, 0.0F, 22.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            BlockPos.betweenClosed(middle.offset(-18, -1, -18), middle.offset(18, -1, 18)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            CipherPixels.parse(Lessons.ARROW).getOrThrow().pixels().forEach(pixel -> level.setBlockAndUpdate(middle.offset(pixel.x(), 0, pixel.z()), ModBlocks.CIPHER_PIXEL.get().defaultBlockState()));
            anchor.setCipher(new WrittenCipher(KeptCipher.of(jump), true, false));
            player.setData(ModAttachments.CIPHERS, player.getData(ModAttachments.CIPHERS).with(jump));
            anchor.setGreat(figure);
            anchor.setProfile(arc);
            arc.cells().forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, arc, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            GreatArcs.fuse(level, anchor, GreatProfile.Drawn.ALL, player);
            drawn(level, GreatFigures.place(middle, figure, 0), Lessons.of("roll").steps().getLast().after());
            ((RuneAnchorBlockEntity) level.getBlockEntity(GreatFigures.place(middle, figure, 0))).execute(level, player);
        });
        stand(minecraft, before, 0.0F, 22.0F);
        shot("spread-stands");
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "spread-" + size[0], size);
            close(minecraft);
        }
        actingWords(minecraft, middle, "spread");
        Lesson lesson = Lessons.of("spread");
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "spread-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** With an instrument on the middle, at a place over it. */
    private static void outlineAim(Minecraft minecraft, BlockPos middle, Vec3 before, GreatProfile known, InstrumentItem instrument, Vec3 at, String name) {
        Vec3 aim = middle.getCenter().add(at).subtract(before.add(0.0D, 1.62D, 0.0D));
        stand(minecraft, before, (float) -Math.toDegrees(Math.atan2(aim.x, aim.z)), (float) -Math.toDegrees(Math.atan2(aim.y, Math.hypot(aim.x, aim.z))));
        server(minecraft, player -> {
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle)).setProfile(known);
            player.setItemInHand(InteractionHand.MAIN_HAND, laid(instrument, middle, Spot.CENTER));
        });
        run(12, () -> { });
        shot(name);
    }

    private static void chamber(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        // Beside the place of the Ward, on the same ground.
        BlockPos middle = new BlockPos(60, -60, 260);
        GreatFigure figure = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2, 3));
        GreatProfile circle = new GreatProfile(true, 3);
        GreatProfile box = GreatProfile.box(true, 3, 6);
        BlockPos pos = GreatFigures.place(middle, figure, 0);
        BlockPos store = GreatFigures.place(middle, figure, 2);
        Vec3 before = pos.getCenter().add(0.0D, 3.0D, -11.0D);
        resize(minecraft, SIZES[0]);
        stand(minecraft, before, 0.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 50)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            BlockPos.betweenClosed(middle.offset(-18, -1, -22), middle.offset(18, -1, 18)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            drawn(level, pos, ring(3.0D));
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 32));
        });
        stand(minecraft, pos.getCenter().add(0.0D, 2.0D, -3.5D), 0.0F, 50.0F);
        server(minecraft, player -> player.serverLevel().getBlockState(pos).useItemOn(player.getMainHandItem(), player.serverLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        run(12, () -> hoverWidget(minecraft, Sign.CHAMBER.translationKey()));
        run(8, () -> hoverWidget(minecraft, Sign.CHAMBER.translationKey()));
        shot("chamber-palette");
        close(minecraft);
        // The upper corner of a rectangle three blocks to the side and six over the lowest place.
        Vec3 aim = new Vec3(-3.0D, 4.0D - 1.62D, 11.0D);
        stand(minecraft, before, (float) -Math.toDegrees(Math.atan2(aim.x, aim.z)), (float) -Math.toDegrees(Math.atan2(aim.y, Math.hypot(aim.x, aim.z))));
        server(minecraft, player -> {
            player.getInventory().clearContent();
            drawn(player.serverLevel(), pos, Lessons.of("chamber").steps().getLast().after());
            player.setItemInHand(InteractionHand.MAIN_HAND, laid(ModItems.RULER.get(), pos, Spot.CENTER));
        });
        run(12, () -> { });
        shot("chamber-aim");
        server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, laid(ModItems.DRAWING_COMPASS.get(), pos, Spot.CENTER)));
        run(12, () -> { });
        shot("chamber-aim-compass");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            ((RuneAnchorBlockEntity) level.getBlockEntity(pos)).setProfile(box);
            box.cells(GreatProfile.Drawn.FIRST).stream().filter(cell -> cell.up() < 5).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(pos, box, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
        });
        stand(minecraft, before, 0.0F, 0.0F);
        shot("chamber-guide");
        wardScene(minecraft, pos, "chamber-guide", SIZES[0]);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(pos);
            box.cells(GreatProfile.Drawn.FIRST).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(pos, box, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            GreatArcs.fuse(level, anchor, GreatProfile.Drawn.FIRST, player);
            level.setBlockAndUpdate(store, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            level.setBlockAndUpdate(pos.offset(3, 0, -3), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(pos.offset(3, 0, -3))).add(12);
        });
        stand(minecraft, before, 0.0F, 0.0F);
        use(minecraft, pos, 2);
        shot("chamber-opens");
        stand(minecraft, pos.getCenter().add(-8.0D, 3.0D, -8.0D), -45.0F, 2.0F);
        shot("chamber-side");
        server(minecraft, player -> {
            IItemHandler items = ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(pos)).items();
            for (int i = 0; i < 900; i++) {
                items.insertItem(i % 3, new ItemStack(List.of(Items.COBBLESTONE, Items.RAW_IRON, Items.COAL).get(i % 3), 64), false);
            }
        });
        for (int[] size : SIZES) {
            wardScene(minecraft, pos, "chamber-open", size);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, pos.getCenter().add(-8.0D, 3.0D, -8.0D), -45.0F, 2.0F);
        STEPS.add(() -> {
            ShellRehearsal.start(minecraft.level, pos, GreatShell.solid(box.with(GreatProfile.Drawn.FIRST)));
            return true;
        });
        STEPS.add(() -> waited > 20);
        shot("chamber-turns");
        STEPS.add(() -> waited > 60);
        shot("chamber-solid");
        run(1, ShellRehearsal::stop);
        ModConfigSpec.EnumValue<ChamberRule> opens = MathModServerConfig.SPEC.getValues().get("great_rituals.chamberOpensFor");
        for (ChamberRule rule : List.of(ChamberRule.OWNER, ChamberRule.OWNER_OR_SIGNATURE)) {
            server(minecraft, player -> opens.set(rule));
            for (int[] size : SIZES) {
                resize(minecraft, size);
                actingWords(minecraft, pos, "chamber-" + rule.name().toLowerCase(Locale.ROOT) + "-" + size[0]);
            }
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            opens.set(ChamberRule.USUAL);
            ServerLevel level = player.serverLevel();
            level.destroyBlock(GreatArcs.place(pos, box, new GreatProfile.Cell(-3, 4)), false);
        });
        wardScene(minecraft, pos, "chamber-locked", SIZES[0]);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setBlockAndUpdate(GreatArcs.place(pos, box, new GreatProfile.Cell(-3, 4)), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            GreatArcs.fuse(level, (RuneAnchorBlockEntity) level.getBlockEntity(pos), GreatProfile.Drawn.FIRST, player);
            ItemStack sealed = SealedChamberItem.of(7);
            player.getInventory().setItem(0, sealed);
            player.inventoryMenu.broadcastChanges();
        });
        stand(minecraft, pos.getCenter().add(0.0D, 2.0D, -6.0D), 0.0F, 25.0F);
        shot("chamber-sealed-hand");
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
        });
        shot("chamber-sealed-tooltip");
        close(minecraft);
        nexus(minecraft, middle, figure, circle, store);
        for (Lesson lesson : List.of(Lessons.of("chamber"), Lessons.of("nexus"))) {
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + "-" + (step + 1));
            }
            close(minecraft);
        }
    }

    private static void nexus(Minecraft minecraft, BlockPos middle, GreatFigure figure, GreatProfile circle, BlockPos store) {
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            ((RemainderCisternBlockEntity) level.getBlockEntity(store)).add(12);
            drawn(level, GreatFigures.place(middle, figure, 3), Lessons.of("list").steps().getLast().after());
            drawn(level, middle, ChalkDrawing.EMPTY);
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            anchor.setGreat(figure);
            anchor.setProfile(circle);
            circle.cells(GreatProfile.Drawn.FIRST).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, circle, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            GreatArcs.fuse(level, anchor, GreatProfile.Drawn.FIRST, player);
        });
        wardScene(minecraft, middle, "nexus-ready", SIZES[0]);
        stand(minecraft, middle.getCenter().add(0.0D, 9.0D, -28.0D), 0.0F, 22.0F);
        use(minecraft, middle, 2);
        shot("nexus-lit");
        STEPS.add(() -> waited > 120);
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "nexus-lit", size);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.setShiftKeyDown(true);
            player.serverLevel().getBlockState(middle).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(middle), Direction.NORTH, middle, false));
            player.setShiftKeyDown(false);
        });
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("scenes-nexus-function");
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(false));
        close(minecraft);
    }

    /** The drill of Archimedes beside a hill with a hut in it: from the first aim to the whole gallery. */
    /** The other drill of a triangle, on a cliff with ore in it, so that there is something under it. */
    private static void riemann(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(60, -20, 560);
        GreatFigure figure = new GreatFigure(new Shape(3, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2));
        GreatProfile pole = GreatProfile.pole(true);
        BlockPos store = GreatFigures.place(middle, figure, 0);
        BlockPos cistern = middle.offset(2, 0, 2);
        Vec3 before = middle.getCenter().add(0.0D, 3.0D, -11.0D);
        Vec3 over = middle.getCenter().add(0.0D, 30.0D, -56.0D);
        Vec3 side = middle.getCenter().add(18.0D, -8.0D, -52.0D);
        resize(minecraft, SIZES[0]);
        stand(minecraft, before, 0.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 50)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            BlockPos.betweenClosed(middle.offset(-12, -1, -18), middle.offset(12, -1, 12)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            BlockPos.betweenClosed(middle.offset(13, -26, -20), middle.offset(36, -1, 20)).forEach(rock -> level.setBlock(rock, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS));
            for (int i = 0; i < 60; i++) {
                // Some of it in the wall of the cliff, where a picture shows it.
                level.setBlock(middle.offset(17 + i * 7 % 18, -3 - i * 5 % 20, i % 2 == 0 ? -20 : i * 11 % 40 - 19), (i % 3 == 0 ? Blocks.GOLD_ORE : Blocks.IRON_ORE).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            player.getInventory().clearContent();
            drawn(level, middle, ChalkDrawing.EMPTY);
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).setGreat(figure);
            drawn(level, store, Lessons.of("center").steps().getLast().after());
            level.setBlockAndUpdate(store.above(), Blocks.BARREL.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, laid(ModItems.DRAWING_COMPASS.get(), middle, Spot.CENTER));
        });
        stand(minecraft, before, 0.0F, -10.0F);
        run(12, () -> { });
        shot("riemann-aim");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).setProfile(pole);
            pole.cells().stream().filter(cell -> cell.up() < 5).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, pole, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
        });
        stand(minecraft, before, 0.0F, 0.0F);
        shot("riemann-guide");
        wardScene(minecraft, middle, "riemann-guide", SIZES[0]);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            pole.cells().forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, pole, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            GreatArcs.fuse(level, (RuneAnchorBlockEntity) level.getBlockEntity(middle), GreatProfile.Drawn.ALL, player);
            level.setBlockAndUpdate(cistern, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(cistern)).add(64);
        });
        stand(minecraft, before, 0.0F, 0.0F);
        shot("riemann-pole");
        stand(minecraft, middle.getCenter().add(3.0D, 3.0D, -5.0D), 30.0F, -15.0F);
        shot("riemann-pole-near");
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "riemann-ready", size);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, before, 0.0F, 5.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        use(minecraft, middle, 10);
        shot("riemann-first-touch");
        stand(minecraft, over, 0.0F, 32.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        STEPS.add(() -> waited > 90);
        shot("riemann-rehearsal-over");
        stand(minecraft, side, 0.0F, 0.0F);
        shot("riemann-rehearsal-side");
        STEPS.add(() -> waited > 400);
        shot("riemann-cliff-before");
        // The rehearsal took longer than an offer stands, so the bet is shown again.
        stand(minecraft, before, 0.0F, 5.0F);
        use(minecraft, middle, 40);
        stand(minecraft, before, 0.0F, 5.0F);
        use(minecraft, middle, 40);
        shot("riemann-started");
        beats(minecraft, middle, 40);
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "riemann-sinks", size);
        }
        resize(minecraft, SIZES[0]);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        beats(minecraft, middle, 24);
        stand(minecraft, before, 0.0F, 5.0F);
        shot("riemann-offer");
        wardScene(minecraft, middle, "riemann-offer", SIZES[0]);
        server(minecraft, player -> {
            player.setShiftKeyDown(true);
            player.serverLevel().getBlockState(middle).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(middle), Direction.NORTH, middle, false));
            player.setShiftKeyDown(false);
        });
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("scenes-riemann-function");
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(false));
        for (int i = 0; i < 8; i++) {
            run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
        }
        shot("scenes-riemann-words");
        for (int i = 0; i < 20; i++) {
            run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
        }
        shot("scenes-riemann-words-end");
        close(minecraft);
        stand(minecraft, side, 0.0F, 5.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        beats(minecraft, middle, 40);
        shot("riemann-back");
        STEPS.add(() -> waited > 40);
        shot("riemann-cliff-after");
        // Another bet, without anything left to pay with.
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            RemainderCisternBlockEntity left = (RemainderCisternBlockEntity) player.serverLevel().getBlockEntity(cistern);
            left.take(left.amount());
        });
        stand(minecraft, before, 0.0F, 5.0F);
        use(minecraft, middle, 40);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        use(minecraft, middle, 10);
        beats(minecraft, middle, 40);
        shot("riemann-lost");
        Lesson lesson = Lessons.of("descent");
        run(4, () -> GuideScreen.open(lesson));
        for (int step = 0; step < lesson.steps().size(); step++) {
            step(minecraft, step, 1.0D, "descent-" + (step + 1));
        }
        close(minecraft);
    }

    /** Seconds of the magic of an Anchor, all at once. */
    private static void beats(Minecraft minecraft, BlockPos pos, int beats) {
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(pos);
            for (int i = 0; i < beats; i++) {
                anchor.beat(player.serverLevel());
            }
        });
        STEPS.add(() -> waited > 10);
    }

    private static void drill(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(60, -60, 420);
        GreatFigure figure = new GreatFigure(new Shape(3, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2));
        GreatProfile tip = GreatProfile.tip(true, 8);
        BlockPos store = GreatFigures.place(middle, figure, 0);
        Vec3 before = middle.getCenter().add(0.0D, 3.0D, -11.0D);
        Vec3 over = middle.getCenter().add(0.0D, 34.0D, -46.0D);
        Vec3 inside = middle.getCenter().add(20.0D, -0.5D, 0.0D);
        resize(minecraft, SIZES[0]);
        stand(minecraft, before, 0.0F, 0.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 50)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            BlockPos.betweenClosed(middle.offset(-12, -1, -18), middle.offset(12, -1, 12)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            BlockPos.betweenClosed(middle.offset(15, 0, -20), middle.offset(40, 5, 20)).forEach(rock -> level.setBlock(rock, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS));
            BlockPos.betweenClosed(middle.offset(17, 0, 6), middle.offset(23, 3, 11)).forEach(rock -> level.setBlock(rock, Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS));
            for (int i = 0; i < 40; i++) {
                level.setBlock(middle.offset(16 + i * 7 % 24, i % 3, i * 11 % 40 - 20), Blocks.IRON_ORE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            player.getInventory().clearContent();
            drawn(level, middle, ChalkDrawing.EMPTY);
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).setGreat(figure);
            drawn(level, store, Lessons.of("center").steps().getLast().after());
            level.setBlockAndUpdate(store.above(), Blocks.BARREL.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, laid(ModItems.DRAWING_COMPASS.get(), middle, Spot.CENTER));
        });
        Vec3 aim = new Vec3(-8.0D, 2.0D - 4.62D, 11.0D);
        stand(minecraft, before, (float) -Math.toDegrees(Math.atan2(aim.x, aim.z)), (float) -Math.toDegrees(Math.atan2(aim.y, Math.hypot(aim.x, aim.z))));
        run(12, () -> { });
        shot("drill-aim");
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            player.getInventory().clearContent();
            ((RuneAnchorBlockEntity) level.getBlockEntity(middle)).setProfile(tip);
            tip.cells(GreatProfile.Drawn.SECOND).stream().filter(cell -> cell.across() < 5).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, tip, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
        });
        stand(minecraft, before, 0.0F, 5.0F);
        shot("drill-guide");
        wardScene(minecraft, middle, "drill-guide", SIZES[0]);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tip.cells(GreatProfile.Drawn.SECOND).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, tip, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            GreatArcs.fuse(level, (RuneAnchorBlockEntity) level.getBlockEntity(middle), GreatProfile.Drawn.SECOND, player);
            level.setBlockAndUpdate(middle.offset(2, 0, 2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(middle.offset(2, 0, 2))).add(60);
        });
        stand(minecraft, before, 0.0F, 5.0F);
        shot("drill-tip");
        stand(minecraft, middle.getCenter().add(4.0D, 2.0D, -6.0D), -20.0F, 5.0F);
        shot("drill-tip-near");
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "drill-ready", size);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, before, 0.0F, 5.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        use(minecraft, middle, 10);
        shot("drill-first-touch");
        stand(minecraft, over, 0.0F, 40.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        STEPS.add(() -> waited > 90);
        shot("drill-rehearsal-over");
        stand(minecraft, before, -60.0F, 10.0F);
        shot("drill-rehearsal-ground");
        use(minecraft, middle, 40);
        shot("drill-started");
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
            for (int i = 0; i < 60; i++) {
                anchor.beat(player.serverLevel());
            }
        });
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "drill-digs", size);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.setShiftKeyDown(true);
            player.serverLevel().getBlockState(middle).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(middle), Direction.NORTH, middle, false));
            player.setShiftKeyDown(false);
        });
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("scenes-drill-function");
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(false));
        for (int i = 0; i < 8; i++) {
            run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
        }
        shot("scenes-drill-words");
        for (int i = 0; i < 20; i++) {
            run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
        }
        shot("scenes-drill-words-end");
        close(minecraft);
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
            for (int i = 0; i < 400 && anchor.drill().digs(); i++) {
                anchor.beat(player.serverLevel());
            }
        });
        server(minecraft, player -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 400, 0, true, false)));
        stand(minecraft, inside, 0.0F, 0.0F);
        STEPS.add(() -> waited > 40);
        shot("drill-gallery");
        // Without its roof the hill shows the turns.
        server(minecraft, player -> BlockPos.betweenClosed(middle.offset(15, 3, -20), middle.offset(40, 5, 20))
                .forEach(rock -> player.serverLevel().setBlock(rock, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS)));
        stand(minecraft, over, -30.0F, 38.0F);
        STEPS.add(() -> waited > 40);
        shot("drill-turns");
        server(minecraft, player -> player.removeAllEffects());
        Lesson lesson = Lessons.of("drill");
        run(4, () -> GuideScreen.open(lesson));
        for (int step = 0; step < lesson.steps().size(); step++) {
            step(minecraft, step, 1.0D, "drill-" + (step + 1));
        }
        close(minecraft);
    }

    /** A lit network with two lists: the one of the lesson, and one with a sieve and both cuts, which then has nothing to roll it up. */
    private static void lists(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        BlockPos taught = STAGE.offset(-11, 0, 10);
        BlockPos cut = STAGE.offset(11, 0, 10);
        Spot start = new Spot(0.0D, -7.0D);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            correspondence(level, anchor);
            drawn(level, anchor, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            level.setBlockAndUpdate(anchor.below(), Blocks.BARREL.defaultBlockState());
            fill(level, anchor.below(), Items.RAW_IRON, 64, Items.RAW_COPPER, 40);
            drawn(level, taught, Lessons.of("list").steps().getLast().after());
            ChalkDrawing drawing = ChalkDrawing.EMPTY.line(start, Spot.CENTER, false).drawing()
                    .circle(new Spot(0.0D, -5.0D), new Spot(0.0D, -4.0D), false).drawing()
                    .line(new Spot(0.0D, -3.0D), new Spot(1.5D, -3.0D), false).drawing()
                    .line(new Spot(-1.5D, -2.0D), new Spot(1.5D, -2.0D), false).drawing();
            for (Mark mark : List.of(new Mark(start, Sign.ANYTHING, 2), new Mark(new Spot(0.0D, -5.0D), Sign.MATTER, 0, "#c:raw_materials"), new Mark(Spot.CENTER, Sign.SIGNAL, 0))) {
                drawing = drawing.mark(mark).drawing();
            }
            drawn(level, cut, drawing);
            witnesses(level, anchor, Items.QUARTZ);
            ((RuneAnchorBlockEntity) level.getBlockEntity(anchor)).execute(level);
        });
        run(100, () -> { });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(taught.getX() + 0.5D, 206.0D, taught.getZ() - 12.5D), 0.0F, 42.0F);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            shot("lists-floor-" + size[0]);
            wardScene(minecraft, taught, "list", size);
            wardScene(minecraft, cut, "list-cut", size);
        }
        resize(minecraft, SIZES[0]);
        for (BlockPos pos : List.of(taught, cut)) {
            server(minecraft, player -> {
                player.setShiftKeyDown(true);
                player.serverLevel().getBlockState(pos).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
                player.setShiftKeyDown(false);
            });
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
            for (int i = 0; i < 20; i++) {
                run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
            }
            shot("scenes-list-function" + (pos == cut ? "-cut" : ""));
            run(4, () -> ((RitualSceneScreen) minecraft.screen).read(false));
            for (int i = 0; i < 5; i++) {
                run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
            }
            shot("scenes-list-words" + (pos == cut ? "-cut" : ""));
            for (int i = 0; i < 20; i++) {
                run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
            }
            shot("scenes-list-words-end" + (pos == cut ? "-cut" : ""));
            close(minecraft);
        }
        // The dots of what is listed are stacks, and the functions stand on the right.
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, taught, new Spot(4.5D, -5.0D), new Spot(2.0D, -5.0D), new ItemStack(ModItems.CHALK.get(), 32));
            useInstrument(minecraft, taught, new Spot(2.0D, -5.0D));
            run(12, () -> hoverWidget(minecraft, Sign.MISSING.translationKey()));
            shot("lists-palette-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        aim(minecraft, taught, new Spot(1.5D, -7.0D), new Spot(0.0D, -7.0D), new ItemStack(ModItems.CHALK.get(), 32));
        useInstrument(minecraft, taught, new Spot(0.0D, -7.0D));
        run(12, () -> { });
        shot("lists-palette-start");
        close(minecraft);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            drawn(player.serverLevel(), cut, ChalkDrawing.EMPTY.line(start, Spot.CENTER, false).drawing().mark(new Mark(start, Sign.FOES, 0)).drawing().mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing());
        });
        run(40, () -> { });
        wardScene(minecraft, cut, "list-whole", SIZES[0]);
        // What comes next is said for a list and for a Roll that are not ready.
        ChalkDrawing bare = ChalkDrawing.EMPTY.line(start, Spot.CENTER, false).drawing().mark(new Mark(start, Sign.ROLL, 0)).drawing();
        ChalkDrawing people = Lessons.of("people").steps().getLast().after();
        ChalkDrawing roll = Lessons.of("roll").steps().getLast().after();
        ChalkDrawing more = roll.line(new Spot(3.0D, 0.0D), new Spot(5.0D, 0.0D), false).drawing();
        Map<String, ChalkDrawing> unfinished = new LinkedHashMap<>();
        unfinished.put("list-no-signal", bare);
        unfinished.put("list-nobody", people);
        unfinished.put("roll-more", more);
        unfinished.put("roll-signed", roll);
        unfinished.forEach((name, drawing) -> {
            server(minecraft, player -> {
                drawn(player.serverLevel(), cut, drawing);
                if (name.equals("roll-signed")) {
                    ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(cut)).execute(player.serverLevel(), player);
                }
            });
            run(40, () -> { });
            wardScene(minecraft, cut, name, SIZES[0]);
        });
        for (Lesson lesson : List.of(Lessons.of("list"), Lessons.of("people"))) {
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + "-" + (step + 1));
            }
            run(2, () -> ((GuideScreen) minecraft.screen).list());
            shot("guide-topics-" + lesson.id());
            close(minecraft);
            resize(minecraft, SIZES[1]);
            run(4, () -> GuideScreen.open(lesson));
            step(minecraft, 5, 1.0D, lesson.id() + "-small-6");
            close(minecraft);
            resize(minecraft, SIZES[0]);
        }
    }

    /** Three lists of people in an empty house: without the symbol, with it, and with its dots. */
    private static void maybe(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        Spot on = new Spot(0.0D, -2.0D);
        ChalkDrawing people = Lessons.of("people").steps().getLast().after();
        Map<String, ChalkDrawing> lists = new LinkedHashMap<>();
        lists.put("usual", people);
        lists.put("nothing", people.mark(new Mark(on, Sign.MAYBE, 0)).drawing());
        lists.put("otherwise", people.mark(new Mark(on, Sign.MAYBE, 2)).drawing());
        List<BlockPos> places = List.of(STAGE.offset(-11, 0, 10), STAGE.offset(11, 0, 10));
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            correspondence(level, anchor);
            drawn(level, anchor, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            int next = 0;
            for (BlockPos place : places) {
                drawn(level, place, List.copyOf(lists.values()).get(next++));
                for (int i = 1; i < 6; i++) {
                    level.setBlockAndUpdate(place.south(i), Blocks.REDSTONE_WIRE.defaultBlockState());
                }
            }
            witnesses(level, anchor, Items.QUARTZ);
            ((RuneAnchorBlockEntity) level.getBlockEntity(anchor)).execute(level);
        });
        run(100, () -> { });
        int next = 0;
        for (String name : lists.keySet()) {
            BlockPos place = places.get(next++ % places.size());
            // The third one takes the place of the first, because the network reaches no farther.
            server(minecraft, player -> drawn(player.serverLevel(), place, lists.get(name)));
            run(100, () -> { });
            for (int[] size : SIZES) {
                resize(minecraft, size);
                stand(minecraft, new Vec3(place.getX() + 0.5D, 206.0D, place.getZ() - 8.5D), 0.0F, 42.0F);
                run(10, () -> minecraft.gui.getChat().clearMessages(false));
                shot("maybe-floor-" + name + "-" + size[0]);
                wardScene(minecraft, place, "maybe-" + name, size);
            }
            resize(minecraft, SIZES[0]);
            server(minecraft, player -> {
                player.setShiftKeyDown(true);
                player.serverLevel().getBlockState(place).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(place), Direction.NORTH, place, false));
                player.setShiftKeyDown(false);
            });
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
            for (boolean code : new boolean[]{true, false}) {
                run(4, () -> ((RitualSceneScreen) minecraft.screen).read(code));
                for (int i = 0; i < 20; i++) {
                    run(1, () -> minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0D + 160.0D, minecraft.screen.height / 2.0D, 0.0D, -1.0D));
                }
                shot("maybe-" + (code ? "function-" : "words-") + name);
            }
            close(minecraft);
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, places.get(1), new Spot(1.5D, -2.0D), on, new ItemStack(ModItems.CHALK.get(), 32));
            useInstrument(minecraft, places.get(1), on);
            run(12, () -> hoverWidget(minecraft, Sign.MAYBE.translationKey()));
            shot("maybe-palette-tooltip-" + size[0]);
            close(minecraft);
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(Lessons.of("maybe")));
            for (int step = 0; step < Lessons.of("maybe").steps().size(); step++) {
                step(minecraft, step, 1.0D, "maybe-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A wall with ores, and a drawing that takes them to a chest: first with holes, and then with stone in their place. */
    private static void haul(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        ChalkDrawing both = Lessons.of("haul").steps().getLast().after();
        ChalkDrawing one = new ChalkDrawing(both.strokes().subList(0, 2), both.marks().subList(0, 2));
        for (boolean fills : new boolean[]{false, true}) {
            String name = fills ? "haul-filled" : "haul";
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                Clearable.tryClear(level.getBlockEntity(anchor.east()));
                tiles(level);
                player.getInventory().clearContent();
                for (int x = -4; x <= 4; x++) {
                    for (int y = 0; y <= 2; y++) {
                        for (int z = 6; z <= 8; z++) {
                            // Those behind the first ones cannot be seen.
                            Block ore = y != 1 || x % 2 != 0 ? Blocks.STONE : x == 0 ? Blocks.GOLD_ORE : x < 0 ? Blocks.IRON_ORE : Blocks.COAL_ORE;
                            level.setBlockAndUpdate(anchor.offset(x, y, z), ore.defaultBlockState());
                        }
                    }
                }
                drawn(level, anchor, fills ? both : one);
                level.setBlockAndUpdate(anchor.east(), Blocks.BARREL.defaultBlockState());
                level.setBlockAndUpdate(anchor.west(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
                ((RemainderCisternBlockEntity) level.getBlockEntity(anchor.west())).add(20);
                ((Container) level.getBlockEntity(anchor.east())).setItem(0, fills ? new ItemStack(Items.COBBLESTONE, 3) : ItemStack.EMPTY);
            });
            for (int[] size : SIZES) {
                wardScene(minecraft, anchor, name, size);
            }
            resize(minecraft, SIZES[0]);
            stand(minecraft, new Vec3(anchor.getX() + 0.5D, 204.0D, anchor.getZ() - 5.5D), 0.0F, 25.0F);
            run(20, () -> minecraft.gui.getChat().clearMessages(false));
            Consumer<ServerPlayer> touch = player -> player.serverLevel().getBlockState(anchor).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.NORTH, anchor, false));
            server(minecraft, touch);
            run(6, () -> { });
            shot(name + "-look");
            run(35, () -> { });
            server(minecraft, touch);
            run(fills ? 50 : 25, () -> { });
            shot(name + "-works");
            wardScene(minecraft, anchor, name + "-works", SIZES[0]);
            server(minecraft, player -> RitualScenes.open(player, anchor));
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
            shot(name + "-function");
            close(minecraft);
            server(minecraft, player -> RitualScenes.openLibrary(player));
            STEPS.add(() -> minecraft.screen != null && waited > 25);
            shot(name + "-library");
            close(minecraft);
            stand(minecraft, new Vec3(anchor.getX() + 0.5D, 204.0D, anchor.getZ() - 5.5D), 0.0F, 25.0F);
            run(120, () -> { });
            shot(name + "-done");
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            Spot what = new Spot(0.0D, -3.0D);
            aim(minecraft, anchor, new Spot(1.5D, -3.0D), what, new ItemStack(ModItems.CHALK.get(), 32));
            server(minecraft, player -> player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_ORE)));
            useInstrument(minecraft, anchor, what);
            shot("haul-palette-" + size[0]);
            close(minecraft);
            run(4, () -> GuideScreen.open(Lessons.of("haul")));
            for (int step = 0; step < Lessons.of("haul").steps().size(); step++) {
                step(minecraft, step, 1.0D, "haul-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A wall that becomes another one where it stands: by a stonecutter, and by a furnace that runs out of fuel. */
    private static void turn(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 9);
        ChalkDrawing taught = Lessons.of("turn").steps().getLast().after();
        for (boolean burns : new boolean[]{false, true}) {
            String name = burns ? "turn-fire" : "turn";
            Block wall = burns ? Blocks.COBBLESTONE : Blocks.STONE;
            server(minecraft, player -> {
                ServerLevel level = player.serverLevel();
                Clearable.tryClear(level.getBlockEntity(anchor.east()));
                tiles(level);
                player.getInventory().clearContent();
                BlockPos.betweenClosed(anchor.offset(-4, 0, 6), anchor.offset(4, 2, 6)).forEach(pos -> level.setBlockAndUpdate(pos, wall.defaultBlockState()));
                drawn(level, anchor, !burns ? taught : new ChalkDrawing(taught.strokes(), taught.marks().stream().map(mark -> new Mark(mark.spot(), mark.sign(), mark.dots(),
                        mark.sign() == Sign.BLOCK ? "minecraft:cobblestone" : "minecraft:stone")).toList()));
                level.setBlockAndUpdate(anchor.east(), (burns ? Blocks.FURNACE : Blocks.STONECUTTER).defaultBlockState());
                level.setBlockAndUpdate(anchor.west(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
                ((RemainderCisternBlockEntity) level.getBlockEntity(anchor.west())).add(20);
                if (burns) {
                    ((Container) level.getBlockEntity(anchor.east())).setItem(1, new ItemStack(Items.COAL, 2));
                }
            });
            for (int[] size : SIZES) {
                wardScene(minecraft, anchor, name, size);
            }
            resize(minecraft, SIZES[0]);
            effect(minecraft, anchor, name, 0.3D, 0.9D);
            stand(minecraft, new Vec3(anchor.getX() + 0.5D, 204.0D, anchor.getZ() - 5.5D), 0.0F, 25.0F);
            run(20, () -> minecraft.gui.getChat().clearMessages(false));
            Consumer<ServerPlayer> touch = player -> player.serverLevel().getBlockState(anchor).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.NORTH, anchor, false));
            server(minecraft, touch);
            run(6, () -> { });
            shot(name + "-look");
            run(35, () -> { });
            server(minecraft, touch);
            run(burns ? 50 : 24, () -> { });
            shot(name + "-works");
            wardScene(minecraft, anchor, name + "-works", SIZES[0]);
            server(minecraft, player -> RitualScenes.open(player, anchor));
            STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
            shot(name + "-function");
            close(minecraft);
            server(minecraft, player -> RitualScenes.openLibrary(player));
            STEPS.add(() -> minecraft.screen != null && waited > 25);
            shot(name + "-library");
            close(minecraft);
            stand(minecraft, new Vec3(anchor.getX() + 0.5D, 204.0D, anchor.getZ() - 5.5D), 0.0F, 25.0F);
            run(60, () -> { });
            shot(name + "-done");
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(Lessons.of("turn")));
            for (int step = 0; step < Lessons.of("turn").steps().size(); step++) {
                step(minecraft, step, 1.0D, "turn-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** An Anchor whose bell tells that somebody came: the palette, the screen, the words in the chat, and the lesson. */
    private static void calls(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos center = STAGE.offset(0, 0, 10);
        BlockPos bell = STAGE.offset(11, 0, 11);
        BlockPos roll = STAGE.offset(-11, 0, 4);
        ChalkDrawing drawing = Lessons.of("call").steps().getLast().after();
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            correspondence(level, center);
            drawn(level, center, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
            witnesses(level, center, Items.QUARTZ);
            ((RuneAnchorBlockEntity) level.getBlockEntity(center)).execute(level);
            drawn(level, roll, Lessons.of("roll").steps().getLast().after());
            ((RuneAnchorBlockEntity) level.getBlockEntity(roll)).execute(level, player);
            drawn(level, bell, drawing);
        });
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(bell.getX() + 0.5D, 205.0D, bell.getZ() - 9.5D), 0.0F, 40.0F);
        run(160, () -> minecraft.gui.getChat().clearMessages(false));
        shot("calls-before");
        stand(minecraft, new Vec3(bell.getX() + 0.5D, bell.getY(), bell.getZ() - 2.5D), 0.0F, 45.0F);
        run(70, () -> { });
        shot("calls-after");
        wardScene(minecraft, roll, "roll-calls", SIZES[0]);
        for (int[] size : SIZES) {
            wardScene(minecraft, bell, "call-" + size[0], size, 3.0D);
            resize(minecraft, size);
            aim(minecraft, bell, new Spot(0.0D, 1.5D), Spot.CENTER, new ItemStack(ModItems.CHALK.get(), 32));
            useInstrument(minecraft, bell, Spot.CENTER);
            run(12, () -> hoverWidget(minecraft, Sign.CALL.translationKey()));
            shot("calls-palette-" + size[0]);
            close(minecraft);
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            Lesson lesson = Lessons.of("call");
            run(4, () -> GuideScreen.open(lesson));
            for (int step : new int[]{2, 5, 7}) {
                step(minecraft, step, 1.0D, "call-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A network that feels: a lamp by day and by night, a door before and after its owner comes, and a circle that picks things up. */
    private static void senses(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        BlockPos lamp = STAGE.offset(11, 0, 11);
        BlockPos door = STAGE.offset(-11, 0, 14);
        // Where the lamp was: the area of a Center goes no further.
        BlockPos floor = lamp;
        BlockPos roll = STAGE.offset(-11, 0, 4);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            player.getInventory().clearContent();
            correspondence(level, anchor);
            drawn(level, anchor, signed(polygon(ring(4.0D), 4, 3.0D, 0.0D), 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            level.setBlockAndUpdate(anchor.below(), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(anchor.below(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(anchor.below(2))).add(4);
            drawn(level, lamp, Lessons.of("night").steps().getLast().after());
            level.setBlockAndUpdate(lamp.east(), Blocks.COPPER_BULB.defaultBlockState());
            drawn(level, door, Lessons.of("door").steps().getLast().after());
            BlockState iron = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST);
            level.setBlock(door.east(), iron, Block.UPDATE_CLIENTS);
            level.setBlock(door.east().above(), iron.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
            witnesses(level, anchor, Items.QUARTZ);
            ((RuneAnchorBlockEntity) level.getBlockEntity(anchor)).execute(level);
        });
        resize(minecraft, SIZES[0]);
        run(60, () -> { });
        for (long time : new long[]{6_000L, 18_000L}) {
            server(minecraft, player -> player.serverLevel().setDayTime(time));
            stand(minecraft, new Vec3(lamp.getX() + 0.5D, 205.0D, lamp.getZ() - 9.5D), 0.0F, 40.0F);
            run(60, () -> minecraft.gui.getChat().clearMessages(false));
            shot("senses-lamp-" + (time == 6_000L ? "noon" : "midnight"));
            wardScene(minecraft, lamp, "night-" + (time == 6_000L ? "noon" : "midnight"), SIZES[0]);
        }
        wardScene(minecraft, lamp, "night-midnight-small", SIZES[1]);
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.serverLevel().setDayTime(3_000L);
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, lamp, new Spot(1.5D, -2.0D), new Spot(0.0D, -2.0D), new ItemStack(ModItems.CHALK.get(), 32));
            server(minecraft, player -> player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.RAW_IRON)));
            useInstrument(minecraft, lamp, new Spot(0.0D, -2.0D));
            for (Sign sign : List.of(Sign.LIGHT, Sign.NIGHT, Sign.RAIN)) {
                run(12, () -> hoverWidget(minecraft, sign.translationKey()));
                shot("senses-palette-tooltip-" + sign.id() + "-" + size[0]);
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.serverLevel().setBlockAndUpdate(lamp.east(), Blocks.AIR.defaultBlockState());
            drawn(player.serverLevel(), floor, Lessons.of("gather").steps().getLast().after());
        });
        // Beside the door, first without a signature.
        for (boolean signs : new boolean[]{false, true}) {
            if (signs) {
                server(minecraft, player -> {
                    drawn(player.serverLevel(), roll, Lessons.of("roll").steps().getLast().after());
                    ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(roll)).execute(player.serverLevel(), player);
                });
                run(130, () -> { });
                wardScene(minecraft, roll, "roll-agrees", SIZES[0]);
            }
            stand(minecraft, door.getCenter().add(-0.5D, -0.5D, -3.0D), -18.0F, 25.0F);
            run(60, () -> minecraft.gui.getChat().clearMessages(false));
            shot("senses-door-" + (signs ? "signed" : "stranger"));
            // Near enough to be felt.
            wardScene(minecraft, door, "door-" + (signs ? "signed" : "stranger"), SIZES[0], 3.0D);
        }
        server(minecraft, player -> {
            player.serverLevel().addFreshEntity(new ItemEntity(player.serverLevel(), floor.getX() + 2.5D, floor.getY(), floor.getZ() - 1.5D, new ItemStack(Items.WHEAT, 20), 0.0D, 0.0D, 0.0D));
            ItemEntity thrown = player.drop(new ItemStack(Items.EMERALD, 3), false, true);
            thrown.setPos(floor.getX() - 1.5D, floor.getY(), floor.getZ() - 1.5D);
            thrown.setDeltaMovement(Vec3.ZERO);
        });
        stand(minecraft, new Vec3(floor.getX() + 0.5D, 205.0D, floor.getZ() - 9.5D), 0.0F, 40.0F);
        run(20, () -> { });
        shot("senses-floor-before");
        run(70, () -> { });
        STEPS.add(() -> minecraft.level.getEntitiesOfClass(ItemEntity.class, new AABB(floor).inflate(6.0D)).isEmpty() || waited > 100);
        run(10, () -> { });
        shot("senses-floor-after");
        wardScene(minecraft, floor, "gather", SIZES[0]);
        server(minecraft, player -> {
            ItemEntity thrown = player.drop(new ItemStack(Items.EMERALD, 3), false, true);
            thrown.setPos(floor.getX() - 1.5D, floor.getY(), floor.getZ() - 1.5D);
            thrown.setDeltaMovement(Vec3.ZERO);
            thrown.setPickUpDelay(40);
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(roll)).setDrawing(ChalkDrawing.EMPTY);
        });
        run(220, () -> { });
        wardScene(minecraft, floor, "gather-not-signed", SIZES[0]);
        server(minecraft, player -> drawn(player.serverLevel(), floor, new ChalkDrawing(Lessons.of("gather").steps().getLast().after().strokes().stream()
                .filter(Stroke.Line.class::isInstance).toList(), Lessons.of("gather").steps().getLast().after().marks())));
        run(40, () -> { });
        wardScene(minecraft, floor, "gather-no-ring", SIZES[0]);
        resize(minecraft, SIZES[0]);
        for (Lesson lesson : List.of(Lessons.of("night"), Lessons.of("door"), Lessons.of("gather"))) {
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, lesson.id() + "-" + (step + 1));
            }
            run(2, () -> ((GuideScreen) minecraft.screen).list());
            shot("guide-topics-" + lesson.id());
            close(minecraft);
            resize(minecraft, SIZES[1]);
            run(4, () -> GuideScreen.open(lesson));
            step(minecraft, 4, 1.0D, lesson.id() + "-small-5");
            close(minecraft);
            resize(minecraft, SIZES[0]);
        }
    }

    private static void wardScene(Minecraft minecraft, BlockPos pos, String name, int[] size) {
        wardScene(minecraft, pos, name, size, 5.5D);
    }

    private static void wardScene(Minecraft minecraft, BlockPos pos, String name, int[] size, double away) {
        resize(minecraft, size);
        stand(minecraft, pos.getCenter().add(0.0D, away < 5.0D ? -0.5D : 1.5D, -away), 0.0F, 30.0F);
        run(30, () -> { });
        server(minecraft, player -> {
            player.setShiftKeyDown(true);
            player.serverLevel().getBlockState(pos).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            player.setShiftKeyDown(false);
        });
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(2, () -> ((RitualSceneScreen) minecraft.screen).showWriting(1.0D));
        shot("scenes-" + name + "-" + size[0]);
        close(minecraft);
    }

    /** Every lesson at its end, some of them on their way, and each way into the guide. */
    private static void guide(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        BlockPos table = STAGE.offset(-7, 0, 2);
        resize(minecraft, SIZES[0]);
        for (Lesson lesson : Lessons.ALL) {
            run(4, () -> GuideScreen.open(lesson));
            step(minecraft, lesson.steps().size() - 1, 1.0D, lesson.id() + "-end");
            close(minecraft);
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(Lessons.of("triangle")));
            step(minecraft, 1, 0.5D, "triangle-ruler-" + size[0]);
            run(2, () -> ((GuideScreen) minecraft.screen).list());
            shot("guide-topics-" + size[0]);
            close(minecraft);
            run(4, () -> GuideScreen.open(Lessons.of("correspondence")));
            step(minecraft, 2, 0.5D, "correspondence-builds-" + size[0]);
            close(minecraft);
            run(4, () -> GuideScreen.open(Lessons.of("sheet")));
            step(minecraft, Lessons.of("sheet").steps().size() - 1, 0.2D, "sheet-carries-" + size[0]);
            if (size != SIZES[0]) {
                run(4, () -> ((Button) widget(minecraft, "guide.mathmod.screen.steps")).onPress());
                shot("guide-steps-" + size[0]);
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        run(4, () -> GuideScreen.open(Lessons.of("jump")));
        for (double share : new double[]{0.3D, 0.5D}) {
            step(minecraft, Lessons.of("jump").steps().size() - 1, share, "jump-" + Math.round(share * 100));
        }
        close(minecraft);
        run(4, () -> GuideScreen.open(Lessons.of("lathe")));
        step(minecraft, Lessons.of("lathe").steps().size() - 1, 0.5D, "lathe-builds");
        close(minecraft);

        run(4, () -> GuideScreen.open(Lessons.of("choir")));
        step(minecraft, 5, 1.0D, "choir-tuned");
        close(minecraft);

        // The table must have no drawing around it, also none of an earlier group around the stage.
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(-80, -1, -70), STAGE.offset(80, 6, 80))) {
                if (level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity || level.getBlockEntity(pos) instanceof RitualSheetBlockEntity) {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
            level.setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        });
        stand(minecraft, new Vec3(table.getX() + 0.5D, 201.0D, table.getZ() - 1.5D), 0.0F, 30.0F);
        server(minecraft, player -> {
            player.setShiftKeyDown(true);
            player.serverLevel().getBlockState(table).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(table), Direction.NORTH, table, false));
            player.setShiftKeyDown(false);
        });
        STEPS.add(() -> minecraft.screen instanceof GuideScreen screen && screen.lesson().id().equals("points") && waited > 10);
        run(1, () -> ((GuideScreen) minecraft.screen).showStep(0, 1.0D));
        shot("guide-from-table");
        close(minecraft);

        server(minecraft, player -> {
            correspondence(player.serverLevel(), anchor);
            drawn(player.serverLevel(), anchor, sightCircle());
        });
        for (int[] size : SIZES) {
            scene(minecraft, anchor, "guide-button", size, 1.0D);
            run(4, () -> {
                AbstractWidget button = widget(minecraft, "guide.mathmod.screen.open");
                moveCursor(minecraft, button.getX() + 7.0D, button.getY() + 8.0D);
            });
            shot("guide-button-tooltip-" + size[0]);
            run(6, () -> ((Button) widget(minecraft, "guide.mathmod.screen.open")).onPress());
            run(6, () -> {
                expect(((GuideScreen) minecraft.screen).lesson().id().equals("correspondence"), "the altar opens its lesson");
                minecraft.screen.keyPressed(GLFW.GLFW_KEY_ESCAPE, 0, 0);
            });
            run(6, () -> expect(minecraft.screen instanceof RitualSceneScreen, "the guide goes back to the ritual"));
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        BlockPos free = STAGE.offset(-12, 0, 10);
        Spot corner = Spot.CENTER.at(2.5D, 0.0D);
        server(minecraft, player -> drawn(player.serverLevel(), free, polygon(ChalkDrawing.EMPTY, 3, 2.5D, 0.0D)));
        aim(minecraft, free, corner.toward(Spot.CENTER, -0.5D), corner, new ItemStack(ModItems.CHALK.get(), 32));
        useInstrument(minecraft, free, corner);
        shot("guide-palette");
        run(6, () -> ((Button) widget(minecraft, "guide.mathmod.screen.open")).onPress());
        run(6, () -> expect(((GuideScreen) minecraft.screen).lesson().id().equals("symbols"), "the palette opens the lesson of the symbols"));
        close(minecraft);

        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.DRAWING_COMPASS.get()));
        });
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 151);
        });
        shot("guide-item-tooltip");
        run(6, () -> minecraft.keyboardHandler.keyPress(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_W, 0, GLFW.GLFW_PRESS, 0));
        run(6, () -> {
            expect(minecraft.screen instanceof GuideScreen screen && screen.lesson().id().equals("triangle"), "the key opens the lesson of the compass");
            minecraft.screen.keyPressed(GLFW.GLFW_KEY_ESCAPE, 0, 0);
        });
        run(6, () -> expect(minecraft.screen instanceof InventoryScreen, "the guide goes back to the inventory"));
        close(minecraft);
        server(minecraft, player -> player.getInventory().clearContent());
    }

    private static void step(Minecraft minecraft, int step, double share, String name) {
        run(4, () -> {
            moveCursor(minecraft, 1.0D, 1.0D);
            ((GuideScreen) minecraft.screen).showStep(step, share);
        });
        shot("guide-" + name);
    }

    private static void expect(boolean holds, String what) {
        if (!holds) {
            throw new IllegalStateException("Not so: " + what);
        }
    }

    private static void scene(Minecraft minecraft, BlockPos pos, String name, int[] size, double share) {
        resize(minecraft, size);
        stand(minecraft, new Vec3(pos.getX() + 0.5D, 202.0D, pos.getZ() - 5.5D), 0.0F, 30.0F);
        server(minecraft, player -> {
            player.setShiftKeyDown(true);
            player.serverLevel().getBlockState(pos).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            player.setShiftKeyDown(false);
        });
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(2, () -> ((RitualSceneScreen) minecraft.screen).showWriting(share));
        shot("scenes-" + name + "-" + size[0]);
    }

    /** What a magic would do now, at some shares of its time, and with the pointer on the first thing that it names. */
    private static void effect(Minecraft minecraft, BlockPos pos, String name, double... shares) {
        scene(minecraft, pos, "effect-" + name + "-writing", SIZES[0], 1.0D);
        for (double share : shares) {
            run(12, () -> ((RitualSceneScreen) minecraft.screen).showEffect(share));
            shot("scenes-effect-" + name + "-" + Math.round(share * 100));
        }
        run(4, () -> {
            RitualSceneScreen screen = (RitualSceneScreen) minecraft.screen;
            for (int y = 0; y < screen.height; y += 4) {
                for (int x = 0; x < screen.width; x += 4) {
                    if (screen.targetAt(x, y).isPresent()) {
                        moveCursor(minecraft, x + 4.0D, y + 4.0D);
                        return;
                    }
                }
            }
            throw new IllegalStateException("the effect names nothing: " + name);
        });
        shot("scenes-effect-" + name + "-tooltip");
        run(4, () -> moveCursor(minecraft, 1.0D, 1.0D));
        close(minecraft);
    }

    private static void pig(ServerLevel level, BlockPos pos) {
        var pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 30.0F, 0.0F);
        level.addFreshEntity(pig);
    }

    /** Lava and Remainder in the store, blocks that obey, a sign that counts, a hasty drawing, and the palette with a bucket. */
    private static void vessels(Minecraft minecraft, BlockPos anchor) {
        BlockPos row = STAGE.offset(8, 0, 14);
        BlockPos floor = STAGE.offset(-11, 0, 8);
        BlockPos wall = STAGE.offset(5, 2, 3);
        Mark here = new Mark(Spot.CENTER, Sign.HERE, 0);
        Mark there = new Mark(Spot.CENTER, Sign.NETWORK, 0);
        Mark lava = new Mark(Spot.CENTER, Sign.LIQUID, 0, "minecraft:lava");
        ChalkDrawing store = signed(polygon(ChalkDrawing.EMPTY, 4, 2.0D, 0.0D), 2.0D, 0.0D, new Mark(Spot.CENTER, Sign.ANYTHING, 0), there, null, null);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setBlockAndUpdate(row, Blocks.LAVA_CAULDRON.defaultBlockState());
            sheet(level, row, Direction.NORTH, straight(lava, there));
            level.setBlockAndUpdate(row.east(), Blocks.CAULDRON.defaultBlockState());
            sheet(level, row.east(), Direction.NORTH, store);
            level.setBlockAndUpdate(row.east(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(row.east(2))).add(20);
            sheet(level, row.east(2), Direction.NORTH, store);
            level.setBlockAndUpdate(row.east(3), Blocks.COPPER_BULB.defaultBlockState());
            sheet(level, row.east(3), Direction.NORTH, straight(new Mark(Spot.CENTER, Sign.WORKING, 0), here));
            level.setBlockAndUpdate(row.east(4), Blocks.REDSTONE_LAMP.defaultBlockState());
            sheet(level, row.east(4), Direction.NORTH, signed(polygon(ChalkDrawing.EMPTY, 3, 2.0D, 0.0D), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.SIGNAL, 0), here, new Mark(Spot.CENTER, Sign.AMOUNT, 4)));
            level.setBlockAndUpdate(row.east(5), Blocks.OAK_SIGN.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 8));
            sheet(level, row.east(5), Direction.UP, signed(polygon(ChalkDrawing.EMPTY, 5, 2.0D, 0.0D), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:cobblestone"), null, null, new Mark(Spot.CENTER, Sign.COUNT, 8), null)
                    .mark(new Mark(Spot.CENTER, Sign.NOTE, 0)).drawing());
            drawn(level, floor, signed(polygon(ChalkDrawing.EMPTY, 3, 2.5D, 0.0D), 2.5D, 0.0D, lava, here, new Mark(Spot.CENTER, Sign.AMOUNT, 2))
                    .mark(new Mark(Spot.CENTER, Sign.IMPULSE, 3)).drawing());
            ((RuneAnchorBlockEntity) level.getBlockEntity(anchor)).center().turn(floor, 0);
        });
        run(120, () -> { });
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(row.getX() + 3.0D, 201.0D, row.getZ() - 3.2D), 0.0F, 26.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        for (int i = 0; i < 5; i++) {
            use(minecraft, row.east(i).north());
        }
        shot("network-vessels-row");
        stand(minecraft, new Vec3(floor.getX() + 0.5D, 204.0D, floor.getZ() - 5.5D), 0.0F, 42.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        inspect(minecraft, floor);
        shot("network-vessels-floor");
        stand(minecraft, new Vec3(wall.getX() + 0.5D, wall.getY() - 1.0D, wall.getZ() - 1.6D), 0.0F, 4.0F);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            use(minecraft, wall);
            STEPS.add(() -> minecraft.screen instanceof NetworkBoardScreen && waited > 15);
            run(4, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 19, screen.getGuiTop() + 53);
            });
            shot("network-vessels-tooltip-" + size[0]);
            close(minecraft);
        }
        Spot free = Spot.CENTER.at(2.5D, 0.0D);
        server(minecraft, player -> {
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(floor)).setDrawing(polygon(ChalkDrawing.EMPTY, 3, 2.5D, 0.0D));
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.LAVA_BUCKET));
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            aim(minecraft, floor, free.toward(Spot.CENTER, -0.5D), free, new ItemStack(ModItems.CHALK.get(), 32));
            useInstrument(minecraft, floor, free);
            shot("network-vessels-palette-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    private static ChalkDrawing straight(Mark what, Mark where) {
        return signed(ChalkDrawing.EMPTY.line(new Spot(0.0D, -2.0D), new Spot(0.0D, 2.0D), false).drawing(), 2.0D, 0.0D, what, where);
    }

    private static ChalkDrawing hexagon(String made, Mark goal) {
        return signed(polygon(ChalkDrawing.EMPTY, 6, 2.5D, 0.0D), 2.5D, 0.0D, new Mark(Spot.CENTER, Sign.MATTER, 0, made), null, null, null, null, goal);
    }

    private static void network(Minecraft minecraft, BlockPos anchor, String name, int[] size, BiConsumer<Minecraft, BlockPos> act) {
        resize(minecraft, size);
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 207.0D, anchor.getZ() - 9.5D), 0.0F, 36.0F);
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        act.accept(minecraft, anchor);
        shot("network-" + name + "-" + size[0]);
    }

    private static void sheet(ServerLevel level, BlockPos carrier, Direction side, ChalkDrawing drawing) {
        level.setBlockAndUpdate(carrier.relative(side), ModBlocks.RITUAL_SHEET.get().defaultBlockState().setValue(RitualSheetBlock.FACING, side));
        ((RitualSheetBlockEntity) level.getBlockEntity(carrier.relative(side))).copy(drawing);
        level.sendBlockUpdated(carrier.relative(side), level.getBlockState(carrier.relative(side)), level.getBlockState(carrier.relative(side)), Block.UPDATE_ALL);
    }

    /** The Triangulation: a station without witnesses, ready, marked and alone, then the closed triangle, a trip and a corner that fell. */
    private static void stations(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos near = STAGE.offset(0, 0, 4);
        List<BlockPos> others = List.of(STAGE.offset(-12, 0, 15), STAGE.offset(12, 0, 15));
        server(minecraft, player -> {
            tiles(player.serverLevel());
            station(player.serverLevel(), near, Items.AIR);
        });
        ritual(minecraft, near, "station-empty", VisualCheckHarness::use);
        server(minecraft, player -> station(player.serverLevel(), near, Items.QUARTZ));
        ritual(minecraft, near, "station-ready", VisualCheckHarness::inspect);
        server(minecraft, player -> {
            others.forEach(corner -> station(player.serverLevel(), corner, Items.QUARTZ));
            for (BlockPos corner : List.of(near, others.getFirst(), others.getLast())) {
                offering(player.serverLevel(), corner, 16);
                drop(player.serverLevel(), corner, Items.ENDER_PEARL, 1);
            }
        });
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        use(minecraft, near);
        shot("rituals-station-marked");
        ritual(minecraft, near, "station-alone", VisualCheckHarness::use);
        others.forEach(corner -> use(minecraft, corner));
        run(80, () -> { });
        ritual(minecraft, near, "station-closed", VisualCheckHarness::inspect);

        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        run(5, () -> minecraft.options.hideGui = true);
        stand(minecraft, new Vec3(near.getX() + 0.5D, 212.0D, near.getZ() - 11.5D), 0.0F, 34.0F);
        run(40, () -> { });
        shot("rituals-station-net");
        stand(minecraft, new Vec3(near.getX() + 5.5D, 201.0D, near.getZ() - 5.5D), 40.0F, 8.0F);
        run(20, () -> { });
        shot("rituals-station-arch");
        run(5, () -> minecraft.options.hideGui = false);

        stand(minecraft, new Vec3(near.getX() - 0.5D, 200.0D, near.getZ() - 2.5D), 140.0F, 4.0F);
        use(minecraft, near);
        shot("rituals-station-look");
        stand(minecraft, new Vec3(near.getX() - 0.5D, 200.0D, near.getZ() - 2.5D), -25.0F, 4.0F);
        shot("rituals-station-leaves");
        use(minecraft, near);
        run(10, () -> { });
        shot("rituals-station-arrives");

        server(minecraft, player -> player.serverLevel().setBlockAndUpdate(near.offset(3, 4, 0), Blocks.AIR.defaultBlockState()));
        run(120, () -> { });
        ritual(minecraft, near, "station-left", VisualCheckHarness::inspect);
        server(minecraft, player -> {
            tiles(player.serverLevel());
            player.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(near).inflate(24.0D)).forEach(ItemEntity::discard);
        });
    }

    /** The station of the manual, with its chalk line from "I" to the gaze. */
    private static void station(ServerLevel level, BlockPos anchor, Item witness) {
        Spot north = new Spot(0.0D, -3.0D);
        Spot south = new Spot(0.0D, 3.0D);
        for (int side : new int[]{-1, 1}) {
            level.setBlockAndUpdate(anchor.offset(2 * side, 0, 0), ModBlocks.WITNESS_PEDESTAL.get().defaultBlockState());
            ((WitnessPedestalBlockEntity) level.getBlockEntity(anchor.offset(2 * side, 0, 0))).setItem(new ItemStack(witness));
            level.setBlockAndUpdate(anchor.offset(3 * side, 0, 0), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            for (int y = 1; y <= 3; y++) {
                level.setBlockAndUpdate(anchor.offset(3 * side, y, 0), Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            }
            level.setBlockAndUpdate(anchor.offset(3 * side, 4, 0), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            level.setBlockAndUpdate(anchor.offset(2 * side, 4, 0), Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
            level.setBlockAndUpdate(anchor.offset(side, 4, 0), Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
        }
        level.setBlockAndUpdate(anchor.above(4), Blocks.AMETHYST_BLOCK.defaultBlockState());
        drawn(level, anchor, ChalkDrawing.EMPTY.line(north, south, false).drawing()
                .mark(new Mark(north, Sign.SELF, 0)).drawing().mark(new Mark(south, Sign.GAZE, 0)).drawing());
    }

    /** The Harmonic Choir: untouched, with a silent voice, in tune, seen from outside, throwing pigs and throwing the player. */
    private static void choir(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        server(minecraft, player -> {
            tiles(player.serverLevel());
            noteBlocks(player.serverLevel(), anchor, 0, 0, 0, 0);
            drawn(player.serverLevel(), anchor, waveCircle(Sign.CREATURES));
        });
        ritual(minecraft, anchor, "choir-untouched", VisualCheckHarness::use);
        server(minecraft, player -> {
            noteBlocks(player.serverLevel(), anchor, 0, 12, 18, 24);
            player.serverLevel().setBlockAndUpdate(anchor.offset(4, 3, 4), Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
        });
        ritual(minecraft, anchor, "choir-odd", VisualCheckHarness::use);
        server(minecraft, player -> {
            player.serverLevel().setBlockAndUpdate(anchor.offset(4, 3, 4), Blocks.AIR.defaultBlockState());
            noteBlocks(player.serverLevel(), anchor, 0, 7, 4, 12);
        });
        run(120, () -> { });
        ritual(minecraft, anchor, "choir-ready", VisualCheckHarness::inspect);

        server(minecraft, player -> {
            pigs(player.serverLevel(), anchor);
            offering(player.serverLevel(), anchor, 32);
        });
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 203.0D, anchor.getZ() - 11.5D), 0.0F, 8.0F);
        // The notes only last a moment.
        use(minecraft, anchor, 3);
        shot("rituals-choir-sings");
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 212.0D, anchor.getZ() - 16.5D), 0.0F, 12.0F);
        server(minecraft, player -> pigs(player.serverLevel(), anchor));
        use(minecraft, anchor);
        shot("rituals-choir-pigs");

        server(minecraft, player -> {
            noPigs(player.serverLevel(), anchor);
            noteBlocks(player.serverLevel(), anchor, 0, 12, 19, 24);
            drawn(player.serverLevel(), anchor, waveCircle(Sign.SELF));
        });
        run(40, () -> { });
        run(5, () -> minecraft.options.hideGui = true);
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 208.0D, anchor.getZ() - 8.5D), 0.0F, 44.0F);
        shot("rituals-choir-above");
        stand(minecraft, new Vec3(anchor.getX() + 8.5D, 203.0D, anchor.getZ() - 8.5D), 45.0F, 16.0F);
        shot("rituals-choir-corner");
        run(5, () -> minecraft.options.hideGui = false);
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 200.0D, anchor.getZ() - 0.5D), 0.0F, 75.0F);
        use(minecraft, anchor);
        run(25, () -> { });
        shot("rituals-choir-flight");
        run(120, () -> { });
        shot("rituals-choir-landed");
    }

    /** The structure of the manual, with these notes clockwise from the northeast. */
    private static void noteBlocks(ServerLevel level, BlockPos anchor, int... notes) {
        Cell corner = new Cell(4, 0, -4);
        Cell side = new Cell(3, 0, -4);
        Cell other = new Cell(4, 0, -3);
        for (int note : notes) {
            level.setBlockAndUpdate(StructureScan.at(anchor, corner), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            level.setBlockAndUpdate(StructureScan.at(anchor, corner).above(), Blocks.AMETHYST_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(StructureScan.at(anchor, corner).above(2), Blocks.NOTE_BLOCK.defaultBlockState().setValue(NoteBlock.NOTE, note));
            for (Cell flank : List.of(side, other)) {
                level.setBlockAndUpdate(StructureScan.at(anchor, flank), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                level.setBlockAndUpdate(StructureScan.at(anchor, flank).above(), Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            }
            corner = corner.turned();
            side = side.turned();
            other = other.turned();
        }
    }

    /** A triangle that pushes up as strongly as half a wave says, with the wave to the north. */
    private static ChalkDrawing waveCircle(Sign who) {
        Spot wave = corner(3, 3.0D, 0.0D, 0);
        return polygon(ChalkDrawing.EMPTY, 3, 3.0D, 0.0D).circle(wave, wave.at(1.0D, 0.0D), false).drawing().circle(wave, wave.at(2.0D, 0.0D), false).drawing()
                .mark(new Mark(corner(3, 3.0D, 0.0D, 1), who, 0)).drawing().mark(new Mark(corner(3, 3.0D, 0.0D, 2), Sign.UP, 0)).drawing()
                .mark(new Mark(wave, Sign.WAVE, 0)).drawing()
                .mark(new Mark(wave.at(1.0D, 0.0D), Sign.TURN_0, 0)).drawing().mark(new Mark(wave.at(2.0D, 0.0D), Sign.TURN_4, 0)).drawing();
    }

    /** The Gnomon of Eratosthenes: without a pair or the sky, before and after its two hours, and a trip over the horizon. */
    private static void gnomon(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        BlockPos roof = anchor.offset(0, 4, -4);
        BlockPos east = anchor.offset(4, 2, 0);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            BlockPos.betweenClosed(roof, roof.above(40)).forEach(pos -> level.removeBlock(pos, false));
            needle(level, anchor);
            level.setBlockAndUpdate(roof, Blocks.DEEPSLATE_TILES.defaultBlockState());
            level.setBlockAndUpdate(east, Blocks.AIR.defaultBlockState());
        });
        ritual(minecraft, anchor, "gnomon-odd", VisualCheckHarness::use);
        server(minecraft, player -> {
            player.serverLevel().setBlockAndUpdate(roof, Blocks.AIR.defaultBlockState());
            player.serverLevel().setBlockAndUpdate(east, Blocks.AMETHYST_BLOCK.defaultBlockState());
        });
        run(120, () -> { });
        ritual(minecraft, anchor, "gnomon-waits", VisualCheckHarness::use);
        server(minecraft, player -> player.serverLevel().setDayTime(2_213L));
        run(25, () -> { });
        shot("rituals-gnomon-morning");
        ritual(minecraft, anchor, "gnomon-one", VisualCheckHarness::inspect);
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        run(5, () -> minecraft.options.hideGui = true);
        stand(minecraft, new Vec3(anchor.getX() + 5.5D, 202.0D, anchor.getZ() + 4.5D), 138.0F, 14.0F);
        shot("rituals-gnomon-shadow");
        run(5, () -> minecraft.options.hideGui = false);
        server(minecraft, player -> player.serverLevel().setDayTime(6_000L));
        run(25, () -> { });
        shot("rituals-gnomon-noon");
        ritual(minecraft, anchor, "gnomon-ready", VisualCheckHarness::inspect);

        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        run(5, () -> minecraft.options.hideGui = true);
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 208.0D, anchor.getZ() - 9.5D), 0.0F, 40.0F);
        shot("rituals-gnomon-above");
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 201.0D, anchor.getZ() + 6.5D), 180.0F, 6.0F);
        inspect(minecraft, anchor);
        shot("rituals-gnomon-dial");
        run(5, () -> minecraft.options.hideGui = false);

        server(minecraft, player -> {
            offering(player.serverLevel(), anchor, 32);
            drop(player.serverLevel(), anchor, Items.ENDER_PEARL, 1);
        });
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        stand(minecraft, new Vec3(anchor.getX() + 1.5D, 200.0D, anchor.getZ() - 1.5D), 45.0F, 8.0F);
        use(minecraft, anchor, 3);
        shot("rituals-gnomon-leaves");
        STEPS.add(() -> waited > 400 || minecraft.player.position().distanceTo(Vec3.atCenterOf(anchor)) > 100.0D);
        run(20, () -> { });
        shot("rituals-gnomon-arrives");
        run(100, () -> { });
        shot("rituals-gnomon-landed");
        goTo(minecraft, Level.OVERWORLD);
        server(minecraft, player -> tiles(player.serverLevel()));
    }

    /** The same Gnomon with the line that takes the sun: its words, its screen, the window of the chalk, the way from noon to sunset, and the lesson. */
    private static void sun(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        Lesson lesson = Lessons.of("sun");
        ItemStack chalk = new ItemStack(ModItems.CHALK.get());
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, level.getServer());
            tiles(level);
            BlockPos roof = anchor.offset(0, 4, -4);
            BlockPos.betweenClosed(roof, roof.above(40)).forEach(pos -> level.removeBlock(pos, false));
            needle(level, anchor);
            level.setDayTime(6_000L);
            drawn(level, anchor, lesson.steps().getLast().after());
        });
        ritual(minecraft, anchor, "sun-words", VisualCheckHarness::inspect);
        for (int[] size : SIZES) {
            scene(minecraft, anchor, "sun", size, 1.0D);
        }
        for (int[] size : SIZES) {
            resize(minecraft, size);
            near(minecraft, anchor);
            useItem(minecraft, anchor, chalk);
            run(4, () -> expect(minecraft.screen instanceof ChalkFunctionScreen, "white chalk opens the window"));
            slot(minecraft, Component.translatable(Sign.SUN.translationKey()));
            shot("sun-window-who-" + size[0]);
            slot(minecraft, Component.translatable(Sign.TURN_4.translationKey()));
            shot("sun-window-hour-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            offering(player.serverLevel(), anchor, 32);
            player.serverLevel().setDayTime(6_000L);
        });
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        stand(minecraft, new Vec3(anchor.getX() + 8.5D, 202.0D, anchor.getZ() + 0.5D), 90.0F, -12.0F);
        use(minecraft, anchor, 3);
        shot("sun-leaves");
        run(240, () -> { });
        shot("sun-on-its-way");
        STEPS.add(() -> waited > 600 || !SunCourse.runs(minecraft.getSingleplayerServer()));
        run(20, () -> minecraft.gui.getChat().clearMessages(false));
        shot("sun-sunset");
        server(minecraft, player -> expect(Math.floorMod(player.serverLevel().getDayTime(), 24_000L) > 11_000L && Math.floorMod(player.serverLevel().getDayTime(), 24_000L) < 14_000L, "the sun sets"));
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "sun-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, player.server);
            player.serverLevel().setDayTime(3_000L);
            tiles(player.serverLevel());
        });
    }

    /** The Disc of the lesson in a network that works: its words, its screen, what it does, the palette, the board, the dregs, and the lesson. */
    private static void alloy(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(8, 0, 4);
        Lesson lesson = Lessons.of("alloy");
        server(minecraft, player -> {
            tiles(player.serverLevel());
            drawn(player.serverLevel(), anchor, lesson.steps().getLast().after());
        });
        ritual(minecraft, anchor, "alloy-words", VisualCheckHarness::inspect);
        scene(minecraft, anchor, "alloy", SIZES[0], 1.0D);
        close(minecraft);
        run(4, () -> GuideScreen.open(lesson));
        for (int step = 0; step < lesson.steps().size(); step++) {
            step(minecraft, step, 1.0D, "alloy-" + (step + 1));
        }
        close(minecraft);
        server(minecraft, player -> tiles(player.serverLevel()));
    }

    /** The crucible from its first screen to the ingots, and both kinds of them in the hand and in slots. */
    private static void melting(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos middle = new BlockPos(60, -60, 620);
        GreatFigure figure = new GreatFigure(new Shape(6, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2, 3, 4, 5));
        GreatProfile arc = new GreatProfile(true, 5);
        BlockPos store = GreatFigures.place(middle, figure, 1);
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(0.0D, 9.0D, -28.0D), 0.0F, 22.0F);
        STEPS.add(() -> minecraft.level.hasChunkAt(middle.offset(0, 0, 40)) && waited > 40);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            BlockPos.betweenClosed(middle.offset(-18, -1, -20), middle.offset(18, -1, 18)).forEach(floor -> level.setBlockAndUpdate(floor, Blocks.DEEPSLATE_TILES.defaultBlockState()));
            player.getInventory().clearContent();
            drawn(level, middle, ChalkDrawing.EMPTY);
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            anchor.setGreat(figure);
            anchor.setProfile(arc);
            arc.cells(GreatProfile.Drawn.FIRST).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(middle, arc, cell), Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            GreatArcs.fuse(level, anchor, GreatProfile.Drawn.FIRST, player);
            drawn(level, GreatFigures.place(middle, figure, 0), Lessons.of("alloy").steps().getLast().after());
            drawn(level, store, Lessons.of("center").steps().getLast().after());
            level.setBlockAndUpdate(store.above(), Blocks.BARREL.defaultBlockState());
            Container barrel = (Container) level.getBlockEntity(store.above());
            barrel.setItem(0, new ItemStack(Items.IRON_INGOT, 32));
            barrel.setItem(1, new ItemStack(Items.AMETHYST_SHARD, 32));
            barrel.setItem(2, new ItemStack(Items.COAL, 8));
        });
        wardScene(minecraft, middle, "melting-glass", SIZES[0]);
        server(minecraft, player -> {
            BlockPos cistern = GreatFigures.place(middle, figure, 3);
            player.serverLevel().setBlockAndUpdate(cistern, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) player.serverLevel().getBlockEntity(cistern)).add(64);
        });
        for (int[] size : SIZES) {
            wardScene(minecraft, middle, "melting-ready", size);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, middle.getCenter().add(0.0D, 9.0D, -28.0D), 0.0F, 22.0F);
        use(minecraft, middle, 2);
        STEPS.add(() -> waited > 100);
        shot("melting-lit");
        wardScene(minecraft, middle, "melting-melts", SIZES[0]);
        server(minecraft, player -> {
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(middle);
            for (int i = 0; i < 60 && anchor.melter().lit(); i++) {
                anchor.beat(player.serverLevel());
            }
            Container barrel = (Container) player.serverLevel().getBlockEntity(store.above());
            expect(barrel.countItem(ModItems.ALLOY_INGOT.get()) == 64, "the alloy is in the store: " + barrel.countItem(ModItems.ALLOY_INGOT.get()));
            for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
                if (barrel.getItem(slot).is(ModItems.ALLOY_INGOT.get())) {
                    ItemStack glass = barrel.getItem(slot).copy();
                    var found = glass.get(ModDataComponents.ALLOY.get());
                    player.getInventory().setItem(0, barrel.getItem(slot).copy());
                    glass.set(ModDataComponents.ALLOY.get(), new AlloyContent(found.shares(), false, found.sheet()));
                    player.getInventory().setItem(1, glass);
                }
            }
        });
        server(minecraft, player -> {
            player.setShiftKeyDown(true);
            player.serverLevel().getBlockState(middle).useWithoutItem(player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(middle), Direction.NORTH, middle, false));
            player.setShiftKeyDown(false);
        });
        STEPS.add(() -> minecraft.screen instanceof RitualSceneScreen && waited > 15);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("scenes-melting-function");
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(false));
        close(minecraft);
        run(4, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        run(6, () -> { });
        shot("melting-ingots");
        close(minecraft);
        // All that is made of an alloy, of three different ones, and blocks of them on the floor.
        server(minecraft, player -> {
            Item[][] mixtures = {{Items.IRON_INGOT, Items.OBSIDIAN}, {Items.GOLD_INGOT, Items.BLAZE_ROD}, {Items.DIAMOND, Items.EMERALD}, {Items.COPPER_INGOT, Items.QUARTZ}};
            Item[] things = {ModItems.ALLOY_PICKAXE.get(), ModItems.ALLOY_AXE.get(), ModItems.ALLOY_SHOVEL.get(), ModItems.ALLOY_SWORD.get(), ModItems.ALLOY_BLOCK.get()};
            player.getInventory().clearContent();
            for (int row = 0; row < mixtures.length; row++) {
                AlloyDisc mixed = new AlloyDisc(Stream.of(mixtures[row]).map(item -> new AlloyDisc.Part(new Mark(Spot.CENTER, Sign.MATTER, 0, BuiltInRegistries.ITEM.getKey(item).toString()), 4)).toList());
                AlloyContent content = AlloyContent.of(mixed, Sheets.mix(mixed).mixture().orElseThrow(), false);
                for (int i = 0; i < things.length; i++) {
                    player.getInventory().setItem(row * 9 + i, AlloyTools.of(new ItemStack(things[i]), content));
                }
                player.getInventory().setItem(row * 9 + things.length, AlloyTools.of(new ItemStack(ModItems.ALLOY_INGOT.get()), content));
                BlockPos block = middle.offset(row - 1, 0, -24);
                player.serverLevel().setBlockAndUpdate(block, ModBlocks.ALLOY_BLOCK.get().defaultBlockState());
                player.serverLevel().getBlockEntity(block).applyComponentsFromItemStack(player.getInventory().getItem(row * 9 + 4));
                player.serverLevel().sendBlockUpdated(block, Blocks.AIR.defaultBlockState(), player.serverLevel().getBlockState(block), 3);
            }
        });
        stand(minecraft, middle.getCenter().add(0.5D, 1.0D, -28.0D), 0.0F, 25.0F);
        run(20, () -> { });
        shot("alloy-blocks");
        for (int slot : new int[]{0, 1, 5}) {
            run(6, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
            run(6, () -> hoverSlot(minecraft, 36 + slot));
            run(6, () -> hoverSlot(minecraft, 36 + slot));
            shot("alloy-tooltip-" + slot);
            close(minecraft);
        }
        Lesson lesson = Lessons.of("melting");
        run(4, () -> GuideScreen.open(lesson));
        for (int step = 0; step < lesson.steps().size(); step++) {
            step(minecraft, step, 1.0D, "melting-" + (step + 1));
        }
        close(minecraft);
    }

    private static void disc(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos center = STAGE.offset(0, 0, 10);
        BlockPos anchor = STAGE.offset(8, 0, 4);
        BlockPos board = STAGE.offset(-6, 2, 3);
        Lesson lesson = Lessons.of("disc");
        networkStage(minecraft, center, STAGE.offset(6, 1, 10), board);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            drawn(level, anchor, lesson.steps().getLast().after());
            Container store = (Container) level.getBlockEntity(center.below());
            store.setItem(1, new ItemStack(Items.RAW_IRON, 64));
            level.setBlockAndUpdate(center.below(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(center.below(2))).add(200);
        });
        run(240, () -> { });
        server(minecraft, player -> {
            Container store = (Container) player.serverLevel().getBlockEntity(center.below());
            expect(store.countItem(Items.IRON_INGOT) >= 16 && store.countItem(ModItems.DREGS.get()) >= 1, "it purifies by itself: " + store.countItem(Items.IRON_INGOT));
        });
        ritual(minecraft, anchor, "disc-words", VisualCheckHarness::inspect);
        scene(minecraft, anchor, "disc", SIZES[1], 1.0D);
        scene(minecraft, anchor, "disc", SIZES[0], 1.0D);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("disc-function");
        close(minecraft);
        effect(minecraft, anchor, "disc", 0.3D, 0.8D);
        close(minecraft);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "disc-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(board.getX() + 0.5D, board.getY() - 1.0D, board.getZ() - 1.6D), 0.0F, 4.0F);
        use(minecraft, board);
        STEPS.add(() -> minecraft.screen instanceof NetworkBoardScreen && waited > 25);
        shot("disc-board");
        run(4, () -> ((NetworkBoardScreen) minecraft.screen).showErrands());
        shot("disc-board-errands");
        close(minecraft);
        server(minecraft, player -> tiles(player.serverLevel()));
    }

    /** The oven and the beam of the lessons in a network with energy, each with its words, its screen, what it does and its lesson. */
    private static void heat(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos center = STAGE.offset(0, 0, 10);
        BlockPos oven = STAGE.offset(9, 0, 4);
        BlockPos beam = STAGE.offset(-11, 0, 9);
        networkStage(minecraft, center, STAGE.offset(6, 1, 10), STAGE.offset(-6, 2, 3));
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            BlockPos battery = STAGE.offset(-4, 0, 4);
            level.setBlockAndUpdate(battery, ModBlocks.ACCUMULATOR.get().defaultBlockState());
            level.getCapability(Capabilities.EnergyStorage.BLOCK, battery, null).receiveEnergy(512_000, false);
            sheet(level, battery, Direction.UP, signed(polygon(ChalkDrawing.EMPTY, 4, 2.0D, 0.0D), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            for (String id : List.of("oven", "beam")) {
                BlockPos anchor = id.equals("oven") ? oven : beam;
                Lesson lesson = Lessons.of(id);
                drawn(level, anchor, lesson.steps().getLast().after());
            }
            for (BlockPos pos : List.of(oven.offset(-3, 0, 0), oven.offset(3, 0, 0), beam.offset(5, 0, -5))) {
                level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, Direction.SOUTH));
                ((Container) level.getBlockEntity(pos)).setItem(0, new ItemStack(Items.RAW_IRON, 64));
            }
            level.setBlockAndUpdate(beam.offset(0, 0, -5), Blocks.AMETHYST_BLOCK.defaultBlockState());
        });
        run(60, () -> { });
        for (String id : List.of("oven", "beam")) {
            BlockPos anchor = id.equals("oven") ? oven : beam;
            Lesson lesson = Lessons.of(id);
            ritual(minecraft, anchor, id + "-words", VisualCheckHarness::inspect);
            scene(minecraft, anchor, id, SIZES[1], 1.0D);
            scene(minecraft, anchor, id, SIZES[0], 1.0D);
            run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
            shot(id + "-function");
            close(minecraft);
            effect(minecraft, anchor, id, 0.3D, 0.8D);
            close(minecraft);
            for (int[] size : SIZES) {
                resize(minecraft, size);
                run(4, () -> GuideScreen.open(lesson));
                for (int step = 0; step < lesson.steps().size(); step++) {
                    step(minecraft, step, 1.0D, id + "-" + size[0] + "-" + (step + 1));
                }
                close(minecraft);
            }
            resize(minecraft, SIZES[0]);
        }
        stand(minecraft, new Vec3(beam.getX() + 4.5D, beam.getY() + 2.5D, beam.getZ() + 5.0D), 165.0F, 28.0F);
        run(24, () -> { });
        shot("beam-turning");
        server(minecraft, player -> tiles(player.serverLevel()));
    }

    /** The engine of the lesson beside blue ice, and Accumulators from empty to full. */
    private static void engine(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos center = STAGE.offset(0, 0, 10);
        BlockPos anchor = STAGE.offset(8, 0, 4);
        BlockPos board = STAGE.offset(-6, 2, 3);
        Lesson lesson = Lessons.of("engine");
        networkStage(minecraft, center, STAGE.offset(6, 1, 10), board);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            drawn(level, anchor, lesson.steps().getLast().after());
            level.setBlockAndUpdate(anchor.east(), Blocks.BLUE_ICE.defaultBlockState());
            ((Container) level.getBlockEntity(center.below())).setItem(1, new ItemStack(Items.COAL, 64));
            // The first one is a part of the store.
            sheet(level, anchor.offset(-2, 0, 6), Direction.UP, signed(polygon(ChalkDrawing.EMPTY, 4, 2.0D, 0.0D), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            for (int i = 0; i < 5; i++) {
                level.setBlockAndUpdate(anchor.offset(-2 + i, 0, 6), ModBlocks.ACCUMULATOR.get().defaultBlockState());
                if (i > 0) {
                    level.getCapability(Capabilities.EnergyStorage.BLOCK, anchor.offset(-2 + i, 0, 6), null).receiveEnergy(128_000 * i, false);
                }
            }
        });
        run(60, () -> { });
        ritual(minecraft, anchor, "engine-words", VisualCheckHarness::inspect);
        scene(minecraft, anchor, "engine", SIZES[1], 1.0D);
        scene(minecraft, anchor, "engine", SIZES[0], 1.0D);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("engine-function");
        close(minecraft);
        effect(minecraft, anchor, "engine", 0.3D, 0.8D);
        close(minecraft);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "engine-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, anchor.getY() + 0.6D, anchor.getZ() + 10.5D), 180.0F, 15.0F);
        shot("engine-accumulators");
        server(minecraft, player -> tiles(player.serverLevel()));
    }

    /** The engine of the lesson over a shaft, and an oven with a line of heat beside magma. */
    private static void height(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos center = STAGE.offset(0, 0, 10);
        BlockPos anchor = STAGE.offset(8, 0, 4);
        BlockPos oven = STAGE.offset(-9, 0, 8);
        Lesson lesson = Lessons.of("height");
        networkStage(minecraft, center, STAGE.offset(6, 1, 10), STAGE.offset(-6, 2, 3));
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            drawn(level, anchor, lesson.steps().getLast().after());
            for (int down = 1; down < 24; down++) {
                level.setBlockAndUpdate(anchor.below(down), Blocks.AIR.defaultBlockState());
            }
            level.setBlockAndUpdate(anchor.below(24), ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            ((Container) level.getBlockEntity(center.below())).setItem(1, new ItemStack(Items.STONE, 64));
            BlockPos battery = STAGE.offset(4, 0, 9);
            level.setBlockAndUpdate(battery, ModBlocks.ACCUMULATOR.get().defaultBlockState());
            sheet(level, battery, Direction.UP, signed(polygon(ChalkDrawing.EMPTY, 4, 2.0D, 0.0D), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            drawn(level, oven, FallLine.beside(Lessons.of("oven").steps().getLast().after(), Sign.HEAT).orElseThrow());
        });
        run(60, () -> { });
        ritual(minecraft, anchor, "height-words", VisualCheckHarness::inspect);
        scene(minecraft, anchor, "height", SIZES[1], 1.0D);
        scene(minecraft, anchor, "height", SIZES[0], 1.0D);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("height-function");
        close(minecraft);
        ritual(minecraft, oven, "height-oven-words", VisualCheckHarness::inspect);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 1.0D, "height-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> tiles(player.serverLevel()));
    }

    /** The solid of the lesson over an Anchor that makes stone, what it says, and what it says of a block that it undoes. */
    private static void matter(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos center = STAGE.offset(0, 0, 10);
        BlockPos anchor = STAGE.offset(8, 0, 4);
        Lesson lesson = Lessons.of("matter");
        networkStage(minecraft, center, STAGE.offset(6, 1, 10), STAGE.offset(-6, 2, 3));
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            drawn(level, anchor, lesson.steps().getLast().after());
            List<Node> around = List.of(new Node(0, 6, -5), new Node(5, 6, 0), new Node(0, 6, 5), new Node(-5, 6, 0));
            List<Node> ends = List.of(new Node(0, 1, 0), new Node(0, 11, 0));
            for (int i = 0; i < 4; i++) {
                for (Node end : List.of(ends.get(0), ends.get(1), around.get((i + 1) % 4))) {
                    Node.between(around.get(i), end).forEach(bar -> level.setBlockAndUpdate(SolidPieces.place(anchor, bar), ModBlocks.CHALK_BAR.get().defaultBlockState()));
                }
            }
            around.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(anchor, node), Blocks.DIAMOND_BLOCK.defaultBlockState()));
            ends.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(anchor, node), Blocks.DIAMOND_BLOCK.defaultBlockState()));
            SolidPieces.fuse(level, (RuneAnchorBlockEntity) level.getBlockEntity(anchor), SolidPieces.find(level, anchor).form(), player);
            BlockPos battery = STAGE.offset(4, 0, 9);
            level.setBlockAndUpdate(battery, ModBlocks.ACCUMULATOR.get().defaultBlockState());
            sheet(level, battery, Direction.UP, signed(polygon(ChalkDrawing.EMPTY, 4, 2.0D, 0.0D), 2.0D, 0.0D,
                    new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0), null, null));
            level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, battery, Direction.UP).receiveEnergy(512_000, false);
        });
        run(60, () -> { });
        ritual(minecraft, anchor, "matter-words", VisualCheckHarness::inspect);
        scene(minecraft, anchor, "matter", SIZES[1], 1.0D);
        scene(minecraft, anchor, "matter", SIZES[0], 1.0D);
        run(4, () -> ((RitualSceneScreen) minecraft.screen).read(true));
        shot("matter-function");
        close(minecraft);
        server(minecraft, player -> drawn(player.serverLevel(), anchor, Lessons.of("height").steps().getLast().after()));
        run(30, () -> { });
        ritual(minecraft, anchor, "matter-undo-words", VisualCheckHarness::inspect);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            run(4, () -> GuideScreen.open(lesson));
            for (int step = 0; step < lesson.steps().size(); step++) {
                step(minecraft, step, 0.6D, "matter-" + size[0] + "-" + (step + 1));
            }
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            ((RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(anchor)).undoSolid();
            BlockPos.betweenClosed(anchor.offset(-5, 1, -5), anchor.offset(5, 11, 5)).forEach(pos -> player.serverLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            tiles(player.serverLevel());
        });
    }

    /** The structure of the manual, with a line that asks for the morning and noon. */
    private static void needle(ServerLevel level, BlockPos anchor) {
        level.setBlockAndUpdate(anchor.offset(0, 0, -4), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        level.setBlockAndUpdate(anchor.offset(0, 1, -4), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        level.setBlockAndUpdate(anchor.offset(0, 2, -4), ModBlocks.GNOMON.get().defaultBlockState());
        for (int side : new int[]{-4, 4}) {
            level.setBlockAndUpdate(anchor.offset(side, 0, 0), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            level.setBlockAndUpdate(anchor.offset(side, 1, 0), Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            level.setBlockAndUpdate(anchor.offset(side, 2, 0), Blocks.AMETHYST_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(anchor.offset(side, 0, 4), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            level.setBlockAndUpdate(anchor.offset(side, 1, 4), Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
        }
        Spot north = new Spot(0.0D, -2.0D);
        Spot south = new Spot(0.0D, 2.0D);
        drawn(level, anchor, ChalkDrawing.EMPTY.line(north, south, false).drawing()
                .circle(south, south.at(1.0D, 0.0D), false).drawing().circle(south, south.at(2.0D, 0.0D), false).drawing()
                .mark(new Mark(north, Sign.SELF, 0)).drawing().mark(new Mark(south, Sign.GAZE, 0)).drawing()
                .mark(new Mark(south.at(1.0D, 0.0D), Sign.TURN_1, 0)).drawing().mark(new Mark(south.at(2.0D, 0.0D), Sign.TURN_2, 0)).drawing());
    }

    /** Cavalieri's Lathe: without a barrel or a mould, ready, a dome from the first slice to the last, and a star with a hole. */
    private static void lathe(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        BlockPos barrel = anchor.offset(1, 0, 4);
        server(minecraft, player -> {
            clearing(player.serverLevel(), anchor);
            bench(player.serverLevel(), anchor);
            player.serverLevel().setBlockAndUpdate(barrel, Blocks.AIR.defaultBlockState());
            drawn(player.serverLevel(), anchor, ring(2.0D));
        });
        ritual(minecraft, anchor, "lathe-odd", VisualCheckHarness::use);
        server(minecraft, player -> player.serverLevel().setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState()));
        run(120, () -> { });
        ritual(minecraft, anchor, "lathe-empty", VisualCheckHarness::use);
        server(minecraft, player -> {
            domeMould(player.serverLevel(), anchor);
            fill(player.serverLevel(), barrel, Items.DEEPSLATE_BRICKS, 416, Items.GLASS, 208);
            offering(player.serverLevel(), anchor, 32);
        });
        ritual(minecraft, anchor, "lathe-ready", VisualCheckHarness::inspect);

        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        stand(minecraft, new Vec3(anchor.getX() + 13.5D, 210.0D, anchor.getZ() - 12.5D), 46.0F, 22.0F);
        inspect(minecraft, anchor);
        run(5, () -> minecraft.gui.getChat().clearMessages(false));
        shot("rituals-lathe-outline");
        run(60, () -> { });
        use(minecraft, anchor);
        shot("rituals-lathe-starts");
        run(90, () -> { });
        shot("rituals-lathe-half");
        STEPS.add(() -> waited > 400 || !minecraft.level.getBlockState(anchor).getValue(RuneAnchorBlock.LIT));
        shot("rituals-lathe-waits");
        server(minecraft, player -> fill(player.serverLevel(), barrel.west(2), Items.DARK_PRISMARINE, 504, Items.AMETHYST_BLOCK, 2));
        STEPS.add(() -> waited > 400 || minecraft.level.getBlockState(anchor.above(9)).is(Blocks.AMETHYST_BLOCK));
        run(10, () -> { });
        shot("rituals-lathe-done");
        run(5, () -> minecraft.options.hideGui = true);
        run(70, () -> { });
        shot("rituals-lathe-dome");
        stand(minecraft, new Vec3(anchor.getX() + 3.5D, 200.0D, anchor.getZ() + 3.5D), 135.0F, -14.0F);
        shot("rituals-lathe-inside");

        server(minecraft, player -> {
            player.setGameMode(GameType.CREATIVE);
            clearing(player.serverLevel(), anchor);
            bench(player.serverLevel(), anchor);
            for (int y = 1; y <= 4; y++) {
                player.serverLevel().setBlockAndUpdate(anchor.offset(0, y, -2), (y == 4 ? Blocks.QUARTZ_BRICKS : Blocks.PRISMARINE_BRICKS).defaultBlockState());
                player.serverLevel().setBlockAndUpdate(anchor.offset(0, y, -1), (y == 4 ? Blocks.QUARTZ_BRICKS : Blocks.PRISMARINE_BRICKS).defaultBlockState());
            }
            drawn(player.serverLevel(), anchor, polygon(polygon(ring(1.5D), 3, 3.0D, 0.0D), 3, 3.0D, 180.0D));
        });
        stand(minecraft, new Vec3(anchor.getX() + 11.5D, 222.0D, anchor.getZ() - 10.5D), 46.0F, 45.0F);
        inspect(minecraft, anchor);
        shot("rituals-lathe-star-outline");
        run(60, () -> { });
        use(minecraft, anchor);
        run(500, () -> { });
        shot("rituals-lathe-star");
        run(5, () -> minecraft.options.hideGui = false);
        goTo(minecraft, Level.OVERWORLD);
        server(minecraft, player -> {
            player.setGameMode(GameType.SURVIVAL);
            clearing(player.serverLevel(), anchor);
        });
    }

    /** The place of the largest solid, with its floor and nothing over it. */
    private static void clearing(ServerLevel level, BlockPos anchor) {
        if (level.getBlockEntity(anchor.offset(1, 0, 4)) instanceof Container barrel) {
            barrel.clearContent();
        }
        if (level.getBlockEntity(anchor.offset(-1, 0, 4)) instanceof Container barrel) {
            barrel.clearContent();
        }
        BlockPos.betweenClosed(anchor.offset(-15, 0, -15), anchor.offset(15, 24, 15)).forEach(pos -> {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        tiles(level);
    }

    /** The structure of the manual without its mould, and with more weight in its corners instead. */
    private static void bench(ServerLevel level, BlockPos anchor) {
        level.setBlockAndUpdate(anchor.offset(0, 0, 4), Blocks.STONECUTTER.defaultBlockState());
        level.setBlockAndUpdate(anchor.offset(0, 0, -4), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        for (int side : new int[]{-1, 1}) {
            level.setBlockAndUpdate(anchor.offset(side, 0, 4), Blocks.BARREL.defaultBlockState());
            for (int end : new int[]{-4, 4}) {
                level.setBlockAndUpdate(anchor.offset(4 * side, 0, end), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                level.setBlockAndUpdate(anchor.offset(4 * side, 1, end), Blocks.AMETHYST_BLOCK.defaultBlockState());
                level.setBlockAndUpdate(anchor.offset(4 * side, 0, end * 3 / 4), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                level.setBlockAndUpdate(anchor.offset(3 * side, 0, end), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            }
        }
    }

    private static void domeMould(ServerLevel level, BlockPos anchor) {
        Object[][] blocks = {{4, 1, Blocks.DEEPSLATE_BRICKS}, {4, 2, Blocks.GLASS}, {4, 3, Blocks.DEEPSLATE_BRICKS},
                {3, 3, Blocks.DARK_PRISMARINE}, {3, 4, Blocks.DARK_PRISMARINE}, {2, 4, Blocks.DARK_PRISMARINE}, {2, 5, Blocks.DARK_PRISMARINE},
                {1, 5, Blocks.DARK_PRISMARINE}, {0, 5, Blocks.AMETHYST_BLOCK}};
        for (Object[] block : blocks) {
            level.setBlockAndUpdate(anchor.offset(0, (int) block[1], -(int) block[0]), ((Block) block[2]).defaultBlockState());
        }
    }

    /** Puts two kinds of items into a barrel. */
    private static void fill(ServerLevel level, BlockPos barrel, Item first, int count, Item second, int other) {
        Container container = (Container) level.getBlockEntity(barrel);
        int slot = 0;
        for (int left = count; left > 0; left -= 64) {
            container.setItem(slot++, new ItemStack(first, Math.min(64, left)));
        }
        for (int left = other; left > 0; left -= 64) {
            container.setItem(slot++, new ItemStack(second, Math.min(64, left)));
        }
    }

    /** Looks at the altar from above at both window sizes, after an empty hand did something to its Anchor. */
    private static void ritual(Minecraft minecraft, BlockPos anchor, String name, BiConsumer<Minecraft, BlockPos> act) {
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(anchor.getX() + 0.5D, 207.0D, anchor.getZ() - 9.5D), 0.0F, 36.0F);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            server(minecraft, player -> {
                player.getInventory().clearContent();
                player.inventoryMenu.broadcastChanges();
            });
            act.accept(minecraft, anchor);
            shot("rituals-" + name + "-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
    }

    /** The altar of the manual, with empty pedestals. */
    private static void correspondence(ServerLevel level, BlockPos anchor) {
        mirrored(level, anchor, 3, 0, 3, ModBlocks.WITNESS_PEDESTAL.get().defaultBlockState());
        mirrored(level, anchor, 4, 0, 4, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        mirrored(level, anchor, 4, 1, 4, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
        mirrored(level, anchor, 4, 2, 4, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
        mirrored(level, anchor, 4, 3, 4, Blocks.AMETHYST_BLOCK.defaultBlockState());
        mirrored(level, anchor, 4, 0, 3, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        mirrored(level, anchor, 4, 1, 3, Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
        mirrored(level, anchor, 4, 0, 2, Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
    }

    private static void witnesses(ServerLevel level, BlockPos anchor, Item item) {
        for (Rotation rotation : Rotation.values()) {
            ((WitnessPedestalBlockEntity) level.getBlockEntity(anchor.offset(new BlockPos(3, 0, 3).rotate(rotation)))).setItem(new ItemStack(item));
        }
    }

    /** Two crossed squares inside a circle, with a lasting state each. Two states together are tier III magic. */
    private static ChalkDrawing sightCircle() {
        return signed(signed(polygon(polygon(ring(4.0D), 4, 3.0D, 0.0D), 4, 3.0D, 45.0D), 3.0D, 0.0D,
                new Mark(Spot.CENTER, Sign.SELF, 0), new Mark(Spot.CENTER, Sign.SWIFTNESS, 0),
                new Mark(Spot.CENTER, Sign.AMOUNT, 4), new Mark(Spot.CENTER, Sign.TIME, 8)), 3.0D, 45.0D,
                new Mark(Spot.CENTER, Sign.SELF, 0), new Mark(Spot.CENTER, Sign.NIGHT_SIGHT, 0),
                new Mark(Spot.CENTER, Sign.AMOUNT, 4), new Mark(Spot.CENTER, Sign.TIME, 8));
    }

    private static void pressEye(Minecraft minecraft) {
        server(minecraft, player -> player.getServer().getCommands().performPrefixedCommand(
                player.createCommandSourceStack().withPermission(2),
                "open-patchouli-book " + player.getGameProfile().getName() + " mathmod:field_manual mathmod:environment/altar 2"));
        STEPS.add(() -> minecraft.screen != null
                && minecraft.screen.getClass().getName().contains("patchouli") && waited > 15);
        run(5, () -> minecraft.screen.children().stream()
                .filter(child -> child.getClass().getName().endsWith("BookEye"))
                .findFirst().ifPresent(eye -> ((Button) eye).onPress()));
        close(minecraft);
    }

    /** Uses the table with an empty hand, from above, at both window sizes. */
    private static void measured(Minecraft minecraft, BlockPos table, String name) {
        for (int[] size : SIZES) {
            resize(minecraft, size);
            stand(minecraft, new Vec3(table.getX() + 0.5D, 207.0D, table.getZ() - 9.5D), 0.0F, 36.0F);
            run(2, () -> minecraft.gui.getChat().clearMessages(false));
            server(minecraft, player -> {
                player.getInventory().clearContent();
                player.inventoryMenu.broadcastChanges();
            });
            use(minecraft, table);
            shot("altars-" + name + "-" + size[0]);
        }
        resize(minecraft, SIZES[0]);
    }

    /** A Tier III theorem at this table, with the pointer on what the desk says about inscribing it. */
    private static void deskAt(Minecraft minecraft, BlockPos table, String name) {
        stand(minecraft, new Vec3(table.getX() + 0.5D, 200.0D, table.getZ() - 1.5D), 0.0F, 30.0F);
        for (int[] size : SIZES) {
            resize(minecraft, size);
            server(minecraft, player -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
                player.inventoryMenu.broadcastChanges();
                ProgrammedTalismanItem.openProgrammer(player, InteractionHand.MAIN_HAND, table);
            });
            STEPS.add(() -> minecraft.screen instanceof ProofDeskScreen && waited > 12);
            run(8, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:resistance_lemma"));
            hoverDesk(minecraft, 45, -14);
            shot("altars-desk-" + name + "-" + size[0]);
            hoverDesk(minecraft, 14, 13);
            shot("altars-desk-" + name + "-hint-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
    }

    private static void meadow(ServerLevel level) {
        level.setDayTime(3_000L);
        for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(-10, 0, 0), STAGE.offset(10, 6, 20))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        Block ground = level.dimension() == Level.END ? Blocks.END_STONE
                : level.dimension() == Level.NETHER ? Blocks.CRIMSON_NYLIUM : Blocks.GRASS_BLOCK;
        for (BlockPos pos : BlockPos.betweenClosed(STAGE.offset(-14, -1, -2), STAGE.offset(14, -1, 24))) {
            level.setBlockAndUpdate(pos, ground.defaultBlockState());
        }
        // Lanterns drop as items when what carries them goes first.
        level.getEntitiesOfClass(ItemEntity.class, new AABB(STAGE).inflate(30.0D)).forEach(ItemEntity::discard);
    }

    /** The same block on the four sides, each turned with its side. */
    private static void turned(ServerLevel level, BlockPos table, int x, int y, int z, BlockState state) {
        for (Rotation rotation : Rotation.values()) {
            level.setBlockAndUpdate(table.offset(new BlockPos(x, y, z).rotate(rotation)), state.rotate(rotation));
        }
    }

    /** The four sides and their mirror image. */
    private static void mirrored(ServerLevel level, BlockPos table, int x, int y, int z, BlockState state) {
        turned(level, table, x, y, z, state);
        turned(level, table, x, y, -z, state.mirror(Mirror.LEFT_RIGHT));
    }

    /** The first altar of the manual: the same after a quarter turn, but not in a mirror. */
    private static void pinwheel(ServerLevel level, BlockPos table) {
        level.setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        turned(level, table, 3, 0, 3, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        turned(level, table, 3, 1, 3, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
        turned(level, table, 3, 2, 3, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
        turned(level, table, 3, 3, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
        turned(level, table, 3, 0, 2, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        turned(level, table, 3, 1, 2, Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
        turned(level, table, 3, 0, 1, Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
        turned(level, table, 3, 0, 0, Blocks.SOUL_LANTERN.defaultBlockState());
    }

    /** Another altar of the third level, in other blocks. It is the same in a mirror, but has no archive. */
    private static void temple(ServerLevel level, BlockPos table) {
        level.setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        for (int y = 0; y < 3; y++) {
            mirrored(level, table, 3, y, 1, Blocks.QUARTZ_PILLAR.defaultBlockState());
        }
        mirrored(level, table, 3, 3, 1, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        turned(level, table, 3, 3, 0, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        turned(level, table, 3, 0, 3, Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState());
        turned(level, table, 3, 1, 3, Blocks.LANTERN.defaultBlockState());
        mirrored(level, table, 3, 0, 2, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB.defaultBlockState());
    }

    /** The second altar of the manual: bookshelves around four pedestals, one of them with the seal. */
    private static void archive(ServerLevel level, BlockPos table) {
        level.setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        turned(level, table, 2, 0, 2, ModBlocks.WITNESS_PEDESTAL.get().defaultBlockState());
        ((WitnessPedestalBlockEntity) level.getBlockEntity(table.offset(2, 0, 2))).setItem(new ItemStack(ModItems.RECURSIVE_SEAL.get()));
        for (int y = 0; y < 2; y++) {
            mirrored(level, table, 4, y, 1, Blocks.BOOKSHELF.defaultBlockState());
        }
        mirrored(level, table, 4, 2, 1, Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
        mirrored(level, table, 4, 0, 2, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        for (int y = 1; y < 3; y++) {
            mirrored(level, table, 4, y, 2, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        }
        mirrored(level, table, 4, 3, 2, Blocks.AMETHYST_BLOCK.defaultBlockState());
        turned(level, table, 4, 0, 4, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        turned(level, table, 4, 1, 4, Blocks.SOUL_LANTERN.defaultBlockState());
    }

    /** The altar of the manual that fits in the End. */
    private static void compact(ServerLevel level, BlockPos table) {
        level.setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        turned(level, table, 1, 0, 1, ModBlocks.WITNESS_PEDESTAL.get().defaultBlockState());
        ((WitnessPedestalBlockEntity) level.getBlockEntity(table.offset(1, 0, 1))).setItem(new ItemStack(ModItems.RECURSIVE_SEAL.get()));
        for (int y = 0; y < 2; y++) {
            mirrored(level, table, 2, y, 1, Blocks.BOOKSHELF.defaultBlockState());
            turned(level, table, 2, y, 2, Blocks.OBSIDIAN.defaultBlockState());
        }
        mirrored(level, table, 2, 2, 1, Blocks.PURPUR_SLAB.defaultBlockState());
        turned(level, table, 2, 2, 2, Blocks.END_ROD.defaultBlockState());
    }

    private static ChalkDrawing dyed(ChalkDrawing drawing, int corners, double radius, double degrees, ChalkColor color) {
        return drawing.figure(new Shape(corners, 1), Spot.CENTER, corner(corners, radius, degrees, 0), false, color).drawing();
    }

    private static void offering(ServerLevel level, BlockPos anchor, int amethyst) {
        drop(level, anchor, Items.AMETHYST_SHARD, amethyst);
    }

    private static void drop(ServerLevel level, BlockPos anchor, Item item, int count) {
        ItemEntity dropped = new ItemEntity(level, anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D,
                new ItemStack(item, count), 0.0D, 0.0D, 0.0D);
        dropped.setNeverPickUp();
        level.addFreshEntity(dropped);
    }

    /** Throws the creatures inside it one sixth of a turn away from north. */
    private static ChalkDrawing sweepCircle() {
        return signed(polygon(polygon(ring(6.0D), 6, 6.0D, 0.0D), 3, 4.0D, 0.0D), 4.0D, 0.0D,
                new Mark(Spot.CENTER, Sign.CREATURES, 0), new Mark(Spot.CENTER, Sign.STEP, 0), new Mark(Spot.CENTER, Sign.IMPULSE, 7));
    }

    /** Marks the average place of the ores. */
    private static ChalkDrawing oreCircle() {
        return signed(polygon(ring(6.0D), 5, 4.0D, 0.0D), 4.0D, 0.0D, new Mark(Spot.CENTER, Sign.ORE, 0),
                new Mark(Spot.CENTER, Sign.PLACE, 0), new Mark(Spot.CENTER, Sign.SPLIT, 0), new Mark(Spot.CENTER, Sign.COUNT, 8), null)
                .mark(new Mark(Spot.CENTER, Sign.FLAG, 0)).drawing();
    }

    /** Two crossed squares, each with a state for whoever touches the Anchor. */
    private static ChalkDrawing mantleCircle() {
        return signed(signed(polygon(polygon(ChalkDrawing.EMPTY, 4, 5.0D, 0.0D), 4, 5.0D, 45.0D), 5.0D, 0.0D,
                new Mark(Spot.CENTER, Sign.SELF, 0), new Mark(Spot.CENTER, Sign.SWIFTNESS, 0),
                new Mark(Spot.CENTER, Sign.AMOUNT, 8), new Mark(Spot.CENTER, Sign.TIME, 3)), 5.0D, 45.0D,
                new Mark(Spot.CENTER, Sign.SELF, 0), new Mark(Spot.CENTER, Sign.NIGHT_SIGHT, 0),
                new Mark(Spot.CENTER, Sign.AMOUNT, 4), new Mark(Spot.CENTER, Sign.TIME, 8));
    }

    /** A clear floor in the morning, wide enough for three circles. */
    private static void tiles(ServerLevel level) {
        level.setDayTime(3_000L);
        for (int x = -25; x <= 25; x++) {
            for (int z = 0; z <= 19; z++) {
                level.setBlockAndUpdate(STAGE.offset(x, -1, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
                for (int y = 0; y <= 4; y++) {
                    level.setBlockAndUpdate(STAGE.offset(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static void drawn(ServerLevel level, BlockPos anchor, ChalkDrawing drawing) {
        level.setBlockAndUpdate(anchor, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        ((RuneAnchorBlockEntity) level.getBlockEntity(anchor)).setDrawing(drawing);
    }

    private static ChalkDrawing ring(double radius) {
        return ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -radius), false).drawing();
    }

    private static ChalkDrawing polygon(ChalkDrawing drawing, int corners, double radius, double degrees) {
        for (int side = 0; side < corners; side++) {
            drawing = drawing.line(corner(corners, radius, degrees, side), corner(corners, radius, degrees, side + 1), false).drawing();
        }
        return drawing;
    }

    private static Spot corner(int corners, double radius, double degrees, int index) {
        return Spot.CENTER.at(radius, Math.toRadians(degrees) + Math.PI * 2.0D * index / corners);
    }

    /** One symbol for each corner, clockwise. {@code null} leaves a corner empty. */
    private static ChalkDrawing signed(ChalkDrawing drawing, double radius, double degrees, Mark... marks) {
        for (int i = 0; i < marks.length; i++) {
            if (marks[i] != null) {
                drawing = drawing.mark(new Mark(corner(marks.length, radius, degrees, i), marks[i].sign(), marks[i].dots(), marks[i].matter())).drawing();
            }
        }
        return drawing;
    }

    private static ItemStack laid(InstrumentItem instrument, BlockPos anchor, Spot spot) {
        ItemStack stack = new ItemStack(instrument);
        stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor, spot, spot));
        return stack;
    }

    /** Stands on the floor of a drawing with the crosshair on one of its spots. Without a stack the hand stays as it is. */
    private static void aim(Minecraft minecraft, BlockPos anchor, Spot from, Spot target, ItemStack stack) {
        if (stack != null) {
            server(minecraft, player -> player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy()));
        }
        double flat = from.distanceTo(target);
        stand(minecraft, new Vec3(anchor.getX() + 0.5D + from.x(), anchor.getY(), anchor.getZ() + 0.5D + from.z()),
                (float) Math.toDegrees(Math.atan2(from.x() - target.x(), target.z() - from.z())),
                (float) Math.toDegrees(Math.atan2(Player.DEFAULT_EYE_HEIGHT, flat)));
    }

    private static void useInstrument(Minecraft minecraft, BlockPos anchor, Spot spot) {
        run(10, () -> { });
        server(minecraft, player -> {
            Vec3 point = new Vec3(anchor.getX() + 0.5D + spot.x(), anchor.getY(), anchor.getZ() + 0.5D + spot.z());
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(point, Direction.UP, BlockPos.containing(point).below(), false)));
        });
    }

    private static void drawFigure(ServerLevel level, BlockPos anchor, String[] rows) {
        for (int z = 0; z < rows.length; z++) {
            for (int x = 0; x < rows[z].length(); x++) {
                char cell = rows[z].charAt(x);
                if (cell != '.') {
                    level.setBlockAndUpdate(anchor.offset(rows[z].length() / 2 - x, 0, z - rows.length / 2),
                            ModBlocks.CHALK_GLYPH.get().defaultBlockState().setValue(ChalkGlyphBlock.CORNER, cell == 'o'));
                }
            }
        }
        // Without the item, a block does not look at the lines that were there before it.
        for (BlockPos pos : BlockPos.betweenClosed(anchor.offset(-6, 0, -6), anchor.offset(6, 0, 6))) {
            if (level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get())) {
                level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos));
            }
        }
        level.setBlockAndUpdate(anchor, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        ((RuneAnchorBlockEntity) level.getBlockEntity(anchor)).setProgram(AnchorProgramPreset.FIGURE_SWEEP);
    }

    private static void inspect(Minecraft minecraft, BlockPos anchor) {
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        server(minecraft, player -> {
            // The same words as in the screen of the drawing, over the world.
            RuneAnchorBlock.describe(player, (RuneAnchorBlockEntity) player.serverLevel().getBlockEntity(anchor)).forEach(player::sendSystemMessage);
        });
    }

    private static void useChalk(ServerPlayer player, BlockPos ground) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 32));
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(ground).relative(Direction.UP, 0.5D), Direction.UP, ground, false)));
    }

    private static void items(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            ItemStack[] stacks = {new ItemStack(ModItems.GNOMON.get()), new ItemStack(ModItems.REMAINDER_CISTERN.get()),
                    new ItemStack(ModItems.RUNE_ANCHOR.get()), new ItemStack(ModItems.CHALK.get()),
                    new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()), new ItemStack(ModItems.DEMONSTRATION_TABLE.get()),
                    new ItemStack(ModItems.WITNESS_PEDESTAL.get()), new ItemStack(ModItems.WITNESS_PRESS.get())};
            for (int i = 0; i < stacks.length; i++) {
                player.getInventory().setItem(i, stacks[i]);
            }
            int slot = 9;
            for (var witness : ModItems.PREPARED_WITNESSES.values()) {
                player.getInventory().setItem(slot++, new ItemStack(witness.get(), 12));
            }
        });
        run(10, () -> minecraft.setScreen(new InventoryScreen(minecraft.player)));
        shot("items-inventory");
        for (int slot = 0; slot < 2; slot++) {
            int hovered = slot;
            run(6, () -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                moveCursor(minecraft, screen.getGuiLeft() + 17 + 18 * hovered, screen.getGuiTop() + 151);
            });
            shot("items-tooltip-" + (slot == 0 ? "gnomon" : "cistern"));
        }
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17, screen.getGuiTop() + 93);
        });
        shot("items-tooltip-witness");
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17 + 18 * 7, screen.getGuiTop() + 151);
        });
        shot("items-tooltip-press");
        run(6, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
            moveCursor(minecraft, screen.getGuiLeft() + 17 + 18 * 5, screen.getGuiTop() + 151);
        });
        shot("items-tooltip-table");
        close(minecraft);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            for (var item : List.of(Items.CLOCK, Items.AMETHYST_SHARD, Items.COPPER_INGOT, Items.GLASS,
                    Items.COBBLED_DEEPSLATE, ModItems.CHALK.get(), Items.CALCITE, Items.BONE_MEAL, Items.REDSTONE)) {
                player.getInventory().add(new ItemStack(item, item == ModItems.CHALK.get() ? 1 : 8));
            }
        });
        run(20, () -> { });
        server(minecraft, player -> player.openMenu(new SimpleMenuProvider(
                (id, inventory, owner) -> new CraftingMenu(id, inventory, ContainerLevelAccess.NULL) {
                    @Override
                    public boolean stillValid(net.minecraft.world.entity.player.Player user) {
                        return true;
                    }
                }, Component.translatable("container.crafting"))));
        STEPS.add(() -> minecraft.screen instanceof CraftingScreen && waited > 10);
        run(10, () -> {
            CraftingScreen screen = (CraftingScreen) minecraft.screen;
            if (!screen.getRecipeBookComponent().isVisible()) {
                screen.getRecipeBookComponent().toggleVisibility();
                minecraft.resizeDisplay();
            }
        });
        shot("items-recipe-book");
        run(10, () -> {
            CraftingScreen screen = (CraftingScreen) minecraft.screen;
            for (var child : screen.getRecipeBookComponent().getClass().getDeclaredFields()) {
                if (child.getType() == net.minecraft.client.gui.components.EditBox.class) {
                    try {
                        child.setAccessible(true);
                        ((net.minecraft.client.gui.components.EditBox) child.get(screen.getRecipeBookComponent()))
                                .setValue(Component.translatable("block.mathmod.remainder_cistern").getString());
                    } catch (IllegalAccessException exception) {
                        throw new IllegalStateException(exception);
                    }
                }
            }
            screen.getRecipeBookComponent().recipesUpdated();
        });
        shot("items-recipe-book-search");
        close(minecraft);
    }

    /** The Mathemagician from both sides, the zombie form, and the exchanges of all five levels together. */
    private static void villager(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(3_000L);
            // Peaceful would remove the zombie villager, and the roof keeps the sun off it.
            player.getServer().setDifficulty(Difficulty.EASY, true);
            for (int x = -5; x <= 5; x++) {
                for (int z = 0; z <= 8; z++) {
                    level.setBlockAndUpdate(STAGE.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    for (int y = 0; y <= 3; y++) {
                        level.setBlockAndUpdate(STAGE.offset(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                }
            }
            level.setBlockAndUpdate(STAGE.offset(0, 0, 5), ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
            level.setBlockAndUpdate(STAGE.offset(-2, 4, 4), Blocks.SMOOTH_STONE.defaultBlockState());
            stage(level, mathemagician(level, 5), 2.0D, 180.0F);
            stage(level, mathemagician(level, 1), 0.5D, 0.0F);
            ZombieVillager zombie = new ZombieVillager(EntityType.ZOMBIE_VILLAGER, level);
            zombie.setVillagerData(new VillagerData(VillagerType.PLAINS, ModVillagers.MATHEMAGICIAN.get(), 1));
            stage(level, zombie, -1.5D, 160.0F);
        });
        resize(minecraft, SIZES[0]);
        stand(minecraft, new Vec3(0.5D, 200.0D, 1.0D), 0.0F, 8.0F);
        shot("villager-world");
        server(minecraft, player -> {
            player.serverLevel().getEntitiesOfClass(Mob.class, new AABB(STAGE).inflate(12.0D)).forEach(Mob::discard);
            player.getServer().setDifficulty(Difficulty.PEACEFUL, true);
        });
        for (int[] size : SIZES) {
            resize(minecraft, size);
            server(minecraft, player -> {
                player.getInventory().clearContent();
                player.getInventory().add(new ItemStack(Items.EMERALD, 64));
                player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 32));
                player.getInventory().add(new ItemStack(Items.PAPER, 24));
                ServerLevel level = player.serverLevel();
                MerchantOffers offers = new MerchantOffers();
                for (int each = 1; each <= 5; each++) {
                    offers.addAll(mathemagician(level, each).getOffers());
                }
                Villager merchant = mathemagician(level, 5);
                merchant.setOffers(offers);
                stage(level, merchant, 0.5D, 180.0F);
                merchant.setTradingPlayer(player);
                merchant.openTradingScreen(player, merchant.getDisplayName(), 5);
            });
            STEPS.add(() -> minecraft.screen instanceof MerchantScreen && waited > 12);
            shot("villager-trades-" + size[0]);
            for (int part = 1; part <= 2; part++) {
                run(6, () -> {
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                    for (int i = 0; i < 2; i++) {
                        screen.mouseScrolled(screen.getGuiLeft() + 40, screen.getGuiTop() + 60, 0.0D, -1.0D);
                    }
                });
                shot("villager-trades-scrolled-" + part + "-" + size[0]);
            }
            close(minecraft);
            server(minecraft, player -> player.serverLevel()
                    .getEntitiesOfClass(Villager.class, new AABB(STAGE).inflate(12.0D)).forEach(Villager::discard));
        }
    }

    /** A pack added to the open world changes the Remainder numbers with /reload alone. */
    private static void datapack(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        resize(minecraft, SIZES[0]);
        BlockPos gnomon = STAGE.offset(1, 0, 3);
        BlockPos cistern = STAGE.offset(-1, 0, 3);
        server(minecraft, player -> {
            player.serverLevel().setBlockAndUpdate(gnomon, ModBlocks.GNOMON.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(cistern, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) player.serverLevel().getBlockEntity(cistern)).add(40);
        });
        use(minecraft, cistern);
        shot("datapack-cistern-before");
        server(minecraft, player -> {
            Path pack = player.getServer().getWorldPath(LevelResource.DATAPACK_DIR).resolve("remainder-check");
            Path file = pack.resolve("data/mathmod/mathmod/remainder.json");
            try {
                Files.createDirectories(file.getParent());
                Files.writeString(pack.resolve("pack.mcmeta"),
                        "{\"pack\": {\"pack_format\": 48, \"description\": \"Remainder check\"}}");
                Files.writeString(file, "{\"schema_version\": 1, \"cistern_capacity\": 100, "
                        + "\"gnomon_units_per_hour\": {\"weakest\": 45, \"strongest\": 60}}");
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
            player.getServer().getCommands().performPrefixedCommand(
                    player.createCommandSourceStack().withPermission(2), "reload");
        });
        run(200, () -> { });
        use(minecraft, cistern);
        shot("datapack-cistern-after");
        use(minecraft, gnomon);
        shot("datapack-gnomon-after");
    }

    /** Inscribed before any pack was there. */
    private static ItemStack writtenBefore;

    /** A pack that changes prices and materials: the screens before it, with it, and with a rune turned off. */
    private static void tables(Minecraft minecraft) {
        run(1, () -> writtenBefore = talisman(ProgramPresets.hop()));
        tableScreens(minecraft, "before");
        tablePack(minecraft, Map.of("materials/feather", "{\"schema_version\": 1, \"enabled\": false}",
                "materials/clay", "{\"schema_version\": 1, \"item\": \"minecraft:clay_ball\", \"quantities\": {\"energy\": 6}, \"budget_bonus\": 4, \"grade\": 2, \"name_key\": \"item.minecraft.clay_ball\"}",
                "runes/push_self", "{\"schema_version\": 1, \"budget_cost\": 12, \"grade\": 2, \"quantities\": {\"energy\": 5}, \"materials\": [{\"item\": \"minecraft:slime_ball\", \"count\": 2}]}"));
        tableScreens(minecraft, "pack");
        tablePack(minecraft, Map.of("runes/push_self", "{\"schema_version\": 1, \"enabled\": false}"));
        tableScreens(minecraft, "off");
        server(minecraft, player -> ProgrammedTalismanItem.castAndReport(writtenBefore.copy(), player));
        shot("tables-off-cast");
        tablePack(minecraft, Map.of());
        tableScreens(minecraft, "after");
    }

    private static void tableScreens(Minecraft minecraft, String name) {
        resourcesScene(minecraft, "tables-" + name, Level.OVERWORLD, () -> writtenBefore.copy());
        resize(minecraft, SIZES[0]);
        openDesk(minecraft);
        run(8, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:hop"));
        shot("tables-" + name + "-desk");
        close(minecraft);
    }

    /** Prices, ranges and trades: the same screens before a pack, with one, and without it again. */
    private static void balance(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos anchor = STAGE.offset(0, 0, 10);
        server(minecraft, player -> {
            clearing(player.serverLevel(), anchor);
            bench(player.serverLevel(), anchor);
            drawn(player.serverLevel(), anchor, ring(2.0D));
            domeMould(player.serverLevel(), anchor);
            fill(player.serverLevel(), anchor.offset(1, 0, 4), Items.DEEPSLATE_BRICKS, 416, Items.GLASS, 208);
        });
        run(120, () -> { });
        balanceScreens(minecraft, anchor, "before");
        tablePack(minecraft, Map.of(
                "prices", "{\"schema_version\": 1, \"lathe\": {\"points_per_payment\": 8}, \"catalysts\": {\"uses_per_unit\": 32}, \"effect_strength\": {\"speed_squared_per_energy\": 0.1}}",
                "ranges", "{\"schema_version\": 1, \"sight\": {\"blink\": 24}}",
                "mathemagician_trades", "{\"schema_version\": 1, \"trades\": [{\"level\": 1, \"asks\": {\"item\": \"minecraft:emerald\"}, \"gives\": [{\"item\": \"mathmod:chalk\", \"count\": 4}], \"max_uses\": 12, \"villager_xp\": 1},"
                        + " {\"level\": 2, \"asks\": {\"item\": \"minecraft:copper_ingot\", \"count\": 16}, \"gives\": [{\"item\": \"minecraft:emerald\"}], \"max_uses\": 12, \"villager_xp\": 10}]}"));
        balanceScreens(minecraft, anchor, "pack");
        tablePack(minecraft, Map.of());
        balanceScreens(minecraft, anchor, "after");
    }

    private static void balanceScreens(Minecraft minecraft, BlockPos anchor, String name) {
        resize(minecraft, SIZES[0]);
        openDesk(minecraft);
        run(8, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:blink"));
        run(8, () -> {
            AbstractWidget reach = widget(minecraft, "screen.mathmod.proof_desk.title.amount.sight");
            double x = reach.getX() + reach.getWidth() / 2.0D;
            double y = reach.getY() + reach.getHeight() / 2.0D;
            minecraft.screen.mouseClicked(x, y, 0);
            minecraft.screen.mouseReleased(x, y, 0);
        });
        // As far as the range lets it go.
        run(8, () -> {
            AbstractWidget more = widget(minecraft, "screen.mathmod.proof_desk.more");
            for (int i = 0; i < 40; i++) {
                minecraft.screen.mouseScrolled(more.getX() + 4, more.getY() + 4, 0.0D, 1.0D);
            }
        });
        shot("balance-" + name + "-blink");
        run(8, () -> ((ProofDeskScreen) minecraft.screen).showTheorem("mathmod:lift"));
        // The mouse counts from its second move on.
        hoverDesk(minecraft, 14, 13);
        hoverDesk(minecraft, 131, -46);
        shot("balance-" + name + "-catalyst");
        close(minecraft);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.EMERALD, 64));
            MerchantOffers offers = mathemagician(player.serverLevel(), 1).getOffers();
            offers.addAll(mathemagician(player.serverLevel(), 2).getOffers());
            Villager merchant = mathemagician(player.serverLevel(), 2);
            merchant.setOffers(offers);
            stage(player.serverLevel(), merchant, 0.5D, 180.0F);
            merchant.setTradingPlayer(player);
            merchant.openTradingScreen(player, merchant.getDisplayName(), 2);
        });
        STEPS.add(() -> minecraft.screen instanceof MerchantScreen && waited > 12);
        shot("balance-" + name + "-trades");
        close(minecraft);
        server(minecraft, player -> player.serverLevel().getEntitiesOfClass(Villager.class, new AABB(STAGE).inflate(12.0D)).forEach(Villager::discard));
        stand(minecraft, new Vec3(anchor.getX() + 0.5D, 207.0D, anchor.getZ() - 9.5D), 0.0F, 36.0F);
        server(minecraft, player -> {
            player.getInventory().clearContent();
            player.inventoryMenu.broadcastChanges();
        });
        run(2, () -> minecraft.gui.getChat().clearMessages(false));
        inspect(minecraft, anchor);
        shot("balance-" + name + "-lathe");
    }

    /** What a pack adds, takes away and turns off: a magic, a ritual and the blocks of a small ruin. */
    private static void variants(Minecraft minecraft) {
        goTo(minecraft, Level.OVERWORLD);
        BlockPos altar = STAGE.offset(0, 0, 10);
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            ServerLevel level = player.serverLevel();
            tiles(level);
            correspondence(level, altar);
            witnesses(level, altar, ModItems.HOMUNCULAR_MATRIX.get());
            drawn(level, altar, sightCircle());
            shardsBeside(level, altar);
        });
        tablePack(minecraft, Map.of());
        variant(minecraft, altar, "before", "mathmod:hop", 0);
        String magic = "{\"schema_version\": 1, \"name\": \"Salto do pacote\", \"hint\": \"Um salto que só este servidor ensina.\", \"category\": \"movement\", \"icon\": \"mathmod:push_self\", \"program\": "
                + ProgramGraph.CODEC.encodeStart(JsonOps.INSTANCE, ProgramPresets.hop()).getOrThrow() + "}";
        String off = "{\"schema_version\": 1, \"enabled\": false}";
        tablePack(minecraft, Map.of("pack:theorems/skyward", magic, "theorems/hop", off, "rituals/correspondence", off, "small_ruins/correspondence",
                "{\"schema_version\": 1, \"blocks\": {\"bricks\": \"minecraft:deepslate_bricks\", \"wall\": \"minecraft:deepslate_brick_wall\", \"slab\": \"minecraft:deepslate_brick_slab\"}}"));
        variant(minecraft, altar, "pack", "pack:skyward", 1);
        tablePack(minecraft, Map.of());
        variant(minecraft, altar, "after", "mathmod:hop", 2);
    }

    private static void variant(Minecraft minecraft, BlockPos altar, String name, String theorem, int place) {
        near(minecraft, altar);
        useAnchor(minecraft, altar);
        run(10, () -> { });
        shot("variants-" + name + "-altar");
        for (int[] size : SIZES) {
            wardScene(minecraft, altar, "variants-" + name + "-altar", size);
            run(4, () -> GuideScreen.open(Lessons.of("correspondence")));
            step(minecraft, 0, 1.0D, "variants-" + name + "-" + size[0]);
            close(minecraft);
            openDesk(minecraft);
            run(8, () -> ((ProofDeskScreen) minecraft.screen).showTheorem(theorem));
            shot("variants-" + name + "-desk-" + size[0]);
            close(minecraft);
        }
        resize(minecraft, SIZES[0]);
        server(minecraft, player -> {
            ruinAt = new BlockPos(-48 * place - 40, -60, 160);
            RuinPlan plan = RuinPlan.of(Ruin.CORRESPONDENCE);
            BlockPos.betweenClosed(ruinAt.offset(-20, 0, -20), ruinAt.offset(20, 0, 20)).forEach(player.serverLevel()::getBlockState);
            plan.place(player.serverLevel(), ruinAt, plan.box(ruinAt).inflatedBy(16), RandomSource.create(1L));
        });
        ruinView(minecraft, Ruin.CORRESPONDENCE, "variants-" + name + "-ruin", 80);
        server(minecraft, player -> player.setGameMode(GameType.SURVIVAL));
        goTo(minecraft, Level.OVERWORLD);
    }

    /** Writes these files of a pack, by their names without an end, and none of the others that it had. */
    private static void tablePack(Minecraft minecraft, Map<String, String> files) {
        server(minecraft, player -> {
            Path pack = player.getServer().getWorldPath(LevelResource.DATAPACK_DIR).resolve("tables-check");
            try {
                for (String name : List.of("materials/feather", "materials/clay", "runes/push_self", "prices", "ranges", "mathemagician_trades", "theorems/hop", "pack:theorems/skyward",
                        "rituals/correspondence", "small_ruins/correspondence")) {
                    int colon = name.indexOf(':');
                    Path file = pack.resolve("data/" + (colon < 0 ? MathMod.MOD_ID : name.substring(0, colon)) + "/mathmod/" + name.substring(colon + 1) + ".json");
                    Files.createDirectories(file.getParent());
                    Files.deleteIfExists(file);
                    if (files.containsKey(name)) {
                        Files.writeString(file, files.get(name));
                    }
                }
                Files.writeString(pack.resolve("pack.mcmeta"), "{\"pack\": {\"pack_format\": 48, \"description\": \"Tables check\"}}");
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
            player.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2), "reload");
        });
        run(200, () -> { });
    }

    private static Villager mathemagician(ServerLevel level, int villagerLevel) {
        Villager villager = new Villager(EntityType.VILLAGER, level);
        villager.setVillagerData(new VillagerData(VillagerType.PLAINS, ModVillagers.MATHEMAGICIAN.get(), villagerLevel));
        return villager;
    }

    /** Stands a creature still in front of the player, turned to that side. */
    private static void stage(ServerLevel level, Mob mob, double x, float yaw) {
        mob.setNoAi(true);
        mob.moveTo(x, 200.0D, 4.0D, yaw, 0.0F);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        level.addFreshEntity(mob);
    }

    // ---- building blocks

    private static ItemStack talisman(ProgramGraph graph) {
        ItemStack stack = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        if (!ProgramStorage.saveValidated(stack, graph).valid()) {
            throw new IllegalStateException("The preset must be valid");
        }
        return stack;
    }

    /** Waits for the moment when a guide shows its new symbols. */
    private static void planShows() {
        STEPS.add(() -> waited > 2 && !ChalkFloor.plansShow());
        STEPS.add(() -> waited > 2 && ChalkFloor.plansShow());
    }

    private static void run(int settle, Runnable action) {
        STEPS.add(() -> {
            if (waited == 1) {
                action.run();
            }
            return waited > settle;
        });
    }

    private static void server(Minecraft minecraft, Consumer<ServerPlayer> action) {
        server(minecraft, 6, action);
    }

    private static void server(Minecraft minecraft, int settle, Consumer<ServerPlayer> action) {
        STEPS.add(() -> {
            if (waited == 1) {
                serverDone = false;
                var server = minecraft.getSingleplayerServer();
                var id = minecraft.player.getUUID();
                server.execute(() -> {
                    action.accept(server.getPlayerList().getPlayer(id));
                    serverDone = true;
                });
            }
            return serverDone && waited > settle;
        });
    }

    private static void goTo(Minecraft minecraft, ResourceKey<Level> dimension) {
        server(minecraft, player -> {
            ServerLevel level = player.getServer().getLevel(dimension);
            level.setBlockAndUpdate(STAGE.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            if (player.serverLevel() != level) {
                player.teleportTo(level, 0.5D, 200.0D, 0.5D, 0.0F, 15.0F);
            } else {
                player.connection.teleport(0.5D, 200.0D, 0.5D, 0.0F, 15.0F);
            }
        });
        STEPS.add(() -> minecraft.level != null && minecraft.level.dimension() == dimension
                && minecraft.screen == null && waited > 30);
    }

    private static void stand(Minecraft minecraft, Vec3 position, float yaw, float pitch) {
        server(minecraft, player -> {
            player.getServer().getPlayerList().getPlayers();
            if (position.y > 200.0D) {
                // An earlier scene may have left its own support here, and that would push the player off.
                player.serverLevel().removeBlock(BlockPos.containing(position), false);
                player.serverLevel().removeBlock(BlockPos.containing(position).above(), false);
            }
            BlockPos support = BlockPos.containing(position).below();
            if (position.y > 200.0D) {
                player.serverLevel().setBlockAndUpdate(support, Blocks.BARRIER.defaultBlockState());
            } else if (player.serverLevel().getBlockState(support).isAir()) {
                player.serverLevel().setBlockAndUpdate(support, Blocks.BARRIER.defaultBlockState());
            }
            player.connection.teleport(position.x, position.y, position.z, yaw, pitch);
        });
        run(40, () -> { });
    }

    private static void pedestal(Minecraft minecraft, BlockPos pos, ItemStack catalyst) {
        server(minecraft, player -> {
            player.serverLevel().setBlockAndUpdate(pos, ModBlocks.WITNESS_PEDESTAL.get().defaultBlockState());
            if (!catalyst.isEmpty() && player.serverLevel().getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal) {
                pedestal.setItem(catalyst.copy());
            }
        });
        run(20, () -> { });
    }

    /** Uses an item on a block the way the game does: the held item first, then the block itself. */
    private static void useItem(Minecraft minecraft, BlockPos pos, ItemStack stack) {
        server(minecraft, player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
            var state = player.serverLevel().getBlockState(pos);
            if (!state.useItemOn(player.getMainHandItem(), player.serverLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
                state.useWithoutItem(player.serverLevel(), player, hit);
            }
        });
    }

    /** Puts a Cistern within reach of the player at the desk, or takes it away. */
    private static void cistern(Minecraft minecraft, boolean present) {
        server(minecraft, player -> player.serverLevel().setBlockAndUpdate(STAGE.offset(2, 0, 2),
                (present ? ModBlocks.REMAINDER_CISTERN.get() : Blocks.AIR).defaultBlockState()));
        run(20, () -> { });
    }

    private static void use(Minecraft minecraft, BlockPos pos) {
        use(minecraft, pos, 6);
    }

    private static void use(Minecraft minecraft, BlockPos pos, int settle) {
        server(minecraft, settle, player -> player.serverLevel().getBlockState(pos).useWithoutItem(
                player.serverLevel(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)));
    }

    private static void resize(Minecraft minecraft, int[] size) {
        run(10, () -> {
            moveCursor(minecraft, 1.0D, 1.0D);
            minecraft.getWindow().setWindowed(size[0], size[1]);
            minecraft.options.guiScale().set(2);
            minecraft.resizeDisplay();
        });
    }

    /** Tells the game where the cursor is without moving the real one. */
    private static void moveCursor(Minecraft minecraft, double guiX, double guiY) {
        try {
            Method move = net.minecraft.client.MouseHandler.class
                    .getDeclaredMethod("onMove", long.class, double.class, double.class);
            move.setAccessible(true);
            double scale = minecraft.getWindow().getGuiScale();
            move.invoke(minecraft.mouseHandler, minecraft.getWindow().getWindow(), guiX * scale, guiY * scale);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void close(Minecraft minecraft) {
        run(5, () -> {
            moveCursor(minecraft, 1.0D, 1.0D);
            if (minecraft.screen instanceof AbstractContainerScreen<?> && minecraft.player != null) {
                minecraft.player.closeContainer();
            }
            minecraft.setScreen(null);
        });
    }

    private static void shot(String name) {
        STEPS.add(() -> takeShot(name));
    }

    private static boolean takeShot(String name) {
        if (waited == 1) {
            if (!name.contains("tooltip") && !name.startsWith("desk-table-") && !name.startsWith("desk-pedestal-")
                    && !name.startsWith("desk-remainder-") && !name.startsWith("desk-press-")
                    && !name.startsWith("desk-in-hand-") && !name.startsWith("altars-desk-")) {
                moveCursor(Minecraft.getInstance(), 1.0D, 1.0D);
            }
            return false;
        }
        if (waited == 3) {
            shotDone = false;
            pendingShot = LOCALE + "-" + name;
        }
        return waited > 3 && shotDone;
    }

    /** Captures a scrolling panel from top to bottom, at most twelve parts. */
    private static void scrolledShots(Minecraft minecraft, String name, String scrollField, String xField, String yField) {
        for (int part = 0; part < 12; part++) {
            int index = part;
            boolean[] ended = {false};
            STEPS.add(() -> {
                if (waited == 1 && index > 0) {
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) minecraft.screen;
                    int before = intField(screen, scrollField);
                    double x = screen.getGuiLeft() + intField(screen, xField) + 10;
                    double y = screen.getGuiTop() + screen.getYSize() * 0.6D;
                    int visible = screen.getYSize() - intField(screen, yField) - 70;
                    for (int i = 0; i < 60 && intField(screen, scrollField) - before < visible; i++) {
                        int last = intField(screen, scrollField);
                        screen.mouseScrolled(x, y, 0.0D, -1.0D);
                        if (intField(screen, scrollField) == last) {
                            break;
                        }
                    }
                    ended[0] = intField(screen, scrollField) == before;
                }
                return waited > 5;
            });
            STEPS.add(() -> ended[0] || takeShot(name + "-" + index));
        }
    }

    private static int intField(Object target, String name) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(target);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /** No built-in theorem has an aspect that the default profiles block, so the End blocks one here. */
    private static void blockKineticInTheEnd(boolean blocked) {
        run(2, () -> {
            Map<String, DimensionConstants> profiles = new TreeMap<>(DimensionConstantsServices.serverProfiles());
            profiles.put("minecraft:the_end", new DimensionConstants(
                    "minecraft:the_end", 0.5D, blocked ? Set.of(RuneAspect.KINETIC) : Set.of(), 1.0D, profiles.get("minecraft:the_end").strengths()));
            DimensionConstantsServices.publishServer(profiles);
            DimensionConstantsServices.publishClient(profiles);
        });
    }
}
