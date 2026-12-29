package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.alloy.AlloyContent;
import com.mathmod.alloy.Sheets;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Shape;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatProfile.Drawn;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

/** The crucible with a real chest. What it takes is always in it, in the chest, or an alloy. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatMelterGameTests {
    private static final String BATCH = "great_melter";
    private static final GreatFigure FIGURE = new GreatFigure(new Shape(6, 1), new DrawnPixels.Cell(0, -14), Set.of(0, 1, 2, 3, 4, 5));
    private static final int OF_WHAT = 0;
    private static final int INTO = 1;
    private static final int ORDER = 3;
    private static final int UNTIL = 5;
    private static final int HEIGHT = 240;

    private GreatMelterGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1, timeoutTicks = 200)
    public static void aCrucibleMeltsWhatTheDiscForesaw(GameTestHelper helper) {
        Rig rig = new Rig(helper, 3);
        said(helper, rig.touch(), "melting.lit");
        rig.touch();
        rig.level.removeBlock(rig.chest, false);
        said(helper, rig.touch(), "melting.needs_chest");
        GreatDrillGameTests.put(rig.level, rig.chest, Blocks.BARREL);
        rig.put(Items.IRON_INGOT, 6);
        rig.put(Items.AMETHYST_SHARD, 4);
        rig.put(Items.COAL, 2);
        said(helper, rig.touch(), "melting.lit");
        rig.beats(1);
        helper.assertTrue(rig.stored(Items.IRON_INGOT) == 2 && rig.stored(Items.AMETHYST_SHARD) == 0 && rig.stored(Items.COAL) == 2, "the materials go in first");
        rig.beats(Ranges.MELT_SECONDS.count());
        helper.assertTrue(rig.stored(ModItems.ALLOY_INGOT.get()) == 8 && rig.stored(Items.COAL) == 1 && rig.stored(Items.IRON_INGOT) == 2, "eight parts are eight ingots: " + rig.stored(ModItems.ALLOY_INGOT.get()));
        helper.assertTrue(rig.cistern().amount() == 40 - 8, "a crystal costs 8: " + rig.cistern().amount());
        helper.assertTrue(!rig.anchor.melter().lit(), "without a goal it goes out");
        AlloyContent made = rig.alloy();
        helper.assertTrue(made.crystal() && made.equals(rig.foreseen(true)), "with the figures that the disc foresaw: " + made);
        rig.level.removeBlock(rig.corner(ORDER), false);
        rig.empty();
        rig.fill(1);
        BlockPos near = rig.middle.offset(2, 0, 2);
        GreatDrillGameTests.put(rig.level, near, ModBlocks.REMAINDER_CISTERN.get());
        ((RemainderCisternBlockEntity) rig.level.getBlockEntity(near)).add(3);
        rig.touch();
        rig.beats(1 + Ranges.MELT_SECONDS.count());
        helper.assertTrue(!rig.alloy().crystal() && rig.alloy().equals(rig.foreseen(false)), "without the corner of the order it is glass: " + rig.alloy());
        helper.assertTrue(((RemainderCisternBlockEntity) rig.level.getBlockEntity(near)).amount() == 2, "which costs 1 of any Cistern near");
        helper.assertTrue(Sheets.of(ModItems.ALLOY_INGOT.get()).isEmpty(), "no alloy goes into another one");
        rig.end(helper);
    }

    @GameTest(template = "empty", batch = BATCH + 2, timeoutTicks = 200)
    public static void aFillingThatGetsColdGoesBack(GameTestHelper helper) {
        Rig rig = new Rig(helper, 5);
        rig.fill(2);
        rig.take(Items.COAL);
        rig.touch();
        rig.beats(2);
        helper.assertTrue(rig.stored(Items.IRON_INGOT) == 8, "without heat nothing goes in");
        rig.put(Items.COAL, 1);
        rig.beats(1);
        helper.assertTrue(rig.stored(Items.IRON_INGOT) == 0 && rig.stored(Items.AMETHYST_SHARD) == 0, "sixteen go in at once");
        rig.beats(Ranges.MELT_SECONDS.count() + 3);
        CompoundTag saved = rig.anchor.melter().save(rig.level.registryAccess());
        rig.anchor.melter().load(saved, rig.level.registryAccess());
        helper.assertTrue(rig.anchor.melter().save(rig.level.registryAccess()).equals(saved), "it is saved whole");
        helper.assertTrue(rig.anchor.melter().lit() && rig.stored(ModItems.ALLOY_INGOT.get()) == 0, "the second eight wait for heat");
        rig.beats(Ranges.MELT_WAIT.count());
        helper.assertTrue(rig.stored(Items.IRON_INGOT) == 8 && rig.stored(Items.AMETHYST_SHARD) == 8 && rig.stored(ModItems.ALLOY_INGOT.get()) == 0 && !rig.anchor.melter().lit(),
                "all materials are back: " + rig.stored(Items.IRON_INGOT));
        helper.assertTrue(rig.cistern().amount() == 32, "and what was paid is gone: " + rig.cistern().amount());

        rig.put(Items.COAL, 2);
        rig.touch();
        rig.beats(3);
        rig.level.removeBlock(rig.middle, false);
        List<ItemEntity> lying = rig.lying();
        helper.assertTrue(lying.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.IRON_INGOT)).mapToInt(ItemStack::getCount).sum() == 8
                && lying.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.AMETHYST_SHARD)).mapToInt(ItemStack::getCount).sum() == 8, "an Anchor that breaks gives back what is in it");
        rig.end(helper);
    }

    @GameTest(template = "empty", batch = BATCH + 3, timeoutTicks = 200)
    public static void aCrucibleWaitsForRoomAndStopsAtItsGoal(GameTestHelper helper) {
        Rig rig = new Rig(helper, 3);
        rig.fill(1);
        rig.touch();
        rig.beats(1);
        Container barrel = rig.container();
        IntStream.range(0, barrel.getContainerSize()).filter(slot -> barrel.getItem(slot).isEmpty()).forEach(slot -> barrel.setItem(slot, new ItemStack(Items.DIRT, 64)));
        IntStream.range(0, barrel.getContainerSize()).filter(slot -> barrel.getItem(slot).is(Items.COAL)).forEach(slot -> barrel.setItem(slot, new ItemStack(Items.COAL, 9)));
        rig.beats(Ranges.MELT_SECONDS.count() + 2);
        helper.assertTrue(rig.anchor.melter().lit() && rig.stored(ModItems.ALLOY_INGOT.get()) == 0 && rig.lying().isEmpty(), "a full chest makes it wait");
        rig.take(Items.DIRT);
        rig.beats(1);
        helper.assertTrue(rig.stored(ModItems.ALLOY_INGOT.get()) == 8 && !rig.anchor.melter().lit(), "and nothing is lost: " + rig.stored(ModItems.ALLOY_INGOT.get()));

        rig.draw(UNTIL, GreatDrillGameTests.drawing("measure"));
        rig.fill(1);
        rig.touch();
        rig.beats(2);
        helper.assertTrue(rig.anchor.melter().lit() && rig.stored(Items.IRON_INGOT) == 4, "nothing is measured, so it has enough: " + rig.anchor.melter().line());
        rig.end(helper);
    }

    private static void said(GameTestHelper helper, ProgramExecutionResult result, String key) {
        helper.assertTrue(result.messageKey().equals("great.mathmod." + key), key + ", and not " + result);
    }

    private static final class Rig {
        private final ServerLevel level;
        private final BlockPos middle;
        private final BlockPos chest;
        private final ServerPlayer player;
        private final RuneAnchorBlockEntity anchor;

        private Rig(GameTestHelper helper, int radius) {
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
            player = RitualGameTests.player(helper, middle);
            player.setNoGravity(true);
            BlockPos.betweenClosed(middle.offset(-20, -1, -20), middle.offset(20, -1, 20)).forEach(floor -> GreatDrillGameTests.put(level, floor.immutable(), Blocks.STONE));
            lying().forEach(ItemEntity::discard);
            anchor = draw(middle, ChalkDrawing.EMPTY);
            anchor.setGreat(FIGURE);
            GreatProfile arc = new GreatProfile(true, radius);
            anchor.setProfile(arc);
            arc.cells(Drawn.FIRST).forEach(cell -> GreatDrillGameTests.put(level, GreatArcs.place(middle, arc, cell), Blocks.STONE_BRICKS));
            GreatArcs.fuse(level, anchor, Drawn.FIRST, player);
            draw(OF_WHAT, GreatDrillGameTests.drawing("alloy"));
            draw(INTO, GreatDrillGameTests.drawing("center"));
            chest = corner(INTO).above();
            GreatDrillGameTests.put(level, chest, Blocks.BARREL);
            GreatDrillGameTests.put(level, corner(ORDER), ModBlocks.REMAINDER_CISTERN.get());
            cistern().add(40);
        }

        private BlockPos corner(int corner) {
            return GreatFigures.place(middle, FIGURE, corner);
        }

        private void draw(int corner, ChalkDrawing drawing) {
            draw(corner(corner), drawing);
        }

        private RuneAnchorBlockEntity draw(BlockPos pos, ChalkDrawing drawing) {
            GreatDrillGameTests.put(level, pos, ModBlocks.RUNE_ANCHOR.get());
            RuneAnchorBlockEntity drawn = (RuneAnchorBlockEntity) level.getBlockEntity(pos);
            drawn.setDrawing(drawing);
            return drawn;
        }

        private RemainderCisternBlockEntity cistern() {
            return (RemainderCisternBlockEntity) level.getBlockEntity(corner(ORDER));
        }

        private Container container() {
            return (Container) level.getBlockEntity(chest);
        }

        private void put(Item item, int count) {
            Container barrel = container();
            barrel.setItem(IntStream.range(0, barrel.getContainerSize()).filter(slot -> barrel.getItem(slot).isEmpty()).findFirst().orElseThrow(), new ItemStack(item, count));
        }

        /** For so many times eight ingots. */
        private void fill(int eights) {
            put(Items.IRON_INGOT, 4 * eights);
            put(Items.AMETHYST_SHARD, 4 * eights);
            put(Items.COAL, eights);
        }

        private void take(Item item) {
            Container barrel = container();
            IntStream.range(0, barrel.getContainerSize()).filter(slot -> barrel.getItem(slot).is(item)).forEach(slot -> barrel.setItem(slot, ItemStack.EMPTY));
        }

        private void empty() {
            container().clearContent();
        }

        private int stored(Item item) {
            return container().countItem(item);
        }

        private AlloyContent alloy() {
            Container barrel = container();
            return IntStream.range(0, barrel.getContainerSize()).mapToObj(barrel::getItem).filter(stack -> stack.is(ModItems.ALLOY_INGOT.get())).findFirst().orElseThrow().get(ModDataComponents.ALLOY.get());
        }

        private AlloyContent foreseen(boolean ordered) {
            var disc = ((RuneAnchorBlockEntity) level.getBlockEntity(corner(OF_WHAT))).alloy().orElseThrow();
            return AlloyContent.of(disc, Sheets.mix(disc).mixture().orElseThrow(), ordered);
        }

        private List<ItemEntity> lying() {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(24.0D));
        }

        private ProgramExecutionResult touch() {
            return anchor.execute(level, player);
        }

        private void beats(int beats) {
            IntStream.range(0, beats).forEach(beat -> anchor.beat(level));
        }

        private void end(GameTestHelper helper) {
            BlockPos.betweenClosed(middle.offset(-22, -2, -22), middle.offset(22, 12, 22)).forEach(pos -> {
                if (!level.isEmptyBlock(pos)) {
                    level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            });
            lying().forEach(ItemEntity::discard);
            RitualGameTests.finish(level, middle, player);
            helper.succeed();
        }
    }
}
