package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.figure.ChalkFigure;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Ruler, compass and set square on a real floor: what they draw, what they cost and what takes a drawing away. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InstrumentGameTests {
    /** Longer than the pause that tells two presses of the button apart. */
    private static final int PRESS_TICKS = 7;
    private static final Spot NORTH = new Spot(0.0D, -4.0D);
    private static final Spot SOUTH = new Spot(0.0D, 4.0D);

    private InstrumentGameTests() {
    }

    /** One press: the instrument, whether the player sneaks, and where. */
    private record Press(Item item, boolean sneaking, Spot spot) {
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sixStepsOfTheCompassGiveTheProofAHexagon(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 128);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        Item compass = ModItems.DRAWING_COMPASS.get();
        Item ruler = ModItems.RULER.get();
        List<Press> presses = new ArrayList<>(List.of(
                new Press(compass, false, Spot.CENTER), new Press(compass, false, NORTH),
                new Press(compass, true, NORTH), new Press(compass, true, Spot.CENTER),
                new Press(compass, true, SOUTH), new Press(compass, true, Spot.CENTER)));
        for (int corner = 0; corner <= 6; corner++) {
            // A hand is never exact: the ruler has to find the crossing by itself.
            Spot spot = Spot.CENTER.at(4.0D, Math.PI * corner / 3.0D);
            presses.add(new Press(ruler, false, new Spot(spot.x() + 0.15D, spot.z() - 0.1D)));
        }
        for (int i = 0; i < presses.size(); i++) {
            Press press = presses.get(i);
            helper.runAfterDelay(1 + (long) i * PRESS_TICKS, () -> use(player, center, press));
        }
        helper.runAfterDelay(1 + (long) presses.size() * PRESS_TICKS, () -> {
            List<DrawnFigures.Figure> figures = DrawnFigures.figures(anchor.drawing(), Spot.CENTER);
            helper.assertTrue(figures.size() == 1 && figures.getFirst().corners() == 6, "expected one hexagon, got " + figures);
            helper.assertTrue(DrawnFigures.circles(anchor.drawing(), Spot.CENTER).size() == 1, "the guides must not count as circles");
            // Four for a circle of 25 blocks and one for each side of 4 blocks.
            helper.assertTrue(player.getInventory().countItem(ModItems.CHALK.get()) == 64 - 10,
                    "expected 10 chalk spent, left " + player.getInventory().countItem(ModItems.CHALK.get()));

            ChalkFigure.Reading reading = AnchorFigure.read(level, center);
            helper.assertTrue(reading.found() && reading.figure().corners() == 6 && Math.abs(reading.figure().radius() - 4.0D) < 0.001D,
                    "the proof must get the exact figure: " + reading);
            Pig pig = EntityType.PIG.create(level);
            pig.setNoAi(true);
            pig.moveTo(center.getX() + 2.5D, center.getY(), center.getZ() + 1.5D);
            level.addFreshEntity(pig);
            ItemEntity offering = new ItemEntity(level, center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D,
                    new ItemStack(Items.AMETHYST_SHARD), 0.0D, 0.0D, 0.0D);
            level.addFreshEntity(offering);
            var result = anchor.execute(level);
            Vec3 thrown = pig.getDeltaMovement();
            helper.assertTrue(result.success() && Math.abs(Math.toDegrees(Math.atan2(thrown.x, -thrown.z)) - 60.0D) < 0.01D,
                    "the sweep must throw to 60 degrees: " + result + ", " + thrown);
            pig.discard();
            offering.discard();
            finish(helper, center);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void chalkNeedsSpotsFloorAndChalk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 140);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        Item ruler = ModItems.RULER.get();
        Press start = new Press(ruler, false, new Spot(0.0D, -1.0D));
        Press end = new Press(ruler, false, NORTH);
        level.removeBlock(center.offset(0, -1, -3), false);

        helper.runAfterDelay(1, () -> {
            use(player, center, new Press(ruler, false, new Spot(1.5D, 1.5D)));
            helper.assertTrue(!laid(player), "a ruler must not go where the drawing has no spot");
        });
        helper.runAfterDelay(10, () -> {
            use(player, center, start);
            helper.assertTrue(laid(player), "a whole block along a direction is a spot");
            use(player, center, start);
            helper.assertTrue(laid(player), "holding the button must not lift the ruler");
        });
        helper.runAfterDelay(20, () -> {
            use(player, center, end);
            helper.assertTrue(anchor.drawing().isEmpty() && player.getInventory().countItem(ModItems.CHALK.get()) == 64,
                    "a hole in the floor must refuse the stroke and spend nothing");
            level.setBlockAndUpdate(center.offset(0, -1, -3), Blocks.STONE.defaultBlockState());
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ModItems.CHALK.get()), -1, player.inventoryMenu.getCraftSlots());
        });
        helper.runAfterDelay(30, () -> {
            use(player, center, end);
            helper.assertTrue(anchor.drawing().isEmpty(), "a stroke needs chalk");
            player.getInventory().add(new ItemStack(ModItems.CHALK.get(), 2));
        });
        helper.runAfterDelay(40, () -> {
            use(player, center, end);
            helper.assertTrue(anchor.drawing().strokes().size() == 1 && player.getInventory().countItem(ModItems.CHALK.get()) == 1,
                    "three blocks of line must take one chalk");
            level.removeBlock(center.offset(0, -1, -3), false);
        });
        helper.runAfterDelay(65, () -> {
            helper.assertTrue(anchor.drawing().isEmpty(), "a stroke must go with the floor under it");
            finish(helper, center);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aDrawingIsKeptUntilItIsRubbedOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 152);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, NORTH, false).drawing()
                .line(NORTH, SOUTH, false).drawing().circle(NORTH, Spot.CENTER, true).drawing();
        anchor.setDrawing(drawing);

        CompoundTag saved = anchor.saveWithFullMetadata(level.registryAccess());
        RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
        loaded.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(loaded.drawing().equals(drawing), "the drawing must be saved with the world: " + loaded.drawing());
        helper.assertTrue(anchor.getUpdateTag(level.registryAccess()).getAllKeys().equals(Set.of("drawing")),
                "clients must be told only about the drawing");

        helper.runAfterDelay(1, () -> use(player, center, new Press(ModItems.SET_SQUARE.get(), false, new Spot(0.0D, 2.0D))));
        helper.runAfterDelay(10, () -> {
            use(player, center, new Press(ModItems.SET_SQUARE.get(), false, new Spot(0.0D, 3.0D)));
            helper.assertTrue(anchor.drawing().strokes().getLast() instanceof Stroke.Line line && line.guide()
                    && Math.abs(line.from().z() - line.to().z()) < Spot.SAME, "the set square must draw a guide at a right angle");
        });
        helper.runAfterDelay(20, () -> {
            use(player, center, new Press(ModItems.SET_SQUARE.get(), true, new Spot(2.0D, 2.0D)));
            helper.assertTrue(anchor.drawing().strokes().size() == 2 && anchor.drawing().strokes().stream().noneMatch(Stroke::guide),
                    "sneaking with the set square must erase the guides alone");
        });
        helper.runAfterDelay(30, () -> {
            use(player, center, new Press(ModItems.CHALK.get(), true, new Spot(4.0D, 0.0D)));
            helper.assertTrue(anchor.drawing().strokes().size() == 1 && anchor.drawing().strokes().getFirst() instanceof Stroke.Line,
                    "sneaking with chalk must erase the stroke under it: " + anchor.drawing());
            use(player, center, new Press(ModItems.CHALK.get(), true, new Spot(3.0D, 3.0D)));
            helper.assertTrue(anchor.drawing().strokes().size() == 1, "chalk away from any stroke must erase nothing");
            finish(helper, center);
        });
    }

    private static boolean laid(ServerPlayer player) {
        return player.getMainHandItem().has(ModDataComponents.LAID_INSTRUMENT.get());
    }

    /** The item stays in the hand between two presses, because it remembers where it was laid. */
    private static void use(ServerPlayer player, BlockPos anchor, Press press) {
        if (!player.getMainHandItem().is(press.item())) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(press.item()));
        }
        player.setShiftKeyDown(press.sneaking());
        Vec3 point = new Vec3(anchor.getX() + 0.5D + press.spot().x(), anchor.getY(), anchor.getZ() + 0.5D + press.spot().z());
        BlockPos clicked = press.spot().same(Spot.CENTER) ? anchor : BlockPos.containing(point).below();
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(point, Direction.UP, clicked, false));
        player.setShiftKeyDown(false);
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos center) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
        player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
        return player;
    }

    /** An Anchor in the middle of an 11 by 11 stone floor. */
    private static RuneAnchorBlockEntity anchor(GameTestHelper helper, int y) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, y, (origin.getZ() & ~15) + 8);
        clear(level, center);
        BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        level.setBlockAndUpdate(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
        helper.assertTrue(anchor != null && anchor.setProgram(AnchorProgramPreset.FIGURE_SWEEP), "the sweep must be inscribed");
        return anchor;
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, 1, 5))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center) {
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
