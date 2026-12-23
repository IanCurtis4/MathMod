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

/** A chalk figure drawn around a real Anchor: what the proof gets, and what a bad drawing costs. */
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
        assertThrown(helper, inside, 60.0D);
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
        assertThrown(helper, inside, 90.0D);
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

    private static void assertRefused(GameTestHelper helper, RuneAnchorBlockEntity anchor, String problem, int arguments) {
        ProgramExecutionResult result = anchor.execute(helper.getLevel());
        helper.assertTrue(!result.success() && result.messageKey().equals("block.mathmod.rune_anchor.figure." + problem)
                && result.messageArguments().size() == arguments, "expected " + problem + ", got " + result);
    }

    /** @param degrees clockwise from north, seen from above */
    private static void assertThrown(GameTestHelper helper, Entity entity, double degrees) {
        Vec3 movement = entity.getDeltaMovement();
        double angle = Math.toRadians(degrees);
        Vec3 expected = new Vec3(Math.sin(angle) * 0.9D, 0.35D, -Math.cos(angle) * 0.9D);
        helper.assertTrue(movement.distanceTo(expected) < 0.001D, "expected a throw of " + expected + ", got " + movement);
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
