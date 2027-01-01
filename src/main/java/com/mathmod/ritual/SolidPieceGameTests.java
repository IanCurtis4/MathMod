package com.mathmod.ritual;

import com.mathmod.item.ChalkPurse;
import com.mathmod.tables.Prices;
import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.SheetCipher;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.guide.Lessons;
import com.mathmod.item.CipherSheets;
import com.mathmod.item.NodeScribe;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.scene.Above;
import com.mathmod.scene.RitualLink;
import com.mathmod.scene.RitualScene;
import com.mathmod.scene.RitualScenes;
import com.mathmod.solid.Node;
import com.mathmod.solid.Overhead;
import com.mathmod.solid.Solid;
import net.minecraft.network.RegistryFriendlyByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.world.entity.EntityType;
import java.util.stream.Stream;
import java.util.HashSet;
import java.util.Set;
import java.util.Optional;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Chalk in the air: how a plumb line makes one piece of it, and how the blocks come back. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SolidPieceGameTests {
    private static final int HEIGHT = 260;
    private static final int PRESS_TICKS = 7;
    /** The edge of the cube. */
    private static final int SIZE = 6;
    private static final Node PRECIOUS = new Node(3, 10, 3);

    private SolidPieceGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aPlumbLineMakesOnePieceOfAChalkCube(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        List<Node> nodes = new ArrayList<>();
        List<Node> bars = new ArrayList<>();
        cube(nodes, bars);
        nodes.forEach(node -> put(level, SolidPieces.place(middle, node), (node.equals(PRECIOUS) ? Blocks.DIAMOND_BLOCK : ModBlocks.CHALK_NODE.get()).defaultBlockState()));
        bars.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        BlockPos gap = SolidPieces.place(middle, bars.getFirst());
        put(level, gap, Blocks.AIR.defaultBlockState());

        helper.runAfterDelay(1, () -> {
            use(player, middle);
            helper.assertTrue(anchor.solid().isEmpty(), "a row with a gap is no edge");
            put(level, gap, ModBlocks.CHALK_BAR.get().defaultBlockState());
        });
        helper.runAfterDelay(1 + PRESS_TICKS, () -> {
            use(player, middle);
            helper.assertTrue(anchor.solid().isPresent(), "a whole cube becomes a piece");
            Solid solid = anchor.solid().get().reading().solid();
            helper.assertTrue(solid.closed() && solid.faces().size() == 6 && solid.nodes().contains(PRECIOUS), "it reads as six sides, and a block of gems is a node: " + solid.faces().size());
            helper.assertTrue(nodes.stream().allMatch(node -> isPiece(level, middle, node)) && bars.stream().allMatch(node -> isPiece(level, middle, node)), "every block is a part");
            helper.assertTrue(level.getBlockState(gap).getCollisionShape(level, gap).bounds().getSize() < 1.0D, "an edge is thinner than its blocks");
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).solid().equals(anchor.solid()), "it is saved");
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS, () -> {
            player.setShiftKeyDown(true);
            // On the piece itself, which leads to its Anchor.
            use(player, SolidPieces.place(middle, PRECIOUS));
            player.setShiftKeyDown(false);
            helper.assertTrue(anchor.solid().isEmpty() && asItWas(level, middle, nodes, bars), "sneaking gives every block back");
        });
        helper.runAfterDelay(1 + 3 * PRESS_TICKS, () -> {
            use(player, middle);
            helper.assertTrue(anchor.solid().isPresent(), "it can be made again");
            level.destroyBlock(gap, true);
            helper.assertTrue(anchor.solid().isEmpty() && asItWas(level, middle, nodes, bars.subList(1, bars.size())), "without one part the others are blocks again");
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(gap).inflate(2.0D)).stream().anyMatch(item -> item.getItem().is(ModItems.CHALK_BAR.get())), "and that one drops as it was");
            put(level, gap, ModBlocks.CHALK_BAR.get().defaultBlockState());
        });
        helper.runAfterDelay(1 + 4 * PRESS_TICKS, () -> {
            use(player, middle);
            put(level, middle, Blocks.AIR.defaultBlockState());
            helper.assertTrue(asItWas(level, middle, nodes, bars), "without the Anchor nothing holds it");
            nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(12.0D)).forEach(ItemEntity::discard);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }

    /** What goes into one side of a doorway comes out across from there on the other one, and goes on. Three pieces over each other are as high as many tests, so it runs alone. */
    @GameTest(template = "empty", batch = "solid_doorway", timeoutTicks = 300)
    public static void whatGoesInComesOutOfTheOther(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos here = new BlockPos((origin.getX() & ~15) + 8, HEIGHT - 60, (origin.getZ() & ~15) + 8);
        BlockPos there = here.above(18);
        BlockPos third = here.above(36);
        List<BlockPos> sides = List.of(here, there, third);
        Node top = new Node(0, 13, 0);
        List<Node> nodes = List.of(new Node(0, 1, 0), top, new Node(0, 7, -6), new Node(6, 7, 0), new Node(0, 7, 6), new Node(-6, 7, 0));
        Set<Node> bars = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            Node node = nodes.get(2 + i);
            Stream.of(nodes.get(0), top, nodes.get(2 + (i + 1) % 4)).forEach(end -> bars.addAll(Node.between(node, end)));
        }
        for (BlockPos side : sides) {
            put(level, side, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            put(level, side.east(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            nodes.forEach(node -> put(level, SolidPieces.place(side, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(side, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        }
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(here);
        RuneAnchorBlockEntity other = (RuneAnchorBlockEntity) level.getBlockEntity(there);
        RuneAnchorBlockEntity last = (RuneAnchorBlockEntity) level.getBlockEntity(third);
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(here.east());
        ServerPlayer player = RitualGameTests.player(helper, here);
        Pig pig = RitualGameTests.pig(level, here.above(5).north(4));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        Pig late = RitualGameTests.pig(level, here.offset(5, 0, 5));

        for (int i = 0; i < 3; i++) {
            BlockPos side = sides.get(i);
            helper.runAfterDelay(2 + PRESS_TICKS * (i + 1), () -> {
                player.setPos(side.getCenter().add(8.0D, 0.0D, 8.0D));
                use(player, side);
            });
        }
        helper.runAfterDelay(40, () -> {
            sides.forEach(side -> helper.assertTrue(((RuneAnchorBlockEntity) level.getBlockEntity(side)).solid().isPresent(), "each is a piece"));
            helper.assertTrue(!anchor.isDoorway() && anchor.doorwayProblem().isPresent(), "without a symbol on top it has no address");
            sides.forEach(side -> ((RuneAnchorBlockEntity) level.getBlockEntity(side)).writeNode(top, new Mark(Spot.CENTER, Sign.STEP, 2)));
            helper.assertFalse(anchor.execute(level, player).success(), "to open it takes a full Cistern");
            sides.forEach(side -> ((RemainderCisternBlockEntity) level.getBlockEntity(side.east())).add(17));
            helper.assertFalse(anchor.execute(level).success(), "nobody opens it from afar");
            helper.assertTrue(anchor.execute(level, player).messageKey().endsWith("opened_alone"), "one side waits");
            helper.assertTrue(other.execute(level, player).messageKey().endsWith("opened"), "two of them are one doorway");
            helper.assertTrue(last.execute(level, player).messageKey().endsWith("taken") && !last.passage().open(), "and a third one is not let in");
            helper.assertTrue(cistern.amount() == 1 && RitualGameTests.reloaded(level, anchor).passage().open(), "it is paid and saved");
        });
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(pig.distanceToSqr(here.getCenter()) < 100.0D, "whoever stood in it stays");
            pig.setPos(here.getCenter().add(0.0D, 0.0D, -9.0D));
        });
        helper.runAfterDelay(48, () -> pig.setPos(here.getCenter().add(1.0D, 6.0D, -3.0D)));
        helper.runAfterDelay(51, () -> {
            Vec3 out = there.getCenter().add(-1.0D, 6.0D, 3.0D);
            helper.assertTrue(pig.position().distanceTo(out) < 0.1D, "straight across, on the other side: " + pig.position() + ", " + out);
            helper.assertTrue(cistern.amount() == 0, "one Remainder: " + cistern.amount());
        });
        helper.runAfterDelay(56, () -> {
            helper.assertTrue(pig.position().y > there.getY(), "it does not go back before it has left");
            // The way back, whose own Cistern pays.
            pig.setPos(there.getCenter().add(0.0D, 0.0D, 9.0D));
        });
        helper.runAfterDelay(59, () -> pig.setPos(there.getCenter().add(0.0D, 6.0D, 3.0D)));
        helper.runAfterDelay(62, () -> {
            helper.assertTrue(pig.position().distanceTo(here.getCenter().add(0.0D, 6.0D, -3.0D)) < 0.1D, "and back: " + pig.position());
            pig.discard();
            ItemEntity item = RitualGameTests.drop(level, here.above(5).south(2), Items.AMETHYST_SHARD, 3);
            item.setNoGravity(true);
        });
        helper.runAfterDelay(66, () -> {
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(there.above(5)).inflate(5.0D, 3.0D, 5.0D)).stream().anyMatch(item -> item.getItem().getCount() == 3), "items go too");
            level.destroyBlock(SolidPieces.place(there, bars.iterator().next()), false);
            helper.assertTrue(other.solid().isEmpty() && !other.passage().open() && anchor.passage().open(), "without the piece that side is gone");
            late.setNoAi(true);
            late.setNoGravity(true);
            late.setPos(here.getCenter().add(0.0D, 6.0D, 0.0D));
        });
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(late.position().distanceTo(here.getCenter().add(0.0D, 6.0D, 0.0D)) < 0.1D, "and nobody is sent into nothing");
            for (BlockPos side : sides) {
                level.setBlockAndUpdate(side, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(side.east(), Blocks.AIR.defaultBlockState());
                nodes.forEach(node -> put(level, SolidPieces.place(side, node), Blocks.AIR.defaultBlockState()));
                bars.forEach(node -> put(level, SolidPieces.place(side, node), Blocks.AIR.defaultBlockState()));
            }
            level.getEntitiesOfClass(ItemEntity.class, new AABB(here).inflate(20.0D, 60.0D, 20.0D)).forEach(ItemEntity::discard);
            RitualGameTests.finish(level, here, player, late);
            helper.succeed();
        });
    }

    /** The nodes of one side say who goes in there, and when. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theNodesOfADoorwaySayWhoGoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        // Lower than the great figures, whose floors reach into the plots beside them.
        BlockPos here = new BlockPos((origin.getX() & ~15) + 8, HEIGHT - 240, (origin.getZ() & ~15) + 8);
        BlockPos there = here.above(20);
        List<BlockPos> sides = List.of(here, there);
        // One that failed leaves its pieces in the world, and they keep their address.
        String address = Long.toString(System.nanoTime(), 36);
        Node top = new Node(0, 13, 0);
        Node hangs = new Node(6, 7, 0);
        List<Node> nodes = List.of(new Node(0, 1, 0), top, new Node(0, 7, -6), hangs, new Node(0, 7, 6), new Node(-6, 7, 0));
        Set<Node> bars = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            Node node = nodes.get(2 + i);
            Stream.of(nodes.get(0), top, nodes.get(2 + (i + 1) % 4)).forEach(end -> bars.addAll(Node.between(node, end)));
        }
        ServerPlayer player = RitualGameTests.player(helper, here);
        player.setNoGravity(true);
        for (BlockPos side : sides) {
            put(level, side, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            put(level, side.west(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(side.west())).add(64);
            nodes.forEach(node -> put(level, SolidPieces.place(side, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(side, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
            RuneAnchorBlockEntity each = (RuneAnchorBlockEntity) level.getBlockEntity(side);
            SolidPieces.fuse(level, each, SolidPieces.find(level, side).form(), player);
            each.writeNode(top, new Mark(Spot.CENTER, Sign.TOWARD, 0, address));
        }
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(here);
        BlockPos below = here.east(6);
        // Chalk goes with the floor under it.
        BlockPos.betweenClosed(below.offset(-5, -1, -5), below.offset(5, -1, 5)).forEach(pos -> put(level, pos.immutable(), Blocks.STONE.defaultBlockState()));
        put(level, below, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity drawn = (RuneAnchorBlockEntity) level.getBlockEntity(below);
        drawn.setDrawing(Lessons.of("roll").steps().getLast().after());
        anchor.writeNode(hangs, new Mark(Spot.CENTER, Sign.PLUMB, 0));
        Vec3 out = here.getCenter().add(0.0D, 3.0D, -12.0D);
        Vec3 in = here.getCenter().add(0.0D, 6.0D, -3.0D);
        player.setPos(out);
        Pig pig = RitualGameTests.pig(level, here.offset(0, 4, -12));
        pig.setNoGravity(true);

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(drawn.isRoll(), "a Roll hangs below");
            for (BlockPos side : sides) {
                ProgramExecutionResult opened = ((RuneAnchorBlockEntity) level.getBlockEntity(side)).execute(level, player);
                helper.assertTrue(opened.success(), "it opens over a Roll: " + opened);
            }
        });
        helper.runAfterDelay(5, () -> player.setPos(in));
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(player.position().distanceTo(in) < 0.1D, "who has not signed stays: " + player.position());
            player.setPos(out);
            drawn.setRoll(drawn.roll().signed(player.getUUID(), "Dev"));
        });
        helper.runAfterDelay(11, () -> player.setPos(in));
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(player.position().y > there.getY() && player.position().z > there.getZ(), "who has signed goes: " + player.position());
            player.setPos(out);
            drawn.setDrawing(ChalkDrawing.EMPTY);
        });
        helper.runAfterDelay(16, () -> pig.setPos(in));
        helper.runAfterDelay(19, () -> {
            helper.assertTrue(pig.position().distanceTo(in) < 0.1D, "a Roll that is gone lets nobody in, and at once: " + pig.position());
            pig.setPos(out);
            // Now something that counts creatures near it, and there are none.
            drawn.setDrawing(Lessons.of("measure").steps().getLast().after());
        });
        helper.runAfterDelay(50, () -> pig.setPos(in));
        helper.runAfterDelay(53, () -> {
            helper.assertTrue(pig.position().distanceTo(in) < 0.1D && anchor.passage().open(), "it waits while the count is zero: " + pig.position());
            anchor.writeNode(hangs, null);
        });
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(pig.position().y > there.getY(), "without the node all go again: " + pig.position());
            for (BlockPos side : sides) {
                level.setBlockAndUpdate(side, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(side.west(), Blocks.AIR.defaultBlockState());
                nodes.forEach(node -> put(level, SolidPieces.place(side, node), Blocks.AIR.defaultBlockState()));
                bars.forEach(node -> put(level, SolidPieces.place(side, node), Blocks.AIR.defaultBlockState()));
            }
            level.setBlockAndUpdate(below, Blocks.AIR.defaultBlockState());
            BlockPos.betweenClosed(below.offset(-5, -1, -5), below.offset(5, -1, 5)).forEach(pos -> put(level, pos.immutable(), Blocks.AIR.defaultBlockState()));
            level.getEntitiesOfClass(ItemEntity.class, new AABB(here).inflate(20.0D, 60.0D, 20.0D)).forEach(ItemEntity::discard);
            RitualGameTests.finish(level, here, player, pig);
            helper.succeed();
        });
    }

    /** A triangle in the air over a push. Its way goes around, and the push goes on by itself. */
    @GameTest(template = "empty", batch = "solid_triangle", timeoutTicks = 300)
    public static void aTriangleTurnsThePushBelowIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT + 30, (origin.getZ() & ~15) + 8);
        BlockPos.betweenClosed(middle.offset(-6, -1, -6), middle.offset(6, -1, 6)).forEach(pos -> put(level, pos.immutable(), Blocks.STONE.defaultBlockState()));
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -4.5D), false).drawing()
                .figure(new Shape(6, 1), Spot.CENTER, new Spot(0.0D, -4.5D), false, ChalkColor.WHITE).drawing()
                .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.CREATURES, Sign.STEP, Sign.IMPULSE};
        for (int i = 0; i < signs.length; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / 3.0D), signs[i], i == 2 ? 6 : 0)).drawing();
        }
        anchor.setDrawing(drawing);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        Pig pig = RitualGameTests.pig(level, middle.east(2));
        ItemEntity offering = RitualGameTests.drop(level, middle, Items.AMETHYST_SHARD, 64);
        List<Node> nodes = List.of(new Node(-4, 3, -3), new Node(4, 3, -3), new Node(0, 3, 4));
        List<Node> bars = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            bars.addAll(Node.between(nodes.get(i), nodes.get((i + 1) % nodes.size())));
        }
        nodes.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
        bars.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));

        helper.runAfterDelay(1, () -> {
            helper.assertTrue(anchor.circle().found() && anchor.circle().frames().size() == 1, "a push to a side: " + anchor.circle());
            use(player, middle);
            helper.assertTrue(anchor.solid().isPresent() && anchor.overhead().isEmpty(), "a triangle that says nothing yet");
            ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 5);
            player.setItemInHand(InteractionHand.MAIN_HAND, chalk);
            NodeScribe.draw(player, SolidPieces.place(middle, bars.getFirst()), Sign.PART_WAY, 0, "");
            NodeScribe.draw(player, SolidPieces.place(middle, nodes.get(0)), Sign.HEAL, 0, "");
            helper.assertTrue(anchor.solid().get().marks().isEmpty() && ChalkPurse.count(player, ModItems.CHALK.get()) == 5 * ChalkPurse.whole(), "an edge takes none, and a node no other symbol");
            NodeScribe.draw(player, SolidPieces.place(middle, nodes.get(0)), Sign.PART_WAY, 0, "");
            NodeScribe.draw(player, SolidPieces.place(middle, nodes.get(1)), Sign.TIME, 4, "");
            NodeScribe.draw(player, SolidPieces.place(middle, nodes.get(1)), Sign.TIME, 8, "");
            helper.assertTrue(anchor.overhead().filter(over -> over.ticks() == 160).isPresent() && ChalkPurse.count(player, ModItems.CHALK.get()) == 5 * ChalkPurse.whole() - 2 * Prices.BLOCKS_PER_SYMBOL.count(), "around once in 8 seconds, for two symbols: " + ChalkPurse.count(player, ModItems.CHALK.get()));

            // The same way as the proof of the circle at this moment.
            CircleReading now = anchor.now(level).orElseThrow();
            player.setGameMode(GameType.CREATIVE);
            helper.assertTrue(ProgramExecutor.executeCircle(now, level, middle, player).success(), "it is a circle like any other");
            player.setGameMode(GameType.SURVIVAL);
            Vec3 way = MovedPush.way(level, middle, now, now.phrases().getFirst(), pig.position()).orElseThrow();
            helper.assertTrue(pig.getDeltaMovement().normalize().distanceTo(way) < 0.02D, "one way: " + way + ", " + pig.getDeltaMovement());

            helper.assertTrue(anchor.execute(level, player).success() && anchor.moved().lit() && offering.getItem().getCount() < 64, "a touch lights it, and the place pays");
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).moved().lit() && RitualGameTests.reloaded(level, anchor).solid().equals(anchor.solid()), "it is saved");
        });
        int[] paid = new int[1];
        List<Pig> pigs = new ArrayList<>();
        Set<Pig> served = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            int look = 10 + 40 * i;
            helper.runAfterDelay(look, () -> {
                paid[0] = offering.getItem().getCount();
                pig.setDeltaMovement(Vec3.ZERO);
            });
            helper.runAfterDelay(look + 6, () -> {
                CircleReading now = anchor.now(level).orElseThrow();
                Vec3 way = MovedPush.way(level, middle, now, now.phrases().getFirst(), pig.position()).orElseThrow();
                helper.assertTrue(pig.getDeltaMovement().length() > 0.2D && pig.getDeltaMovement().normalize().dot(way) > 0.9D, "it goes where the lighthouse points: " + pig.getDeltaMovement() + ", " + way);
                helper.assertTrue(pig.getDeltaMovement().length() < 1.0D, "pushes do not add up: " + pig.getDeltaMovement());
                helper.assertTrue(offering.getItem().getCount() == paid[0], "one price is for many pushes");
            });
        }
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(anchor.moved().paid() > 20.0D && anchor.moved().paid() < 25.0D, "seven seconds of thirty are used: " + anchor.moved().paid());
            String told = String.join(" ", RuneAnchorBlock.describe(player, anchor).stream().map(Component::toString).toList());
            helper.assertTrue(told.contains("way.whole") && told.contains("push.runs"), "the Anchor tells it: " + told);
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_WHO, 0));
            anchor.writeNode(nodes.get(1), new Mark(Spot.CENTER, Sign.TIME, 1));
            pigs.add(pig);
            pigs.add(RitualGameTests.pig(level, middle.west(2)));
            pigs.add(RitualGameTests.pig(level, middle.south(2)));
            pigs.forEach(one -> one.setDeltaMovement(Vec3.ZERO));
        });
        for (int i = 0; i < 60; i++) {
            helper.runAfterDelay(152 + i, () -> {
                List<Pig> pushed = pigs.stream().filter(one -> one.getDeltaMovement().horizontalDistance() > 0.2D).toList();
                helper.assertTrue(pushed.size() < 2, "one at a time: " + pushed.size());
                served.addAll(pushed);
                pigs.forEach(one -> one.setDeltaMovement(Vec3.ZERO));
            });
        }
        helper.runAfterDelay(214, () -> {
            helper.assertTrue(served.size() == 3, "each one has a turn: " + served.size());
            helper.assertTrue(String.join(" ", RuneAnchorBlock.describe(player, anchor).stream().map(Component::toString).toList()).contains("who.turns"), "the Anchor tells it");
            level.destroyBlock(SolidPieces.place(middle, bars.getFirst()), false);
        });
        helper.runAfterDelay(224, () -> {
            helper.assertTrue(anchor.solid().isEmpty() && !anchor.moved().lit() && !RitualGameTests.shines(level, middle), "without the piece it stops");
            nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            BlockPos.betweenClosed(middle.offset(-6, -1, -6), middle.offset(6, -1, 6)).forEach(pos -> put(level, pos.immutable(), Blocks.AIR.defaultBlockState()));
            level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(12.0D)).forEach(ItemEntity::discard);
            pigs.forEach(Pig::discard);
            RitualGameTests.finish(level, middle, player, pig, offering);
            helper.succeed();
        });
    }

    /** A line in the air: a node takes the number of the drawing under it, or that of a Cipher on a sheet. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aNodeCountsWithAWholeMagic(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT + 15, (origin.getZ() & ~15) + 8);
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        // The circle that counts reaches 5 blocks, so the Anchor in the middle must be farther than that, or it stands on the chalk.
        List<Node> nodes = List.of(new Node(-3, 5, 0), new Node(7, 5, 0));
        List<Node> bars = Node.between(nodes.get(0), nodes.get(1));
        nodes.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
        bars.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        BlockPos heard = SolidPieces.place(middle, nodes.get(1));
        BlockPos below = middle.east(7);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        ChalkFunction counts = new ChalkFunction(List.of(new Phrase(Phrase.Kind.MEASURE, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0), new Phrase.Answer.Symbol(Sign.COUNT, 0),
                new Phrase.Answer.Usual(), new Phrase.Answer.Usual(), new Phrase.Answer.Usual()), Sign.SIGNAL)), List.of(), 6.0D, 0.0D, Optional.empty());
        List<Pig> pigs = new ArrayList<>();
        helper.runAfterDelay(1, () -> {
            use(player, middle);
            NodeScribe.draw(player, SolidPieces.place(middle, nodes.get(0)), Sign.PART_REACH, 0, "");
            helper.assertTrue(anchor.solid().get().marks().isEmpty(), "without chalk nobody writes");
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_REACH, 0));
        });
        helper.runAfterDelay(1 + PRESS_TICKS, () -> {
            use(player, heard);
            helper.assertTrue(anchor.solid().get().marks().size() == 1, "nothing counts below that node");
            BlockPos.betweenClosed(below.offset(-9, -1, -9), below.offset(9, -1, 9)).forEach(pos -> put(level, pos.immutable(), Blocks.STONE.defaultBlockState()));
            put(level, below, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            ((RuneAnchorBlockEntity) level.getBlockEntity(below)).setDrawing(Lessons.of("measure").steps().getLast().after());
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS, () -> {
            use(player, heard);
            helper.assertTrue(anchor.overhead().filter(over -> over.role() == Overhead.Role.VALUE).isPresent(), "the plumb line hangs from the node: " + anchor.solid().get().marks() + anchor.solid().get().overhead() + NodeSense.below(level, middle, heard) + ((RuneAnchorBlockEntity) level.getBlockEntity(below)).circle().phrases());
            pigs.add(RitualGameTests.pig(level, below.south(2)));
            pigs.add(RitualGameTests.pig(level, below.north(2)));
            pigs.forEach(pig -> pig.setNoGravity(true));
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS + 5, () -> {
            helper.assertTrue(anchor.share(level, Sign.PART_REACH) == 0.25D, "two of eight: " + anchor.share(level, Sign.PART_REACH));
            Above above = PieceAbove.of(level, anchor).orElseThrow();
            Above.Told counted = above.at(heard).orElseThrow();
            helper.assertTrue(counted.now().equals("2") && counted.reads().equals(Optional.of(below)) && counted.reach() == 5.0D && counted.warns().isPresent(), "the node tells its number, and that five blocks do not reach seven: " + counted);
            helper.assertTrue(above.at(SolidPieces.place(middle, nodes.get(0))).orElseThrow().now().equals("25%") && above.lines().toString().contains("too_far"), "and the other one its share: " + above);
            helper.assertTrue(RitualLinks.of(player, anchor).stream().filter(link -> link.role() == RitualLink.Role.READ).count() == 1
                    && RitualLinks.of(player, (RuneAnchorBlockEntity) level.getBlockEntity(below)).stream().filter(link -> link.role() == RitualLink.Role.HEEDED).count() == 1, "each of them leads to the other");
            RitualScene scene = RitualScenes.read(player, middle).orElseThrow();
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            RitualScene.STREAM_CODEC.encode(buffer, scene);
            helper.assertTrue(RitualScene.STREAM_CODEC.decode(buffer).above().equals(Optional.of(above)) && !buffer.isReadable(), "the client gets the same: " + scene.above());
            ItemStack sheet = CipherSheets.sheet(new Cipher("counted", "Medida", "Ada", Optional.empty(), List.of(), counts), false).orElseThrow();
            sheet.setCount(2);
            player.setItemInHand(InteractionHand.MAIN_HAND, sheet);
            player.gameMode.useItemOn(player, level, sheet, InteractionHand.MAIN_HAND, new BlockHitResult(heard.getCenter(), Direction.UP, heard, false));
            helper.assertTrue(sheet.getCount() == 1 && anchor.overhead().filter(over -> over.said().sign() == Sign.CIPHER).isPresent(), "a sheet goes on the node: " + sheet);
            pigs.removeFirst().discard();
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS + 10, () -> {
            // Three blocks to the side and five down are within the six of the Cipher.
            helper.assertTrue(anchor.share(level, Sign.PART_REACH) == 0.125D, "it counts around the node: " + anchor.sense().value() + ", " + anchor.share(level, Sign.PART_REACH));
            Above.Told counted = PieceAbove.of(level, anchor).orElseThrow().at(heard).orElseThrow();
            helper.assertTrue(counted.now().equals("1") && counted.reads().equals(Optional.of(heard)) && counted.reach() == 6.0D, "and tells so: " + counted);
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).solid().equals(anchor.solid()), "it is saved");
            anchor.undoSolid();
            nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            put(level, below, Blocks.AIR.defaultBlockState());
            BlockPos.betweenClosed(below.offset(-9, -1, -9), below.offset(9, -1, 9)).forEach(pos -> put(level, pos.immutable(), Blocks.AIR.defaultBlockState()));
            RitualGameTests.finish(level, middle, player, pigs.getFirst());
            helper.succeed();
        });
    }

    /** A hexagon in the air: a blank sheet takes the magic below with other answers, and the floor stays as it is. */
    @GameTest(template = "empty", batch = "solid_hexagon", timeoutTicks = 200)
    public static void aHexagonWritesAMagicAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT + 30, (origin.getZ() & ~15) + 8);
        BlockPos.betweenClosed(middle.offset(-6, -1, -6), middle.offset(6, -1, 6)).forEach(pos -> put(level, pos.immutable(), Blocks.STONE.defaultBlockState()));
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        ChalkFunction lift = new ChalkFunction(List.of(new Phrase(Phrase.Kind.PUSH, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0), new Phrase.Answer.Symbol(Sign.UP, 0),
                new Phrase.Answer.Symbol(Sign.IMPULSE, 6)), null)), List.of(), 5.0D, 0.0D, Optional.empty());
        anchor.setDrawing(lift.drawing());
        List<Node> nodes = List.of(new Node(-6, 5, 0), new Node(-3, 5, -5), new Node(3, 5, -5), new Node(6, 5, 0), new Node(3, 5, 5), new Node(-3, 5, 5));
        List<Node> bars = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            bars.addAll(Node.between(nodes.get(i), nodes.get((i + 1) % 6)));
        }
        nodes.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
        bars.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        ServerPlayer player = RitualGameTests.player(helper, middle);
        helper.runAfterDelay(1, () -> {
            use(player, middle);
            helper.assertTrue(anchor.solid().isPresent(), "a hexagon stands");
            anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_WAY, 0));
            sheets(player, middle, 2);
            helper.assertTrue(player.getMainHandItem().getCount() == 2, "half a pair writes nothing");
            anchor.writeNode(nodes.get(3), new Mark(Spot.CENTER, Sign.AWAY, 0));
            anchor.writeNode(nodes.get(1), new Mark(Spot.CENTER, Sign.AMOUNT, 2));
            anchor.writeNode(nodes.get(4), new Mark(Spot.CENTER, Sign.PART_STRENGTH, 0));
        });
        helper.runAfterDelay(1 + PRESS_TICKS, () -> {
            sheets(player, middle, 2);
            Cipher written = player.getInventory().items.stream().flatMap(stack -> CipherSheets.on(stack).stream()).findFirst().flatMap(SheetCipher::cipher).orElse(null);
            helper.assertTrue(written != null && player.getMainHandItem().getCount() == 1, "a sheet has it: " + player.getMainHandItem());
            Phrase phrase = written.function().phrases().getFirst();
            helper.assertTrue(phrase.where() == Sign.AWAY && phrase.dots(Phrase.Question.HOW_MUCH, 0) == 2 && phrase.who() == Sign.CREATURES && written.function().until() == 5.0D, "with both answers: " + written);
            helper.assertTrue(ChalkFunction.of(anchor.drawing()).filter(lift::equals).isPresent(), "the floor stays as it was");
            anchor.undoSolid();
            nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            BlockPos.betweenClosed(middle.offset(-6, -1, -6), middle.offset(6, -1, 6)).forEach(pos -> put(level, pos.immutable(), Blocks.AIR.defaultBlockState()));
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }

    /** Eight alike magics on a cube push harder than one alone, and another one among them makes them weaker. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void alikeNodesSingTogether(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT - 80, (origin.getZ() & ~15) + 8);
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        List<Node> nodes = new ArrayList<>();
        List<Node> bars = new ArrayList<>();
        cube(nodes, bars);
        nodes.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
        bars.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        List<Pig> pigs = new ArrayList<>();
        double[] alone = new double[1];

        helper.runAfterDelay(1, () -> {
            use(player, middle);
            helper.assertTrue(anchor.solid().isPresent(), "the cube is one piece");
            write(player, SolidPieces.place(middle, nodes.getFirst()), lifting(Sign.UP));
            helper.assertTrue(anchor.singing().filter(sings -> sings.voices().size() == 1).isPresent(), "a magic that acts goes on a node: " + anchor.solid().get().marks().keySet());
            nodes.forEach(node -> {
                Pig pig = EntityType.PIG.create(level);
                pig.setNoGravity(true);
                pig.setNoAi(true);
                pig.moveTo(SolidPieces.place(middle, node).getBottomCenter().add(0.0D, 1.1D, 0.0D));
                level.addFreshEntity(pig);
                pigs.add(pig);
            });
        });
        helper.runAfterDelay(3, () -> {
            ProgramExecutionResult poor = anchor.execute(level, player);
            helper.assertTrue(!poor.success() && poor.messageKey().endsWith("missing_payment"), "somebody has to pay: " + poor.messageKey());
            anchor.offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 64));
            ProgramExecutionResult one = anchor.execute(level, player);
            alone[0] = pigs.getFirst().getDeltaMovement().y;
            helper.assertTrue(one.success() && alone[0] > 0.0D && pigs.getLast().getDeltaMovement().y == 0.0D, "it acts from its own node: " + one.messageKey() + " " + alone[0]);
            int paid = 64 - anchor.offerings().getStackInSlot(0).getCount();
            pigs.forEach(pig -> pig.setDeltaMovement(Vec3.ZERO));
            nodes.stream().skip(1).forEach(node -> write(player, SolidPieces.place(middle, node), lifting(Sign.UP)));
            anchor.offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 64));
            ProgramExecutionResult all = anchor.execute(level, player);
            helper.assertTrue(all.success() && pigs.stream().allMatch(pig -> Math.abs(pig.getDeltaMovement().y / alone[0] - 2.5D) < 0.05D),
                    "all of them are two and a half times stronger: " + all.messageKey() + " " + pigs.getLast().getDeltaMovement().y / alone[0]);
            helper.assertTrue(64 - anchor.offerings().getStackInSlot(0).getCount() <= 8 * paid, "and what they add to each other is free");
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).singing().equals(anchor.singing()), "it is saved");
            pigs.forEach(pig -> pig.setDeltaMovement(Vec3.ZERO));
            write(player, SolidPieces.place(middle, nodes.getFirst()), lifting(Sign.AWAY));
            anchor.offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 64));
            helper.assertTrue(anchor.execute(level, player).success(), "different ones still act");
            double split = pigs.getLast().getDeltaMovement().y / alone[0];
            helper.assertTrue(split >= 1.0D && split < 2.4D, "but the choir is split: " + split);
            pigs.forEach(Pig::discard);
            anchor.undoSolid();
            nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }

    /** A frame that loses a bar goes on, and one that is cut through is blocks again. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aRingGoesOnWithoutAPart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT - 100, (origin.getZ() & ~15) + 8);
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            int half = i < 8 ? 9 : 4;
            nodes.add(new Node(i % 4 == 0 || i % 4 == 3 ? -half : half, i / 4 == 1 || i / 4 == 2 ? 10 : 4, i % 4 < 2 ? -half : half));
        }
        Set<Node> bars = new HashSet<>();
        for (int i = 0; i < 16; i++) {
            bars.addAll(Node.between(nodes.get(i), nodes.get(i / 4 * 4 + (i + 1) % 4)));
            bars.addAll(Node.between(nodes.get(i), nodes.get((i + 4) % 16)));
        }
        nodes.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
        bars.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        BlockPos gap = SolidPieces.place(middle, Node.between(nodes.get(0), nodes.get(4)).getFirst());

        helper.runAfterDelay(1, () -> {
            use(player, middle);
            helper.assertTrue(anchor.solid().filter(form -> form.reading().solid().holes() == 1).isPresent(), "a frame is a ring");
            nodes.subList(0, 8).forEach(node -> write(player, SolidPieces.place(middle, node), lifting(Sign.UP)));
            helper.assertTrue(anchor.singing().filter(sings -> sings.voices().values().stream().allMatch(voice -> voice.choir() == 8)).isPresent(), "eight sing");
            level.destroyBlock(gap, false);
            helper.assertTrue(anchor.solid().filter(form -> form.lost().size() == 1).isPresent() && isPiece(level, middle, nodes.get(0)), "it goes on without a bar");
            helper.assertTrue(anchor.singing().filter(sings -> sings.voices().values().stream().filter(voice -> !voice.mute()).count() == 2).isPresent(), "but weaker: " + anchor.singing());
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).solid().equals(anchor.solid()), "it is saved so");
            Pig pig = EntityType.PIG.create(level);
            pig.setNoGravity(true);
            pig.setNoAi(true);
            pig.moveTo(SolidPieces.place(middle, nodes.get(6)).getBottomCenter().add(0.0D, 1.1D, 0.0D));
            level.addFreshEntity(pig);
            anchor.offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 64));
            ProgramExecutionResult result = anchor.execute(level, player);
            helper.assertTrue(result.success() && pig.getDeltaMovement().y > 0.0D, "the far corner still acts: " + result.messageKey());
            pig.discard();
        });
        helper.runAfterDelay(1 + PRESS_TICKS, () -> {
            use(player, middle);
            helper.assertTrue(anchor.solid().orElseThrow().lost().size() == 1, "nothing stands there yet");
            put(level, gap, ModBlocks.CHALK_BAR.get().defaultBlockState());
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS, () -> {
            use(player, middle);
            helper.assertTrue(anchor.solid().orElseThrow().lost().isEmpty() && level.getBlockState(gap).is(ModBlocks.SOLID_PIECE.get()), "chalk and the plumb line mend it");
            helper.assertTrue(anchor.singing().filter(sings -> sings.voices().values().stream().allMatch(voice -> voice.choir() == 8)).isPresent(), "and all eight sing again");
            // Three cuts take all four sides of the beam.
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(anchor.solid().isPresent(), "not cut through yet: " + i);
                level.destroyBlock(SolidPieces.place(middle, Node.between(nodes.get(4 * i), nodes.get(4 * i + 1)).getFirst()), false);
            }
            helper.assertTrue(anchor.solid().isEmpty() && level.getBlockState(gap).is(ModBlocks.CHALK_BAR.get()), "cut through, there is no hole, and every block is back");
            nodes.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            bars.forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }

    private static Cipher lifting(Sign way) {
        return new Cipher("lifting", "Erguer", "Ada", Optional.empty(), List.of(), new ChalkFunction(List.of(new Phrase(Phrase.Kind.PUSH, Spot.CENTER,
                List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0), new Phrase.Answer.Symbol(way, 0), new Phrase.Answer.Symbol(Sign.IMPULSE, 6)), null)), List.of(), 3.0D, 0.0D, Optional.empty()));
    }

    private static void write(ServerPlayer player, BlockPos node, Cipher cipher) {
        ItemStack sheet = CipherSheets.sheet(cipher, false).orElseThrow();
        player.setItemInHand(InteractionHand.MAIN_HAND, sheet);
        player.gameMode.useItemOn(player, player.serverLevel(), sheet, InteractionHand.MAIN_HAND, new BlockHitResult(node.getCenter(), Direction.UP, node, false));
    }

    private static void sheets(ServerPlayer player, BlockPos pos, int count) {
        ItemStack blank = new ItemStack(ModItems.RITUAL_SHEET.get(), count);
        player.setItemInHand(InteractionHand.MAIN_HAND, blank);
        player.gameMode.useItemOn(player, player.serverLevel(), blank, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    private static void cube(List<Node> nodes, List<Node> bars) {
        for (int bits = 0; bits < 8; bits++) {
            Node node = corner(bits);
            nodes.add(node);
            for (int bit = 1; bit < 8; bit *= 2) {
                if ((bits & bit) == 0) {
                    bars.addAll(Node.between(node, corner(bits | bit)));
                }
            }
        }
    }

    private static Node corner(int bits) {
        return new Node((bits & 1) * SIZE - 3, 4 + (bits >> 1 & 1) * SIZE, (bits >> 2 & 1) * SIZE - 3);
    }

    private static boolean isPiece(ServerLevel level, BlockPos middle, Node node) {
        return level.getBlockState(SolidPieces.place(middle, node)).is(ModBlocks.SOLID_PIECE.get());
    }

    private static boolean asItWas(ServerLevel level, BlockPos middle, List<Node> nodes, List<Node> bars) {
        return nodes.stream().allMatch(node -> level.getBlockState(SolidPieces.place(middle, node)).is(node.equals(PRECIOUS) ? Blocks.DIAMOND_BLOCK : ModBlocks.CHALK_NODE.get()))
                && bars.stream().allMatch(node -> level.getBlockState(SolidPieces.place(middle, node)).is(ModBlocks.CHALK_BAR.get()));
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        ItemStack plumb = new ItemStack(ModItems.PLUMB.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, plumb);
        player.gameMode.useItemOn(player, player.serverLevel(), plumb, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter().add(0.0D, 0.0D, 0.5D), Direction.SOUTH, pos, false));
    }
}
