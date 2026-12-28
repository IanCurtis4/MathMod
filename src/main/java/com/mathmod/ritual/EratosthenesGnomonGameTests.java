package com.mathmod.ritual;

import com.google.gson.JsonObject;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.fold.Folding;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.util.NamespacedId;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Gnomons of Eratosthenes around a real Anchor: when the shadow is measured, how far the trip goes and what it costs. The
 * tests say where the sun stands, because the time belongs to the whole world. They stand above all others, under the sky.
 */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EratosthenesGnomonGameTests {
    private static final String KEY = Ritual.GNOMON.key();
    private static final String CIRCLE = "block.mathmod.rune_anchor.circle.";
    private static final String PAGE = "rituals/eratosthenes_gnomon";
    private static final int HEIGHT = 311;
    private static final float EAST = -90.0F;
    private static final float SOUTH = 0.0F;
    private static final double MORNING = 0.125D;
    private static final double NOON = 0.25D;
    private static final double AFTERNOON = 0.375D;
    /** Where the Gnomon of the manual stands. */
    private static final BlockPos NEEDLE = new BlockPos(0, 2, -4);

    private EratosthenesGnomonGameTests() {
    }

    @GameTest(template = "empty")
    public static void twoShadowsOpenTheWay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(manual("pt_br").equals(manual("en_us")), "the manual must show the same structure in both languages");
        RuneAnchorBlockEntity anchor = gnomon(helper, line(1, Sign.TURN_1, Sign.TURN_3));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = RitualGameTests.player(helper, center);
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        ItemEntity pearls = null;
        int price = CirclePayment.amethyst(CirclePayment.price(anchor.circle()).times(4));
        try {
            EratosthenesGnomon gnomon = anchor.gnomon();
            helper.assertTrue(CirclePayment.amethyst(anchor.price(level)) == price, "the Anchor tells the price of the trip, not of the line");
            helper.assertTrue(anchor.execute(level, player).messageKey().equals(KEY + "waits"), "no shadow is measured yet");
            helper.assertTrue(!gnomon.beat(level, center, anchor, 0.05D) && !gnomon.beat(level, center, anchor, 0.1D)
                    && gnomon.beat(level, center, anchor, MORNING + 0.01D), "the first hour is marked as the sun goes by");
            helper.assertTrue(!gnomon.beat(level, center, anchor, 0.2D) && !gnomon.beat(level, center, anchor, NOON) && !gnomon.shines(),
                    "this circle does not ask for noon");
            RuneAnchorBlockEntity loaded = RitualGameTests.reloaded(level, anchor);
            helper.assertTrue(loaded.gnomon().beat(level, center, loaded, AFTERNOON) && loaded.gnomon().shines(), "what was measured is kept on the disk");
            helper.assertTrue(gnomon.beat(level, center, anchor, AFTERNOON), "the second hour");
            anchor.beat(level);
            helper.assertTrue(RitualGameTests.shines(level, center), "both hours make the Anchor shine");

            NamespacedId turn = NamespacedId.of(MathMod.MOD_ID, "quarter_turn");
            helper.assertTrue(!KnowledgeService.get(player).knows(KnowledgeKind.THEOREM, turn), "nobody told the player about turns");
            ProgramExecutionResult poor = anchor.execute(level, player);
            helper.assertTrue(poor.messageKey().equals(CIRCLE + "missing_material") && shards.getItem().getCount() == 64, "the pearl is missing: " + poor);
            helper.assertTrue(KnowledgeService.get(player).knows(KnowledgeKind.THEOREM, turn), "whoever measures an angle knows what a turn is");

            pearls = RitualGameTests.drop(level, center, Items.ENDER_PEARL, 2);
            BlockPos goal = center.offset(64, 0, 0);
            load(level, goal);
            stand(player, center, EAST);
            ProgramExecutionResult trip = anchor.execute(level, player);
            helper.assertTrue(trip.messageKey().equals(CIRCLE + "departed_amethyst") && trip.messageArguments().equals(List.of(price))
                    && shards.getItem().getCount() == 64 - price && pearls.getItem().getCount() == 1, "the line four times, and one pearl: " + trip);
            helper.assertTrue(near(player, goal) && level.noCollision(player) && !level.getBlockState(player.blockPosition().below()).isAir(),
                    "two blocks of the line are 64 to the east: " + player.position());
        } finally {
            finish(level, center, player, shards, pearls);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFarPlaceTakesAWhileToAppear(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = gnomon(helper, line(8, Sign.TURN_1, Sign.TURN_2));
        BlockPos center = anchor.getBlockPos();
        BlockPos goal = center.offset(0, 0, 1024);
        ServerPlayer player = RitualGameTests.player(helper, center);
        player.setGameMode(GameType.CREATIVE);
        try {
            measure(level, anchor, MORNING, NOON);
            helper.assertTrue(anchor.execute(level).messageKey().equals(CIRCLE + "needs_player"), "\"I\" is a player");
            stand(player, center, SOUTH);
            ProgramExecutionResult leaves = anchor.execute(level, player);
            helper.assertTrue(leaves.success() && leaves.messageKey().equals(KEY + "leaves") && !near(player, goal), "nobody was ever there: " + leaves);
            player.moveTo(center.getX() + 5.5D, center.getY(), center.getZ() + 0.5D);
            load(level, goal);
            anchor.beat(level);
            anchor.beat(level);
            helper.assertTrue(!near(player, goal), "whoever walks away stays: " + player.position());

            stand(player, center, SOUTH);
            ProgramExecutionResult trip = anchor.execute(level, player);
            helper.assertTrue(trip.messageKey().equals(KEY + "traveled") && trip.messageArguments().equals(List.of(1024L)) && near(player, goal),
                    "now it is there: " + trip + player.position());
        } finally {
            finish(level, center, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aGnomonTurnedOffKeepsItsHours(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = gnomon(helper, line(1, Sign.TURN_1, Sign.TURN_3));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = RitualGameTests.player(helper, center);
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        ItemEntity pearls = RitualGameTests.drop(level, center, Items.ENDER_PEARL, 2);
        try {
            measure(level, anchor, MORNING, AFTERNOON);
            helper.assertTrue(anchor.gnomon().shines(), "both hours are measured");
            BlockPos goal = center.offset(64, 0, 0);
            load(level, goal);
            stand(player, center, EAST);
            RitualGameTests.off(RitualSwitch.GNOMON, () -> {
                RitualGameTests.refused(helper, anchor, player, RitualSwitch.GNOMON);
                anchor.beat(level);
                helper.assertTrue(!RitualGameTests.shines(level, center) && !near(player, goal) && shards.getItem().getCount() == 64 && pearls.getItem().getCount() == 2, "nobody travels or pays, and it is dark");
            });
            anchor.beat(level);
            helper.assertTrue(RitualGameTests.shines(level, center) && anchor.execute(level, player).success() && near(player, goal), "it still knows both hours");
        } finally {
            finish(level, center, player, shards, pearls);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theTravelerStandsOnGroundOrWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = gnomon(helper, line(2, Sign.TURN_1, Sign.TURN_3));
        BlockPos center = anchor.getBlockPos();
        BlockPos goal = center.offset(0, 0, 128);
        ServerPlayer player = RitualGameTests.player(helper, center);
        player.setGameMode(GameType.CREATIVE);
        load(level, goal);
        List<BlockPos> tops = BlockPos.betweenClosedStream(goal.offset(-8, 0, -8), goal.offset(8, 0, 8))
                .map(pos -> level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos)).toList();
        try {
            measure(level, anchor, MORNING, AFTERNOON);
            stand(player, center, SOUTH);
            Vec3 before = player.position();
            tops.forEach(top -> set(level, top, Blocks.LAVA));
            ProgramExecutionResult lava = anchor.execute(level, player);
            helper.assertTrue(lava.messageKey().equals(KEY + "no_room") && player.position().equals(before), "there is only lava: " + lava);
            tops.forEach(top -> set(level, top, Blocks.WATER));
            ProgramExecutionResult water = anchor.execute(level, player);
            helper.assertTrue(water.messageKey().equals(KEY + "traveled") && near(player, goal), "one can swim: " + water + player.position());
        } finally {
            tops.forEach(top -> set(level, top, Blocks.AIR));
            finish(level, center, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theNeedleNeedsTheSunAndBothSides(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = gnomon(helper, line(0, Sign.TURN_1, Sign.TURN_2));
        BlockPos center = anchor.getBlockPos();
        BlockPos roof = center.offset(NEEDLE).above(2);
        BlockPos east = center.offset(4, 2, 0);
        try {
            level.setBlockAndUpdate(roof, Blocks.GLASS.defaultBlockState());
            helper.assertTrue(RitualGameTests.said(level, anchor).equals(List.of("needs", "covered")), "a roof keeps the sun away: " + RitualGameTests.said(level, anchor));
            helper.assertTrue(!anchor.gnomon().beat(level, center, anchor, MORNING) && anchor.execute(level).messageKey().equals(KEY + "incomplete"), "and nothing is measured");
            level.setBlockAndUpdate(roof, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(east, Blocks.AIR.defaultBlockState());
            helper.assertTrue(RitualGameTests.said(level, anchor).equals(List.of("needs", "symmetry.mirror", "missing")),
                    "the east must be as the west: " + RitualGameTests.said(level, anchor));
            level.setBlockAndUpdate(east, Blocks.AMETHYST_BLOCK.defaultBlockState());
            helper.assertTrue(anchor.altar(level).orElseThrow().complete(), "now it is whole again");
            // The Anchor only looks at the structure every few beats.
            anchor.gnomon().forget();
            measure(level, anchor, MORNING, NOON);

            anchor.setDrawing(line(0, Sign.TURN_2, Sign.TURN_3));
            helper.assertTrue(!anchor.gnomon().shines() && anchor.gnomon().beat(level, center, anchor, AFTERNOON) && anchor.gnomon().shines(),
                    "another circle still knows the shadow of noon");
            level.setBlockAndUpdate(center.offset(NEEDLE), Blocks.AIR.defaultBlockState());
            helper.assertTrue(anchor.altar(level).isEmpty(), "without a Gnomon it is the usual line");
        } finally {
            finish(level, center, null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whereTheSunStandsStillNothingIsMeasured(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, 230, (origin.getZ() & ~15) + 8);
        RuneAnchorBlockEntity anchor = RitualGameTests.built(end, center, manual("en_us"), line(0, Sign.TURN_1, Sign.TURN_2));
        try {
            helper.assertTrue(anchor.altar(end).isEmpty(), "the Gnomon of the manual stands too far away for the End");
            RitualGameTests.clearAround(end, center);
            end.setBlockAndUpdate(center.offset(0, 0, -2), ModBlocks.GNOMON.get().defaultBlockState());
            for (int side : new int[]{-1, 1}) {
                BlockPos.betweenClosed(center.offset(side, 0, 1), center.offset(side, 3, 1))
                        .forEach(pos -> end.setBlockAndUpdate(pos, Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            }
            helper.assertTrue(anchor.altar(end).orElseThrow().complete(), "a smaller one stands: " + RitualGameTests.said(end, anchor));
            helper.assertTrue(!anchor.gnomon().beat(end, center, anchor, MORNING) && anchor.execute(end).messageKey().equals(KEY + "no_sun"), "but there is no sun that moves");
        } finally {
            finish(end, center, null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFoldedShadowTakesTheTripFromAnywhere(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = gnomon(helper, line(1, Sign.TURN_1, Sign.TURN_3));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = FoldedMagicGameTests.holding(helper, center, 1);
        player.setGameMode(GameType.CREATIVE);
        ItemStack blank = player.getMainHandItem();
        try {
            helper.assertTrue(Folding.fold(player, blank, anchor).messageKey().equals("fold.mathmod.unmeasured"), "no shadow is measured yet");
            measure(level, anchor, MORNING, AFTERNOON);
            helper.assertTrue(Folding.fold(player, blank, anchor).success(), "both hours are known");
            ItemStack folded = FoldedMagicGameTests.sheet(player);
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, folded);
            BlockPos from = center.offset(0, 0, 40);
            BlockPos goal = from.offset(64, 0, 0);
            load(level, goal);

            stand(player, from, EAST);
            helper.assertTrue(Folding.cast(player, folded).messageKey().equals(KEY + "leaves") && FoldedTrips.waits(player) && folded.getCount() == 1, "nothing is spent before they arrive");
            player.moveTo(from.getX() + 12.0D, from.getY(), from.getZ());
            FoldedTrips.beat(player);
            helper.assertTrue(!FoldedTrips.waits(player) && folded.getCount() == 1, "whoever walks away stays, with the sheet");

            stand(player, from, EAST);
            Folding.cast(player, folded);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            FoldedTrips.beat(player);
            helper.assertTrue(!FoldedTrips.waits(player) && !near(player, goal), "nobody travels on a sheet that they gave away");

            player.setItemInHand(InteractionHand.MAIN_HAND, folded);
            Folding.cast(player, folded);
            FoldedTrips.beat(player);
            helper.assertTrue(near(player, goal) && folded.isEmpty() && level.noCollision(player), "64 blocks to the east of where they stood: " + player.position());
        } finally {
            finish(level, center, player);
        }
        helper.succeed();
    }

    // ---- the structure of the manual

    private static RuneAnchorBlockEntity gnomon(GameTestHelper helper, ChalkDrawing drawing) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return RitualGameTests.built(helper.getLevel(), new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8), manual("en_us"), drawing);
    }

    private static JsonObject manual(String locale) {
        return StructureGameTests.sample(PAGE, locale, 0);
    }

    /** From "I" to the gaze, with two hours around it. */
    private static ChalkDrawing line(int dots, Sign from, Sign to) {
        Spot north = new Spot(0.0D, -2.0D);
        Spot south = new Spot(0.0D, 2.0D);
        return ChalkDrawing.EMPTY.line(north, south, false).drawing()
                .circle(south, new Spot(1.0D, 2.0D), false).drawing().circle(south, new Spot(2.0D, 2.0D), false).drawing()
                .mark(new Mark(north, Sign.SELF, 0)).drawing().mark(new Mark(south, Sign.GAZE, dots)).drawing()
                .mark(new Mark(new Spot(1.0D, 2.0D), from, 0)).drawing().mark(new Mark(new Spot(2.0D, 2.0D), to, 0)).drawing();
    }

    private static void measure(ServerLevel level, RuneAnchorBlockEntity anchor, double... hours) {
        for (double hour : hours) {
            if (!anchor.gnomon().beat(level, anchor.getBlockPos(), anchor, hour)) {
                throw new IllegalStateException("the shadow must be measured at " + hour);
            }
        }
    }

    // ---- world

    private static void load(ServerLevel level, BlockPos goal) {
        for (int x = goal.getX() - 16 >> 4; x <= goal.getX() + 16 >> 4; x++) {
            for (int z = goal.getZ() - 16 >> 4; z <= goal.getZ() + 16 >> 4; z++) {
                level.getChunk(x, z);
            }
        }
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void stand(ServerPlayer player, BlockPos anchor, float yaw) {
        player.moveTo(anchor.getX() + 1.5D, anchor.getY(), anchor.getZ() - 1.5D, yaw, 0.0F);
    }

    /** At any height, because that is what the ground is like. */
    private static boolean near(ServerPlayer player, BlockPos goal) {
        return Math.abs(player.getBlockX() - goal.getX()) <= 8 && Math.abs(player.getBlockZ() - goal.getZ()) <= 8;
    }

    /** Also takes the floor away, which would keep the sun from what is below. */
    private static void finish(ServerLevel level, BlockPos center, ServerPlayer player, ItemEntity... items) {
        for (ItemEntity item : items) {
            if (item != null) {
                item.discard();
            }
        }
        RitualGameTests.finish(level, center);
        BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5)).forEach(pos -> level.removeBlock(pos, false));
        if (player != null) {
            player.moveTo(center.getX() + 0.5D, 330.0D, center.getZ() + 0.5D);
        }
    }
}
