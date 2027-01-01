package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatProfile;
import com.mathmod.guide.Lessons;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
import com.mathmod.structure.Blueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** A sheet that keeps the form of a work, and the same work built by hand where the sheet shows it. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BlueprintGameTests {
    private static final int HEIGHT = 236;
    private static final Node TOP = new Node(0, 13, 0);
    private static final GreatProfile CIRCLE = new GreatProfile(true, 3);

    private BlueprintGameTests() {
    }

    /** One builds a passage and counts. The other gets the plan, puts each block where a box is, and both are one passage. */
    @GameTest(template = "empty", batch = "blueprint1", timeoutTicks = 200)
    public static void thePlanOfAPassageRaisesItsOtherSide(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos here = middle(helper);
        BlockPos there = here.above(20);
        ServerPlayer owner = player(helper, here);
        ServerPlayer friend = player(helper, there);
        List<Node> nodes = List.of(new Node(0, 1, 0), TOP, new Node(0, 7, -6), new Node(6, 7, 0), new Node(0, 7, 6), new Node(-6, 7, 0));
        Set<Node> bars = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            Node node = nodes.get(2 + i);
            Stream.of(nodes.get(0), TOP, nodes.get(2 + (i + 1) % 4)).forEach(end -> bars.addAll(Node.between(node, end)));
        }
        for (BlockPos side : List.of(here, there)) {
            level.setBlockAndUpdate(side, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            level.setBlockAndUpdate(side.east(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(side.east())).add(20);
        }
        nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(here, node), ModBlocks.CHALK_NODE.get().defaultBlockState()));
        bars.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(here, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        BlockPos bar = SolidPieces.place(here, bars.iterator().next());
        RuneAnchorBlockEntity anchor = anchor(level, here);
        RuneAnchorBlockEntity other = anchor(level, there);

        helper.runAfterDelay(2, () -> {
            use(owner, new ItemStack(ModItems.PLUMB.get()), here);
            helper.assertTrue(anchor.solid().isPresent(), "a piece");
            use(owner, new ItemStack(ModItems.RITUAL_SHEET.get(), 2), bar);
            helper.assertTrue(plan(owner).isEmpty() && owner.getMainHandItem().getCount() == 2, "one that never worked keeps nothing");
            anchor.writeNode(TOP, new Mark(Spot.CENTER, Sign.STEP, 2));
            helper.assertTrue(anchor.execute(level, owner).messageKey().endsWith("opened_alone"), "it waits for its other side");
            CompoundTag saved = anchor.saveWithoutMetadata(level.registryAccess());
            helper.assertTrue(anchor.hasWorked(true) && !anchor.hasWorked(false) && saved.getBoolean("piece_worked"), "and the Anchor remembers");

            use(friend, new ItemStack(ModItems.RITUAL_SHEET.get()), bar);
            helper.assertTrue(plan(friend).isEmpty(), "somebody who never made one work cannot keep it");
            use(owner, owner.getMainHandItem(), bar);
            ItemStack plan = plan(owner).orElseThrow();
            helper.assertTrue(owner.getMainHandItem().getCount() == 1 && plan.getCount() == 1, "one sheet is used up");
            CompoundTag kept = plan.get(ModDataComponents.BLUEPRINT.get()).copyTag();
            helper.assertTrue(kept.getAllKeys().equals(Set.of("nodes", "edges")) && !CipherSheets.isBlank(plan), "only the form, and no symbol: " + kept.getAllKeys());

            plan.setCount(1);
            use(friend, plan.copy(), there);
            ItemStack shown = friend.getMainHandItem();
            BlueprintPlace place = place(level, there, shown);
            helper.assertTrue(BlueprintSheets.guide(shown).isAt(GlobalPos.of(level.dimension(), there)), "it is shown there");
            helper.assertTrue(place.nodes().size() == 6 && place.bars().size() == 60 && place.blocked().isEmpty() && Stream.concat(place.nodes().stream(), place.bars().stream()).allMatch(level::isEmptyBlock), "and no block was put: " + place);
            use(friend, shown, here);
            helper.assertTrue(BlueprintSheets.guide(friend.getMainHandItem()).isAt(GlobalPos.of(level.dimension(), there)), "not where a piece stands");
            use(friend, shown, there);
            helper.assertTrue(BlueprintSheets.guide(friend.getMainHandItem()).quarters() == 1, "once more is a quarter turn");

            BlockPos first = place.bars().getFirst();
            level.setBlockAndUpdate(first, Blocks.STONE.defaultBlockState());
            helper.assertTrue(place(level, there, friend.getMainHandItem()).blocked().equals(List.of(first)), "a stone is in the way");
            level.setBlockAndUpdate(first, Blocks.AIR.defaultBlockState());
            BlueprintPlace now = place(level, there, friend.getMainHandItem());
            now.nodes().forEach(pos -> level.setBlockAndUpdate(pos, ModBlocks.CHALK_NODE.get().defaultBlockState()));
            now.bars().forEach(pos -> level.setBlockAndUpdate(pos, ModBlocks.CHALK_BAR.get().defaultBlockState()));
            helper.assertTrue(place(level, there, friend.getMainHandItem()).whole(), "every box has its block");
            use(friend, new ItemStack(ModItems.PLUMB.get()), there);
            helper.assertTrue(other.solid().isPresent() && other.solid().get().marks().isEmpty() && !other.hasWorked(true), "a piece without symbols");
            other.writeNode(TOP, new Mark(Spot.CENTER, Sign.STEP, 2));
            helper.assertTrue(other.execute(level, friend).messageKey().endsWith("opened"), "and the two are one passage");
            helper.assertTrue(anchor.passage().open() && other.passage().open(), "both stand open");
            use(friend, new ItemStack(ModItems.RITUAL_SHEET.get()), SolidPieces.place(there, TOP));
            helper.assertTrue(plan(friend).isPresent(), "whoever made one work can keep the next one, also from a node");

            anchor.undoSolid();
            other.undoSolid();
            helper.assertTrue(!anchor.hasWorked(true), "what fell apart has to work again");
            finish(helper, here, owner, friend);
        });
    }

    /** The guide of an arc stays on the Anchor, turned or larger, and says no where its limits end. */
    @GameTest(template = "empty", batch = "blueprint2", timeoutTicks = 200)
    public static void thePlanOfAnArcLeavesItsGuide(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos here = middle(helper);
        BlockPos there = here.above(20);
        ServerPlayer player = player(helper, here);
        for (BlockPos side : List.of(here, there)) {
            BlockPos.betweenClosed(side.offset(-7, -1, -7), side.offset(7, -1, 7)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            level.setBlockAndUpdate(side, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        }
        level.setBlockAndUpdate(here.offset(3, 0, 3), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        ((RemainderCisternBlockEntity) level.getBlockEntity(here.offset(3, 0, 3))).add(20);
        RuneAnchorBlockEntity anchor = anchor(level, here);
        RuneAnchorBlockEntity other = anchor(level, there);
        anchor.setDrawing(Lessons.of("chamber").steps().getLast().after());
        anchor.setProfile(CIRCLE);
        CIRCLE.cells().forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(here, CIRCLE, cell), Blocks.STONE.defaultBlockState()));
        BlockPos part = GreatArcs.place(here, CIRCLE, CIRCLE.cells().getFirst());

        helper.runAfterDelay(2, () -> {
            use(player, new ItemStack(ModItems.CHALK.get(), 8), part);
            helper.assertTrue(anchor.isChamber() && anchor.profile().orElseThrow().stands(), "an arc over a Chamber");
            use(player, new ItemStack(ModItems.RITUAL_SHEET.get()), part);
            helper.assertTrue(plan(player).isEmpty(), "it has not worked yet");
            helper.assertTrue(anchor.execute(level, player).success() && anchor.hasWorked(false), "now it has: " + anchor.refusal());
            use(player, player.getMainHandItem(), part);
            ItemStack plan = plan(player).orElseThrow().copy();
            helper.assertTrue(plan.get(ModDataComponents.BLUEPRINT.get()).copyTag().getAllKeys().equals(Set.of("profile")), "nothing of what the Chamber keeps");

            player.setItemInHand(InteractionHand.MAIN_HAND, plan);
            use(player, plan, there);
            helper.assertTrue(other.profile().isEmpty() && BlueprintSheets.guide(player.getMainHandItem()).anchor().isEmpty(), "without a Chamber there is nothing for it to close");
            other.setDrawing(Lessons.of("chamber").steps().getLast().after());
            use(player, player.getMainHandItem(), there);
            helper.assertTrue(other.profile().filter(CIRCLE::equals).isPresent(), "the golden guide: " + other.profile());
            use(player, player.getMainHandItem(), there);
            helper.assertTrue(other.profile().filter(new GreatProfile(false, 3)::equals).isPresent(), "turned: " + other.profile());
            player.setShiftKeyDown(true);
            use(player, player.getMainHandItem(), there);
            helper.assertTrue(other.profile().filter(new GreatProfile(false, 6)::equals).isPresent(), "twice as large: " + other.profile());
            use(player, player.getMainHandItem(), there);
            helper.assertTrue(other.profile().filter(new GreatProfile(false, 3)::equals).isPresent() && BlueprintSheets.guide(player.getMainHandItem()).times() == 1, "nine is too large, and it is back: " + other.profile());
            player.setShiftKeyDown(false);
            GreatProfile guide = other.profile().get();
            guide.cells().forEach(cell -> helper.assertTrue(level.isEmptyBlock(GreatArcs.place(there, guide, cell)), "nobody put a block"));
            HeldButton.release(player);
            player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
            helper.assertTrue(BlueprintSheets.guide(player.getMainHandItem()).anchor().isEmpty() && BlueprintSheets.isOn(player.getMainHandItem()), "in the air the guide is put away");

            other.setDrawing(com.mathmod.drawing.ChalkDrawing.EMPTY);
            other.setProfile(null);
            GreatFigure figure = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -12));
            ItemStack great = new ItemStack(ModItems.RITUAL_SHEET.get());
            great.set(ModDataComponents.BLUEPRINT.get(), CustomData.of(BlueprintSheets.save(Blueprint.of(CIRCLE, Optional.of(figure.with(0))))));
            use(player, great, there);
            helper.assertTrue(other.great().filter(figure::equals).isPresent() && other.profile().filter(CIRCLE::equals).isPresent(), "a great figure comes with its arc, and without chalk: " + other.great());
            other.setGreat(figure.with(1));
            use(player, player.getMainHandItem(), there);
            helper.assertTrue(other.great().filter(figure.with(1)::equals).isPresent() && BlueprintSheets.guide(player.getMainHandItem()).quarters() == 0, "chalk on the floor is never lost: " + other.great());
            other.setGreat(null);
            anchor.undoArc();
            finish(helper, here, player);
        });
    }

    /** What a player has in the bag goes to a file and back, as when the world is closed and opened. */
    @GameTest(template = "empty", batch = "blueprint3")
    public static void aPlanIsTheSameAfterTheWorldIsOpenedAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos here = middle(helper);
        ServerPlayer player = player(helper, here);
        level.setBlockAndUpdate(here, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        List<Node> nodes = List.of(new Node(-3, 2, -3), new Node(3, 2, -3), new Node(3, 8, 3), new Node(-3, 2, 4));
        List<Edge> edges = List.of(new Edge(nodes.get(0), nodes.get(1)), new Edge(nodes.get(1), nodes.get(2)), new Edge(nodes.get(2), nodes.get(3)), new Edge(nodes.get(3), nodes.get(0)),
                new Edge(nodes.get(0), nodes.get(2)), new Edge(nodes.get(1), nodes.get(3)));
        List<Blueprint> forms = List.of(new Blueprint(nodes, edges, Optional.empty(), Optional.empty()),
                Blueprint.of(new GreatProfile(false, 4).moving(new com.mathmod.great.Motion(2, 0, 4, 0)), Optional.of(new GreatFigure(new Shape(5, 2), new DrawnPixels.Cell(3, -12)))));
        for (int i = 0; i < forms.size(); i++) {
            ItemStack plan = new ItemStack(ModItems.RITUAL_SHEET.get());
            plan.set(ModDataComponents.BLUEPRINT.get(), CustomData.of(BlueprintSheets.save(forms.get(i))));
            plan.set(ModDataComponents.BLUEPRINT_GUIDE.get(), new BlueprintGuide(Optional.of(GlobalPos.of(level.dimension(), here)), 3, 2));
            player.getInventory().setItem(10 + i, plan);
        }
        CompoundTag read;
        try {
            java.io.ByteArrayOutputStream file = new java.io.ByteArrayOutputStream();
            net.minecraft.nbt.NbtIo.writeCompressed(player.saveWithoutId(new CompoundTag()), file);
            read = net.minecraft.nbt.NbtIo.readCompressed(new java.io.ByteArrayInputStream(file.toByteArray()), net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
        ServerPlayer back = player(helper, here);
        back.load(read);
        for (int i = 0; i < forms.size(); i++) {
            ItemStack before = player.getInventory().getItem(10 + i);
            ItemStack plan = back.getInventory().getItem(10 + i);
            helper.assertTrue(ItemStack.isSameItemSameComponents(before, plan) && BlueprintSheets.on(plan).filter(forms.get(i)::equals).isPresent(), "the same form: " + BlueprintSheets.on(plan));
            helper.assertTrue(BlueprintSheets.guide(plan).equals(BlueprintSheets.guide(before)) && BlueprintSheets.shown(plan).equals(Optional.of(forms.get(i).larger(2).turned(3))), "shown where it was: " + BlueprintSheets.guide(plan));
        }
        finish(helper, here, player, back);
    }

    private static BlueprintPlace place(ServerLevel level, BlockPos middle, ItemStack plan) {
        return BlueprintPlace.of(level, middle, BlueprintSheets.shown(plan).orElseThrow());
    }

    /** The first one in the bag that is not held. */
    private static Optional<ItemStack> plan(ServerPlayer player) {
        return player.getInventory().items.stream().filter(BlueprintSheets::isOn).findFirst();
    }

    private static RuneAnchorBlockEntity anchor(ServerLevel level, BlockPos pos) {
        return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
    }

    private static void use(ServerPlayer player, ItemStack stack, BlockPos pos) {
        HeldButton.release(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, player.serverLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.SOUTH, pos, false));
        if (player.isSecondaryUseActive()) {
            // The game asks for this next, when the block had no use for it.
            player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        }
    }

    private static BlockPos middle(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos middle) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.moveTo(middle.getX() + 0.5D, middle.getY() + 1.0D, middle.getZ() + 0.5D);
        return player;
    }

    private static void finish(GameTestHelper helper, BlockPos here, ServerPlayer... players) {
        ServerLevel level = helper.getLevel();
        BlockPos.betweenClosed(here.offset(-7, -1, -7), here.offset(7, 35, 7)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        for (ServerPlayer player : players) {
            player.discard();
        }
        helper.succeed();
    }
}
