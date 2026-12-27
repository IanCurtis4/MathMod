package com.mathmod.ritual;

import com.google.gson.JsonObject;
import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.guide.Lessons;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualScene;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.tables.Prices;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Consumer;

/** A drawing that takes blocks out of the ground, with a real Anchor, a barrel under it and Remainder to pay. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BlockHaulGameTests {
    private static final int HEIGHT = 200;
    /** South of the places of the other tests. */
    private static final int SOUTH = 160 * 270;
    private static final int FUNDS = 40;
    private static final Mark ORES = new Mark(Spot.CENTER, Sign.BLOCK, 0, "#c:ores");
    private static final Mark HERE = new Mark(Spot.CENTER, Sign.HERE, 0);
    private static final Mark NETWORK = new Mark(Spot.CENTER, Sign.NETWORK, 0);
    private static final Mark COBBLE = new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:cobblestone");

    private BlockHaulGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aHaulShowsItsBlocksBeforeItTakesThem(GameTestHelper helper) {
        Rig rig = new Rig(helper, 0);
        rig.then(0, () -> {
            List<BlockPos> vein = rig.vein();
            RuneAnchorBlockEntity anchor = rig.anchor;
            rig.says(anchor.execute(rig.level, null), "in_person");
            rig.says(rig.touch(), "look");
            rig.says(rig.touch(), "look");
            rig.beats(3);
            rig.check(!anchor.haul().digs() && rig.left(vein) == 3 && rig.cistern().amount() == FUNDS, "a look costs and changes nothing");
            List<Component> words = anchor.haul().describe(rig.level, anchor);
            for (String line : List.of("found", "price", "to_chest", "warning", "hands")) {
                rig.check(rig.key(words, line) != null, "it says before: " + line + ", " + words);
            }
            rig.check(rig.key(words, "found").getArgs()[1].equals(1) && rig.key(words, "found").getArgs()[2].equals(12L), "only what is in sight, and never what is hidden: " + words);
            RitualScene scene = GreatDrillGameTests.told(rig.level, rig.player, rig.center);
            rig.check(scene.effect().act() == Effect.Act.CARRY && scene.effect().trips().size() == 1 && scene.effect().trips().getFirst().from().equals(vein.getFirst()), "the screen shows the same one: " + scene.effect());
        }).then(GreatDrill.READ + 2, () -> {
            rig.says(rig.touch(), "started");
            rig.beats(1);
            rig.check(rig.anchor.haul().digs() && rig.stored(Items.RAW_IRON) == 1, "the second touch takes it: " + rig.stored(Items.RAW_IRON));
            rig.check(rig.level.getBlockState(rig.center).getValue(RuneAnchorBlock.LIT), "and the Anchor shines");
            rig.check(GreatDrillGameTests.told(rig.level, rig.player, rig.center).gauges().stream().anyMatch(gauge -> gauge.kind() == Gauge.Kind.TAKEN && gauge.value().equals("1")), "the screen counts them");
            rig.says(rig.touch(), "stopped");
            rig.beats(5);
            rig.check(rig.stored(Items.RAW_IRON) == 1, "one more touch stops it");
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aHaulFollowsAVeinToItsEnd(GameTestHelper helper) {
        Rig rig = new Rig(helper, 1);
        rig.then(0, () -> {
            List<BlockPos> vein = rig.vein();
            BlockPos far = rig.center.offset(0, 0, 13);
            rig.put(far, Blocks.COAL_ORE);
            rig.start();
            rig.untilDone();
            rig.check(rig.left(vein) == 0 && rig.stored(Items.RAW_IRON) == 3, "what comes to light goes too: " + rig.stored(Items.RAW_IRON));
            rig.check(rig.level.getBlockState(far).is(Blocks.COAL_ORE), "not beyond the reach of the circle");
            rig.check(rig.stored(null) == 3 && rig.lying() == 0, "nothing else goes, and nothing lies on the floor");
            rig.check(rig.cistern().amount() == FUNDS - Prices.HAUL_POINTS.count(), "one payment for so few: " + rig.cistern().amount());
            rig.put(vein.getFirst(), Blocks.IRON_ORE);
            rig.start();
            rig.untilDone();
            rig.check(rig.stored(Items.RAW_IRON) == 4 && rig.cistern().amount() == FUNDS - Prices.HAUL_POINTS.count(), "what was paid counts the next time too");
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aHaulPutsStoneInTheirPlace(GameTestHelper helper) {
        Rig rig = new Rig(helper, 2);
        rig.then(0, () -> {
            List<BlockPos> vein = rig.vein();
            BlockPos coal = rig.center.offset(-7, 1, 0);
            BlockPos gold = rig.center.offset(-7, 1, 3);
            rig.put(coal, Blocks.COAL_ORE);
            rig.put(gold, Blocks.GOLD_ORE);
            rig.anchor.setDrawing(lines(ORES, HERE, COBBLE, ORES));
            List<Component> words = rig.anchor.haul().describe(rig.level, rig.anchor);
            rig.check(rig.key(words, "filling") != null && rig.key(words, "filling").getArgs()[2].equals(3L) && rig.key(words, "filling").getArgs()[3].equals(0) && rig.key(words, "warning_filling") != null, "it says what it needs: " + words);
            rig.barrel().setItem(5, new ItemStack(Items.COBBLESTONE, 2));
            rig.start();
            rig.beats(1);
            rig.check(rig.count(Blocks.COBBLESTONE, List.of(vein.getFirst(), coal, gold)) == 2 && rig.stored(Items.COBBLESTONE) == 0, "one stone for each");
            rig.check(rig.waits().equals("ritual.mathmod.dig.waits_filler") && rig.stored(null) == 2, "without stone it leaves no hole, and waits: " + rig.waits());
            rig.barrel().setItem(5, new ItemStack(Items.COBBLESTONE, 10));
            rig.untilDone();
            rig.check(rig.count(Blocks.COBBLESTONE, List.of(vein.getFirst(), coal, gold)) == 3 && rig.left(vein) == 2, "with stone in front nothing more comes to light");
            rig.check(rig.stored(Items.COBBLESTONE) == 9 && rig.cistern().amount() == FUNDS - Prices.HAUL_FILLING_POINTS.count(), "and that has its own price: " + rig.cistern().amount());

            rig.anchor.setDrawing(lines(ORES, HERE, new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:apple"), ORES));
            rig.says(rig.touch(), "no_filling");
            rig.anchor.setDrawing(lines(ORES, HERE, new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:chest"), ORES));
            rig.says(rig.touch(), "no_filling");
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aHaulWaitsForItsChestAndForRoom(GameTestHelper helper) {
        Rig rig = new Rig(helper, 3);
        rig.then(0, () -> {
            List<BlockPos> vein = rig.vein();
            for (int slot = 0; slot < rig.barrel().getContainerSize(); slot++) {
                rig.barrel().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            rig.start();
            rig.beats(1);
            rig.check(rig.left(vein) == 3 && rig.waits().equals("ritual.mathmod.dig.waits_all_full") && !rig.anchor.haul().shines(), "it waits for room: " + rig.waits());
            rig.barrel().clearContent();
            rig.beats(6);
            rig.check(rig.left(vein) < 3 && rig.stored(Items.RAW_IRON) > 0, "and goes on");
            rig.check(rig.anchor.haul().digs(), "there is more to take");
            rig.barrel().clearContent();
            rig.put(rig.center.below(), Blocks.STONE);
            rig.put(vein.getFirst(), Blocks.IRON_ORE);
            rig.put(rig.center.offset(-7, 1, 0), Blocks.COAL_ORE);
            rig.beats(3);
            rig.check(rig.level.getBlockState(rig.center.offset(-7, 1, 0)).is(Blocks.COAL_ORE) && rig.lying() == 0, "without a chest nothing goes");
            rig.anchor.haul().touch(rig.level, rig.anchor, null);
            rig.says(rig.touch(), "needs_chest");
            rig.anchor.setDrawing(lines(ORES, NETWORK, null, null));
            rig.says(rig.touch(), "needs_network");
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aHaulBringsThemToTheNetwork(GameTestHelper helper) {
        Rig rig = new Rig(helper, 4);
        rig.then(0, () -> {
            JsonObject manual = StructureGameTests.sample("rituals/network_center", "en_us", 0);
            // Without its circle, which would end the network before the other Anchor.
            ChalkDrawing taught = Lessons.of("center").steps().getLast().after();
            RuneAnchorBlockEntity center = RitualGameTests.built(rig.level, rig.center, manual, new ChalkDrawing(taught.strokes().stream().filter(Stroke.Line.class::isInstance).toList(), taught.marks()));
            RitualGameTests.hold(rig.level, rig.center, Items.QUARTZ);
            rig.put(rig.center.below(), Blocks.BARREL);
            rig.put(rig.center.below(2), ModBlocks.REMAINDER_CISTERN.get());
            rig.cistern().add(FUNDS);
            ProgramExecutionResult lit = center.execute(rig.level);
            rig.check(lit.success(), "the Center must light: " + lit);
            center.center().beat(rig.level, rig.center, center.network());

            BlockPos at = rig.center.offset(0, 0, 7);
            rig.put(at.below(), Blocks.STONE);
            rig.put(at, ModBlocks.RUNE_ANCHOR.get());
            rig.put(at.east(), ModBlocks.REMAINDER_CISTERN.get());
            ((RemainderCisternBlockEntity) rig.level.getBlockEntity(at.east())).add(5);
            RuneAnchorBlockEntity haul = (RuneAnchorBlockEntity) rig.level.getBlockEntity(at);
            haul.setDrawing(lines(ORES, NETWORK, null, null));
            rig.put(at.offset(4, 1, 0), Blocks.IRON_ORE);
            rig.anchor = haul;
            rig.start();
            rig.beats(1);
            rig.check(rig.stored(Items.RAW_IRON) == 1, "it is in the barrel of the Center: " + rig.stored(null) + ", " + rig.waits());
            rig.check(center.center().lit() && NetworkCenters.of(rig.level, at).isPresent(), "and the network goes on");
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aHaulLeavesWhatMayNotGo(GameTestHelper helper) {
        Rig rig = new Rig(helper, 5);
        rig.then(0, () -> {
            BlockPos chest = rig.center.offset(6, 1, 0);
            rig.put(chest, Blocks.CHEST);
            ((Container) rig.level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.DIAMOND, 3));
            rig.anchor.setDrawing(lines(new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:chest"), HERE, null, null));
            rig.start();
            rig.untilDone();
            rig.check(rig.level.getBlockEntity(chest) instanceof Container kept && kept.countItem(Items.DIAMOND) == 3 && rig.stored(null) == 0 && rig.cistern().amount() == FUNDS, "a chest stays, with what is in it, and costs nothing");

            List<BlockPos> ores = List.of(rig.center.offset(-7, 1, 0), rig.center.offset(-7, 1, 2), rig.center.offset(-7, 1, 4));
            ores.forEach(pos -> rig.put(pos, Blocks.COAL_ORE));
            rig.anchor.setDrawing(lines(ORES, HERE, null, null));
            Consumer<BlockEvent.BreakEvent> claim = event -> event.setCanceled(event.getPos().equals(ores.get(1)));
            NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, claim);
            try {
                rig.start();
                rig.untilDone();
            } finally {
                NeoForge.EVENT_BUS.unregister(claim);
            }
            rig.check(rig.count(Blocks.COAL_ORE, ores) == 1 && rig.stored(Items.COAL) >= 2, "it goes around a protected place, and does not try it for ever");

            // The whole floor is of these, and the drawing lies on some of them.
            rig.anchor.setDrawing(lines(new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:stone_bricks"), HERE, null, null));
            rig.start();
            rig.untilDone();
            rig.check(rig.level.getBlockState(rig.center.offset(0, -1, -2)).is(Blocks.STONE_BRICKS) && rig.level.getBlockState(rig.center.offset(-2, -1, -2)).is(Blocks.STONE_BRICKS), "its own drawing stays");
            rig.check(rig.level.isEmptyBlock(rig.center.offset(5, -1, 5)) && rig.stored(Items.STONE_BRICKS) > 50, "the rest of the floor goes: " + rig.stored(Items.STONE_BRICKS));
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aHaulStopsWithItsDrawing(GameTestHelper helper) {
        Rig rig = new Rig(helper, 6);
        rig.then(0, () -> {
            RitualGameTests.off(RitualSwitch.BLOCK_HAUL, () -> RitualGameTests.refused(helper, rig.anchor, rig.player, RitualSwitch.BLOCK_HAUL));
            rig.says(rig.touch(), "none");
            List<BlockPos> vein = rig.vein();
            rig.start();
            RitualGameTests.off(RitualSwitch.BLOCK_HAUL, () -> {
                rig.beats(3);
                rig.check(rig.left(vein) == 3 && rig.anchor.haul().digs() && !rig.anchor.haul().shines(), "turned off, it stands still");
            });
            rig.beats(1);
            rig.check(rig.left(vein) == 2, "and goes on");
            rig.anchor.setDrawing(lines(new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:stone"), HERE, null, null));
            rig.beats(1);
            rig.check(!rig.anchor.haul().digs() && rig.left(vein) == 2 && rig.stored(Items.COBBLESTONE) == 0, "nobody was shown the new drawing, so it does not begin with it");
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aHaulWaitsForWhoStartedItAndIsSaved(GameTestHelper helper) {
        Rig rig = new Rig(helper, 7);
        rig.then(0, () -> {
            List<BlockPos> vein = rig.vein();
            rig.start();
            rig.beats(1);
            rig.check(rig.left(vein) == 2, "it began");
            CompoundTag saved = rig.anchor.saveWithoutMetadata(rig.level.registryAccess());
            rig.level.removeBlock(rig.center, false);
            rig.put(rig.center, ModBlocks.RUNE_ANCHOR.get());
            rig.anchor = (RuneAnchorBlockEntity) rig.level.getBlockEntity(rig.center);
            rig.anchor.loadWithComponents(saved, rig.level.registryAccess());
            rig.check(rig.anchor.haul().digs() && rig.anchor.haul().dig().taken() == 1, "it remembers");
            rig.player.setServerLevel(rig.level.getServer().getLevel(Level.NETHER));
            rig.beats(3);
            rig.check(rig.left(vein) == 2 && rig.anchor.haul().digs() && !rig.anchor.haul().shines(), "without who started it, it stands still");
            rig.player.setServerLevel(rig.level);
            rig.untilDone();
            rig.check(rig.left(vein) == 0 && rig.stored(Items.RAW_IRON) == 3 && rig.cistern().amount() == FUNDS - Prices.HAUL_POINTS.count(), "and goes on without another payment: " + rig.stored(Items.RAW_IRON));
        }).done();
    }

    /** One or two lines inside of a circle that reaches 12 blocks. */
    private static ChalkDrawing lines(Mark what, Mark where, Mark filler, Mark place) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -3.0D), false).drawing().line(new Spot(-2.0D, -2.0D), new Spot(2.0D, -2.0D), false).drawing();
        drawing = put(put(drawing, new Spot(-2.0D, -2.0D), what), new Spot(2.0D, -2.0D), where);
        return filler == null ? drawing : put(put(drawing.line(new Spot(-2.0D, 2.0D), new Spot(2.0D, 2.0D), false).drawing(), new Spot(-2.0D, 2.0D), filler), new Spot(2.0D, 2.0D), place);
    }

    private static ChalkDrawing put(ChalkDrawing drawing, Spot spot, Mark mark) {
        ChalkDrawing.Drawn drawn = drawing.mark(new Mark(spot, mark.sign(), mark.dots(), mark.matter()));
        if (drawn.problem() != null) {
            throw new IllegalStateException(mark + " at " + spot + ": " + drawn.problem());
        }
        return drawn.drawing();
    }

    /** An Anchor on a floor of its own, that takes ores to the barrel under it. */
    private static final class Rig {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final BlockPos center;
        private final GameTestSequence steps;
        private ServerPlayer player;
        private RuneAnchorBlockEntity anchor;

        private Rig(GameTestHelper helper, int number) {
            this.helper = helper;
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, ((origin.getZ() + SOUTH + 160 * number) & ~15) + 8);
            hold(true);
            steps = helper.startSequence()
                    .thenWaitUntil(() -> chunks().forEach(chunk -> helper.assertTrue(level.isPositionEntityTicking(chunk.getMiddleBlockPosition(HEIGHT)), "the chunks are still loading")))
                    .thenExecute(() -> {
                        BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5)).forEach(pos -> put(pos, Blocks.STONE_BRICKS));
                        put(center, ModBlocks.RUNE_ANCHOR.get());
                        put(center.below(), Blocks.BARREL);
                        put(center.below(2), ModBlocks.REMAINDER_CISTERN.get());
                        cistern().add(FUNDS);
                        anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
                        anchor.setDrawing(lines(ORES, HERE, null, null));
                        player = RitualGameTests.player(helper, center);
                        player.setNoGravity(true);
                    });
        }

        private List<ChunkPos> chunks() {
            return ChunkPos.rangeClosed(new ChunkPos(center), 1).toList();
        }

        private void hold(boolean loaded) {
            chunks().forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, loaded));
        }

        private Rig then(int ticks, Runnable next) {
            steps.thenExecuteAfter(ticks, next);
            return this;
        }

        private void done() {
            steps.thenExecute(() -> {
                BlockPos.betweenClosed(center.offset(-14, -4, -14), center.offset(14, 6, 14)).forEach(pos -> {
                    Clearable.tryClear(level.getBlockEntity(pos));
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                });
                RitualGameTests.finish(level, center, player);
                level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(24.0D)).forEach(ItemEntity::discard);
                hold(false);
            }).thenSucceed();
        }

        private void put(BlockPos pos, Block block) {
            level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }

        /** Three ores in a row inside of stone. Only the first one can be seen. */
        private List<BlockPos> vein() {
            BlockPos first = center.offset(6, 1, 0);
            BlockPos.betweenClosed(first.offset(0, -1, -1), first.offset(3, 1, 1)).forEach(pos -> put(pos, Blocks.STONE));
            List<BlockPos> vein = List.of(first, first.east(), first.east(2));
            vein.forEach(pos -> put(pos, Blocks.IRON_ORE));
            return vein;
        }

        private int left(List<BlockPos> vein) {
            return count(Blocks.IRON_ORE, vein);
        }

        private int count(Block block, List<BlockPos> places) {
            return (int) places.stream().filter(pos -> level.getBlockState(pos).is(block)).count();
        }

        private Container barrel() {
            return (Container) level.getBlockEntity(center.below());
        }

        private RemainderCisternBlockEntity cistern() {
            return (RemainderCisternBlockEntity) level.getBlockEntity(center.below(2));
        }

        /** @param item {@code null} for all */
        private int stored(Item item) {
            int found = 0;
            for (int slot = 0; barrel() != null && slot < barrel().getContainerSize(); slot++) {
                ItemStack stack = barrel().getItem(slot);
                found += item == null || stack.is(item) ? stack.getCount() : 0;
            }
            return found;
        }

        private int lying() {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(24.0D)).size();
        }

        private ProgramExecutionResult touch() {
            return anchor.execute(level, player);
        }

        /** Without the time that a person needs to read. */
        private void start() {
            says(anchor.haul().start(level, anchor, player), "started");
        }

        private void beats(int beats) {
            for (int beat = 0; beat < beats; beat++) {
                anchor.beat(level);
            }
        }

        private void untilDone() {
            for (int beat = 0; beat < 200 && anchor.haul().digs(); beat++) {
                beats(1);
            }
            check(!anchor.haul().digs(), "it comes to its end: " + anchor.haul().line());
        }

        private String waits() {
            return anchor.haul().dig().waits().map(why -> ((TranslatableContents) why.getContents()).getKey()).orElse("");
        }

        private void says(ProgramExecutionResult result, String key) {
            check(result.messageKey().equals(BlockHaul.KEY + key), "it has to say " + key + ": " + result);
        }

        private TranslatableContents key(List<Component> words, String key) {
            return words.stream().map(Component::getContents).filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                    .filter(line -> line.getKey().equals(BlockHaul.KEY + key)).findFirst().orElse(null);
        }

        private void check(boolean right, String why) {
            helper.assertTrue(right, why);
        }
    }
}
