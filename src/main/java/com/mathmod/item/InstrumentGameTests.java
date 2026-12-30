package com.mathmod.item;

import com.mathmod.tables.Prices;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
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
import java.util.Optional;
import java.util.Set;

/** Ruler, compass, set square and symbols on a real floor: what they draw, what they cost and what takes a drawing away. */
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
            // 26 for a circle of 25 blocks and a bit, and 4 for each side.
            helper.assertTrue(ChalkPurse.count(player, ModItems.CHALK.get()) == 64 * ChalkPurse.whole() - 26 - 6 * 4,
                    "expected 50 blocks spent, left " + ChalkPurse.count(player, ModItems.CHALK.get()));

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
            helper.assertTrue(anchor.drawing().isEmpty() && ChalkPurse.count(player, ModItems.CHALK.get()) == 64 * ChalkPurse.whole(),
                    "a hole in the floor must refuse the stroke and spend nothing");
            level.setBlockAndUpdate(center.offset(0, -1, -3), Blocks.STONE.defaultBlockState());
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ModItems.CHALK.get()), -1, player.inventoryMenu.getCraftSlots());
        });
        helper.runAfterDelay(30, () -> {
            use(player, center, end);
            helper.assertTrue(anchor.drawing().isEmpty(), "a stroke needs chalk");
            player.getInventory().add(ChalkPurse.with(ModItems.CHALK.get(), 9));
        });
        helper.runAfterDelay(40, () -> {
            use(player, center, end);
            helper.assertTrue(anchor.drawing().strokes().size() == 1 && ChalkPurse.count(player, ModItems.CHALK.get()) == 6,
                    "three blocks of line must take three of the nine: " + ChalkPurse.count(player, ModItems.CHALK.get()) + " " + anchor.drawing());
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
        helper.assertTrue(anchor.getUpdateTag(level.registryAccess()).getAllKeys().equals(Set.of("drawing", "plan")),
                "clients must be told only about the drawing and its guide");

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

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void chalkPutsSymbolsOnADrawing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 164);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        anchor.setDrawing(ChalkDrawing.EMPTY.circle(Spot.CENTER, NORTH, false).drawing());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 10));

        helper.runAfterDelay(1, () -> {
            use(player, center, new Press(ModItems.CHALK.get(), false, NORTH));
            helper.assertTrue(level.getBlockState(center.north(4)).isAir(), "chalk on a spot must ask for a symbol, not draw a line");
        });
        helper.runAfterDelay(10, () -> {
            use(player, center, new Press(ModItems.CHALK.get(), false, new Spot(2.0D, 2.0D)));
            helper.assertTrue(level.getBlockState(center.offset(2, 0, 2)).is(ModBlocks.CHALK_GLYPH.get()), "away from the spots chalk still draws lines");
            helper.assertTrue(ChalkPurse.count(player, ModItems.CHALK.get()) == 74 * ChalkPurse.whole() - 1, "a line block takes one block");

            ChalkItem.drawSign(player, center, NORTH, Sign.IMPULSE, 3, "");
            helper.assertTrue(anchor.drawing().marks().equals(List.of(new Mark(NORTH, Sign.IMPULSE, 3))) && ChalkPurse.count(player, ModItems.CHALK.get()) == 74 * ChalkPurse.whole() - 1 - Prices.BLOCKS_PER_SYMBOL.count(),
                    "a symbol takes one chalk: " + anchor.drawing().marks());
            ChalkItem.drawSign(player, center, NORTH, Sign.IMPULSE, 5, "");
            helper.assertTrue(anchor.drawing().marks().equals(List.of(new Mark(NORTH, Sign.IMPULSE, 5))) && ChalkPurse.count(player, ModItems.CHALK.get()) == 74 * ChalkPurse.whole() - 1 - Prices.BLOCKS_PER_SYMBOL.count(),
                    "other dots take none: " + anchor.drawing().marks());
            ChalkItem.drawSign(player, center, NORTH, Sign.UP, 0, "");
            helper.assertTrue(anchor.drawing().marks().equals(List.of(new Mark(NORTH, Sign.UP, 0))) && ChalkPurse.count(player, ModItems.CHALK.get()) == 74 * ChalkPurse.whole() - 1 - 2 * Prices.BLOCKS_PER_SYMBOL.count(),
                    "another symbol takes the place of the first: " + anchor.drawing().marks());
            ChalkItem.drawSign(player, center, new Spot(1.5D, 1.5D), Sign.UP, 0, "");
            ChalkItem.drawSign(player, center, new Spot(Double.NaN, 0.0D), Sign.UP, 0, "");
            player.moveTo(center.getX() + 40.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
            ChalkItem.drawSign(player, center, SOUTH, Sign.SELF, 0, "");
            player.moveTo(center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
            helper.assertTrue(anchor.drawing().marks().size() == 1 && ChalkPurse.count(player, ModItems.CHALK.get()) == 74 * ChalkPurse.whole() - 1 - 2 * Prices.BLOCKS_PER_SYMBOL.count(),
                    "a symbol needs a spot, and a player near it: " + anchor.drawing().marks());

            RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
            loaded.loadWithComponents(anchor.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            helper.assertTrue(loaded.drawing().equals(anchor.drawing()), "symbols must be saved with the world: " + loaded.drawing());

            use(player, center, new Press(ModItems.CHALK.get(), true, new Spot(0.2D, -4.0D)));
            helper.assertTrue(anchor.drawing().marks().isEmpty() && anchor.drawing().strokes().size() == 1,
                    "sneaking must erase the symbol before the stroke under it: " + anchor.drawing());

            ChalkItem.drawSign(player, center, SOUTH, Sign.SELF, 0, "");
            level.removeBlock(center.offset(1, -1, 5), false);
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(anchor.drawing().marks().isEmpty() && anchor.drawing().strokes().size() == 1,
                    "a symbol must go with the floor under its rings: " + anchor.drawing());
            finish(helper, center);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theAnchorIsTheMiddleOfItsDrawing(GameTestHelper helper) {
        RuneAnchorBlockEntity anchor = anchor(helper, 176);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        Press touch = new Press(ModItems.CHALK.get(), false, Spot.CENTER);
        Press rub = new Press(ModItems.CHALK.get(), true, Spot.CENTER);
        anchor.clearProgram();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 10));

        ChalkItem.drawSign(player, center, Spot.CENTER, Sign.FLAG, 0, "");
        helper.assertTrue(anchor.drawing().isEmpty(), "a symbol in the middle needs a drawing around it");
        anchor.setDrawing(ChalkDrawing.EMPTY.circle(Spot.CENTER, NORTH, false).drawing());
        use(player, center, touch);
        helper.assertTrue(!anchor.hasProgram() && ChalkGestureGameTests.asked(player).size() == 1, "chalk on the Anchor must ask first");
        ChalkItem.inscribe(player, center, AnchorProgramPreset.ANCHOR_PULSE.id());
        ChalkItem.drawSign(player, center, Spot.CENTER, Sign.FLAG, 0, "");
        helper.assertTrue(anchor.hasProgram() && anchor.drawing().marks().size() == 1, "the Anchor must take both the theorem and the symbol");

        use(player, center, rub);
        helper.assertTrue(anchor.hasProgram() && anchor.drawing().marks().isEmpty(), "sneaking must erase the symbol first");
        use(player, center, rub);
        helper.assertTrue(!anchor.hasProgram() && anchor.drawing().strokes().size() == 1, "and then the theorem, never the drawing");
        finish(helper, center);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theCompassDrawsWhatTheRulerBuilt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 192);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        Spot east = new Spot(4.0D, 0.0D);
        Spot west = new Spot(-4.0D, 0.0D);
        Item ruler = ModItems.RULER.get();
        Item compass = ModItems.DRAWING_COMPASS.get();
        Shape square = new Shape(4, 1);

        useInTheAir(player, compass);
        helper.assertTrue(InstrumentItem.shape(player.getMainHandItem(), player).isEmpty() && LearnedShapes.of(player).shapes().isEmpty(),
                "a compass knows only the circle at first");
        List<Spot> corners = List.of(NORTH, east, SOUTH, west, NORTH);
        for (int i = 0; i < corners.size(); i++) {
            Spot corner = corners.get(i);
            helper.runAfterDelay(10 + (long) i * PRESS_TICKS, () -> use(player, center, new Press(ruler, false, corner)));
        }
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(LearnedShapes.of(player).shapes().equals(List.of(square)), "closing a square must teach it: " + LearnedShapes.of(player));
            useInTheAir(player, compass);
            helper.assertTrue(InstrumentItem.shape(player.getMainHandItem(), player).equals(Optional.of(square)), "the compass must offer the square");
        });
        helper.runAfterDelay(60, () -> {
            anchor.setDrawing(ChalkDrawing.EMPTY);
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ModItems.CHALK.get()), -1, player.inventoryMenu.getCraftSlots());
            player.getInventory().setItem(9, ChalkPurse.with(ModItems.CHALK.get(), 3));
            use(player, center, new Press(compass, false, Spot.CENTER));
        });
        helper.runAfterDelay(70, () -> {
            use(player, center, new Press(compass, false, east));
            helper.assertTrue(anchor.drawing().isEmpty() && ChalkPurse.count(player, ModItems.CHALK.get()) == 3,
                    "a figure must be paid whole or not drawn: " + anchor.drawing());
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
        });
        helper.runAfterDelay(80, () -> {
            use(player, center, new Press(compass, false, east));
            List<DrawnFigures.Figure> figures = DrawnFigures.figures(anchor.drawing(), Spot.CENTER);
            helper.assertTrue(figures.size() == 1 && figures.getFirst().corners() == 4 && anchor.drawing().strokes().size() == 4,
                    "one use must draw all four sides: " + anchor.drawing());
            helper.assertTrue(ChalkPurse.count(player, ModItems.CHALK.get()) == 64 * ChalkPurse.whole() - 4 * 6, "and take what the ruler would");
            helper.assertTrue(!laid(player), "the compass is lifted after a figure");

            ServerPlayer other = player(helper, center);
            helper.assertTrue(InstrumentItem.shape(player.getMainHandItem(), other).isEmpty(), "in other hands it draws circles until they learn");
        });
        helper.runAfterDelay(90, () -> {
            useInTheAir(player, compass);
            helper.assertTrue(InstrumentItem.shape(player.getMainHandItem(), player).isEmpty(), "after the last figure comes the circle again");
            finish(helper, center);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theChalkInTheOtherHandGivesTheColour(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 104);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        Item ruler = ModItems.RULER.get();
        Item white = ModItems.CHALK.get();
        Item dyed = ModItems.DYED_CHALK.get(ChalkColor.ENERGY).get();
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(dyed, 8));

        helper.runAfterDelay(1, () -> use(player, center, new Press(ruler, false, NORTH)));
        helper.runAfterDelay(10, () -> {
            use(player, center, new Press(ruler, false, SOUTH));
            helper.assertTrue(anchor.drawing().strokes().equals(List.of(new Stroke.Line(NORTH, SOUTH, false, ChalkColor.ENERGY))),
                    "the line must have the colour of the chalk: " + anchor.drawing());
            helper.assertTrue(ChalkPurse.count(player, dyed) == 8 * ChalkPurse.whole() - 8 && ChalkPurse.count(player, white) == 64 * ChalkPurse.whole(), "and take that chalk");
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        });
        helper.runAfterDelay(20, () -> {
            use(player, center, new Press(ruler, false, Spot.CENTER));
            helper.assertTrue(anchor.drawing().strokes().stream().map(Stroke::color).toList().equals(List.of(ChalkColor.ENERGY, ChalkColor.WHITE)),
                    "white chalk must take the place of half of the line: " + anchor.drawing());
            helper.assertTrue(ChalkPurse.count(player, white) == 64 * ChalkPurse.whole() - 4, "without dyed chalk in the hand, white chalk is used");
        });
        helper.runAfterDelay(30, () -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(dyed, 2));
            use(player, center, new Press(dyed, false, new Spot(2.0D, 2.0D)));
            helper.assertTrue(level.getBlockState(center.offset(2, 0, 2)).isAir() && player.getMainHandItem().getCount() == 2,
                    "dyed chalk must not draw lines by hand");
            ChalkItem.drawSign(player, center, NORTH, Sign.UP, 0, "");
            helper.assertTrue(anchor.drawing().marks().size() == 1 && ChalkPurse.count(player, dyed) == 3 * ChalkPurse.whole() - 8 - Prices.BLOCKS_PER_SYMBOL.count(), "it must put symbols, with the one in use: " + ChalkPurse.count(player, dyed));
            useInTheAir(player, dyed);
            helper.assertTrue(player.getMainHandItem().getComponents().equals(new ItemStack(dyed).getComponents()), "it must hold no theorem");
            helper.assertTrue(ModBlocks.CHALK_GLYPH.get().asItem() == white, "a line on the floor is still white chalk");
            finish(helper, center);
        });
    }

    private static boolean laid(ServerPlayer player) {
        return player.getMainHandItem().has(ModDataComponents.LAID_INSTRUMENT.get());
    }

    private static void useInTheAir(ServerPlayer player, Item item) {
        if (!player.getMainHandItem().is(item)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        }
        player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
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
