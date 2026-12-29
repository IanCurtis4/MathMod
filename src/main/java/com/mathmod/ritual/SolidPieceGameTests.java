package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.registry.ModBlocks;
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
