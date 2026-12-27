package com.mathmod.terrain;

import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.errand.Carrier;
import com.mathmod.program.CirclePrice;
import com.mathmod.registry.ModBlocks;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.LongDig.Order;
import com.mathmod.terrain.TerrainGameTests.Site;
import com.mathmod.terrain.TerrainRefusal.Why;
import com.mathmod.terrain.TerrainWork.Plan;
import com.mathmod.terrain.TerrainWork.Receipt;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** P14-B in a real server world: every block that goes is in the chest once, whatever happens on the way. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LongDigGameTests {
    private static final CirclePrice PRICE = new CirclePrice(4, Map.of(ProgramQuantities.SPACE, 4), Map.of(), Map.of());

    private LongDigGameTests() {
    }

    // ---- one block

    @GameTest(template = "empty")
    public static void harvestGivesWhatAnIronToolWould(GameTestHelper helper) {
        try (Mine mine = new Mine(helper)) {
            Map<Block, Item> gifts = Map.of(Blocks.STONE, Items.COBBLESTONE, Blocks.GRASS_BLOCK, Items.DIRT, Blocks.SNOW_BLOCK, Items.SNOWBALL,
                    Blocks.IRON_ORE, Items.RAW_IRON, Blocks.OAK_LOG, Items.OAK_LOG, Blocks.CLAY, Items.CLAY_BALL);
            gifts.forEach((block, item) -> {
                int amount = block == Blocks.SNOW_BLOCK || block == Blocks.CLAY ? 4 : 1;
                helper.assertTrue(mine.take(block).done() && mine.stored(item) == amount, block + " gives " + amount + " of " + item + ": " + mine.stored(item));
            });
            helper.assertTrue(mine.site.player.totalExperience == 0, "none of these gives experience");
            helper.assertTrue(mine.take(Blocks.DIAMOND_ORE).done() && mine.stored(Items.DIAMOND) == 1, "an ore gives what is in it");
            int experience = mine.site.player.totalExperience;
            helper.assertTrue(experience >= 3 && experience <= 7, "and its experience, to who digs: " + experience);
            int before = mine.stored(null);
            helper.assertTrue(mine.take(Blocks.GLASS).done() && mine.stored(null) == before, "glass gives nothing, as in the game");
            helper.assertTrue(mine.site.items().isEmpty(), "nothing lies on the floor");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void harvestTakesAllOfABlockOrNone(GameTestHelper helper) {
        try (Mine mine = new Mine(helper)) {
            BlockPos pos = mine.site.middle.offset(0, 0, 1);
            Consumer<BlockDropsEvent> more = event -> {
                if (event.getPos().equals(pos)) {
                    event.getDrops().add(new ItemEntity(event.getLevel(), 0.0D, 0.0D, 0.0D, new ItemStack(Items.EMERALD, 2)));
                }
            };
            NeoForge.EVENT_BUS.addListener(BlockDropsEvent.class, more);
            try {
                mine.leaveRoom(5);
                Receipt receipt = mine.take(Blocks.DIAMOND_ORE);
                helper.assertTrue(receipt.refusal().orElseThrow().why() == Why.FULL && mine.site.level.getBlockState(pos).is(Blocks.DIAMOND_ORE), "it stays: " + receipt);
                helper.assertTrue(mine.stored(Items.DIAMOND) == 0 && mine.stored(Items.EMERALD) == 0 && mine.site.player.totalExperience == 0, "and what did fit is taken out again");
                mine.container().clearContent();
                helper.assertTrue(mine.take(Blocks.DIAMOND_ORE).done() && mine.stored(Items.DIAMOND) == 1 && mine.stored(Items.EMERALD) == 2, "what another mod adds goes in too");
            } finally {
                NeoForge.EVENT_BUS.unregister(more);
            }
            Consumer<BlockDropsEvent> none = event -> event.setCanceled(event.getPos().equals(pos));
            NeoForge.EVENT_BUS.addListener(BlockDropsEvent.class, none);
            try {
                helper.assertTrue(mine.take(Blocks.DIAMOND_ORE).done() && mine.stored(Items.DIAMOND) == 1, "and what it takes away does not");
            } finally {
                NeoForge.EVENT_BUS.unregister(none);
            }
            helper.assertTrue(mine.site.items().isEmpty(), "nothing lies on the floor");
        }
        helper.succeed();
    }

    // ---- many blocks

    @GameTest(template = "empty")
    public static void longDigTakesFewBlocksInOneBeatAndPaysByTheStack(GameTestHelper helper) {
        try (Mine mine = new Mine(helper)) {
            List<BlockPos> places = mine.rock(100);
            LongDig dig = mine.started();
            mine.beat(dig, places);
            helper.assertTrue(mine.gone(places) == Ranges.DRILL_PACE.count() && mine.stored(Items.COBBLESTONE) == Ranges.DRILL_PACE.count(), "no more than 16 at once: " + mine.gone(places));
            helper.assertTrue(mine.cistern().amount() == 46, "the first 64 are paid: " + mine.cistern().amount());
            for (int beat = 0; beat < 6; beat++) {
                mine.beat(dig, places);
            }
            helper.assertTrue(!dig.digs() && mine.gone(places) == 100 && mine.stored(Items.COBBLESTONE) == 100, "each block is in the chest once: " + mine.stored(Items.COBBLESTONE));
            helper.assertTrue(mine.cistern().amount() == 42 && mine.site.items().isEmpty(), "two payments for 100: " + mine.cistern().amount());

            // The air of a cave is free, but looking at it is work too.
            List<BlockPos> cave = new ArrayList<>();
            BlockPos.betweenClosed(mine.site.middle.offset(-7, 10, 0), mine.site.middle.offset(7, 30, 0)).forEach(pos -> cave.add(pos.immutable()));
            LongDig empty = mine.started();
            mine.beat(empty, cave);
            helper.assertTrue(empty.digs() && empty.passed() == LongDig.MOST_LOOKS, "and it looks at no more than 256: " + empty.passed());
            mine.beat(empty, cave);
            helper.assertTrue(!empty.digs() && mine.cistern().amount() == 42, "air costs nothing");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void longDigWaitsForAFullChestAndGoesOn(GameTestHelper helper) {
        try (Mine mine = new Mine(helper)) {
            List<BlockPos> places = mine.rock(30);
            mine.leaveRoom(5);
            LongDig dig = mine.started();
            mine.beat(dig, places);
            helper.assertTrue(mine.gone(places) == 5 && mine.stored(Items.COBBLESTONE) == 64, "until it is full: " + mine.gone(places));
            helper.assertTrue(dig.digs() && mine.waits(dig).equals("ritual.mathmod.dig.waits_full"), "it says so: " + dig.waits());
            for (int beat = 0; beat < 2 * LongDig.LOOK_BEATS; beat++) {
                mine.beat(dig, places);
            }
            helper.assertTrue(mine.gone(places) == 5 && mine.stored(Items.COBBLESTONE) == 64 && mine.cistern().amount() == 46, "waiting changes and costs nothing");
            mine.container().clearContent();
            for (int beat = 0; beat < LongDig.LOOK_BEATS + 1; beat++) {
                mine.beat(dig, places);
            }
            helper.assertTrue(!dig.digs() && mine.gone(places) == 30 && mine.stored(Items.COBBLESTONE) == 25 && mine.site.items().isEmpty(), "with room, it goes on by itself: " + mine.stored(Items.COBBLESTONE));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void longDigWaitsWhileItsChestIsBroken(GameTestHelper helper) {
        try (Mine mine = new Mine(helper)) {
            List<BlockPos> places = mine.rock(40);
            LongDig dig = mine.started();
            mine.beat(dig, places);
            mine.site.level.destroyBlock(mine.chest, true);
            int floor = mine.site.items().stream().filter(stack -> stack.is(Items.COBBLESTONE)).mapToInt(ItemStack::getCount).sum();
            mine.beat(dig, places);
            helper.assertTrue(floor == 16 && mine.gone(places) == 16 && mine.waits(dig).equals("ritual.mathmod.dig.waits_chest"), "it digs nothing without one: " + dig.waits());
            mine.site.put(mine.chest, Blocks.BARREL);
            for (int beat = 0; beat < LongDig.LOOK_BEATS + 2; beat++) {
                mine.beat(dig, places);
            }
            helper.assertTrue(!dig.digs() && mine.gone(places) == 40 && mine.stored(Items.COBBLESTONE) + floor == 40, "and fills the new one with the others: " + mine.stored(Items.COBBLESTONE));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void longDigGoesOnAfterTheWorldIsLoadedAgain(GameTestHelper helper) {
        try (Mine mine = new Mine(helper)) {
            List<BlockPos> places = mine.rock(70);
            LongDig dig = mine.started();
            mine.beat(dig, places);
            LongDig older = mine.loaded(dig);
            for (int beat = 0; beat < 2; beat++) {
                dig = mine.loaded(dig);
                mine.beat(dig, places);
            }
            helper.assertTrue(mine.gone(places) == 48 && dig.passed() == 48 && mine.stored(Items.COBBLESTONE) == 48, "nothing twice, and nothing left out: " + mine.stored(Items.COBBLESTONE));
            // As after a crash that lost the last seconds of the Anchor only: what is gone is passed over.
            for (int beat = 0; beat < 3; beat++) {
                mine.beat(older, places);
            }
            helper.assertTrue(!older.digs() && mine.gone(places) == 70 && mine.stored(Items.COBBLESTONE) == 70, "an older memory digs nothing twice: " + mine.stored(Items.COBBLESTONE));
            helper.assertTrue(mine.cistern().amount() == 46, "nor pays twice: " + mine.cistern().amount());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void longDigWaitsForAChunkAndForRemainder(GameTestHelper helper) {
        try (Mine mine = new Mine(helper)) {
            BlockPos far = mine.site.middle;
            while (mine.site.level.hasChunkAt(far)) {
                far = far.east(16);
            }
            List<BlockPos> places = new ArrayList<>(mine.rock(3));
            places.add(far);
            LongDig dig = mine.started();
            mine.beat(dig, places);
            helper.assertTrue(mine.gone(places.subList(0, 3)) == 3 && mine.waits(dig).endsWith("execute_terrain_unloaded") && !mine.site.level.hasChunkAt(far), "it waits, and loads nothing: " + dig.waits());

            List<BlockPos> near = mine.rock(3);
            LongDig away = mine.started();
            away.beat(mine.site.level, mine.site.middle, new Order(near, 3.0D, far, PRICE));
            helper.assertTrue(mine.gone(near) == 0 && mine.waits(away).equals("ritual.mathmod.dig.waits_chest_far"), "a chest far away is not loaded either: " + away.waits());

            LongDig poor = mine.started();
            mine.cistern().take(mine.cistern().amount());
            mine.beat(poor, near);
            helper.assertTrue(mine.gone(near) == 0 && poor.digs() && mine.waits(poor).endsWith("missing_payment"), "without Remainder it takes nothing: " + poor.waits());
            mine.cistern().add(4);
            for (int beat = 0; beat < LongDig.LOOK_BEATS; beat++) {
                mine.beat(poor, near);
            }
            helper.assertTrue(!poor.digs() && mine.gone(near) == 3 && mine.cistern().amount() == 0 && mine.stored(Items.COBBLESTONE) == 6, "and goes on once there is some");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void longDigStopsWhereAnotherModForbidsIt(GameTestHelper helper) {
        try (Mine mine = new Mine(helper)) {
            List<BlockPos> places = mine.rock(10);
            Consumer<BlockEvent.BreakEvent> claim = event -> event.setCanceled(event.getPos().equals(places.get(6)));
            NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, claim);
            LongDig dig = mine.started();
            try {
                mine.beat(dig, places);
            } finally {
                NeoForge.EVENT_BUS.unregister(claim);
            }
            helper.assertTrue(!dig.digs() && mine.gone(places) == 6 && mine.stored(Items.COBBLESTONE) == 6, "it ends there: " + mine.gone(places));
            dig.start(mine.site.player);
            mine.beat(dig, places);
            helper.assertTrue(mine.gone(places) == 10 && mine.stored(Items.COBBLESTONE) == 10 && mine.cistern().amount() == 46, "started again, it goes on, and what was paid counts");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void longDigTakesWhatStandsThereNowAndNeverGoesBack(GameTestHelper helper) {
        try (Mine mine = new Mine(helper)) {
            List<BlockPos> places = mine.rock(30);
            LongDig dig = mine.started();
            mine.beat(dig, places);
            mine.site.put(places.get(2), Blocks.OAK_PLANKS);
            mine.site.put(places.get(18), Blocks.OAK_LOG);
            mine.site.put(places.get(20), Blocks.CHEST);
            Container other = (Container) mine.site.level.getBlockEntity(places.get(20));
            other.setItem(0, new ItemStack(Items.DIAMOND, 9));
            mine.beat(dig, places);
            helper.assertTrue(mine.site.level.getBlockState(places.get(2)).is(Blocks.OAK_PLANKS), "what somebody builds in the dug part stays");
            helper.assertTrue(mine.stored(Items.OAK_LOG) == 1 && mine.stored(Items.COBBLESTONE) == 19, "it takes what stands there now");
            helper.assertTrue(dig.digs() && mine.waits(dig).endsWith("execute_terrain_working") && other.getItem(0).getCount() == 9, "and waits before a chest: " + dig.waits());
            other.clearContent();
            mine.site.put(places.get(20), Blocks.AIR);
            for (int beat = 0; beat < LongDig.LOOK_BEATS; beat++) {
                mine.beat(dig, places);
            }
            helper.assertTrue(!dig.digs() && mine.stored(Items.COBBLESTONE) == 28 && mine.stored(Items.DIAMOND) == 0 && mine.site.items().isEmpty(), "then it goes on: " + mine.stored(Items.COBBLESTONE));
        }
        helper.succeed();
    }

    /** A place with a barrel and a Cistern with 50. */
    private static final class Mine implements AutoCloseable {
        private final Site site;
        private final BlockPos chest;
        private final BlockPos cistern;

        private Mine(GameTestHelper helper) {
            site = new Site(helper);
            chest = site.middle.offset(-6, 0, -2);
            cistern = site.middle.offset(2, 0, -2);
            site.put(chest, Blocks.BARREL);
            site.put(cistern, ModBlocks.REMAINDER_CISTERN.get());
            cistern().add(50);
        }

        private RemainderCisternBlockEntity cistern() {
            return (RemainderCisternBlockEntity) site.level.getBlockEntity(cistern);
        }

        private Container container() {
            return (Container) site.level.getBlockEntity(chest);
        }

        private List<IItemHandler> store() {
            return List.of(site.level.getCapability(Capabilities.ItemHandler.BLOCK, chest, null));
        }

        /** @param item {@code null} for all */
        private int stored(Item item) {
            return Carrier.count(store(), stack -> item == null || stack.is(item));
        }

        /** Room for so many cobblestones, and for nothing else. */
        private void leaveRoom(int stones) {
            for (int slot = 0; slot < container().getContainerSize(); slot++) {
                container().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            container().setItem(0, new ItemStack(Items.COBBLESTONE, 64 - stones));
        }

        private Receipt take(Block block) {
            BlockPos pos = site.middle.offset(0, 0, 1);
            site.put(pos, block);
            Plan plan = Harvest.plan(site.level, site.player, pos, 3.0D);
            return Harvest.take(site.level, site.player, plan, store(), chest);
        }

        private List<BlockPos> rock(int blocks) {
            List<BlockPos> places = new ArrayList<>();
            for (int i = 0; i < blocks; i++) {
                BlockPos pos = site.middle.offset(i % 5 - 2, i / 25, 1 + i / 5 % 5);
                site.put(pos, Blocks.STONE);
                places.add(pos);
            }
            return List.copyOf(places);
        }

        private int gone(List<BlockPos> places) {
            return (int) places.stream().filter(site.level::isEmptyBlock).count();
        }

        private LongDig started() {
            LongDig dig = new LongDig();
            dig.start(site.player);
            return dig;
        }

        private void beat(LongDig dig, List<BlockPos> places) {
            dig.beat(site.level, site.middle, new Order(places, 3.0D, chest, PRICE));
        }

        private LongDig loaded(LongDig dig) {
            LongDig loaded = new LongDig();
            loaded.load(dig.save().copy());
            return loaded;
        }

        private String waits(LongDig dig) {
            return dig.waits().map(why -> ((TranslatableContents) why.getContents()).getKey()).orElse("");
        }

        @Override
        public void close() {
            site.close();
        }
    }
}
