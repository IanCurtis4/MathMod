package com.mathmod.figure;

import com.mathmod.MathMod;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;

/** A chalk figure drawn around a real Anchor: what the proof gets, what a bad drawing costs, and the triggers on its lines. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChalkFigureGameTests {
    private static final String[] HEXAGON = {
            "..oxxxo..",
            ".x.....x.",
            ".x.....x.",
            "x.......x",
            "o...A...o",
            "x.......x",
            ".x.....x.",
            ".x.....x.",
            "..oxxxo.."};
    private static final String[] SQUARE = {
            "oxxxo",
            "x...x",
            "x.A.x",
            "x...x",
            "oxxxo"};

    private ChalkFigureGameTests() {
    }

    @GameTest(template = "empty")
    public static void aHexagonGivesTheProofItsTurnAndRadius(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 232, HEXAGON);
        BlockPos center = anchor.getBlockPos();
        ChalkFigure.Reading reading = AnchorFigure.read(level, center);
        helper.assertTrue(reading.found() && reading.figure().corners() == 6 && reading.figure().step() == 1, "expected a hexagon, got " + reading);

        Pig inside = pig(level, center.offset(2, 0, 1));
        Pig outside = pig(level, center.offset(5, 0, 5));
        ItemEntity offering = offering(level, center);
        ProgramExecutionResult result = anchor.execute(level);
        helper.assertTrue(result.success(), "the sweep must work: " + result);
        assertThrown(helper, inside, 60.0D, 0);
        helper.assertTrue(outside.getDeltaMovement().equals(Vec3.ZERO), "a creature outside the figure must stay");
        helper.assertTrue(offering.getItem().getCount() == 1, "the sweep must take one amethyst");
        finish(helper, center, inside, outside, offering);
    }

    @GameTest(template = "empty")
    public static void theFigureSetsTheDirection(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 244, SQUARE);
        BlockPos center = anchor.getBlockPos();
        Pig inside = pig(level, center.offset(-1, 0, 1));
        ItemEntity offering = offering(level, center);
        ProgramExecutionResult result = anchor.execute(level);
        helper.assertTrue(result.success(), "the sweep must work: " + result);
        assertThrown(helper, inside, 90.0D, 0);
        finish(helper, center, inside, offering);
    }

    @GameTest(template = "empty")
    public static void aBadFigureSpendsNothingAndSaysWhere(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 256, HEXAGON);
        BlockPos center = anchor.getBlockPos();
        Pig inside = pig(level, center.offset(2, 0, 1));
        ItemEntity offering = offering(level, center);

        level.removeBlock(center.offset(0, 0, -4), false);
        assertRefused(helper, anchor, "open", 1);
        chalk(level, center.offset(0, 0, -4), false);

        chalk(level, center.offset(-2, 0, -4), false);
        chalk(level, center.offset(-3, 0, -4), false);
        chalk(level, center.offset(-4, 0, -4), true);
        assertRefused(helper, anchor, "uneven", 1);
        level.removeBlock(center.offset(-4, 0, -4), false);
        level.removeBlock(center.offset(-3, 0, -4), false);
        chalk(level, center.offset(-2, 0, -4), true);

        chalk(level, center.offset(0, 0, -3), false);
        chalk(level, center.offset(0, 0, -2), false);
        assertRefused(helper, anchor, "stray", 1);
        level.removeBlock(center.offset(0, 0, -3), false);
        level.removeBlock(center.offset(0, 0, -2), false);

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, 0, -4), center.offset(4, 0, 4))) {
            if (level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get())) {
                chalk(level, pos, false);
            }
        }
        assertRefused(helper, anchor, "no_corners", 0);
        helper.assertTrue(inside.getDeltaMovement().equals(Vec3.ZERO), "a refused sweep must move nothing");
        helper.assertTrue(offering.getItem().getCount() == 2, "a refused sweep must not take the offering");
        finish(helper, center, inside, offering);
    }

    @GameTest(template = "empty")
    public static void aSweepWithoutTargetsKeepsTheOffering(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 268, SQUARE);
        ItemEntity offering = offering(level, anchor.getBlockPos());
        ProgramExecutionResult result = anchor.execute(level);
        helper.assertTrue(!result.success() && result.messageKey().equals("item.mathmod.programmed_talisman.execute_empty_targets"),
                "nothing to throw must be a refusal: " + result);
        helper.assertTrue(offering.getItem().getCount() == 2, "a sweep without targets must not take the offering");
        finish(helper, anchor.getBlockPos(), offering);
    }

    @GameTest(template = "empty")
    public static void aNewPressMarksACornerAndHoldingDoesNot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper, 280);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8));
        use(player, center.below());
        use(player, center);
        helper.assertTrue(level.getBlockState(center).is(ModBlocks.CHALK_GLYPH.get()) && !isCorner(level, center),
                "holding the button must only draw");
        helper.runAfterDelay(10, () -> {
            use(player, center);
            helper.assertTrue(isCorner(level, center), "a new press must mark the corner");
            use(player, center.east().below());
            helper.assertTrue(isCorner(level, center), "a new neighbour must not take the mark away");
            helper.assertTrue(player.getMainHandItem().getCount() == 6, "a mark must not spend chalk");
        });
        helper.runAfterDelay(20, () -> {
            use(player, center);
            helper.assertTrue(level.getBlockState(center).is(ModBlocks.CHALK_GLYPH.get()) && !isCorner(level, center),
                    "one more press must take the mark away and keep the line");
            finish(helper, center);
        });
    }

    @GameTest(template = "empty")
    public static void aTriggerSweepsOnceForEachStep(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 292, HEXAGON);
        BlockPos center = anchor.getBlockPos();
        BlockPos trigger = center.offset(0, 0, -4);
        level.setBlockAndUpdate(trigger, level.getBlockState(trigger).setValue(ChalkGlyphBlock.TRIGGER, true));
        helper.assertTrue(AnchorFigure.read(level, center).found(), "a trigger must stay part of the figure");
        helper.assertTrue(ChalkTrigger.anchors(level, trigger).equals(List.of(center)), "the figure must join its trigger to the Anchor");
        ItemEntity offering = offering(level, center);
        Pig pig = pig(level, trigger);
        step(level, trigger, pig);
        helper.runAfterDelay(3, () -> {
            assertThrown(helper, pig, 60.0D, 3);
            helper.assertTrue(offering.getItem().getCount() == 1, "a step must spend one amethyst");
            pig.setDeltaMovement(Vec3.ZERO);
            step(level, trigger, pig);
        });
        helper.runAfterDelay(6, () -> {
            step(level, trigger, pig);
            helper.assertTrue(pig.getDeltaMovement().equals(Vec3.ZERO) && offering.getItem().getCount() == 1,
                    "staying on the trigger must not sweep again");
        });
        helper.runAfterDelay(20, () -> step(level, trigger, pig));
        helper.runAfterDelay(23, () -> {
            assertThrown(helper, pig, 60.0D, 3);
            helper.assertTrue(offering.getItem().isEmpty() || offering.isRemoved(), "a new step must spend the second amethyst");
            finish(helper, center, pig, offering);
        });
    }

    @GameTest(template = "empty")
    public static void aRefusedStepIsTriedAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 304, SQUARE);
        BlockPos center = anchor.getBlockPos();
        BlockPos trigger = center.offset(2, 0, 0);
        level.setBlockAndUpdate(trigger, level.getBlockState(trigger).setValue(ChalkGlyphBlock.TRIGGER, true));
        Pig pig = pig(level, trigger);
        step(level, trigger, pig);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(pig.getDeltaMovement().equals(Vec3.ZERO), "nothing must happen without an offering");
            helper.assertTrue(anchor.refusedTrigger().filter(result -> result.messageKey().equals("block.mathmod.rune_anchor.missing_sacrifice")).isPresent(),
                    "the Anchor must remember why the step failed: " + anchor.refusedTrigger());
            ItemEntity offering = offering(level, center);
            helper.runAfterDelay(10, () -> {
                assertThrown(helper, pig, 90.0D, 10);
                helper.assertTrue(anchor.refusedTrigger().isEmpty(), "a step that worked must clear the reason");
                finish(helper, center, pig, offering);
            });
        });
    }

    @GameTest(template = "empty")
    public static void redstoneMakesATriggerAndSneakingPassesIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper, 184);
        level.setBlockAndUpdate(center.west(4), ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center.west(4));
        anchor.setProgram(AnchorProgramPreset.SACRIFICE_PULSE);
        ItemEntity offering = offering(level, anchor.getBlockPos());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.REDSTONE, 4));

        chalk(level, center, false);
        use(player, center);
        helper.assertTrue(level.getBlockState(center).getValue(ChalkGlyphBlock.TRIGGER) && player.getMainHandItem().getCount() == 3,
                "redstone must make the line a trigger and spend one");
        use(player, center);
        helper.assertTrue(level.getBlockState(center).getValue(ChalkGlyphBlock.TRIGGER) && player.getMainHandItem().getCount() == 3,
                "a trigger must not take more redstone");
        helper.assertTrue(ChalkTrigger.anchors(level, center).isEmpty(), "a line that reaches no Anchor must join none");
        for (int x = 1; x <= 3; x++) {
            chalk(level, center.west(x), false);
        }
        helper.assertTrue(ChalkTrigger.anchors(level, center).equals(List.of(anchor.getBlockPos())), "a line beside the Anchor must join it");
        helper.assertTrue(ChalkGlyphBlock.linked(
                Block.updateFromNeighbourShapes(level.getBlockState(center.west(3)), level, center.west(3)), Direction8.WEST), "the line must be drawn up to the Anchor");

        player.setShiftKeyDown(true);
        step(level, center, player);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(offering.getItem().getCount() == 2, "sneaking must pass the trigger");
            player.setShiftKeyDown(false);
            player.moveTo(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D);
            helper.assertTrue(!ChalkTrigger.touch(level, center, player), "jumping over the line must not step on it");
            player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D);
            step(level, center, player);
        });
        helper.runAfterDelay(7, () -> {
            helper.assertTrue(offering.getItem().getCount() == 1, "a player's step must enact the proof: " + anchor.refusedTrigger());
            finish(helper, center, offering);
        });
    }

    /** What the game does every tick for a creature over a block. */
    private static void step(ServerLevel level, BlockPos pos, Entity entity) {
        level.getBlockState(pos).entityInside(level, pos, entity);
    }

    private static void assertRefused(GameTestHelper helper, RuneAnchorBlockEntity anchor, String problem, int arguments) {
        ProgramExecutionResult result = anchor.execute(helper.getLevel());
        helper.assertTrue(!result.success() && result.messageKey().equals("block.mathmod.rune_anchor.figure." + problem)
                && result.messageArguments().size() == arguments, "expected " + problem + ", got " + result);
    }

    /**
     * A creature without a mind of its own slows down by 2% each tick, so a throw seen some ticks later is a little weaker.
     *
     * @param degrees clockwise from north, seen from above
     */
    private static void assertThrown(GameTestHelper helper, Entity entity, double degrees, int ticksAgo) {
        Vec3 movement = entity.getDeltaMovement();
        double angle = Math.toRadians(degrees);
        Vec3 thrown = new Vec3(Math.sin(angle) * 0.9D, 0.35D, -Math.cos(angle) * 0.9D);
        double kept = movement.length() / thrown.length();
        helper.assertTrue(movement.distanceTo(thrown.scale(kept)) < 0.001D && kept < 1.001D && kept > Math.pow(0.98D, ticksAgo) - 0.001D,
                "expected a throw of " + thrown + " at most " + ticksAgo + " ticks ago, got " + movement);
    }

    private static RuneAnchorBlockEntity anchor(GameTestHelper helper, int y, String[] rows) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper, y);
        level.setBlockAndUpdate(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        for (int z = 0; z < rows.length; z++) {
            for (int x = 0; x < rows[z].length(); x++) {
                char cell = rows[z].charAt(x);
                if (cell == 'x' || cell == 'o') {
                    chalk(level, center.offset(x - rows[z].length() / 2, 0, z - rows.length / 2), cell == 'o');
                }
            }
        }
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
        helper.assertTrue(anchor != null && anchor.setProgram(AnchorProgramPreset.FIGURE_SWEEP), "the sweep must be inscribed");
        return anchor;
    }

    private static void chalk(ServerLevel level, BlockPos pos, boolean corner) {
        level.setBlockAndUpdate(pos, ModBlocks.CHALK_GLYPH.get().defaultBlockState().setValue(ChalkGlyphBlock.CORNER, corner));
    }

    private static boolean isCorner(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(ModBlocks.CHALK_GLYPH.get()) && state.getValue(ChalkGlyphBlock.CORNER);
    }

    private static Pig pig(ServerLevel level, BlockPos pos) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level.addFreshEntity(pig);
        return pig;
    }

    private static ItemEntity offering(ServerLevel level, BlockPos anchor) {
        ItemEntity offering = new ItemEntity(level, anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D,
                new ItemStack(Items.AMETHYST_SHARD, 2), 0.0D, 0.0D, 0.0D);
        level.addFreshEntity(offering);
        return offering;
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5D), Direction.UP, pos, false));
    }

    /** An 11 by 11 stone floor. Returns the free block above its center. */
    private static BlockPos floor(GameTestHelper helper, int y) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, y, (origin.getZ() & ~15) + 8);
        clear(helper.getLevel(), center);
        BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5))
                .forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        return center;
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, 1, 5))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center, Entity... entities) {
        for (Entity entity : entities) {
            entity.discard();
        }
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
