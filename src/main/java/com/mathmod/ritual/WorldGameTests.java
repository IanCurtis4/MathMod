package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.registry.ModBlocks;
import com.mathmod.solid.Node;
import com.mathmod.world.OwnWorlds;
import com.mathmod.dimension.DimensionConstantsServices;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** A cube of chalk over an Anchor, and the world in it. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldGameTests {
    private static final int HEIGHT = 230;

    private WorldGameTests() {
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static Node at(int i, boolean up) {
        return new Node(i == 0 || i == 3 ? -3 : 3, up ? 8 : 2, i < 2 ? -3 : 3);
    }

    private static List<Node> nodes() {
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            nodes.add(at(i, false));
            nodes.add(at(i, true));
        }
        return nodes;
    }

    private static List<Node> bars() {
        List<Node> bars = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            bars.addAll(Node.between(at(i, false), at(i, true)));
            bars.addAll(Node.between(at(i, false), at((i + 1) % 4, false)));
            bars.addAll(Node.between(at(i, true), at((i + 1) % 4, true)));
        }
        return bars;
    }

    private static Mark mark(Sign sign, int dots, String name) {
        return new Mark(Spot.CENTER, sign, dots, name);
    }

    @GameTest(template = "empty", batch = "own_world", timeoutTicks = 600)
    public static void aCubeKeepsAWorldThatIsStillThereLater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        player.setNoGravity(true);
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        put(level, middle.west(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(middle.west());
        nodes().forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.DIAMOND_BLOCK.defaultBlockState()));
        bars().forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        SolidPieces.fuse(level, anchor, SolidPieces.find(level, middle).form(), player);
        anchor.writeNode(at(0, false), mark(Sign.WAVE, 3, ""));
        anchor.writeNode(at(1, false), mark(Sign.PLACE, 0, ""));
        anchor.writeNode(at(0, true), mark(Sign.OUTSIDE, 0, ""));
        anchor.writeNode(at(1, true), mark(Sign.BLOCK, 0, "minecraft:dirt"));
        anchor.writeNode(at(2, true), mark(Sign.TURN_2, 0, ""));
        anchor.writeNode(at(3, true), mark(Sign.AMOUNT, 8, ""));
        // The worlds of earlier runs are still in this save, and so they have to be open.
        helper.assertTrue(OwnWorlds.areAllOpen(level.getServer()), "every world that was made is there after a new start");
        for (int dots = 1; dots <= 64 && OwnWorlds.known(level, anchor, anchor.world().orElseThrow().said()); dots++) {
            anchor.writeNode(at(0, false), mark(Sign.WAVE, dots % 8 + 1, ""));
            anchor.writeNode(at(2, false), mark(Sign.WAVE, dots / 8 + 1, ""));
        }
        Vec3 from = player.position();
        BlockPos[] built = new BlockPos[1];
        ServerLevel[] world = new ServerLevel[1];

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(!anchor.execute(level, player).success(), "a new world has its price");
            cistern.add(32);
            helper.assertTrue(anchor.execute(level, player).success() && cistern.amount() == 0, "it is paid and entered");
            world[0] = player.serverLevel();
            helper.assertTrue(OwnWorlds.isOne(world[0]) && world[0].dimensionType().hasFixedTime(), "another world, where it is always noon");
            helper.assertTrue(DimensionConstantsServices.forLevel(world[0]).rangeScale() == 2.0D, "magic reaches twice as far");
            helper.assertTrue(world[0].getBlockState(player.blockPosition().below()).is(Blocks.DIRT), "it is made of dirt");
            helper.assertTrue(world[0].getWorldBorder().getSize() == 1024.0D, "it ends at a wall");
            built[0] = player.blockPosition().south(2);
            world[0].setBlockAndUpdate(built[0], Blocks.GOLD_BLOCK.defaultBlockState());
        });
        helper.runAfterDelay(20, () -> {
            BlockPos home = built[0].north(3);
            helper.assertTrue(BlockPos.betweenClosedStream(home.offset(-2, -8, -2), home.offset(2, 2, 2)).anyMatch(pos -> world[0].getBlockEntity(pos) instanceof RuneAnchorBlockEntity back && back.leadsHome()
                    && RitualGameTests.reloaded(world[0], back).leadsHome() && back.execute(world[0], player).success()), "its Anchor leads home");
            helper.assertTrue(player.serverLevel() == level && player.position().distanceTo(from) < 1.0D, "to where the player stood");
            helper.assertTrue(OwnWorlds.savedAgain(level.getServer()), "the list of worlds is saved as it is");
            helper.assertTrue(anchor.execute(level, player).success() && player.serverLevel() == world[0], "the second time costs nothing");
            helper.assertTrue(world[0].getBlockState(built[0]).is(Blocks.GOLD_BLOCK), "what was built is there");
            helper.assertTrue(OwnWorlds.leave(player).success(), "and out again");
            anchor.undoSolid();
            nodes().forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            bars().forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR.defaultBlockState()));
            put(level, middle.west(), Blocks.AIR.defaultBlockState());
            level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(12.0D)).forEach(ItemEntity::discard);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        });
    }
}
