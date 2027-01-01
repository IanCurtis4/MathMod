package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.acquisition.HelperRule;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatProfile;
import com.mathmod.guide.Lessons;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
import com.mathmod.structure.Blueprint;
import com.mathmod.tables.Ranges;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The Builder's hand on every golden guide that it takes. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BuilderHandGameTests {
    private static final int SOUTH = 160 * 380;
    private static final int HEIGHT = 120;
    private static final int TICKS = 20;

    private BuilderHandGameTests() {
    }

    /** An Anchor on a floor, and somebody beside it who never leaves the floor. */
    private static final class Site {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos middle;
        final ServerPlayer player;

        Site(GameTestHelper helper, int number) {
            this.helper = helper;
            level = helper.getLevel();
            middle = new BlockPos((helper.absolutePos(BlockPos.ZERO).getX() & ~15) + 8, HEIGHT, SOUTH + number * 160 + 8);
            force(true);
            BlockPos.betweenClosed(middle.offset(-16, -1, -16), middle.offset(16, -1, 16)).forEach(pos -> put(pos, Blocks.STONE));
            put(middle, ModBlocks.RUNE_ANCHOR.get());
            player = helper.makeMockServerPlayerInLevel();
            NetworkRegistry.configureMockConnection(player.connection.getConnection());
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(middle.getX() + 0.5D, middle.getY(), middle.getZ() - 8.5D);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BUILDERS_HAND.get()));
        }

        private void force(boolean loaded) {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    level.setChunkForced((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z, loaded);
                    if (loaded) {
                        level.getChunk((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z);
                    }
                }
            }
        }

        void put(BlockPos pos, Block block) {
            level.setBlockAndUpdate(pos, block.defaultBlockState());
        }

        RuneAnchorBlockEntity anchor() {
            return (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        }

        /** One use in the air while looking at a place. */
        void use(BlockPos at) {
            player.lookAt(EntityAnchorArgument.Anchor.EYES, at.getCenter());
            HeldButton.release(player);
            player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
        }

        /** One use on the floor. */
        void floor(Spot spot) {
            Vec3 point = new Vec3(middle.getX() + 0.5D + spot.x(), middle.getY(), middle.getZ() + 0.5D + spot.z());
            player.lookAt(EntityAnchorArgument.Anchor.EYES, point);
            HeldButton.release(player);
            BlockPos below = BlockPos.containing(point.x, point.y - 0.5D, point.z);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, Direction.UP, below, false));
        }

        void beats(int count) {
            for (int i = 0; i < count; i++) {
                BuilderJobs.beat();
            }
        }

        /** Until the stretch is over. */
        void finishStretch() {
            for (int i = 0; i < 40 * TICKS && BuilderJobs.works(player); i++) {
                BuilderJobs.beat();
            }
            helper.assertTrue(!BuilderJobs.works(player), "a stretch ends");
        }

        void fill(BlockPos at) {
            use(at);
            finishStretch();
        }

        void give(int slot, Item item, int count) {
            player.getInventory().setItem(slot, new ItemStack(item, count));
        }

        int kept(Item item) {
            return player.getInventory().countItem(item);
        }

        long count(Stream<BlockPos> places, Block block) {
            return places.filter(pos -> level.getBlockState(pos).is(block)).count();
        }

        void finish() {
            player.discard();
            level.getServer().getPlayerList().remove(player);
            BuilderJobs.beat();
            anchor().undoSolid();
            anchor().setProfile(null);
            BlockPos.betweenClosed(middle.offset(-16, -1, -16), middle.offset(16, 24, 16)).forEach(pos -> {
                if (!level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            });
            level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(40.0D)).forEach(ItemEntity::discard);
            force(false);
            helper.succeed();
        }
    }

    private static ModConfigSpec.EnumValue<HelperRule> option() {
        return MathModServerConfig.SPEC.getValues().get("helpers.helpersWork");
    }

    /** A row of nine bars: who may, how fast, what lacks, what is in the way, and who says no. */
    @GameTest(template = "empty", batch = "builder1")
    public static void aRowOfARulerFillsItself(GameTestHelper helper) {
        Site site = new Site(helper, 0);
        Item bar = ModItems.CHALK_BAR.get();
        BlockPos from = site.middle.offset(-5, 6, 0);
        BlockPos to = site.middle.offset(5, 6, 0);
        List<BlockPos> row = IntStream.rangeClosed(-4, 4).mapToObj(x -> site.middle.offset(x, 6, 0)).toList();
        try {
            option().set(HelperRule.FREE);
            site.give(5, bar, 12);
            site.fill(row.get(4));
            helper.assertTrue(site.kept(bar) == 12 && site.count(row.stream(), Blocks.AIR) == 9, "without a guide it does nothing");
            site.put(from, ModBlocks.CHALK_NODE.get());
            site.put(to, ModBlocks.CHALK_NODE.get());
            ItemStack ruler = new ItemStack(ModItems.RULER.get());
            ruler.set(ModDataComponents.ROW_GUIDE.get(), new RowGuide(from, Optional.of(to)));
            site.player.getInventory().setItem(20, ruler);

            for (HelperRule rule : List.of(HelperRule.NEVER, HelperRule.EARNED)) {
                option().set(rule);
                site.use(row.get(4));
                helper.assertTrue(!BuilderJobs.works(site.player), "not for everybody: " + rule);
            }
            com.mathmod.knowledge.Helpers.finishedWork(site.player);
            site.use(row.get(4));
            helper.assertTrue(BuilderJobs.works(site.player), "whoever earned it may");
            option().set(HelperRule.NEVER);
            site.beats(1);
            helper.assertTrue(!BuilderJobs.works(site.player) && site.kept(bar) == 12, "the server may change its mind");
            option().set(HelperRule.FREE);

            site.use(from.above(4));
            helper.assertTrue(!BuilderJobs.works(site.player), "somebody who looks elsewhere fills nothing");

            // Never faster than the table says, and a hand that holds something else stops it.
            site.use(row.get(4));
            site.beats(5);
            long after = site.count(row.stream(), ModBlocks.CHALK_BAR.get());
            helper.assertTrue(after == 5 * Ranges.BUILDER_PACE.count() / TICKS && site.kept(bar) == 12 - after, "a quarter of a second: " + after);
            site.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            site.beats(3);
            helper.assertTrue(!BuilderJobs.works(site.player) && site.count(row.stream(), ModBlocks.CHALK_BAR.get()) == after, "it stops");
            site.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BUILDERS_HAND.get()));

            // A stone, water and a pig in the way, and too few bars.
            row.forEach(pos -> site.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            site.put(row.get(1), Blocks.DIRT);
            BlockPos.betweenClosed(row.get(7).offset(-1, -1, -1), row.get(7).offset(1, 0, 1)).forEach(pos -> {
                if (!pos.equals(row.get(7)) && !row.contains(pos)) {
                    site.put(pos, Blocks.GLASS);
                }
            });
            site.level.setBlock(row.get(7), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            Pig pig = EntityType.PIG.create(site.level);
            pig.setNoAi(true);
            pig.setNoGravity(true);
            pig.moveTo(row.get(4).getBottomCenter());
            site.level.addFreshEntity(pig);
            site.give(5, bar, 3);
            site.fill(row.get(3));
            helper.assertTrue(site.count(row.stream(), ModBlocks.CHALK_BAR.get()) == 3 && site.kept(bar) == 0 && site.level.getBlockState(row.get(1)).is(Blocks.DIRT)
                    && site.level.getBlockState(row.get(7)).is(Blocks.WATER) && site.level.getBlockState(row.get(4)).isAir(), "it puts what there is, and takes nothing away");
            pig.discard();
            site.level.setBlockAndUpdate(row.get(7), Blocks.AIR.defaultBlockState());
            site.give(5, bar, 20);

            // Whoever guards the place says no, and the bar stays in the bag.
            Consumer<BlockEvent.EntityPlaceEvent> guard = event -> {
                if (event.getEntity() == site.player) {
                    event.setCanceled(true);
                }
            };
            NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, guard);
            try {
                site.fill(row.get(3));
            } finally {
                NeoForge.EVENT_BUS.unregister(guard);
            }
            helper.assertTrue(site.kept(bar) == 20 && site.count(row.stream(), ModBlocks.CHALK_BAR.get()) == 3, "a guarded place takes no bar");

            site.use(row.get(3));
            site.beats(2);
            ruler.remove(ModDataComponents.ROW_GUIDE.get());
            site.beats(1);
            long now = site.count(row.stream(), ModBlocks.CHALK_BAR.get());
            helper.assertTrue(!BuilderJobs.works(site.player) && now < 8 && site.kept(bar) == 23 - now, "without its guide it stops");
            ruler.set(ModDataComponents.ROW_GUIDE.get(), new RowGuide(from, Optional.of(to)));
            site.fill(row.get(3));
            helper.assertTrue(site.count(row.stream(), ModBlocks.CHALK_BAR.get()) == 8 && site.kept(bar) == 15, "all but the one in the way");
            site.level.setBlockAndUpdate(row.get(1), Blocks.AIR.defaultBlockState());
            site.fill(row.get(1));
            helper.assertTrue(BarRow.between(site.level, from, to).missing().isEmpty() && site.kept(bar) == 14, "and then the row is whole");
            site.use(row.get(4));
            helper.assertTrue(!BuilderJobs.works(site.player), "nothing is left to fill");
        } finally {
            option().set(HelperRule.USUAL);
            site.finish();
        }
    }

    /** One edge of a plan for each use, with its nodes. The plumb finds the piece. */
    @GameTest(template = "empty", batch = "builder2")
    public static void aPlanFillsEdgeByEdge(GameTestHelper helper) {
        Site site = new Site(helper, 1);
        List<Node> nodes = IntStream.range(0, 8).mapToObj(i -> new Node((i & 1) * 6 - 3, 2 + (i >> 1 & 1) * 6, (i >> 2) * 6 - 3)).toList();
        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            for (int bit = 1; bit < 8; bit *= 2) {
                if ((i & bit) == 0) {
                    edges.add(new Edge(nodes.get(i), nodes.get(i | bit)));
                }
            }
        }
        Blueprint cube = new Blueprint(nodes, edges, Optional.empty(), Optional.empty());
        try {
            option().set(HelperRule.FREE);
            ItemStack sheet = new ItemStack(ModItems.RITUAL_SHEET.get());
            sheet.set(ModDataComponents.BLUEPRINT.get(), CustomData.of(BlueprintSheets.save(cube)));
            BlueprintSheets.show(site.player, sheet, site.anchor());
            site.player.getInventory().setItem(20, sheet);
            site.give(5, ModItems.CHALK_BAR.get(), 64);
            site.give(6, ModBlocks.CHALK_NODE.get().asItem(), 5);
            site.give(7, Items.DIAMOND_BLOCK, 9);
            Stream<BlockPos> first = edges.getFirst().row().stream().map(bar -> SolidPieces.place(site.middle, bar));
            site.fill(SolidPieces.place(site.middle, edges.getFirst().row().get(2)));
            helper.assertTrue(site.count(first, ModBlocks.CHALK_BAR.get()) == 5 && site.kept(ModItems.CHALK_BAR.get()) == 59 && site.kept(ModBlocks.CHALK_NODE.get().asItem()) == 3, "one row and its two nodes, and no other");
            // A row that is there hides the one behind it, as for any eye.
            for (Direction side : Direction.Plane.HORIZONTAL) {
                Vec3 stand = site.middle.relative(side, 10).getBottomCenter();
                site.player.moveTo(stand.x, stand.y, stand.z);
                for (Edge edge : edges) {
                    if (site.count(edge.row().stream().map(bar -> SolidPieces.place(site.middle, bar)), ModBlocks.CHALK_BAR.get()) < 5) {
                        site.fill(SolidPieces.place(site.middle, edge.row().get(2)));
                    }
                }
            }
            helper.assertTrue(site.kept(ModItems.CHALK_BAR.get()) == 4 && site.kept(ModBlocks.CHALK_NODE.get().asItem()) == 0 && site.kept(Items.DIAMOND_BLOCK) == 9, "it takes no gem that nobody chose: " + site.kept(ModItems.CHALK_BAR.get()));
            site.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.EMERALD_BLOCK, 3));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                Vec3 stand = site.middle.relative(side, 10).getBottomCenter();
                site.player.moveTo(stand.x, stand.y, stand.z);
                nodes.stream().map(node -> SolidPieces.place(site.middle, node)).filter(site.level::isEmptyBlock).forEach(site::fill);
            }
            helper.assertTrue(site.count(nodes.stream().map(node -> SolidPieces.place(site.middle, node)), Blocks.EMERALD_BLOCK) == 3 && site.kept(Items.EMERALD_BLOCK) == 0, "and the one in the other hand");
            helper.assertTrue(BlueprintPlace.of(site.level, site.middle, cube).whole() && site.anchor().solid().isEmpty(), "the plan is whole, and the plumb is left to somebody");
            site.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PLUMB.get()));
            HeldButton.release(site.player);
            site.player.gameMode.useItemOn(site.player, site.level, site.player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(site.middle.getCenter(), Direction.UP, site.middle, false));
            helper.assertTrue(site.anchor().solid().isPresent(), "a piece");
        } finally {
            option().set(HelperRule.USUAL);
            site.finish();
        }
    }

    /** Nobody climbs: every block of the arc is put from the floor, and white chalk makes it one. */
    @GameTest(template = "empty", batch = "builder3")
    public static void anArcStandsWithoutAScaffold(GameTestHelper helper) {
        Site site = new Site(helper, 2);
        GreatProfile arc = new GreatProfile(true, 8);
        try {
            option().set(HelperRule.FREE);
            site.anchor().setGreat(new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12)));
            site.anchor().setProfile(arc);
            List<BlockPos> places = arc.cells().stream().map(cell -> GreatArcs.place(site.middle, arc, cell)).toList();
            BlockPos top = places.stream().max(java.util.Comparator.comparingInt(BlockPos::getY)).orElseThrow();
            site.give(5, Items.BRICKS, 64);
            site.give(6, Items.DIAMOND_BLOCK, 64);
            site.use(top);
            helper.assertTrue(!BuilderJobs.works(site.player), "nobody chose a block");
            site.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SAND, 64));
            site.use(top);
            helper.assertTrue(!BuilderJobs.works(site.player), "sand falls");
            site.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.BRICKS, 2));
            site.fill(top);
            helper.assertTrue(site.count(places.stream(), Blocks.BRICKS) == Ranges.BUILDER_ARC.count() && site.level.getBlockState(top).is(Blocks.BRICKS), "one part of it, around the look");
            double high = site.player.getY();
            int uses = 1;
            for (BlockPos pos : places) {
                if (!site.level.getBlockState(pos).is(Blocks.BRICKS)) {
                    site.fill(pos);
                    uses++;
                }
            }
            helper.assertTrue(site.count(places.stream(), Blocks.BRICKS) == places.size() && site.kept(Items.BRICKS) == 66 - places.size() && site.kept(Items.DIAMOND_BLOCK) == 64, "all of it: " + site.count(places.stream(), Blocks.BRICKS));
            helper.assertTrue(uses <= Math.ceilDiv(places.size(), Ranges.BUILDER_ARC.count()) + 2 && site.player.getY() == high && site.player.getOffhandItem().getCount() == 2, "in " + uses + " uses, from the floor");
            helper.assertTrue(site.anchor().profile().filter(any -> !any.stands()).isPresent(), "chalk is left to somebody");
            site.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 64));
            BlockPos low = places.stream().min(java.util.Comparator.comparingInt(BlockPos::getY)).orElseThrow();
            HeldButton.release(site.player);
            site.player.moveTo(low.getX() + 0.5D, site.middle.getY(), low.getZ() - 1.5D);
            site.player.gameMode.useItemOn(site.player, site.level, site.player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(low.getCenter(), Direction.NORTH, low, false));
            helper.assertTrue(site.anchor().profile().filter(GreatProfile::stands).isPresent(), "and then it stands");
            site.anchor().undoArc();
        } finally {
            option().set(HelperRule.USUAL);
            site.finish();
        }
    }

    /** What chalk does to a guide on the floor, at the same price. A symbol and a light line are left alone. */
    @GameTest(template = "empty", batch = "builder4")
    public static void theFloorIsTracedAsWithChalk(GameTestHelper helper) {
        Site site = new Site(helper, 3);
        ChalkDrawing target = Lessons.of("chamber").steps().getLast().after();
        Item chalk = ModItems.CHALK.get();
        try {
            option().set(HelperRule.FREE);
            site.player.moveTo(site.middle.getX() + 0.5D, site.middle.getY(), site.middle.getZ() - 1.5D);
            site.anchor().setPlan(ChalkPlan.toward(ChalkDrawing.EMPTY, target));
            ChalkPlan plan = site.anchor().plan();
            helper.assertTrue(!plan.strokes().isEmpty() && !plan.marks().isEmpty(), "a guide with lines and symbols");
            Stroke stroke = plan.strokes().getFirst();
            Spot on = free(plan, stroke);
            site.floor(on);
            helper.assertTrue(!site.anchor().drawing().hasChalk(), "no chalk, no line");
            site.give(5, chalk, 64);
            int before = ChalkPurse.count(site.player, ModItems.CHALK.get());
            site.floor(on);
            helper.assertTrue(site.anchor().drawing().strokes().size() == 1 && before - ChalkPurse.count(site.player, ModItems.CHALK.get()) == stroke.chalk(), "one line, and its price");
            for (Stroke next : List.copyOf(site.anchor().plan().strokes())) {
                site.floor(free(plan, next));
            }
            helper.assertTrue(site.anchor().plan().strokes().isEmpty() && site.anchor().drawing().marks().isEmpty(), "every line: " + site.anchor().plan().strokes());
            int left = ChalkPurse.count(site.player, ModItems.CHALK.get());
            site.floor(plan.marks().getFirst().spot());
            helper.assertTrue(site.anchor().drawing().marks().isEmpty() && ChalkPurse.count(site.player, ModItems.CHALK.get()) == left, "symbols are written by somebody");

            site.anchor().setPlan(ChalkPlan.NONE);
            site.anchor().setDrawing(ChalkDrawing.EMPTY.line(new Spot(-4.0D, 2.0D), new Spot(4.0D, 2.0D), true).drawing());
            site.floor(new Spot(1.3D, 2.0D));
            helper.assertTrue(!site.anchor().drawing().hasChalk() && !BuilderJobs.works(site.player), "a light line has no end");

            site.anchor().setDrawing(ChalkDrawing.EMPTY);
            GreatFigure figure = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12));
            site.anchor().setGreat(figure);
            Spot one = figure.corner(0);
            Spot side = one.toward(figure.corner(1), 0.5D);
            site.player.moveTo(site.middle.getX() + 0.5D + side.x(), site.middle.getY(), site.middle.getZ() + 1.5D + side.z());
            site.floor(side);
            helper.assertTrue(site.anchor().great().orElseThrow().traced().size() == 1 && left - ChalkPurse.count(site.player, ModItems.CHALK.get()) == figure.side(0).chalk(), "one side of a great figure, and its price");
        } finally {
            option().set(HelperRule.USUAL);
            site.anchor().setGreat(null);
            site.anchor().setDrawing(ChalkDrawing.EMPTY);
            site.finish();
        }
    }

    /** A place on a stroke with no symbol near it. */
    private static Spot free(ChalkPlan plan, Stroke stroke) {
        return IntStream.range(0, 200).mapToObj(i -> switch (stroke) {
            case Stroke.Circle circle -> circle.center().at(circle.radius(), i * Math.PI / 100.0D);
            case Stroke.Line line -> line.from().toward(line.to(), i / 200.0D);
            case Stroke.Bend bend -> throw new IllegalStateException();
        }).filter(spot -> plan.markAt(spot, 0.6D).isEmpty() && plan.strokes().stream().filter(other -> other.distanceTo(spot) < 0.4D).count() == 1).findFirst().orElseThrow();
    }
}
