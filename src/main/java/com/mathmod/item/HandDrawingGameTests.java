package com.mathmod.item;

import com.mathmod.tables.Prices;
import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SheetDrawing;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.network.OpenLinePayload;
import com.mathmod.network.OpenSignsPayload;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.ritual.KeptCircle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;

/** Figures drawn block by block, with symbols on their corners: they act, with their bonus, and the drawings of before stay as they were. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HandDrawingGameTests {
    private static final String BATCH = "hand_drawing_";
    private static final int HEIGHT = 270;
    private static final int RADIUS = 7;
    /** Longer than the pause that tells two presses of the button apart. */
    private static final int PRESS_TICKS = 7;
    private static final Spot WHO = new Spot(0.0D, -4.0D);
    private static final Spot WHERE = new Spot(3.0D, 2.0D);
    private static final Spot MUCH = new Spot(-3.0D, 2.0D);
    private static final String[] TRIANGLE = {
            "...x...",
            "...x...",
            "..x.x..",
            "..x.x..",
            ".x...x.",
            ".x...x.",
            "xxxxxxx"};

    private HandDrawingGameTests() {
    }

    /** The whole way of a player: a line of blocks, a symbol on each corner, amethyst and a touch. */
    @GameTest(template = "empty", batch = BATCH + 1, timeoutTicks = 100)
    public static void handTrianglePushesWithItsBonus(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        for (int z = 0; z < TRIANGLE.length; z++) {
            for (int x = 0; x < TRIANGLE[z].length(); x++) {
                if (TRIANGLE[z].charAt(x) == 'x') {
                    chalk(player, center.offset(x - 3, -1, z - 4), false);
                }
            }
        }
        helper.assertTrue(ChalkPurse.count(player, ModItems.CHALK.get()) == 64 * ChalkPurse.whole() - 17 && anchor.drawing().isEmpty() && !anchor.speaks(), "a line alone says nothing: " + player.getMainHandItem());
        helper.startSequence()
                .thenExecuteAfter(PRESS_TICKS, () -> {
                    chalk(player, at(center, WHO), false);
                    helper.assertTrue(ChalkGestureGameTests.asked(player).equals(List.of(new OpenSignsPayload(center, WHO, ""))), "chalk on the line asks for a symbol: " + ChalkGestureGameTests.asked(player));
                    ChalkItem.drawSign(player, center, WHO, Sign.SELF, 0, "");
                    helper.assertTrue(isCorner(level, at(center, WHO)), "the symbol makes the block a corner");
                    helper.assertTrue(anchor.circle().trouble().problem() == CircleReading.Problem.HAND_FEW_CORNERS, "one corner is no figure: " + anchor.circle());
                    ChalkItem.drawSign(player, center, WHERE, Sign.UP, 0, "");
                    ChalkItem.drawSign(player, center, MUCH, Sign.IMPULSE, 4, "");
                    helper.assertTrue(ChalkPurse.count(player, ModItems.CHALK.get()) == 64 * ChalkPurse.whole() - 17 - 3 * Prices.BLOCKS_PER_SYMBOL.count(), "each symbol takes its chalk");
                    helper.assertTrue(anchor.circle().found() && anchor.circle().phrases().getFirst().kind() == Kind.PUSH && anchor.circle().phrases().getFirst().dots(Question.HOW_MUCH, 4) == 5,
                            "five dots for four: " + anchor.circle());

                    ItemEntity offering = drop(level, center);
                    int shards = CirclePayment.amethyst(CirclePayment.price(anchor.circle()));
                    helper.assertTrue(shards == CirclePayment.amethyst(CirclePayment.price(CircleReading.of(exact()))), "the price is that of ruler and compass: " + shards);
                    ProgramExecutionResult result = anchor.execute(level, player);
                    helper.assertTrue(result.success() && offering.getItem().getCount() == 64 - shards && player.getDeltaMovement().distanceTo(new Vec3(0.0D, 1.5D * 5.0D / 8.0D, 0.0D)) < 0.001D,
                            "it must push with five eighths: " + result + ", " + player.getDeltaMovement());

                    // The same figure of ruler and compass has no bonus.
                    player.setDeltaMovement(Vec3.ZERO);
                    anchor.setDrawing(exact());
                    helper.assertTrue(anchor.hand().isEmpty() && anchor.execute(level, player).success() && player.getDeltaMovement().distanceTo(new Vec3(0.0D, 0.75D, 0.0D)) < 0.001D,
                            "with ruler and compass it is four: " + player.getDeltaMovement());
                    finish(helper, center, offering);
                });
    }

    /** The same crooked triangle says three numbers, as its symbols go from corner to corner. */
    @GameTest(template = "empty", batch = BATCH + 6)
    public static void handCrookedTrianglePushesWithItsAngle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        List<Spot> corners = List.of(new Spot(0.0D, -6.0D), new Spot(4.0D, 3.0D), new Spot(-1.0D, 3.0D));
        for (int i = 0; i < 3; i++) {
            Spot from = corners.get(i);
            Spot to = corners.get((i + 1) % 3);
            int blocks = (int) Math.max(Math.abs(to.x() - from.x()), Math.abs(to.z() - from.z()));
            for (int block = 0; block < blocks; block++) {
                Spot on = from.toward(to, (double) block / blocks);
                chalk(player, center.offset((int) Math.round(on.x()), -1, (int) Math.round(on.z())), false);
            }
        }
        ItemEntity offering = drop(level, center);
        int[] opens = {4, 1, 3};
        for (int first = 0; first < 3; first++) {
            ChalkItem.drawSign(player, center, corners.get(first), Sign.SELF, 0, "");
            ChalkItem.drawSign(player, center, corners.get((first + 1) % 3), Sign.UP, 0, "");
            // Whatever a player sends, the shape is what counts.
            ChalkItem.drawSign(player, center, corners.get((first + 2) % 3), Sign.ANGLE, 8, "");
            player.setDeltaMovement(Vec3.ZERO);
            ProgramExecutionResult result = anchor.execute(level, player);
            double push = 1.5D * (opens[first] + 1) / 8.0D;
            helper.assertTrue(result.success() && Math.abs(player.getDeltaMovement().y - push) < 0.001D, "from corner " + first + " it must push with " + push + ": " + result + ", " + player.getDeltaMovement() + ", " + anchor.circle());
        }
        ChalkItem.drawSign(player, center, corners.get(1), Sign.IMPULSE, 4, "");
        helper.assertTrue(anchor.circle().trouble() != null && anchor.circle().trouble().problem() == CircleReading.Problem.HAND_UNEVEN, "without the symbol it is only crooked: " + anchor.circle());
        finish(helper, center, offering);
    }

    @GameTest(template = "empty", batch = BATCH + 2, timeoutTicks = 100)
    public static void handDrawingBreaksAndIsRubbedOutPieceByPiece(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = triangle(level, center);
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center);
        helper.assertTrue(anchor.circle().found(), "it must be read: " + anchor.circle());

        level.removeBlock(center.offset(0, 0, 2), false);
        ProgramExecutionResult open = anchor.execute(level, player);
        helper.assertTrue(!open.success() && open.messageKey().endsWith("circle.hand_open") && offering.getItem().getCount() == 64, "a hole must be told, and nothing paid: " + open);
        helper.assertTrue(anchor.drawing().marks().size() == 3, "the symbols stay");
        line(level, center.offset(0, 0, 2));
        helper.assertTrue(anchor.execute(level, player).success(), "a closed line works again");

        chalk(player, at(center, MUCH), true);
        helper.assertTrue(anchor.drawing().marks().size() == 2 && isCorner(level, at(center, MUCH)), "sneaking takes the symbol first, and leaves the corner: " + anchor.drawing());
        helper.assertTrue(anchor.circle().found() && anchor.circle().phrases().getFirst().dots(Question.HOW_MUCH, 4) == 5, "an empty corner has the usual answer, and the bonus");
        ChalkItem.markLine(player, at(center, MUCH), false);
        helper.assertTrue(anchor.execute(level, player).messageKey().endsWith("circle.hand_corner_missing"), "a corner that is not marked is told: " + anchor.circle());
        chalk(player, at(center, WHERE), true);
        chalk(player, at(center, WHERE), true);
        helper.assertTrue(level.getBlockState(at(center, WHERE)).isAir() && anchor.drawing().marks().size() == 1, "then the line goes");
        level.removeBlock(at(center, WHO), false);
        helper.assertTrue(anchor.drawing().isEmpty(), "and a symbol goes with the block under it: " + anchor.drawing());
        finish(helper, center, offering);
    }

    @GameTest(template = "empty", batch = BATCH + 3)
    public static void handStateLastsLongerAndNoCopyKeepsTheBonus(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        Spot[] corners = {new Spot(0.0D, -4.0D), new Spot(4.0D, 0.0D), new Spot(0.0D, 4.0D), new Spot(-4.0D, 0.0D)};
        Sign[] signs = {Sign.SELF, Sign.SWIFTNESS, Sign.AMOUNT, Sign.TIME};
        ChalkDrawing marks = ChalkDrawing.EMPTY;
        ChalkDrawing exact = ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, corners[0], false, ChalkColor.WHITE).drawing();
        for (int i = 0; i < 4; i++) {
            for (int step = 0; step < 4; step++) {
                line(level, at(center, corners[i].toward(corners[(i + 1) % 4], step / 4.0D)));
            }
            Mark mark = new Mark(corners[i], signs[i], i < 2 ? 0 : 4);
            corner(level, at(center, corners[i]));
            marks = marks.mark(mark).drawing();
            exact = exact.mark(mark).drawing();
        }
        anchor.setDrawing(marks);
        CircleReading ruled = CircleReading.of(exact);
        int period = new KeptCircle(ruled).period();
        helper.assertTrue(anchor.circle().found() && new KeptCircle(anchor.circle()).period() == period * 5 / 4, "five eighths of the time: " + anchor.circle() + ", " + period);
        helper.assertTrue(CirclePayment.price(anchor.circle()).equals(CirclePayment.price(ruled)), "for the same price");

        CircleReading copy = CircleReading.of(SheetDrawing.load(SheetDrawing.save(anchor.said())));
        helper.assertTrue(copy.found() && new KeptCircle(copy).period() == period, "a copy has no bonus: " + copy);
        ServerPlayer player = player(helper, center);
        ChalkFunction function = ChalkFunction.of(anchor.said()).orElseThrow();
        ChalkScribe.Work work = ChalkScribe.work(player, anchor, function);
        helper.assertTrue(work.obstacle().filter(ChalkScribe.Obstacle.BY_HAND::equals).isPresent(), "the window says that it is there by hand: " + work);
        ChalkDrawing before = anchor.drawing();
        ChalkScribe.write(player, center, function, true);
        ChalkScribe.write(player, center, function, false);
        helper.assertTrue(anchor.drawing() == before && anchor.plan().isEmpty() && player.getMainHandItem().getCount() == 64, "and changes nothing");

        // The world is closed and opened again.
        var saved = anchor.saveWithoutMetadata(level.registryAccess());
        level.removeBlock(center, false);
        RuneAnchorBlockEntity loaded = anchor(level, center);
        loaded.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(loaded.circle().found() && new KeptCircle(loaded.circle()).period() == period * 5 / 4, "it must say the same after a load: " + loaded.circle());
        finish(helper, center);
    }

    /** What worlds have already: corners that only give a ready theorem its size and turn, and lines that say nothing. */
    @GameTest(template = "empty", batch = BATCH + 4, timeoutTicks = 100)
    public static void handFiguresOfReadyTheoremsStayAsTheyWere(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = triangle(level, center);
        anchor.setDrawing(ChalkDrawing.EMPTY);
        helper.assertTrue(!anchor.speaks() && anchor.hand().isEmpty() && anchor.circle().equals(CircleReading.of(ChalkDrawing.EMPTY)), "corners without symbols say nothing by themselves");
        // A circle of ruler and compass around lines of blocks reads as before.
        ChalkDrawing round = exact().circle(Spot.CENTER, new Spot(0.0D, -5.0D), false).drawing();
        anchor.setDrawing(round);
        helper.assertTrue(anchor.hand().isEmpty() && anchor.circle().equals(CircleReading.of(round)), "and change no exact drawing: " + anchor.circle());
        anchor.setDrawing(ChalkDrawing.EMPTY);
        anchor.setProgram(AnchorProgramPreset.FIGURE_SWEEP);
        var figure = AnchorFigure.read(level, center);
        helper.assertTrue(figure.found() && figure.figure().corners() == 3 && figure.figure().step() == 1, "the theorem still gets its figure: " + figure);
        ServerPlayer player = player(helper, center);
        chalk(player, at(center, WHO), false);
        helper.assertTrue(ChalkGestureGameTests.asked(player).equals(List.of(new OpenLinePayload(at(center, WHO)))), "there, chalk only asks for a corner: " + ChalkGestureGameTests.asked(player));
        ChalkItem.drawSign(player, center, WHO, Sign.SELF, 0, "");
        helper.assertTrue(anchor.drawing().isEmpty() && player.getMainHandItem().getCount() == 64, "and no symbol goes on it");
        finish(helper, center);
    }

    /** Two Anchors side by side, each with its own line. */
    @GameTest(template = "empty", batch = BATCH + 5)
    public static void handDrawingOfANeighbourIsNotInTheWay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        BlockPos one = center.west(4);
        BlockPos other = center.east(4);
        RuneAnchorBlockEntity first = triangle(level, one);
        RuneAnchorBlockEntity second = triangle(level, other);
        helper.assertTrue(first.circle().found() && second.circle().found() && first.circle().phrases().size() == 1, "both must be read: " + first.circle() + ", " + second.circle());
        helper.assertTrue(AnchorDrawing.handSpot(level, at(other, MUCH)).orElseThrow().anchor() == second, "a line belongs to the nearest Anchor");
        level.removeBlock(at(other, WHO), false);
        helper.assertTrue(first.drawing().marks().size() == 3 && second.drawing().marks().size() == 2, "a block takes only its own symbol with it");
        finish(helper, center);
    }

    // ---- world

    private static ChalkDrawing exact() {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.figure(new Shape(3, 1), Spot.CENTER, WHO, false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.SELF, Sign.UP, Sign.IMPULSE};
        for (int i = 0; i < 3; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(4.0D, Math.PI * 2.0D * i / 3.0D), signs[i], i == 2 ? 4 : 0)).drawing();
        }
        return drawing;
    }

    /** Put there without a player. */
    private static RuneAnchorBlockEntity triangle(ServerLevel level, BlockPos center) {
        for (int z = 0; z < TRIANGLE.length; z++) {
            for (int x = 0; x < TRIANGLE[z].length(); x++) {
                if (TRIANGLE[z].charAt(x) == 'x') {
                    line(level, center.offset(x - 3, 0, z - 4));
                }
            }
        }
        RuneAnchorBlockEntity anchor = anchor(level, center);
        List.of(WHO, WHERE, MUCH).forEach(spot -> corner(level, at(center, spot)));
        anchor.setDrawing(ChalkDrawing.EMPTY.mark(new Mark(WHO, Sign.SELF, 0)).drawing().mark(new Mark(WHERE, Sign.UP, 0)).drawing().mark(new Mark(MUCH, Sign.IMPULSE, 4)).drawing());
        return anchor;
    }

    private static void line(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModBlocks.CHALK_GLYPH.get().defaultBlockState());
    }

    private static void corner(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, level.getBlockState(pos).setValue(ChalkGlyphBlock.CORNER, true));
    }

    private static boolean isCorner(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get()) && level.getBlockState(pos).getValue(ChalkGlyphBlock.CORNER);
    }

    private static BlockPos at(BlockPos center, Spot spot) {
        return center.offset((int) Math.round(spot.x()), 0, (int) Math.round(spot.z()));
    }

    /** Chalk on the top of a block, as a new press or as one that is held. */
    private static void chalk(ServerPlayer player, BlockPos pos, boolean sneaks) {
        player.setShiftKeyDown(sneaks);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5D), Direction.UP, pos, false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        player.setShiftKeyDown(false);
    }

    private static BlockPos floor(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        clear(helper.getLevel(), center);
        BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, -1, RADIUS))
                .forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        return center;
    }

    private static RuneAnchorBlockEntity anchor(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos near) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(near.getX() + 0.5D, near.getY() + 1.0D, near.getZ() + 0.5D);
        player.setDeltaMovement(Vec3.ZERO);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 64));
        return player;
    }

    private static ItemEntity drop(ServerLevel level, BlockPos anchor) {
        ItemEntity entity = new ItemEntity(level, anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64), 0.0D, 0.0D, 0.0D);
        entity.setNeverPickUp();
        level.addFreshEntity(entity);
        return entity;
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 2, RADIUS))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center, ItemEntity... items) {
        for (ItemEntity item : items) {
            item.discard();
        }
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
