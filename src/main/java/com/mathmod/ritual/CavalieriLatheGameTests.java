package com.mathmod.ritual;

import com.mathmod.fold.FoldedMagic;
import com.mathmod.fold.Folding;
import com.google.gson.JsonObject;
import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.program.ProgramCostLine;
import com.mathmod.program.ProgramCosts;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.solid.Node;
import com.mathmod.solid.SolidForm;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.tables.BalanceGameTests;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Cavalieri's Lathes around a real Anchor: which solid they put up, where its blocks come from, and what they wait for. The
 * solids are larger than what other tests leave room for, so that each one stands in a chunk of its own, far away.
 */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CavalieriLatheGameTests {
    private static final String KEY = Ritual.LATHE.key();
    private static final String CIRCLE = "block.mathmod.rune_anchor.circle.";
    private static final String PAGE = "rituals/cavalieri_lathe";
    /** Blocks between two tests. The tests themselves stand within less than that. */
    private static final int FAR = 512;
    private static final int HEIGHT = 100;
    /** Beats after which the Lathe has looked again at what it waited for. */
    private static final int LOOK = 5;
    /** Where the stonecutter and the barrels of the manual stand. */
    private static final BlockPos STONECUTTER = new BlockPos(0, 0, 4);
    private static final BlockPos BARREL = new BlockPos(1, 0, 4);
    /** The solid of the manual with a circle of radius 2, without what would stand in the place of the structure. */
    private static final int DOME = 1130;
    private static final Map<Item, Integer> DOME_BLOCKS = Map.of(Items.DEEPSLATE_BRICKS, 416, Items.GLASS, 208,
            Items.DARK_PRISMARINE, 504, Items.AMETHYST_BLOCK, 2);

    private CavalieriLatheGameTests() {
    }

    @GameTest(template = "empty")
    public static void aDomeGrowsSliceBySlice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(manual("pt_br").equals(manual("en_us")), "the manual must show the same structure in both languages");
        far(helper, 1, center -> {
            RuneAnchorBlockEntity anchor = lathe(level, center, circles(2.0D));
            ServerPlayer player = RitualGameTests.player(helper, center);
            refused(helper, anchor.execute(level, player), KEY + "waits_blocks", "the barrels are empty");
            store(level, center, DOME_BLOCKS);
            refused(helper, anchor.execute(level, player), CIRCLE + "missing_payment", "nobody pays");
            ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
            helper.assertTrue(last(anchor, player).equals("ready"), "it says that it is ready: " + last(anchor, player));

            ProgramExecutionResult starts = anchor.execute(level, player);
            helper.assertTrue(starts.success() && starts.messageKey().equals(KEY + "starts") && starts.messageArguments().equals(List.of(DOME, 10)), "it turns: " + starts);
            helper.assertTrue(shards.getItem().getCount() == 64, "nothing is paid before the first block");
            anchor.beat(level);
            helper.assertTrue(RitualGameTests.shines(level, center) && last(anchor, player).equals("turning"), "the Anchor shines while it turns");
            helper.assertTrue(at(level, center, 0, 0, -8).is(Blocks.DEEPSLATE_BRICKS) && at(level, center, 8, 0, 0).is(Blocks.DEEPSLATE_BRICKS)
                    && at(level, center, -8, 0, 0).isAir() && at(level, center, 0, 1, -8).isAir(), "one stack is a part of the lowest slice, clockwise from the north");

            ProgramExecutionResult stops = anchor.execute(level, player);
            helper.assertTrue(stops.messageKey().equals(KEY + "stopped") && stops.messageArguments().equals(List.of(64)) && !anchor.lathe().turns(), "a touch stops it: " + stops);
            RitualGameTests.beats(level, anchor, LOOK);
            helper.assertTrue(at(level, center, -8, 0, 0).isAir() && !RitualGameTests.shines(level, center), "then it stands still");

            helper.assertTrue(anchor.execute(level, player).messageArguments().equals(List.of(DOME - 64, 10)), "it goes on where it was");
            finish(level, anchor);
            helper.assertTrue(at(level, center, 8, 2, 0).is(Blocks.GLASS) && at(level, center, 0, 3, 8).is(Blocks.GLASS), "the windows of the mould go all around");
            helper.assertTrue(at(level, center, 0, 8, -2).is(Blocks.DARK_PRISMARINE) && at(level, center, 0, 9, 0).is(Blocks.AMETHYST_BLOCK)
                    && at(level, center, 0, 10, 0).isAir(), "it ends where the mould does");
            helper.assertTrue(at(level, center, 4, 5, 4).isAir() && at(level, center, 4, 6, 4).is(Blocks.DARK_PRISMARINE), "the place of the structure stays free, up to the end of the mould");
            helper.assertTrue(anchor.altar(level).orElseThrow().complete(), "and the structure is still whole");
            helper.assertTrue(left(level, center) == 0, "the solid took all the blocks, and each of them once: " + left(level, center));
            helper.assertTrue(shards.getItem().getCount() == 64 - 18, "eighteen stacks are begun: " + shards.getItem().getCount());
            refused(helper, anchor.execute(level, player), KEY + "nothing", "the dome over the mould is no part of it");
            RuneAnchorBlockEntity loaded = RitualGameTests.reloaded(level, anchor);
            refused(helper, loaded.execute(level, player), KEY + "nothing", "nor after it comes back from the disk");
            BlockPos.betweenClosed(center.offset(0, 6, -4), center.offset(0, 6, 4)).forEach(pos -> quietly(level, pos, Blocks.AIR));
            RitualGameTests.beats(level, anchor, LOOK);
            helper.assertTrue(anchor.lathe().roof() == 0, "without the dome, the mould may get higher");
        });
    }

    /** All in one tick, so no other Lathe sees these prices. */
    @GameTest(template = "empty")
    public static void theLatheTakesThePriceThatItTells(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        far(helper, 9, center -> BalanceGameTests.with("'lathe':{'blocks_per_payment':100,'points_per_payment':8}", "'lathe':{'blocks_per_second':50}", () -> {
            RuneAnchorBlockEntity anchor = lathe(level, center, circles(2.0D));
            ServerPlayer player = RitualGameTests.player(helper, center);
            store(level, center, DOME_BLOCKS);
            ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
            TranslatableContents price = anchor.lathe().describe(player, anchor).stream().map(line -> (TranslatableContents) line.getContents())
                    .filter(line -> line.getKey().equals(KEY + "price")).findFirst().orElseThrow();
            helper.assertTrue(price.getArgs()[0].equals(24) && price.getArgs()[1].equals(96) && price.getArgs()[2].equals(100), "twelve payments of two shards: " + List.of(price.getArgs()));
            helper.assertTrue(anchor.execute(level, player).success(), "it turns");
            anchor.beat(level);
            helper.assertTrue(left(level, center) == DOME - 50, "fifty blocks a second: " + left(level, center));
            finish(level, anchor);
            helper.assertTrue(left(level, center) == 0 && shards.getItem().getCount() == 64 - 24, "it took what it told: " + shards.getItem().getCount());
        }));
    }

    @GameTest(template = "empty")
    public static void whatIsMissingIsWaitedFor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        far(helper, 2, center -> {
            RuneAnchorBlockEntity anchor = lathe(level, center, circles(3.0D));
            clearMould(level, center);
            for (int z = -2; z <= 0; z++) {
                level.setBlockAndUpdate(center.offset(0, 1, z), Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE));
            }
            ServerPlayer player = RitualGameTests.player(helper, center);
            store(level, center, Map.of(Items.SMOOTH_STONE_SLAB, 100));
            ItemEntity shard = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 1);
            helper.assertTrue(anchor.execute(level, player).messageArguments().equals(List.of(288, 3)), "three slices of 96");
            anchor.beat(level);
            helper.assertTrue(left(level, center) == 0 && last(anchor, player).equals("waits_blocks"), "a double slab takes two, and the barrels are empty: " + last(anchor, player));
            helper.assertTrue(shard.isRemoved() && !RitualGameTests.shines(level, center) && anchor.lathe().turns(), "it waits in the dark");
            RuneAnchorBlockEntity loaded = RitualGameTests.reloaded(level, anchor);
            helper.assertTrue(loaded.lathe().turns(), "the disk knows that it was told to turn");

            store(level, center, Map.of(Items.SMOOTH_STONE_SLAB, 576 - 100));
            RitualGameTests.beats(level, loaded, 1);
            helper.assertTrue(left(level, center) == 576 - 128 && last(loaded, player).equals(CIRCLE + "missing_payment"),
                    "what was paid is not paid again, and then the next stack waits: " + left(level, center) + last(loaded, player));

            ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 8);
            Pig pig = RitualGameTests.pig(level, center.offset(-7, 0, 0));
            RitualGameTests.beats(level, loaded, LOOK);
            helper.assertTrue(at(level, center, -7, 0, 0).isAir() && last(loaded, player).equals("waits_way"), "nobody gets walled in: " + last(loaded, player));
            helper.assertTrue(left(level, center) == 576 - 95 * 2, "the slice is whole but for that block: " + left(level, center));
            pig.discard();
            finish(level, loaded);
            helper.assertTrue(at(level, center, -7, 0, 0).is(Blocks.SMOOTH_STONE_SLAB) && at(level, center, 0, 2, -7).getValue(SlabBlock.TYPE) == SlabType.DOUBLE, "then it ends");
            helper.assertTrue(left(level, center) == 0 && shards.getItem().getCount() == 8 - 4, "five payments for 288 blocks: " + shards.getItem().getCount());
        });
    }

    @GameTest(template = "empty")
    public static void theDrawingIsTheSliceAndItsHole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        far(helper, 3, center -> {
            ChalkDrawing square = circles(1.0D).figure(new Shape(4, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
            RuneAnchorBlockEntity anchor = lathe(level, center, square);
            clearMould(level, center);
            // This one stands to the south, and its upper layer ends in stairs that face the axis.
            for (int z = 0; z <= 2; z++) {
                level.setBlockAndUpdate(center.offset(0, 1, z), Blocks.BRICKS.defaultBlockState());
                level.setBlockAndUpdate(center.offset(0, 2, z), z < 2 ? Blocks.BRICKS.defaultBlockState()
                        : Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            }
            quietly(level, center.offset(5, 0, 0), Blocks.WATER);
            quietly(level, center.offset(0, 0, -5), Blocks.GOLD_BLOCK);
            quietly(level, center.offset(-5, 0, 0), Blocks.SNOW);
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.setGameMode(GameType.CREATIVE);
            helper.assertTrue(anchor.execute(level, player).success(), "a creative player gives neither blocks nor payment");
            finish(level, anchor);

            helper.assertTrue(at(level, center, 0, 0, -7).is(Blocks.BRICKS) && at(level, center, 2, 0, 5).is(Blocks.BRICKS)
                    && at(level, center, 0, 0, -8).isAir() && at(level, center, 5, 0, 5).isAir(), "a square with its corners to the four winds");
            helper.assertTrue(at(level, center, 0, 3, 0).isAir() && at(level, center, 2, 3, 0).isAir() && at(level, center, 3, 3, 0).is(Blocks.BRICKS), "the circle in it is a hole");
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState stair = level.getBlockState(center.above(3).relative(side, 7));
                helper.assertTrue(stair.is(Blocks.BRICK_STAIRS) && stair.getValue(StairBlock.FACING) == side.getOpposite(), "each side is turned with its place: " + side + stair);
            }
            helper.assertTrue(at(level, center, 5, 0, 0).is(Blocks.WATER) && at(level, center, 0, 0, -5).is(Blocks.GOLD_BLOCK)
                    && at(level, center, -5, 0, 0).is(Blocks.BRICKS), "only what a hand would build over gives way");
            refused(helper, anchor.execute(level, player), KEY + "nothing", "and what is not free is not missed");
            quietly(level, center.offset(5, 0, 0), Blocks.AIR);
        });
    }

    @GameTest(template = "empty")
    public static void theFloorOfThePieceLeavesTheChalkFree(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        far(helper, 7, center -> {
            RuneAnchorBlockEntity anchor = lathe(level, center, circles(7.0D));
            BlockPos.betweenClosed(center.offset(-11, -1, -11), center.offset(11, -1, 11)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState()));
            clearMould(level, center);
            level.setBlockAndUpdate(center.offset(0, 1, 0), Blocks.BRICKS.defaultBlockState());
            level.setBlockAndUpdate(center.offset(0, 1, -1), Blocks.BRICKS.defaultBlockState());
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.setGameMode(GameType.CREATIVE);
            helper.assertTrue(anchor.execute(level, player).success(), "a solid disc");
            finish(level, anchor);
            helper.assertTrue(at(level, center, 0, 0, -7).isAir() && at(level, center, 0, 1, -7).is(Blocks.BRICKS)
                    && at(level, center, 0, 0, -6).is(Blocks.BRICKS) && at(level, center, 0, 0, -8).is(Blocks.BRICKS), "the circle lies under it");
            helper.assertTrue(AnchorDrawing.carries(level, center, DrawnPixels.cells(anchor.drawing().strokes().getFirst())), "and its chalk stays");
        });
    }

    @GameTest(template = "empty")
    public static void whatCannotBeTurnedIsRefused(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        far(helper, 4, center -> {
            RuneAnchorBlockEntity anchor = lathe(level, center, circles(1.0D));
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.setGameMode(GameType.CREATIVE);
            refused(helper, anchor.execute(level, player), KEY + "inside", "one time the mould is not larger than the structure");
            anchor.setDrawing(circles(4.0D, 2.0D, 1.0D));
            refused(helper, anchor.execute(level, player), KEY + "crowded", "three circles");
            anchor.setDrawing(circles(2.0D));
            refused(helper, anchor.execute(level), CIRCLE + "needs_player", "somebody has to put up the blocks");

            clearMould(level, center);
            refused(helper, anchor.execute(level, player), KEY + "no_mould", "nothing over the Anchor");
            level.setBlockAndUpdate(center.offset(0, 1, -1), Blocks.SAND.defaultBlockState());
            refused(helper, anchor.execute(level, player), KEY + "unfit", "sand falls");
            level.setBlockAndUpdate(center.offset(0, 1, -1), Blocks.BRICKS.defaultBlockState());
            level.setBlockAndUpdate(center.offset(0, 1, 2), Blocks.BRICKS.defaultBlockState());
            refused(helper, anchor.execute(level, player), KEY + "two_moulds", "each side says something else");
            level.setBlockAndUpdate(center.offset(0, 1, 2), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(center.offset(0, 1, -4), Blocks.BRICKS.defaultBlockState());
            anchor.setDrawing(circles(8.0D));
            refused(helper, anchor.execute(level, player), KEY + "too_large", "36 blocks of radius");

            anchor.setDrawing(circles(2.0D));
            helper.assertTrue(anchor.execute(level, player).success(), "this one can be turned");
            level.setBlockAndUpdate(center.offset(BARREL), Blocks.AIR.defaultBlockState());
            RitualGameTests.beats(level, anchor, LOOK + 1);
            helper.assertTrue(!anchor.lathe().turns(), "it stops when the structure falls");
            refused(helper, anchor.execute(level, player), KEY + "incomplete", "east is not west any more");
            helper.assertTrue(last(anchor, player).equals("not_ready"), "and it says so: " + last(anchor, player));
            level.setBlockAndUpdate(center.offset(STONECUTTER), Blocks.STONE.defaultBlockState());
            refused(helper, anchor.execute(level, player), "block.mathmod.rune_anchor.empty", "without a stonecutter, the drawing says nothing");
        });
    }

    /** The structure reaches into the chunks to the east and south, but nobody loads the others. */
    @GameTest(template = "empty")
    public static void aLargePieceWaitsForItsChunks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = place(helper, 5);
        ChunkPos chunk = new ChunkPos(center);
        ChunkPos.rangeClosed(chunk, new ChunkPos(chunk.x + 1, chunk.z + 1)).forEach(near -> level.getChunk(near.x, near.z));
        RuneAnchorBlockEntity anchor = lathe(level, center, circles(4.0D));
        ServerPlayer player = RitualGameTests.player(helper, center);
        player.setGameMode(GameType.CREATIVE);
        try {
            helper.assertTrue(anchor.execute(level, player).success(), "the far blocks count as missing");
            anchor.beat(level);
            helper.assertTrue(last(anchor, player).equals("waits_far") && anchor.lathe().turns(), "14 blocks to the north is another chunk: " + last(anchor, player));
            ChunkPos.rangeClosed(chunk, 1).forEach(near -> level.getChunk(near.x, near.z));
            RitualGameTests.beats(level, anchor, LOOK);
            helper.assertTrue(at(level, center, 0, 0, -14).is(Blocks.DEEPSLATE_BRICKS) && RitualGameTests.shines(level, center), "now it goes on");
        } finally {
            RitualGameTests.finish(level, center, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void talismansShapeMoreInside(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        far(helper, 6, center -> {
            lathe(level, center, circles(3.0D));
            // Each caster has one construct in flight at most.
            int alone = thrown(helper, center.offset(6, 1, 0), 128);
            int large = thrown(helper, center.above(), 128);
            helper.assertTrue(large - alone == 84 - 2, "three times larger in each direction: " + alone + ", " + large);
            int less = thrown(helper, center.above(), 70);
            helper.assertTrue(less - alone == 18 - 2, "with fewer blocks it is as large as they allow: " + less);
            helper.assertTrue(thrown(helper, center.above(), 10) == alone, "or as it is written");

            ServerPlayer player = RitualGameTests.player(helper, center);
            player.setGameMode(GameType.CREATIVE);
            helper.assertTrue(cast(player, sphere(), 128) == 110 && at(level, center, 0, 15, 0).is(Blocks.STONE), "a region that is filled grows too");
            BlockPos.betweenClosed(center.offset(-3, 10, -3), center.offset(3, 16, 3)).forEach(pos -> quietly(level, pos, Blocks.AIR));
            helper.assertTrue(cast(player, sphere(), 64) == 28 && at(level, center, 0, 15, 0).isAir(), "up to what there are blocks for");
        });
    }

    // ---- the structure of the manual

    @GameTest(template = "empty")
    public static void aLatheTurnedOffStandsStill(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        far(helper, 8, center -> {
            RuneAnchorBlockEntity anchor = lathe(level, center, circles(2.0D));
            ServerPlayer player = RitualGameTests.player(helper, center);
            store(level, center, DOME_BLOCKS);
            ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
            RitualGameTests.off(RitualSwitch.LATHE, () -> RitualGameTests.refused(helper, anchor, player, RitualSwitch.LATHE));
            helper.assertTrue(anchor.execute(level, player).success(), "it turns");
            anchor.beat(level);
            int blocks = left(level, center);
            int paid = shards.getItem().getCount();
            helper.assertTrue(blocks < DOME && paid < 64, "it has begun: " + blocks + ", " + paid);
            RitualGameTests.off(RitualSwitch.LATHE, () -> {
                RitualGameTests.beats(level, anchor, 2 * LOOK);
                helper.assertTrue(anchor.lathe().turns() && left(level, center) == blocks && shards.getItem().getCount() == paid, "it stands still, and takes nothing: " + left(level, center));
            });
            RitualGameTests.beats(level, anchor, LOOK);
            helper.assertTrue(left(level, center) < blocks, "and goes on: " + left(level, center));
            RitualGameTests.off(RitualSwitch.LATHE, () -> anchor.execute(level, player));
            helper.assertTrue(!anchor.lathe().turns(), "a touch stops it all the same");
        });
    }

    /** A square in the air with *itself* on its corners: of a full block, only the parts that repeat go up, here and from a sheet. */
    @GameTest(template = "empty")
    public static void aPieceOverTheLatheSaysWhichPartsGoUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        far(helper, 12, center -> {
            RuneAnchorBlockEntity anchor = lathe(level, center, ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(3.0D, -3.0D), false, ChalkColor.WHITE).drawing());
            ServerPlayer player = FoldedMagicGameTests.holding(helper, center, 1);
            player.setGameMode(GameType.CREATIVE);
            clearMould(level, center);
            for (int away = 0; away <= 4; away++) {
                level.setBlockAndUpdate(center.offset(0, 1, -away), Blocks.BRICKS.defaultBlockState());
            }
            List<Node> corners = List.of(new Node(-6, 9, -6), new Node(6, 9, -6), new Node(6, 9, 6), new Node(-6, 9, 6));
            List<Node> bars = new java.util.ArrayList<>();
            for (int i = 0; i < 4; i++) {
                bars.addAll(Node.between(corners.get(i), corners.get((i + 1) % 4)));
            }
            SolidForm form = new SolidForm(corners, bars);
            for (Node node : corners) {
                form = form.with(node, new Mark(Spot.CENTER, Sign.ITSELF, 3));
            }
            anchor.setSolid(form);
            Component told = anchor.lathe().describe(player, anchor).stream().filter(line -> line.getContents() instanceof TranslatableContents text && text.getKey().equals(KEY + "itself")).findFirst().orElseThrow();
            helper.assertTrue(((TranslatableContents) told.getContents()).getArgs()[0].equals(27), "it says how large: " + told);
            helper.assertTrue(anchor.execute(level, player).success(), "it turns");
            finish(level, anchor);
            helper.assertTrue(at(level, center, 13, 0, 13).is(Blocks.BRICKS) && at(level, center, -13, 0, 11).is(Blocks.BRICKS) && at(level, center, 12, 0, 13).isAir()
                    && at(level, center, 5, 0, 5).is(Blocks.BRICKS) && at(level, center, 0, 0, 9).isAir() && at(level, center, 7, 2, 7).is(Blocks.BRICKS), "only corners of corners of corners");
            anchor.setDrawing(ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(2.0D, -2.0D), false, ChalkColor.WHITE).drawing());
            FoldedSolid solid = Folding.fold(player, player.getMainHandItem(), anchor).success() ? FoldedMagic.on(FoldedMagicGameTests.sheet(player)).orElseThrow().solid().orElseThrow() : null;
            helper.assertTrue(solid != null && solid.size() % 16 == 0 && solid.itself().equals(anchor.itself()), "four corners of four corners in each layer: " + (solid == null ? "" : solid.size()));
            var saved = FoldedSolid.CODEC.encodeStart(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), solid).getOrThrow();
            helper.assertTrue(FoldedSolid.CODEC.parse(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), saved).getOrThrow().equals(solid), "the sheet keeps it");
            anchor.setSolid(null);
        });
    }

    @GameTest(template = "empty")
    public static void aSmallSolidGoesAwayOnASheet(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        far(helper, 11, center -> {
            RuneAnchorBlockEntity anchor = lathe(level, center, circles(2.0D));
            ServerPlayer player = FoldedMagicGameTests.holding(helper, center, 1);
            player.setGameMode(GameType.CREATIVE);
            ItemStack blank = player.getMainHandItem();
            refused(helper, Folding.fold(player, blank, anchor), "fold.mathmod.solid.too_large", "a dome is too much for a sheet");
            clearMould(level, center);
            anchor.setDrawing(circles(1.0D));
            for (int y = 1; y <= 3; y++) {
                level.setBlockAndUpdate(center.offset(0, y, -1), Blocks.BRICKS.defaultBlockState());
            }
            ProgramExecutionResult folds = Folding.fold(player, blank, anchor);
            helper.assertTrue(folds.success(), "one that stands inside of the structure is fine for a sheet: " + folds);
            ItemStack folded = FoldedMagicGameTests.sheet(player);
            FoldedSolid solid = FoldedMagic.on(folded).orElseThrow().solid().orElseThrow();
            int size = solid.size();
            helper.assertTrue(size % 3 == 0 && size > 3 && solid.items().equals(Map.of("minecraft:bricks", size)), "a hollow tower with three layers: " + solid.items());

            player.setGameMode(GameType.SURVIVAL);
            BlockPos base = center.offset(0, 20, 0);
            BlockPos.betweenClosed(base.offset(-3, -1, -3), base.offset(3, -1, 3)).forEach(pos -> quietly(level, pos, Blocks.STONE));
            player.moveTo(base.getX() + 0.5D, base.getY(), base.getZ() + 5.5D, 180.0F, 0.0F);
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atBottomCenterOf(base));
            refused(helper, Folding.cast(player, folded), "fold.mathmod.solid.missing", "its blocks come from the inventory");
            helper.assertTrue(folded.getCount() == 1 && level.isEmptyBlock(base.offset(1, 0, 0)), "nothing went up");
            Pig pig = RitualGameTests.pig(level, base.offset(1, 0, 0));
            player.getInventory().add(new ItemStack(Items.BRICKS, 64));
            refused(helper, Folding.cast(player, folded), "fold.mathmod.solid.in_the_way", "nobody gets walled in");
            pig.discard();
            ProgramExecutionResult cast = Folding.cast(player, folded);
            helper.assertTrue(cast.success() && folded.isEmpty() && player.getInventory().countItem(Items.BRICKS) == 64 - size, "all of it at once: " + cast);
            for (int y = 0; y < 3; y++) {
                helper.assertTrue(at(level, base, 1, y, 0).is(Blocks.BRICKS) && at(level, base, 0, y, -1).is(Blocks.BRICKS) && at(level, base, 0, y, 0).isAir(), "hollow, layer " + y);
            }
            BlockPos.betweenClosed(base.offset(-3, -1, -3), base.offset(3, 3, 3)).forEach(pos -> quietly(level, pos, Blocks.AIR));
        });
    }

    /** Runs a test in a chunk that is loaded with everything in it, and clears up what could move. */
    private static void far(GameTestHelper helper, int number, Consumer<BlockPos> test) {
        ServerLevel level = helper.getLevel();
        BlockPos center = place(helper, number);
        ChunkPos chunk = new ChunkPos(center);
        level.setChunkForced(chunk.x, chunk.z, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(level.isPositionEntityTicking(center), "the chunk is still loading"))
                .thenExecute(() -> {
                    try {
                        test.accept(center);
                    } finally {
                        RitualGameTests.finish(level, center, level.players().stream().filter(player -> player.blockPosition().closerThan(center, 32.0D)).toArray(ServerPlayer[]::new));
                        level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(16.0D)).forEach(ItemEntity::discard);
                        level.setChunkForced(chunk.x, chunk.z, false);
                    }
                })
                .thenSucceed();
    }

    /** The middle of a chunk that no other test comes close to. */
    private static BlockPos place(GameTestHelper helper, int number) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO).north(FAR * number);
        return new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
    }

    /** With some more weight than in the manual, so that the mould can go. It lies low, because only what is as low as the mould counts. */
    private static RuneAnchorBlockEntity lathe(ServerLevel level, BlockPos center, ChalkDrawing drawing) {
        RuneAnchorBlockEntity anchor = RitualGameTests.built(level, center, manual("en_us"), drawing);
        for (int x : new int[]{-4, 4}) {
            for (int z : new int[]{-3, 3}) {
                BlockPos.betweenClosed(center.offset(x, 0, z), center.offset(x, 1, z))
                        .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
            }
        }
        return anchor;
    }

    private static JsonObject manual(String locale) {
        return StructureGameTests.sample(PAGE, locale, 0);
    }

    private static void clearMould(ServerLevel level, BlockPos center) {
        BlockPos.betweenClosed(center.offset(0, 1, -4), center.offset(0, 8, 4)).forEach(pos -> quietly(level, pos, Blocks.AIR));
    }

    private static ChalkDrawing circles(double... radii) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY;
        for (double radius : radii) {
            drawing = drawing.circle(Spot.CENTER, new Spot(0.0D, -radius), false).drawing();
        }
        return drawing;
    }

    // ---- its barrels

    /** Puts every second stack into the other barrel. */
    private static void store(ServerLevel level, BlockPos center, Map<Item, Integer> items) {
        Container[] barrels = barrels(level, center);
        int slot = 0;
        for (Map.Entry<Item, Integer> item : items.entrySet()) {
            for (int left = item.getValue(); left > 0; left -= Item.DEFAULT_MAX_STACK_SIZE) {
                barrels[slot % 2].setItem(slot++ / 2, new ItemStack(item.getKey(), Math.min(left, Item.DEFAULT_MAX_STACK_SIZE)));
            }
        }
    }

    private static int left(ServerLevel level, BlockPos center) {
        return Arrays.stream(barrels(level, center)).mapToInt(barrel -> {
            int count = 0;
            for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
                count += barrel.getItem(slot).getCount();
            }
            return count;
        }).sum();
    }

    private static Container[] barrels(ServerLevel level, BlockPos center) {
        return new Container[]{(Container) level.getBlockEntity(center.offset(BARREL)),
                (Container) level.getBlockEntity(center.offset(-BARREL.getX(), BARREL.getY(), BARREL.getZ()))};
    }

    // ---- talismans

    /** The stone that another player spends on a Cavalieri Projectile. */
    private static int thrown(GameTestHelper helper, BlockPos from, int stone) {
        ServerPlayer player = RitualGameTests.player(helper, from.below());
        ProgramGraph graph = ProgramPresets.cavalieriProjectile();
        for (ProgramCostLine line : ProgramCosts.planForAvailableSelectors(graph, ProgramResources.recommendedFor(graph), Map.of(), true).lines()) {
            String id = Arrays.stream(line.selector().split(",")).map(String::trim)
                    .filter(token -> token.startsWith("minecraft:") || token.startsWith("mathmod:")).findFirst().orElseThrow();
            player.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), line.quantity()));
        }
        return cast(player, graph, stone);
    }

    private static int cast(ServerPlayer player, ProgramGraph graph, int stone) {
        for (int slot = 20, left = stone; left > 0; slot++, left -= Item.DEFAULT_MAX_STACK_SIZE) {
            player.getInventory().setItem(slot, new ItemStack(Items.STONE, Math.min(left, Item.DEFAULT_MAX_STACK_SIZE)));
        }
        int before = player.getInventory().countItem(Items.STONE);
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        ProgramStorage.saveValidated(talisman, graph);
        ProgramExecutionResult result = ProgramExecutor.execute(talisman, player);
        if (!result.success()) {
            throw new IllegalStateException("the cast must succeed: " + result);
        }
        int spent = before - player.getInventory().countItem(Items.STONE);
        for (int slot = 20; slot < 24; slot++) {
            player.getInventory().setItem(slot, ItemStack.EMPTY);
        }
        return spent;
    }

    /** Fills a sphere of radius 1 with stone, twelve blocks over the feet of the caster. */
    private static ProgramGraph sphere() {
        return new ProgramGraph(
                List.of(new ProgramNode("self", "mathmod:self_player"), new ProgramNode("feet", "mathmod:player_position"),
                        new ProgramNode("zero", "mathmod:constant_number", Map.of("value", "0")),
                        new ProgramNode("twelve", "mathmod:constant_number", Map.of("value", "12")),
                        new ProgramNode("one", "mathmod:constant_number", Map.of("value", "1")),
                        new ProgramNode("up", "mathmod:vector_from_numbers"), new ProgramNode("middle", "mathmod:vector_add"),
                        new ProgramNode("region", "mathmod:sphere_region"),
                        new ProgramNode("fill", "mathmod:fill_region", Map.of("material", "minecraft:stone"))),
                List.of(new ProgramEdge("self", "feet", "player"),
                        new ProgramEdge("zero", "up", "x"), new ProgramEdge("twelve", "up", "y"), new ProgramEdge("zero", "up", "z"),
                        new ProgramEdge("feet", "middle", "a"), new ProgramEdge("up", "middle", "b"),
                        new ProgramEdge("middle", "region", "center"), new ProgramEdge("one", "region", "radius"),
                        new ProgramEdge("region", "fill", "region")),
                "fill", 24);
    }

    // ---- world

    private static void finish(ServerLevel level, RuneAnchorBlockEntity anchor) {
        for (int beat = 0; anchor.lathe().turns(); beat++) {
            if (beat == 100) {
                throw new IllegalStateException("it must end");
            }
            anchor.beat(level);
        }
    }

    private static void refused(GameTestHelper helper, ProgramExecutionResult result, String key, String why) {
        helper.assertTrue(!result.success() && result.messageKey().equals(key), why + ": " + result);
    }

    /** The last thing that an inspected Anchor says about its Lathe. */
    private static String last(RuneAnchorBlockEntity anchor, ServerPlayer player) {
        List<Component> lines = anchor.lathe().describe(player, anchor);
        return ((TranslatableContents) lines.getLast().getContents()).getKey().replace(KEY, "");
    }

    private static BlockState at(ServerLevel level, BlockPos center, int x, int y, int z) {
        return level.getBlockState(center.offset(x, y, z));
    }

    private static void quietly(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
