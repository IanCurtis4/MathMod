package com.mathmod.ritual;

import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import net.minecraft.world.effect.MobEffects;
import com.mathmod.path.PathKind;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.ChalkPowderBlockEntity;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.SurfaceChalkBlock;
import com.mathmod.item.ChalkPowder;
import com.mathmod.item.MineralChalkRecipe;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import com.mathmod.tables.BalanceGameTests;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.item.ChalkPurse;
import com.mathmod.item.MineralBarRecipe;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.stream.Stream;

/** A circle whose magic goes along a line of chalk. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PathGameTests {
    /** South of the places of the other tests. */
    private static final int SOUTH = 160 * 300;
    private static final int HEIGHT = 120;
    /** How long the ground of a test may take to load. This is time, and no beat of the test passes meanwhile. */
    private static final Duration LOADING = Duration.ofSeconds(30L);

    private PathGameTests() {
    }

    /** A floor of stone in the air with an Anchor on it, and everything on it goes away at the end. */
    static final class Ground {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos middle;
        final RuneAnchorBlockEntity anchor;
        final ServerPlayer player;
        private final List<Entity> guests = new ArrayList<>();
        private final int west;
        private final int east;
        private final int side;

        Ground(GameTestHelper helper, int number, int west, int east, int side) {
            this.helper = helper;
            this.west = west;
            this.east = east;
            this.side = side;
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            middle = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, SOUTH + number * 160 + 8);
            force(true);
            waitForChunks();
            BlockPos.betweenClosed(middle.offset(-west, -1, -side), middle.offset(east, -1, side)).forEach(pos -> put(pos.immutable(), Blocks.STONE.defaultBlockState()));
            put(middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
            player = RitualGameTests.player(helper, middle);
        }

        private void force(boolean loaded) {
            chunks().forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, loaded));
        }

        private Stream<ChunkPos> chunks() {
            return ChunkPos.rangeClosed(new ChunkPos(middle.offset(-west - 8, 0, -side - 8)), new ChunkPos(middle.offset(east + 8, 0, side + 8)));
        }

        /** A creature or an item in a chunk that is still loading is not found and does not move, and the beats of a test go by faster than chunks load. */
        private void waitForChunks() {
            long end = System.nanoTime() + LOADING.toNanos();
            while (!chunks().allMatch(chunk -> level.isPositionEntityTicking(chunk.getWorldPosition()))) {
                helper.assertTrue(System.nanoTime() < end, "the chunks are still loading");
                if (!level.getChunkSource().pollTask()) {
                    LockSupport.parkNanos(100_000L);
                }
            }
        }

        void put(BlockPos pos, BlockState state) {
            level.setBlockAndUpdate(pos, state);
        }

        BlockPos at(int x, int z) {
            return middle.offset(x, 0, z);
        }

        void chalk(int fromX, int fromZ, int toX, int toZ) {
            int steps = Math.max(Math.abs(toX - fromX), Math.abs(toZ - fromZ));
            for (int i = 0; i <= steps; i++) {
                put(at(fromX + Integer.signum(toX - fromX) * i, fromZ + Integer.signum(toZ - fromZ) * i), ModBlocks.CHALK_GLYPH.get().defaultBlockState());
            }
        }

        /** Writes a symbol on a block of line, as the chalk does. */
        void sign(int x, int z, Sign sign) {
            put(at(x, z), level.getBlockState(at(x, z)).setValue(ChalkGlyphBlock.CORNER, true));
            List<Mark> marks = new ArrayList<>(anchor.drawing().marks());
            marks.add(new Mark(new Spot(x, z), sign, 0));
            anchor.setDrawing(new ChalkDrawing(anchor.drawing().strokes(), marks));
        }

        Mob guest(EntityType<? extends Mob> type, double x, double z) {
            Mob mob = type.create(level);
            mob.moveTo(middle.getX() + 0.5D + x, middle.getY(), middle.getZ() + 0.5D + z, 0.0F, 0.0F);
            mob.setPersistenceRequired();
            mob.goalSelector.removeAllGoals(goal -> true);
            mob.targetSelector.removeAllGoals(goal -> true);
            level.addFreshEntity(mob);
            guests.add(mob);
            return mob;
        }

        ServerPlayer person(double x) {
            ServerPlayer person = RitualGameTests.player(helper, middle);
            person.setUUID(UUID.randomUUID());
            person.moveTo(middle.getX() + 0.5D + x, middle.getY(), middle.getZ() + 0.5D);
            guests.add(person);
            return person;
        }

        ItemEntity offering(int count) {
            ItemEntity item = RitualGameTests.drop(level, middle, Items.AMETHYST_SHARD, count);
            guests.add(item);
            return item;
        }

        /** How far somebody stands from the line, which goes to the east. */
        double beside(Entity entity) {
            return Math.abs(entity.getZ() - middle.getZ() - 0.5D);
        }

        PathRun run() {
            return PathBook.of(level).run(middle).orElseThrow();
        }

        String told() {
            return RuneAnchorBlock.describe(player, anchor).stream().map(Component::toString).toList().toString();
        }

        void done() {
            BlockPos.betweenClosed(middle.offset(-west, 0, -side), middle.offset(east, 3, side)).forEach(pos -> put(pos.immutable(), Blocks.AIR.defaultBlockState()));
            BlockPos.betweenClosed(middle.offset(-west, -1, -side), middle.offset(east, -1, side)).forEach(pos -> put(pos.immutable(), Blocks.AIR.defaultBlockState()));
            RitualGameTests.finish(level, middle, guests.toArray(Entity[]::new));
            player.discard();
            force(false);
            helper.succeed();
        }
    }

    /** A push in a circle, whose radius is how far it reaches to each side of its line. */
    static ChalkDrawing push(double radius, Sign who, Sign where, int dots) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -radius), false).drawing()
                .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -2.0D), false, ChalkColor.WHITE).drawing();
        List<Sign> signs = Arrays.asList(who, where, Sign.IMPULSE);
        for (int i = 0; i < 3; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(2.0D, Math.PI * 2.0D * i / 3.0D), signs.get(i), i == 2 ? dots : 0)).drawing();
        }
        return drawing;
    }

    /** The part of the plan: a single circle clears a whole corridor of monsters. */
    @GameTest(template = "empty", batch = "path_corridor", timeoutTicks = 500)
    public static void aSingleCircleClearsACorridor(GameTestHelper helper) {
        Ground ground = new Ground(helper, 0, 8, 28, 9);
        ground.anchor.setDrawing(push(3.0D, Sign.FOES, Sign.AWAY, 8));
        ground.chalk(3, 0, 24, 0);
        ground.sign(5, 0, Sign.HERE);
        ground.sign(7, 0, Sign.REFINE);
        List<Mob> foes = new ArrayList<>();
        for (int x = 5; x <= 17; x += 2) {
            foes.add(ground.guest(EntityType.HUSK, x, x % 4 == 1 ? 0.4D : -0.4D));
        }
        Mob pig = ground.guest(EntityType.PIG, 10, 0.3D);
        ItemEntity offering = ground.offering(64);

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(ground.anchor.path().isPresent() && ground.anchor.circle().found() && ground.anchor.isPath(ground.level), "the circle goes along the line: " + ground.anchor.path() + ", " + ground.anchor.circle());
            helper.assertTrue(ground.told().contains("path.mathmod.says_line") && ground.told().contains("path.mathmod.ready"), "the Anchor says so before: " + ground.told());
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success(), "a touch lights it: " + ground.anchor.refusal());
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success() && !PathBook.of(ground.level).lit(ground.middle), "another puts it out");
            int left = offering.getItem().getCount();
            helper.assertTrue(left < 64 && ground.anchor.execute(ground.level, ground.player).success() && offering.getItem().getCount() == left, "what was paid is still there: " + left);
            helper.assertTrue(ground.run().root().orElseThrow().line().length() == 16, "eight dots go sixteen blocks: " + ground.run().root().orElseThrow().line().length());
            String arrives = PathWords.arrives(ground.level, ground.at(6, 0)).map(Component::toString).orElse("");
            helper.assertTrue(arrives.contains("path.mathmod.arrives") && arrives.contains("4, 8, 4"), "four blocks past the circle half of it is left: " + arrives);
            helper.assertTrue(PathWords.arrives(ground.level, ground.at(22, 0)).isEmpty(), "nothing arrives past its end");
        });
        helper.runAfterDelay(260, () -> {
            for (Mob foe : foes) {
                helper.assertTrue(ground.beside(foe) > 2.8D, "none is left in the corridor: " + foe.position() + " of " + ground.middle);
            }
            helper.assertTrue(ground.beside(pig) < 1.0D, "an animal is no monster: " + pig.position());
            helper.assertTrue(ground.anchor.getBlockState().getValue(RuneAnchorBlock.LIT), "the Anchor shines");
            PathRun saved = PathRun.load(ground.run().save());
            helper.assertTrue(saved != null && saved.lit() && saved.signs().equals(ground.run().signs()) && saved.circle().equals(ground.run().circle()) && saved.stretches().size() == 1, "it is saved");
            // Every block of the path may be taken away.
            ground.put(ground.at(9, 0), Blocks.AIR.defaultBlockState());
        });
        helper.runAfterDelay(290, () -> {
            helper.assertTrue(ground.run().root().orElseThrow().line().length() == 6, "it ends at the gap: " + ground.run().root().orElseThrow().line().length());
            ground.put(ground.at(5, 0), Blocks.AIR.defaultBlockState());
            ground.put(ground.at(7, 0), Blocks.AIR.defaultBlockState());
        });
        helper.runAfterDelay(310, () -> {
            helper.assertTrue(PathBook.of(ground.level).run(ground.middle).isEmpty() && ground.anchor.circle().found() && !ground.anchor.getBlockState().getValue(RuneAnchorBlock.LIT), "without its symbol it is a circle like any other");
            ground.done();
        });
    }

    /** The part of the plan: pigs go around a curve and reach the pen. */
    @GameTest(template = "empty", batch = "path_curve", timeoutTicks = 500)
    public static void pigsGoAroundACurveToTheirPen(GameTestHelper helper) {
        Ground ground = new Ground(helper, 2, 8, 24, 18);
        ground.anchor.setDrawing(push(3.0D, Sign.CREATURES, Sign.CHORD, 8));
        // Six blocks to the east, a quarter of a circle with a radius of 4, and then to the south.
        ground.chalk(3, 0, 7, 0);
        ground.chalk(8, 1, 8, 1);
        ground.chalk(9, 1, 9, 1);
        ground.chalk(10, 2, 10, 2);
        ground.chalk(11, 3, 11, 8);
        ground.put(ground.at(8, 1), Blocks.AIR.defaultBlockState());
        // The pen, open where the line comes in.
        for (int i = 0; i <= 6; i++) {
            ground.put(ground.at(8, 8 + i), Blocks.OAK_FENCE.defaultBlockState());
            ground.put(ground.at(14, 8 + i), Blocks.OAK_FENCE.defaultBlockState());
            ground.put(ground.at(8 + i, 14), Blocks.OAK_FENCE.defaultBlockState());
        }
        ground.chalk(8, 0, 8, 0);
        ground.sign(4, 0, Sign.HERE);
        List<Mob> pigs = List.of(ground.guest(EntityType.PIG, 4, 0.6D), ground.guest(EntityType.PIG, 5, -0.8D), ground.guest(EntityType.COW, 6, 1.0D));
        ground.offering(64);
        helper.runAfterDelay(2, () -> helper.assertTrue(!ground.anchor.execute(ground.level, ground.player).success() && ground.anchor.refusal().orElseThrow().messageKey().equals("path.mathmod.problem.no_way"), "one symbol gives no way: " + ground.anchor.refusal()));
        helper.runAfterDelay(10, () -> {
            ground.sign(6, 0, Sign.REFINE);
            // A line that goes two ways.
            ground.chalk(7, -1, 7, -4);
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(!ground.anchor.execute(ground.level, ground.player).success() && ground.anchor.refusal().orElseThrow().messageKey().equals("path.mathmod.fork"), "two ways ask for a node: " + ground.anchor.refusal() + ", " + ground.anchor.circle());
            BlockPos.betweenClosed(ground.at(7, -4), ground.at(7, -1)).forEach(pos -> ground.put(pos.immutable(), Blocks.AIR.defaultBlockState()));
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success(), "now it goes: " + ground.anchor.refusal());
            helper.assertTrue(ground.told().contains("where.chord.line"), "the Anchor says which way: " + ground.told());
        });
        helper.runAfterDelay(330, () -> {
            for (Mob pig : pigs) {
                double x = pig.getX() - ground.middle.getX() - 0.5D;
                double z = pig.getZ() - ground.middle.getZ() - 0.5D;
                helper.assertTrue(z > 8.0D && Math.abs(x - 11.0D) < 3.0D, "it is in the pen: " + x + ", " + z);
            }
            ground.done();
        });
    }

    /** The part of the plan: a node sends pigs to two pens, in turns, and gives the force back. */
    @GameTest(template = "empty", batch = "path_node", timeoutTicks = 500)
    public static void aNodeSendsPigsTwoWays(GameTestHelper helper) {
        Ground ground = new Ground(helper, 3, 8, 24, 18);
        ground.anchor.setDrawing(push(3.0D, Sign.CREATURES, Sign.CHORD, 8));
        ground.put(ground.at(10, 0).below(), ModBlocks.CHALK_NODE.get().defaultBlockState());
        ground.chalk(3, 0, 10, 0);
        ground.chalk(10, 1, 10, 9);
        ground.chalk(10, -1, 10, -9);
        ground.sign(4, 0, Sign.HERE);
        ground.sign(6, 0, Sign.REFINE);
        List<Mob> pigs = List.of(ground.guest(EntityType.PIG, 4, 0.7D), ground.guest(EntityType.PIG, 5, -0.7D), ground.guest(EntityType.PIG, 6, 0.6D), ground.guest(EntityType.PIG, 7, -0.6D));
        ground.offering(64);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success(), "it goes: " + ground.anchor.refusal());
            helper.assertTrue(ground.run().stretches().size() == 2, "one node, two stretches: " + ground.run().stretches().size());
            String past = PathWords.arrives(ground.level, ground.at(10, 4)).map(Component::toString).orElse("");
            helper.assertTrue(past.contains("path.mathmod.arrives_node") && past.contains("4, 8, 4"), "the node gives the whole force back: " + past);
            helper.assertTrue(PathWords.arrives(ground.level, ground.at(10, -4)).isPresent(), "on both ways");
        });
        helper.runAfterDelay(300, () -> {
            List<Double> ends = pigs.stream().map(pig -> pig.getZ() - ground.middle.getZ() - 0.5D).toList();
            helper.assertTrue(ends.stream().filter(z -> z > 7.0D).count() == 2 && ends.stream().filter(z -> z < -7.0D).count() == 2, "two each way: " + ends);
            PathRun saved = PathRun.load(ground.run().save());
            helper.assertTrue(saved != null && saved.stretches().size() == 2, "both stretches are saved");
            saved.find(ground.level);
            helper.assertTrue(saved.stretches().stream().map(stretch -> stretch.line().steps().size()).toList().equals(ground.run().stretches().stream().map(stretch -> stretch.line().steps().size()).toList()), "and found again as they were");
            // Without its node the line only goes two ways.
            ground.put(ground.at(10, 0).below(), Blocks.STONE.defaultBlockState());
        });
        helper.runAfterDelay(330, () -> {
            helper.assertTrue(ground.run().fork().filter(ground.at(10, 0)::equals).isPresent() && ground.told().contains("path.mathmod.fork"), "it asks for the node: " + ground.told());
            ground.done();
        });
    }

    /** The part of the plan: a road of 3000 blocks is no weight for a server, and goes on without its Anchor. */
    @GameTest(template = "empty", batch = "path_road", timeoutTicks = 900)
    public static void aLongRoadSleeps(GameTestHelper helper) {
        int end = 3000;
        int nodes = 32;
        int far = 90 * nodes;
        Ground ground = new Ground(helper, 4, 8, end + 8, 3);
        ground.anchor.setDrawing(push(3.0D, Sign.CREATURES, Sign.CHORD, 8));
        for (int x = 3 + nodes; x < end; x += nodes) {
            ground.put(ground.at(x, 0).below(), ModBlocks.CHALK_NODE.get().defaultBlockState());
        }
        ground.chalk(3, 0, end, 0);
        ground.sign(4, 0, Sign.HERE);
        ground.sign(6, 0, Sign.REFINE);
        ground.offering(64);
        BlockPos chest = ground.at(3 + far, 2);
        ground.put(chest, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) ground.level.getBlockEntity(chest);
        cistern.add(200);
        int full = cistern.amount();
        double[] start = new double[1];
        Mob[] pig = new Mob[1];
        helper.runAfterDelay(2, () -> {
            // Until the chalk of a stone goes that far.
            BalanceGameTests.with("'chalk':{}", "'path':{'blocks_until_half':32}", () -> helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success(), "it goes: " + ground.anchor.refusal()));
            PathRun run = ground.run();
            helper.assertTrue(run.stretches().size() == 94 && !run.isFull() && run.stretches().stream().allMatch(stretch -> stretch.line().whole()), "94 stretches: " + run.stretches().size());
            long before = System.nanoTime();
            for (int i = 0; i < 400; i++) {
                run.tick(ground.level, i);
            }
            double empty = (System.nanoTime() - before) / 400.0D / 1000.0D;
            pig[0] = ground.guest(EntityType.PIG, far + 6, 0.5D);
            start[0] = pig[0].getX();
            before = System.nanoTime();
            for (int i = 0; i < 400; i++) {
                run.tick(ground.level, i);
            }
            double one = (System.nanoTime() - before) / 400.0D / 1000.0D;
            pig[0].setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            MathMod.LOGGER.info("A road of 3000 blocks takes {} microseconds for each tick, and {} with somebody on it", Math.round(empty), Math.round(one));
            helper.assertTrue(empty < 1000.0D && one < 1000.0D, "less than a millisecond of 50: " + empty + ", " + one);
            helper.assertTrue(run.stretches().stream().filter(PathRun.Stretch::awake).count() == 1, "only one is awake");
            // Whoever stands there would keep the Anchor loaded.
            ground.level.getServer().getPlayerList().remove(ground.player);
            for (int x = (ground.middle.getX() - 16) >> 4; x <= (ground.middle.getX() + far - 64) >> 4; x++) {
                for (int z = (ground.middle.getZ() - 16) >> 4; z <= (ground.middle.getZ() + 16) >> 4; z++) {
                    ground.level.setChunkForced(x, z, false);
                }
            }
        });
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(!ground.level.isLoaded(ground.middle), "the Anchor is not loaded any more, and the road loads nothing");
            helper.assertTrue(pig[0].getX() > start[0] + 20.0D, "a pig goes on far away: " + (pig[0].getX() - start[0]));
            helper.assertTrue(cistern.amount() < full && cistern.amount() > 0, "the Cistern beside the node pays: " + cistern.amount() + " of " + full);
            for (int x = (ground.middle.getX() - 16) >> 4; x <= (ground.middle.getX() + far - 64) >> 4; x++) {
                for (int z = (ground.middle.getZ() - 16) >> 4; z <= (ground.middle.getZ() + 16) >> 4; z++) {
                    ground.level.setChunkForced(x, z, true);
                }
            }
        });
        helper.runAfterDelay(420, ground::done);
    }

    /** The part of the plan: a creature goes up a wall along the line, and over its edge. */
    @GameTest(template = "empty", batch = "path_wall", timeoutTicks = 500)
    public static void aPigClimbsAWall(GameTestHelper helper) {
        Ground ground = new Ground(helper, 5, 8, 24, 5);
        ground.anchor.setDrawing(push(3.0D, Sign.CREATURES, Sign.CHORD, 8));
        // A house of six blocks, with a line to it, up its wall and along its roof.
        BlockPos.betweenClosed(ground.at(8, -2), ground.at(20, 2).above(5)).forEach(pos -> ground.put(pos.immutable(), Blocks.STONE.defaultBlockState()));
        // Something to stop at, near enough to the end of the line to go back from.
        BlockPos.betweenClosed(ground.at(15, -2).above(6), ground.at(15, 2).above(8)).forEach(pos -> ground.put(pos.immutable(), Blocks.STONE.defaultBlockState()));
        ItemStack chalk = MineralChalkRecipe.made(ChalkPowder.of(new ItemStack(Items.AMETHYST_BLOCK)).orElseThrow(), ItemStack.EMPTY, 1);
        ground.chalk(3, 0, 7, 0);
        for (int y = 1; y < 6; y++) {
            BlockState line = SurfaceChalkBlock.on(ModBlocks.SURFACE_CHALK.get().defaultBlockState(), ground.level, ground.at(7, 0).above(y), Direction.EAST).orElseThrow();
            ground.put(ground.at(7, 0).above(y), line);
            ((ChalkPowderBlockEntity) ground.level.getBlockEntity(ground.at(7, 0).above(y))).drawnWith(chalk);
        }
        for (int x = 8; x < 14; x++) {
            ground.put(ground.at(x, 0).above(6), ModBlocks.CHALK_GLYPH.get().defaultBlockState());
        }
        ground.sign(4, 0, Sign.HERE);
        ground.sign(6, 0, Sign.REFINE);
        Mob pig = ground.guest(EntityType.PIG, 4, 0.4D);
        ground.offering(64);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success(), "it goes: " + ground.anchor.refusal());
            helper.assertTrue(ground.run().stretches().iterator().next().line().steps().size() == 1 + 5 + 5 + 6, "floor, wall and roof: " + ground.run().stretches().iterator().next().line().steps().size());
            helper.assertTrue(ground.level.getBlockState(ground.at(7, 0).above(1)).getValue(SurfaceChalkBlock.REACH) == SurfaceChalkBlock.Reach.NORTH
                    && ground.level.getBlockState(ground.at(7, 0).above(2)).getValue(SurfaceChalkBlock.REACH) == SurfaceChalkBlock.Reach.NONE, "the lowest one is drawn down to the floor");
            helper.assertTrue(ground.run().fork().isEmpty(), "and one way: " + ground.run().fork());
            String top = PathWords.arrives(ground.level, ground.at(7, 0).above(5)).map(Component::toString).orElse("");
            helper.assertTrue(top.contains("path.mathmod.arrives"), "it says what arrives on a wall: " + top);
        });
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(pig.getY() >= ground.middle.getY() + 5.9D && pig.getX() > ground.middle.getX() + 10.0D, "on the roof: " + pig.position().subtract(ground.middle.getX(), ground.middle.getY(), ground.middle.getZ()));
            // The two symbols the other way round, and the belt runs back.
            ground.anchor.setDrawing(push(3.0D, Sign.CREATURES, Sign.CHORD, 8));
            ground.sign(6, 0, Sign.HERE);
            ground.sign(4, 0, Sign.REFINE);
            if (!PathBook.of(ground.level).lit(ground.middle)) {
                helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success(), "it goes back: " + ground.anchor.refusal());
            }
        });
        helper.runAfterDelay(380, () -> {
            helper.assertTrue(pig.getY() < ground.middle.getY() + 0.5D && pig.getX() < ground.middle.getX() + 5.0D, "down again: " + pig.position().subtract(ground.middle.getX(), ground.middle.getY(), ground.middle.getZ()));
            helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "and well: " + pig.getHealth());
            BlockPos.betweenClosed(ground.at(7, -2), ground.at(20, 2).above(8)).forEach(pos -> ground.put(pos.immutable(), Blocks.AIR.defaultBlockState()));
            ground.done();
        });
    }

    /** What does not go along a line says why, and a stretch without anybody costs nothing. */
    @GameTest(template = "empty", batch = "path_refusals", timeoutTicks = 300)
    public static void aPathSaysWhatItLacks(GameTestHelper helper) {
        Ground ground = new Ground(helper, 1, 8, 24, 9);
        ground.anchor.setDrawing(push(3.0D, Sign.SELF, Sign.UP, 4));
        ground.chalk(5, 0, 20, 0);
        ground.sign(6, 0, Sign.HERE);
        ItemEntity offering = ground.offering(64);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(!ground.anchor.execute(ground.level, ground.player).success() && ground.anchor.refusal().orElseThrow().messageKey().equals("path.mathmod.problem.apart"), "the line is apart: " + ground.anchor.refusal());
            ground.chalk(3, 0, 4, 0);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!ground.anchor.execute(ground.level, ground.player).success() && ground.anchor.refusal().orElseThrow().messageKey().equals("path.mathmod.problem.only_pushes"), "nobody is there for a push of whoever touches it: " + ground.anchor.refusal());
            helper.assertTrue(offering.getItem().getCount() == 64, "a refusal costs nothing");
            ChalkDrawing push = push(3.0D, Sign.CREATURES, Sign.AWAY, 8);
            ground.anchor.setDrawing(new ChalkDrawing(push.strokes(), java.util.stream.Stream.concat(push.marks().stream(), java.util.stream.Stream.of(new Mark(new Spot(6.0D, 0.0D), Sign.HERE, 0))).toList()));
            ground.sign(8, 0, Sign.REFINE);
        });
        double[] paid = new double[1];
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success(), "now it works: " + ground.anchor.refusal());
            paid[0] = ground.run().root().orElseThrow().paid();
        });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(paid[0] > 0.0D && ground.run().root().orElseThrow().paid() == paid[0] && !ground.run().root().orElseThrow().awake(), "empty, it uses nothing");
            Mob pig = ground.guest(EntityType.PIG, 12, 0.5D);
            pig.setNoAi(false);
        });
        helper.runAfterDelay(160, () -> {
            helper.assertTrue(ground.run().root().orElseThrow().paid() < paid[0], "with somebody it does: " + ground.run().root().orElseThrow().paid());
            ground.done();
        });
    }

    /** The part of the plan: a road of speed out of an altar. It goes over chalk and then through bars in the floor. */
    @GameTest(template = "empty", batch = "path_altar", timeoutTicks = 500)
    public static void anAltarMakesARoadOfSpeed(GameTestHelper helper) {
        Ground ground = new Ground(helper, 6, 8, 34, 14);
        StructureGameTests.build(ground.level, ground.middle, StructureGameTests.sample("rituals/correspondence_altar", "en_us", 0));
        ground.anchor.setDrawing(RitualGameTests.square(Sign.SELF, Sign.SWIFTNESS));
        ground.put(ground.at(8, 0).below(), ModBlocks.CHALK_NODE.get().defaultBlockState());
        ground.chalk(2, 0, 12, 0);
        for (int x = 12; x <= 24; x++) {
            ground.put(ground.at(x, 0).below(), (x == 17 ? ModBlocks.CHALK_NODE : ModBlocks.CHALK_BAR).get().defaultBlockState());
        }
        ground.sign(3, 0, Sign.HERE);
        ground.sign(5, 0, Sign.REFINE);
        BlockPos roll = ground.at(0, 9);
        ground.put(roll, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity names = (RuneAnchorBlockEntity) ground.level.getBlockEntity(roll);
        names.setDrawing(ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(3.0D, 0.0D), false).drawing().mark(new Mark(Spot.CENTER, Sign.ROLL, 0)).drawing());
        ground.chalk(0, 1, 0, 8);
        ServerPlayer signer = ground.person(20);
        ServerPlayer stranger = ground.person(21);
        Mob pig = ground.guest(EntityType.PIG, 22, 0.0D);
        ItemEntity offering = ground.offering(64);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(ground.told().contains("path.mathmod.says_line") && ground.told().contains("path.mathmod.names") && ground.told().contains("path.mathmod.ready_altar"), "it says what is missing: " + ground.told());
            helper.assertTrue(PathBook.of(ground.level).has(ground.middle) && !ground.run().lit(), "the line waits for the altar");
            names.execute(ground.level, signer);
            RitualGameTests.hold(ground.level, ground.middle, Items.QUARTZ);
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success() && ground.anchor.ritual().lit(), "the altar lights as ever: " + ground.anchor.refusal());
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(ground.run().lit() && ground.run().stretches().size() == 3, "its line burns with it: " + ground.run().stretches().size());
            helper.assertTrue(signer.hasEffect(MobEffects.MOVEMENT_SPEED), "who signed is fast, far from the altar");
            helper.assertTrue(!stranger.hasEffect(MobEffects.MOVEMENT_SPEED) && !pig.hasEffect(MobEffects.MOVEMENT_SPEED), "nobody else is");
            String arrives = PathWords.arrives(ground.level, ground.at(21, 0).below()).map(Component::toString).orElse("");
            helper.assertTrue(arrives.contains("arrives_node") && arrives.contains("2, 4, 4"), "four bars past a node half of it is left: " + arrives);
            helper.assertTrue(ground.run().stretches().stream().filter(stretch -> stretch.paid() > 0.0D).count() == 1, "only the stretch with somebody pays");
            helper.assertTrue(offering.getItem().getCount() < 64, "it is paid like the altar: " + offering.getItem().getCount());
            PathRun saved = PathRun.load(ground.run().save());
            helper.assertTrue(saved != null && saved.kind() == PathKind.STATE && saved.lit() && !saved.asksNames(), "it is saved, with the names");
            // A bar less, and the road ends there.
            ground.put(ground.at(19, 0).below(), Blocks.STONE.defaultBlockState());
            signer.removeAllEffects();
            signer.moveTo(ground.middle.getX() + 23.5D, ground.middle.getY(), ground.middle.getZ() + 0.5D);
        });
        helper.runAfterDelay(140, () -> {
            helper.assertTrue(!signer.hasEffect(MobEffects.MOVEMENT_SPEED) && PathWords.arrives(ground.level, ground.at(21, 0).below()).isEmpty(), "past the gap there is nothing");
            signer.moveTo(ground.middle.getX() + 17.5D, ground.middle.getY(), ground.middle.getZ() + 0.5D);
            ground.anchor.execute(ground.level, ground.player);
        });
        helper.runAfterDelay(150, signer::removeAllEffects);
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(!ground.anchor.ritual().lit() && !ground.run().lit() && !signer.hasEffect(MobEffects.MOVEMENT_SPEED), "it goes out with its altar");
            ground.done();
        });
    }

    /** A belt goes down into the floor at the end of its chalk, around a corner there, and up again. */
    @GameTest(template = "empty", batch = "path_bars", timeoutTicks = 500)
    public static void aBeltGoesThroughBarsInTheFloor(GameTestHelper helper) {
        Ground ground = new Ground(helper, 7, 8, 24, 16);
        ground.anchor.setDrawing(push(3.0D, Sign.CREATURES, Sign.CHORD, 8));
        ground.chalk(3, 0, 8, 0);
        for (int x = 8; x <= 14; x++) {
            ground.put(ground.at(x, 0).below(), (x == 12 ? ModBlocks.CHALK_NODE : ModBlocks.CHALK_BAR).get().defaultBlockState());
        }
        for (int z = 1; z <= 5; z++) {
            ground.put(ground.at(14, z).below(), ModBlocks.CHALK_BAR.get().defaultBlockState());
        }
        ground.chalk(14, 5, 14, 9);
        ground.sign(4, 0, Sign.HERE);
        ground.sign(6, 0, Sign.REFINE);
        Mob pig = ground.guest(EntityType.PIG, 5, 0.6D);
        ground.offering(64);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success(), "a corner of bars is one way: " + ground.anchor.refusal());
            List<Integer> blocks = ground.run().stretches().stream().map(stretch -> stretch.line().steps().size() - 1).toList();
            helper.assertTrue(blocks.equals(List.of(6 + 5, 2 + 5 + 5)), "chalk, bars and chalk: " + blocks);
        });
        helper.runAfterDelay(240, () -> {
            helper.assertTrue(pig.getZ() > ground.middle.getZ() + 8.0D && Math.abs(pig.getX() - ground.middle.getX() - 14.5D) < 3.0D, "it went along: " + pig.position().subtract(ground.middle.getX(), ground.middle.getY(), ground.middle.getZ()));
            ground.put(ground.at(12, 0).below(), Blocks.STONE.defaultBlockState());
        });
        helper.runAfterDelay(290, () -> {
            helper.assertTrue(ground.run().stretches().size() == 1 && ground.run().root().orElseThrow().line().steps().size() == 1 + 6 + 4, "without the node it ends there: " + ground.run().stretches().size());
            ground.done();
        });
    }

    /** The part of the plan: foes go one way, and animals the other. */
    @GameTest(template = "empty", batch = "path_switch", timeoutTicks = 500)
    public static void aSwitchPartsFoesFromAnimals(GameTestHelper helper) {
        Ground ground = new Ground(helper, 8, 8, 20, 18);
        ground.anchor.setDrawing(push(3.0D, Sign.CREATURES, Sign.CHORD, 8));
        ground.put(ground.at(6, 0).below(), ModBlocks.CHALK_NODE.get().defaultBlockState());
        ground.chalk(3, 0, 6, 0);
        ground.chalk(6, 1, 6, 10);
        ground.chalk(6, -1, 6, -10);
        ground.sign(4, 0, Sign.HERE);
        ground.sign(5, 0, Sign.REFINE);
        ground.sign(6, -2, Sign.FOES);
        List<Mob> foes = List.of(ground.guest(EntityType.HUSK, 4, 0.5D), ground.guest(EntityType.HUSK, 5, -1.0D));
        List<Mob> animals = List.of(ground.guest(EntityType.PIG, 4, -0.5D), ground.guest(EntityType.COW, 5, 1.0D));
        // One that somebody left on the way of the others.
        Mob lost = ground.guest(EntityType.PIG, 6, -6.0D);
        ground.offering(64);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(ground.anchor.circle().found() && ground.anchor.execute(ground.level, ground.player).success(), "it goes: " + ground.anchor.refusal() + ground.anchor.circle());
            helper.assertTrue(ground.told().contains("path.mathmod.gate"), "the Anchor says who goes where: " + ground.told());
            PathRun saved = PathRun.load(ground.run().save());
            helper.assertTrue(saved != null && saved.signs().equals(ground.run().signs()) && saved.signs().gates().size() == 1, "it is saved");
        });
        helper.runAfterDelay(260, () -> {
            for (Mob foe : foes) {
                helper.assertTrue(foe.getZ() < ground.middle.getZ() - 8.0D, "a foe goes north: " + foe.position().subtract(ground.middle.getX(), ground.middle.getY(), ground.middle.getZ()));
            }
            for (Mob animal : animals) {
                helper.assertTrue(animal.getZ() > ground.middle.getZ() + 8.0D, "an animal goes south, though its way has no symbol: " + animal.position().subtract(ground.middle.getX(), ground.middle.getY(), ground.middle.getZ()));
            }
            helper.assertTrue(Math.abs(lost.getZ() - ground.middle.getZ() + 5.5D) < 2.5D, "and one that is not meant there is not taken along, only shoved by those who pass: " + lost.position().subtract(ground.middle.getX(), ground.middle.getY(), ground.middle.getZ()));
            ground.done();
        });
    }

    /** A circle without a network counts whoever is beside its line, and bars of a mineral chalk take that line farther. */
    @GameTest(template = "empty", batch = "path_count", timeoutTicks = 300)
    public static void aCountFollowsItsLineThroughMineralBars(GameTestHelper helper) {
        Ground ground = new Ground(helper, 9, 8, 34, 8);
        ground.anchor.setDrawing(SenseGameTests.counts(Sign.SIGNAL).circle(Spot.CENTER, new Spot(3.0D, 0.0D), false).drawing());
        ground.chalk(3, 0, 8, 0);
        ground.sign(4, 0, Sign.HERE);
        ground.sign(6, 0, Sign.REFINE);
        ItemStack bar = MineralBarRecipe.made(ChalkPowder.of(new ItemStack(Items.AMETHYST_BLOCK)).orElseThrow(), 1);
        for (int x = 8; x <= 30; x++) {
            BlockPos pos = ground.at(x, 0).below();
            ground.put(pos, ModBlocks.MINERAL_BAR.get().defaultBlockState());
            ground.level.getBlockEntity(pos).applyComponentsFromItemStack(bar);
        }
        for (double[] place : new double[][]{{7, 1}, {25, 1}, {28, -1}, {26, 6}}) {
            ground.guest(EntityType.PIG, place[0], place[1]).setNoAi(true);
        }
        ground.offering(64);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(ground.anchor.pathKind(ground.level).isPresent() && ground.told().contains("path.mathmod.here_line"), "the Anchor says that it counts along its line: " + ground.told());
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success() && ground.anchor.signalPower() == 3, "three are beside the line, and one is not: " + ground.anchor.signalPower() + ", " + ground.run().stretches().stream().map(stretch -> stretch.line() == null ? -1 : stretch.line().length()).toList() + ", " + ground.run().beside(ground.level, Mob.class, mob -> true).size() + " " + ground.anchor.refusal());
            List<ItemStack> drops = Block.getDrops(ground.level.getBlockState(ground.at(20, 0).below()), ground.level, ground.at(20, 0).below(), ground.level.getBlockEntity(ground.at(20, 0).below()));
            helper.assertTrue(drops.size() == 1 && ItemStack.isSameItemSameComponents(drops.getFirst(), bar), "a bar keeps what is in it: " + drops);
            for (int x = 8; x <= 30; x++) {
                ground.put(ground.at(x, 0).below(), ModBlocks.CHALK_BAR.get().defaultBlockState());
            }
        });
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(ground.anchor.execute(ground.level, ground.player).success() && ground.anchor.signalPower() == 1, "plain bars end before: " + ground.anchor.signalPower() + ground.anchor.refusal());
            ground.done();
        });
    }

    /** The chalk that goes over bars wears as by a line of as many blocks. */
    @GameTest(template = "empty")
    public static void aMineralChalkGoesOverBars(GameTestHelper helper) {
        ItemStack chalk = MineralChalkRecipe.made(ChalkPowder.of(new ItemStack(Items.AMETHYST_BLOCK)).orElseThrow(), ItemStack.EMPTY, 1);
        List<ItemStack> grid = new ArrayList<>(java.util.Collections.nCopies(9, new ItemStack(ModItems.CHALK_BAR.get())));
        grid.set(4, chalk);
        for (int round = 0; round < 4; round++) {
            CraftingInput input = CraftingInput.of(3, 3, grid);
            var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).orElseThrow().value();
            ItemStack made = recipe.assemble(input, helper.getLevel().registryAccess());
            helper.assertTrue(made.is(ModItems.MINERAL_BAR.get()) && made.getCount() == 8 && ChalkPowder.in(made).equals(ChalkPowder.in(chalk)), "eight bars: " + made);
            ItemStack left = recipe.getRemainingItems(input).get(4);
            helper.assertTrue(round == 3 ? left.isEmpty() : ChalkPurse.left(left) == 32 - 8 * (round + 1), "and what is left of the chalk: " + left);
            grid.set(4, left);
        }
        helper.succeed();
    }
}
