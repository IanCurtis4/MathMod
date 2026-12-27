package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.great.Descent;
import com.mathmod.great.Descent.Column;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatProfile.Drawn;
import com.mathmod.great.GreatVerb;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.ritual.GreatDescent.State;
import com.mathmod.ritual.GreatDrillGameTests.Rig;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualScene;
import com.mathmod.tables.BalanceGameTests;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/** The drill of Riemann with a real Anchor that keeps the bet. Before it comes back the world is as it was, whatever happens. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatDescentGameTests {
    private static final String BATCH = "great_descent";
    private static final GreatProfile POLE = GreatProfile.pole(true);

    private GreatDescentGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1, timeoutTicks = 200)
    public static void aPoleMakesAnotherDrillOfATriangle(GameTestHelper helper) {
        Rig rig = rig(helper);
        RuneAnchorBlockEntity anchor = rig.anchor;
        helper.assertTrue(verb(rig) == GreatVerb.DESCENT && anchor.isDescent(), "with a pole it goes down");
        anchor.undoArc();
        helper.assertTrue(verb(rig) == GreatVerb.DESCENT, "its guide says so already");
        POLE.cells().forEach(cell -> put(rig, GreatArcs.place(rig.middle, POLE, cell), Blocks.AIR));
        said(helper, rig.touch(), "trouble.tip_blocks");
        for (GreatProfile other : new GreatProfile[]{null, GreatProfile.tip(true, 8), new GreatProfile(true, 5)}) {
            anchor.setProfile(other);
            helper.assertTrue(verb(rig) == GreatVerb.DRILL && !anchor.isDescent(), "every other triangle is what it was: " + other);
        }
        anchor.setProfile(null);
        said(helper, rig.touch(), "trouble.no_tip");
        rig.raise();
        List<BlockPos> ore = ore(rig, 0, 5, Blocks.IRON_ORE);
        helper.assertTrue(anchor.execute(rig.level, null).messageKey().endsWith("drill.in_person"), "no trigger bets");
        said(helper, rig.touch(), "descent.look");
        said(helper, rig.touch(), "descent.look");
        rig.beats(3);
        helper.assertTrue(!descent(rig).active() && !anchor.drill().digs() && stands(rig, ore) == 5 && rig.cistern().amount() == GreatDrillGameTests.FUNDS, "a look costs and changes nothing");
        List<Component> words = descent(rig).describe(rig.level, anchor);
        for (String line : List.of("descent.way", "descent.takes", "descent.price", "drill.to_chest", "descent.risk", "descent.warning", "descent.hands")) {
            helper.assertTrue(key(words, line) != null, "it says before: " + line + ", " + words);
        }
        helper.assertTrue(List.of(key(words, "descent.price").getArgs()).equals(List.of(32, 64, 128, 2)), "twice as much for each sheet: " + words);
        RitualScene told = GreatDrillGameTests.told(rig.level, rig.player, rig.middle);
        helper.assertTrue(told.great().orElseThrow().profile().orElseThrow().dives() && told.words().stream().anyMatch(line -> line.toString().contains("descent.risk")), "the screen has them too");

        helper.runAfterDelay(GreatDrill.READ + 2, () -> {
            rig.load(52);
            said(helper, rig.touch(), "descent.started");
            rig.beats(3);
            helper.assertTrue(descent(rig).state() == State.SINKS && descent(rig).signal() == 1 && rig.level.getBlockState(rig.middle).getValue(RuneAnchorBlock.LIT), "the second touch bets");
            helper.assertTrue(GreatDrillGameTests.told(rig.level, rig.player, rig.middle).gauges().stream().anyMatch(gauge -> gauge.spot().same(Spot.CENTER) && gauge.kind() == Gauge.Kind.BUILT), "the screen tells how far it is");
            said(helper, rig.touch(), "descent.give_up");
            helper.assertTrue(descent(rig).active(), "one touch by mistake loses nothing");
            helper.runAfterDelay(GreatDrill.READ + 2, () -> {
                rig.load(52);
                said(helper, rig.touch(), "descent.given_up");
                helper.assertTrue(!descent(rig).active() && stands(rig, ore) == 5 && rig.stored(null) == 0, "the second one gives up, and the world is as before");
                rig.close();
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = BATCH + 2, timeoutTicks = 200)
    public static void aBetGoesDeeperAndComesBackWithTheOre(GameTestHelper helper) {
        Rig rig = rig(helper);
        List<BlockPos> first = ore(rig, 0, 20, Blocks.IRON_ORE);
        List<BlockPos> second = ore(rig, 1, 30, Blocks.DEEPSLATE_DIAMOND_ORE);
        List<BlockPos> third = ore(rig, 2, 10, Blocks.GOLD_ORE);
        List<BlockPos> plain = List.of(first.get(3).above(), first.get(9).above(), second.get(4).above());
        plain.forEach(pos -> put(rig, pos, Blocks.OAK_PLANKS));
        put(rig, second.get(6).above(), Blocks.CHEST);
        start(rig);
        rig.beats(Ranges.SHEET_SECONDS.count());
        helper.assertTrue(descent(rig).state() == State.WAITS && descent(rig).found().size() == 20 && descent(rig).spent() == 32, "a sheet for 32: " + descent(rig).line() + ", " + descent(rig).spent());
        helper.assertTrue(stands(rig, first) == 20 && rig.stored(null) == 0 && rig.cistern().amount() == GreatDrillGameTests.FUNDS - 32, "and nothing is taken yet");
        said(helper, rig.touch(), "descent.offer_short");
        rig.beats(2);
        rig.cistern().add(64);
        said(helper, rig.touch(), "descent.deeper");
        rig.beats(Ranges.SHEET_SECONDS.count() / 2);
        rig.cistern().add(64);
        rig.beats(Ranges.SHEET_SECONDS.count() / 2);
        helper.assertTrue(descent(rig).state() == State.WAITS && descent(rig).found().size() == 50 && descent(rig).spent() == 96 && descent(rig).signal() == 2, "the next one for 64: " + descent(rig).spent());
        rig.beats(Ranges.DECIDE_SECONDS.count() - 1);
        helper.assertTrue(descent(rig).state() == State.WAITS && stands(rig, first) == 20, "it leaves the time to decide");
        rig.beats(1);
        helper.assertTrue(descent(rig).state() == State.RISES && descent(rig).signal() == 15, "and then comes back by itself");
        int paid = rig.cistern().amount();
        rig.beats(1);
        helper.assertTrue(stands(rig, second) == 14 && stands(rig, first) == 20, "the deepest go first: " + stands(rig, second));
        untilDone(helper, rig);
        helper.assertTrue(stands(rig, first) == 0 && stands(rig, second) == 0 && stands(rig, third) == 10, "all that it found, and nothing deeper");
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 20 && rig.stored(Items.DIAMOND) == 30 && rig.stored(null) == 50 && rig.floor() == 0, "each one is in the chest: " + rig.stored(null));
        helper.assertTrue(plain.stream().allMatch(pos -> rig.level.getBlockState(pos).is(Blocks.OAK_PLANKS)) && rig.level.getBlockState(second.get(6).above()).is(Blocks.CHEST) && rig.cistern().amount() == paid, "no wall goes, and the way back is free");
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 3, timeoutTicks = 200)
    public static void withoutRemainderTheBetIsLost(GameTestHelper helper) {
        Rig rig = rig(helper);
        List<BlockPos> ore = ore(rig, 0, 40, Blocks.IRON_ORE);
        rig.cistern().take(rig.cistern().amount());
        rig.cistern().add(10);
        start(rig);
        rig.beats(2 * Prices.RIEMANN_SECONDS.count() + 5);
        helper.assertTrue(descent(rig).state() == State.SINKS && descent(rig).spent() == 8 && key(List.of(descent(rig).line().orElseThrow()), "descent.state.unpaid") != null, "it warns first: " + descent(rig).line());
        helper.assertTrue(!rig.level.getBlockState(rig.middle).getValue(RuneAnchorBlock.LIT), "and the Anchor is dark");
        rig.cistern().add(6);
        rig.beats(Prices.RIEMANN_SECONDS.count() + 1);
        helper.assertTrue(descent(rig).state() == State.SINKS && descent(rig).spent() == 16, "in time it goes on: " + descent(rig).spent());
        rig.beats(Prices.RIEMANN_SECONDS.count() + Ranges.GRACE_SECONDS.count() + 2);
        helper.assertTrue(!descent(rig).active() && descent(rig).found().isEmpty() && descent(rig).signal() == 0, "without any the bet is lost: " + descent(rig).line());
        rig.beats(5);
        helper.assertTrue(stands(rig, ore) == 40 && rig.stored(null) == 0 && rig.cistern().amount() == 0, "the ore stays, and what was spent is gone");
        rig.cistern().add(64);
        start(rig);
        rig.beats(Ranges.SHEET_SECONDS.count());
        helper.assertTrue(descent(rig).spent() == 32 && descent(rig).found().size() == 40, "another bet begins anew");
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 4, timeoutTicks = 200)
    public static void aBrokenPoleLosesTheBetButNotTheHarvest(GameTestHelper helper) {
        Rig rig = rig(helper);
        List<BlockPos> ore = ore(rig, 0, 40, Blocks.IRON_ORE);
        BlockPos part = GreatArcs.place(rig.middle, POLE, new GreatProfile.Cell(0, 3));
        start(rig);
        rig.beats(20);
        rig.level.destroyBlock(part, false);
        rig.beats(1);
        helper.assertTrue(!descent(rig).active() && stands(rig, ore) == 40, "on the way down all is lost");
        rig.raise();
        rig.cistern().add(64);
        start(rig);
        rig.anchor.setGreat(GreatDrillGameTests.FIGURE.without(1));
        rig.beats(1);
        helper.assertTrue(!descent(rig).active(), "a side does the same");
        rig.anchor.setGreat(GreatDrillGameTests.FIGURE);
        start(rig);
        rig.anchor.setGreat(null);
        helper.assertTrue(!descent(rig).active(), "and so does the end of the figure");
        rig.anchor.setGreat(GreatDrillGameTests.FIGURE);
        rig.raise();
        start(rig);
        rig.beats(Ranges.SHEET_SECONDS.count() + Ranges.DECIDE_SECONDS.count() + 1);
        helper.assertTrue(descent(rig).state() == State.RISES && rig.stored(Items.RAW_IRON) == 16, "it comes back: " + rig.stored(Items.RAW_IRON));
        rig.level.destroyBlock(part, false);
        rig.beats(3);
        helper.assertTrue(descent(rig).state() == State.RISES && !descent(rig).dig().digs() && rig.stored(Items.RAW_IRON) == 16, "on the way back it only stops");
        rig.raise();
        said(helper, rig.touch(), "descent.goes_on");
        rig.beats(1);
        said(helper, rig.touch(), "descent.paused");
        rig.beats(3);
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 32, "a touch stops it too: " + rig.stored(Items.RAW_IRON));
        said(helper, rig.touch(), "descent.goes_on");
        untilDone(helper, rig);
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 40 && stands(rig, ore) == 0, "and nothing is lost: " + rig.stored(Items.RAW_IRON));
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 5, timeoutTicks = 200)
    public static void theWayBackWaitsForItsChest(GameTestHelper helper) {
        Rig rig = rig(helper);
        List<BlockPos> ore = ore(rig, 0, 60, Blocks.IRON_ORE);
        Container barrel = rig.container();
        IntStream.range(0, barrel.getContainerSize()).forEach(slot -> barrel.setItem(slot, new ItemStack(Items.DIRT, 64)));
        barrel.setItem(0, new ItemStack(Items.RAW_IRON, 54));
        start(rig);
        rig.beats(Ranges.SHEET_SECONDS.count() + Ranges.DECIDE_SECONDS.count() + 2);
        helper.assertTrue(stands(rig, ore) == 50 && waits(rig).endsWith("dig.waits_full"), "a full chest stops it: " + stands(rig, ore) + ", " + waits(rig));
        // What was in it is not of the drill.
        barrel.clearContent();
        rig.level.removeBlock(rig.chest, false);
        rig.beats(8);
        helper.assertTrue(waits(rig).endsWith("dig.waits_chest") && stands(rig, ore) == 50, "without a chest it waits: " + waits(rig));
        rig.saveAndLoad();
        rig.beats(2);
        helper.assertTrue(waits(rig).endsWith("dig.waits_chest") && stands(rig, ore) == 50, "also after the world is loaded again: " + waits(rig));
        BlockPos other = rig.chest.below().north();
        put(rig, other, Blocks.CHEST);
        rig.beats(8);
        untilDone(helper, rig);
        helper.assertTrue(((Container) rig.level.getBlockEntity(other)).countItem(Items.RAW_IRON) == 50 && stands(rig, ore) == 0 && rig.floor() == 0, "the new chest has all the others");
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 6, timeoutTicks = 200)
    public static void theWayBackLeavesWhatIsProtected(GameTestHelper helper) {
        Rig rig = rig(helper);
        List<BlockPos> ore = ore(rig, 0, 40, Blocks.IRON_ORE);
        Consumer<BlockEvent.BreakEvent> claim = event -> event.setCanceled(ore.subList(5, 9).contains(event.getPos()));
        NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, claim);
        try {
            start(rig);
            rig.beats(Ranges.SHEET_SECONDS.count() + Ranges.DECIDE_SECONDS.count());
            untilDone(helper, rig);
        } finally {
            NeoForge.EVENT_BUS.unregister(claim);
        }
        helper.assertTrue(stands(rig, ore) == 4 && stands(rig, ore.subList(5, 9)) == 4 && rig.stored(Items.RAW_IRON) == 36, "it goes around: " + stands(rig, ore) + ", " + rig.stored(null));
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 7, timeoutTicks = 200)
    public static void aBetGoesOnAfterItsChunksAreSavedAndLoaded(GameTestHelper helper) {
        Rig rig = rig(helper);
        List<BlockPos> ore = ore(rig, 0, 50, Blocks.IRON_ORE);
        start(rig);
        rig.beats(35);
        int found = descent(rig).found().size();
        int spent = descent(rig).spent();
        RuneAnchorBlockEntity before = rig.anchor;
        rig.saveAndLoad();
        helper.assertTrue(rig.anchor != before && descent(rig).state() == State.SINKS && found > 0 && descent(rig).found().size() == found && descent(rig).spent() == spent, "the new Anchor knows the bet: " + found);
        rig.beats(Ranges.SHEET_SECONDS.count() - 35);
        helper.assertTrue(descent(rig).state() == State.WAITS && descent(rig).found().size() == 50 && descent(rig).spent() == 32, "nothing is paid or found twice: " + descent(rig).found().size() + ", " + descent(rig).spent());
        rig.saveAndLoad();
        helper.assertTrue(descent(rig).state() == State.WAITS, "it still waits for an answer");
        rig.beats(Ranges.DECIDE_SECONDS.count() + 1);
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 16, "and comes back: " + rig.stored(Items.RAW_IRON));
        rig.saveAndLoad();
        helper.assertTrue(descent(rig).state() == State.RISES && descent(rig).dig().taken() == 16, "with what it had");
        untilDone(helper, rig);
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 50 && stands(rig, ore) == 0 && rig.floor() == 0 && rig.cistern().amount() == GreatDrillGameTests.FUNDS - 32, "nothing twice and nothing lost: " + rig.stored(null));
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 8, timeoutTicks = 200)
    public static void twoBetsNeverShareAnOre(GameTestHelper helper) {
        Rig one = rig(helper);
        Rig two = new Rig(helper, one.middle.offset(36, 0, 0), one.player, true, POLE);
        List<BlockPos> ore = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            BlockPos pos = one.middle.offset(18, -9, -20 - i % 20).below(i / 20);
            put(one, pos, Blocks.IRON_ORE);
            ore.add(pos);
        }
        start(one);
        start(two);
        for (int beat = 0; beat < 300 && (descent(one).active() || descent(two).active()); beat++) {
            one.beats(1);
            two.beats(1);
        }
        int first = one.stored(Items.RAW_IRON);
        int second = two.stored(Items.RAW_IRON);
        helper.assertTrue(!descent(one).active() && !descent(two).active() && first > 0 && second > 0 && first + second == 40 && stands(one, ore) == 0, "each ore is in one chest: " + first + " and " + second);
        two.close();
        one.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 9, timeoutTicks = 200)
    public static void aBetWaitsForWhoMadeIt(GameTestHelper helper) {
        Rig rig = rig(helper);
        List<BlockPos> ore = ore(rig, 0, 20, Blocks.IRON_ORE);
        ServerPlayer other = RitualGameTests.player(helper, rig.middle.offset(0, 1, -3));
        start(rig);
        rig.beats(10);
        said(helper, rig.anchor.execute(rig.level, other), "descent.not_yours");
        ServerPlayer gone = rig.player;
        rig.level.getServer().getPlayerList().remove(gone);
        rig.beats(100);
        helper.assertTrue(descent(rig).state() == State.SINKS && descent(rig).spent() == 8, "it stands still while they are away, and costs nothing: " + descent(rig).spent());
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(gone.getGameProfile(), false);
        ServerPlayer back = new ServerPlayer(rig.level.getServer(), rig.level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        rig.level.getServer().getPlayerList().placeNewPlayer(connection, back, cookie);
        back.setGameMode(GameType.SURVIVAL);
        rig.player = back;
        rig.home();
        rig.beats(Ranges.SHEET_SECONDS.count() - 10);
        said(helper, rig.anchor.execute(rig.level, other), "descent.not_yours");
        rig.beats(Ranges.DECIDE_SECONDS.count());
        untilDone(helper, rig);
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 20 && stands(rig, ore) == 0, "and goes on when they come back: " + rig.stored(null));
        rig.level.getServer().getPlayerList().remove(other);
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 10, timeoutTicks = 200)
    public static void aListAndANumberRuleTheBet(GameTestHelper helper) {
        Rig rig = rig(helper);
        RuneAnchorBlockEntity sheets = rig.corner(GreatDrillGameTests.PACE, GreatDrillGameTests.drawing("center"));
        helper.assertTrue(!rig.touch().success(), "a store is no number");
        ChalkDrawing raw = GreatDrillGameTests.drawing("list");
        rig.corner(GreatDrillGameTests.WHAT, new ChalkDrawing(raw.strokes(), raw.marks().stream().map(mark -> mark.sign() == Sign.MATTER ? new Mark(mark.spot(), Sign.MATTER, 0, "minecraft:iron_ore") : mark).toList()));
        // It counts the creatures around it, and there are none.
        sheets.setDrawing(GreatDrillGameTests.drawing("measure"));
        said(helper, rig.touch(), "descent.no_sheets");
        List<Pig> pigs = IntStream.range(0, 2).mapToObj(i -> {
            Pig pig = EntityType.PIG.create(rig.level);
            pig.setNoAi(true);
            pig.setNoGravity(true);
            pig.moveTo(sheets.getBlockPos().getX() + 2.5D, sheets.getBlockPos().getY(), sheets.getBlockPos().getZ() + 0.5D + i);
            rig.level.addFreshEntity(pig);
            return pig;
        }).toList();
        List<BlockPos> iron = ore(rig, 0, 10, Blocks.IRON_ORE);
        iron.addAll(ore(rig, 1, 10, Blocks.IRON_ORE));
        List<BlockPos> gold = iron.stream().map(BlockPos::above).toList();
        gold.forEach(pos -> put(rig, pos, Blocks.GOLD_ORE));
        List<BlockPos> deep = ore(rig, 2, 10, Blocks.IRON_ORE);
        helper.assertTrue(key(descent(rig).describe(rig.level, rig.anchor), "descent.takes_sieve") != null, "it says that a list rules");
        rig.cistern().add(64);
        start(rig);
        rig.beats(Ranges.SHEET_SECONDS.count());
        helper.assertTrue(descent(rig).state() == State.SINKS && descent(rig).sheet() == 1, "the number answers for the player: " + descent(rig).line());
        rig.cistern().add(64);
        rig.beats(Ranges.SHEET_SECONDS.count());
        helper.assertTrue(descent(rig).state() == State.RISES, "two creatures are two sheets: " + descent(rig).line());
        untilDone(helper, rig);
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 20 && rig.stored(null) == 20 && stands(rig, gold) == 20 && stands(rig, deep) == 10, "only what is on the list: " + rig.stored(null));
        pigs.forEach(Pig::discard);
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 11, timeoutTicks = 200)
    public static void aBetNeverPaysForAPlaceThatIsNotLoaded(GameTestHelper helper) {
        // Far from all other tests, so that nothing keeps the end of the way loaded.
        BlockPos middle = Rig.middle(helper).offset(0, 0, 1280);
        Rig rig = new Rig(helper, middle, RitualGameTests.player(helper, Rig.middle(helper)), false, POLE);
        List<BlockPos> far = columns(rig).stream().map(column -> middle.offset(column.x(), 0, column.z())).filter(pos -> !rig.level.hasChunkAt(pos)).toList();
        helper.assertTrue(!far.isEmpty(), "some of the way is not loaded");
        start(rig);
        rig.beats(200);
        helper.assertTrue(descent(rig).state() == State.SINKS && descent(rig).spent() <= 32 && far.stream().noneMatch(rig.level::hasChunkAt), "it waits, and loads nothing: " + descent(rig).line());
        helper.assertTrue(key(List.of(descent(rig).line().orElseThrow()), "descent.state.unloaded") != null, "and says why: " + descent(rig).line());
        rig.close();
        helper.succeed();
    }

    /** A pack that changes the price while somebody bets changes the next bet, not this one. */
    @GameTest(template = "empty", batch = BATCH + 12, timeoutTicks = 200)
    public static void aBetKeepsTheTermsItBeganWith(GameTestHelper helper) {
        Rig rig = rig(helper);
        BalanceGameTests.with("'riemann_drill':{'points_per_payment':2,'times_per_sheet':1}", "'drills':{'decide_seconds':40}", () -> {
            TranslatableContents price = key(descent(rig).describe(rig.level, rig.anchor), "descent.price");
            helper.assertTrue(price.getArgs()[0].equals(16) && price.getArgs()[1].equals(16), "the price of the pack is told: " + List.of(price.getArgs()));
            start(rig);
        });
        rig.beats(Ranges.SHEET_SECONDS.count());
        helper.assertTrue(descent(rig).state() == State.WAITS && descent(rig).spent() == 16, "and taken, with the pack gone: " + descent(rig).spent());
        CompoundTag kept = descent(rig).save();
        rig.saveAndLoad();
        helper.assertTrue(descent(rig).terms().equals(new GreatDescent.Terms(2, 8, 1, 64, 30, 40)), "the disk knows them: " + descent(rig).terms());
        // A world from before packs could change them.
        kept.remove("terms");
        descent(rig).load(kept);
        helper.assertTrue(descent(rig).terms().equals(new GreatDescent.Terms(4, 8, 2, 64, 30, 30)) && descent(rig).price(1) == 64, "an older bet has those of the mod: " + descent(rig).terms());
        rig.close();
        helper.succeed();
    }

    /** What was bet is neither lost nor decided by itself in the meantime. */
    @GameTest(template = "empty", batch = BATCH + 21, timeoutTicks = 200)
    public static void aBetTurnedOffWaits(GameTestHelper helper) {
        Rig rig = rig(helper);
        List<BlockPos> first = ore(rig, 0, 20, Blocks.IRON_ORE);
        RitualGameTests.off(RitualSwitch.DESCENT, () -> RitualGameTests.refused(helper, rig.anchor, rig.player, RitualSwitch.DESCENT));
        start(rig);
        rig.beats(Ranges.SHEET_SECONDS.count());
        helper.assertTrue(descent(rig).state() == State.WAITS, "a sheet is searched: " + descent(rig).line());
        int left = rig.cistern().amount();
        RitualGameTests.off(RitualSwitch.DESCENT, () -> {
            rig.beats(2 * Ranges.DECIDE_SECONDS.count());
            helper.assertTrue(descent(rig).state() == State.WAITS && descent(rig).found().size() == 20 && stands(rig, first) == 20 && rig.cistern().amount() == left && !descent(rig).shines(), "the time to decide stands still: " + descent(rig).line());
        });
        rig.beats(Ranges.DECIDE_SECONDS.count());
        helper.assertTrue(descent(rig).state() == State.RISES, "and then goes on: " + descent(rig).line());
        untilDone(helper, rig);
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 20, "with all that it found: " + rig.stored(Items.RAW_IRON));
        rig.close();
        helper.succeed();
    }

    // ---- helpers

    private static Rig rig(GameTestHelper helper) {
        return new Rig(helper, Rig.middle(helper), RitualGameTests.player(helper, Rig.middle(helper)), true, POLE);
    }

    private static GreatDescent descent(Rig rig) {
        return rig.anchor.descent();
    }

    private static GreatVerb verb(Rig rig) {
        return GreatFigures.read(rig.level, rig.middle, GreatDrillGameTests.FIGURE).verb().orElseThrow();
    }

    private static List<Column> columns(Rig rig) {
        return Descent.of(GreatFigures.gallery(rig.level, rig.middle, GreatDrillGameTests.FIGURE, POLE)).columns();
    }

    /** Ore in a sheet, all around the axis, and never two beside each other. */
    private static List<BlockPos> ore(Rig rig, int sheet, int count, Block block) {
        List<Column> columns = columns(rig).stream().filter(column -> Math.floorMod(column.x(), 3) == 0 && Math.floorMod(column.z(), 3) == 0).toList();
        List<BlockPos> ore = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Column column = columns.get(i * columns.size() / count);
            BlockPos pos = rig.middle.offset(column.x(), column.top(sheet) - 2 - i % 5, column.z());
            put(rig, pos, block);
            ore.add(pos);
        }
        return ore;
    }

    private static int stands(Rig rig, List<BlockPos> blocks) {
        return (int) blocks.stream().filter(pos -> !rig.level.isEmptyBlock(pos)).count();
    }

    private static void put(Rig rig, BlockPos pos, Block block) {
        GreatDrillGameTests.put(rig.level, pos, block);
    }

    /** Without the time that a person needs to read. */
    private static void start(Rig rig) {
        ProgramExecutionResult result = descent(rig).start(rig.level, rig.anchor, rig.player);
        if (!result.success()) {
            throw new IllegalStateException("it does not start: " + result);
        }
    }

    private static void untilDone(GameTestHelper helper, Rig rig) {
        for (int beat = 0; beat < 400 && descent(rig).active(); beat++) {
            rig.beats(1);
        }
        helper.assertTrue(!descent(rig).active(), "it comes to its end: " + descent(rig).line());
    }

    private static String waits(Rig rig) {
        return descent(rig).dig().waits().map(why -> ((TranslatableContents) why.getContents()).getKey()).orElse("");
    }

    private static void said(GameTestHelper helper, ProgramExecutionResult result, String key) {
        helper.assertTrue(result.messageKey().equals("great.mathmod." + key), "expected " + key + ", got " + result);
    }

    private static TranslatableContents key(List<Component> words, String key) {
        return words.stream().map(Component::getContents).filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                .filter(line -> line.getKey().equals("great.mathmod." + key)).findFirst().orElse(null);
    }
}
