package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.great.Roll;
import com.mathmod.guide.Lessons;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The sun on its way to an hour. The time belongs to the whole world, so each of these runs alone. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SunCourseGameTests {
    private static final String KEY = Ritual.SUN.key();
    private static final int HEIGHT = 311;
    private static final long NOON = 6000L;

    private SunCourseGameTests() {
    }

    @GameTest(template = "empty", batch = "sun_course", timeoutTicks = 700)
    public static void theSunRunsFromNoonToSunsetAndNothingElseDoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        RuneAnchorBlockEntity anchor = gnomon(helper, Sign.TURN_4);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = RitualGameTests.player(helper, center);
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        long before = level.getDayTime();
        float pace = level.getDayTimePerTick();
        level.setDayTime(NOON);
        int points = anchor.price(level).points();
        int price = CirclePayment.amethyst(anchor.price(level));
        helper.assertTrue(points == 8, "a quarter of a turn is two eighths of 4: " + points);
        // Other tests may have left people behind.
        GameRules.IntegerValue sleeping = level.getGameRules().getRule(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE);
        int usual = sleeping.get();
        sleeping.set(0, server);
        ProgramExecutionResult leaves = anchor.execute(level, player);
        sleeping.set(usual, server);
        long started = level.getGameTime();
        helper.assertTrue(leaves.success() && shards.getItem().getCount() == 64 - price && SunCourse.runs(server), "the sun leaves: " + leaves);
        helper.assertTrue(anchor.execute(level, player).messageKey().equals(KEY + "runs"), "one hour at a time");
        helper.succeedWhen(() -> {
            helper.assertTrue(!SunCourse.runs(server), "it is on its way");
            long ticks = level.getGameTime() - started;
            double turn = Sunlight.turn(level.getTimeOfDay(1.0F));
            boolean there = Math.abs(turn - 0.5D) < 0.002D;
            float after = level.getDayTimePerTick();
            level.setDayTime(before);
            shards.discard();
            RitualGameTests.finish(level, center);
            server.getPlayerList().remove(player);
            helper.assertTrue(there && after == pace, "it stops at the sunset, and the day goes on as before: " + turn + " " + after);
            // The clock of plants and furnaces is this one.
            helper.assertTrue(ticks > 380 && ticks < 520, "about twenty seconds passed for everything else: " + ticks);
        });
    }

    @GameTest(template = "empty", batch = "sun_accord")
    public static void theHourIsOfEverybody(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        GameRules.IntegerValue sleeping = level.getGameRules().getRule(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE);
        int usual = sleeping.get();
        RuneAnchorBlockEntity anchor = gnomon(helper, Sign.TURN_0);
        BlockPos center = anchor.getBlockPos();
        // Other tests leave more players than one Roll has room for.
        SunCourse.people(server).forEach(server.getPlayerList()::remove);
        ServerPlayer player = RitualGameTests.player(helper, center);
        ServerPlayer other = RitualGameTests.player(helper, center);
        // Outside of the structure, which has to be the same on both sides.
        BlockPos table = center.offset(-5, 0, 1);
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        long before = level.getDayTime();
        try {
            level.setDayTime(NOON);
            helper.assertTrue(anchor.price(level).points() == 24, "from noon to sunrise are six eighths, through the night: " + anchor.price(level).points());
            sleeping.set(100, server);
            ProgramExecutionResult alone = anchor.execute(level, player);
            helper.assertTrue(alone.messageKey().equals(KEY + "accord") && alone.messageArguments().equals(List.of(1, SunCourse.people(server).size())), "both have to agree: " + alone);
            helper.assertTrue(anchor.execute(level).messageKey().equals(KEY + "in_person") && shards.getItem().getCount() == 64, "redstone takes no sun, and nothing is paid");

            level.setBlockAndUpdate(table, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            RuneAnchorBlockEntity roll = (RuneAnchorBlockEntity) level.getBlockEntity(table);
            roll.setDrawing(Lessons.of("roll").steps().getLast().after());
            Roll signed = Roll.EMPTY;
            for (ServerPlayer person : SunCourse.people(server)) {
                signed = person == player ? signed : signed.signed(person.getUUID(), "x");
            }
            roll.setRoll(signed);
            ProgramExecutionResult loose = anchor.execute(level, player);
            helper.assertTrue(loose.messageKey().equals(KEY + "accord"), loose + ": a Roll that no chalk joins says nothing here");
            for (BlockPos chalk : List.of(center.offset(-4, 0, 1), center.offset(-3, 0, 1), center.offset(-2, 0, 1), center.offset(-1, 0, 1), center.offset(-1, 0, 0))) {
                level.setBlockAndUpdate(chalk, ModBlocks.CHALK_GLYPH.get().defaultBlockState());
            }
            RitualGameTests.off(RitualSwitch.SUN, () -> RitualGameTests.refused(helper, anchor, player, RitualSwitch.SUN));
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
            helper.assertTrue(anchor.execute(level, player).messageKey().equals(KEY + "stopped"), "the day stands still");
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, server);
            ProgramExecutionResult agreed = anchor.execute(level, player);
            helper.assertTrue(agreed.success() && SunCourse.runs(server), "all agree: " + agreed);
            CompoundTag saved = SunCourse.of(server).save(new CompoundTag(), level.registryAccess());
            helper.assertTrue(saved.getLong("to") > saved.getLong("from") && saved.getFloat("before") < 0.0F
                    && SunCourse.load(saved, level.registryAccess()).save(new CompoundTag(), level.registryAccess()).equals(saved), "a world closed on the way knows where it ends: " + saved);
        } finally {
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, server);
            sleeping.set(usual, server);
            // Another time than those on its way ends it.
            level.setDayTime(before + 240000L);
        }
        helper.runAfterDelay(3, () -> {
            boolean ended = !SunCourse.runs(server) && level.getDayTimePerTick() < 0.0F;
            level.setDayTime(before);
            shards.discard();
            RitualGameTests.finish(level, center);
            server.getPlayerList().remove(player);
            server.getPlayerList().remove(other);
            helper.assertTrue(ended, "whoever sets the time has chosen another hour");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "sun_place")
    public static void onlyAGnomonTakesTheSun(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = gnomon(helper, Sign.TURN_2);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = RitualGameTests.player(helper, center);
        long before = level.getDayTime();
        try {
            level.setDayTime(NOON);
            helper.assertTrue(anchor.execute(level, player).messageKey().equals(KEY + "here"), "it is noon already");
            level.setBlockAndUpdate(center.offset(0, 4, -4), Blocks.GLASS.defaultBlockState());
            helper.assertTrue(anchor.execute(level, player).messageKey().equals(KEY + "incomplete"), "a roof keeps the sun away");
            RitualGameTests.clearAround(level, center);
            helper.assertTrue(anchor.execute(level, player).messageKey().equals(KEY + "needs_gnomon") && !SunCourse.runs(level.getServer()), "a line alone does nothing");
        } finally {
            level.setDayTime(before);
            RitualGameTests.finish(level, center);
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    private static RuneAnchorBlockEntity gnomon(GameTestHelper helper, Sign hour) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        Spot north = new Spot(0.0D, -2.0D);
        Spot south = new Spot(0.0D, 2.0D);
        ChalkDrawing line = ChalkDrawing.EMPTY.line(north, south, false).drawing().mark(new Mark(north, Sign.SUN, 0)).drawing().mark(new Mark(south, hour, 0)).drawing();
        return RitualGameTests.built(helper.getLevel(), new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8),
                StructureGameTests.sample("rituals/eratosthenes_gnomon", "en_us", 0), line);
    }
}
