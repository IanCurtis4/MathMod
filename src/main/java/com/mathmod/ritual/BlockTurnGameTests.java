package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualScene;
import com.mathmod.solid.Node;
import com.mathmod.tables.Prices;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.LivingEntity;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.IntStream;

/** A hexagon that turns blocks into others where they stand, with a real bench beside a real Anchor. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BlockTurnGameTests {
    /** South of the places of the other tests. */
    private static final int SOUTH = 160 * 280;
    private static final int FUNDS = GroundWorkRig.FUNDS;

    private BlockTurnGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aTurnShowsItsBlocksBeforeItTurnsThem(GameTestHelper helper) {
        GroundWorkRig rig = rig(helper, 0, "stone_bricks", null, "stone");
        rig.then(0, () -> {
            List<BlockPos> cube = cube(rig, Blocks.STONE);
            rig.put(rig.center.east(), Blocks.STONECUTTER);
            rig.says(rig.anchor.execute(rig.level, null), "in_person");
            rig.says(rig.touch(), "look");
            rig.beats(3);
            rig.check(rig.count(Blocks.STONE, cube) == 27 && rig.cistern().amount() == FUNDS, "a look costs and changes nothing");
            List<Component> words = rig.anchor.ground().describe(rig.level, rig.anchor);
            for (String line : List.of("found", "becomes", "price", "warning", "hands")) {
                rig.check(rig.key(words, line) != null, "it says before: " + line + ", " + words);
            }
            rig.check(rig.key(words, "found").getArgs()[1].equals(26), "only what is in sight: " + words);
            rig.check(rig.key(words, "fire") == null && rig.key(words, "left") == null, "a stonecutter needs no fire, and nothing is left over");
            RitualScene scene = GreatDrillGameTests.told(rig.level, rig.player, rig.center);
            rig.check(scene.effect().act() == Effect.Act.TURN && scene.effect().note().isEmpty() && scene.effect().sites().stream().filter(site -> !site.store()).count() == 26, "the screen shows the same ones: " + scene.effect());
        }).then(GreatDrill.READ + 2, () -> {
            rig.says(rig.touch(), "started");
            rig.beats(1);
            List<BlockPos> cube = cubePlaces(rig);
            rig.check(rig.count(Blocks.STONE_BRICKS, cube) == 16, "sixteen in a second: " + rig.count(Blocks.STONE_BRICKS, cube));
            rig.check(rig.level.getBlockState(rig.center).getValue(RuneAnchorBlock.LIT), "and the Anchor shines");
            rig.check(GreatDrillGameTests.told(rig.level, rig.player, rig.center).gauges().stream().anyMatch(gauge -> gauge.kind() == Gauge.Kind.TURNED && gauge.value().equals("16")), "the screen counts them");
            rig.untilDone();
            rig.check(rig.count(Blocks.STONE_BRICKS, cube) == 26 && rig.count(Blocks.STONE, cube) == 1, "the one that nobody sees stays");
            rig.check(rig.stored(null) == 0 && rig.lying() == 0 && rig.cistern().amount() == FUNDS - Prices.TURN_POINTS.count(), "nothing comes out, for one payment: " + rig.cistern().amount());
            rig.says(rig.touch(), "none");
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aTurnStoresWhatIsLeftOver(GameTestHelper helper) {
        GroundWorkRig rig = rig(helper, 1, "oak_planks", new Mark(Spot.CENTER, Sign.HERE, 0), "oak_log");
        rig.then(0, () -> {
            List<BlockPos> logs = row(rig, Blocks.OAK_LOG, 3);
            rig.put(rig.center.east(), Blocks.CRAFTING_TABLE);
            rig.put(rig.center.below(), Blocks.STONE);
            rig.start();
            rig.beats(1);
            rig.check(rig.count(Blocks.OAK_LOG, logs) == 3 && rig.waits().equals(BlockTurn.KEY + "needs_chest"), "three planks more than there is place for: " + rig.waits());
            rig.put(rig.center.below(), Blocks.BARREL);
            List<Component> words = rig.anchor.ground().describe(rig.level, rig.anchor);
            rig.check(rig.key(words, "progress") != null, "it says how it goes: " + words);
            rig.beats(6);
            rig.check(rig.count(Blocks.OAK_PLANKS, logs) == 3 && rig.stored(Items.OAK_PLANKS) == 9 && rig.lying() == 0, "one stands there, and three go to the barrel: " + rig.stored(null));

            // The same with a barrel that is full.
            row(rig, Blocks.OAK_LOG, 3);
            for (int slot = 0; slot < rig.barrel().getContainerSize(); slot++) {
                rig.barrel().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            rig.start();
            rig.beats(1);
            rig.check(rig.count(Blocks.OAK_LOG, logs) == 3 && rig.waits().equals("ritual.mathmod.dig.waits_all_full"), "it waits for room, and the log is still one: " + rig.waits());
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aTurnBurnsTheFuelOfItsFurnace(GameTestHelper helper) {
        GroundWorkRig rig = rig(helper, 2, "stone", null, "cobblestone");
        rig.then(0, () -> {
            List<BlockPos> row = row(rig, Blocks.COBBLESTONE, 10);
            rig.put(rig.center.east(), Blocks.FURNACE);
            Container furnace = (Container) rig.level.getBlockEntity(rig.center.east());
            rig.start();
            rig.beats(1);
            rig.check(rig.count(Blocks.COBBLESTONE, row) == 10 && rig.waits().equals(BlockTurn.KEY + "needs_fuel") && rig.cistern().amount() == FUNDS, "without fuel nothing happens, and nothing is paid: " + rig.waits());
            furnace.setItem(1, new ItemStack(Items.COAL));
            rig.beats(6);
            rig.check(rig.count(Blocks.STONE, row) == 8 && furnace.getItem(1).isEmpty(), "one coal is eight blocks, as in the furnace: " + rig.count(Blocks.STONE, row));
            furnace.setItem(1, new ItemStack(Items.LAVA_BUCKET));
            rig.untilDone();
            rig.check(rig.count(Blocks.STONE, row) == 10 && furnace.getItem(1).is(Items.BUCKET), "the bucket stays");

            // The rest of the lava is for the next ones, and it is saved.
            CompoundTag saved = rig.anchor.saveWithoutMetadata(rig.level.registryAccess());
            rig.level.removeBlock(rig.center, false);
            rig.put(rig.center, ModBlocks.RUNE_ANCHOR.get());
            rig.anchor = (RuneAnchorBlockEntity) rig.level.getBlockEntity(rig.center);
            rig.anchor.loadWithComponents(saved, rig.level.registryAccess());
            row(rig, Blocks.COBBLESTONE, 10);
            List<Component> words = rig.anchor.ground().describe(rig.level, rig.anchor);
            rig.check(rig.key(words, "fire") != null && rig.key(words, "fire").getArgs()[0].equals(98), "a hundred blocks for a bucket, and two are done: " + words);
            rig.start();
            rig.untilDone();
            rig.check(rig.count(Blocks.STONE, row) == 10, "the fire that is left does the next ones");
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aTurnSaysWhatItLacks(GameTestHelper helper) {
        GroundWorkRig rig = rig(helper, 3, "stone_bricks", null, "stone");
        rig.then(0, () -> {
            List<BlockPos> row = row(rig, Blocks.STONE, 3);
            RitualGameTests.off(RitualSwitch.BLOCK_TURN, () -> RitualGameTests.refused(helper, rig.anchor, rig.player, RitualSwitch.BLOCK_TURN));
            rig.says(rig.touch(), "needs_bench");
            rig.put(rig.center.east(), Blocks.CRAFTING_TABLE);
            rig.says(rig.touch(), "no_recipe");
            rig.put(rig.center.east(), Blocks.STONECUTTER);
            rig.anchor.setDrawing(hexagon("stone_bricks", null, "dirt"));
            rig.says(rig.touch(), "no_recipe");
            for (String made : List.of("apple", "chest", "oak_door")) {
                rig.anchor.setDrawing(hexagon(made, null, "stone"));
                rig.says(rig.touch(), "no_block");
            }

            // A bench farther away, by its name.
            rig.anchor.setDrawing(hexagon("stone_bricks", new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:stonecutter"), "stone"));
            BlockPos bench = rig.center.offset(-2, 1, 1);
            rig.put(rig.center.east(), Blocks.AIR);
            rig.says(rig.touch(), "needs_bench");
            rig.put(bench, Blocks.STONECUTTER);
            rig.start();
            rig.put(bench, Blocks.AIR);
            rig.beats(2);
            rig.check(rig.count(Blocks.STONE, row) == 3 && rig.waits().equals(BlockTurn.KEY + "needs_bench") && !rig.anchor.ground().shines(), "it waits for its bench: " + rig.waits());
            rig.put(bench, Blocks.STONECUTTER);
            rig.untilDone();
            rig.check(rig.count(Blocks.STONE_BRICKS, row) == 3, "and goes on");

            row(rig, Blocks.STONE, 3);
            rig.start();
            rig.anchor.setDrawing(hexagon("chiseled_stone_bricks", new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:stonecutter"), "stone"));
            rig.beats(1);
            rig.check(!rig.anchor.ground().digs() && rig.count(Blocks.STONE, row) == 3, "nobody was shown the new drawing");
        }).done();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aTurnKeepsHowABlockLies(GameTestHelper helper) {
        GroundWorkRig rig = rig(helper, 4, "deepslate", null, "#minecraft:mineable/pickaxe");
        rig.then(0, () -> {
            List<BlockPos> row = row(rig, Blocks.COBBLED_DEEPSLATE, 2);
            BlockPos chest = rig.center.offset(6, 1, 6);
            rig.put(chest, Blocks.CHEST);
            rig.put(rig.center.east(), Blocks.FURNACE);
            ((Container) rig.level.getBlockEntity(rig.center.east())).setItem(1, new ItemStack(Items.COAL));
            rig.start();
            rig.untilDone();
            rig.check(rig.count(Blocks.DEEPSLATE, row) == 2 && rig.level.getBlockState(chest).is(Blocks.CHEST), "a group turns only what the recipe takes");
            rig.check(rig.level.getBlockState(rig.center.offset(4, -1, 4)).is(Blocks.STONE_BRICKS), "and the floor is none of it");

            row.forEach(pos -> rig.level.setBlock(pos, Blocks.BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), Block.UPDATE_CLIENTS));
            rig.put(rig.center.east(), Blocks.STONECUTTER);
            rig.anchor.setDrawing(hexagon("polished_basalt", null, "basalt"));
            rig.start();
            rig.untilDone();
            rig.check(row.stream().allMatch(pos -> rig.level.getBlockState(pos).equals(Blocks.POLISHED_BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X))), "a pillar that lies stays as it lies");
            rig.check(rig.lying() == 0, "nothing lies on the floor");
        }).done();
    }

    /** A square of eight nodes, each with *itself* in thirds: a stone floor turns where every third is no middle, down to a block. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aTurnGoesIntoItself(GameTestHelper helper) {
        GroundWorkRig rig = rig(helper, 5, "stone_bricks", null, "stone");
        rig.then(0, () -> {
            List<BlockPos> floor = BlockPos.betweenClosedStream(rig.center.offset(-14, -1, -14), rig.center.offset(14, -1, 14)).map(BlockPos::immutable)
                    .filter(pos -> Math.abs(pos.getX() - rig.center.getX()) > 5 || Math.abs(pos.getZ() - rig.center.getZ()) > 5).toList();
            floor.forEach(pos -> rig.put(pos, Blocks.STONE));
            rig.put(rig.center.east(), Blocks.STONECUTTER);
            List<Node> nodes = new ArrayList<>();
            for (int[] at : new int[][] {{-6, -6}, {0, -6}, {6, -6}, {6, 0}, {6, 6}, {0, 6}, {-6, 6}, {-6, 0}}) {
                nodes.add(new Node(at[0], 4, at[1]));
            }
            List<Node> bars = new ArrayList<>();
            for (int i = 0; i < nodes.size(); i++) {
                bars.addAll(Node.between(nodes.get(i), nodes.get((i + 1) % nodes.size())));
            }
            nodes.forEach(node -> rig.put(SolidPieces.place(rig.center, node), ModBlocks.CHALK_NODE.get()));
            bars.forEach(node -> rig.put(SolidPieces.place(rig.center, node), ModBlocks.CHALK_BAR.get()));
            SolidPieces.fuse(rig.level, rig.anchor, SolidPieces.find(rig.level, rig.center).form(), rig.player);
            nodes.forEach(node -> rig.anchor.writeNode(node, new Mark(Spot.CENTER, Sign.ITSELF, 3)));
            rig.start();
            rig.untilDone();
            List<BlockPos> right = floor.stream().filter(pos -> {
                int x = pos.getX() - rig.center.getX() + 13;
                int z = pos.getZ() - rig.center.getZ() + 13;
                boolean in = x >= 0 && z >= 0 && x < 27 && z < 27;
                for (int side = 1; side < 27; side *= 3) {
                    in &= x / side % 3 != 1 || z / side % 3 != 1;
                }
                return in;
            }).toList();
            rig.check(rig.count(Blocks.STONE_BRICKS, right) == right.size() && rig.count(Blocks.STONE_BRICKS, floor) == right.size() && right.size() > 400,
                    "a carpet: " + rig.count(Blocks.STONE_BRICKS, right) + " of " + right.size() + ", all " + rig.count(Blocks.STONE_BRICKS, floor));

            // The same places for a magic on creatures.
            Pig in = RitualGameTests.pig(rig.level, rig.center.offset(13, 0, 0));
            Pig out = RitualGameTests.pig(rig.level, rig.center.offset(9, 0, 0));
            Phrase keep = new Phrase(Phrase.Kind.KEEP, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0), new Phrase.Answer.Symbol(Sign.SWIFTNESS, 0),
                    new Phrase.Answer.Usual(), new Phrase.Answer.Usual()), null);
            List<LivingEntity> served = CorrespondenceRitual.served(rig.level, rig.center, new KeptCircle(new CircleReading(List.of(keep), List.of(), 4.0D, 0.0D, null)), keep);
            rig.check(served.contains(in) && !served.contains(out), "only who stands in a part: " + served);
            in.discard();
            out.discard();
            rig.anchor.undoSolid();
            nodes.forEach(node -> rig.put(SolidPieces.place(rig.center, node), Blocks.AIR));
            bars.forEach(node -> rig.put(SolidPieces.place(rig.center, node), Blocks.AIR));
        }).done();
    }

    private static GroundWorkRig rig(GameTestHelper helper, int number, String made, @Nullable Mark where, String from) {
        return new GroundWorkRig(helper, BlockTurn.KEY, SOUTH + 160 * number, hexagon(made, where, from));
    }

    /** A hexagon inside of a circle that reaches 16 blocks. */
    private static ChalkDrawing hexagon(String made, @Nullable Mark where, String from) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -4.0D), false).drawing()
                .figure(new Shape(6, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        drawing = put(drawing, 0, new Mark(Spot.CENTER, Sign.MATTER, 0, "minecraft:" + made));
        drawing = put(drawing, 3, new Mark(Spot.CENTER, Sign.BLOCK, 0, from.startsWith("#") ? from : "minecraft:" + from));
        return where == null ? drawing : put(drawing, 2, where);
    }

    private static ChalkDrawing put(ChalkDrawing drawing, int corner, Mark mark) {
        ChalkDrawing.Drawn drawn = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * corner / 6.0D), mark.sign(), mark.dots(), mark.matter()));
        if (drawn.problem() != null) {
            throw new IllegalStateException(mark + " at corner " + corner + ": " + drawn.problem());
        }
        return drawn.drawing();
    }

    private static List<BlockPos> cubePlaces(GroundWorkRig rig) {
        return BlockPos.betweenClosedStream(rig.center.offset(-9, 0, -1), rig.center.offset(-7, 2, 1)).map(BlockPos::immutable).toList();
    }

    private static List<BlockPos> cube(GroundWorkRig rig, Block block) {
        cubePlaces(rig).forEach(pos -> rig.put(pos, block));
        return cubePlaces(rig);
    }

    /** So many beside each other, all of them in sight. */
    private static List<BlockPos> row(GroundWorkRig rig, Block block, int length) {
        List<BlockPos> row = IntStream.range(0, length).mapToObj(index -> rig.center.offset(-7, 1, index - 5)).toList();
        row.forEach(pos -> rig.put(pos, block));
        return row;
    }
}
