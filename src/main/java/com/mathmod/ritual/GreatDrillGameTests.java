package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.great.Gallery;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatProfile.Drawn;
import com.mathmod.great.GreatVerb;
import com.mathmod.guide.Lessons;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualScene;
import com.mathmod.scene.RitualScenes;
import com.mathmod.tables.BalanceGameTests;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.terrain.LongDig;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/** The drill of Archimedes with a real Anchor that keeps its dig. Every block that goes is in the chest once, whatever happens. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatDrillGameTests {
    private static final String BATCH = "great_drill";
    static final GreatFigure FIGURE = new GreatFigure(new Shape(3, 1), new DrawnPixels.Cell(0, -12), Set.of(0, 1, 2));
    private static final GreatProfile TIP = GreatProfile.tip(true, 8);
    private static final int HEIGHT = 250;
    static final int WHERE_TO = 0;
    static final int PACE = 1;
    static final int WHAT = 2;
    static final int FUNDS = 40;

    private GreatDrillGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1, timeoutTicks = 200)
    public static void aDrillShowsItsWayBeforeItDigs(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        RuneAnchorBlockEntity anchor = rig.anchor;
        rig.level.removeBlock(rig.chest, false);
        anchor.undoArc();
        anchor.setProfile(null);
        said(helper, rig.touch(), "trouble.no_tip");
        anchor.setProfile(new GreatProfile(true, 5));
        said(helper, rig.touch(), "trouble.no_tip");
        anchor.setProfile(TIP);
        TIP.cells().forEach(cell -> put(rig.level, GreatArcs.place(rig.middle, TIP, cell), Blocks.AIR));
        said(helper, rig.touch(), "trouble.tip_blocks");
        TIP.cells(Drawn.SECOND).forEach(cell -> put(rig.level, GreatArcs.place(rig.middle, TIP, cell), Blocks.STONE_BRICKS));
        said(helper, rig.touch(), "trouble.tip_chalk");
        helper.assertTrue(GreatArcs.fuse(rig.level, anchor, Drawn.SECOND, rig.player), "one arm is enough");
        said(helper, rig.touch(), "drill.needs_chest");
        RuneAnchorBlockEntity store = rig.corner(WHERE_TO, ChalkDrawing.EMPTY);
        said(helper, rig.touch(), "trouble.no_start");
        store.setDrawing(drawing("center"));
        put(rig.level, rig.chest, Blocks.BARREL);
        List<BlockPos> rock = rig.rock(0, 30);

        helper.assertTrue(anchor.execute(rig.level, null).messageKey().endsWith("drill.in_person"), "no trigger starts it");
        said(helper, rig.touch(), "drill.look");
        said(helper, rig.touch(), "drill.look");
        rig.beats(3);
        helper.assertTrue(!anchor.drill().digs() && rig.gone(rock) == 0 && rig.cistern().amount() == FUNDS, "a look costs and changes nothing");
        Gallery gallery = rig.gallery();
        helper.assertTrue(gallery.reach() == 48.0D && gallery.step() == 8.0D && gallery.from() == 0.0D, "the arm says the Step and where it starts: " + gallery);
        List<Component> words = anchor.drill().describe(rig.level, anchor);
        for (String line : List.of("way", "blocks", "price", "to_chest", "warning", "hands")) {
            helper.assertTrue(key(words, line) != null, "it says before: " + line + ", " + words);
        }
        helper.assertTrue(key(words, "blocks").getArgs()[0].equals(rig.places.size()) && key(words, "price").getArgs()[0].equals(Math.ceilDiv(rig.places.size(), 64)), "with the numbers: " + words);
        RitualScene told = told(rig.level, rig.player, rig.middle);
        helper.assertTrue(told.great().orElseThrow().profile().orElseThrow().equals(TIP.with(Drawn.SECOND)) && told.words().stream().anyMatch(line -> line.toString().contains("drill.warning")), "the screen has them too");
        helper.assertTrue(GreatFigures.read(rig.level, rig.middle, FIGURE).verb().orElseThrow() == GreatVerb.DRILL, "a triangle is a drill");

        helper.runAfterDelay(GreatDrill.READ + 2, () -> {
            said(helper, rig.touch(), "drill.started");
            rig.beats(1);
            helper.assertTrue(anchor.drill().digs() && rig.gone(rock) >= Ranges.DRILL_PACE.count() && anchor.drill().signal() == 1, "the second touch digs: " + rig.gone(rock));
            helper.assertTrue(rig.level.getBlockState(rig.middle).getValue(RuneAnchorBlock.LIT), "and the Anchor shines");
            helper.assertTrue(told(rig.level, rig.player, rig.middle).gauges().stream().anyMatch(gauge -> gauge.spot().same(Spot.CENTER) && gauge.kind() == Gauge.Kind.BUILT), "the screen tells how far it is");
            said(helper, rig.touch(), "drill.stopped");
            int gone = rig.gone(rock);
            rig.beats(3);
            helper.assertTrue(rig.gone(rock) == gone && rig.stored(Items.COBBLESTONE) == gone, "one more stops it at once");
            rig.close();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theDrillAsksForWhatItTells(GameTestHelper helper) {
        BalanceGameTests.with("'archimedes_drill':{'blocks_per_payment':10,'points_per_payment':3}", "'drills':{}", () ->
                helper.assertTrue(DrillPlan.price(101) == 33 && DrillPlan.payment().points() == 3, "eleven payments of three: " + DrillPlan.price(101)));
        helper.assertTrue(DrillPlan.price(101) == 2 && DrillPlan.payment().points() == 1, "as before without the pack");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 2, timeoutTicks = 200)
    public static void aDrillGoesAroundWhatIsNotSimple(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        List<BlockPos> rock = rig.rock(0, 200);
        put(rig.level, rock.get(20), Blocks.CHEST);
        ((Container) rig.level.getBlockEntity(rock.get(20))).setItem(0, new ItemStack(Items.DIAMOND, 9));
        put(rig.level, rock.get(40), Blocks.WATER);
        put(rig.level, rock.get(60), Blocks.OBSIDIAN);
        put(rig.level, rock.get(80), Blocks.OAK_PLANKS);
        put(rig.level, rock.get(100), Blocks.DEEPSLATE_DIAMOND_ORE);
        rig.start();
        rig.untilDone(helper);
        LongDig dig = rig.anchor.drill().dig();
        helper.assertTrue(!dig.digs() && rig.gone(rock) == 197, "it goes the whole way: " + rig.gone(rock) + ", " + dig.waits());
        helper.assertTrue(rig.stored(Items.COBBLESTONE) == 195 && rig.stored(Items.OAK_PLANKS) == 1 && rig.stored(Items.DIAMOND) == 1, "also through a wall that somebody built");
        helper.assertTrue(((Container) rig.level.getBlockEntity(rock.get(20))).getItem(0).getCount() == 9 && rig.level.getBlockState(rock.get(60)).is(Blocks.OBSIDIAN), "a chest and obsidian stay");
        helper.assertTrue(rig.cistern().amount() == FUNDS - 4 && rig.floor() == 0, "one unit for each 64 blocks: " + rig.cistern().amount());
        helper.assertTrue(rig.level.getBlockState(rig.middle.below().east(12)).isAir() || rig.level.getBlockState(rig.middle.below()).is(Blocks.STONE), "the floor of the figure stays");
        rig.close();
        helper.succeed();
    }

    /** The chunks are written and read as the game does it, and everything in them is put back from there. */
    @GameTest(template = "empty", batch = BATCH + 3, timeoutTicks = 200)
    public static void aDrillGoesOnAfterItsChunksAreSavedAndLoaded(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        List<BlockPos> rock = rig.rock(0, 300);
        rig.start();
        for (int part = 1; part <= 3; part++) {
            rig.beats(4);
            int gone = rig.gone(rock);
            int paid = rig.cistern().amount();
            helper.assertTrue(gone == part * 64 && rig.stored(Items.COBBLESTONE) == gone, "each one is in the chest: " + gone + ", " + rig.stored(Items.COBBLESTONE));
            RuneAnchorBlockEntity before = rig.anchor;
            rig.saveAndLoad();
            helper.assertTrue(rig.anchor != before && rig.anchor.drill().digs() && rig.anchor.drill().dig().taken() == gone, "the new Anchor knows where it was: " + rig.anchor.drill().dig().taken());
            helper.assertTrue(rig.gone(rock) == gone && rig.stored(Items.COBBLESTONE) == gone && rig.cistern().amount() == paid, "and the world is as before");
        }
        rig.untilDone(helper);
        helper.assertTrue(rig.gone(rock) == 300 && rig.stored(Items.COBBLESTONE) == 300 && rig.cistern().amount() == FUNDS - 5 && rig.floor() == 0,
                "nothing twice, lost or paid twice: " + rig.stored(Items.COBBLESTONE) + ", " + rig.cistern().amount() + rig.lying());
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 4, timeoutTicks = 200)
    public static void aDrillWaitsForItsChestAndForRemainder(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        List<BlockPos> rock = rig.rock(0, 150);
        Container barrel = rig.container();
        IntStream.range(0, barrel.getContainerSize()).forEach(slot -> barrel.setItem(slot, new ItemStack(Items.DIRT, 64)));
        barrel.setItem(0, new ItemStack(Items.COBBLESTONE, 54));
        rig.start();
        rig.beats(2);
        helper.assertTrue(rig.gone(rock) == 10 && rig.waits().endsWith("dig.waits_full"), "a full chest stops it: " + rig.gone(rock) + ", " + rig.waits());
        barrel.clearContent();
        rig.beats(Prices.ARCHIMEDES_BLOCKS.count() / Ranges.DRILL_PACE.count() + 2);
        int before = rig.gone(rock) - 10;
        helper.assertTrue(before > 0 && rig.stored(Items.COBBLESTONE) == before, "with room it goes on: " + before);

        rig.level.destroyBlock(rig.chest, false);
        rig.level.getEntitiesOfClass(ItemEntity.class, new AABB(rig.middle).inflate(30.0D)).forEach(ItemEntity::discard);
        rig.beats(2);
        int gone = rig.gone(rock);
        helper.assertTrue(rig.anchor.drill().digs() && rig.waits().endsWith("dig.waits_chest"), "without a chest it waits: " + rig.waits());
        rig.saveAndLoad();
        rig.beats(2);
        helper.assertTrue(rig.anchor.drill().digs() && rig.waits().endsWith("dig.waits_chest") && rig.gone(rock) == gone, "also after the world is loaded again");
        // On another side of the Anchor, and of another kind.
        BlockPos other = rig.chest.below().north();
        put(rig.level, other, Blocks.CHEST);
        rig.cistern().take(rig.cistern().amount());
        rig.beats(20);
        helper.assertTrue(rig.waits().endsWith("missing_payment") && rig.gone(rock) == 64, "what was paid is dug, and then it waits: " + rig.gone(rock) + ", " + rig.waits());
        rig.cistern().add(2);
        rig.untilDone(helper);
        int second = ((Container) rig.level.getBlockEntity(other)).countItem(Items.COBBLESTONE);
        helper.assertTrue(rig.gone(rock) == 150 && second == 150 - gone && rig.cistern().amount() == 0 && rig.floor() == 0, "the new chest has all the others: " + second + rig.lying());
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 5, timeoutTicks = 200)
    public static void aBrokenFigureOrTipStopsTheDrill(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        List<BlockPos> rock = rig.rock(0, 120);
        rig.start();
        rig.beats(2);
        rig.level.destroyBlock(GreatArcs.place(rig.middle, TIP, new GreatProfile.Cell(3, 2)), false);
        rig.beats(3);
        helper.assertTrue(!rig.anchor.drill().digs() && rig.gone(rock) == 32 && !rig.level.getBlockState(rig.middle).getValue(RuneAnchorBlock.LIT), "without its tip it stops: " + rig.gone(rock));
        rig.raise();
        rig.start();
        rig.beats(2);
        helper.assertTrue(rig.gone(rock) == 64 && rig.anchor.drill().dig().taken() == 64, "and goes on from there");
        rig.anchor.setGreat(FIGURE.without(1));
        rig.beats(2);
        helper.assertTrue(!rig.anchor.drill().digs() && rig.gone(rock) == 64, "a side that is gone stops it too");
        rig.anchor.setGreat(FIGURE);
        rig.start();
        rig.level.removeBlock(GreatFigures.place(rig.middle, FIGURE, WHERE_TO), false);
        rig.beats(2);
        helper.assertTrue(!rig.anchor.drill().digs() && rig.gone(rock) == 64 && rig.stored(Items.COBBLESTONE) == 64, "and so does a corner");
        rig.corner(WHERE_TO, drawing("center"));
        put(rig.level, rig.chest, Blocks.BARREL);
        rig.start();
        rig.untilDone(helper);
        helper.assertTrue(rig.gone(rock) == 120 && rig.cistern().amount() == FUNDS - 2, "nothing is paid twice: " + rig.cistern().amount());
        rig.start();
        rig.anchor.setGreat(null);
        helper.assertTrue(!rig.anchor.drill().digs(), "without a figure there is no drill");
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 6, timeoutTicks = 200)
    public static void aDrillStopsBeforeWhatIsProtected(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        List<BlockPos> rock = rig.rock(0, 60);
        Consumer<BlockEvent.BreakEvent> claim = event -> event.setCanceled(event.getPos().equals(rock.get(25)));
        NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, claim);
        try {
            rig.start();
            rig.beats(4);
            helper.assertTrue(!rig.anchor.drill().digs() && rig.gone(rock) == 25 && rig.stored(Items.COBBLESTONE) == 25, "it ends there: " + rig.gone(rock));
            rig.start();
            rig.beats(2);
            helper.assertTrue(!rig.anchor.drill().digs() && rig.gone(rock) == 25, "again and again");
        } finally {
            NeoForge.EVENT_BUS.unregister(claim);
        }
        rig.start();
        rig.untilDone(helper);
        helper.assertTrue(rig.gone(rock) == 60 && rig.stored(Items.COBBLESTONE) == 60, "and goes on when it may");
        rig.close();
        helper.succeed();
    }

    /** One drill beside the other, with galleries that cross. */
    @GameTest(template = "empty", batch = BATCH + 7, timeoutTicks = 200)
    public static void twoDrillsNeverTakeTheSameBlock(GameTestHelper helper) {
        Rig one = new Rig(helper);
        Rig two = new Rig(helper, one.middle.offset(36, 0, 0), one.player);
        Set<BlockPos> rock = new HashSet<>(one.places);
        rock.retainAll(new HashSet<>(two.places));
        // What belongs to one of the two stays free.
        rock.removeIf(pos -> !one.level.isEmptyBlock(pos));
        rock.forEach(pos -> put(one.level, pos, Blocks.STONE));
        helper.assertTrue(rock.size() > 200, "the galleries cross: " + rock.size());
        one.start();
        two.start();
        for (int beat = 0; beat < 400 && (one.anchor.drill().digs() || two.anchor.drill().digs()); beat++) {
            one.beats(1);
            two.beats(1);
        }
        int first = one.stored(Items.COBBLESTONE);
        int second = two.stored(Items.COBBLESTONE);
        helper.assertTrue(first > 0 && second > 0 && first + second == rock.size() && one.gone(rock) == rock.size(), "each block is in one chest: " + first + " and " + second + " of " + rock.size());
        two.close();
        one.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 8, timeoutTicks = 200)
    public static void aDrillWaitsForWhoStartedIt(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        List<BlockPos> rock = rig.rock(0, 60);
        rig.start();
        rig.beats(1);
        ServerPlayer gone = rig.player;
        rig.level.getServer().getPlayerList().remove(gone);
        rig.beats(5);
        helper.assertTrue(rig.anchor.drill().digs() && rig.gone(rock) == 16, "nobody digs in the name of who is not there: " + rig.gone(rock));
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(gone.getGameProfile(), false);
        ServerPlayer back = new ServerPlayer(rig.level.getServer(), rig.level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        rig.level.getServer().getPlayerList().placeNewPlayer(connection, back, cookie);
        back.setGameMode(GameType.SURVIVAL);
        rig.player = back;
        rig.home();
        rig.untilDone(helper);
        helper.assertTrue(rig.gone(rock) == 60 && rig.stored(Items.COBBLESTONE) == 60, "it goes on when they come back: " + rig.gone(rock));
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 9, timeoutTicks = 200)
    public static void aListAndANumberRuleTheDrill(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        RuneAnchorBlockEntity sieve = rig.corner(WHAT, drawing("measure"));
        said(helper, rig.touch(), "drill.needs_sieve");
        ChalkDrawing raw = drawing("list");
        sieve.setDrawing(new ChalkDrawing(raw.strokes(), raw.marks().stream().map(mark -> mark.sign() == Sign.MATTER ? new Mark(mark.spot(), Sign.MATTER, 0, "#c:ores") : mark).toList()));
        // It counts the creatures around it, and there are none.
        RuneAnchorBlockEntity pace = rig.corner(PACE, drawing("measure"));
        rig.measure();
        List<BlockPos> rock = rig.rock(0, 90);
        List.of(3, 30, 31, 70).forEach(index -> put(rig.level, rock.get(index), Blocks.IRON_ORE));
        rig.start();
        helper.assertTrue(key(rig.anchor.drill().describe(rig.level, rig.anchor), "warning_sieve") != null, "the warning is another one: " + rig.anchor.drill().describe(rig.level, rig.anchor));
        rig.beats(5);
        helper.assertTrue(rig.anchor.drill().digs() && rig.anchor.drill().dig().passed() == 0 && !rig.anchor.drill().shines(), "at 0 it rests");
        var pig = net.minecraft.world.entity.EntityType.PIG.create(rig.level);
        pig.setNoAi(true);
        pig.setNoGravity(true);
        pig.moveTo(pace.getBlockPos().getX() + 2.5D, pace.getBlockPos().getY(), pace.getBlockPos().getZ() + 0.5D);
        rig.level.addFreshEntity(pig);
        rig.beats(1);
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 2, "one creature is 1 of 8, which is two blocks a second: " + rig.stored(Items.RAW_IRON) + ", " + rig.anchor.drill().line());
        rig.level.removeBlock(pace.getBlockPos(), false);
        rig.untilDone(helper);
        helper.assertTrue(rig.stored(Items.RAW_IRON) == 4 && rig.gone(rock) == 4 && rig.stored(null) == 4 && rig.cistern().amount() == FUNDS - 1, "only the ore goes, and the stone stays: " + rig.gone(rock));
        pig.discard();
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 10, timeoutTicks = 200)
    public static void aDrillWaitsForAChunkAndFillsAChamber(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Far from all other tests, so that nothing keeps the end of the way loaded.
        BlockPos middle = Rig.middle(helper).offset(0, 0, 640);
        Rig rig = new Rig(helper, middle, RitualGameTests.player(helper, Rig.middle(helper)), false);
        List<BlockPos> far = rig.places.stream().filter(pos -> !level.hasChunkAt(pos)).toList();
        helper.assertTrue(!far.isEmpty(), "some of the way is not loaded");
        RuneAnchorBlockEntity chamber = rig.corner(WHERE_TO, drawing("chamber"));
        GreatProfile box = GreatProfile.box(true, 2, 3);
        chamber.setProfile(box);
        box.cells(Drawn.FIRST).forEach(cell -> put(level, GreatArcs.place(chamber.getBlockPos(), box, cell), Blocks.STONE));
        GreatArcs.fuse(level, chamber, Drawn.FIRST, rig.player);
        BlockPos fuel = chamber.getBlockPos().offset(2, 0, 2);
        put(level, fuel, ModBlocks.REMAINDER_CISTERN.get());
        ((RemainderCisternBlockEntity) level.getBlockEntity(fuel)).add(60);
        ProgramExecutionResult opened = chamber.execute(level, rig.player);
        helper.assertTrue(opened.success(), "the Chamber opens: " + opened);
        put(level, rig.places.getFirst(), Blocks.STONE);
        rig.start();
        for (int beat = 0; beat < 60 && rig.waits().isEmpty(); beat++) {
            rig.beats(1);
        }
        helper.assertTrue(rig.waits().endsWith("execute_terrain_unloaded") && far.stream().noneMatch(level::hasChunkAt), "it waits, and loads nothing: " + rig.waits());
        helper.assertTrue(chamber.items().getStackInSlot(0).is(Items.COBBLESTONE), "what it took is in the Chamber");
        chamber.undoArc();
        rig.close();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH + 21, timeoutTicks = 200)
    public static void aDrillTurnedOffStandsStill(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        RuneAnchorBlockEntity anchor = rig.anchor;
        List<BlockPos> rock = rig.rock(0, 30);
        RitualGameTests.off(RitualSwitch.DRILL, () -> RitualGameTests.refused(helper, anchor, rig.player, RitualSwitch.DRILL));
        said(helper, rig.touch(), "drill.look");
        helper.runAfterDelay(GreatDrill.READ + 2, () -> {
            said(helper, rig.touch(), "drill.started");
            rig.beats(1);
            int gone = rig.gone(rock);
            int left = rig.cistern().amount();
            RitualGameTests.off(RitualSwitch.DRILL, () -> {
                rig.beats(3);
                helper.assertTrue(gone > 0 && rig.gone(rock) == gone && rig.cistern().amount() == left && anchor.drill().digs() && !anchor.drill().shines(), "it stands still, and takes nothing: " + rig.gone(rock));
            });
            rig.beats(1);
            helper.assertTrue(rig.gone(rock) > gone, "and goes on: " + rig.gone(rock));
            RitualGameTests.off(RitualSwitch.DRILL, () -> said(helper, rig.touch(), "drill.stopped"));
            rig.close();
            helper.succeed();
        });
    }

    // ---- helpers

    private static void said(GameTestHelper helper, ProgramExecutionResult result, String key) {
        helper.assertTrue(result.messageKey().equals("great.mathmod." + key), "expected " + key + ", got " + result);
    }

    private static TranslatableContents key(List<Component> words, String key) {
        return words.stream().map(Component::getContents).filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                .filter(line -> line.getKey().equals("great.mathmod.drill." + key)).findFirst().orElse(null);
    }

    static RitualScene told(ServerLevel level, ServerPlayer player, BlockPos pos) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        RitualScene.STREAM_CODEC.encode(buffer, RitualScenes.read(player, pos).orElseThrow());
        return RitualScene.STREAM_CODEC.decode(buffer);
    }

    static ChalkDrawing drawing(String lesson) {
        return Lessons.of(lesson).steps().getLast().after();
    }

    static void put(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** A whole drill in the air: figure, tip, a Center with a barrel on the first corner, and a Cistern. Both great drills are tested with it. */
    static final class Rig {
        final ServerLevel level;
        final BlockPos middle;
        final BlockPos chest;
        private final BlockPos cistern;
        private final GreatProfile tip;
        List<BlockPos> places;
        ServerPlayer player;
        RuneAnchorBlockEntity anchor;

        private Rig(GameTestHelper helper) {
            this(helper, middle(helper), RitualGameTests.player(helper, middle(helper)));
        }

        private Rig(GameTestHelper helper, BlockPos middle, ServerPlayer player) {
            this(helper, middle, player, true);
        }

        private Rig(GameTestHelper helper, BlockPos middle, ServerPlayer player, boolean all) {
            this(helper, middle, player, all, TIP);
        }

        /** @param all true to load the whole way */
        Rig(GameTestHelper helper, BlockPos middle, ServerPlayer player, boolean all, GreatProfile tip) {
            this.tip = tip;
            level = helper.getLevel();
            this.middle = middle;
            this.player = player;
            home();
            load(all ? 52 : 20);
            // What another test left lying is not the drill's.
            level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(52.0D)).forEach(ItemEntity::discard);
            for (int side = 0; side < 3; side++) {
                FIGURE.floor(side).forEach(cell -> put(level, middle.offset(cell.x(), -1, cell.z()), Blocks.STONE));
            }
            put(level, middle.below(), Blocks.STONE);
            put(level, middle, ModBlocks.RUNE_ANCHOR.get());
            anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            anchor.setGreat(FIGURE);
            raise();
            BlockPos store = corner(WHERE_TO, drawing("center")).getBlockPos();
            chest = store.above();
            put(level, chest, Blocks.BARREL);
            cistern = middle.offset(2, 0, 2);
            put(level, cistern, ModBlocks.REMAINDER_CISTERN.get());
            cistern().add(FUNDS);
            measure();
        }

        /** Nothing keeps these chunks, so a test that lets time pass has to ask for them again. */
        void load(int reach) {
            chunks(reach).forEach(pos -> level.getChunk(pos.x, pos.z));
        }

        /** Again after a corner was drawn, because a wide one pushes the way out. */
        void measure() {
            places = gallery().places().stream().map(place -> middle.offset(place.x(), place.y(), place.z())).toList();
        }

        static BlockPos middle(GameTestHelper helper) {
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            return new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        }

        void home() {
            player.setNoGravity(true);
            player.moveTo(middle.getX() + 0.5D, middle.getY() + 1.0D, middle.getZ() - 2.5D);
        }

        List<ChunkPos> chunks(int reach) {
            return ChunkPos.rangeClosed(new ChunkPos(middle.offset(-reach, 0, -reach)), new ChunkPos(middle.offset(reach, 0, reach))).toList();
        }

        void raise() {
            anchor.setProfile(tip);
            tip.cells(Drawn.SECOND).forEach(cell -> put(level, GreatArcs.place(middle, tip, cell), Blocks.STONE_BRICKS));
            GreatArcs.fuse(level, anchor, Drawn.SECOND, player);
        }

        RuneAnchorBlockEntity corner(int corner, ChalkDrawing drawing) {
            BlockPos pos = GreatFigures.place(middle, FIGURE, corner);
            BlockPos.betweenClosed(pos.offset(-5, -1, -5), pos.offset(5, -1, 5)).forEach(floor -> put(level, floor, Blocks.STONE));
            put(level, pos, ModBlocks.RUNE_ANCHOR.get());
            RuneAnchorBlockEntity drawn = (RuneAnchorBlockEntity) level.getBlockEntity(pos);
            drawn.setDrawing(drawing);
            return drawn;
        }

        private Gallery gallery() {
            return GreatFigures.gallery(level, middle, FIGURE, anchor.profile().orElseThrow());
        }

        RemainderCisternBlockEntity cistern() {
            return (RemainderCisternBlockEntity) level.getBlockEntity(cistern);
        }

        Container container() {
            return (Container) level.getBlockEntity(chest);
        }

        /** @param item {@code null} for all */
        int stored(Item item) {
            Container barrel = container();
            return IntStream.range(0, barrel.getContainerSize()).mapToObj(barrel::getItem).filter(stack -> item == null || stack.is(item)).mapToInt(ItemStack::getCount).sum();
        }

        private List<BlockPos> rock(int from, int to) {
            List<BlockPos> rock = places.subList(from, to);
            rock.forEach(pos -> put(level, pos, Blocks.STONE));
            return rock;
        }

        private int gone(Iterable<BlockPos> rock) {
            int gone = 0;
            for (BlockPos pos : rock) {
                gone += level.isEmptyBlock(pos) ? 1 : 0;
            }
            return gone;
        }

        int floor() {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(52.0D)).size();
        }

        /** What lies on the floor, and where, so that a failure tells whose it is. */
        String lying() {
            return ", on the floor: " + level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(52.0D)).stream()
                    .map(item -> item.getItem() + " at " + item.blockPosition().subtract(middle).toShortString() + " for " + item.getAge()).toList();
        }

        ProgramExecutionResult touch() {
            return anchor.execute(level, player);
        }

        /** Without the time that a person needs to read. */
        private void start() {
            ProgramExecutionResult result = anchor.drill().start(level, anchor, player);
            if (!result.success()) {
                throw new IllegalStateException("it does not start: " + result);
            }
        }

        void beats(int beats) {
            IntStream.range(0, beats).forEach(beat -> anchor.beat(level));
        }

        private void untilDone(GameTestHelper helper) {
            for (int beat = 0; beat < 400 && anchor.drill().digs(); beat++) {
                beats(1);
            }
            helper.assertTrue(!anchor.drill().digs(), "it comes to its end: " + anchor.drill().line());
        }

        private String waits() {
            return anchor.drill().dig().waits().map(why -> ((TranslatableContents) why.getContents()).getKey()).orElse("");
        }

        /** Every chunk of the drill goes through bytes, the world around it is emptied, and comes back out of them. */
        void saveAndLoad() {
            Map<ChunkPos, byte[]> saved = new HashMap<>();
            List<ChunkPos> chunks = chunks(52);
            try {
                for (ChunkPos pos : chunks) {
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    NbtIo.write(ChunkSerializer.write(level, level.getChunk(pos.x, pos.z)), new DataOutputStream(bytes));
                    saved.put(pos, bytes.toByteArray());
                }
                empty();
                for (ChunkPos pos : chunks) {
                    CompoundTag tag = NbtIo.read(new DataInputStream(new ByteArrayInputStream(saved.get(pos))));
                    ProtoChunk read = ChunkSerializer.read(level, level.getPoiManager(), new RegionStorageInfo("test", level.dimension(), "chunk"), pos, tag);
                    for (BlockPos place : BlockPos.betweenClosed(pos.getBlockAt(0, middle.getY() - depth(), 0), pos.getBlockAt(15, middle.getY() + 8, 15))) {
                        if (!read.getBlockState(place).isAir()) {
                            level.setBlock(place, read.getBlockState(place), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    }
                    for (Tag entity : tag.getList("block_entities", Tag.TAG_COMPOUND)) {
                        BlockPos place = BlockEntity.getPosFromTag((CompoundTag) entity);
                        if (place.getY() >= middle.getY() - depth()) {
                            level.setBlockEntity(BlockEntity.loadStatic(place, level.getBlockState(place), (CompoundTag) entity, level.registryAccess()));
                        }
                    }
                }
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
            anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        }

        /** Blocks under the Anchor that belong to the test. */
        private int depth() {
            return tip.dives() ? 40 : 1;
        }

        private void empty() {
            List<BlockPos> full = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-52, -depth(), -52), middle.offset(52, 8, 52))) {
                if (level.hasChunkAt(pos) && !level.getBlockState(pos).isAir()) {
                    full.add(pos.immutable());
                }
            }
            // The Anchor goes first, so that it does not hear of what else goes.
            full.sort((left, right) -> Boolean.compare(right.equals(middle), left.equals(middle)));
            full.forEach(pos -> {
                Clearable.tryClear(level.getBlockEntity(pos));
                put(level, pos, Blocks.AIR);
            });
        }

        void close() {
            empty();
            level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(52.0D)).forEach(ItemEntity::discard);
            RitualGameTests.finish(level, middle, player);
        }
    }
}
