package com.mathmod.structure;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.block.DemonstrationTableBlock;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramStorage;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.RuneTier;
import com.mathmod.screen.RuneProgrammerMenu;
import com.mathmod.structure.StructureRule.Kind;
import com.mathmod.structure.StructureRule.Lack;
import com.mathmod.structure.StructureRules.Fallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Real altars around a real table: which level they reach, what breaks them and what the table says about it. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StructureGameTests {
    private static final String MANUAL = "/assets/mathmod/patchouli_books/field_manual/%s/entries/%s.json";
    private static final int THREE = 0;
    private static final int FOUR = 1;
    private static final int COMPACT = 2;

    private StructureGameTests() {
    }

    @GameTest(template = "empty")
    public static void theAltarsOfTheManualReachTheirLevels(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos table = table(level, helper, -46);
        try {
            helper.assertTrue(sample("pt_br", THREE).equals(sample("en_us", THREE)) && sample("pt_br", FOUR).equals(sample("en_us", FOUR))
                            && sample("pt_br", COMPACT).equals(sample("en_us", COMPACT)),
                    "the manual must show the same altars in both languages");
            expect(helper, level, table, RuneTier.REFINED, Kind.MASS);
            build(level, table, sample("en_us", THREE));
            expect(helper, level, table, RuneTier.ARCANE, Kind.SYMMETRY, Kind.MASS, Kind.BLOCKS, Kind.PEDESTALS);

            clear(level, table);
            build(level, table, sample("en_us", FOUR));
            expect(helper, level, table, RuneTier.ARCANE, Kind.PEDESTALS);
            seal(level, table.offset(2, 0, 2), new ItemStack(ModItems.RECURSIVE_SEAL.get()));
            expect(helper, level, table, RuneTier.METAMAGICAL);
        } finally {
            clear(level, table);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oneOddBlockIsFoundAndTheRestOfTheWorldIsNot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos table = table(level, helper, -34);
        try {
            build(level, table, sample("en_us", THREE));
            BlockPos corner = table.offset(3, 3, 3);
            level.setBlockAndUpdate(corner, Blocks.AIR.defaultBlockState());
            expect(helper, level, table, RuneTier.REFINED, Kind.SYMMETRY);
            List<Built.Mismatch> cells = StructureScan.read(level, table).lacks().getFirst().cells();
            helper.assertTrue(cells.equals(List.of(new Built.Mismatch(new Cell(3, 3, 3), "minecraft:amethyst_block", null))),
                    "the empty corner must be the one named: " + cells);
            level.setBlockAndUpdate(corner, Blocks.AMETHYST_BLOCK.defaultBlockState());

            level.setBlockAndUpdate(table.offset(1, 0, 2), Blocks.DIRT.defaultBlockState());
            level.setBlockAndUpdate(table.offset(1, 1, 2), Blocks.TORCH.defaultBlockState());
            level.setBlockAndUpdate(table.offset(-1, 3, 1), Blocks.OAK_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(table.offset(5, 0, 0), Blocks.OAK_PLANKS.defaultBlockState());
            helper.assertTrue(DemonstrationTableBlock.supportedTier(level, table) == RuneTier.ARCANE,
                    "the ground, a torch, a hanging block and a far one must not count");
            level.setBlockAndUpdate(table.offset(-1, 0, 2), Blocks.OAK_PLANKS.defaultBlockState());
            expect(helper, level, table, RuneTier.REFINED, Kind.SYMMETRY);
        } finally {
            clear(level, table);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theAreaFollowsTheReachOfItsDimension(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        BlockPos table = table(nether, helper, 230);
        BlockPos far = table.offset(6, 0, 0);
        try {
            build(nether, table, sample("en_us", THREE));
            expect(helper, nether, table, RuneTier.ARCANE, Kind.SYMMETRY, Kind.MASS, Kind.BLOCKS, Kind.PEDESTALS);
            nether.setBlockAndUpdate(far, Blocks.OAK_PLANKS.defaultBlockState());
            expect(helper, nether, table, RuneTier.REFINED, Kind.SYMMETRY);
        } finally {
            nether.setBlockAndUpdate(far, Blocks.AIR.defaultBlockState());
            clear(nether, table);
        }

        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        table = table(end, helper, 230);
        try {
            build(end, table, sample("en_us", THREE));
            expect(helper, end, table, RuneTier.REFINED, Kind.MASS);
            List<String> said = said(end, table);
            helper.assertTrue(said.equals(List.of("reached", "next_there", "mass")), "the table must name the dimension: " + said);
            clear(end, table);
            end.setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
            build(end, table, sample("en_us", COMPACT));
            expect(helper, end, table, RuneTier.ARCANE, Kind.PEDESTALS);
            seal(end, table.offset(1, 0, 1), new ItemStack(ModItems.RECURSIVE_SEAL.get()));
            expect(helper, end, table, RuneTier.METAMAGICAL);
        } finally {
            clear(end, table);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theDeskFollowsTheAltar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos table = table(level, helper, -22);
        ServerPlayer player = player(helper, table);
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        int lemma = ProgramPresets.presetForId("resistance_lemma").orElseThrow().buttonId();
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, talisman);
            use(level, player, table);
            RuneProgrammerMenu desk = (RuneProgrammerMenu) player.containerMenu;
            desk.clickMenuButton(player, lemma);
            helper.assertTrue(ProgramStorage.get(player.getMainHandItem()).isEmpty() && desk.inscriptionTier() == RuneTier.REFINED,
                    "a bare table must refuse tier III");

            build(level, table, sample("en_us", THREE));
            desk.clickMenuButton(player, lemma);
            var inscribed = ProgramStorage.get(player.getMainHandItem());
            helper.assertTrue(inscribed.isPresent() && desk.inscriptionTier() == RuneTier.ARCANE,
                    "an altar finished while the desk is open must count at once");

            level.setBlockAndUpdate(table.offset(3, 3, 3), Blocks.AIR.defaultBlockState());
            desk.clickMenuButton(player, ProgramPresets.presetForId("withering_corollary").orElseThrow().buttonId());
            helper.assertTrue(ProgramStorage.get(player.getMainHandItem()).equals(inscribed) && desk.inscriptionTier() == RuneTier.REFINED,
                    "a broken altar must refuse the next proof and leave the inscribed one");
        } finally {
            clear(level, table);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anEmptyHandMeasuresTheAltar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos table = table(level, helper, -10);
        ServerPlayer player = player(helper, table);
        try {
            use(level, player, table);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "measuring must not open the desk");
            build(level, table, sample("en_us", THREE));
            level.setBlockAndUpdate(table.offset(3, 3, 3), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(table.offset(-1, 0, 2), Blocks.OAK_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(table.offset(3, 0, 2), Blocks.QUARTZ_BRICKS.defaultBlockState());
            List<String> said = said(level, table);
            helper.assertTrue(said.equals(List.of("reached", "next", "symmetry.quarter_turns", "surplus", "swap")),
                    "the two nearest odd blocks are named: " + said);
            level.setBlockAndUpdate(table.offset(-1, 0, 2), Blocks.AIR.defaultBlockState());
            said = said(level, table);
            helper.assertTrue(said.equals(List.of("reached", "next", "symmetry.quarter_turns", "swap", "missing")),
                    "the next ones follow: " + said);
        } finally {
            clear(level, table);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aRuleWithAnUnknownBlockIsRefused(GameTestHelper helper) {
        helper.assertTrue(StructureRules.ids().containsAll(Set.of("mathmod:altar", "mathmod:altar_archive")), "both altars must be loaded");
        Resource shipped = helper.getLevel().getServer().getResourceManager()
                .getResource(MathMod.id(StructureRuleReloadListener.PATH + "/altar.json")).orElseThrow();
        String rule = "{\"schema_version\": 1, \"core\": \"mathmod:demonstration_table\", \"level\": 3, \"radius\": 3, \"height\": 5, \"blocks\": {\"%s\": 1}}";
        var loaded = StructureRuleReloadListener.load(Map.of(
                MathMod.id(StructureRuleReloadListener.PATH + "/gone.json"), file(shipped, rule.formatted("other_mod:gone")),
                MathMod.id(StructureRuleReloadListener.PATH + "/here.json"), file(shipped, rule.formatted("minecraft:bookshelf"))));
        helper.assertTrue(loaded.refused().keySet().equals(Set.of("mathmod:gone")) && loaded.rules().keySet().equals(Set.of("mathmod:here")),
                "a block that is not in the game must refuse its file only: " + loaded);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aRefusedStructureFallsBackAsItsMessageSays(GameTestHelper helper) {
        Map<String, StructureRule> before = StructureRules.ids().stream().collect(Collectors.toMap(id -> id, id -> StructureRules.byId(id).orElseThrow()));
        StructureRule lathe = before.get("mathmod:lathe");
        ResourceLocation path = MathMod.id(StructureRuleReloadListener.PATH + "/lathe.json");
        Resource shipped = helper.getLevel().getServer().getResourceManager().getResource(path).orElseThrow();
        Resource bad = file(shipped, "{\"schema_version\": 1, \"massa\": 8}");
        var loaded = StructureRuleReloadListener.load(Map.of(path, bad,
                ResourceLocation.fromNamespaceAndPath("a_pack", StructureRuleReloadListener.PATH + "/tower.json"), bad));
        try {
            StructureRules.publish(Map.of());
            var starting = StructureRuleReloadListener.publish(loaded);
            helper.assertTrue(starting.equals(Map.of("mathmod:lathe", Fallback.OF_THE_MOD, "a_pack:tower", Fallback.LEFT_OUT))
                            && StructureRules.ids().equals(Set.of("mathmod:lathe")) && StructureRules.byId("mathmod:lathe").orElseThrow().equals(lathe),
                    "a server that starts with a bad file must use the rule of the mod: " + starting);

            StructureRule changed = lathe.lowered(3);
            StructureRules.publish(Map.of("mathmod:lathe", changed));
            var reloading = StructureRuleReloadListener.publish(loaded);
            helper.assertTrue(reloading.get("mathmod:lathe") == Fallback.LAST_VALID && StructureRules.byId("mathmod:lathe").orElseThrow().equals(changed),
                    "a reload with a bad file must keep the last valid rule: " + reloading);
        } finally {
            StructureRules.publish(before);
        }
        helper.succeed();
    }

    private static Resource file(Resource shipped, String json) {
        return new Resource(shipped.source(), () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    private static void expect(GameTestHelper helper, ServerLevel level, BlockPos table, RuneTier tier, Kind... lacks) {
        StructureScan.Reading reading = StructureScan.read(level, table);
        helper.assertTrue(DemonstrationTableBlock.supportedTier(level, table) == tier
                        && reading.lacks().stream().map(Lack::kind).toList().equals(List.of(lacks)),
                "expected " + tier + " and " + List.of(lacks) + ", got " + reading);
    }

    /** The answers of the table, without their numbers and names. */
    private static List<String> said(ServerLevel level, BlockPos table) {
        return StructureReport.lines(RuneTier.REFINED, StructureScan.read(level, table), DimensionConstantsServices.forLevel(level)).stream()
                .map(line -> ((TranslatableContents) line.getContents()).getKey().substring("structure.mathmod.".length())).toList();
    }

    // ---- the drawings of the manual

    private static JsonObject sample(String locale, int index) {
        return sample("environment/altar", locale, index);
    }

    /** @param index which one of the drawings of that entry */
    public static JsonObject sample(String entry, String locale, int index) {
        try (Reader reader = new InputStreamReader(StructureGameTests.class.getResourceAsStream(MANUAL.formatted(locale, entry)), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("pages").asList().stream()
                    .map(JsonElement::getAsJsonObject)
                    .filter(page -> page.has("multiblock"))
                    .skip(index).findFirst().orElseThrow().getAsJsonObject("multiblock");
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /** Builds a drawing with its "0" on the core. The first layer of the page is the top one. */
    public static void build(ServerLevel level, BlockPos core, JsonObject drawing) {
        JsonObject blocks = drawing.getAsJsonObject("mapping");
        JsonArray layers = drawing.getAsJsonArray("pattern");
        for (int layer = 0; layer < layers.size(); layer++) {
            JsonArray rows = layers.get(layers.size() - 1 - layer).getAsJsonArray();
            for (int x = 0; x < rows.size(); x++) {
                String row = rows.get(x).getAsString();
                for (int z = 0; z < row.length(); z++) {
                    String key = row.substring(z, z + 1);
                    if (!key.isBlank()) {
                        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(blocks.get(key).getAsString()));
                        level.setBlockAndUpdate(core.offset(x - rows.size() / 2, layer, z - row.length() / 2), block.defaultBlockState());
                    }
                }
            }
        }
    }

    // ---- world

    /** A table on a stone floor in the middle of its chunk. */
    private static BlockPos table(ServerLevel level, GameTestHelper helper, int y) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos table = new BlockPos((origin.getX() & ~15) + 8, y, (origin.getZ() & ~15) + 8);
        clear(level, table);
        BlockPos.betweenClosed(table.offset(-5, -1, -5), table.offset(5, -1, 5))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState()));
        level.setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        return table;
    }

    private static void clear(ServerLevel level, BlockPos table) {
        for (BlockPos pos : BlockPos.betweenClosed(table.offset(-5, 0, -5), table.offset(5, 5, 5))) {
            if (level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal) {
                pedestal.setItem(ItemStack.EMPTY);
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void seal(ServerLevel level, BlockPos pedestal, ItemStack stack) {
        ((WitnessPedestalBlockEntity) level.getBlockEntity(pedestal)).setItem(stack);
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos table) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setPos(Vec3.atBottomCenterOf(table).add(0.0D, 0.0D, 1.5D));
        return player;
    }

    private static void use(ServerLevel level, ServerPlayer player, BlockPos table) {
        level.getBlockState(table).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false));
    }
}
