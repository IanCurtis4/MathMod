package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.LessonBlocks;
import com.mathmod.guide.Lessons;
import com.mathmod.guide.Step;
import com.mathmod.registry.ModBlocks;
import com.mathmod.structure.Cell;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the guide teaches has to work in the world. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GuideGameTests {
    private static final int HEIGHT = 230;
    private static final Cell ANCHOR = new Cell(0, 0, 0);

    private GuideGameTests() {
    }

    // Alone, because the floor of a test above it would hide the sky from the Gnomon.
    @GameTest(template = "empty", batch = "guide")
    public static void theRitualsOfTheGuideStand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        for (Lesson lesson : Lessons.ALL) {
            // Every block and item has to be there, also those of a lesson without an altar.
            lesson.steps().stream().flatMap(step -> step.puts().stream()).forEach(put -> {
                LessonBlocks.state(put);
                LessonBlocks.item(put);
                if (put.isSealed()) {
                    LessonBlocks.sealed(put);
                }
            });
            if (lesson.group() != Lesson.Group.RITUALS && !lesson.id().equals("center") && !lesson.id().equals("union")) {
                continue;
            }
            RuneAnchorBlockEntity anchor = built(level, center, lesson);
            List<BlockPos> chalk = lesson.steps().stream().flatMap(step -> step.puts().stream()).filter(put -> LessonBlocks.state(put).is(ModBlocks.CHALK_BAR.get()))
                    .map(put -> center.offset(put.cell().x(), put.cell().y(), put.cell().z())).toList();
            if (!chalk.isEmpty()) {
                // A piece in the air stands over any drawing, so there is no altar to look for.
                SolidPieces.Found found = SolidPieces.find(level, center);
                helper.assertTrue(found.form() != null && found.form().reading().fault() == null, lesson.id() + " must build a whole piece: " + found.search()
                        + (found.form() == null ? "" : " " + found.form().reading().fault() + " " + found.form().reading().where()));
                lesson.steps().stream().flatMap(step -> step.puts().stream()).map(put -> center.offset(put.cell().x(), put.cell().y(), put.cell().z()))
                        .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
                continue;
            }
            RitualAltar altar = anchor.altar(level).orElse(null);
            helper.assertTrue(altar != null && Lessons.like(altar.ritual().titleKey(), anchor.drawing()).group() == lesson.group(), lesson.id() + " must build its altar");
            helper.assertTrue(altar.complete(), lesson.id() + " must build a whole altar: "
                    + altar.lines(DimensionConstantsServices.forLevel(level)).stream().map(line -> line.getString()).toList() + ", above: "
                    + BlockPos.betweenClosedStream(center.offset(-4, 6, -4), new BlockPos(center.getX() + 4, level.getMaxBuildHeight() - 1, center.getZ() + 4))
                    .filter(pos -> !level.isEmptyBlock(pos)).limit(3).map(pos -> level.getBlockState(pos) + " at " + pos.toShortString()).toList());
        }
        RitualGameTests.clearAround(level, center);
        helper.succeed();
    }

    /** The altar as the lesson leaves it just before it is lit. */
    private static RuneAnchorBlockEntity built(ServerLevel level, BlockPos center, Lesson lesson) {
        RitualGameTests.clearAround(level, center);
        BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState()));
        level.setBlockAndUpdate(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        for (Step step : lesson.steps()) {
            if (step.puts().stream().anyMatch(put -> put.cell().equals(ANCHOR))) {
                break;
            }
            for (Step.Put put : step.puts()) {
                BlockPos pos = center.offset(put.cell().x(), put.cell().y(), put.cell().z());
                level.setBlockAndUpdate(pos, LessonBlocks.state(put));
                if (level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal) {
                    pedestal.setItem(LessonBlocks.item(put));
                }
            }
        }
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
        anchor.setDrawing(lesson.steps().getLast().after());
        return anchor;
    }
}
