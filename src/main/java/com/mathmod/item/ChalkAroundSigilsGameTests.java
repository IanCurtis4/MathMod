package com.mathmod.item;

import com.mathmod.tables.Prices;
import com.mathmod.MathMod;
import com.mathmod.block.PlaceSigilBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.great.GreatFigure;
import com.mathmod.place.PlaceValue;
import com.mathmod.place.PlaceValues;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;
import java.util.Set;

/** The sigil of a value is chalk that the place needs: nothing draws over it, and what is refused costs nothing. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChalkAroundSigilsGameTests {
    private static final String BATCH = "chalk_around_sigils_";
    private static final int HEIGHT = 220;
    private static final int RADIUS = 13;
    private static final int STACK = 64;
    /** The same in blocks of line. */
    private static final int CHALK = STACK * ChalkPurse.whole();
    /** Longer than the pause that tells two presses of the button apart. */
    private static final int PRESS_TICKS = 7;
    private static final Spot NORTH = new Spot(0.0D, -4.0D);

    private ChalkAroundSigilsGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1, timeoutTicks = 120)
    public static void sigilStopsRulerAndCompassButNoGuide(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        BlockPos home = center.north(3);
        sigil(level, home);
        Item ruler = ModItems.RULER.get();
        Item compass = ModItems.DRAWING_COMPASS.get();
        Runnable[] presses = {
                () -> use(player, ruler, false, center, Spot.CENTER),
                () -> {
                    use(player, ruler, false, center, NORTH);
                    untouched(helper, anchor, player, home, "a line of the ruler");
                    helper.assertTrue(player.getMainHandItem().has(ModDataComponents.LAID_INSTRUMENT.get()), "the ruler stays where it lay");
                },
                () -> use(player, compass, false, center, Spot.CENTER),
                () -> {
                    use(player, compass, false, center, new Spot(3.0D, 0.0D));
                    untouched(helper, anchor, player, home, "a circle of the compass");
                },
                () -> {
                    use(player, compass, true, center, new Spot(3.0D, 0.0D));
                    helper.assertTrue(anchor.drawing().strokes().size() == 1 && anchor.drawing().strokes().getFirst().guide() && chalk(player) == CHALK && known(level, home),
                            "a guide leaves no chalk, so it may go over the sigil: " + anchor.drawing());
                    anchor.setDrawing(ChalkDrawing.EMPTY);
                },
                () -> use(player, compass, false, center, Spot.CENTER),
                () -> {
                    level.setBlockAndUpdate(home, Blocks.AIR.defaultBlockState());
                    use(player, compass, false, center, new Spot(3.0D, 0.0D));
                    helper.assertTrue(anchor.drawing().strokes().size() == 1 && !anchor.drawing().strokes().getFirst().guide() && chalk(player) < CHALK,
                            "without the sigil the same press draws: " + anchor.drawing());
                    finish(helper, center);
                }
        };
        for (int i = 0; i < presses.length; i++) {
            helper.runAfterDelay(1 + (long) i * PRESS_TICKS, presses[i]);
        }
    }

    @GameTest(template = "empty", batch = BATCH + 2)
    public static void sigilStopsSymbolsTheGoldenGuideAndTheWindow(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center.south());
        ItemStack chalk = player.getMainHandItem();
        ChalkFunction function = ChalkFunction.FIRST;
        ChalkDrawing wanted = function.over(ChalkDrawing.EMPTY);
        Spot corner = wanted.marks().stream().filter(mark -> !mark.spot().same(Spot.CENTER)).findFirst().orElseThrow().spot();
        BlockPos home = center.offset((int) Math.round(corner.x()), 0, (int) Math.round(corner.z()));
        sigil(level, home);

        ChalkScribe.write(player, center, function, true);
        untouched(helper, anchor, player, home, "the window");
        helper.assertTrue(ChalkScribe.work(player, anchor, function).obstacle().filter(ChalkScribe.Obstacle.ON_VALUE::equals).isPresent(), "and it must say why");

        ChalkScribe.write(player, center, function, false);
        helper.assertTrue(anchor.plan().whole() && known(level, home), "the golden guide is no chalk, so it may lie there");
        Stroke over = anchor.plan().strokes().stream().filter(stroke -> stroke.distanceTo(corner) < Spot.SAME).findFirst().orElseThrow();
        Stroke.Line line = (Stroke.Line) over;
        ChalkGuide.trace(anchor, line.from().toward(line.to(), 0.5D), player, chalk);
        untouched(helper, anchor, player, home, "tracing a line of the guide");

        anchor.setDrawing(new ChalkDrawing(wanted.strokes(), List.of()));
        ChalkItem.drawSign(player, center, corner, Sign.SELF, 0, "");
        helper.assertTrue(anchor.drawing().marks().isEmpty() && chalk(player) == CHALK && known(level, home), "a symbol must not cover the sigil: " + anchor.drawing().marks());
        level.setBlockAndUpdate(home, Blocks.AIR.defaultBlockState());
        ChalkItem.drawSign(player, center, corner, Sign.SELF, 0, "");
        helper.assertTrue(anchor.drawing().marks().size() == 1 && chalk(player) == CHALK - Prices.BLOCKS_PER_SYMBOL.count(), "without the sigil it goes there: " + anchor.drawing().marks());
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 3)
    public static void sigilAndTheSideOfAGreatFigureStayApart(GameTestHelper helper) {
        BlockPos center = floor(helper);
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(level, center);
        GreatFigure figure = new GreatFigure(new Shape(4, 1), new Cell(0, -GreatFigure.MIN_RADIUS));
        anchor.setGreat(figure);
        ServerPlayer player = player(helper, center);
        Spot middle = figure.side(0).from().toward(figure.side(0).to(), 0.5D);
        BlockPos home = center.offset((int) Math.round(middle.x()), 0, (int) Math.round(middle.z()));
        sigil(level, home);
        Spot beside = figure.side(0).from().toward(figure.side(0).to(), 0.25D);
        // Chalk on the side, away from the sigil. Neither of the two corners has an Anchor, which a trace with chalk does not need.
        player.moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 2.5D);
        use(player, ModItems.CHALK.get(), false, center, beside);
        helper.assertTrue(anchor.great().orElseThrow().traced().isEmpty() && chalk(player) == CHALK && known(level, home), "no side goes over a sigil: " + anchor.great() + " " + chalk(player));

        level.setBlockAndUpdate(home, Blocks.AIR.defaultBlockState());
        anchor.setGreat(figure.with(0));
        player.moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D);
        PlaceScribe.write(player, false, "casa");
        helper.assertTrue(level.getBlockState(home).isAir() && chalk(player) == CHALK, "and no sigil goes on a side in chalk");
        anchor.setGreat(figure);
        PlaceScribe.write(player, false, "casa");
        helper.assertTrue(known(level, home) && anchor.great().orElseThrow().traced().equals(Set.of()), "a side that is only a guide leaves the floor free");
        finish(helper, center);
    }

    private static void untouched(GameTestHelper helper, RuneAnchorBlockEntity anchor, ServerPlayer player, BlockPos home, String what) {
        helper.assertTrue(anchor.drawing().isEmpty() && chalk(player) == CHALK && known(helper.getLevel(), home),
                what + " must stop at the sigil and spend nothing: " + anchor.drawing() + ", chalk " + chalk(player));
    }

    private static boolean known(ServerLevel level, BlockPos home) {
        return PlaceValues.named(level, home, "casa").filter(known -> known.sigil().equals(home)).isPresent();
    }

    private static void sigil(ServerLevel level, BlockPos home) {
        level.setBlockAndUpdate(home, ModBlocks.PLACE_SIGIL.get().defaultBlockState());
        ((PlaceSigilBlockEntity) level.getBlockEntity(home)).write(new PlaceValue("casa", new PlaceValue.Point(home, level.dimension())));
    }

    private static int chalk(ServerPlayer player) {
        return ChalkPurse.count(player, ModItems.CHALK.get());
    }

    /** The item stays in the hand between two presses, because it remembers where it was laid. The chalk is in the pack. */
    private static void use(ServerPlayer player, Item item, boolean sneaking, BlockPos center, Spot spot) {
        if (!player.getMainHandItem().is(item)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), STACK));
        }
        player.setShiftKeyDown(sneaking);
        Vec3 point = new Vec3(center.getX() + 0.5D + spot.x(), center.getY(), center.getZ() + 0.5D + spot.z());
        BlockPos clicked = spot.same(Spot.CENTER) ? center : BlockPos.containing(point).below();
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, Direction.UP, clicked, false));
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

    private static ServerPlayer player(GameTestHelper helper, BlockPos at) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
        return player;
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 2, RADIUS))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center) {
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
