package com.mathmod.item;

import com.mathmod.tables.Prices;
import com.mathmod.MathMod;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading.Notice;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.Lessons;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.knowledge.PlayerKnowledge;
import com.mathmod.network.OpenFunctionPayload;
import com.mathmod.network.OpenSignsPayload;
import com.mathmod.network.WriteFunctionPayload;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.util.NamespacedId;
import java.util.Set;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.minecraft.world.entity.item.ItemEntity;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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

/** The chalk window as the server sees it: a function comes in, and the floor, the chalk and the refusals are worked out here. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChalkWindowGameTests {
    private static final String BATCH = "chalk_window_";
    private static final int HEIGHT = 180;
    private static final int RADIUS = 10;
    private static final int PRESS_TICKS = 8;
    private static final int STACK = 40;
    /** The same in blocks of line. */
    private static final int CHALK = STACK * ChalkPurse.whole();

    private ChalkWindowGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1)
    public static void windowGuideIsFreeAndChalkTakesThePriceOfTheTools(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper.getLevel(), center);
        ServerPlayer player = player(helper, center);
        ChalkFunction function = push(Sign.UP, 4);

        ChalkScribe.write(player, center, function, false);
        helper.assertTrue(anchor.drawing().isEmpty() && anchor.plan().whole() && chalk(player) == CHALK, "a guide must cost nothing and draw nothing");
        int price = anchor.plan().chalk();
        int tools = function.drawing().strokes().stream().mapToInt(Stroke::chalk).sum() + function.drawing().marks().size() * Prices.BLOCKS_PER_SYMBOL.count();
        helper.assertTrue(price == tools, "the price must be that of the tools: " + price + " and " + tools);
        helper.assertTrue(ChalkFunction.of(anchor.plan().traced(anchor.drawing())).equals(Optional.of(function)), "the guide must say the function");

        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(function.isSaidBy(anchor.drawing()), "the floor must say the function: " + anchor.drawing());
        helper.assertTrue(anchor.plan().isEmpty() && chalk(player) == CHALK - price, "and the chalk must be paid once: " + chalk(player));
        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(chalk(player) == CHALK - price, "a drawing that is there costs nothing more");

        // Another symbol on the same figure only takes the price of the symbol.
        ChalkDrawing before = anchor.drawing();
        ChalkScribe.write(player, center, push(Sign.AHEAD, 4), true);
        helper.assertTrue(push(Sign.AHEAD, 4).isSaidBy(anchor.drawing()) && anchor.drawing().strokes().equals(before.strokes()) && chalk(player) == CHALK - price - Prices.BLOCKS_PER_SYMBOL.count(),
                "one symbol must take the chalk of one: " + chalk(player));
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 2)
    public static void windowRubsNothingOutByItself(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper.getLevel(), center);
        ServerPlayer player = player(helper, center);
        ChalkScribe.write(player, center, push(Sign.UP, 4), true);
        ChalkDrawing drawn = anchor.drawing();
        int left = chalk(player);
        ChalkFunction state = new ChalkFunction(List.of(new Phrase(Kind.KEEP, Spot.CENTER,
                List.of(symbol(Sign.SELF), symbol(Sign.SWIFTNESS), new Answer.Usual(), new Answer.Usual()), null)), List.of(), 0.0D, 0.0D, Optional.empty());

        ChalkScribe.write(player, center, state, true);
        helper.assertTrue(anchor.drawing().equals(drawn) && chalk(player) == left, "a triangle in the way must stay, and nothing be paid");
        ChalkScribe.write(player, center, state, false);
        helper.assertTrue(anchor.drawing().equals(drawn) && !anchor.plan().isEmpty(), "but the guide of the square may wait there");

        anchor.setDrawing(ChalkDrawing.EMPTY);
        ChalkScribe.write(player, center, state, true);
        helper.assertTrue(state.isSaidBy(anchor.drawing()), "on a clean floor it must be drawn");
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 3)
    public static void windowIsRefusedByTheServer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        ChalkFunction function = push(Sign.UP, 4);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        refused(helper, player, anchor, function, "a hand without chalk");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DYED_CHALK.get(ChalkColor.DYED.getFirst()).get(), STACK));
        refused(helper, player, anchor, function, "dyed chalk");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
        player.moveTo(center.getX() + 30.5D, center.getY(), center.getZ() + 0.5D);
        refused(helper, player, anchor, function, "a player far away");
        player.moveTo(center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
        player.setGameMode(GameType.ADVENTURE);
        refused(helper, player, anchor, function, "a player who may not build");
        player.setGameMode(GameType.SURVIVAL);
        // No choice leads to a push toward a measure, or to a function that does nothing.
        refused(helper, player, anchor, push(Sign.COUNT, 0), "a function that nobody can read");
        refused(helper, player, anchor, new ChalkFunction(List.of(), List.of(), 0.0D, 0.0D, Optional.empty()), "an empty function");
        refused(helper, player, anchor, new ChalkFunction(List.of(new Phrase(Kind.KEEP, Spot.CENTER, List.of(new Answer.Symbol(Sign.BLOCK, 0, "mathmod:nothing"), symbol(Sign.SEALED), new Answer.Usual(), new Answer.Usual()), null)),
                List.of(), 0.0D, 0.0D, Optional.empty()), "a block that this game does not have");

        ChalkScribe.write(player, center.east(2), function, true);
        helper.assertTrue(chalk(player) == CHALK, "a block that is no Anchor must take nothing");
        player.setItemInHand(InteractionHand.MAIN_HAND, ChalkPurse.with(ModItems.CHALK.get(), function.drawing().marks().size()));
        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(anchor.drawing().isEmpty() && chalk(player) == function.drawing().marks().size(), "too little chalk must draw nothing at all");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));

        level.setBlockAndUpdate(center.north(3), Blocks.OAK_PLANKS.defaultBlockState());
        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(anchor.drawing().isEmpty() && level.getBlockState(center.north(3)).is(Blocks.OAK_PLANKS) && chalk(player) == CHALK, "a block in the way must stay");
        level.setBlockAndUpdate(center.north(3), Blocks.AIR.defaultBlockState());

        RuneAnchorBlockEntity other = anchor(level, center.offset(5, 0, 0));
        other.setDrawing(function.drawing());
        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(anchor.drawing().isEmpty() && other.drawing().equals(function.drawing()) && chalk(player) == CHALK, "the drawing of another Anchor must stay whole");
        level.setBlockAndUpdate(center.offset(5, 0, 0), Blocks.AIR.defaultBlockState());

        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(function.isSaidBy(anchor.drawing()), "and the same request must work once all is right");
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 4, timeoutTicks = 200)
    public static void windowOpensOnWhatIsDrawnAndThePaletteOnTheRest(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper.getLevel(), center);
        ServerPlayer player = player(helper, center);
        OpenFunctionPayload window = new OpenFunctionPayload(center, "");
        OpenSignsPayload palette = new OpenSignsPayload(center, Spot.CENTER, "");
        List<ChalkDrawing> floors = new ArrayList<>(List.of(ChalkDrawing.EMPTY, push(Sign.UP, 4).drawing()));
        // A figure without symbols, and a network: neither is a function of the window.
        floors.add(new ChalkDrawing(push(Sign.UP, 4).drawing().strokes(), List.of()));
        floors.add(Lessons.of("carry").steps().getLast().after());
        List<Object> opened = List.of(window, window, palette, palette);
        var sequence = helper.startSequence();
        for (int i = 0; i < floors.size(); i++) {
            int now = i;
            sequence.thenExecute(() -> {
                anchor.setDrawing(floors.get(now));
                use(player, center);
                helper.assertTrue(ChalkGestureGameTests.asked(player).size() == now + 1 && ChalkGestureGameTests.asked(player).getLast().equals(opened.get(now)),
                        "drawing " + now + " must open " + opened.get(now) + ": " + ChalkGestureGameTests.asked(player));
            }).thenIdle(PRESS_TICKS);
        }
        sequence.thenExecute(() -> {
            anchor.setDrawing(ChalkDrawing.EMPTY);
            ChalkItem.inscribe(player, center, AnchorProgramPreset.OFFERING_SPARK.id());
            use(player, center);
            helper.assertTrue(ChalkGestureGameTests.asked(player).getLast().equals(new OpenFunctionPayload(center, "offering_spark")), "the window must know the theorem");
            finish(helper, center);
        });
    }

    @GameTest(template = "empty", batch = BATCH + 5, timeoutTicks = 400)
    public static void windowGuideIsTracedByHandPieceByPiece(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper.getLevel(), center);
        ServerPlayer player = player(helper, center);
        ChalkFunction function = push(Sign.UP, 4);
        ChalkScribe.write(player, center, function, false);
        int price = anchor.plan().chalk();
        ChalkDrawing target = anchor.plan().traced(anchor.drawing());
        var sequence = helper.startSequence();
        for (Stroke stroke : target.strokes()) {
            sequence.thenExecute(() -> {
                Stroke.Line line = (Stroke.Line) stroke;
                usePoint(player, center, line.from().toward(line.to(), 0.4D));
            }).thenIdle(PRESS_TICKS);
        }
        target.marks().forEach(mark -> sequence.thenExecute(() -> usePoint(player, center, mark.spot())).thenIdle(PRESS_TICKS));
        sequence.thenExecute(() -> {
            helper.assertTrue(function.isSaidBy(anchor.drawing()), "chalk over the guide must draw the same function: " + anchor.drawing() + " plan " + anchor.plan());
            helper.assertTrue(anchor.plan().isEmpty() && chalk(player) == CHALK - price, "for the same price: " + chalk(player) + " of " + (CHALK - price));
            finish(helper, center);
        });
    }

    @GameTest(template = "empty", batch = BATCH + 6)
    public static void windowGuideStaysInASavedWorld(GameTestHelper helper) {
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(helper.getLevel(), center);
        ChalkScribe.write(player(helper, center), center, push(Sign.UP, 4), false);
        var registries = helper.getLevel().registryAccess();
        RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
        loaded.loadWithComponents(anchor.saveWithoutMetadata(registries), registries);
        helper.assertTrue(loaded.plan().equals(anchor.plan()) && !loaded.plan().isEmpty(), "the guide must be saved: " + loaded.plan());
        finish(helper, center);
    }

    @GameTest(template = "empty", batch = BATCH + 7)
    public static void windowSendsEveryFunctionWhole(GameTestHelper helper) {
        List<ChalkFunction> functions = new ArrayList<>(List.of(ChalkFunction.FIRST,
                new ChalkFunction(push(Sign.UP, 4).phrases(), List.of(), 0.0D, 0.0D, Optional.of(new Notice(5)))));
        Lessons.ALL.stream().filter(lesson -> lesson.group() == Lesson.Group.CIRCLES).map(lesson -> ChalkFunction.of(lesson.steps().getLast().after())).flatMap(Optional::stream).forEach(functions::add);
        helper.assertTrue(functions.size() > 6, "the lessons must be there: " + functions.size());
        for (ChalkFunction function : functions) {
            WriteFunctionPayload sent = new WriteFunctionPayload(BlockPos.ZERO, function, true);
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            WriteFunctionPayload.STREAM_CODEC.encode(buffer, sent);
            helper.assertTrue(WriteFunctionPayload.STREAM_CODEC.decode(buffer).equals(sent) && buffer.readableBytes() == 0, "it must arrive as it was sent: " + function);
        }
        for (double radius : new double[]{Double.NaN, Double.POSITIVE_INFINITY, -1.0D, 1.0E9D}) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            WriteFunctionPayload.STREAM_CODEC.encode(buffer, new WriteFunctionPayload(BlockPos.ZERO, new ChalkFunction(ChalkFunction.FIRST.phrases(), List.of(), radius, 0.0D, Optional.empty()), true));
            boolean refused = false;
            try {
                WriteFunctionPayload.STREAM_CODEC.decode(buffer);
            } catch (DecoderException exception) {
                refused = true;
            }
            helper.assertTrue(refused, "a radius of " + radius + " must be refused");
        }
        helper.succeed();
    }

    /** Somebody who did nothing yet draws the first push by hand, and the window has its three symbols from then on. */
    @GameTest(template = "empty", batch = BATCH + 8)
    public static void windowLearnsWhatWorked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = player(helper, center);
        helper.assertTrue(MathModServerConfig.windowLearns() && ChalkPieces.knowsAll(player), "the usual rule, and a player of the tests knows all");
        ChalkPieces.forget(player);
        ChalkFunction first = push(Sign.UP, 4);
        helper.assertTrue(!ChalkPieces.opens(player), "nothing worked yet");
        refused(helper, player, anchor, first, "a window that is not open");

        ItemEntity offering = new ItemEntity(level, center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64), 0.0D, 0.0D, 0.0D);
        offering.setNeverPickUp();
        level.addFreshEntity(offering);
        anchor.setDrawing(first.drawing());
        helper.assertTrue(anchor.execute(level).success() || !ChalkPieces.opens(player), "nobody touched it");
        helper.assertTrue(!ChalkPieces.opens(player), "what nobody touched teaches nobody");
        helper.assertTrue(anchor.execute(level, player).success() && ChalkPieces.opens(player), "the first push opens the window");
        helper.assertTrue(player.getData(ModAttachments.CHALK_PIECES).known().equals(Set.of("verb/push", "sign/self", "sign/up", "sign/impulse")), "with what it has: " + player.getData(ModAttachments.CHALK_PIECES));

        anchor.setDrawing(ChalkDrawing.EMPTY);
        refused(helper, player, anchor, push(Sign.AHEAD, 4), "a symbol that was never used");
        ChalkScribe.write(player, center, push(Sign.UP, 7), true);
        helper.assertTrue(push(Sign.UP, 7).isSaidBy(anchor.drawing()), "what worked is made short, with any dots");
        anchor.setDrawing(push(Sign.AHEAD, 4).drawing());
        helper.assertTrue(ChalkPieces.missing(push(Sign.AHEAD, 4), ChalkPieces.usable(player, anchor)).isEmpty(), "what is on the floor can be built on");
        anchor.setDrawing(ChalkDrawing.EMPTY);

        // The other ways: a Cipher, the rune of a manuscript, a figure of the compass, and a game from before.
        CipherScribe.know(player, CipherScribe.book(player), new Cipher("ahead", "Avante", "", Optional.empty(), List.of(), push(Sign.AHEAD, 4)));
        helper.assertTrue(ChalkPieces.missing(push(Sign.AHEAD, 4), ChalkPieces.usable(player, anchor)).isEmpty(), "a Cipher teaches what it is made of");
        helper.assertTrue(!ChalkPieces.usable(player, anchor).contains("sign/parsimony"), "not yet");
        KnowledgeService.grant(player, KnowledgeKind.RUNE, NamespacedId.of(MathMod.MOD_ID, "parsimony_plan"));
        LearnedShapes.learn(player, new Shape(5, 2));
        helper.assertTrue(ChalkPieces.usable(player, anchor).containsAll(List.of("sign/parsimony", "frame/5_2")), "a rune and a figure do too: " + ChalkPieces.usable(player, anchor));
        ChalkPieces.forget(player);
        KnowledgeService.replace(player, PlayerKnowledge.empty().withSchemaVersion(3));
        KnowledgeService.migrate(player);
        helper.assertTrue(player.getData(ModAttachments.CHALK_PIECES).all(), "whoever played before loses nothing");
        ChalkPieces.forget(player);
        KnowledgeService.migrate(player);
        helper.assertTrue(!ChalkPieces.opens(player), "and nobody gets it twice");

        ModConfigSpec.BooleanValue option = MathModServerConfig.SPEC.getValues().get("chalk_window.windowLearns");
        option.set(false);
        boolean opens = ChalkPieces.opens(player);
        option.set(true);
        helper.assertTrue(opens, "a server may turn it off");
        offering.discard();
        finish(helper, center);
    }

    private static void refused(GameTestHelper helper, ServerPlayer player, RuneAnchorBlockEntity anchor, ChalkFunction function, String who) {
        ChalkScribe.write(player, anchor.getBlockPos(), function, true);
        ChalkScribe.write(player, anchor.getBlockPos(), function, false);
        helper.assertTrue(anchor.drawing().isEmpty() && anchor.plan().isEmpty(), who + " must change nothing");
    }

    private static ChalkFunction push(Sign where, int dots) {
        return new ChalkFunction(List.of(new Phrase(Kind.PUSH, Spot.CENTER, List.of(symbol(Sign.SELF), symbol(where), new Answer.Symbol(Sign.IMPULSE, dots)), null)),
                List.of(), 0.0D, 0.0D, Optional.empty());
    }

    private static Answer symbol(Sign sign) {
        return new Answer.Symbol(sign, 0);
    }

    private static int chalk(ServerPlayer player) {
        return ChalkPurse.count(player, ModItems.CHALK.get());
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
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), STACK));
        return player;
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5D), Direction.UP, pos, false));
    }

    private static void usePoint(ServerPlayer player, BlockPos anchor, Spot spot) {
        Vec3 point = new Vec3(anchor.getX() + 0.5D + spot.x(), anchor.getY(), anchor.getZ() + 0.5D + spot.z());
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(point, Direction.UP, BlockPos.containing(point).below(), false));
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
