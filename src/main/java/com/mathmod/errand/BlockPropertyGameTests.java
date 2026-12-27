package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.tables.PropertyGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.OptionalInt;

/** What a network reads of a block that a file tells about, and what it changes there. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BlockPropertyGameTests {
    private static final String LAMP = """
            {'schema_version': 1, 'way': 'block_state', 'icon': 'minecraft:redstone_lamp', 'blocks': 'minecraft:redstone_lamp', 'state': 'lit', 'writes': true}""";
    private static final String REPEATER = """
            {'schema_version': 1, 'way': 'block_state', 'icon': 'minecraft:repeater', 'blocks': 'minecraft:repeater', 'state': 'delay', 'writes': true}""";

    private BlockPropertyGameTests() {
    }

    @GameTest(template = "empty")
    public static void propertyOfABlockIsReadAndWritten(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        int[] grown = {0, 1, 2, 3, 5, 6, 7, 8};
        for (int age = 0; age <= CropBlock.MAX_AGE; age++) {
            put(level, pos, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, age));
            helper.assertTrue(BlockWork.works(level, pos).equals(OptionalInt.of(grown[age])), "wheat of age " + age + ": " + BlockWork.works(level, pos));
        }
        helper.assertTrue(!BlockWork.obeys(level, pos), "nobody makes wheat grow for free");
        put(level, pos, Blocks.REDSTONE_LAMP.defaultBlockState());
        helper.assertTrue(!BlockWork.obeys(level, pos), "a lamp obeys redstone");
        PropertyGameTests.with(List.of(PropertyGameTests.read("pack:lamp", LAMP), PropertyGameTests.read("pack:repeater", REPEATER)), () -> {
            BlockWork.change(level, pos, 1);
            helper.assertTrue(BlockWork.obeys(level, pos) && BlockWork.works(level, pos).equals(OptionalInt.of(8)), "with a file it obeys the network: " + level.getBlockState(pos));
            BlockWork.change(level, pos, 0);
            helper.assertTrue(BlockWork.works(level, pos).equals(OptionalInt.of(0)), "and goes out: " + level.getBlockState(pos));
            put(level, pos, Blocks.REPEATER.defaultBlockState());
            for (int[] set : new int[][]{{0, 1}, {3, 2}, {5, 3}, {8, 4}}) {
                BlockWork.change(level, pos, set[0]);
                helper.assertTrue(level.getBlockState(pos).getValue(RepeaterBlock.DELAY) == set[1], set[0] + " of 8 is a delay of " + set[1] + ": " + level.getBlockState(pos));
            }
        });
        helper.assertTrue(BlockWork.works(level, pos).equals(OptionalInt.of(0)), "without the file it only says whether it is powered");
        level.removeBlock(pos, false);
        helper.succeed();
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
