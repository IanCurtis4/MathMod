package com.mathmod.terrain;

import com.mathmod.MathMod;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.program.ProgramCostLine;
import com.mathmod.program.ProgramCosts;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.scene.Effect;
import com.mathmod.scene.SpellEffects;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.TerrainRefusal.Why;
import com.mathmod.terrain.TerrainWork.Plan;
import com.mathmod.terrain.TerrainWork.Receipt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/** P14-A in a real server world: all or nothing, what is refused, who may forbid it, and what stands around. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TerrainGameTests {
    private static final double STONE = 3.0D;

    private TerrainGameTests() {
    }

    @GameTest(template = "empty")
    public static void terrainTakesBlocksAwayAndDropsNothing(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            List<BlockPos> places = site.row(5, Blocks.STONE);
            site.put(places.get(2), Blocks.AIR);
            site.put(places.get(3), Blocks.DIAMOND_ORE);
            Receipt receipt = TerrainWork.commit(site.level, site.player, site.plan(places));
            helper.assertTrue(receipt.done() && receipt.changes().size() == 4, "air is passed over: " + receipt);
            helper.assertTrue(places.stream().allMatch(site.level::isEmptyBlock), "all are gone");
            helper.assertTrue(site.items().isEmpty(), "nothing drops, not even a diamond: " + site.items());
            helper.assertTrue(site.plan(places).refusal().orElseThrow().why() == Why.NOTHING, "there is nothing left to take");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void terrainFailureHalfWayPutsEverythingBack(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            List<BlockPos> places = site.row(6, Blocks.STONE);
            Plan plan = site.plan(places);
            for (boolean thrown : new boolean[]{false, true}) {
                AtomicInteger writes = new AtomicInteger();
                Receipt receipt = TerrainWork.commit(site.level, site.player, plan, (level, pos, state) -> {
                    if (writes.incrementAndGet() == 4) {
                        // The worst case: the block did change, and then something went wrong.
                        TerrainWork.WORLD.write(level, pos, state);
                        if (thrown) {
                            throw new IllegalStateException("another mod fails here on purpose");
                        }
                        return false;
                    }
                    return TerrainWork.WORLD.write(level, pos, state);
                });
                helper.assertTrue(!receipt.done() && !receipt.broken() && receipt.changes().isEmpty(), "the work must fail whole: " + receipt);
                helper.assertTrue(site.all(places, Blocks.STONE) && site.items().isEmpty(), "every block is back, and none became an item");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void terrainSaysWhenABlockCannotGoBack(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            List<BlockPos> places = site.row(3, Blocks.STONE);
            AtomicInteger writes = new AtomicInteger();
            Receipt receipt = TerrainWork.commit(site.level, site.player, site.plan(places),
                    (level, pos, state) -> writes.incrementAndGet() <= 2 && TerrainWork.WORLD.write(level, pos, state));
            helper.assertTrue(!receipt.done() && receipt.broken(), "a lost block is told apart from a clean failure: " + receipt);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void terrainRefusesWhatIsNotSimple(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            List<BlockPos> places = site.row(3, Blocks.STONE);
            BlockPos odd = places.get(1);
            Map<Why, List<Block>> refused = Map.of(
                    Why.FLUID, List.of(Blocks.WATER, Blocks.LAVA),
                    Why.UNBREAKABLE, List.of(Blocks.BEDROCK, Blocks.NETHER_PORTAL, Blocks.END_PORTAL, Blocks.END_PORTAL_FRAME),
                    Why.WORKING, List.of(Blocks.CHEST, Blocks.FURNACE, Blocks.HOPPER, Blocks.SPAWNER, Blocks.PISTON, Blocks.TNT, Blocks.REDSTONE_BLOCK,
                            Blocks.OBSERVER, Blocks.RAIL, Blocks.CAULDRON, Blocks.COMPOSTER, Blocks.WHITE_BED, com.mathmod.registry.ModBlocks.RUNE_ANCHOR.get()),
                    Why.TOO_HARD, List.of(Blocks.OBSIDIAN, Blocks.IRON_BLOCK),
                    Why.ATTACHED, List.of(Blocks.TORCH, Blocks.LADDER, Blocks.TALL_GRASS));
            refused.forEach((why, blocks) -> blocks.forEach(block -> {
                site.put(odd, block);
                Plan plan = site.plan(places);
                helper.assertTrue(plan.changes().isEmpty() && plan.refusal().orElseThrow().why() == why
                        && plan.refusal().orElseThrow().pos().equals(odd), block + " must be refused as " + why + ": " + plan);
                helper.assertTrue(!TerrainWork.commit(site.level, site.player, plan).done() && site.level.getBlockState(odd).is(block)
                        && site.level.getBlockState(places.getFirst()).is(Blocks.STONE), block + " must stay, and its neighbours too");
            }));
            site.level.setBlock(odd, Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true), 18);
            helper.assertTrue(site.plan(places).refusal().orElseThrow().why() == Why.FLUID, "a block full of water is water too");
            for (Block block : List.of(Blocks.OAK_STAIRS, Blocks.GLASS, Blocks.OAK_LEAVES, Blocks.SHORT_GRASS, Blocks.SOUL_SAND, Blocks.GRAVEL, Blocks.DIRT_PATH, Blocks.DEEPSLATE)) {
                site.put(odd, block);
                helper.assertTrue(site.plan(places).refusal().isEmpty(), block + " is simple: " + site.plan(places));
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void terrainLeavesAChestAndWhatIsInItAlone(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            List<BlockPos> places = site.row(3, Blocks.STONE);
            BlockPos pos = places.get(1);
            // Seen in the plan as stone, a chest when the work begins.
            Plan early = site.plan(places);
            site.put(pos, Blocks.CHEST);
            ((Container) site.level.getBlockEntity(pos)).setItem(3, new ItemStack(Items.DIAMOND, 7));
            CompoundTag before = site.level.getBlockEntity(pos).saveWithFullMetadata(site.level.registryAccess());
            helper.assertTrue(!TerrainWork.commit(site.level, site.player, early).done() && !site.plan(places).refusal().isEmpty(), "both must refuse");
            helper.assertTrue(before.equals(site.level.getBlockEntity(pos).saveWithFullMetadata(site.level.registryAccess()))
                    && site.items().isEmpty() && site.level.getBlockState(places.getFirst()).is(Blocks.STONE), "the chest keeps its diamonds");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void terrainNeverLoadsAChunk(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            BlockPos far = site.middle;
            while (site.level.hasChunkAt(far)) {
                far = far.east(16);
            }
            BlockPos lastLoaded = new BlockPos((far.getX() & ~15) - 1, far.getY(), far.getZ());
            BlockPos first = site.row(1, Blocks.STONE).getFirst();
            for (BlockPos pos : List.of(far, lastLoaded)) {
                Plan plan = site.plan(List.of(first, pos));
                helper.assertTrue(plan.refusal().orElseThrow().why() == Why.UNLOADED, "a place or a neighbour that is not loaded refuses all: " + plan);
            }
            helper.assertFalse(site.level.hasChunkAt(far), "and looking does not load it");
            helper.assertTrue(site.plan(List.of(first, first.atY(site.level.getMaxBuildHeight()))).refusal().orElseThrow().why() == Why.OUTSIDE, "nor over the world");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void terrainAsksOtherModsAboutEveryBlockFirst(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            List<BlockPos> places = site.row(5, Blocks.STONE);
            List<BlockPos> asked = new ArrayList<>();
            Consumer<BlockEvent.BreakEvent> claim = event -> {
                if (places.contains(event.getPos())) {
                    helper.assertTrue(site.all(places, Blocks.STONE), "nothing may have changed while somebody is asked");
                    asked.add(event.getPos());
                    event.setCanceled(event.getPos().equals(places.getLast()));
                }
            };
            NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, claim);
            try {
                Receipt receipt = TerrainWork.commit(site.level, site.player, site.plan(places));
                helper.assertTrue(receipt.refusal().orElseThrow().why() == Why.PROTECTED && asked.equals(places), "one protected block is enough: " + receipt);
                helper.assertTrue(site.all(places, Blocks.STONE), "and all stay");
            } finally {
                NeoForge.EVENT_BUS.unregister(claim);
            }
            Consumer<BlockEvent.BreakEvent> meddler = event -> {
                if (event.getPos().equals(places.getLast())) {
                    site.put(places.get(1), Blocks.GOLD_BLOCK);
                }
            };
            NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, meddler);
            try {
                Receipt receipt = TerrainWork.commit(site.level, site.player, site.plan(places));
                helper.assertTrue(receipt.refusal().orElseThrow().why() == Why.CHANGED && site.level.getBlockState(places.get(1)).is(Blocks.GOLD_BLOCK)
                        && site.level.getBlockState(places.getFirst()).is(Blocks.STONE), "what somebody put there meanwhile stays: " + receipt);
            } finally {
                NeoForge.EVENT_BUS.unregister(meddler);
            }
            site.player.setGameMode(GameType.ADVENTURE);
            helper.assertTrue(site.plan(places).refusal().orElseThrow().why() == Why.PROTECTED, "adventurers break nothing");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void terrainSwapsAndPutsBlocksAndAsksAboutThem(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            List<BlockPos> places = site.row(4, Blocks.STONE);
            site.put(places.get(1), Blocks.AIR);
            Plan plan = TerrainWork.plan(site.level, site.player, places, Blocks.OAK_PLANKS.defaultBlockState(), STONE);
            Consumer<BlockEvent.EntityMultiPlaceEvent> claim = event -> event.setCanceled(event.getReplacedBlockSnapshots().stream().anyMatch(shot -> shot.getPos().equals(places.get(3))));
            NeoForge.EVENT_BUS.addListener(BlockEvent.EntityMultiPlaceEvent.class, claim);
            try {
                Receipt refused = TerrainWork.commit(site.level, site.player, plan);
                helper.assertTrue(refused.refusal().orElseThrow().why() == Why.PROTECTED && site.level.isEmptyBlock(places.get(1))
                        && site.level.getBlockState(places.getFirst()).is(Blocks.STONE), "a place where nobody may build goes back: " + refused);
            } finally {
                NeoForge.EVENT_BUS.unregister(claim);
            }
            Receipt receipt = TerrainWork.commit(site.level, site.player, plan);
            helper.assertTrue(receipt.done() && receipt.changes().size() == 4 && site.all(places, Blocks.OAK_PLANKS) && site.items().isEmpty(), "all are planks: " + receipt);
            helper.assertTrue(TerrainWork.undo(site.level, site.player, receipt).equals(new TerrainWork.Undone(4, 0))
                    && site.level.isEmptyBlock(places.get(1)) && site.level.getBlockState(places.get(2)).is(Blocks.STONE), "and all go back");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void terrainNeighboursReactAsAfterAPickaxe(GameTestHelper helper) {
        Site site = new Site(helper);
        List<BlockPos> places = site.row(5, Blocks.STONE);
        BlockPos sand = places.get(0).above();
        BlockPos torch = places.get(4).above();
        BlockPos side = places.get(2).north();
        BlockPos door = places.get(2).above();
        site.put(sand, Blocks.SAND);
        site.level.setBlock(torch, Blocks.TORCH.defaultBlockState(), 18);
        site.level.setBlock(side, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.NORTH), 18);
        site.level.setBlock(door, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 18);
        site.level.setBlock(door.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);

        AtomicInteger writes = new AtomicInteger();
        Receipt failed = TerrainWork.commit(site.level, site.player, site.plan(places),
                (level, pos, state) -> writes.incrementAndGet() != 5 && TerrainWork.WORLD.write(level, pos, state));
        helper.assertTrue(!failed.done() && !failed.broken() && site.level.getBlockState(torch).is(Blocks.TORCH) && site.level.getBlockState(side).is(Blocks.WALL_TORCH)
                && site.level.getBlockState(door).is(Blocks.OAK_DOOR) && site.level.getBlockState(door.above()).is(Blocks.OAK_DOOR)
                && site.items().isEmpty(), "after a failure the neighbours never heard of it");

        Receipt receipt = TerrainWork.commit(site.level, site.player, site.plan(places));
        helper.assertTrue(receipt.done(), "the ground goes: " + receipt);
        helper.assertTrue(site.level.isEmptyBlock(torch) && site.level.isEmptyBlock(side) && site.level.isEmptyBlock(door) && site.level.isEmptyBlock(door.above()),
                "what hung on it goes with it, with no half door left");
        List<ItemStack> dropped = site.items();
        helper.assertTrue(dropped.stream().filter(stack -> stack.is(Items.TORCH)).mapToInt(ItemStack::getCount).sum() == 2
                && dropped.stream().filter(stack -> stack.is(Items.OAK_DOOR)).mapToInt(ItemStack::getCount).sum() == 1
                && dropped.stream().mapToInt(ItemStack::getCount).sum() == 3, "each neighbour drops itself once, and nothing else drops: " + dropped);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(site.level.isEmptyBlock(sand) || !site.level.getEntitiesOfClass(FallingBlockEntity.class, site.box()).isEmpty(), "sand falls");
            site.close();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void terrainUndoLeavesWhatSomebodyChanged(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            List<BlockPos> places = site.row(5, Blocks.STONE);
            BlockPos grass = places.get(4).above();
            site.put(places.get(4), Blocks.DIRT);
            site.put(grass, Blocks.SHORT_GRASS);
            List<BlockPos> all = new ArrayList<>(places);
            all.add(grass);
            Receipt receipt = TerrainWork.commit(site.level, site.player, site.plan(all));
            helper.assertTrue(receipt.done() && receipt.changes().size() == 6, "ground and grass go: " + receipt);
            site.put(places.get(1), Blocks.CHEST);
            ((Container) site.level.getBlockEntity(places.get(1))).setItem(0, new ItemStack(Items.EMERALD, 2));
            site.player.moveTo(places.get(2).getX() + 0.5D, places.get(2).getY(), places.get(2).getZ() + 0.5D);
            TerrainWork.Undone undone = TerrainWork.undo(site.level, site.player, receipt);
            helper.assertTrue(undone.equals(new TerrainWork.Undone(4, 2)), "the chest and the player are left alone: " + undone);
            helper.assertTrue(((Container) site.level.getBlockEntity(places.get(1))).getItem(0).getCount() == 2 && site.level.isEmptyBlock(places.get(2)), "neither is built over");
            helper.assertTrue(site.level.getBlockState(places.getFirst()).is(Blocks.STONE) && site.level.getBlockState(grass).is(Blocks.SHORT_GRASS), "the rest is back, grass on its dirt");
            helper.assertTrue(TerrainWork.undo(site.level, site.player, receipt).restored() == 0 && site.items().isEmpty(), "a second time does nothing, and nothing was copied");

            Receipt second = TerrainWork.commit(site.level, site.player, site.plan(List.of(places.get(4), grass)));
            site.level.setBlock(places.get(4), Blocks.GLASS.defaultBlockState(), 18);
            helper.assertTrue(TerrainWork.undo(site.level, site.player, second).equals(new TerrainWork.Undone(0, 2)) && site.level.isEmptyBlock(grass), "grass does not come back on glass");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void terrainStopsAt128Blocks(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            List<BlockPos> places = new ArrayList<>();
            BlockPos.betweenClosed(site.middle.offset(-3, 0, -3), site.middle.offset(3, 2, 3)).forEach(pos -> places.add(pos.immutable()));
            List<BlockPos> most = places.subList(0, Ranges.CARVED_BLOCKS.count());
            most.forEach(pos -> site.put(pos, Blocks.STONE));
            BlockPos more = places.get(Ranges.CARVED_BLOCKS.count());
            site.put(more, Blocks.STONE);
            helper.assertTrue(site.plan(places).refusal().orElseThrow().why() == Why.TOO_MANY && site.all(most, Blocks.STONE), "129 are too many, and none goes");
            Receipt receipt = TerrainWork.commit(site.level, site.player, site.plan(most));
            helper.assertTrue(receipt.done() && receipt.changes().size() == 128 && most.stream().allMatch(site.level::isEmptyBlock)
                    && site.level.getBlockState(more).is(Blocks.STONE), "128 go at once");
            helper.assertTrue(site.items().isEmpty(), "without a single item");
        }
        helper.succeed();
    }

    // ---- the first theorem

    @GameTest(template = "empty")
    public static void euclideanBoreSaysWhatItDoesPaysOnceAndDigs(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            Iterable<BlockPos> wall = BlockPos.betweenClosed(site.middle.offset(-3, -2, 3), site.middle.offset(3, 4, 11));
            wall.forEach(pos -> site.put(pos.immutable(), Blocks.STONE));
            ProgramGraph bore = ProgramPresets.euclideanBore();
            ItemStack talisman = site.funded(bore);
            List<ItemStack> before = site.inventory();

            Effect seen = SpellEffects.of(site.player, bore);
            helper.assertTrue(seen.act() == Effect.Act.UNDO && seen.note().isEmpty() && seen.sites().size() > 30 && seen.sites().size() <= 60, "the desk shows the tunnel: " + seen);
            helper.assertTrue(site.count(wall, Blocks.STONE) == 7 * 7 * 9 && same(before, site.inventory()), "to look costs and changes nothing");

            BlockPos hidden = seen.sites().getLast().pos();
            site.put(hidden, Blocks.CHEST);
            Effect blocked = SpellEffects.of(site.player, bore);
            helper.assertTrue(blocked.sites().isEmpty() && blocked.note().orElseThrow().equals(net.minecraft.network.chat.Component.translatable(
                    "item.mathmod.programmed_talisman.execute_terrain_hidden")), "a chest in the rock is not told: " + blocked);
            ProgramExecutionResult refused = ProgrammedTalismanItem.cast(talisman, site.player);
            helper.assertTrue(!refused.success() && site.level.getBlockState(hidden).is(Blocks.CHEST) && same(before, site.inventory()), "and nothing is paid: " + refused);
            site.put(hidden, Blocks.STONE);

            Consumer<BlockEvent.BreakEvent> claim = event -> event.setCanceled(event.getPlayer() == site.player);
            NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, claim);
            try {
                ProgramExecutionResult denied = ProgrammedTalismanItem.cast(talisman, site.player);
                helper.assertTrue(denied.messageKey().endsWith("execute_terrain_protected") && same(before, site.inventory()), "a claim gives the price back: " + denied);
            } finally {
                NeoForge.EVENT_BUS.unregister(claim);
            }

            ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, site.player);
            helper.assertTrue(result.success() && result.messageKey().equals(ProgramExecutionResult.UNDONE)
                    && result.messageArguments().equals(List.of(seen.sites().size())), "as many as were told: " + result);
            helper.assertTrue(seen.sites().stream().allMatch(gone -> site.level.isEmptyBlock(gone.pos()))
                    && site.count(wall, Blocks.STONE) == 7 * 7 * 9 - seen.sites().size(), "exactly those are gone");
            helper.assertTrue(site.items().isEmpty() && site.inventory().stream().noneMatch(stack -> stack.is(Items.STONE) || stack.is(Items.COBBLESTONE)), "and the caster gets nothing");
            helper.assertFalse(same(before, site.inventory()), "the price was paid");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void euclideanBoreDoesNothingInTheAirOrFromAnAnchor(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            ProgramGraph bore = ProgramPresets.euclideanBore();
            ItemStack talisman = site.funded(bore);
            List<ItemStack> before = site.inventory();
            ProgramExecutionResult missed = ProgrammedTalismanItem.cast(talisman, site.player);
            helper.assertTrue(!missed.success() && missed.messageKey().endsWith("execute_miss") && same(before, site.inventory()), "nothing in reach: " + missed);
            helper.assertFalse(ProgramExecutor.executeFromAnchor(bore, site.level, site.middle.getCenter()).success(), "an Anchor has nobody to answer for it");
        }
        helper.succeed();
    }

    /** In the End, the tunnel is longer than any solid may be. */
    @GameTest(template = "empty")
    public static void euclideanBoreIsTooLongForTheEnd(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(net.minecraft.world.level.Level.END);
        try (Site site = new Site(helper, end)) {
            Iterable<BlockPos> wall = BlockPos.betweenClosed(site.middle.offset(-3, -2, 1), site.middle.offset(3, 4, 9));
            wall.forEach(pos -> site.put(pos.immutable(), Blocks.STONE));
            ItemStack talisman = site.funded(ProgramPresets.euclideanBore());
            List<ItemStack> before = site.inventory();
            ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, site.player);
            helper.assertTrue(!result.success() && result.messageKey().endsWith("execute_solid_too_large"), "it says why: " + result);
            helper.assertTrue(site.count(wall, Blocks.STONE) == 7 * 7 * 9 && same(before, site.inventory()), "nothing goes, and nothing is paid");
        }
        helper.succeed();
    }

    private static boolean same(List<ItemStack> a, List<ItemStack> b) {
        return ItemStack.listMatches(a, b);
    }

    /** A free place high over the test, with a player, that is empty again at the end. */
    static final class Site implements AutoCloseable {
        final ServerLevel level;
        final ServerPlayer player;
        final BlockPos middle;

        Site(GameTestHelper helper) {
            this(helper, helper.getLevel());
        }

        Site(GameTestHelper helper, ServerLevel level) {
            this.level = level;
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            middle = new BlockPos((origin.getX() & ~15) + 8, 220, (origin.getZ() & ~15) + 4);
            player = helper.makeMockServerPlayerInLevel();
            NetworkRegistry.configureMockConnection(player.connection.getConnection());
            player.setGameMode(GameType.SURVIVAL);
            if (player.level() != level) {
                level.getChunkAt(middle);
                player.setServerLevel(level);
            }
            player.moveTo(middle.getX() + 0.5D, middle.getY(), middle.getZ() - 1.5D, 0.0F, 0.0F);
            clear();
        }

        void put(BlockPos pos, Block block) {
            level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }

        List<BlockPos> row(int length, Block block) {
            List<BlockPos> places = new ArrayList<>();
            for (int x = 0; x < length; x++) {
                BlockPos pos = middle.offset(x - 2, 0, 1);
                put(pos, block);
                places.add(pos);
            }
            return List.copyOf(places);
        }

        Plan plan(List<BlockPos> places) {
            return TerrainWork.planRemoval(level, player, places, STONE);
        }

        boolean all(List<BlockPos> places, Block block) {
            return places.stream().map(level::getBlockState).allMatch(state -> state.is(block));
        }

        int count(Iterable<BlockPos> places, Block block) {
            int found = 0;
            for (BlockPos pos : places) {
                BlockState state = level.getBlockState(pos);
                found += state.is(block) ? 1 : 0;
            }
            return found;
        }

        AABB box() {
            return new AABB(middle).inflate(12.0D);
        }

        List<ItemStack> items() {
            return level.getEntitiesOfClass(ItemEntity.class, box()).stream().map(ItemEntity::getItem).toList();
        }

        List<ItemStack> inventory() {
            return player.getInventory().items.stream().map(ItemStack::copy).toList();
        }

        /** A talisman with the proof, and exactly its recommended price in the hands of the player. */
        ItemStack funded(ProgramGraph graph) {
            ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
            ProgramStorage.saveValidated(talisman, graph);
            ProgramResources.set(talisman, ProgramResources.recommendedFor(graph));
            for (ProgramCostLine line : ProgramCosts.planForAvailableSelectors(graph, ProgramResources.get(talisman), Map.of(), true).lines()) {
                String id = Arrays.stream(line.selector().split(",")).map(String::trim)
                        .filter(token -> token.startsWith("minecraft:") || token.startsWith("mathmod:")).findFirst().orElseThrow();
                player.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), line.quantity()));
            }
            return talisman;
        }

        void clear() {
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-7, -3, -4), middle.offset(7, 6, 11))) {
                if (!level.isEmptyBlock(pos)) {
                    if (level.getBlockEntity(pos) instanceof Container container) {
                        container.clearContent();
                    }
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
            level.getEntitiesOfClass(ItemEntity.class, box()).forEach(ItemEntity::discard);
            level.getEntitiesOfClass(FallingBlockEntity.class, box()).forEach(FallingBlockEntity::discard);
        }

        @Override
        public void close() {
            clear();
            player.discard();
        }
    }
}
