package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Pushes along a chord: whole ones cut to the inside, refined ones go around, and a corner says nothing. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChordGameTests {
    private static final String BATCH = "chord_";
    private static final int HEIGHT = 270;
    private static final int RADIUS = 7;
    /** Four dots of a push. */
    private static final double SPEED = 0.5D;

    private ChordGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1)
    public static void aRefinedChordTakesEachOneAroundTheCircle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig north = pig(level, center, new Spot(0.0D, -2.0D));
        Pig east = pig(level, center, new Spot(2.0D, 0.0D));
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ChalkDrawing circle = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -5.0D), false).drawing();
        Spot start = new Spot(0.0D, -5.0D);
        Spot end = new Spot(5.0D, 0.0D);

        anchor.setDrawing(chord(circle, start, end, true, false));
        ProgramExecutionResult whole = anchor.execute(level);
        double half = SPEED * Math.sqrt(0.5D);
        helper.assertTrue(whole.success(), "the whole chord must push: " + whole + ", " + anchor.circle());
        moves(helper, north, half, half, "north, inward");
        moves(helper, east, -half, half, "east, inward");
        int paid = 64 - offering.getItem().getCount();

        anchor.setDrawing(chord(circle, start, end, true, true));
        ProgramExecutionResult refined = anchor.execute(level);
        helper.assertTrue(refined.success(), "the refined chord must push: " + refined);
        moves(helper, north, SPEED, 0.0D, "north, along");
        moves(helper, east, 0.0D, SPEED, "east, along");
        helper.assertTrue(64 - offering.getItem().getCount() == 2 * paid && paid > 0, "a limit costs as much as its chord: " + paid);

        anchor.setDrawing(chord(circle, end, start, true, true));
        helper.assertTrue(anchor.execute(level).success(), "the other way");
        moves(helper, north, -SPEED, 0.0D, "north, back");
        moves(helper, east, 0.0D, -SPEED, "east, back");

        anchor.setDrawing(chord(circle, start, end, false, true));
        helper.assertTrue(anchor.execute(level).success(), "one direction for all");
        moves(helper, north, SPEED, 0.0D, "north, as at the start");
        moves(helper, east, SPEED, 0.0D, "east, as at the start");
        finish(helper, center, List.of(north, east), offering);
    }

    @GameTest(template = "empty", batch = BATCH + 2)
    public static void aCornerOfTheChordGivesNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig corner = pig(level, center, new Spot(2.0D, -2.0D));
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ChalkDrawing square = ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(5.0D, -5.0D), false, ChalkColor.WHITE).drawing();
        anchor.setDrawing(chord(square, new Spot(5.0D, -5.0D), new Spot(5.0D, 5.0D), true, true));
        helper.assertTrue(anchor.circle().found() && anchor.circle().frames().isEmpty(), "the square is a path: " + anchor.circle());
        ProgramExecutionResult nobody = anchor.execute(level);
        helper.assertTrue(!nobody.success() && nobody.messageKey().endsWith("execute_no_limit") && offering.getItem().getCount() == 64, "nothing, and nothing paid: " + nobody);

        Pig side = pig(level, center, new Spot(2.0D, 0.5D));
        helper.assertTrue(anchor.execute(level).success(), "one on a side is enough");
        moves(helper, side, 0.0D, SPEED, "along the side");
        moves(helper, corner, 0.0D, 0.0D, "on the corner");

        anchor.setDrawing(chord(square, new Spot(5.0D, -5.0D), new Spot(0.0D, 5.0D), false, true));
        helper.assertTrue(!anchor.circle().found() && anchor.circle().trouble().problem().name().equals("NO_LIMIT"), "a corner of the drawing is told: " + anchor.circle());
        finish(helper, center, List.of(corner, side), offering);
    }

    private static ChalkDrawing chord(ChalkDrawing path, Spot start, Spot end, boolean each, boolean refined) {
        ChalkDrawing drawing = path.figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing().line(start, end, false).drawing();
        Sign[] signs = {Sign.CREATURES, Sign.CHORD, Sign.IMPULSE};
        for (int i = 0; i < 3; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / 3.0D), signs[i], i == 2 ? 4 : 0)).drawing();
        }
        drawing = each ? drawing.mark(new Mark(start, Sign.GAP, 0)).drawing() : drawing;
        return refined ? drawing.mark(new Mark(end, Sign.REFINE, 0)).drawing() : drawing;
    }

    private static void moves(GameTestHelper helper, Pig pig, double x, double z, String who) {
        helper.assertTrue(pig.getDeltaMovement().distanceTo(new Vec3(x, 0.0D, z)) < 0.005D, who + ": " + pig.getDeltaMovement());
        pig.setDeltaMovement(Vec3.ZERO);
    }

    private static Pig pig(ServerLevel level, BlockPos center, Spot spot) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(center.getX() + 0.5D + spot.x(), center.getY(), center.getZ() + 0.5D + spot.z(), 0.0F, 0.0F);
        level.addFreshEntity(pig);
        return pig;
    }

    private static BlockPos floor(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        clear(helper.getLevel(), center);
        BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, -1, RADIUS))
                .forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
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

    private static void finish(GameTestHelper helper, BlockPos center, List<Pig> pigs, ItemEntity offering) {
        pigs.forEach(Pig::discard);
        offering.discard();
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
