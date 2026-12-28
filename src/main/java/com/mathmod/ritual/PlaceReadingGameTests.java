package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.HeatEngine;
import com.mathmod.errand.Senses;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Circles whose strength, level or time is what the place is like: warm or cold, in order or not, in the rain or not. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlaceReadingGameTests {
    private static final int HEIGHT = 270;
    private static final int RADIUS = 7;
    /** One dot of a push. */
    private static final double DOT = 0.125D;

    private PlaceReadingGameTests() {
    }

    @GameTest(template = "empty", batch = "place_1")
    public static void aPushIsAsStrongAsThePlaceIsHot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig pig = pig(level, center);
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        anchor.setDrawing(figure(Sign.CREATURES, Sign.UP, Sign.HEAT));
        helper.assertTrue(anchor.circle().found() && !anchor.network().speaks(), "it is a circle: " + anchor.circle() + ", " + anchor.network());

        int air = pushed(helper, anchor, pig, offering, 4, "common air");
        BlockPos beside = center.east();
        level.setBlockAndUpdate(beside, Blocks.ICE.defaultBlockState());
        int ice = pushed(helper, anchor, pig, offering, 2, "ice");
        level.setBlockAndUpdate(beside, Blocks.MAGMA_BLOCK.defaultBlockState());
        int magma = pushed(helper, anchor, pig, offering, 6, "magma");
        helper.assertTrue(ice <= air && air <= magma && ice < magma, "the price follows the reading: " + ice + ", " + air + ", " + magma);
        level.setBlockAndUpdate(center.west(), Blocks.ICE.defaultBlockState());
        pushed(helper, anchor, pig, offering, 6, "between ice and magma the hot one speaks");
        level.setBlockAndUpdate(center.west(), Blocks.BLUE_ICE.defaultBlockState());
        pushed(helper, anchor, pig, offering, 1, "blue ice is farther from the air than magma");
        level.setBlockAndUpdate(center.west(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(beside, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        pushed(helper, anchor, pig, offering, 4, "a fire that is out");
        level.setBlockAndUpdate(beside, Blocks.AIR.defaultBlockState());

        biome(level, center, "minecraft:snowy_plains");
        pushed(helper, anchor, pig, offering, 3, "snow");
        helper.assertTrue(HeatEngine.cold(level, center) == 3, "an engine has the same air");
        biome(level, center, "minecraft:desert");
        pushed(helper, anchor, pig, offering, 5, "desert");
        helper.assertTrue(HeatEngine.cold(level, center) == 5, "an engine in the desert");
        biome(level, center, "minecraft:plains");
        ServerLevel nether = level.getServer().getLevel(Level.NETHER);
        helper.assertTrue(Senses.read(nether, Sign.HEAT, new BlockPos(8, 300, 8)) == 6, "the Nether is hot");
        helper.assertTrue(Senses.read(nether, Sign.LIGHT, new BlockPos(8, 300, 8)) == 0, "and has no sky");
        finish(helper, center, pig, offering);
    }

    @GameTest(template = "empty", batch = "place_2")
    public static void aReadingOfNothingCostsNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig pig = pig(level, center);
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        float rain = level.getRainLevel(1.0F);
        float thunder = level.getThunderLevel(1.0F);
        try {
            level.setThunderLevel(0.0F);
            level.setRainLevel(0.0F);
            anchor.setDrawing(figure(Sign.CREATURES, Sign.UP, Sign.RAIN));
            ProgramExecutionResult dry = anchor.execute(level);
            helper.assertTrue(!dry.success() && dry.messageKey().endsWith("reads_nothing"), "a dry day pushes nobody: " + dry);
            helper.assertTrue(offering.getItem().getCount() == 64 && pig.getDeltaMovement().y == 0.0D, "and nothing is paid");
            level.setRainLevel(1.0F);
            pushed(helper, anchor, pig, offering, 4, "rain");

            anchor.setDrawing(figure(Sign.CREATURES, Sign.SWIFTNESS, Sign.AMOUNT, Sign.RAIN));
            helper.assertTrue(anchor.execute(level).success() && pig.hasEffect(MobEffects.MOVEMENT_SPEED), "a state that lasts as long as it rains hard");
            int half = pig.getEffect(MobEffects.MOVEMENT_SPEED).getDuration();
            pig.removeAllEffects();
            level.setThunderLevel(1.0F);
            helper.assertTrue(anchor.execute(level).success(), "in a storm");
            int whole = pig.getEffect(MobEffects.MOVEMENT_SPEED).getDuration();
            helper.assertTrue(Math.abs(whole - 2 * half) <= 2, "twice as long: " + half + ", " + whole);
            pig.removeAllEffects();
            anchor.setDrawing(figure(Sign.CREATURES, Sign.SWIFTNESS, Sign.RAIN, Sign.TIME));
            helper.assertTrue(anchor.execute(level).success() && pig.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 1, "the highest level in a storm");
        } finally {
            level.setRainLevel(rain);
            level.setThunderLevel(thunder);
        }
        int order = Senses.read(level, Sign.ORDER, center);
        helper.assertTrue(order >= 1 && order <= 7, "order is near the middle: " + order);
        anchor.setDrawing(figure(Sign.CREATURES, Sign.UP, Sign.ORDER));
        pushed(helper, anchor, pig, offering, order, "order");
        finish(helper, center, pig, offering);
    }

    @GameTest(template = "empty", batch = "place_3")
    public static void aPushIsAsStrongAsALineAddsUpTo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig pig = pig(level, center);
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        Spot from = new Spot(-4.0D, 6.0D);
        ChalkDrawing sum = figure(Sign.CREATURES, Sign.UP, Sign.SUM);
        anchor.setDrawing(sum);
        helper.assertTrue(!anchor.execute(level).success() && anchor.circle().trouble().problem() == CircleReading.Problem.NO_SUM, "a sum without its line: " + anchor.circle());
        anchor.setDrawing(summed(sum, from, new Spot(4.0D, 6.0D), Sign.HEAT));
        helper.assertTrue(anchor.circle().found() && !anchor.network().speaks(), "it is a circle: " + anchor.circle() + ", " + anchor.network());

        int air = pushed(helper, anchor, pig, offering, 4, "8 blocks of common air");
        for (int x = -1; x <= 2; x++) {
            level.setBlockAndUpdate(center.offset(x, -1, 6), Blocks.MAGMA_BLOCK.defaultBlockState());
        }
        int magma = pushed(helper, anchor, pig, offering, 5, "magma under half of the line");
        helper.assertTrue(magma >= air, "the price follows the sum: " + air + ", " + magma);
        level.setBlockAndUpdate(center.north(), Blocks.BLUE_ICE.defaultBlockState());
        pushed(helper, anchor, pig, offering, 5, "what touches the Anchor is not on the line");
        for (int x = -1; x <= 2; x++) {
            level.setBlockAndUpdate(center.offset(x, -1, 6), Blocks.BLUE_ICE.defaultBlockState());
        }
        pushed(helper, anchor, pig, offering, 3, "blue ice under half of the line, which is 20");
        anchor.setDrawing(summed(sum, from, new Spot(-2.0D, 6.0D), Sign.HEAT));
        pushed(helper, anchor, pig, offering, 1, "a line of 2 blocks");
        float rain = level.getRainLevel(1.0F);
        level.setRainLevel(0.0F);
        anchor.setDrawing(summed(sum, from, new Spot(4.0D, 6.0D), Sign.RAIN));
        offering.setItem(new ItemStack(Items.AMETHYST_SHARD, 64));
        ProgramExecutionResult little = anchor.execute(level);
        helper.assertTrue(!little.success() && little.messageKey().endsWith("sums_nothing") && offering.getItem().getCount() == 64, "no rain: " + little);
        level.setRainLevel(rain);
        finish(helper, center, pig, offering);
    }

    private static ChalkDrawing summed(ChalkDrawing drawing, Spot from, Spot to, Sign what) {
        return drawing.line(from, to, false).drawing().mark(new Mark(from, what, 0)).drawing().mark(new Mark(to, Sign.REFINE, 0)).drawing();
    }

    /** @return what it cost, in amethyst */
    private static int pushed(GameTestHelper helper, RuneAnchorBlockEntity anchor, Pig pig, ItemEntity offering, int dots, String where) {
        pig.setDeltaMovement(Vec3.ZERO);
        offering.setItem(new ItemStack(Items.AMETHYST_SHARD, 64));
        ProgramExecutionResult result = anchor.execute(helper.getLevel());
        helper.assertTrue(result.success() && Math.abs(pig.getDeltaMovement().y - dots * DOT) < 0.005D, where + ", " + dots + " dots: " + pig.getDeltaMovement() + ", " + result);
        pig.setDeltaMovement(Vec3.ZERO);
        return 64 - offering.getItem().getCount();
    }

    /** One symbol for each corner, clockwise from the north. */
    private static ChalkDrawing figure(Sign... signs) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -5.0D), false).drawing()
                .figure(new Shape(signs.length, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        for (int i = 0; i < signs.length; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / signs.length), signs[i], signs[i] == Sign.AMOUNT || signs[i] == Sign.TIME ? 4 : 0)).drawing();
        }
        return drawing;
    }

    private static void biome(ServerLevel level, BlockPos center, String biome) {
        BlockPos low = center.offset(-8, -6, -8);
        BlockPos high = center.offset(8, 6, 8);
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),
                "fillbiome " + low.getX() + " " + low.getY() + " " + low.getZ() + " " + high.getX() + " " + high.getY() + " " + high.getZ() + " " + biome);
    }

    private static Pig pig(ServerLevel level, BlockPos center) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(center.getX() + 2.5D, center.getY(), center.getZ() + 1.5D, 0.0F, 0.0F);
        level.addFreshEntity(pig);
        return pig;
    }

    private static BlockPos floor(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        clear(helper.getLevel(), center);
        BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, -1, RADIUS))
                .forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        // Whatever another test left here.
        biome(helper.getLevel(), center, "minecraft:plains");
        return center;
    }

    private static RuneAnchorBlockEntity anchor(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
    }

    private static ItemEntity drop(ServerLevel level, BlockPos anchor) {
        ItemEntity entity = new ItemEntity(level, anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64), 0.0D, 0.0D, 0.0D);
        entity.setNeverPickUp();
        level.addFreshEntity(entity);
        return entity;
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 2, RADIUS))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center, Pig pig, ItemEntity offering) {
        pig.discard();
        offering.discard();
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
