package com.mathmod.ritual;

import com.google.gson.JsonObject;
import com.mathmod.MathMod;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.ChalkTrigger;
import com.mathmod.library.Gives;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.RitualLink;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Three stations around real Anchors: what closes the triangle, where a trip ends and what it costs. Every test takes its
 * corners away in the same tick, because the net does not look at heights and would join them to those of another test.
 */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TriangulationGameTests {
    private static final String KEY = Ritual.TRIANGULATION.key();
    private static final String PAYMENT = "block.mathmod.rune_anchor.circle.";
    private static final String PAGE = "rituals/triangulation";
    private static final float EAST = -90.0F;
    private static final float WEST = 90.0F;
    /** From the first corner to the second one, and to the third one, which closes almost equal sides with them. */
    private static final BlockPos SECOND = new BlockPos(18, 0, 0);
    private static final BlockPos THIRD = new BlockPos(9, 0, 16);

    private TriangulationGameTests() {
    }

    @GameTest(template = "empty")
    public static void threeCornersCarryTowardTheGaze(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(manual("pt_br").equals(manual("en_us")), "the manual must show the same station in both languages");
        Net net = new Net(helper, -52);
        BlockPos center = net.first.getBlockPos();
        ServerPlayer player = net.player;
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        ItemEntity pearls = RitualGameTests.drop(level, center, Items.ENDER_PEARL, 2);
        int price = CirclePayment.amethyst(CirclePayment.price(net.first.circle()));
        try {
            RitualGameTests.hold(level, center, Items.AIR);
            ProgramExecutionResult refused = net.first.execute(level, player);
            helper.assertTrue(refused.messageKey().equals(KEY + "incomplete") && RitualGameTests.said(level, net.first).equals(List.of("needs", "witnesses")),
                    "only the witnesses are missing: " + refused + RitualGameTests.said(level, net.first));
            RitualGameTests.hold(level, center, Items.QUARTZ);
            helper.assertTrue(net.first.execute(level).messageKey().equals(PAYMENT + "needs_player"), "\"I\" is a player");
            helper.assertTrue(shards.getItem().getCount() == 64 && pearls.getItem().getCount() == 2, "nothing was spent so far");

            ProgramExecutionResult marked = net.first.execute(level, player);
            helper.assertTrue(marked.messageKey().equals(PAYMENT + "marked_amethyst") && shards.getItem().getCount() == 64 - price && pearls.getItem().getCount() == 1,
                    "marking costs what the line costs: " + marked);
            ProgramExecutionResult alone = net.first.execute(level, player);
            helper.assertTrue(alone.messageKey().equals(KEY + "alone") && alone.messageArguments().equals(List.of(2)) && !RitualGameTests.shines(level, center),
                    "one corner is no triangle: " + alone);

            helper.assertTrue(RitualLinks.of(player, net.first).stream().map(RitualLink::asks).toList().equals(List.of(Gives.WAY)), "its empty corner asks for a place");

            net.mark(net.second);
            helper.assertTrue(net.first.execute(level, player).messageArguments().equals(List.of(1)), "and neither are two");
            net.mark(net.third);
            for (RuneAnchorBlockEntity anchor : net.anchors()) {
                anchor.beat(level);
                helper.assertTrue(RitualGameTests.shines(level, anchor.getBlockPos()), "every Anchor of the triangle shines");
            }

            helper.assertTrue(RitualLinks.of(player, net.first).stream().map(link -> link.to().orElseThrow()).toList()
                    .equals(List.of(net.second.getBlockPos(), net.third.getBlockPos())), "it leads to the other two: " + RitualLinks.of(player, net.first));

            stand(player, center, new Vec3(-1.25D, 0.0D, 2.75D), WEST);
            helper.assertTrue(net.first.execute(level, player).messageKey().equals(KEY + "look") && shards.getItem().getCount() == 64 - price,
                    "no corner lies to the west");
            stand(player, center, new Vec3(-1.25D, 0.0D, 2.75D), EAST);
            ProgramExecutionResult trip = net.first.execute(level, player);
            helper.assertTrue(trip.messageKey().equals(PAYMENT + "traveled_amethyst") && shards.getItem().getCount() == 64 - 2 * price && pearls.getItem().getCount() == 1,
                    "a trip costs the points, and no pearl: " + trip);
            helper.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(net.second.getBlockPos()).add(-1.25D, 0.0D, 2.75D)) < 0.001D
                            && player.getYRot() == EAST, "the same place around the other Anchor: " + player.position());

            stand(player, net.second.getBlockPos(), new Vec3(-1.25D, 0.0D, 2.75D), 40.0F);
            helper.assertTrue(!net.second.execute(level, player).success(), "the payment lies near the Anchor that is left, not near this one");
            player.setGameMode(GameType.CREATIVE);
            helper.assertTrue(net.second.execute(level, player).success() && player.blockPosition().closerThan(net.third.getBlockPos(), 4.0D), "from there the third corner lies to the southwest: " + player.position());
        } finally {
            net.finish(shards, pearls);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whatKeepsATriangleOpen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Net net = new Net(helper, -40);
        BlockPos center = net.first.getBlockPos();
        RuneAnchorBlockEntity row = station(level, center.offset(48, 0, 0));
        net.player.setGameMode(GameType.CREATIVE);
        try {
            net.mark(net.first);
            net.mark(net.second);
            net.mark(row);
            ProgramExecutionResult thin = net.first.execute(level, net.player);
            helper.assertTrue(thin.messageKey().equals(KEY + "too_thin") && thin.messageArguments().equals(List.of(0, Survey.LEAST_ANGLE)),
                    "three corners in a row are no triangle: " + thin);
            RitualGameTests.finish(level, row.getBlockPos());
            net.mark(net.third);
            stand(net.player, center, Vec3.ZERO, EAST);
            ProgramExecutionResult trip = net.first.execute(level, net.player);
            helper.assertTrue(trip.messageKey().equals(KEY + "traveled") && trip.messageArguments().equals(List.of(18)),
                    "a player in creative mode pays nothing: " + trip);

            net.second.setDrawing(line(1));
            helper.assertTrue(!net.first.corner().shines(level, center), "another line is another corner, which has to be marked again");
            net.mark(net.second);
            ProgramExecutionResult far = net.first.execute(level, net.player);
            helper.assertTrue(far.messageKey().equals(KEY + "too_far") && far.messageArguments().equals(List.of(18)),
                    "one dot is sixteen blocks, and the shorter line counts: " + far);
            net.second.setDrawing(line(2));
            net.mark(net.second);
            helper.assertTrue(net.first.corner().shines(level, center), "two dots are enough");

            RitualGameTests.hold(level, center, Items.LAPIS_LAZULI);
            RitualGameTests.beats(level, net.first, 5);
            helper.assertTrue(net.first.corner().marked(level, center) && !net.first.corner().shines(level, center)
                    && !net.second.corner().shines(level, net.second.getBlockPos()), "another witness moves the corner to another net");
        } finally {
            net.finish();
            RitualGameTests.finish(level, row.getBlockPos());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whatFallsLeavesTheNet(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Net net = new Net(helper, -28);
        BlockPos center = net.first.getBlockPos();
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        ItemEntity pearl = RitualGameTests.drop(level, center, Items.ENDER_PEARL, 1);
        try {
            helper.assertTrue(net.first.execute(level, net.player).success() && !pearl.isAlive(), "the first corner is paid for");
            int left = shards.getItem().getCount();
            net.mark(net.second);
            net.mark(net.third);

            level.setBlockAndUpdate(net.second.getBlockPos().offset(3, 4, 0), Blocks.AIR.defaultBlockState());
            stand(net.player, center, new Vec3(0.0D, 0.0D, 2.0D), EAST);
            Vec3 before = net.player.position();
            ProgramExecutionResult broken = net.first.execute(level, net.player);
            helper.assertTrue(broken.messageKey().equals(KEY + "broken_there") && net.player.position().equals(before) && shards.getItem().getCount() == left,
                    "a broken corner takes nobody and costs nothing: " + broken);
            helper.assertTrue(!net.second.corner().marked(level, net.second.getBlockPos()) && net.first.execute(level, net.player).messageKey().equals(KEY + "alone"),
                    "and it is out of the net");

            level.setBlockAndUpdate(center.offset(3, 4, 0), Blocks.AIR.defaultBlockState());
            RitualGameTests.beats(level, net.first, 5);
            helper.assertTrue(!net.first.corner().marked(level, center) && RitualGameTests.said(level, net.first).equals(List.of("needs", "symmetry.half_turn", "missing")),
                    "an Anchor sees by itself that its station broke: " + RitualGameTests.said(level, net.first));
            level.setBlockAndUpdate(center.offset(3, 4, 0), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            RuneAnchorBlockEntity loaded = RitualGameTests.reloaded(level, net.first);
            helper.assertTrue(loaded.execute(level, net.player).messageKey().equals(KEY + "marked_again") && shards.getItem().getCount() == left,
                    "what was paid for stays paid, also after the world is loaded again");

            helper.assertTrue(net.first.ritualPaid(), "so the Anchor does not ask for the pearl any more");
            net.first.setDrawing(line(6));
            helper.assertTrue(!net.first.ritualPaid() && !net.first.corner().marked(level, center)
                    && net.first.execute(level, net.player).messageKey().equals(PAYMENT + "missing_material"), "another line has to be paid anew");
            net.third.setProgram(AnchorProgramPreset.ANCHOR_PULSE);
            helper.assertTrue(!net.third.corner().marked(level, net.third.getBlockPos()), "a theorem takes the place of the line");

            net.mark(net.first);
            level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
            helper.assertTrue(TriangulationNet.of(level).at(center).isEmpty(), "an Anchor that is gone is no corner");
        } finally {
            net.finish(shards, pearl);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTripEndsOnFreeGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Net net = new Net(helper, -16);
        BlockPos goal = net.second.getBlockPos();
        ServerPlayer player = net.player;
        net.anchors().forEach(net::mark);
        player.setGameMode(GameType.CREATIVE);
        try {
            level.setBlockAndUpdate(goal.offset(0, 0, 2), Blocks.LAVA.defaultBlockState());
            level.setBlockAndUpdate(goal.offset(0, 0, -2), Blocks.LAVA.defaultBlockState());
            stand(player, net.first.getBlockPos(), new Vec3(0.0D, 0.0D, 2.0D), EAST);
            ProgramExecutionResult trip = net.first.execute(level, player);
            helper.assertTrue(trip.success() && level.noCollision(player) && player.blockPosition().closerThan(goal, 5.0D) && !player.isInLava()
                            && level.getFluidState(player.blockPosition()).isEmpty() && !level.getBlockState(player.blockPosition().below()).isAir(),
                    "lava at the same place moves the traveler a little: " + trip + player.position());

            for (BlockPos pos : BlockPos.betweenClosed(goal.offset(-5, 0, -5), goal.offset(5, 3, 5))) {
                if (level.getBlockState(pos).isAir() || level.getBlockState(pos).is(Blocks.LAVA)) {
                    level.setBlock(pos, Blocks.GLASS.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
            stand(player, net.first.getBlockPos(), new Vec3(0.0D, 0.0D, 2.0D), EAST);
            Vec3 before = player.position();
            ProgramExecutionResult full = net.first.execute(level, player);
            helper.assertTrue(full.messageKey().equals(KEY + "no_room") && player.position().equals(before) && net.second.corner().marked(level, goal),
                    "a corner without room takes nobody, and stays in the net: " + full);
        } finally {
            net.finish();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTriggerDoesNotSendTheTravelerBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Net net = new Net(helper, -4);
        net.anchors().forEach(net::mark);
        net.player.setGameMode(GameType.CREATIVE);
        BlockPos from = net.first.getBlockPos().offset(1, 0, 0);
        BlockPos to = net.second.getBlockPos().offset(1, 0, 0);
        try {
            for (BlockPos trigger : List.of(from, to)) {
                level.setBlockAndUpdate(trigger, ModBlocks.CHALK_GLYPH.get().defaultBlockState().setValue(ChalkGlyphBlock.TRIGGER, true));
            }
            stand(net.player, from, Vec3.ZERO, EAST);
            helper.assertTrue(ChalkTrigger.touch(level, from, net.player), "the first step waits for an answer");
            ChalkTrigger.answer(level, from);
            helper.assertTrue(net.first.refusal().isEmpty() && net.player.blockPosition().equals(to), "the step travels: " + net.player.position());
            helper.assertTrue(!ChalkTrigger.touch(level, to, net.player), "who arrives on a trigger did not step on it");

            stand(net.player, from, Vec3.ZERO, EAST);
            net.first.execute(level, net.player);
            helper.assertTrue(net.player.blockPosition().equals(to) && !ChalkTrigger.touch(level, to, net.player), "nor does who came by hand");
        } finally {
            net.finish();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTriangleTurnedOffStaysMarked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Net net = new Net(helper, 100);
        BlockPos center = net.first.getBlockPos();
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        try {
            RitualGameTests.off(RitualSwitch.TRIANGULATION, () -> RitualGameTests.refused(helper, net.first, net.surveyor, RitualSwitch.TRIANGULATION));
            net.anchors().forEach(net::mark);
            net.anchors().forEach(anchor -> anchor.beat(level));
            helper.assertTrue(RitualGameTests.shines(level, center), "it is open");
            stand(net.player, center, Vec3.ZERO, EAST);
            Vec3 before = net.player.position();
            RitualGameTests.off(RitualSwitch.TRIANGULATION, () -> {
                RitualGameTests.refused(helper, net.first, net.player, RitualSwitch.TRIANGULATION);
                net.anchors().forEach(anchor -> anchor.beat(level));
                helper.assertTrue(net.player.position().equals(before) && shards.getItem().getCount() == 64 && !RitualGameTests.shines(level, center), "nobody travels or pays, and it is dark");
            });
            net.anchors().forEach(anchor -> anchor.beat(level));
            helper.assertTrue(RitualGameTests.shines(level, center), "its corners are still marked");
        } finally {
            net.finish(shards);
        }
        helper.succeed();
    }

    // ---- stations

    /** Three stations with quartz on their pedestals, around Anchors that are not marked, and two players far from other tests. */
    private static final class Net {
        private final ServerLevel level;
        private final RuneAnchorBlockEntity first;
        private final RuneAnchorBlockEntity second;
        private final RuneAnchorBlockEntity third;
        private final ServerPlayer player;
        private final ServerPlayer surveyor;

        private Net(GameTestHelper helper, int y) {
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            BlockPos center = new BlockPos((origin.getX() & ~15) + 8, y, (origin.getZ() & ~15) + 8);
            first = station(level, center);
            second = station(level, center.offset(SECOND));
            third = station(level, center.offset(THIRD));
            player = RitualGameTests.player(helper, center);
            surveyor = RitualGameTests.player(helper, center);
            surveyor.setGameMode(GameType.CREATIVE);
        }

        private List<RuneAnchorBlockEntity> anchors() {
            return List.of(first, second, third);
        }

        /** Marks a corner without a payment, which only a player in creative mode can. */
        private void mark(RuneAnchorBlockEntity anchor) {
            ProgramExecutionResult result = anchor.execute(level, surveyor);
            if (!result.messageKey().equals(KEY + "marked")) {
                throw new IllegalStateException("a station must be ready to be marked: " + result);
            }
        }

        private void finish(ItemEntity... items) {
            for (ItemEntity item : items) {
                item.discard();
            }
            anchors().forEach(anchor -> RitualGameTests.finish(level, anchor.getBlockPos(), player, surveyor));
        }
    }

    /** The station of the manual, with quartz on its pedestals. */
    private static RuneAnchorBlockEntity station(ServerLevel level, BlockPos center) {
        RuneAnchorBlockEntity anchor = RitualGameTests.built(level, center, manual("en_us"), line(0));
        RitualGameTests.hold(level, center, Items.QUARTZ);
        return anchor;
    }

    /** From "I" to the gaze, under the arch. */
    private static ChalkDrawing line(int dots) {
        Spot north = new Spot(0.0D, -3.0D);
        Spot south = new Spot(0.0D, 3.0D);
        return ChalkDrawing.EMPTY.line(north, south, false).drawing()
                .mark(new Mark(north, Sign.SELF, 0)).drawing().mark(new Mark(south, Sign.GAZE, dots)).drawing();
    }

    private static JsonObject manual(String locale) {
        return StructureGameTests.sample(PAGE, locale, 0);
    }

    private static void stand(ServerPlayer player, BlockPos anchor, Vec3 beside, float yaw) {
        Vec3 place = Vec3.atBottomCenterOf(anchor).add(beside);
        player.moveTo(place.x, place.y, place.z, yaw, 0.0F);
    }
}
