package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.PlaceSigilBlockEntity;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.place.PlaceValue;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.seal.FarSide;
import com.mathmod.seal.StructureWork;
import com.mathmod.solid.Node;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** A whole small house goes somewhere, turns, is swapped around and leaves the world, with all that is in it. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StructureGameTests {
    private static final int HEIGHT = 30;
    /** After the first touch, so long that the second one counts. */
    private static final int READ = GreatDrill.READ + 2;
    private static final Node WEST = new Node(-4, 2, 0);
    private static final Node EAST = new Node(4, 2, 0);
    private static final Node NORTH = new Node(0, 10, -4);
    private static final Node SOUTH = new Node(0, 10, 4);

    private StructureGameTests() {
    }

    /** What stands for one test. The box has five blocks a side, and its floor is one block over the sigils. */
    private static final class Rig {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final BlockPos middle;
        private final RuneAnchorBlockEntity anchor;
        private final ServerPlayer player;
        private final BlockPos low;
        private final BlockPos goal;
        private final RemainderCisternBlockEntity cistern;

        private Rig(GameTestHelper helper, int height, Block node) {
            this.helper = helper;
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            middle = new BlockPos((origin.getX() & ~15) + 8, height, (origin.getZ() & ~15) + 8);
            low = middle.offset(8, 0, -2);
            goal = middle.offset(-11, 0, 0);
            put(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            put(middle.offset(0, 0, 3), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            cistern = (RemainderCisternBlockEntity) level.getBlockEntity(middle.offset(0, 0, 3));
            cistern.add(40);
            player = RitualGameTests.player(helper, middle);
            player.setGameMode(GameType.SURVIVAL);
            List<Node> nodes = List.of(WEST, EAST, NORTH, SOUTH);
            for (int i = 0; i < 4; i++) {
                put(SolidPieces.place(middle, nodes.get(i)), node.defaultBlockState());
                for (int j = i + 1; j < 4; j++) {
                    Node.between(nodes.get(i), nodes.get(j)).forEach(bar -> put(SolidPieces.place(middle, bar), ModBlocks.CHALK_BAR.get().defaultBlockState()));
                }
            }
            sigil("a", middle.offset(3, -1, 4), low);
            sigil("b", middle.offset(3, -1, 6), low.offset(4, 4, 4));
            sigil("casa", middle.offset(-3, -1, 4), goal);
            house();
        }

        private void put(BlockPos pos, BlockState state) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }

        private void sigil(String name, BlockPos at, BlockPos point) {
            put(at.below(), Blocks.STONE.defaultBlockState());
            put(at, ModBlocks.PLACE_SIGIL.get().defaultBlockState());
            ((PlaceSigilBlockEntity) level.getBlockEntity(at)).write(new PlaceValue(name, new PlaceValue.Point(point, level.dimension())));
        }

        private void house() {
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    put(low.offset(x, 0, z), Blocks.OAK_PLANKS.defaultBlockState());
                }
            }
            put(low.offset(4, 1, 2), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
            BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
            put(low.offset(2, 1, 0), door);
            put(low.offset(2, 2, 0), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH);
            put(low.offset(1, 1, 3), chest.setValue(ChestBlock.TYPE, ChestType.RIGHT));
            put(low.offset(2, 1, 3), chest.setValue(ChestBlock.TYPE, ChestType.LEFT));
            ((Container) level.getBlockEntity(low.offset(1, 1, 3))).setItem(5, new ItemStack(Items.DIAMOND, 7));
            put(low.offset(0, 1, 1), Blocks.OAK_SIGN.defaultBlockState());
            put(low.offset(3, 4, 3), Blocks.GOLD_BLOCK.defaultBlockState());
            put(low.offset(3, 3, 3), Blocks.GLOWSTONE.defaultBlockState());
        }

        private void stand() {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PLUMB.get()));
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(middle.getCenter().add(0.0D, 0.0D, 0.5D), Direction.SOUTH, middle, false));
            helper.assertTrue(anchor.solid().isPresent(), "the tetrahedron stands");
            write(WEST, Sign.TOWARD, "a");
            write(EAST, Sign.TOWARD, "b");
        }

        private void write(Node node, Sign sign, String name) {
            anchor.writeNode(node, sign == null ? null : new Mark(Spot.CENTER, sign, 0, name));
        }

        private ProgramExecutionResult touch() {
            return anchor.execute(level, player);
        }

        private void does(String key) {
            ProgramExecutionResult result = touch();
            helper.assertTrue(result.messageKey().equals(Carriage.KEY + key), "it should say " + key + " and not " + result);
        }

        private boolean is(BlockPos pos, Block block) {
            return level.getBlockState(pos).is(block);
        }

        private int planks() {
            return (int) BlockPos.betweenClosedStream(middle.offset(-20, -1, -16), middle.offset(20, 8, 16)).filter(pos -> is(pos, Blocks.OAK_PLANKS)).count();
        }

        private int dropped() {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(24.0D)).size();
        }

        private void end() {
            FarSide.of(level).at(StructureWork.box(low, low.offset(4, 4, 4)).orElseThrow()).ifPresent(away -> helper.fail("nothing may stay outside"));
            anchor.undoSolid();
            BlockPos.betweenClosed(middle.offset(-20, -3, -16), middle.offset(20, 12, 16)).forEach(pos -> {
                if (!level.getBlockState(pos).isAir()) {
                    if (level.getBlockEntity(pos) instanceof Container container) {
                        container.clearContent();
                    }
                    put(pos.immutable(), Blocks.AIR.defaultBlockState());
                }
            });
            level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(24.0D)).forEach(ItemEntity::discard);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        }
    }

    @GameTest(template = "empty", batch = "structure_goes", timeoutTicks = 400)
    public static void aHouseGoesAndTurnsWithAllThatIsInIt(GameTestHelper helper) {
        Rig rig = new Rig(helper, HEIGHT, ModBlocks.CHALK_NODE.get());
        helper.runAfterDelay(1, () -> {
            rig.stand();
            helper.assertTrue(!rig.touch().success(), "with only the corners it does nothing");
            rig.write(NORTH, Sign.TOWARD, "casa");
            rig.write(SOUTH, Sign.TURN_2, "");
            // Something is in the way.
            rig.put(rig.goal.above(4), Blocks.STONE.defaultBlockState());
            rig.put(rig.goal.offset(1, 4, -1), Blocks.STONE.defaultBlockState());
            rig.put(rig.goal.offset(-1, 4, 1), Blocks.STONE.defaultBlockState());
            rig.does("no");
            helper.assertTrue(rig.is(rig.low, Blocks.OAK_PLANKS) && rig.cistern.amount() == 40, "a refusal changes nothing");
            rig.put(rig.goal.offset(-1, 4, 1), Blocks.AIR.defaultBlockState());
            rig.does("look");
            helper.assertTrue(rig.is(rig.low, Blocks.OAK_PLANKS) && rig.cistern.amount() == 40, "a rehearsal is free");
        });
        helper.runAfterDelay(1 + READ, () -> {
            rig.does("done");
            BlockPos goal = rig.goal;
            helper.assertTrue(rig.planks() == 25 && rig.is(goal, Blocks.OAK_PLANKS) && !rig.is(rig.low, Blocks.OAK_PLANKS), "every block went, and none twice: " + rig.planks());
            // From the middle: two to the east becomes two to the south.
            BlockState stairs = rig.level.getBlockState(goal.offset(0, 1, 2));
            helper.assertTrue(stairs.is(Blocks.OAK_STAIRS) && stairs.getValue(StairBlock.FACING) == Direction.SOUTH, "the stairs turned: " + stairs);
            helper.assertTrue(rig.is(goal.offset(2, 1, 0), Blocks.OAK_DOOR) && rig.is(goal.offset(2, 2, 0), Blocks.OAK_DOOR), "the door is whole");
            helper.assertTrue(rig.level.getBlockEntity(goal.offset(-1, 1, -1)) instanceof Container chest && chest.getItem(5).getCount() == 7, "the chest has what was in it");
            helper.assertTrue(rig.is(goal.offset(-1, 1, 0), Blocks.CHEST), "and its other half");
            helper.assertTrue(rig.level.getBlockEntity(rig.low.offset(1, 1, 3)) == null && rig.dropped() == 0, "nothing stayed or fell: " + rig.dropped());
            helper.assertTrue(rig.cistern.amount() == 38, "33 blocks cost two: " + rig.cistern.amount());
            rig.end();
        });
    }

    @GameTest(template = "empty", batch = "structure_outside", timeoutTicks = 400)
    public static void aHouseLeavesTheWorldAndComesBackTheOtherWayRound(GameTestHelper helper) {
        Rig rig = new Rig(helper, HEIGHT + 30, Blocks.DIAMOND_BLOCK);
        helper.runAfterDelay(1, () -> {
            rig.stand();
            rig.write(NORTH, Sign.OUTSIDE, "");
            rig.write(SOUTH, Sign.TURN_2, "");
            rig.does("look");
        });
        helper.runAfterDelay(1 + READ, () -> {
            rig.does("left");
            helper.assertTrue(rig.planks() == 0 && rig.dropped() == 0, "nothing is left of it");
            BoundingBox box = StructureWork.box(rig.low, rig.low.offset(4, 4, 4)).orElseThrow();
            FarSide.Away away = FarSide.of(rig.level).at(box).orElseThrow();
            helper.assertTrue(away.quarters() == 1 && away.parts().size() == 33, "all of it is outside: " + away.parts().size());
            helper.assertTrue(FarSide.reloaded(rig.level).at(box).filter(away::equals).isPresent(), "and saved");
            rig.does("look");
        });
        helper.runAfterDelay(1 + 2 * READ, () -> {
            rig.does("back");
            BlockState stairs = rig.level.getBlockState(rig.low.offset(0, 1, 2));
            helper.assertTrue(rig.planks() == 25 && stairs.is(Blocks.OAK_STAIRS) && stairs.getValue(StairBlock.FACING) == Direction.WEST, "two quarters swap east and west: " + stairs);
            helper.assertTrue(rig.level.getBlockEntity(rig.low.offset(3, 1, 3)) instanceof Container chest && chest.getItem(5).getCount() == 7, "with the chest");
            helper.assertTrue(rig.level.getBlockState(rig.low.offset(3, 1, 3)).getValue(BlockStateProperties.CHEST_TYPE) == ChestType.LEFT, "whose halves still fit");
            // Straight through, without a stop outside.
            rig.write(SOUTH, Sign.TURN_4, "");
            rig.does("look");
        });
        helper.runAfterDelay(1 + 3 * READ, () -> {
            rig.does("done");
            helper.assertTrue(rig.is(rig.low.offset(4, 1, 2), Blocks.OAK_STAIRS) && rig.planks() == 25, "half a turn swaps it back");
            helper.assertTrue(rig.cistern.amount() == 40 - 3 * 4, "each time costs double: " + rig.cistern.amount());
            rig.end();
        });
    }

    @GameTest(template = "empty", batch = "structure_twists", timeoutTicks = 400)
    public static void aTowerTwistsAndADoorDoesNot(GameTestHelper helper) {
        Rig rig = new Rig(helper, HEIGHT + 60, ModBlocks.CHALK_NODE.get());
        helper.runAfterDelay(1, () -> {
            rig.stand();
            rig.write(NORTH, Sign.PLACE, "");
            rig.write(SOUTH, Sign.TURN_2, "");
            rig.does("no");
            helper.assertTrue(rig.is(rig.low.offset(2, 2, 0), Blocks.OAK_DOOR), "a door would come apart, so nothing goes");
            rig.write(NORTH, Sign.OUTSIDE, "");
            rig.does("no");
            rig.write(NORTH, Sign.PLACE, "");
            BlockPos.betweenClosed(rig.low.above(), rig.low.offset(4, 4, 4)).forEach(pos -> {
                if (rig.level.getBlockEntity(pos) instanceof Container container) {
                    container.clearContent();
                }
                rig.put(pos.immutable(), Blocks.AIR.defaultBlockState());
            });
            for (int y = 1; y < 5; y++) {
                rig.put(rig.low.offset(4, y, 2), Blocks.GOLD_BLOCK.defaultBlockState());
            }
            rig.does("look");
        });
        helper.runAfterDelay(1 + READ, () -> {
            rig.does("done");
            List<BlockPos> gold = new ArrayList<>();
            BlockPos.betweenClosedStream(rig.low.offset(-3, 0, -3), rig.low.offset(8, 4, 8)).filter(pos -> rig.is(pos, Blocks.GOLD_BLOCK)).forEach(pos -> gold.add(pos.immutable().subtract(rig.low.offset(2, 0, 2))));
            helper.assertTrue(gold.size() == 4 && gold.contains(new BlockPos(0, 4, 2)) && !gold.contains(new BlockPos(2, 2, 0)), "a quarter at the top and less below: " + gold);
            helper.assertTrue(rig.planks() == 25, "the floor stays");
            rig.end();
        });
    }
}
