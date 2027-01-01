package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.acquisition.HelperRule;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Shape;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatProfile;
import com.mathmod.guide.Lessons;
import com.mathmod.item.BlueprintSheets;
import com.mathmod.item.HeldButton;
import com.mathmod.knowledge.Experiments;
import com.mathmod.knowledge.Helpers;
import com.mathmod.path.PathLine;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
import com.mathmod.structure.Blueprint;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/** An empty Anchor with three rows of bars, which puts up what a plan shows in the room between them. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlotterGameTests {
    private static final int SOUTH = 160 * 330;
    private static final int HEIGHT = 120;
    /** Eight nodes and sixty bars. */
    private static final Blueprint CUBE = cube();
    private static final GreatProfile ARC = new GreatProfile(true, 4);

    private PlotterGameTests() {
    }

    private static Blueprint cube() {
        List<Node> nodes = IntStream.range(0, 8).mapToObj(i -> new Node((i & 1) * 6 - 3, 2 + (i >> 1 & 1) * 6, (i >> 2) * 6 - 3)).toList();
        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            for (int bit = 1; bit < 8; bit *= 2) {
                if ((i & bit) == 0) {
                    edges.add(new Edge(nodes.get(i), nodes.get(i | bit)));
                }
            }
        }
        return new Blueprint(nodes, edges, Optional.empty(), Optional.empty());
    }

    /** A Plotter with a chest to its west, a cistern behind it and the Anchor of a work between its rows. */
    private static final class Site {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos plotter;
        final BlockPos work;
        final ServerPlayer player;
        final ChestBlockEntity chest;
        final RemainderCisternBlockEntity cistern;

        Site(GameTestHelper helper, int number, int row) {
            this.helper = helper;
            level = helper.getLevel();
            plotter = new BlockPos((helper.absolutePos(BlockPos.ZERO).getX() & ~15) + 8, HEIGHT, SOUTH + number * 160 + 8);
            work = plotter.offset(7, 0, 7);
            force(true);
            BlockPos.betweenClosed(plotter.offset(-8, -1, -8), plotter.offset(24, -1, 24)).forEach(pos -> put(pos, Blocks.STONE));
            put(plotter, ModBlocks.RUNE_ANCHOR.get());
            put(work, ModBlocks.RUNE_ANCHOR.get());
            put(plotter.west(), Blocks.CHEST);
            put(plotter.offset(-1, 0, -2), ModBlocks.REMAINDER_CISTERN.get());
            chest = (ChestBlockEntity) level.getBlockEntity(plotter.west());
            cistern = (RemainderCisternBlockEntity) level.getBlockEntity(plotter.offset(-1, 0, -2));
            for (int i = 1; i <= row; i++) {
                put(plotter.offset(i, 0, 0), ModBlocks.CHALK_BAR.get());
                put(plotter.offset(0, 0, i), ModBlocks.CHALK_BAR.get());
                put(plotter.above(i), ModBlocks.CHALK_BAR.get());
            }
            player = RitualGameTests.player(helper, plotter.offset(-3, 0, -3));
        }

        private void force(boolean loaded) {
            for (int x = -3; x <= 4; x++) {
                for (int z = -3; z <= 4; z++) {
                    level.setChunkForced((plotter.getX() >> 4) + x, (plotter.getZ() >> 4) + z, loaded);
                    if (loaded) {
                        level.getChunk((plotter.getX() >> 4) + x, (plotter.getZ() >> 4) + z);
                    }
                }
            }
        }

        void put(BlockPos pos, Block block) {
            level.setBlockAndUpdate(pos, block.defaultBlockState());
        }

        RuneAnchorBlockEntity anchor(BlockPos pos) {
            return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
        }

        RuneAnchorBlockEntity machine() {
            return anchor(plotter);
        }

        void use(ItemStack stack, BlockPos pos) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            HeldButton.release(player);
            UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
            if (!player.getMainHandItem().onItemUseFirst(context).consumesAction()) {
                player.getMainHandItem().useOn(context);
            }
        }

        void usePlan(Blueprint form) {
            ItemStack plan = new ItemStack(ModItems.RITUAL_SHEET.get());
            plan.set(ModDataComponents.BLUEPRINT.get(), CustomData.of(BlueprintSheets.save(form)));
            use(plan, plotter);
            said(machine().execute(level, player), "no_plan");
            use(player.getMainHandItem(), work);
            use(player.getMainHandItem(), plotter);
            helper.assertTrue(BlueprintSheets.isOn(player.getMainHandItem()) && player.getMainHandItem().getCount() == 1, "the sheet stays in the hand");
        }

        void said(ProgramExecutionResult result, String end) {
            helper.assertTrue(result.messageKey().endsWith(end), "wanted " + end + ", got " + result);
        }

        void beats(int count) {
            for (int i = 0; i < count; i++) {
                machine().beat(level);
            }
        }

        /** Closes the Anchor and opens it again, as a world does. */
        void openAgain() {
            RuneAnchorBlockEntity loaded = RitualGameTests.reloaded(level, machine());
            level.setBlockEntity(loaded);
        }

        long standing(Blueprint form, Block block) {
            return (form.isPiece() ? java.util.stream.Stream.concat(form.nodes().stream(), form.bars().stream()).map(node -> SolidPieces.place(work, node))
                    : form.profile().orElseThrow().cells().stream().map(cell -> GreatArcs.place(work, form.profile().orElseThrow(), cell))).filter(pos -> level.getBlockState(pos).is(block)).count();
        }

        int kept(Item item) {
            return chest.countItem(item);
        }

        boolean describes(String key) {
            return RuneAnchorBlock.describe(player, machine()).stream().anyMatch(line -> line.toString().contains(key));
        }

        void finish() {
            player.discard();
            level.getServer().getPlayerList().remove(player);
            chest.clearContent();
            BlockPos.betweenClosed(plotter.offset(-8, -1, -8), plotter.offset(24, 16, 24)).forEach(pos -> {
                if (!level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            });
            level.getEntitiesOfClass(ItemEntity.class, new AABB(plotter).inflate(40.0D)).forEach(ItemEntity::discard);
            force(false);
            helper.succeed();
        }
    }

    private static ModConfigSpec.EnumValue<HelperRule> option() {
        return MathModServerConfig.SPEC.getValues().get("helpers.helpersWork");
    }

    /** It stops where a block or a payment lacks, goes on when it comes, and loses and doubles nothing, whoever stops it or closes the world. */
    @GameTest(template = "empty", batch = "plotter1")
    public static void aCubeGoesUpByItself(GameTestHelper helper) {
        Site site = new Site(helper, 0, 12);
        ServerLevel level = site.level;
        Item bar = ModItems.CHALK_BAR.get();
        Item node = ModBlocks.CHALK_NODE.get().asItem();
        try {
            helper.assertTrue(site.machine().isPlotter() && !site.anchor(site.work).isPlotter(), "three rows make a Plotter");
            option().set(HelperRule.FREE);
            site.usePlan(CUBE);
            option().set(HelperRule.NEVER);
            helper.assertTrue(site.describes("plotter.lacks") && site.describes("plotter.price") && site.describes("helper.mathmod.never.scale") && site.standing(CUBE, ModBlocks.CHALK_BAR.get()) == 0, "the rehearsal is free, and says why it will not work");
            site.said(site.machine().execute(level, site.player), "never.scale");
            option().set(HelperRule.EARNED);
            site.said(site.machine().execute(level, site.player), "lacking");
            option().set(HelperRule.FREE);
            site.said(site.machine().execute(level, null), "needs_player");
            site.said(site.machine().execute(level, site.player), "waits_blocks");

            site.chest.setItem(0, new ItemStack(Items.SAND, 64));
            site.chest.setItem(1, new ItemStack(Items.AMETHYST_BLOCK, 3));
            site.chest.setItem(2, new ItemStack(node, 9));
            site.chest.setItem(3, new ItemStack(bar, 30));
            helper.assertTrue(!site.machine().execute(level, site.player).success() && !site.machine().plotter().draws(), "nothing goes up that nobody pays");
            site.cistern.add(4);
            site.said(site.machine().execute(level, site.player), "starts");
            site.beats(1);
            helper.assertTrue(standing(site) == Ranges.PLOTTER_PACE.count() && site.cistern.amount() == 0, "one beat: " + standing(site));
            level.setBlockAndUpdate(SolidPieces.place(site.work, new Node(3, 3, 3)), Blocks.COBBLESTONE.defaultBlockState());
            whole(site, "after one beat");

            // Stopped, closed and started again, nothing is paid twice.
            site.said(site.machine().execute(level, site.player), "stopped");
            site.beats(2);
            helper.assertTrue(standing(site) == 16, "it stands still");
            site.openAgain();
            site.said(site.machine().execute(level, site.player), "starts");
            site.beats(1);
            site.openAgain();
            helper.assertTrue(site.machine().plotter().draws(), "the world closes in the middle of its work");
            site.beats(5);
            whole(site, "with a stone in the way");
            helper.assertTrue(standing(site) == 4 + 20 + 3 && site.machine().state(level) == com.mathmod.block.AnchorState.WAITS && site.describes("waits_taken")
                    && level.getBlockState(SolidPieces.place(site.work, new Node(3, 3, 3))).is(Blocks.COBBLESTONE), "the rest of the layer, and it breaks nothing: " + standing(site));
            level.setBlockAndUpdate(SolidPieces.place(site.work, new Node(3, 3, 3)), Blocks.AIR.defaultBlockState());
            site.beats(6);
            whole(site, "without bars");
            helper.assertTrue(site.kept(bar) == 0 && standing(site) == 34 && site.describes("waits_blocks"), "all thirty bars are up: " + standing(site));
            site.openAgain();
            site.chest.setItem(5, new ItemStack(bar, 40));
            site.beats(8);
            helper.assertTrue(standing(site) == 64 && site.cistern.amount() == 0 && site.machine().plotter().draws(), "four are left that nobody paid: " + standing(site));
            site.cistern.add(4);
            option().set(HelperRule.NEVER);
            site.beats(6);
            helper.assertTrue(standing(site) == 64 && !site.machine().plotter().draws(), "the server may change its mind");
            option().set(HelperRule.FREE);
            site.said(site.machine().execute(level, site.player), "starts");
            site.beats(1);
            helper.assertTrue(standing(site) == 68 && !site.machine().plotter().draws(), "and it is done: " + standing(site));
            helper.assertTrue(site.kept(bar) == 10 && site.kept(node) + site.kept(Items.AMETHYST_BLOCK) == 4 && site.kept(Items.SAND) == 64 && site.cistern.amount() == 0, "each block came from the chest");
            site.said(site.machine().execute(level, site.player), "nothing");

            // Its rows are no part of any piece.
            helper.assertTrue(SolidPieces.find(level, site.plotter).form() == null || SolidPieces.find(level, site.plotter).form().nodes().size() == 8, "the rows are no piece");
            helper.assertTrue(SolidPieces.find(level, site.work).form().nodes().size() == 8 && SolidPieces.find(level, site.work).form().chalk().size() == 60, "and no part of the cube");
            helper.assertTrue(site.anchor(site.work).solid().isEmpty(), "the plumb is left to a hand");
            site.use(new ItemStack(ModItems.PLUMB.get()), site.work);
            helper.assertTrue(site.anchor(site.work).solid().isPresent() && site.anchor(site.work).solid().get().marks().isEmpty(), "and then it is one piece, without symbols");
            site.said(site.machine().execute(level, site.player), "stands");
            site.anchor(site.work).undoSolid();
        } finally {
            option().set(HelperRule.USUAL);
            site.finish();
        }
    }

    private static long standing(Site site) {
        return site.standing(CUBE, ModBlocks.CHALK_BAR.get()) + site.standing(CUBE, ModBlocks.CHALK_NODE.get()) + site.standing(CUBE, Blocks.AMETHYST_BLOCK);
    }

    private static void whole(Site site, String when) {
        site.helper.assertTrue(site.standing(CUBE, ModBlocks.CHALK_BAR.get()) + site.kept(ModItems.CHALK_BAR.get()) == 30
                && site.standing(CUBE, ModBlocks.CHALK_NODE.get()) + site.kept(ModBlocks.CHALK_NODE.get().asItem()) == 9
                && site.standing(CUBE, Blocks.AMETHYST_BLOCK) + site.kept(Items.AMETHYST_BLOCK) == 3, "none lost and none made, " + when);
    }

    /** The arc of a great figure goes up, and what is chalk stays for a hand. A bar that is too short is named. */
    @GameTest(template = "empty", batch = "plotter2")
    public static void anArcGoesUpBetweenLongEnoughBars(GameTestHelper helper) {
        Site site = new Site(helper, 1, 12);
        ServerLevel level = site.level;
        try {
            option().set(HelperRule.FREE);
            GreatFigure figure = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12));
            Blueprint arc = Blueprint.of(ARC, Optional.of(figure));
            site.chest.setItem(0, new ItemStack(Items.SAND, 64));
            site.chest.setItem(1, new ItemStack(Items.BRICKS, 64));
            site.cistern.add(20);
            level.setBlockAndUpdate(site.plotter.offset(10, 0, 0), Blocks.AIR.defaultBlockState());
            site.usePlan(arc);
            ProgramExecutionResult shorter = site.machine().execute(level, site.player);
            site.said(shorter, "short");
            helper.assertTrue(shorter.messageArguments().contains(9) && shorter.messageArguments().contains(11), "which, and by how much: " + shorter);
            site.put(site.plotter.offset(10, 0, 0), ModBlocks.CHALK_BAR.get());
            helper.assertTrue(site.describes("plotter.by_hand"), "the floor is left to the hand");
            site.said(site.machine().execute(level, site.player), "starts");
            site.beats(6);
            int blocks = ARC.cells().size();
            helper.assertTrue(site.standing(arc, Blocks.BRICKS) == blocks && site.kept(Items.BRICKS) == 64 - blocks && site.kept(Items.SAND) == 64, "the arc, and nothing that falls: " + site.standing(arc, Blocks.BRICKS));
            helper.assertTrue(site.anchor(site.work).profile().filter(any -> !any.stands()).isPresent() && !site.machine().plotter().draws(), "white chalk is left to the hand");

            // Chalk on the Anchor makes it something else.
            level.setBlockAndUpdate(GreatArcs.place(site.work, ARC, ARC.cells().getFirst()), Blocks.AIR.defaultBlockState());
            site.said(site.machine().execute(level, site.player), "starts");
            site.machine().setDrawing(Lessons.of("chamber").steps().getLast().after());
            helper.assertTrue(!site.machine().isPlotter() && !site.machine().plotter().draws(), "a drawing ends it");
            site.machine().setDrawing(com.mathmod.drawing.ChalkDrawing.EMPTY);
            level.setBlockAndUpdate(site.plotter.west(), Blocks.AIR.defaultBlockState());
            site.put(site.plotter.west(), ModBlocks.CHALK_BAR.get());
            helper.assertTrue(!site.machine().isPlotter(), "a fourth row makes it none");
        } finally {
            option().set(HelperRule.USUAL);
            site.finish();
        }
    }

    /** Whoever lets a Plotter put up most of a work, and lets it finish, gets a hand that fills guides. */
    @GameTest(template = "empty", batch = "plotter5")
    public static void aWholeWorkTeachesTheHand(GameTestHelper helper) {
        Site site = new Site(helper, 4, 12);
        ServerLevel level = site.level;
        try {
            option().set(HelperRule.FREE);
            site.usePlan(CUBE);
            site.cistern.add(40);
            site.chest.setItem(0, new ItemStack(ModBlocks.CHALK_NODE.get(), 64));
            for (int slot = 1; slot < 5; slot++) {
                site.chest.setItem(slot, new ItemStack(ModItems.CHALK_BAR.get(), 64));
            }
            CUBE.bars().stream().limit(50).forEach(bar -> site.put(SolidPieces.place(site.work, bar), ModBlocks.CHALK_BAR.get()));
            site.said(site.machine().execute(level, site.player), "starts");
            site.beats(4);
            option().set(HelperRule.EARNED);
            helper.assertTrue(standing(site) == 68 && !site.machine().plotter().draws() && Helpers.handRefusal(site.player).isPresent(), "the end of a work that hands built teaches nothing: " + standing(site));
            option().set(HelperRule.FREE);
            java.util.stream.Stream.concat(CUBE.nodes().stream(), CUBE.bars().stream()).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(site.work, node), Blocks.AIR.defaultBlockState()));
            site.said(site.machine().execute(level, site.player), "starts");
            site.beats(3);
            site.said(site.machine().execute(level, site.player), "stopped");
            site.openAgain();
            option().set(HelperRule.EARNED);
            helper.assertTrue(Helpers.handRefusal(site.player).isPresent(), "nor does half of one");
            option().set(HelperRule.FREE);
            site.said(site.machine().execute(level, site.player), "starts");
            site.beats(4);
            option().set(HelperRule.EARNED);
            helper.assertTrue(standing(site) == 68 && Helpers.handRefusal(site.player).isEmpty(), "a whole one does, also when it was stopped: " + standing(site));
            option().set(HelperRule.NEVER);
            helper.assertTrue(Helpers.handRefusal(site.player).isPresent(), "unless the server says no");
        } finally {
            option().set(HelperRule.USUAL);
            site.finish();
        }
    }

    /** A line of chalk that ends on a row of bars goes along it, and not along the rows of a Plotter. */
    @GameTest(template = "empty", batch = "plotter3")
    public static void noPathGoesAlongTheRowsOfAPlotter(GameTestHelper helper) {
        Site site = new Site(helper, 2, 5);
        try {
            PathFloor floor = new PathFloor(site.level);
            PathLine.At bar = PathFloor.at(site.plotter.offset(3, 0, 0));
            helper.assertTrue(Plotter.isRow(site.level, PathFloor.pos(bar)) && floor.next(bar).isEmpty(), "no path: " + floor.next(bar));
            BlockPos beside = site.plotter.offset(3, 0, 1);
            site.put(beside, ModBlocks.CHALK_BAR.get());
            helper.assertTrue(!Plotter.isRow(site.level, beside) && floor.next(PathFloor.at(beside)).isEmpty(), "nor from a bar beside it");
            site.level.setBlockAndUpdate(beside, Blocks.AIR.defaultBlockState());
            site.put(site.plotter, Blocks.STONE);
            helper.assertTrue(!Plotter.isRow(site.level, PathFloor.pos(bar)) && floor.next(bar).size() == 2, "without the Anchor they are bars as any other");
        } finally {
            site.finish();
        }
    }

    /** Two Chambers under the same arc, one twice as large as the other. */
    @GameTest(template = "empty", batch = "plotter4")
    public static void oneFormInTwoSizesTeachesScale(GameTestHelper helper) {
        Site site = new Site(helper, 3, 5);
        ServerLevel level = site.level;
        try {
            site.cistern.add(40);
            RuneAnchorBlockEntity anchor = site.anchor(site.work);
            site.put(site.work.offset(2, 0, 3), ModBlocks.REMAINDER_CISTERN.get());
            ((RemainderCisternBlockEntity) level.getBlockEntity(site.work.offset(2, 0, 3))).add(40);
            for (int radius : new int[]{3, 3, 6}) {
                helper.assertTrue(!Experiments.has(site.player, Helpers.SCALE), "one size teaches nothing");
                GreatProfile arc = new GreatProfile(radius != 3, radius);
                anchor.setDrawing(Lessons.of("chamber").steps().getLast().after());
                anchor.setProfile(arc);
                arc.cells().forEach(cell -> site.put(GreatArcs.place(site.work, arc, cell), Blocks.STONE));
                site.use(new ItemStack(ModItems.CHALK.get(), 64), GreatArcs.place(site.work, arc, arc.cells().getFirst()));
                helper.assertTrue(anchor.profile().filter(GreatProfile::stands).isPresent(), "it stands: " + anchor.profile());
                ProgramExecutionResult opened = anchor.execute(level, site.player);
                helper.assertTrue(opened.success() && anchor.hasWorked(false), "it works: " + opened);
                anchor.execute(level, site.player);
                arc.cells().forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(site.work, arc, cell), Blocks.AIR.defaultBlockState()));
                anchor.setDrawing(com.mathmod.drawing.ChalkDrawing.EMPTY);
                anchor.setProfile(null);
            }
            helper.assertTrue(Experiments.has(site.player, Helpers.SCALE) && Helpers.refusal(site.player, Helpers.SCALE).isEmpty(), "the same form in two sizes does");
            option().set(HelperRule.NEVER);
            helper.assertTrue(Helpers.refusal(site.player, Helpers.SCALE).isPresent() && Experiments.has(site.player, Helpers.SCALE), "what is learned stays, whatever the server says");
        } finally {
            option().set(HelperRule.USUAL);
            site.finish();
        }
    }
}
