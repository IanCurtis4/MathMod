package com.mathmod.ritual;

import com.mathmod.item.ChalkPurse;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatVerb.Question;
import com.mathmod.great.GreatWords;
import com.mathmod.item.LearnedShapes;
import com.mathmod.library.Does;
import com.mathmod.library.Gives;
import com.mathmod.library.RitualLibrary;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.scene.RitualLink;
import com.mathmod.scene.RitualLink.Role;
import com.mathmod.scene.RitualScene;
import com.mathmod.scene.RitualScene.Gap;
import com.mathmod.scene.RitualScenes;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/** A square between real Anchors: how it is drawn, what its corners ask for, and what the screen is told about it. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatFigureGameTests {
    private static final Shape SQUARE = new Shape(4, 1);
    /** Clockwise from the north. */
    private static final GreatFigure FIGURE = new GreatFigure(SQUARE, new Cell(0, -GreatFigure.MIN_RADIUS));
    /** Between the Lathe and the chalk window. Near the top of the world the needles of the Gnomon reach the floor of a neighbour. */
    private static final int HEIGHT = 140;
    /** Between two uses, or they are one held button. */
    private static final int PRESS_TICKS = 7;
    private static final int FLOOR_TICKS = 25;

    private GreatFigureGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 260)
    public static void aGreatFigureGoesFromAnchorToAnchor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        IntStream.range(0, 4).forEach(side -> FIGURE.floor(side).forEach(cell -> put(level, middle.offset(cell.x(), -1, cell.z()), Blocks.STONE)));
        IntStream.range(0, 4).forEach(corner -> put(level, corner(middle, corner).below(), Blocks.STONE));
        put(level, middle, ModBlocks.RUNE_ANCHOR.get());
        put(level, corner(middle, 0), ModBlocks.RUNE_ANCHOR.get());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        Item compass = ModItems.DRAWING_COMPASS.get();
        Item ruler = ModItems.RULER.get();
        Item chalk = ModItems.CHALK.get();
        int price = FIGURE.side(0).chalk();
        LearnedShapes.learn(player, SQUARE);
        player.getInventory().setItem(9, new ItemStack(chalk, 64));
        ItemStack square = new ItemStack(compass);
        square.set(ModDataComponents.COMPASS_SHAPE.get(), SQUARE.id());
        player.setItemInHand(InteractionHand.MAIN_HAND, square);

        Uses uses = new Uses(helper);
        uses.then(() -> use(player, compass, false, middle, Spot.CENTER));
        uses.then(() -> {
            use(player, compass, false, middle, FIGURE.corner(0));
            helper.assertTrue(anchor.great().filter(FIGURE::equals).isPresent() && anchor.drawing().isEmpty() && ChalkPurse.count(player, chalk) == 64 * ChalkPurse.whole(),
                    "the compass leaves a guide, which costs nothing: " + anchor.great());
        });
        uses.then(() -> use(player, ruler, false, middle, FIGURE.corner(0)));
        uses.then(() -> use(player, ruler, false, middle, FIGURE.corner(2)));
        uses.then(() -> {
            helper.assertTrue(anchor.great().orElseThrow().traced().isEmpty(), "a square has no side between opposite corners");
            use(player, ruler, false, middle, FIGURE.corner(1));
            helper.assertTrue(anchor.great().orElseThrow().traced().equals(Set.of(1)) && ChalkPurse.count(player, chalk) == 64 * ChalkPurse.whole() - price,
                    "from the last corner to a floor without an Anchor: " + anchor.great());
        });
        uses.then(() -> {
            use(player, ruler, false, middle, FIGURE.corner(0));
            helper.assertTrue(anchor.great().orElseThrow().traced().equals(Set.of(0, 1)), "the ruler goes on from there: " + anchor.great());
        });
        Spot fourth = FIGURE.side(3).from().toward(FIGURE.side(3).to(), 0.5D);
        uses.then(() -> {
            put(level, below(middle, fourth), Blocks.AIR);
            use(player, ruler, false, middle, FIGURE.corner(3));
            helper.assertTrue(anchor.great().orElseThrow().traced().equals(Set.of(0, 1)) && ChalkPurse.count(player, chalk) == 64 * ChalkPurse.whole() - 2 * price,
                    "a side needs all of its floor: " + anchor.great());
            put(level, below(middle, fourth), Blocks.STONE);
        });
        uses.then(() -> {
            use(player, ruler, false, middle, FIGURE.corner(3));
            helper.assertTrue(anchor.great().orElseThrow().traced().equals(Set.of(0, 1, 3)), "the ruler still lay on the corner before it: " + anchor.great());
        });
        Spot second = FIGURE.side(2).from().toward(FIGURE.side(2).to(), 0.4D);
        uses.then(() -> {
            use(player, chalk, false, middle, second);
            helper.assertTrue(anchor.great().orElseThrow().closed(), "chalk traces the guide under it: " + anchor.great());
        });
        uses.then(() -> {
            use(player, chalk, true, middle, second);
            helper.assertTrue(!anchor.great().orElseThrow().traced().contains(2), "sneaking takes it back to the guide: " + anchor.great());
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).great().equals(anchor.great()), "it is saved: " + RitualGameTests.reloaded(level, anchor).great());
        });
        uses.then(() -> put(level, below(middle, FIGURE.side(0).from().toward(FIGURE.side(0).to(), 0.5D)), Blocks.AIR));
        uses.after(FLOOR_TICKS, () -> {
            helper.assertTrue(!anchor.great().orElseThrow().traced().contains(0) && anchor.great().orElseThrow().traced().contains(1),
                    "chalk without a floor falls, and only that side: " + anchor.great());
            clear(level, middle, player);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theCornersOfAGreatFigureAreWholeDrawings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        // No other test of this height stands here, and nothing asks for a floor in one tick.
        BlockPos middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT + 2, (origin.getZ() & ~15) + 8);
        put(level, middle, ModBlocks.RUNE_ANCHOR.get());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        try {
            anchor.setGreat(FIGURE);
            helper.assertTrue(trouble(anchor.execute(level, player)).equals("open") && anchor.speaks() && anchor.altar(level).isEmpty(), "it is only a guide");
            GreatFigure closed = new GreatFigure(SQUARE, FIGURE.first(), Set.of(0, 1, 2, 3));
            anchor.setGreat(closed);
            ProgramExecutionResult alone = anchor.execute(level, player);
            helper.assertTrue(trouble(alone).equals("no_start"), "who is asked for first: " + alone);

            RitualScene empty = RitualScenes.read(player, middle).orElseThrow();
            helper.assertTrue(empty.gaps().stream().map(Gap::expected).toList().equals(List.<Block>of(ModBlocks.RUNE_ANCHOR.get(), ModBlocks.RUNE_ANCHOR.get(),
                    ModBlocks.RUNE_ANCHOR.get(), ModBlocks.REMAINDER_CISTERN.get())), "four places wait for something: " + empty.gaps());
            helper.assertTrue(empty.links().stream().map(RitualLink::role).toList().equals(List.of(Role.EMPTY, Role.EMPTY, Role.EMPTY, Role.EMPTY)), "and the screen names them");

            put(level, corner(middle, 2), ModBlocks.RUNE_ANCHOR.get());
            RuneAnchorBlockEntity state = (RuneAnchorBlockEntity) level.getBlockEntity(corner(middle, 2));
            state.setDrawing(keeps());
            put(level, corner(middle, 0), ModBlocks.REMAINDER_CISTERN.get());
            var reading = GreatFigures.read(level, middle, closed);
            helper.assertTrue(reading.corners().stream().filter(corner -> corner.given().isPresent()).allMatch(corner -> corner.right()
                            && (corner.index() == 2 && corner.question() == Question.STATE || corner.index() == 0 && corner.question() == Question.HOW_LONG)),
                    "the questions turn to what is there: " + reading);

            RitualScene scene = RitualScenes.read(player, middle).orElseThrow();
            helper.assertTrue(scene.great().orElseThrow().rooms().get(2) > 3.0D && scene.drawing().strokes().size() == 4, "the sides leave room for the drawing: " + scene.great());
            helper.assertTrue(scene.great().orElseThrow().formula(scene.links()).clauses().getFirst().pieces().stream().map(piece -> piece.usual()).toList().equals(List.of(true, false, true, false)),
                    "two of the four are answered: " + scene.great().orElseThrow().formula(scene.links()));
            helper.assertTrue(scene.links().stream().anyMatch(link -> link.role() == Role.CORNER && link.to().equals(Optional.of(state.getBlockPos()))), "it leads into the drawing");
            RitualLink back = RitualLinks.of(player, state).stream().filter(link -> link.role() == Role.WHOLE).findFirst().orElseThrow();
            helper.assertTrue(back.to().orElseThrow().equals(middle), "and the drawing leads back: " + back);
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            RitualScene.STREAM_CODEC.encode(buffer, scene);
            RitualScene.STREAM_CODEC.encode(buffer, scene);
            RitualScene told = RitualScene.STREAM_CODEC.decode(buffer);
            helper.assertTrue(told.great().equals(scene.great()) && told.drawing().equals(scene.drawing()) && RitualScene.STREAM_CODEC.decode(buffer).equals(told) && !buffer.isReadable(), "the client is told the same: " + told.great());

            var entry = RitualLibrary.at(level, middle).orElseThrow();
            helper.assertTrue(entry.does() == Does.GREAT && entry.gives() == Gives.GREAT, "the library lists it: " + entry);

            put(level, corner(middle, 3), ModBlocks.RUNE_ANCHOR.get());
            RuneAnchorBlockEntity wrong = (RuneAnchorBlockEntity) level.getBlockEntity(corner(middle, 3));
            wrong.setDrawing(keeps());
            put(level, corner(middle, 2), Blocks.AIR);
            put(level, corner(middle, 1), ModBlocks.REMAINDER_CISTERN.get());
            put(level, corner(middle, 0), Blocks.AIR);
            ProgramExecutionResult refused = anchor.execute(level, player);
            helper.assertTrue(trouble(refused).equals("no_start"), "a state and what pays: " + refused);
            put(level, corner(middle, 2), ModBlocks.REMAINDER_CISTERN.get());
            refused = anchor.execute(level, player);
            helper.assertTrue(trouble(refused).equals("wrong_corner"), "two that pay are one too many: " + refused);
            helper.assertTrue(RitualScenes.read(player, middle).orElseThrow().gaps().stream().filter(Gap::wrong).count() == 1L, "and the model says which one");
            wrong.setDrawing(ChalkDrawing.EMPTY);
            wrong.setGreat(new GreatFigure(SQUARE, new Cell(-12, 0)));
            put(level, corner(middle, 1), Blocks.AIR);
            put(level, corner(middle, 2), Blocks.AIR);
            helper.assertTrue(trouble(anchor.execute(level, player)).equals("nested"), "rituals only go one level deep");
        } finally {
            clear(level, middle, player);
        }
        helper.succeed();
    }

    // ---- helpers

    private static String trouble(ProgramExecutionResult result) {
        return result.success() ? "" : result.messageKey().replace(GreatWords.KEY + "trouble.", "");
    }

    private static ChalkDrawing keeps() {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -3.0D), false).drawing();
        List<Spot> corners = IntStream.rangeClosed(0, 4).mapToObj(corner -> Spot.CENTER.at(3.0D, Math.PI * corner / 2.0D)).toList();
        for (int side = 0; side < 4; side++) {
            drawing = drawing.line(corners.get(side), corners.get(side + 1), false).drawing();
        }
        return drawing.mark(new Mark(corners.get(0), Sign.SELF, 0)).drawing().mark(new Mark(corners.get(1), Sign.SWIFTNESS, 0)).drawing();
    }

    private static BlockPos corner(BlockPos middle, int corner) {
        return GreatFigures.place(middle, FIGURE, corner);
    }

    private static BlockPos below(BlockPos middle, Spot spot) {
        return middle.offset((int) Math.round(spot.x()), -1, (int) Math.round(spot.z()));
    }

    private static void put(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void use(ServerPlayer player, Item item, boolean sneaking, BlockPos middle, Spot spot) {
        if (!player.getMainHandItem().is(item)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        }
        player.setShiftKeyDown(sneaking);
        Vec3 point = new Vec3(middle.getX() + 0.5D + spot.x(), middle.getY(), middle.getZ() + 0.5D + spot.z());
        BlockPos at = BlockPos.containing(point);
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(point, Direction.UP, player.level().getBlockState(at).isAir() ? at.below() : at, false));
        player.setShiftKeyDown(false);
    }

    private static void clear(ServerLevel level, BlockPos middle, ServerPlayer player) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-14, -1, -14), middle.offset(14, 0, 14))) {
            put(level, pos, Blocks.AIR);
        }
        RitualGameTests.finish(level, middle, player);
    }

    /** One use after the other, each some ticks later. */
    private static final class Uses {
        private final GameTestHelper helper;
        private int tick = 1;

        private Uses(GameTestHelper helper) {
            this.helper = helper;
        }

        private void then(Runnable use) {
            after(PRESS_TICKS, use);
        }

        private void after(int ticks, Runnable use) {
            tick += ticks;
            helper.runAfterDelay(tick, use);
        }
    }
}
