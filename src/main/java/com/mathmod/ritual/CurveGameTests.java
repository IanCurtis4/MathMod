package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.CurveTrace;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Rolling;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.item.ChalkPurse;
import com.mathmod.program.ProgramExecutionResult;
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
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** Curves with the string: how far a magic goes, where creatures walk, and what each use of the string leaves on the floor. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CurveGameTests {
    private static final String BATCH = "curve_";
    private static final int HEIGHT = 262;
    private static final int RADIUS = 7;
    private static final Spot WEST = new Spot(-3.0D, 0.0D);
    private static final Spot EAST = new Spot(3.0D, 0.0D);
    private static final Spot NORTH = new Spot(0.0D, -4.0D);
    private static final Curve ELLIPSE = Curve.Ellipse.through(WEST, EAST, NORTH);

    private CurveGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1)
    public static void aPushStopsAtTheEdgeOfAnEllipse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Pig in = pig(level, center, new Spot(4.6D, 0.0D));
        // As far from the Anchor as the other one, where the curve is nearer.
        Pig out = pig(level, center, new Spot(0.0D, 4.6D));
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        anchor.setDrawing(figure(ellipse(), Sign.UP, 4));
        ProgramExecutionResult result = anchor.execute(level);
        helper.assertTrue(result.success() && in.getDeltaMovement().y > 0.3D && out.getDeltaMovement().y < 0.1D,
                "only the one inside: " + result + ", " + in.getDeltaMovement() + ", " + out.getDeltaMovement());
        int paid = 64 - offering.getItem().getCount();

        // With a circle inside, it starts there.
        in.setDeltaMovement(Vec3.ZERO);
        Pig near = pig(level, center, new Spot(0.0D, 1.5D));
        anchor.setDrawing(figure(ellipse().circle(Spot.CENTER, new Spot(0.0D, -2.0D), false).drawing(), Sign.UP, 4));
        ProgramExecutionResult between = anchor.execute(level);
        helper.assertTrue(between.success() && in.getDeltaMovement().y > 0.3D && near.getDeltaMovement().y < 0.1D && out.getDeltaMovement().y < 0.1D,
                "only the one between both: " + between + ", " + anchor.circle());
        helper.assertTrue(64 - offering.getItem().getCount() == 2 * paid && paid > 0, "a curve costs what a circle costs: " + paid);

        // The same edge, larger, for a magic that stays lit.
        CircleReading circle = CircleReading.of(figure(ellipse(), Sign.UP, 4));
        KeptCircle kept = new KeptCircle(circle);
        double scale = kept.until(1.0D) / circle.until();
        in.moveTo(center.getX() + 0.5D + 4.6D * scale, center.getY(), center.getZ() + 0.5D);
        out.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D + 4.6D * scale);
        List<LivingEntity> served = CorrespondenceRitual.served(level, center, kept, circle.phrases().getFirst());
        helper.assertTrue(scale > 1.0D && served.contains(in) && !served.contains(out), "the same edge at " + scale + ": " + served);
        finish(helper, center, List.of(in, out, near), offering);
    }

    @GameTest(template = "empty", batch = BATCH + 2, timeoutTicks = 540)
    public static void pigsWalkAlongAnEllipse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        List<Pig> pigs = List.of(walker(level, center, new Spot(0.0D, -4.0D)), walker(level, center, new Spot(4.2D, 1.0D)), walker(level, center, new Spot(-3.0D, 1.5D)));
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        anchor.setDrawing(figure(ellipse(), Sign.CHORD, 1).line(NORTH, new Spot(5.0D, 0.0D), false).drawing()
                .mark(new Mark(NORTH, Sign.GAP, 0)).drawing().mark(new Mark(new Spot(5.0D, 0.0D), Sign.REFINE, 0)).drawing());
        helper.assertTrue(anchor.circle().found() && anchor.circle().phrases().getFirst().chord().orElseThrow().curve().same(ELLIPSE), "the ellipse is the path: " + anchor.circle());
        double[] went = new double[3];
        double[] last = pigs.stream().mapToDouble(pig -> ELLIPSE.trace().share(spot(center, pig))).toArray();
        double[] farthest = new double[1];
        int ticks = 440;
        for (int tick = 1; tick <= ticks; tick++) {
            int now = tick;
            helper.runAfterDelay(tick, () -> {
                offering.setItem(new ItemStack(Items.AMETHYST_SHARD, 64));
                if (now % 4 == 0) {
                    ProgramExecutionResult result = anchor.execute(level);
                    helper.assertTrue(result.success(), "it must go on: " + result);
                }
                for (int i = 0; i < 3; i++) {
                    Spot at = spot(center, pigs.get(i));
                    double share = ELLIPSE.trace().share(at);
                    went[i] += Math.IEEEremainder(share - last[i], 1.0D);
                    last[i] = share;
                    if (now > 60) {
                        farthest[0] = Math.max(farthest[0], ELLIPSE.trace().distanceTo(at));
                    }
                }
            });
        }
        helper.runAfterDelay(ticks + 1, () -> {
            MathMod.LOGGER.info("Pigs on an ellipse went {} of it, {} blocks beside it at most", went, farthest[0]);
            helper.assertTrue(went[0] > 1.0D && went[1] > 1.0D && went[2] > 1.0D, "all the way around: " + java.util.Arrays.toString(went));
            helper.assertTrue(farthest[0] < 0.8D, "and on the line: " + farthest[0]);
            finish(helper, center, pigs, offering);
        });
    }

    @GameTest(template = "empty", batch = BATCH + 3, timeoutTicks = 200)
    public static void threeUsesOfTheStringDrawAnEllipse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 2.5D);
        player.getInventory().clearContent();
        player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
        ItemStack string = new ItemStack(ModItems.MARKING_STRING.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, string);
        int before = ChalkPurse.count(player, ModItems.CHALK.get());
        helper.runAfterDelay(1, () -> use(player, center, WEST));
        helper.runAfterDelay(8, () -> use(player, center, EAST));
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(anchor.drawing().isEmpty(), "two nails draw nothing");
            // Between the nails there is nothing left of the string.
            use(player, center, new Spot(1.0D, 0.0D));
            helper.assertTrue(anchor.drawing().isEmpty(), "a tight string draws nothing");
        });
        helper.runAfterDelay(22, () -> {
            use(player, center, NORTH);
            helper.assertTrue(DrawnFigures.curves(anchor.drawing()).size() == 1 && DrawnFigures.curves(anchor.drawing()).getFirst().same(ELLIPSE), "the ellipse: " + anchor.drawing());
            int spent = before - ChalkPurse.count(player, ModItems.CHALK.get());
            helper.assertTrue(spent == Math.ceil(ELLIPSE.trace().length() - 1.0E-6D), "a block for each block of it: " + spent);
            CompoundTag saved = anchor.saveWithFullMetadata(level.registryAccess());
            RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
            loaded.loadWithComponents(saved, level.registryAccess());
            helper.assertTrue(loaded.drawing().equals(anchor.drawing()), "saved with the world: " + loaded.drawing());
        });
        helper.runAfterDelay(29, () -> {
            clear(level, center);
            player.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH + 4, timeoutTicks = 200)
    public static void theStringDrawsOpenCurvesToo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 2.5D);
        player.getInventory().clearContent();
        player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MARKING_STRING.get()));
        Spot until = new Spot(4.0D, 0.0D);
        anchor.setDrawing(ChalkDrawing.EMPTY.line(new Spot(-5.0D, -4.0D), new Spot(5.0D, -4.0D), true).drawing());
        helper.runAfterDelay(1, () -> use(player, center, Spot.CENTER));
        helper.runAfterDelay(8, () -> use(player, center, new Spot(1.4D, -4.0D)));
        helper.runAfterDelay(15, () -> {
            use(player, center, until);
            Curve expected = Curve.Parabola.until(Spot.CENTER, NORTH, until);
            helper.assertTrue(DrawnFigures.curves(anchor.drawing()).size() == 1 && DrawnFigures.curves(anchor.drawing()).getFirst().same(expected), "the parabola: " + anchor.drawing());
            // Two guides that cross, so that there is a spot beside the nails, and the curve ends on the floor.
            anchor.setDrawing(ChalkDrawing.EMPTY.line(new Spot(-5.0D, -4.0D), new Spot(5.0D, -4.0D), true).drawing().line(new Spot(3.0D, -5.0D), new Spot(3.0D, 5.0D), true).drawing());
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.RULER.get()));
        });
        helper.runAfterDelay(22, () -> use(player, center, NORTH));
        helper.runAfterDelay(29, () -> use(player, center, new Spot(0.0D, 4.0D)));
        helper.runAfterDelay(36, () -> {
            use(player, center, new Spot(3.0D, -4.0D));
            Curve expected = Curve.Hyperbola.through(NORTH, new Spot(0.0D, 4.0D), new Spot(3.0D, -4.0D));
            helper.assertTrue(DrawnFigures.curves(anchor.drawing()).size() == 1 && DrawnFigures.curves(anchor.drawing()).getFirst().same(expected), "the hyperbola: " + anchor.drawing());
            CompoundTag saved = anchor.saveWithFullMetadata(level.registryAccess());
            RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
            loaded.loadWithComponents(saved, level.registryAccess());
            helper.assertTrue(loaded.drawing().equals(anchor.drawing()), "saved with the world: " + loaded.drawing());
            clear(level, center);
            player.discard();
            helper.succeed();
        });
    }

    /** Ring, wheel and hole on the floor: what does not fit, a curve with three points, and then the wheel that somebody has to find. */
    @GameTest(template = "empty", batch = BATCH + 7, timeoutTicks = 200)
    public static void threeUsesOfTheWheelRollIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 2.5D);
        player.getInventory().clearContent();
        player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
        ItemStack wheel = new ItemStack(ModItems.TOOTHED_WHEEL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wheel);
        ChalkDrawing ring = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(6.0D, 0.0D), true).drawing();
        List<Spot> uses = List.of(new Spot(6.0D, 0.0D), new Spot(6.0D, 0.0D), new Spot(0.0D, 5.0D), new Spot(2.0D, 0.0D), new Spot(-3.0D, 0.0D), new Spot(5.0D, 0.0D),
                new Spot(6.0D, 0.0D), new Spot(3.0D, 0.0D), new Spot(5.0D, 0.0D), new Spot(6.0D, 0.0D), new Spot(3.0D, 0.0D), new Spot(6.0D, 0.0D));
        for (int i = 0; i < uses.size(); i++) {
            int now = i;
            helper.runAfterDelay(1 + 7L * i, () -> {
                if (now == 1) {
                    helper.assertTrue(!wheel.has(ModDataComponents.LAID_INSTRUMENT.get()), "without a ring it does not lie");
                    anchor.setDrawing(ring);
                }
                int before = ChalkPurse.count(player, ModItems.CHALK.get());
                use(player, center, uses.get(now));
                List<Stroke> drawn = anchor.drawing().strokes();
                int spent = before - ChalkPurse.count(player, ModItems.CHALK.get());
                switch (now) {
                    case 2 -> helper.assertTrue(wheel.get(ModDataComponents.LAID_INSTRUMENT.get()).isHalf(), "its middle is not in line with the ring there");
                    case 4 -> helper.assertTrue(drawn.size() == 1 && !wheel.get(ModDataComponents.LAID_INSTRUMENT.get()).isHalf(), "the hole is not in the wheel");
                    case 5 -> {
                        helper.assertTrue(drawn.size() == 2 && drawn.getLast() instanceof Stroke.Bend bend && bend.curve() instanceof Curve.Wheels three && three.points() == 3, "three points: " + drawn);
                        helper.assertTrue(spent == drawn.getLast().chalk() && spent > 20, "a block for each block of it: " + spent);
                        RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
                        loaded.loadWithComponents(anchor.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
                        helper.assertTrue(loaded.drawing().equals(anchor.drawing()), "saved with the world: " + loaded.drawing());
                        anchor.setDrawing(ring);
                    }
                    case 8 -> helper.assertTrue(drawn.size() == 2 && drawn.getLast() instanceof Stroke.Bend bend && bend.curve() instanceof Curve.Ellipse, "half a ring draws an ellipse: " + drawn);
                    case 11 -> {
                        // At the rim it goes over the direction of the Anchor, in real chalk.
                        helper.assertTrue(drawn.size() == 3 && drawn.getLast() instanceof Stroke.Line line && line.length() > 11.9D && spent == 12, "and a straight line at the rim: " + drawn);
                        clear(level, center);
                        player.discard();
                        helper.succeed();
                    }
                    default -> { }
                }
            });
        }
    }

    /** All the way along a star of eight points, over every one of its crossings. */
    @GameTest(template = "empty", batch = BATCH + 8, timeoutTicks = 1400)
    public static void aPigGoesStraightOnWhereAPathCrossesItself(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        ChalkDrawing star = ChalkDrawing.EMPTY.stroke(Rolling.lay(ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(6.0D, 0.0D), true).drawing(), new Spot(6.0D, 0.0D), new Spot(3.75D, 0.0D)).rolling()
                .stroke(new Spot(6.0D, 0.0D), false, ChalkColor.WHITE, false).orElseThrow()).drawing();
        CurveTrace trace = DrawnFigures.curves(star).getFirst().trace();
        Spot from = trace.on(0.0D);
        Spot to = trace.on(0.1D);
        List<Pig> pigs = List.of(walker(level, center, trace.on(0.04D)));
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        anchor.setDrawing(figure(star.circle(Spot.CENTER, new Spot(7.0D, 0.0D), false).drawing(), Sign.CHORD, 1).line(from, to, false).drawing()
                .mark(new Mark(from, Sign.GAP, 0)).drawing().mark(new Mark(to, Sign.REFINE, 0)).drawing());
        helper.assertTrue(anchor.circle().found() && anchor.circle().phrases().getFirst().chord().orElseThrow().curve() != null, "the star is the path: " + anchor.circle());
        double[] seen = {0.0D, trace.share(spot(center, pigs.getFirst())), 0.0D, 0.0D};
        int ticks = 1300;
        for (int tick = 1; tick <= ticks; tick++) {
            int now = tick;
            helper.runAfterDelay(tick, () -> {
                offering.setItem(new ItemStack(Items.AMETHYST_SHARD, 64));
                if (now % 4 == 0) {
                    ProgramExecutionResult result = anchor.execute(level);
                    helper.assertTrue(result.success(), "it must go on: " + result);
                }
                Vec3 going = pigs.getFirst().getDeltaMovement();
                double share = trace.share(spot(center, pigs.getFirst()), new Spot(going.x, going.z), 1.0D);
                double part = Math.IEEEremainder(share - seen[1], 1.0D);
                seen[0] += part;
                seen[1] = share;
                seen[2] = Math.max(seen[2], Math.abs(part));
                seen[3] = Math.max(seen[3], trace.distanceTo(spot(center, pigs.getFirst())));
            });
        }
        helper.runAfterDelay(ticks + 1, () -> {
            MathMod.LOGGER.info("A pig on a star went {} of it, {} at once at most, {} blocks beside it at most", seen[0], seen[2], seen[3]);
            helper.assertTrue(seen[0] > 1.0D && seen[2] < 0.06D && seen[3] < 0.9D, "all of it, and never to another piece: " + java.util.Arrays.toString(seen));
            finish(helper, center, pigs, offering);
        });
    }

    /** Two equal wheels make an edge with a dent, and whoever stands in the dent is outside. */
    @GameTest(template = "empty", batch = BATCH + 9, timeoutTicks = 100)
    public static void aPushStopsInTheDentOfAWheelCurve(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        Spot rim = new Spot(2.0D, 0.0D);
        ChalkDrawing heart = ChalkDrawing.EMPTY.stroke(Rolling.lay(ChalkDrawing.EMPTY.circle(Spot.CENTER, rim, true).drawing(), rim, new Spot(4.0D, 0.0D)).rolling().stroke(rim, false, ChalkColor.WHITE, false).orElseThrow()).drawing();
        List<Pig> pigs = List.of(pig(level, center, new Spot(-4.0D, 0.0D)), pig(level, center, new Spot(4.0D, 0.0D)));
        ItemEntity offering = drop(level, center);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        // The figure lies inside the dent, so it is as small as its symbols allow.
        ChalkDrawing drawing = heart.figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -1.5D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.CREATURES, Sign.UP, Sign.IMPULSE};
        for (int i = 0; i < 3; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(1.5D, Math.PI * 2.0D * i / 3.0D), signs[i], 0)).drawing();
        }
        anchor.setDrawing(drawing);
        helper.runAfterDelay(2, () -> {
            ProgramExecutionResult result = anchor.execute(level);
            helper.assertTrue(result.success(), "it works: " + result + " " + anchor.circle());
            helper.assertTrue(pigs.get(0).getDeltaMovement().y > 0.1D && pigs.get(1).getDeltaMovement().y < 0.1D, "one is in and one is in the dent: " + pigs.get(0).getDeltaMovement() + pigs.get(1).getDeltaMovement());
            finish(helper, center, pigs, offering);
        });
    }

    /** Straight throws over a parabola, first with nothing to pay and then with an amethyst. */
    @GameTest(template = "empty", batch = BATCH + 5, timeoutTicks = 260)
    public static void straightThrowsGatherAtTheAnchor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        RuneAnchorBlockEntity anchor = anchor(level, center);
        anchor.setDrawing(mirror());
        List<ItemEntity> lost = thrown(level, center, 3.0D, -4.0D);
        List<ItemEntity> gathered = new ArrayList<>();
        ItemEntity[] offering = new ItemEntity[1];
        helper.runAfterDelay(40, () -> {
            for (ItemEntity item : lost) {
                helper.assertTrue(far(center, Spot.CENTER, item) > 2.0D, "unpaid, it goes over the chalk: " + item.position().subtract(Vec3.atCenterOf(center)));
                item.discard();
            }
            offering[0] = drop(level, center);
            offering[0].setItem(new ItemStack(Items.AMETHYST_SHARD, 2));
            gathered.addAll(thrown(level, center, -5.0D, -4.0D, -3.0D, -2.0D, 2.5D, 3.5D, 4.5D, 5.25D));
        });
        helper.runAfterDelay(120, () -> {
            for (ItemEntity item : gathered) {
                helper.assertTrue(item.isAlive() && far(center, Spot.CENTER, item) < 1.0D, "at the Anchor: " + item.getItem() + item.position().subtract(Vec3.atCenterOf(center)));
            }
            helper.assertTrue(offering[0].getItem().getCount() == 1 && anchor.rebounds().left() == 8, "one amethyst is for sixteen: " + offering[0].getItem() + ", " + anchor.rebounds().left());
            RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(center, anchor.getBlockState());
            loaded.loadWithComponents(anchor.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            helper.assertTrue(loaded.rebounds().left() == 8 && loaded.drawing().equals(anchor.drawing()), "what is paid stays paid");
            helper.assertTrue(level.getBlockState(center).getValue(RuneAnchorBlock.LIT), "it is lit while it turns things");
            anchor.setDrawing(ChalkDrawing.EMPTY);
            helper.assertTrue(!level.getBlockState(center).getValue(RuneAnchorBlock.LIT), "and dark without its drawing");
            gathered.forEach(ItemEntity::discard);
            finish(helper, center, List.of(), offering[0]);
        });
    }

    /** The same throws, with a hyperbola before the Anchor, end in a chest behind the parabola. Nearer to the middle, the Anchor is in the way. */
    @GameTest(template = "empty", batch = BATCH + 6, timeoutTicks = 320)
    public static void aSecondCurveSendsThemToTheChestBehind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper);
        BlockPos hopper = center.offset(0, -1, -4);
        level.setBlockAndUpdate(hopper.below(), Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(hopper, Blocks.HOPPER.defaultBlockState());
        RuneAnchorBlockEntity anchor = anchor(level, center);
        Spot through = new Spot(Math.sqrt(4.0D - 0.390625D), 0.625D);
        anchor.setDrawing(mirror().curve(Curve.Hyperbola.through(Spot.CENTER, NORTH, through), false, ChalkColor.WHITE, false).drawing().mark(new Mark(through, Sign.REBOUND, 0)).drawing());
        ItemEntity offering = drop(level, center);
        List<ItemEntity> items = thrown(level, center, -5.0D, -4.0D, -2.75D, 3.0D, 3.5D, 4.5D);
        helper.runAfterDelay(200, () -> {
            Container chest = (Container) level.getBlockEntity(hopper.below());
            int in = IntStream.range(0, chest.getContainerSize()).map(slot -> chest.getItem(slot).getCount()).sum();
            helper.assertTrue(in == 6, in + " in the chest, and " + items.stream().filter(ItemEntity::isAlive).map(item -> item.getItem() + " " + item.position().subtract(Vec3.atCenterOf(center))).toList());
            chest.clearContent();
            level.setBlockAndUpdate(hopper.below(), Blocks.AIR.defaultBlockState());
            finish(helper, center, List.of(), offering);
        });
    }

    /** A parabola around the Anchor that turns what reaches it. */
    private static ChalkDrawing mirror() {
        Curve parabola = Curve.Parabola.until(Spot.CENTER, NORTH, new Spot(Math.sqrt(32.0D), 2.0D));
        return ChalkDrawing.EMPTY.curve(parabola, false, ChalkColor.WHITE, false).drawing().mark(new Mark(new Spot(0.0D, -2.0D), Sign.REBOUND, 0)).drawing();
    }

    /** To the north, as a throw from the hand: three blocks or so before it lies on the floor. Each is another item, so they never join. */
    private static List<ItemEntity> thrown(ServerLevel level, BlockPos center, double... places) {
        List<Item> kinds = List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.COAL, Items.STICK, Items.BRICK, Items.FLINT, Items.BONE, Items.STRING);
        List<ItemEntity> items = new ArrayList<>();
        for (int i = 0; i < places.length; i++) {
            double x = places[i];
            ItemEntity item = new ItemEntity(level, center.getX() + 0.5D + x, center.getY() + 1.0D, center.getZ() + 0.5D + x * x / 8.0D - 2.0D + 1.8D, new ItemStack(kinds.get(i)), 0.0D, 0.1D, -0.3D);
            item.setNeverPickUp();
            level.addFreshEntity(item);
            items.add(item);
        }
        return items;
    }

    private static double far(BlockPos center, Spot goal, ItemEntity item) {
        return goal.distanceTo(new Spot(item.getX() - center.getX() - 0.5D, item.getZ() - center.getZ() - 0.5D));
    }

    private static void use(ServerPlayer player, BlockPos center, Spot spot) {
        ItemStack stack = player.getMainHandItem();
        Item item = stack.getItem();
        BlockPos floor = BlockPos.containing(center.getX() + 0.5D + spot.x(), center.getY() - 1, center.getZ() + 0.5D + spot.z());
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(
                new Vec3(center.getX() + 0.5D + spot.x(), center.getY(), center.getZ() + 0.5D + spot.z()), Direction.UP, floor, false)));
    }

    private static ChalkDrawing ellipse() {
        return ChalkDrawing.EMPTY.curve(ELLIPSE, false, ChalkColor.WHITE, false).drawing();
    }

    private static ChalkDrawing figure(ChalkDrawing around, Sign where, int dots) {
        ChalkDrawing drawing = around.figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.CREATURES, where, Sign.IMPULSE};
        for (int i = 0; i < 3; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / 3.0D), signs[i], i == 2 ? dots : 0)).drawing();
        }
        return drawing;
    }

    private static Spot spot(BlockPos center, Pig pig) {
        return new Spot(pig.getX() - center.getX() - 0.5D, pig.getZ() - center.getZ() - 0.5D);
    }

    /** One that has weight and feet, and no wishes. */
    private static Pig walker(ServerLevel level, BlockPos center, Spot spot) {
        Pig pig = pig(level, center, spot);
        pig.setNoAi(false);
        pig.goalSelector.removeAllGoals(goal -> true);
        return pig;
    }

    private static Pig pig(ServerLevel level, BlockPos center, Spot spot) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(center.getX() + 0.5D + spot.x(), center.getY(), center.getZ() + 0.5D + spot.z(), 0.0F, 0.0F);
        level.addFreshEntity(pig);
        return pig;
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

    private static void finish(GameTestHelper helper, BlockPos center, List<Pig> pigs, ItemEntity offering) {
        pigs.forEach(Pig::discard);
        offering.discard();
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
