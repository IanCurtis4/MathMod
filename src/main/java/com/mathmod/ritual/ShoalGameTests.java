package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.pace.Paces;
import com.mathmod.program.PlayerCastModifiers;
import com.mathmod.registry.ModBlocks;
import com.mathmod.solid.Node;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** A pyramid of chalk over an Anchor, and the clocks of what is in it. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShoalGameTests {
    private static final int HEIGHT = 160;
    private static final int LONG = 60;
    /** At seven dots. */
    private static final double PACE = 0.484D;
    private static final Node TOP = new Node(0, 6, 0);
    private static final List<Node> BASE = List.of(new Node(-4, 2, -4), new Node(4, 2, -4), new Node(4, 2, 4), new Node(-4, 2, 4));

    private ShoalGameTests() {
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static Arrow arrow(ServerLevel level, Vec3 at) {
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        arrow.setPos(at);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.05D, 0.0D, 0.0D);
        level.addFreshEntity(arrow);
        return arrow;
    }

    @GameTest(template = "empty", batch = "shoal", timeoutTicks = 300)
    public static void whatGoesAlongTheFourthAxisLivesMoreSlowly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        player.setNoGravity(true);
        RuneAnchorBlockEntity anchor = pyramid(level, middle, player, Sign.CREATURES, 7);
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(middle.west());

        Arrow slow = arrow(level, middle.getCenter().add(-1.0D, 3.0D, 1.5D));
        Arrow quick = arrow(level, middle.getCenter().add(-1.0D, 14.0D, 1.5D));
        Pig pig = RitualGameTests.pig(level, middle.offset(1, 3, -1));
        pig.setNoGravity(true);
        ItemEntity item = new ItemEntity(level, middle.getX() + 0.5D, middle.getY() + 2.5D, middle.getZ() - 1.5D, new ItemStack(Items.STICK), 0.0D, 0.0D, 0.0D);
        item.setNoGravity(true);
        item.setNeverPickUp();
        level.addFreshEntity(item);
        List<Entity> all = List.of(slow, quick, pig, item);

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(!anchor.execute(level, player).success(), "without Remainder nothing goes");
            cistern.add(5);
            helper.assertTrue(anchor.execute(level, player).success() && anchor.slow().on() && cistern.amount() == 4, "one Remainder starts it: " + cistern.amount());
        });
        double[] from = new double[2];
        int[] age = new int[1];
        helper.runAfterDelay(6, () -> {
            from[0] = slow.getX();
            from[1] = quick.getX();
            age[0] = item.getAge();
            pig.setRemainingFireTicks(200);
        });
        helper.runAfterDelay(6 + LONG, () -> {
            helper.assertTrue(Math.abs(Paces.of(level, slow) - PACE) < 0.01D && Paces.of(level, quick) == 1.0D && Paces.of(level, player) == 1.0D, "only what is inside, and nobody who plays");
            int lived = item.getAge() - age[0];
            helper.assertTrue(Math.abs(lived - LONG * PACE) <= 2.0D, "an item gets older at half the pace: " + lived);
            int burnt = 200 - pig.getRemainingFireTicks();
            helper.assertTrue(Math.abs(burnt - LONG * PACE) <= 2.0D, "and a pig burns so: " + burnt);
            double part = (slow.getX() - from[0]) / (quick.getX() - from[1]);
            // An arrow gets slower on its way, and this one has more of its way before it.
            helper.assertTrue(part > 0.45D && part < 0.62D, "an arrow comes about half as far: " + part);
            helper.assertTrue(cistern.amount() == 4, "one Remainder lasts for minutes");
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).slow().on(), "it is saved");
            helper.assertTrue(anchor.execute(level, player).success() && !anchor.slow().on(), "a touch ends it");
        });
        helper.runAfterDelay(9 + LONG, () -> {
            helper.assertTrue(all.stream().allMatch(entity -> Paces.of(level, entity) == 1.0D), "then all clocks go together again");
            all.forEach(Entity::discard);
            clear(level, middle, anchor);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }

    /** Two furnaces: one inside and one far away get the same coal, and the first one falls behind. */
    @GameTest(template = "empty", batch = "shoal_machines", timeoutTicks = 700)
    public static void aFurnaceFallsBehindWithTheSameCoal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT + 40, (origin.getZ() & ~15) + 8);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        player.setNoGravity(true);
        RuneAnchorBlockEntity anchor = pyramid(level, middle, player, Sign.WORKING, 7);
        ((RemainderCisternBlockEntity) level.getBlockEntity(middle.west())).add(5);
        List<BlockPos> places = List.of(middle.east(2), middle.above(20), middle.south(2));
        places.forEach(pos -> put(level, pos, Blocks.FURNACE.defaultBlockState()));
        FurnaceBlockEntity slow = (FurnaceBlockEntity) level.getBlockEntity(places.get(0));
        FurnaceBlockEntity quick = (FurnaceBlockEntity) level.getBlockEntity(places.get(1));
        FurnaceBlockEntity cold = (FurnaceBlockEntity) level.getBlockEntity(places.get(2));
        for (FurnaceBlockEntity furnace : List.of(slow, quick)) {
            furnace.setItem(0, new ItemStack(Items.RAW_IRON, 8));
            furnace.setItem(1, new ItemStack(Items.COAL, 2));
        }
        helper.runAfterDelay(2, () -> helper.assertTrue(anchor.execute(level, player).success(), "it starts"));
        helper.runAfterDelay(30, () -> helper.assertTrue(Math.abs(Paces.of(level, slow) - PACE) < 0.01D && Paces.of(level, quick) == 1.0D && Paces.of(level, cold) == 1.0D,
                "one that rests keeps its time, and one that is far away"));
        long[] start = new long[]{0L, 0L};
        helper.runAfterDelay(30, () -> {
            start[0] = ticks(level, slow);
            start[1] = ticks(level, quick);
        });
        helper.runAfterDelay(630, () -> {
            long lived = ticks(level, slow) - start[0];
            long world = ticks(level, quick) - start[1];
            helper.assertTrue(Math.abs(world - 600L) <= 1L && Math.abs(lived - world * PACE) <= 2.0D, "it takes 2.07 times as long: " + lived + " of " + world);
            for (FurnaceBlockEntity furnace : List.of(slow, quick)) {
                CompoundTag saved = furnace.saveWithoutMetadata(level.registryAccess());
                long burnt = 1600L * (2 - furnace.getItem(1).getCount()) - saved.getShort("BurnTime");
                helper.assertTrue(Math.abs(burnt - ticks(level, furnace)) <= 1L, "the coal for each item is the same: " + burnt + " for " + ticks(level, furnace));
            }
            places.forEach(pos -> {
                ((FurnaceBlockEntity) level.getBlockEntity(pos)).clearContent();
                put(level, pos, Blocks.AIR.defaultBlockState());
            });
            clear(level, middle, anchor);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }

    /** As near to light as it gets, a clock still goes at a quarter. */
    @GameTest(template = "empty", batch = "shoal_refined", timeoutTicks = 200)
    public static void refinedItStillGoesOn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT - 90, (origin.getZ() & ~15) + 8);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        player.setNoGravity(true);
        RuneAnchorBlockEntity anchor = pyramid(level, middle, player, Sign.CREATURES, 7);
        anchor.writeNode(BASE.get(1), new Mark(Spot.CENTER, Sign.REFINE, 0));
        anchor.writeNode(BASE.get(3), new Mark(Spot.CENTER, Sign.REFINE, 0));
        ((RemainderCisternBlockEntity) level.getBlockEntity(middle.west())).add(5);
        ItemEntity item = new ItemEntity(level, middle.getX() + 0.5D, middle.getY() + 2.5D, middle.getZ() - 1.5D, new ItemStack(Items.STICK), 0.0D, 0.0D, 0.0D);
        item.setNoGravity(true);
        item.setNeverPickUp();
        level.addFreshEntity(item);
        helper.runAfterDelay(2, () -> helper.assertTrue(anchor.execute(level, player).success(), "it starts"));
        int[] age = new int[1];
        helper.runAfterDelay(6, () -> age[0] = item.getAge());
        helper.runAfterDelay(86, () -> {
            helper.assertTrue(Paces.of(level, item) == 0.25D && Math.abs(item.getAge() - age[0] - 20) <= 1, "a quarter, and never nothing: " + (item.getAge() - age[0]));
            int before = item.getAge();
            helper.assertTrue(Paces.hurry(level, item) && Paces.hurry(level, item) && Paces.hurry(level, item) && item.getAge() == before + 3, "a tick that was given is lived through");
            helper.assertTrue(!Paces.hurry(level, item) && item.getAge() == before + 3, "four times the pace is the most");
            clear(level, middle, anchor);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }

    /** Two that travel lose as many ticks as the one that stays gets. */
    @GameTest(template = "empty", batch = "shoal_twins", timeoutTicks = 500)
    public static void whatTwoLoseOneGets(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT - 60, (origin.getZ() & ~15) + 8);
        List<Node> top = List.of(new Node(6, 7, 0), new Node(0, 7, 6), new Node(-6, 7, 0), new Node(0, 7, -6));
        List<Node> nodes = new ArrayList<>(BASE);
        nodes.addAll(top);
        List<Node> bars = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            bars.addAll(Node.between(BASE.get(i), BASE.get((i + 1) % 4)));
            bars.addAll(Node.between(top.get(i), top.get((i + 1) % 4)));
            bars.addAll(Node.between(top.get(i), BASE.get((i + 1) % 4)));
            bars.addAll(Node.between(top.get(i), BASE.get((i + 2) % 4)));
        }
        ServerPlayer player = RitualGameTests.player(helper, middle);
        player.setNoGravity(true);
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        put(level, middle.west(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        ((RemainderCisternBlockEntity) level.getBlockEntity(middle.west())).add(5);
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.DIAMOND_BLOCK.defaultBlockState()));
        bars.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
        anchor.writeNode(BASE.get(0), new Mark(Spot.CENTER, Sign.OUTSIDE, 0));
        anchor.writeNode(BASE.get(1), new Mark(Spot.CENTER, Sign.WORKING, 0));
        anchor.writeNode(BASE.get(2), new Mark(Spot.CENTER, Sign.AMOUNT, 7));
        anchor.writeNode(top.get(0), new Mark(Spot.CENTER, Sign.WORKING, 0));
        List<BlockPos> places = List.of(middle.east(), middle.east(3), middle.south(3), middle.north(3));
        List<FurnaceBlockEntity> furnaces = places.stream().map(pos -> {
            put(level, pos, Blocks.FURNACE.defaultBlockState());
            return (FurnaceBlockEntity) level.getBlockEntity(pos);
        }).toList();
        furnaces.subList(0, 3).forEach(furnace -> {
            furnace.setItem(0, new ItemStack(Items.RAW_IRON, 16));
            furnace.setItem(1, new ItemStack(Items.COAL, 4));
        });
        helper.runAfterDelay(2, () -> helper.assertTrue(anchor.execute(level, player).success(), "it starts"));
        long[] start = new long[3];
        helper.runAfterDelay(40, () -> {
            for (int i = 0; i < 3; i++) {
                start[i] = ticks(level, furnaces.get(i));
            }
        });
        helper.runAfterDelay(440, () -> {
            long stays = ticks(level, furnaces.get(0)) - start[0];
            long one = ticks(level, furnaces.get(1)) - start[1];
            long two = ticks(level, furnaces.get(2)) - start[2];
            helper.assertTrue(Math.abs(stays - 400L * (1.0D + 2.0D * (1.0D - PACE))) <= 4.0D, "two that travel double the pace of the third: " + stays);
            helper.assertTrue(Math.abs(stays + one + two - 1200L) <= 3L, "no tick comes out of nothing: " + stays + " + " + one + " + " + two);
            helper.assertTrue(ticks(level, furnaces.get(3)) == 0L, "one that rests gives and gets nothing");
            places.forEach(pos -> {
                ((FurnaceBlockEntity) level.getBlockEntity(pos)).clearContent();
                put(level, pos, Blocks.AIR.defaultBlockState());
            });
            anchor.undoSolid();
            nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            clear(level, middle, anchor);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }

    /** How long it has smelted since it was lit. */
    private static long ticks(ServerLevel level, FurnaceBlockEntity furnace) {
        return furnace.getItem(2).getCount() * 200L + furnace.saveWithoutMetadata(level.registryAccess()).getShort("CookTime");
    }

    private static List<Node> bars() {
        List<Node> bars = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            bars.addAll(Node.between(BASE.get(i), BASE.get((i + 1) % 4)));
            bars.addAll(Node.between(BASE.get(i), TOP));
        }
        return bars;
    }

    /** Magic that starts at such a place reaches farther, and what starts elsewhere does not. */
    @GameTest(template = "empty", batch = "shoal_place", timeoutTicks = 200)
    public static void aPlaceThatTravelsIsShorter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT - 30, (origin.getZ() & ~15) + 8);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        player.setNoGravity(true);
        RuneAnchorBlockEntity anchor = pyramid(level, middle, player, Sign.PLACE, 7);
        ((RemainderCisternBlockEntity) level.getBlockEntity(middle.west())).add(5);
        double usual = DimensionConstantsServices.forLevel(level).rangeScale();
        helper.runAfterDelay(2, () -> helper.assertTrue(anchor.execute(level, player).success(), "it starts"));
        helper.runAfterDelay(10, () -> {
            double near = DimensionConstantsServices.forPlace(level, middle.above(3).getCenter()).rangeScale();
            helper.assertTrue(Math.abs(near / usual - 1.0D / PACE) < 0.02D, "twice as far: " + near);
            helper.assertTrue(PlayerCastModifiers.snapshot(player).constants().rangeScale() == near, "also for a talisman");
            helper.assertTrue(DimensionConstantsServices.forPlace(level, middle.above(12).getCenter()).rangeScale() == usual, "not farther away");
            helper.assertTrue(Paces.of(level, player) == 1.0D, "and no clock changes");
            helper.assertTrue(anchor.execute(level, player).success(), "it ends");
            helper.assertTrue(DimensionConstantsServices.forPlace(level, middle.getCenter()).rangeScale() == usual, "at once");
            clear(level, middle, anchor);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }

    private static RuneAnchorBlockEntity pyramid(ServerLevel level, BlockPos middle, ServerPlayer player, Sign who, int dots) {
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        put(level, middle.west(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        nodes().forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.DIAMOND_BLOCK.defaultBlockState()));
        bars().forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
        anchor.writeNode(TOP, new Mark(Spot.CENTER, Sign.OUTSIDE, 0));
        anchor.writeNode(BASE.get(2), new Mark(Spot.CENTER, who, 0));
        anchor.writeNode(BASE.get(0), new Mark(Spot.CENTER, Sign.AMOUNT, dots));
        return anchor;
    }

    private static List<Node> nodes() {
        List<Node> nodes = new ArrayList<>(BASE);
        nodes.add(TOP);
        return nodes;
    }

    private static void clear(ServerLevel level, BlockPos middle, RuneAnchorBlockEntity anchor) {
        anchor.undoSolid();
        nodes().forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
        bars().forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
        put(level, middle.west(), Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(12.0D)).forEach(ItemEntity::discard);
    }
}
