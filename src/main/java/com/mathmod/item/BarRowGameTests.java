package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.Spot;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.solid.Node;
import com.mathmod.solid.Solid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;

/** The guide that a ruler shows in the air, from node to node. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BarRowGameTests {
    /** Two tests may stand over the same place, so each has its own height. Others clear these heights too, so each runs alone. */
    private static final int HIGH = 284;
    private static final int HIGHER = 303;
    /** Longer than the pause that tells two presses of the button apart. */
    private static final int PRESS_TICKS = 7;
    private static final Node NORTH = new Node(0, 7, -6);
    private static final Node EAST = new Node(6, 7, 0);
    private static final Node SOUTH = new Node(0, 7, 6);
    private static final Node WEST = new Node(-6, 7, 0);
    private static final Node TOP = new Node(0, 13, 0);
    private static final Node LOW = new Node(0, 1, 0);

    private BarRowGameTests() {
    }

    /** Nobody counts here: every bar goes where a golden box is, and the plumb line finds eight sides. */
    @GameTest(template = "empty", batch = "bar_row_1", timeoutTicks = 300)
    public static void theRulerRaisesAnOctahedron(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper, HIGH);
        level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        ServerPlayer player = player(helper, middle);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RULER.get()));
        // Every edge once, each from where the last one ended.
        List<Node> way = List.of(NORTH, EAST, SOUTH, WEST, NORTH, TOP, EAST, LOW, SOUTH, TOP, WEST, LOW, NORTH);
        way.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(middle, node), (node.equals(TOP) ? Blocks.DIAMOND_BLOCK : ModBlocks.CHALK_NODE.get()).defaultBlockState()));
        for (int i = 0; i < way.size(); i++) {
            int press = i;
            helper.runAfterDelay(1 + (long) i * PRESS_TICKS, () -> {
                use(player, SolidPieces.place(middle, way.get(press)), Direction.WEST);
                RowGuide guide = BarRow.guide(player.getMainHandItem()).orElseThrow();
                helper.assertTrue(guide.waits() == (press == 0), "the first use waits, and every other one shows a row");
                if (press > 0) {
                    BarRow row = BarRow.between(level, guide.from(), guide.to().orElseThrow());
                    helper.assertTrue(row.bars() == 5 && row.edge() && row.blocked().isEmpty() && row.missing().size() == 5, "a new row lacks all of its bars: " + row);
                    row.missing().forEach(pos -> level.setBlockAndUpdate(pos, ModBlocks.CHALK_BAR.get().defaultBlockState()));
                    helper.assertTrue(BarRow.between(level, guide.from(), guide.to().get()).missing().isEmpty(), "and then none");
                }
            });
        }
        helper.runAfterDelay(1 + (long) way.size() * PRESS_TICKS, () -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PLUMB.get()));
            use(player, middle, Direction.SOUTH);
            RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            helper.assertTrue(anchor.solid().isPresent(), "the plumb line takes what the ruler showed");
            Solid solid = anchor.solid().get().reading().solid();
            helper.assertTrue(solid.closed() && solid.nodes().size() == 6 && solid.edges().size() == 12 && solid.faces().size() == 8, "an octahedron: " + solid.faces().size());
            helper.assertTrue(BarRow.between(level, SolidPieces.place(middle, NORTH), SolidPieces.place(middle, EAST)).missing().isEmpty(), "a piece has all of its bars");
            finish(helper, middle, player);
        });
    }

    /** The guide says what is in the way and what a row is good for, and it puts no block. The ruler on the floor is as before. */
    @GameTest(template = "empty", batch = "bar_row_2", timeoutTicks = 300)
    public static void theRulerSaysWhatARowLacks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper, HIGHER);
        ServerPlayer player = player(helper, middle);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RULER.get()));
        BlockPos.betweenClosed(middle.offset(-5, -1, -5), middle.offset(5, -1, 5)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        BlockPos gems = middle.offset(0, -1, -3);
        level.setBlockAndUpdate(gems, Blocks.DIAMOND_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        BlockPos from = middle.offset(-5, 6, 0);
        BlockPos to = middle.offset(5, 9, 0);
        BlockPos near = middle.offset(5, 6, 0);
        List.of(from, to, near).forEach(pos -> level.setBlockAndUpdate(pos, ModBlocks.CHALK_NODE.get().defaultBlockState()));

        helper.runAfterDelay(1, () -> {
            use(player, gems, Direction.UP);
            helper.assertTrue(BarRow.guide(player.getMainHandItem()).isEmpty(), "gems in the floor of a drawing are floor");
            LaidInstrument laid = player.getMainHandItem().get(ModDataComponents.LAID_INSTRUMENT.get());
            helper.assertTrue(laid != null && laid.first().same(new Spot(0.0D, -3.0D)), "and the ruler lies on the drawing");
        });
        helper.runAfterDelay(1 + PRESS_TICKS, () -> {
            use(player, from, Direction.EAST);
            helper.assertTrue(!player.getMainHandItem().has(ModDataComponents.LAID_INSTRUMENT.get()) && BarRow.guide(player.getMainHandItem()).orElseThrow().waits(), "a node in the air takes the ruler");
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS, () -> {
            use(player, to, Direction.WEST);
            BarRow row = row(level, player);
            helper.assertTrue(row.bars() == 9 && row.missing().size() == 9 && row.missing().stream().allMatch(level::isEmptyBlock), "nine bars, and the guide put none");
            level.setBlockAndUpdate(row.missing().getFirst(), ModBlocks.CHALK_BAR.get().defaultBlockState());
            level.setBlockAndUpdate(row.missing().get(1), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(row.missing().get(2), Blocks.WATER.defaultBlockState());
            BarRow now = row(level, player);
            helper.assertTrue(now.missing().size() == 7 && now.blocked().equals(List.of(row.missing().get(1))) && !now.mineral(), "a stone is in the way, and water is not: " + now);
            level.setBlockAndUpdate(row.missing().get(1), ModBlocks.MINERAL_BAR.get().defaultBlockState());
            level.setBlockAndUpdate(row.missing().get(2), Blocks.AIR.defaultBlockState());
            helper.assertTrue(row(level, player).mineral() && row(level, player).missing().size() == 7, "a mineral bar fills the row of a path");
        });
        helper.runAfterDelay(1 + 3 * PRESS_TICKS, () -> {
            use(player, near, Direction.WEST);
            helper.assertTrue(row(level, player).bars() == 2 && !row(level, player).edge(), "the next row starts at the last node, and is too short for an edge");
        });
        helper.runAfterDelay(1 + 4 * PRESS_TICKS, () -> {
            use(player, near, Direction.WEST);
            helper.assertTrue(BarRow.guide(player.getMainHandItem()).isEmpty(), "the same node again lifts it");
        });
        helper.runAfterDelay(1 + 5 * PRESS_TICKS, () -> use(player, from, Direction.EAST));
        helper.runAfterDelay(1 + 6 * PRESS_TICKS, () -> {
            use(player, gems, Direction.UP);
            helper.assertTrue(!BarRow.guide(player.getMainHandItem()).orElseThrow().waits() && !player.getMainHandItem().has(ModDataComponents.LAID_INSTRUMENT.get()), "a row that began in the air can end in the floor");
        });
        helper.runAfterDelay(1 + 7 * PRESS_TICKS, () -> {
            player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
            helper.assertTrue(BarRow.guide(player.getMainHandItem()).isEmpty(), "in the air it is lifted");
        });
        helper.runAfterDelay(1 + 8 * PRESS_TICKS, () -> use(player, from, Direction.EAST));
        helper.runAfterDelay(1 + 9 * PRESS_TICKS, () -> {
            use(player, middle.offset(2, -1, 0), Direction.UP);
            helper.assertTrue(BarRow.guide(player.getMainHandItem()).isEmpty() && player.getMainHandItem().has(ModDataComponents.LAID_INSTRUMENT.get()), "back on the floor, it forgets the node");
            finish(helper, middle, player);
        });
    }

    private static BarRow row(ServerLevel level, ServerPlayer player) {
        RowGuide guide = BarRow.guide(player.getMainHandItem()).orElseThrow();
        return BarRow.between(level, guide.from(), guide.to().orElseThrow());
    }

    private static void use(ServerPlayer player, BlockPos pos, Direction face) {
        Vec3 point = pos.getCenter().add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5D));
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, face, pos, false));
    }

    private static BlockPos middle(GameTestHelper helper, int height) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return new BlockPos((origin.getX() & ~15) + 8, height, (origin.getZ() & ~15) + 8);
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos middle) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(middle.getX() + 0.5D, middle.getY() + 1.0D, middle.getZ() + 0.5D);
        return player;
    }

    private static void finish(GameTestHelper helper, BlockPos middle, ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        if (level.getBlockEntity(middle) instanceof RuneAnchorBlockEntity anchor) {
            anchor.undoSolid();
        }
        BlockPos.betweenClosed(middle.offset(-7, -1, -7), middle.offset(7, 14, 7)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        player.discard();
        helper.succeed();
    }
}
