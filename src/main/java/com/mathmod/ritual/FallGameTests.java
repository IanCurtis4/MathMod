package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.Chord;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.PlaceRead;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.errand.Falls;
import com.mathmod.errand.HeatEngine;
import com.mathmod.errand.Orders;
import com.mathmod.errand.Purse;
import com.mathmod.errand.Senses;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatShell;
import com.mathmod.item.ChalkCaseItem;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.ChalkPieces;
import com.mathmod.item.ChalkPurse;
import com.mathmod.item.ChalkScribe;
import com.mathmod.item.HeldButton;
import com.mathmod.item.InstrumentItem;
import com.mathmod.item.LaidInstrument;
import com.mathmod.item.PocketMouldItem;
import com.mathmod.knowledge.Experience;
import com.mathmod.knowledge.Experiments;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.knowledge.PlayerKnowledge;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.util.NamespacedId;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.context.UseOnContext;
import java.util.Optional;
import java.util.List;
import java.util.ArrayList;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.minecraft.world.level.GameType;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Lines with heat on both ends, beside a circle and beside an engine. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FallGameTests {
    private static final int HEIGHT = 270;
    private static final int RADIUS = 7;
    /** One dot of a push. */
    private static final double DOT = 0.125D;

    private FallGameTests() {
    }

    @GameTest(template = "empty", batch = "fall_1")
    public static void whatFallsHelpsAPush(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig pig = pig(level, center);
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        BlockPos hot = center.offset(7, 0, -4);
        BlockPos cold = center.offset(7, 0, 4);
        anchor.setDrawing(figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE));
        int price = pushed(helper, anchor, pig, offering, 4, "without a line");
        anchor.setDrawing(line(anchor.drawing(), 5.0D, Sign.HEAT));
        helper.assertTrue(anchor.circle().found() && anchor.fallLine().isPresent(), "a line beside a push: " + anchor.circle());
        helper.assertTrue(pushed(helper, anchor, pig, offering, 4, "air on both ends") == price, "the same price");
        level.setBlockAndUpdate(hot, Blocks.MAGMA_BLOCK.defaultBlockState());
        pushed(helper, anchor, pig, offering, 4, "magma and air are not enough");
        level.setBlockAndUpdate(cold, Blocks.ICE.defaultBlockState());
        helper.assertTrue(pushed(helper, anchor, pig, offering, 5, "magma and ice") == price, "the same price for more");
        level.setBlockAndUpdate(cold, Blocks.BLUE_ICE.defaultBlockState());
        helper.assertTrue(pushed(helper, anchor, pig, offering, 6, "magma and blue ice") == price, "the same price for the most");
        level.setBlockAndUpdate(hot, Blocks.BLUE_ICE.defaultBlockState());
        level.setBlockAndUpdate(cold, Blocks.MAGMA_BLOCK.defaultBlockState());
        pushed(helper, anchor, pig, offering, 6, "the higher end is the start, whichever it is");
        helper.assertTrue(anchor.now(level).orElseThrow().equals(anchor.circle()), "what goes elsewhere takes nothing of it along");
        String told = String.join(" ", RuneAnchorBlock.describe(FakePlayerFactory.getMinecraft(level), anchor).stream().map(Component::toString).toList());
        helper.assertTrue(told.contains("falls_from") && told.contains("fall_push"), "the Anchor tells the whole count: " + told);

        // With the reading of the place on the corner, both count.
        anchor.setDrawing(line(figure(Sign.CREATURES, Sign.UP, Sign.HEAT), 5.0D, Sign.HEAT));
        pushed(helper, anchor, pig, offering, 6, "common air, and the fall");
        anchor.setDrawing(line(figure(Sign.CREATURES, Sign.SWIFTNESS, Sign.AMOUNT, Sign.TIME), 5.0D, Sign.HEAT));
        helper.assertTrue(anchor.execute(level).success(), "a state");
        int helped = pig.getEffect(MobEffects.MOVEMENT_SPEED).getDuration();
        pig.removeAllEffects();
        level.setBlockAndUpdate(hot, Blocks.AIR.defaultBlockState());
        helper.assertTrue(anchor.execute(level).success(), "the same state");
        int plain = pig.getEffect(MobEffects.MOVEMENT_SPEED).getDuration();
        helper.assertTrue(Math.abs(helped * 4 - plain * 6) <= 8, "six dots of time, and four: " + helped + ", " + plain);
        finish(helper, center, pig, offering);
    }

    /** The same block does not serve two lines, and an engine takes its cold from the end of one. */
    @GameTest(template = "empty", batch = "fall_2")
    public static void aBlockServesTheNearestEnd(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        anchor.setDrawing(line(figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE), 5.0D, Sign.HEAT));
        helper.assertTrue(HeatEngine.cold(level, center) == 4, "only air: " + HeatEngine.cold(level, center));
        BlockPos ice = center.offset(7, 0, 4);
        level.setBlockAndUpdate(ice, Blocks.BLUE_ICE.defaultBlockState());
        helper.assertTrue(HeatEngine.cold(level, center) == 1, "cold from the end of the line: " + HeatEngine.cold(level, center));
        BlockPos other = center.offset(12, 0, 4);
        RuneAnchorBlockEntity second = anchor(level, other);
        // Its ends are 4.1 blocks away from the ice, and then 1.
        second.setDrawing(line(ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -3.0D), false).drawing(), -3.0D, Sign.HEAT));
        helper.assertTrue(second.fallLine().isPresent() && HeatEngine.cold(level, center) == 1, "a line that is too far away");
        second.setDrawing(ends(ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -3.0D), false).drawing(), new Spot(-4.0D, 0.0D), new Spot(4.0D, 0.0D), Sign.HEAT));
        helper.assertTrue(HeatEngine.cold(level, other) == 1 && HeatEngine.cold(level, center) == 4,
                "the ice serves the end that is nearer: " + HeatEngine.cold(level, other) + ", " + HeatEngine.cold(level, center));
        level.setBlockAndUpdate(other, Blocks.AIR.defaultBlockState());
        helper.assertTrue(HeatEngine.cold(level, center) == 1, "and comes back");
        clear(level, center);
        level.setBlockAndUpdate(other, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    /** Order falls too, from what is built to a heap of dregs, and a Gnomon feels none of it. */
    @GameTest(template = "empty", batch = "fall_order")
    public static void aPoorPlaceIsPutInOrder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig pig = pig(level, center);
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        anchor.setDrawing(ends(figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE), new Spot(-6.0D, -5.0D), new Spot(6.0D, -5.0D), Sign.ORDER));
        Falls before = Falls.of(level, center, anchor.fallLine().orElseThrow());
        double natural = Orders.natural(level, center.getX() - 5.5D, center.getY() + 0.5D, center.getZ() - 4.5D);
        helper.assertTrue(before.fall().support() == 0, "a common place helps nobody: " + before);
        int price = pushed(helper, anchor, pig, offering, 4, "a common place");
        BlockPos heap = center.offset(7, 0, -6);
        level.setBlockAndUpdate(heap, ModBlocks.DREGS_HEAP.get().defaultBlockState());
        Falls dregs = Falls.of(level, center, anchor.fallLine().orElseThrow());
        helper.assertTrue(dregs.low().degree() == 2 && dregs.low().from() == ModBlocks.DREGS_HEAP.get(), "a heap of dregs: " + dregs);
        BlockPos end = center.offset(-6, 0, -5);
        for (int x = -3; x <= 3; x += 6) {
            for (int z = -3; z <= 3; z += 6) {
                for (int y = 0; y < 4; y++) {
                    level.setBlockAndUpdate(end.offset(x, y, z), Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        Orders built = Orders.at(level, end);
        helper.assertTrue(built.built() == 2 && built.degree() == Math.clamp(Math.round(natural + 2.0D), 0, 8), "four pillars: " + built);
        Falls falls = Falls.of(level, center, anchor.fallLine().orElseThrow());
        helper.assertTrue(falls.fall().support() >= 1, "from the pillars to the dregs: " + falls);
        helper.assertTrue(pushed(helper, anchor, pig, offering, 4 + falls.fall().support(), "helped") == price, "the same price");
        level.setBlockAndUpdate(end.offset(3, 3, 3), Blocks.AIR.defaultBlockState());
        helper.assertTrue(Orders.at(level, end).built() == 0, "one side is not like the others");
        level.setBlockAndUpdate(end.offset(3, 3, 3), Blocks.STONE_BRICKS.defaultBlockState());

        int[] paid = {0};
        Purse purse = purse(paid, 4);
        helper.assertTrue(Orders.keep(level, center, 2, 9.0D, 4, purse) && paid[0] == 4, "a minute is paid: " + paid[0]);
        helper.assertTrue(Orders.keep(level, center, 2, 9.0D, 4, purse) && paid[0] == 4, "once");
        Orders kept = Orders.at(level, end);
        helper.assertTrue(kept.kept() == 2 && kept.degree() == Math.clamp(Math.round(natural + 4.0D), 0, 8), "with a square: " + kept);
        helper.assertTrue(Orders.at(level, center.offset(0, 0, 40)).kept() == 0, "only inside of its circle");
        helper.assertTrue(!Orders.keep(level, center, 3, 9.0D, 9, purse) && Orders.at(level, end).kept() == 0, "more order that nobody pays for");
        helper.assertTrue(Orders.natural(level, end.getX() + 0.5D, end.getY() + 0.5D, end.getZ() + 0.5D) == natural, "the field stays as it was");
        String told = String.join(" ", RuneAnchorBlock.describe(FakePlayerFactory.getMinecraft(level), anchor).stream().map(Component::toString).toList());
        helper.assertTrue(told.contains("order.built") && told.contains("order.place"), "the Anchor says where it comes from: " + told);

        for (int x = -3; x <= 3; x += 6) {
            for (int z = -3; z <= 3; z += 6) {
                for (int y = 0; y < 4; y++) {
                    level.setBlockAndUpdate(end.offset(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
        finish(helper, center, pig, offering);
    }

    private static Purse purse(int[] paid, int has) {
        return new Purse() {
            @Override
            public int afford(int items) {
                return items;
            }

            @Override
            public void spend(int items) {
            }

            @Override
            public boolean covers(int remainder) {
                return has - paid[0] >= remainder;
            }

            @Override
            public void pay(int remainder) {
                paid[0] += remainder;
            }

            @Override
            public boolean burn(int remainder) {
                return false;
            }

            @Override
            public int embers() {
                return 0;
            }

            @Override
            public void embers(int left) {
            }
        };
    }

    /** Whoever follows the push from one Anchor to the next gets to a node. */
    @GameTest(template = "empty", batch = "fall_node")
    public static void aPushFindsANode(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig pig = pig(level, center);
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        anchor.setDrawing(figure(Sign.CREATURES, Sign.CHORD, Sign.IMPULSE).line(new Spot(0.0D, -6.0D), new Spot(6.0D, 0.0D), false).drawing()
                .mark(new Mark(new Spot(0.0D, -6.0D), Sign.ORDER, 0)).drawing().mark(new Mark(new Spot(6.0D, 0.0D), Sign.REFINE, 0)).drawing());
        PlaceRead read = anchor.circle().phrases().getFirst().climb().orElseThrow();
        double angle = Senses.climb(level, read, center).orElseThrow();
        ProgramExecutionResult result = anchor.execute(level);
        Vec3 way = pig.getDeltaMovement();
        helper.assertTrue(result.success() && Math.abs(Math.sin(angle) - way.x / way.horizontalDistance()) < 0.05D && Math.abs(-Math.cos(angle) - way.z / way.horizontalDistance()) < 0.05D,
                "to where order grows, " + angle + ": " + way + ", " + result);
        double x = center.getX();
        double z = center.getZ();
        double first = Orders.natural(level, x, HEIGHT, z);
        double last = first;
        for (int step = 0; step < 100; step++) {
            BlockPos at = BlockPos.containing(x, HEIGHT, z);
            var next = Senses.climb(level, new PlaceRead(Sign.ORDER, Spot.CENTER, new Spot(4.0D, 0.0D)), at);
            if (next.isEmpty()) {
                break;
            }
            x += 4.0D * Math.sin(next.get());
            z -= 4.0D * Math.cos(next.get());
            last = Math.max(last, Orders.natural(level, x, HEIGHT, z));
        }
        helper.assertTrue(last > first, "it goes up: " + first + ", " + last);
        finish(helper, center, pig, offering);
    }

    /** Under still water a circle in waxed chalk acts. On land the same wax keeps out what falls. */
    @GameTest(template = "empty", batch = "fall_wax")
    public static void waxActsUnderWaterAndClosesTheCircle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig pig = pig(level, center);
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        level.setBlockAndUpdate(center.offset(7, 0, -4), Blocks.MAGMA_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(center.offset(7, 0, 4), Blocks.BLUE_ICE.defaultBlockState());
        ChalkDrawing plain = line(figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE), 5.0D, Sign.HEAT);
        anchor.setDrawing(plain);
        int price = pushed(helper, anchor, pig, offering, 6, "plain chalk");
        List<Stroke> strokes = new ArrayList<>(plain.strokes());
        Stroke.Circle ring = (Stroke.Circle) strokes.removeFirst();
        strokes.addFirst(new Stroke.Circle(ring.center(), ring.radius(), false, ring.color(), true));
        ChalkDrawing waxed = new ChalkDrawing(strokes, plain.marks());
        anchor.setDrawing(waxed);
        helper.assertTrue(pushed(helper, anchor, pig, offering, 4, "one waxed stroke") == price, "for the same price");
        helper.assertTrue(HeatEngine.cold(level, center) == 4, "nor does an engine get the cold: " + HeatEngine.cold(level, center));
        String told = String.join(" ", RuneAnchorBlock.describe(FakePlayerFactory.getMinecraft(level), anchor).stream().map(Component::toString).toList());
        helper.assertTrue(told.contains("fall_waxed") && !told.contains("falls_from"), "the Anchor says why: " + told);
        helper.assertTrue(AnchorDrawing.load(AnchorDrawing.save(waxed)).equals(waxed), "wax is kept");
        // The sea, held by a wall.
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                BlockPos pos = center.offset(x, 0, z);
                if (Math.max(Math.abs(x), Math.abs(z)) == RADIUS) {
                    level.setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
                    level.setBlockAndUpdate(pos.above(), Blocks.GLASS.defaultBlockState());
                }
            }
        }
        for (int y = 0; y < 2; y++) {
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(1 - RADIUS, y, 1 - RADIUS), center.offset(RADIUS - 1, y, RADIUS - 1))) {
                if (level.getBlockState(pos).isAir()) {
                    level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
                }
            }
        }
        anchor.setDrawing(ChalkDrawing.EMPTY);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 1.5D, center.getY(), center.getZ() + 0.5D);
        ChalkFunction function = ChalkFunction.of(figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE)).orElseThrow();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 64));
        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(anchor.drawing().isEmpty() && player.getMainHandItem().getCount() == 64, "water takes plain chalk");
        ItemStack ruler = new ItemStack(ModItems.DRAWING_COMPASS.get());
        for (boolean wax : new boolean[]{false, true}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((wax ? ModItems.WAXED_CHALK : ModItems.DYED_CHALK).get(ChalkColor.ENERGY).get(), 64));
            Stroke.Circle circle = new Stroke.Circle(Spot.CENTER, 3.0D, false);
            helper.assertTrue(AnchorDrawing.wet(level, center, DrawnPixels.cells(circle)), "there is water there");
            ChalkDrawing.Drawn drawn = ((InstrumentItem) ruler.getItem()).draw(ChalkDrawing.EMPTY, ruler, player, new LaidInstrument(center, Spot.CENTER, Spot.CENTER), new Spot(3.0D, 0.0D));
            helper.assertTrue(drawn.drawing().waxed() == wax && drawn.drawing().strokes().getFirst().color() == ChalkColor.ENERGY, "a compass draws with what is in the hand");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAXED_CHALK.get(ChalkColor.WHITE).get(), 64));
        ChalkScribe.write(player, center, function, true);
        helper.assertTrue(anchor.drawing().waxed() && anchor.circle().found() && ChalkPurse.count(player, player.getMainHandItem().getItem()) < 64 * ChalkPurse.whole(), "waxed chalk stays: " + anchor.drawing());
        pig.setDeltaMovement(Vec3.ZERO);
        offering.setItem(new ItemStack(Items.AMETHYST_SHARD, 64));
        ProgramExecutionResult result = anchor.execute(level);
        helper.assertTrue(result.success() && pig.getDeltaMovement().y > 0.4D, "it acts on the floor of the sea: " + result + pig.getDeltaMovement());
        player.discard();
        finish(helper, center, pig, offering);
    }

    /** The same magic twice, with one thing changed, teaches what that one thing does. */
    @GameTest(template = "empty", batch = "fall_experience")
    public static void whoComparesLearns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig pig = pig(level, center);
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        player.moveTo(center.getX() + 1.5D, center.getY(), center.getZ() + 0.5D);
        KnowledgeService.replace(player, PlayerKnowledge.empty());
        ChalkPieces.forget(player);
        BlockPos hot = center.offset(7, 0, -4);
        BlockPos cold = center.offset(7, 0, 4);

        ChalkDrawing push = line(figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE), 5.0D, Sign.HEAT);
        level.setBlockAndUpdate(hot, Blocks.MAGMA_BLOCK.defaultBlockState());
        touched(helper, anchor, player, push, offering);
        touched(helper, anchor, player, push, offering);
        helper.assertTrue(!Experiments.has(player, "fall") && !ChalkScribe.opensFalls(player), "nothing changed yet");
        level.setBlockAndUpdate(cold, Blocks.BLUE_ICE.defaultBlockState());
        touched(helper, anchor, player, line(figure(Sign.CREATURES, Sign.AHEAD, Sign.IMPULSE), 5.0D, Sign.HEAT), offering);
        helper.assertTrue(!Experiments.has(player, "fall"), "another drawing shows nothing about the first one");
        touched(helper, anchor, player, push, offering);
        helper.assertTrue(Experiments.has(player, "fall") && ChalkScribe.opensFalls(player), "the ice was the only change: " + player.getData(ModAttachments.NOTEBOOK));
        Experience.Note note = player.getData(ModAttachments.NOTEBOOK).notes().get("mathmod:fall");
        helper.assertTrue(note.seen().equals("strength") && note.before().equals("4") && note.after().equals("6"), "what was seen: " + note);

        ChalkDrawing waxed = ChalkDrawing.EMPTY;
        for (Stroke stroke : push.strokes()) {
            waxed = ChalkPlan.drawn(waxed, stroke, ChalkColor.WHITE, true).drawing();
        }
        for (Mark mark : push.marks()) {
            waxed = waxed.mark(mark).drawing();
        }
        touched(helper, anchor, player, waxed, offering);
        helper.assertTrue(Experiments.has(player, "isolate"), "wax was the only change: " + player.getData(ModAttachments.NOTEBOOK));

        ChalkFunction function = ChalkFunction.of(push).orElseThrow();
        ItemEntity matter = drop(level, center);
        ChalkScribe.Work work = ChalkScribe.work(player, anchor, function, new ChalkScribe.Manner(Optional.empty(), ChalkColor.WHITE));
        helper.assertTrue(work.leftover().strokes().size() == 1 && work.leftover().marks().size() == 2, "without the line, only that has to go: " + work.leftover());
        anchor.setDrawing(ChalkDrawing.EMPTY);
        ChalkPieces.learn(player, function);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 64));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.chalk(ChalkColor.ENERGY, false), 64));
        ChalkScribe.write(player, center, function, new ChalkScribe.Manner(Optional.empty(), ChalkColor.ENERGY), true);
        helper.assertTrue(anchor.drawing().isEmpty(), "who has not seen what a color does cannot choose one");
        ChalkScribe.write(player, center, function, new ChalkScribe.Manner(Optional.of(Sign.HEAT), ChalkColor.WHITE), true);
        helper.assertTrue(anchor.fallLine().filter(line -> line.sign() == Sign.HEAT).isPresent() && anchor.circle().found() && player.getMainHandItem().getCount() < 64,
                "the window writes a line beside it: " + anchor.drawing());

        ChalkDrawing white = figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE);
        touched(helper, anchor, player, white, offering);
        ChalkDrawing yellow = ChalkDrawing.EMPTY;
        for (Stroke stroke : white.strokes()) {
            yellow = ChalkPlan.drawn(yellow, stroke, ChalkColor.ENERGY).drawing();
        }
        for (Mark mark : white.marks()) {
            yellow = yellow.mark(mark).drawing();
        }
        matter.setItem(new ItemStack(BuiltInRegistries.ITEM.get(MathMod.id("energy_witness")), 64));
        touched(helper, anchor, player, yellow, offering);
        helper.assertTrue(Experiments.has(player, "exchange"), "the color was the only change: " + player.getData(ModAttachments.NOTEBOOK));
        anchor.setDrawing(ChalkDrawing.EMPTY);
        ChalkScribe.write(player, center, function, new ChalkScribe.Manner(Optional.empty(), ChalkColor.ENERGY), true);
        helper.assertTrue(anchor.drawing().strokes().stream().allMatch(stroke -> stroke.color() == ChalkColor.ENERGY) && ChalkPurse.count(player, ModItems.chalk(ChalkColor.ENERGY, false)) < 64 * ChalkPurse.whole(), "written in that color: " + anchor.drawing());

        for (boolean refined : new boolean[]{false, true}) {
            touched(helper, anchor, player, along(refined), offering);
        }
        helper.assertTrue(Experiments.has(player, "limit"), "the end of the chord was the only change: " + player.getData(ModAttachments.NOTEBOOK));
        player.discard();
        matter.discard();
        finish(helper, center, pig, offering);
    }

    @GameTest(template = "empty", batch = "fall_9")
    public static void aCordMeasuresWithoutChalk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        BlockPos from = center.offset(5, 0, -4);
        BlockPos to = center.offset(5, 0, 4);
        level.setBlockAndUpdate(from.east(2), Blocks.MAGMA_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(to.east(2), Blocks.BLUE_ICE.defaultBlockState());
        ServerPlayer player = student(helper, center);
        ItemStack cord = new ItemStack(ModItems.CORD.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, cord);
        cord.useOn(top(player, from.below()));
        helper.assertTrue(!cord.has(ModDataComponents.CORD_END.get()), "it measures nothing for who has not compared");
        teach(player, "node");
        HeldButton.release(player);
        cord.useOn(top(player, from.below()));
        helper.assertTrue(cord.has(ModDataComponents.CORD_END.get()) && cord.get(ModDataComponents.CORD_END.get()).pos().equals(from), "the first end, where chalk would lie");
        HeldButton.release(player);
        cord.useOn(top(player, to.below()));
        helper.assertTrue(!cord.has(ModDataComponents.CORD_END.get()) && anchor.drawing().isEmpty(), "the second one, and nothing is drawn");
        Falls told = Falls.between(level, Sign.HEAT, from.getCenter(), to.getCenter());
        anchor.setDrawing(line(figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE), 5.0D, Sign.HEAT));
        Falls drawn = Falls.of(level, center, anchor.fallLine().orElseThrow());
        helper.assertTrue(told.fall().equals(drawn.fall()) && told.fall().support() == 2, "the same as chalk: " + told + ", " + drawn);
        var lines = ModItems.CORD.get().measure(level, Sign.HEAT, from, to);
        helper.assertTrue(lines.get(1).toString().contains("cord.support") && ModItems.CORD.get().measure(level, Sign.HEAT, from, to.above()).get(1).toString().contains("cord.no_line"), "a line lies flat: " + lines);
        player.discard();
        clear(level, center);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fall_10")
    public static void aLensShowsWhereOrderGrows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        List<Orders.Arrow> arrows = Orders.arrows(level, center, 16, 4);
        helper.assertTrue(arrows.size() > 20 && arrows.size() <= 50, "an even grid: " + arrows.size());
        for (Orders.Arrow arrow : arrows) {
            Vec3 next = arrow.from().add(arrow.way());
            helper.assertTrue(Orders.natural(level, next.x, next.y, next.z) > arrow.order() && arrow.from().distanceTo(center.getCenter()) <= 16.0D, "order grows along it: " + arrow);
        }
        ServerPlayer player = student(helper, center);
        ItemStack lens = new ItemStack(ModItems.FIELD_LENS.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, lens);
        helper.assertTrue(!ModItems.FIELD_LENS.get().isLearned(player), "it needs its epiphany");
        teach(player, "isolate");
        helper.assertTrue(ModItems.FIELD_LENS.get().isLearned(player), "and works after it");
        for (int tick = 0; tick < 20; tick++) {
            player.tickCount++;
            lens.inventoryTick(level, player, player.getInventory().selected, true);
        }
        player.discard();
        clear(level, center);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fall_11")
    public static void aCaseFeedsWhatDraws(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        ItemEntity matter = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = student(helper, center);
        ItemStack box = new ItemStack(ModItems.CHALK_CASE.get());
        ChalkItem white = ModItems.CHALK.get();
        ChalkItem yellow = ModItems.chalk(ChalkColor.ENERGY, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, box);
        player.getInventory().add(new ItemStack(white, 64));
        player.getInventory().add(new ItemStack(yellow, 40));
        box.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ChalkCaseItem.store(box).all() == 0, "it stores nothing for who has not compared");
        teach(player, "exchange");
        HeldButton.release(player);
        box.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ChalkCaseItem.store(box).count(white) == 64 && ChalkCaseItem.store(box).count(yellow) == 40 && player.getInventory().countItem(white) == 0, "all of it is inside: " + ChalkCaseItem.store(box));
        helper.assertTrue(ChalkPurse.count(player, white) == 64 * ChalkPurse.whole(), "and still at hand");
        ChalkPurse.take(player, white, 10 * ChalkPurse.whole() + 10);
        helper.assertTrue(ChalkCaseItem.store(box).count(white) == 54 && ChalkCaseItem.store(box).left(white) == ChalkPurse.whole() - 10, "one is in use inside: " + ChalkCaseItem.store(box));
        player.getInventory().add(new ItemStack(white, 3));
        ChalkPurse.take(player, white, 5 * ChalkPurse.whole() - 10);
        helper.assertTrue(player.getInventory().countItem(white) == 0 && ChalkCaseItem.store(box).count(white) == 52 && !ChalkCaseItem.store(box).opened(white), "the one in use goes first, and then what lies loose: " + ChalkCaseItem.store(box));
        ChalkPurse.take(player, white, 0);
        helper.assertTrue(ChalkPurse.count(player, white) == 52 * ChalkPurse.whole(), "nothing is nothing");

        anchor.setDrawing(figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE));
        matter.setItem(new ItemStack(BuiltInRegistries.ITEM.get(MathMod.id("energy_witness")), 64));
        CirclePayment.Missing missing = CirclePayment.missing(level, anchor).orElseThrow();
        helper.assertTrue(missing.color() == ChalkColor.ENERGY && missing.near() > 0 && missing.near() <= missing.asked(), "the matter nearby decides: " + missing);
        HeldButton.release(player);
        box.useOn(top(player, center));
        helper.assertTrue(player.getOffhandItem().is(yellow) && player.getOffhandItem().getCount() == 40 && ChalkCaseItem.store(box).count(yellow) == 0, "in the other hand, for the ruler: " + player.getOffhandItem());
        HeldButton.release(player);
        player.setShiftKeyDown(true);
        box.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ChalkCaseItem.store(box).all() == 0 && player.getInventory().countItem(white) == 52, "all of it comes out again");
        player.discard();
        matter.discard();
        clear(level, center);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fall_12")
    public static void aMouldTakesAProfileAlong(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = student(helper, center);
        teach(player, "limit");
        ItemStack mould = new ItemStack(ModItems.POCKET_MOULD.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, mould);
        mould.useOn(top(player, center));
        helper.assertTrue(PocketMouldItem.shell(mould).isEmpty(), "nothing stands there");
        GreatFigure figure = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -20));
        GreatProfile circle = new GreatProfile(true, 3);
        anchor.setGreat(figure);
        anchor.setProfile(circle);
        HeldButton.release(player);
        mould.useOn(top(player, center));
        GreatShell shell = PocketMouldItem.shell(mould).orElseThrow();
        helper.assertTrue(shell.equals(GreatShell.of(circle, figure)), "as large as the Anchor would make it: " + shell);
        ItemStack back = ItemStack.parse(level.registryAccess(), mould.save(level.registryAccess())).orElseThrow();
        helper.assertTrue(PocketMouldItem.shell(back).equals(Optional.of(shell)), "it stays after the world is saved");
        anchor.setGreat(null);
        anchor.setProfile(GreatProfile.tip(true, 8));
        HeldButton.release(player);
        mould.useOn(top(player, center));
        helper.assertTrue(PocketMouldItem.shell(mould).equals(Optional.of(shell)), "a drill closes nothing, and the old mould stays");
        player.discard();
        clear(level, center);
        helper.succeed();
    }

    private static ServerPlayer student(GameTestHelper helper, BlockPos center) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        player.moveTo(center.getX() + 1.5D, center.getY(), center.getZ() + 0.5D);
        KnowledgeService.replace(player, PlayerKnowledge.empty());
        return player;
    }

    private static void teach(ServerPlayer player, String experience) {
        KnowledgeService.replace(player, KnowledgeService.get(player).grant(KnowledgeKind.EPIPHANY, NamespacedId.of("mathmod", "experience/" + experience)));
    }

    private static UseOnContext top(ServerPlayer player, BlockPos pos) {
        return new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter().add(0.0D, 0.5D, 0.0D), Direction.UP, pos, false));
    }

    /** A push along a quarter of the outer circle. */
    private static ChalkDrawing along(boolean refined) {
        ChalkFunction up = ChalkFunction.of(figure(Sign.CREATURES, Sign.UP, Sign.IMPULSE)).orElseThrow();
        ChalkFunction.Slot where = up.slots().stream().filter(slot -> slot.question() == Phrase.Question.WHERE).findFirst().orElseThrow();
        return up.with(where, new Phrase.Answer.Along(new Chord(0, 0.0D, 0.0D, 0.25D, true, refined))).drawing();
    }

    private static void touched(GameTestHelper helper, RuneAnchorBlockEntity anchor, ServerPlayer player, ChalkDrawing drawing, ItemEntity offering) {
        offering.setItem(new ItemStack(Items.AMETHYST_SHARD, 64));
        anchor.setDrawing(drawing);
        ProgramExecutionResult result = anchor.execute(helper.getLevel(), player);
        helper.assertTrue(result.success(), "it has to work: " + result + " " + anchor.circle());
    }

    private static ChalkDrawing line(ChalkDrawing drawing, double x, Sign sign) {
        return ends(drawing, new Spot(x, -4.0D), new Spot(x, 4.0D), sign);
    }

    private static ChalkDrawing ends(ChalkDrawing drawing, Spot from, Spot to, Sign sign) {
        return drawing.line(from, to, false).drawing().mark(new Mark(from, sign, 0)).drawing().mark(new Mark(to, sign, 0)).drawing();
    }

    /** @return what it cost, in amethyst */
    private static int pushed(GameTestHelper helper, RuneAnchorBlockEntity anchor, Pig pig, ItemEntity offering, int dots, String where) {
        pig.setDeltaMovement(Vec3.ZERO);
        offering.setItem(new ItemStack(Items.AMETHYST_SHARD, 64));
        ProgramExecutionResult result = anchor.execute(helper.getLevel());
        helper.assertTrue(result.success() && Math.abs(pig.getDeltaMovement().y - dots * DOT) < 0.005D, where + ", " + dots + " dots: " + pig.getDeltaMovement() + ", " + result);
        pig.setDeltaMovement(Vec3.ZERO);
        return 64 - offering.getItem().getCount();
    }

    /** One symbol for each corner, clockwise from the north. */
    private static ChalkDrawing figure(Sign... signs) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -5.0D), false).drawing()
                .figure(new Shape(signs.length, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        for (int i = 0; i < signs.length; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / signs.length), signs[i], signs[i] == Sign.IMPULSE || signs[i] == Sign.AMOUNT || signs[i] == Sign.TIME ? 4 : 0)).drawing();
        }
        return drawing;
    }

    private static void biome(ServerLevel level, BlockPos center, String biome) {
        BlockPos low = center.offset(-8, -6, -8);
        BlockPos high = center.offset(8, 6, 8);
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),
                "fillbiome " + low.getX() + " " + low.getY() + " " + low.getZ() + " " + high.getX() + " " + high.getY() + " " + high.getZ() + " " + biome);
    }

    private static Pig pig(ServerLevel level, BlockPos center) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(center.getX() + 2.5D, center.getY(), center.getZ() + 1.5D, 0.0F, 0.0F);
        level.addFreshEntity(pig);
        return pig;
    }

    private static BlockPos floor(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
        clear(helper.getLevel(), center);
        BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, -1, RADIUS))
                .forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        // Whatever another test left here.
        biome(helper.getLevel(), center, "minecraft:plains");
        return center;
    }

    private static RuneAnchorBlockEntity anchor(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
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

    private static void finish(GameTestHelper helper, BlockPos center, Pig pig, ItemEntity offering) {
        pig.discard();
        offering.discard();
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
