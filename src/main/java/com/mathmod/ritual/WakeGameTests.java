package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.AnchorState;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.figure.ChalkTrigger;
import com.mathmod.guide.Lessons;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.structure.StructureGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Redstone that wakes an Anchor through a chalk trigger, and a comparator that reads how the Anchor is. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WakeGameTests {
    /** Each test alone, because its floor would hide the sky from altars below it. */
    private static final String BATCH = "wake";
    private static final int HEIGHT = 240;
    private static final int LINE = 6;
    /** Less than the pause that tells two presses of the button apart. */
    private static final int HELD_TICKS = 4;
    /** Longer than an Anchor rests between two triggers, and enough for a comparator. */
    private static final int SETTLED = 8;

    private WakeGameTests() {
    }

    private static BlockPos center(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
    }

    private static void click(ServerPlayer player, BlockPos pos, Direction face, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5D), face, pos, false));
    }

    private static void compare(ServerLevel level, BlockPos anchor) {
        level.setBlockAndUpdate(anchor.west(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.EAST));
        // As when a player places one, it looks at once.
        level.scheduleTick(anchor.west(), Blocks.COMPARATOR, 1);
    }

    /** What a comparator beside the Anchor gives, and not only what the Anchor would tell it. */
    private static void reads(GameTestHelper helper, BlockPos anchor, AnchorState state, String why) {
        int given = ((ComparatorBlockEntity) helper.getLevel().getBlockEntity(anchor.west())).getOutputSignal();
        RuneAnchorBlockEntity block = (RuneAnchorBlockEntity) helper.getLevel().getBlockEntity(anchor);
        helper.assertTrue(given == state.signal(), why + ": the comparator gives " + given + " for " + block.state(helper.getLevel()) + ", " + block.refusal());
    }

    private static boolean says(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents words && words.getKey().equals("block.mathmod.rune_anchor." + key));
    }

    private static void lever(ServerLevel level, BlockPos pos, boolean on) {
        BlockState lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.POWERED, on);
        level.setBlockAndUpdate(pos, lever);
    }

    private static void line(ServerLevel level, BlockPos anchor, int length) {
        for (int i = 1; i <= length; i++) {
            level.setBlockAndUpdate(anchor.east(i), ModBlocks.CHALK_GLYPH.get().defaultBlockState().setValue(ChalkGlyphBlock.TRIGGER, i == length));
        }
    }

    private static void clear(ServerLevel level, BlockPos center) {
        BlockPos.betweenClosed(center.offset(-8, 0, -8), center.offset(9, 5, 8)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        BlockPos.betweenClosed(center.offset(-8, -1, -8), center.offset(9, -1, 8)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
    }

    /** The steps of the lesson, with real clicks. The sensor is turned around by hand instead of waiting for the morning. */
    @GameTest(template = "empty", batch = BATCH + 1, timeoutTicks = 400)
    public static void theWrittenStepsLightAnAltarWithALightSensor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = center(helper);
        BlockPos.betweenClosed(center.offset(-8, -1, -8), center.offset(9, -1, 8)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState()));
        RuneAnchorBlockEntity anchor = RitualGameTests.built(level, center, StructureGameTests.sample("rituals/correspondence_altar", "en_us", 0),
                Lessons.of("wake").steps().getLast().after());
        RitualGameTests.hold(level, center, Items.QUARTZ);
        compare(level, center);
        ServerPlayer player = RitualGameTests.player(helper, center.offset(2, 0, 1));
        BlockPos trigger = center.east(LINE);
        BlockPos sensor = trigger.east();
        GameTestSequence steps = helper.startSequence();
        ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 16);
        for (int i = 1; i <= LINE; i++) {
            BlockPos floor = center.offset(i, -1, 0);
            steps.thenExecuteAfter(HELD_TICKS, () -> click(player, floor, Direction.UP, chalk));
        }
        ItemEntity[] offering = new ItemEntity[1];
        steps.thenExecuteAfter(SETTLED, () -> {
                    for (int i = 1; i <= LINE; i++) {
                        helper.assertTrue(level.getBlockState(center.east(i)).is(ModBlocks.CHALK_GLYPH.get()), "a held button draws over the symbols too, at " + i);
                    }
                    click(player, trigger, Direction.UP, new ItemStack(Items.REDSTONE));
                    helper.assertTrue(level.getBlockState(trigger).getValue(ChalkGlyphBlock.TRIGGER) && ChalkTrigger.anchors(level, trigger).equals(List.of(center)), "the dust makes a trigger of it");
                    reads(helper, center, AnchorState.READY, "a finished drawing is ready");
                    level.setBlockAndUpdate(sensor, Blocks.DAYLIGHT_DETECTOR.defaultBlockState().setValue(DaylightDetectorBlock.INVERTED, true));
                })
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(level.getBlockState(sensor).getValue(DaylightDetectorBlock.POWER) == 0 && !level.getBlockState(trigger).getValue(ChalkGlyphBlock.POWERED), "turned around it is dark by day");
                    click(player, sensor, Direction.UP, ItemStack.EMPTY);
                })
                .thenExecuteAfter(SETTLED, () -> {
                    helper.assertTrue(level.getBlockState(trigger).getValue(ChalkGlyphBlock.POWERED) && !anchor.ritual().lit(), "nothing pays for it: " + anchor.refusal() + anchor.altar(level).map(altar -> altar.lacks() + " " + altar.testimony()));
                    reads(helper, center, AnchorState.WAITS, "and the comparator says so " + anchor.altar(level).map(altar -> altar.lacks() + " " + altar.testimony()));
                    List<Component> lines = RuneAnchorBlock.describe(player, anchor);
                    helper.assertTrue(says(lines, "last_refused") && says(lines, "comparator"), "the Anchor explains both: " + lines);
                    offering[0] = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
                })
                .thenExecuteAfter(SETTLED, () -> {
                    helper.assertTrue(!anchor.ritual().lit() && offering[0].getItem().getCount() == 64, "a signal that stays does not try again");
                    click(player, sensor, Direction.UP, ItemStack.EMPTY);
                })
                .thenExecuteAfter(SETTLED, () -> click(player, sensor, Direction.UP, ItemStack.EMPTY))
                .thenExecuteAfter(SETTLED, () -> {
                    helper.assertTrue(anchor.ritual().lit() && !anchor.ritual().free() && offering[0].getItem().getCount() < 64, "the light sensor lights the altar, at the usual price: " + anchor.refusal());
                    helper.assertTrue(anchor.refusal().isEmpty() && RitualGameTests.shines(level, center), "and it shines");
                    reads(helper, center, AnchorState.WORKS, "it works");
                    click(player, sensor, Direction.UP, ItemStack.EMPTY);
                })
                .thenExecuteAfter(SETTLED, () -> click(player, sensor, Direction.UP, ItemStack.EMPTY))
                .thenExecuteAfter(SETTLED, () -> {
                    helper.assertTrue(anchor.ritual().lit(), "redstone never puts it out");
                    RitualGameTests.finish(level, center, offering[0], player);
                    clear(level, center);
                })
                .thenSucceed();
    }

    /** One start of the signal is one proof, and the signal that an Anchor gives does not wake it again. */
    @GameTest(template = "empty", batch = BATCH + 2, timeoutTicks = 400)
    public static void aSignalWakesAnAnchorOnceAndNeverByItself(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = center(helper);
        BlockPos.betweenClosed(center.offset(-8, -1, -8), center.offset(9, -1, 8)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState()));
        level.setBlockAndUpdate(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
        compare(level, center);
        line(level, center, 3);
        BlockPos trigger = center.east(3);
        BlockPos lever = trigger.east();
        // Dust from the Anchor around to its own trigger.
        for (BlockPos pos : List.of(center.south(), center.offset(1, 0, 1), center.offset(2, 0, 1), center.offset(3, 0, 1))) {
            level.setBlockAndUpdate(pos, Blocks.REDSTONE_WIRE.defaultBlockState());
        }
        ItemEntity offering = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 2);
        helper.startSequence()
                .thenExecuteAfter(SETTLED, () -> {
                    reads(helper, center, AnchorState.EMPTY, "nothing is written");
                    anchor.setProgram(AnchorProgramPreset.SACRIFICE_PULSE);
                })
                .thenExecuteAfter(SETTLED, () -> {
                    reads(helper, center, AnchorState.READY, "now something is");
                    lever(level, lever, true);
                })
                .thenExecuteAfter(2, () -> helper.assertTrue(offering.getItem().getCount() == 1, "the lever wakes it: " + anchor.refusal()))
                .thenExecuteAfter(SETTLED, () -> {
                    helper.assertTrue(offering.getItem().getCount() == 1, "a lever that stays wakes it once");
                    lever(level, lever, false);
                })
                .thenExecuteAfter(SETTLED, () -> helper.assertTrue(!level.getBlockState(trigger).getValue(ChalkGlyphBlock.POWERED), "the trigger is off again"))
                .thenExecute(() -> anchor.activateSignal(level, 15, 20))
                .thenExecuteAfter(4, () -> {
                    helper.assertTrue(level.getBlockState(trigger).getValue(ChalkGlyphBlock.POWERED), "the dust brings its own signal to the trigger");
                    reads(helper, center, AnchorState.WORKS, "while it gives a signal");
                })
                .thenWaitUntil(() -> helper.assertTrue(anchor.signalPower() == 0, "its signal ends"))
                .thenExecuteAfter(SETTLED, () -> {
                    helper.assertTrue(offering.getItem().getCount() == 1 && anchor.refusal().isEmpty(), "it does not answer to itself: " + anchor.refusal());
                    reads(helper, center, AnchorState.READY, "it is ready again");
                    offering.discard();
                    lever(level, lever, true);
                })
                .thenExecuteAfter(SETTLED, () -> {
                    reads(helper, center, AnchorState.WAITS, "without amethyst");
                    anchor.setProgram(AnchorProgramPreset.SACRIFICE_PULSE);
                    offering.discard();
                    clear(level, center);
                })
                .thenSucceed();
    }

    /** A circle about whoever touches it has nobody to act on, and says so. */
    @GameTest(template = "empty", batch = BATCH + 3, timeoutTicks = 200)
    public static void aSignalIsNobodyForACircleAboutMe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = center(helper);
        BlockPos.betweenClosed(center.offset(-8, -1, -8), center.offset(9, -1, 8)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState()));
        level.setBlockAndUpdate(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
        anchor.setDrawing(Lessons.of("jump").steps().getLast().after());
        compare(level, center);
        line(level, center, 5);
        ItemEntity offering = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 8);
        helper.startSequence()
                .thenExecuteAfter(SETTLED, () -> {
                    reads(helper, center, AnchorState.READY, "a circle that can be read");
                    lever(level, center.east(6), true);
                })
                .thenExecuteAfter(SETTLED, () -> {
                    helper.assertTrue(anchor.refusal().filter(result -> result.messageKey().endsWith(".needs_player")).isPresent() && offering.getItem().getCount() == 8,
                            "nobody is there: " + anchor.refusal());
                    reads(helper, center, AnchorState.REFUSED, "a refusal that no payment helps");
                    anchor.setDrawing(Lessons.of("sweep").steps().getLast().after());
                })
                .thenExecuteAfter(SETTLED, () -> {
                    reads(helper, center, AnchorState.READY, "another drawing forgets it");
                    offering.discard();
                    clear(level, center);
                })
                .thenSucceed();
    }
}
