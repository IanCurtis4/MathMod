package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.Outline;
import com.mathmod.great.GreatProfile.Cell;
import com.mathmod.great.GreatProfile.Drawn;
import com.mathmod.great.GreatVerb;
import com.mathmod.guide.Lessons;
import com.mathmod.library.Does;
import com.mathmod.library.Gives;
import com.mathmod.library.RitualLibrary;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.ritual.GreatChamber.State;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualScene;
import com.mathmod.scene.RitualScenes;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.terrain.LongDig;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/** The Chamber that keeps items in a drawn solid, and the Nexus that joins them. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatChamberGameTests {
    private static final String BATCH = "great_chamber";
    private static final GreatFigure FIGURE = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -20), Set.of(0, 1, 2, 3));
    private static final GreatProfile CIRCLE = new GreatProfile(true, 5);
    private static final GreatProfile BOX = GreatProfile.box(true, 2, 6);
    private static final GreatProfile SMALL = GreatProfile.box(true, 2, 2);
    private static final int HEIGHT = 260;
    private static final int PRESS_TICKS = 7;
    private static final int WHERE = 0;
    private static final int HOW_MANY = 1;
    private static final int HOW_OFTEN = 2;
    private static final int WHAT = 3;

    private GreatChamberGameTests() {
    }

    /** A ruler stays laid from corner to corner, and lets go when the outline is closed. */
    @GameTest(template = "empty", batch = "ruler_corners", timeoutTicks = 200)
    public static void aRulerPutsOneCornerAfterTheOther(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = middle(helper);
        ServerPlayer player = RitualGameTests.player(helper, pos);
        player.setNoGravity(true);
        RuneAnchorBlockEntity anchor = drawn(level, pos, drawing("chamber"));
        helper.runAfterDelay(1, () -> use(player, new ItemStack(ModItems.RULER.get()), pos));
        helper.runAfterDelay(1 + PRESS_TICKS, () -> {
            aimAndUse(player, pos, 4.0D, 1.0D);
            helper.assertTrue(player.getMainHandItem().has(ModDataComponents.LAID_INSTRUMENT.get()) && anchor.profile().filter(profile -> !profile.closes()).isPresent(), "a corner on the floor waits for the next one: " + anchor.profile());
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS, () -> {
            aimAndUse(player, pos, 0.0D, 7.0D);
            GreatProfile cone = GreatProfile.free(true, Outline.first(4, 1).with(0, 7).orElseThrow());
            helper.assertTrue(anchor.profile().filter(cone::equals).isPresent(), "the second one on the axis makes a cone: " + anchor.profile());
            helper.assertTrue(!player.getMainHandItem().has(ModDataComponents.LAID_INSTRUMENT.get()), "and the ruler is free again");
            cone.cells(Drawn.FIRST).forEach(cell -> put(level, GreatArcs.place(pos, cone, cell), Blocks.STONE));
        });
        helper.runAfterDelay(1 + 3 * PRESS_TICKS, () -> {
            use(player, new ItemStack(ModItems.CHALK.get(), 8), GreatArcs.place(pos, anchor.profile().orElseThrow(), new Cell(0, 1)));
            helper.assertTrue(anchor.profile().orElseThrow().drawn() == Drawn.FIRST, "white chalk makes it one piece: " + anchor.profile());
            RitualGameTests.finish(level, pos, player);
            helper.succeed();
        });
    }

    /** From the south, at a place over an Anchor. */
    private static void aimAndUse(ServerPlayer player, BlockPos pos, double across, double up) {
        Vec3 eyes = new Vec3(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 8.5D);
        Vec3 aim = pos.getCenter().add(across, up, 0.0D).subtract(eyes);
        player.moveTo(eyes.x, eyes.y - player.getEyeHeight(), eyes.z, (float) -Math.toDegrees(Math.atan2(aim.x, aim.z)), (float) -Math.toDegrees(Math.atan2(aim.y, Math.hypot(aim.x, aim.z))));
        player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    /** From the drawing to the sealed item, and into another one. */
    @GameTest(template = "empty", batch = BATCH + 1, timeoutTicks = 200)
    public static void aChamberKeepsWhatItsSolidHasRoomFor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = middle(helper);
        BlockPos other = pos.east(11);
        ServerPlayer player = RitualGameTests.player(helper, pos);
        player.setNoGravity(true);
        RuneAnchorBlockEntity anchor = drawn(level, pos, drawing("chamber"));
        said(helper, anchor.execute(level, player), "chamber.no_profile");
        helper.runAfterDelay(1, () -> use(player, new ItemStack(ModItems.RULER.get()), pos));
        helper.runAfterDelay(1 + PRESS_TICKS, () -> {
            // From the south, at the upper corner of a rectangle.
            Vec3 eyes = new Vec3(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 8.5D);
            Vec3 aim = pos.getCenter().add(2.0D, 7.0D, 0.0D).subtract(eyes);
            player.moveTo(eyes.x, eyes.y - player.getEyeHeight(), eyes.z, (float) -Math.toDegrees(Math.atan2(aim.x, aim.z)),
                    (float) -Math.toDegrees(Math.atan2(aim.y, Math.hypot(aim.x, aim.z))));
            player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
            helper.assertTrue(anchor.profile().filter(BOX::equals).isPresent(), "the ruler leaves the guide of a rectangle: " + anchor.profile());
            said(helper, anchor.execute(level, player), "chamber.no_arc");
            BOX.cells(Drawn.FIRST).forEach(cell -> put(level, GreatArcs.place(pos, BOX, cell), Blocks.STONE));
            said(helper, anchor.execute(level, player), "chamber.arc_chalk");
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS, () -> {
            use(player, new ItemStack(ModItems.CHALK.get(), 8), GreatArcs.place(pos, BOX, new Cell(0, 1)));
            helper.assertTrue(anchor.profile().orElseThrow().drawn() == Drawn.FIRST, "half of it is enough: " + anchor.profile());
            said(helper, anchor.execute(level, player), "chamber.no_payment");
            IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
            helper.assertTrue(items != null && items.getSlots() == 0 && items.insertItem(0, new ItemStack(Items.COAL), false).getCount() == 1, "closed, it takes nothing and loses nothing");

            put(level, pos.offset(3, 0, 3), ModBlocks.REMAINDER_CISTERN.get());
            RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(pos.offset(3, 0, 3));
            cistern.add(1);
            said(helper, anchor.execute(level, player), "chamber.opened");
            GreatChamber chamber = anchor.chamber();
            helper.assertTrue(chamber.state(level, anchor) == State.OPEN && cistern.amount() == 0 && level.getBlockState(pos).getValue(RuneAnchorBlock.LIT), "it is open, and one Remainder is gone: " + chamber.state(level, anchor));
            // Volume 75.4, side 100.5, six slices.
            helper.assertTrue(items.getSlots() == 48 && Math.abs(items.getSlotLimit(0) - 130_288) <= 1, "eight kinds a slice, and 1728 items a block: " + items.getSlots() + ", " + items.getSlotLimit(0));
            helper.assertTrue(Math.abs(chamber.paid() - 60 * 60 * 20 / 2.01D) < 20.0D, "about two for an hour: " + chamber.paid());

            for (int i = 0; i < 10; i++) {
                helper.assertTrue(items.insertItem(0, new ItemStack(Items.COAL, 64), false).isEmpty(), "ten stacks in one slot");
            }
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            helper.assertTrue(items.insertItem(0, sword, false) == sword && items.insertItem(1, sword, false).isEmpty(), "another kind takes another slot");
            helper.assertTrue(items.insertItem(2, new ItemStack(Items.COAL), true).getCount() == 1, "and one kind has only one");
            helper.assertTrue(items.extractItem(0, 1_000, false).getCount() == 64 && items.getStackInSlot(0).getCount() == 576, "no more than a stack comes out at once: " + items.getStackInSlot(0));
            helper.assertTrue(chamber.signal(level, anchor) == 1, "a comparator knows that it is not empty");
            RuneAnchorBlockEntity loaded = RitualGameTests.reloaded(level, anchor);
            helper.assertTrue(loaded.chamber().lit() && loaded.chamber().number() == chamber.number() && loaded.profile().equals(anchor.profile()), "it is saved");
            ChamberVault vault = ChamberVault.load(ChamberVault.get(level).save(new CompoundTag(), level.registryAccess()), level.registryAccess());
            ChamberVault.Contents saved = vault.at(level, pos, chamber.number()).orElseThrow();
            helper.assertTrue(saved.count() == 577 && saved.used() == 2 && saved.at(0).getCount() == 576, "and so is what it keeps: " + saved.count());

            var entry = RitualLibrary.at(level, pos).orElseThrow();
            helper.assertTrue(entry.does() == Does.CHAMBER && entry.gives() == Gives.STORE, "the library knows it: " + entry);
            RitualScene told = told(level, player, pos);
            helper.assertTrue(told.gauges().stream().anyMatch(gauge -> gauge.kind() == Gauge.Kind.KEPT && gauge.value().equals("577")), "the screen says how much there is: " + told.gauges());

            level.destroyBlock(GreatArcs.place(pos, BOX, new Cell(-2, 4)), false);
            helper.assertTrue(chamber.state(level, anchor) == State.BROKEN && items.getSlots() == 0, "without its arc it is locked");
            put(level, GreatArcs.place(pos, BOX, new Cell(-2, 4)), Blocks.STONE);
            GreatArcs.fuse(level, anchor, Drawn.FIRST, player);
            helper.assertTrue(chamber.state(level, anchor) == State.OPEN && items.getStackInSlot(0).getCount() == 576, "and with it, it opens by itself: " + chamber.state(level, anchor));

            var late = chamber.save();
            late.putInt("paid", 0);
            chamber.load(late);
            anchor.beat(level);
            helper.assertTrue(chamber.state(level, anchor) == State.UNPAID && items.getSlots() == 0 && !level.getBlockState(pos).getValue(RuneAnchorBlock.LIT), "without Remainder it is locked: " + chamber.state(level, anchor));
            cistern.add(1);
            IntStream.range(0, 5).forEach(beat -> anchor.beat(level));
            helper.assertTrue(chamber.state(level, anchor) == State.OPEN && items.getStackInSlot(0).getCount() == 576, "and nothing was lost: " + chamber.state(level, anchor));

            level.destroyBlock(pos, true);
            List<ItemStack> dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3.0D)).stream().map(ItemEntity::getItem).toList();
            ItemStack sealed = dropped.stream().filter(stack -> stack.is(ModItems.SEALED_CHAMBER.get())).findFirst().orElse(ItemStack.EMPTY).copy();
            helper.assertTrue(!sealed.isEmpty() && dropped.stream().noneMatch(stack -> stack.is(Items.COAL)), "it drops as one item, and nothing spills: " + dropped);

            RuneAnchorBlockEntity next = drawn(level, other, drawing("chamber"));
            use(player, sealed, other);
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "a Chamber without an arc does not take it");
            raise(level, next, SMALL, player);
            use(player, sealed, other);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "and one with an arc does");
            player.getAbilities().instabuild = true;
            said(helper, next.execute(level, player), "chamber.opened");
            IItemHandler moved = level.getCapability(Capabilities.ItemHandler.BLOCK, other, Direction.DOWN);
            helper.assertTrue(moved.getStackInSlot(0).getCount() == 576 && moved.getStackInSlot(1).is(Items.IRON_SWORD), "all of it is there: " + moved.getStackInSlot(0));
            helper.assertTrue(ChamberVault.get(level).sealed(next.chamber().number()).isEmpty(), "and a copy of the item would find nothing");
            next.setDrawing(ChalkDrawing.EMPTY);
            helper.assertTrue(next.chamber().state(level, next) == State.BROKEN, "without chalk it is locked");
            next.setDrawing(drawing("chamber"));
            helper.assertTrue(next.chamber().state(level, next) == State.OPEN, "and drawn again it opens");

            BlockPos rock = other.offset(0, 0, 7);
            put(level, rock, Blocks.STONE);
            LongDig dig = new LongDig();
            dig.start(player);
            dig.beat(level, other, new LongDig.Order(List.of(rock), 3.0D, other, new CirclePrice(0, Map.of(), Map.of(), Map.of())));
            helper.assertTrue(level.isEmptyBlock(rock) && moved.getStackInSlot(2).is(Items.COBBLESTONE), "a dig may fill it: " + dig.waits());
            player.getAbilities().instabuild = false;
            clear(level, pos, player);
            helper.succeed();
        });
    }

    /** What it keeps has to go somewhere, so a smaller solid is refused. */
    @GameTest(template = "empty", batch = BATCH + 2)
    public static void aSmallerSolidIsRefused(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = middle(helper);
        ServerPlayer player = RitualGameTests.player(helper, pos);
        player.getAbilities().instabuild = true;
        RuneAnchorBlockEntity anchor = drawn(level, pos, drawing("chamber"));
        raise(level, anchor, BOX, player);
        said(helper, anchor.execute(level, player), "chamber.opened");
        IItemHandler items = anchor.items();
        // One kind more than two slices have room for.
        List<Item> kinds = BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR && item != ModItems.SEALED_CHAMBER.get()).limit(17).toList();
        IntStream.range(0, 17).forEach(slot -> helper.assertTrue(items.insertItem(slot, new ItemStack(kinds.get(slot)), false).isEmpty(), "there is room for " + kinds.get(slot)));
        helper.assertTrue(!anchor.chamber().fits(level, pos, SMALL) && anchor.chamber().fits(level, pos, BOX), "seventeen kinds do not go into sixteen");
        anchor.undoArc();
        raise(level, anchor, SMALL, player);
        helper.assertTrue(anchor.chamber().state(level, anchor) == State.SMALL && items.getSlots() == 0, "it is locked: " + anchor.chamber().state(level, anchor));
        said(helper, anchor.execute(level, player), "chamber.closed");
        said(helper, anchor.execute(level, player), "chamber.holds_more");
        anchor.undoArc();
        raise(level, anchor, BOX, player);
        said(helper, anchor.execute(level, player), "chamber.opened");
        helper.assertTrue(IntStream.range(0, 17).allMatch(slot -> items.getStackInSlot(slot).is(kinds.get(slot))), "nothing was lost");
        ItemStack sealed = new ItemStack(ModItems.SEALED_CHAMBER.get());
        helper.assertTrue(items.insertItem(20, sealed, false) == sealed, "a Chamber does not go into a Chamber");
        player.getAbilities().instabuild = false;
        clear(level, pos, player);
        helper.succeed();
    }

    /** Under each rule of the server: its owner, a stranger, somebody who signed, and nobody. All in one tick, so that no other test meets another rule. */
    @GameTest(template = "empty", batch = BATCH + 4)
    public static void theServerSaysWhoOpensAChamber(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = middle(helper);
        BlockPos other = pos.east(12);
        ServerPlayer owner = RitualGameTests.player(helper, pos);
        ServerPlayer stranger = RitualGameTests.player(helper, pos);
        owner.getAbilities().instabuild = true;
        stranger.getAbilities().instabuild = true;
        ModConfigSpec.EnumValue<ChamberRule> option = MathModServerConfig.SPEC.getValues().get("great_rituals.chamberOpensFor");
        try {
            helper.assertTrue(MathModServerConfig.chamberOpensFor() == ChamberRule.ANYONE, "the usual rule");
            RuneAnchorBlockEntity anchor = drawn(level, pos, drawing("chamber"));
            raise(level, anchor, SMALL, owner);
            said(helper, anchor.execute(level, null), "chamber.no_payment");
            said(helper, anchor.execute(level, owner), "chamber.opened");
            anchor.items().insertItem(0, new ItemStack(Items.COAL, 5), false);
            said(helper, anchor.execute(level, stranger), "chamber.closed");
            said(helper, anchor.execute(level, stranger), "chamber.opened");
            helper.assertTrue(!says(anchor, stranger, "owner"), "where anybody may, nothing is said of it");

            option.set(ChamberRule.OWNER);
            said(helper, anchor.execute(level, stranger), "chamber.not_yours");
            said(helper, anchor.execute(level, null), "chamber.needs_hand");
            helper.assertTrue(anchor.chamber().open(level, anchor) && anchor.items().getStackInSlot(0).getCount() == 5, "it stays as it was, and hoppers reach it");
            helper.assertTrue(says(anchor, stranger, "owner") && anchor.execute(level, stranger).messageArguments().contains(owner.getGameProfile().getName()), "it says whose it is: " + RuneAnchorBlock.describe(stranger, anchor));
            said(helper, anchor.execute(level, owner), "chamber.closed");
            said(helper, anchor.execute(level, stranger), "chamber.not_yours");
            said(helper, anchor.execute(level, null), "chamber.needs_hand");

            // The Roll of a stranger opens nothing, and that of the owner does where a signature is enough.
            option.set(ChamberRule.OWNER_OR_SIGNATURE);
            BlockPos.betweenClosed(pos.offset(1, 0, 0), pos.offset(5, 0, 0)).forEach(chalk -> put(level, chalk, ModBlocks.CHALK_GLYPH.get()));
            RuneAnchorBlockEntity roll = drawn(level, pos.east(6), drawing("roll"));
            helper.assertTrue(roll.execute(level, stranger).success() && roll.roll().owns(stranger.getUUID()), "a stranger starts a Roll");
            said(helper, anchor.execute(level, stranger), "chamber.not_yours.signed");
            helper.assertTrue(roll.execute(level, owner).success() && roll.roll().has(owner.getUUID()), "and the owner of the Chamber signs it");
            said(helper, anchor.execute(level, stranger), "chamber.not_yours.signed");
            put(level, pos.east(6), Blocks.AIR);
            roll = drawn(level, pos.east(6), drawing("roll"));
            helper.assertTrue(roll.execute(level, owner).success() && roll.execute(level, stranger).success() && roll.roll().owns(owner.getUUID()), "now it is the Roll of the owner");
            helper.assertTrue(says(anchor, stranger, "owner.signed"), "it says that a signature is enough");
            said(helper, anchor.execute(level, stranger), "chamber.opened");
            said(helper, anchor.execute(level, stranger), "chamber.closed");
            said(helper, anchor.execute(level, null), "chamber.needs_hand");
            option.set(ChamberRule.OWNER);
            said(helper, anchor.execute(level, stranger), "chamber.not_yours");

            // It is kept with what is in it, so it goes with the sealed item too.
            ChamberVault vault = ChamberVault.load(ChamberVault.get(level).save(new CompoundTag(), level.registryAccess()), level.registryAccess());
            helper.assertTrue(vault.at(level, pos, anchor.chamber().number()).orElseThrow().owner().orElseThrow().id().equals(owner.getUUID()), "its owner is saved");
            ItemStack sealed = anchor.chamber().seal(level, pos);
            RuneAnchorBlockEntity next = drawn(level, other, drawing("chamber"));
            raise(level, next, SMALL, stranger);
            use(stranger, sealed.copy(), other);
            helper.assertTrue(stranger.getMainHandItem().getCount() == 1 && next.chamber().number() == 0, "a stranger does not open what is sealed");
            said(helper, next.execute(level, stranger), "chamber.opened");
            use(owner, sealed.copy(), other);
            helper.assertTrue(next.items().getSlots() > 0 && next.items().getStackInSlot(0).isEmpty(), "and the owner does not take the place of a stranger");
            said(helper, next.execute(level, owner), "chamber.not_yours");
            option.set(ChamberRule.ANYONE);
            use(stranger, sealed.copy(), other);
            helper.assertTrue(next.items().getStackInSlot(0).getCount() == 5, "where anybody may, it goes in");
            option.set(ChamberRule.OWNER);
            said(helper, next.execute(level, stranger), "chamber.not_yours");
            said(helper, next.execute(level, owner), "chamber.closed");

            // One from before there were owners belongs to the first hand.
            vault = ChamberVault.get(level);
            int old = vault.create(level, pos);
            CompoundTag tag = anchor.chamber().save();
            tag.putInt("number", old);
            anchor.chamber().load(tag);
            helper.assertTrue(vault.at(level, pos, old).orElseThrow().owner().isEmpty(), "nobody owns it");
            said(helper, anchor.execute(level, stranger), "chamber.opened");
            said(helper, anchor.execute(level, owner), "chamber.not_yours");
        } finally {
            option.set(ChamberRule.USUAL);
        }
        owner.getAbilities().instabuild = false;
        stranger.getAbilities().instabuild = false;
        clear(level, pos, owner);
        RitualGameTests.finish(level, pos, stranger);
        helper.succeed();
    }

    private static boolean says(RuneAnchorBlockEntity anchor, ServerPlayer reader, String key) {
        return RuneAnchorBlock.describe(reader, anchor).stream().anyMatch(line -> line.getContents() instanceof TranslatableContents said && said.getKey().equals("great.mathmod.chamber." + key));
    }

    /** Iron comes in, coal does not, and eight of the iron go where the corner of the goals keeps them. */
    @GameTest(template = "empty", batch = BATCH + 3, timeoutTicks = 200)
    public static void aNexusJoinsItsChambers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        IntStream.range(0, 4).forEach(side -> FIGURE.floor(side).forEach(cell -> put(level, middle.offset(cell.x(), -1, cell.z()), Blocks.STONE)));
        RuneAnchorBlockEntity anchor = drawn(level, middle, ChalkDrawing.EMPTY);
        anchor.setGreat(FIGURE);
        raise(level, anchor, CIRCLE, player);
        RuneAnchorBlockEntity chamber = corner(level, middle, WHERE, drawing("chamber"));
        raise(level, chamber, BOX, player);
        RuneAnchorBlockEntity goals = corner(level, middle, HOW_MANY, line(new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0)));
        BlockPos store = GreatFigures.place(middle, FIGURE, HOW_OFTEN);
        put(level, store, ModBlocks.REMAINDER_CISTERN.get());
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(store);
        cistern.add(3);
        said(helper, anchor.execute(level, player), "nexus.needs_goals");
        goals.setDrawing(stock());
        RuneAnchorBlockEntity sieve = corner(level, middle, WHAT, drawing("measure"));
        said(helper, anchor.execute(level, player), "nexus.needs_sieve");
        sieve.setDrawing(drawing("list"));
        helper.assertTrue(GreatFigures.read(level, middle, FIGURE).verb().equals(Optional.of(GreatVerb.NEXUS)), "a Chamber on a corner makes it a Nexus");
        RitualGameTests.off(RitualSwitch.NEXUS, () -> RitualGameTests.refused(helper, anchor, player, RitualSwitch.NEXUS));
        RitualGameTests.off(RitualSwitch.CHAMBER, () -> RitualGameTests.refused(helper, chamber, player, RitualSwitch.CHAMBER));
        said(helper, anchor.execute(level, player), "nexus.lit");
        said(helper, chamber.execute(level, player), "chamber.opened");
        // What is in one that was opened before belongs to somebody.
        RitualGameTests.off(RitualSwitch.CHAMBER, () -> {
            said(helper, chamber.execute(level, player), "chamber.closed");
            said(helper, chamber.execute(level, player), "chamber.opened");
        });
        helper.assertTrue(cistern.amount() == 2, "the Cistern on the corner pays for the Chamber: " + cistern.amount());

        BlockPos kept = goals.getBlockPos().below();
        put(level, kept, Blocks.BARREL);
        RuneAnchorBlockEntity from = drawn(level, middle.offset(6, 0, 6), line(new Mark(Spot.CENTER, Sign.ANYTHING, 0), new Mark(Spot.CENTER, Sign.NETWORK, 0)));
        BlockPos source = from.getBlockPos().below();
        put(level, source, Blocks.BARREL);
        Container barrel = (Container) level.getBlockEntity(source);
        barrel.setItem(0, new ItemStack(Items.COAL, 64));
        barrel.setItem(1, new ItemStack(Items.RAW_IRON, 64));
        NetworkCenters.changed(level, middle);
        RitualGameTests.off(RitualSwitch.NEXUS, () -> {
            IntStream.range(0, 6).forEach(beat -> anchor.center().beat(level, middle, anchor.network()));
            helper.assertTrue(barrel.countItem(Items.RAW_IRON) == 64 && anchor.center().lit(), "turned off, it stays lit and carries nothing");
        });
        IntStream.range(0, 6).forEach(beat -> anchor.center().beat(level, middle, anchor.network()));
        IItemHandler items = chamber.items();
        int there = IntStream.range(0, items.getSlots()).mapToObj(items::getStackInSlot).filter(stack -> stack.is(Items.RAW_IRON)).mapToInt(ItemStack::getCount).sum();
        Container goal = (Container) level.getBlockEntity(kept);
        helper.assertTrue(goal.countItem(Items.RAW_IRON) == 8 && there == 56 && barrel.countItem(Items.RAW_IRON) == 0, "the iron is in the Chamber, and eight of it on the corner: " + there + ", " + goal.countItem(Items.RAW_IRON) + ", " + barrel.countItem(Items.RAW_IRON));
        helper.assertTrue(barrel.countItem(Items.COAL) == 64 && items.insertItem(5, new ItemStack(Items.COAL), true).getCount() == 1, "what the list does not name stays out");
        helper.assertTrue(cistern.amount() == 1 && anchor.center().credit() == 512 - 64 - 8, "and it pays for what is carried: " + cistern.amount() + ", " + anchor.center().credit());
        RitualScene told = told(level, player, middle);
        helper.assertTrue(told.gauges().stream().anyMatch(gauge -> gauge.kind() == Gauge.Kind.KEPT && gauge.value().equals("56")), "the screen shows it: " + told.gauges());
        helper.assertTrue(anchor.center().describeNexus(player, anchor).size() == 4, "and the Anchor says how it goes: " + anchor.center().describeNexus(player, anchor));

        RuneAnchorBlockEntity loaded = RitualGameTests.reloaded(level, anchor);
        helper.assertTrue(loaded.center().lit() && !loaded.ward().lit(), "it is lit after the world is loaded again");
        chamber.setDrawing(ChalkDrawing.EMPTY);
        IntStream.range(0, 6).forEach(beat -> anchor.center().beat(level, middle, anchor.network()));
        helper.assertTrue(!anchor.center().lit(), "without its Chamber it goes out");
        chamber.setDrawing(drawing("chamber"));
        helper.assertTrue(chamber.chamber().state(level, chamber) == State.OPEN && chamber.items().getStackInSlot(0).getCount() == 56, "and the Chamber still has its items");
        said(helper, anchor.execute(level, player), "nexus.lit");
        said(helper, anchor.execute(level, player), "nexus.put_out");
        clear(level, middle, player);
        helper.succeed();
    }

    // ---- helpers

    private static void said(GameTestHelper helper, ProgramExecutionResult result, String key) {
        helper.assertTrue(result.messageKey().equals("great.mathmod." + key), "expected " + key + ", got " + result);
    }

    /** What a client gets of the screen. */
    private static RitualScene told(ServerLevel level, ServerPlayer player, BlockPos pos) {
        RitualScene scene = RitualScenes.read(player, pos).orElseThrow();
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        RitualScene.STREAM_CODEC.encode(buffer, scene);
        RitualScene told = RitualScene.STREAM_CODEC.decode(buffer);
        if (!told.gauges().equals(scene.gauges()) || !told.great().equals(scene.great())) {
            throw new IllegalStateException("the client reads another scene: " + told);
        }
        return told;
    }

    private static ChalkDrawing drawing(String lesson) {
        return Lessons.of(lesson).steps().getLast().after();
    }

    private static ChalkDrawing line(Mark what, Mark where) {
        Spot one = new Spot(-2.0D, 0.0D);
        Spot two = new Spot(2.0D, 0.0D);
        return ChalkDrawing.EMPTY.line(one, two, false).drawing().mark(new Mark(one, what.sign(), 0, what.matter())).drawing().mark(new Mark(two, where.sign(), 0, where.matter())).drawing();
    }

    /** An eighth of a stack of raw iron, here. */
    private static ChalkDrawing stock() {
        List<Spot> spots = IntStream.range(0, 4).mapToObj(corner -> Spot.CENTER.at(1.0D, Math.PI * corner / 2.0D)).toList();
        ChalkDrawing drawing = ChalkDrawing.EMPTY;
        for (int i = 0; i < 4; i++) {
            drawing = drawing.line(spots.get(i), spots.get((i + 1) % 4), false).drawing();
        }
        return drawing.mark(new Mark(spots.get(0), Sign.MATTER, 0, "minecraft:raw_iron")).drawing().mark(new Mark(spots.get(1), Sign.HERE, 0)).drawing()
                .mark(new Mark(spots.get(2), Sign.AMOUNT, 1)).drawing();
    }

    private static BlockPos middle(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
    }

    private static RuneAnchorBlockEntity drawn(ServerLevel level, BlockPos pos, ChalkDrawing drawing) {
        BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, -1, 4)).forEach(floor -> put(level, floor, Blocks.STONE));
        put(level, pos, ModBlocks.RUNE_ANCHOR.get());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(pos);
        anchor.setDrawing(drawing);
        return anchor;
    }

    private static RuneAnchorBlockEntity corner(ServerLevel level, BlockPos middle, int corner, ChalkDrawing drawing) {
        return drawn(level, GreatFigures.place(middle, FIGURE, corner), drawing);
    }

    private static void raise(ServerLevel level, RuneAnchorBlockEntity anchor, GreatProfile profile, ServerPlayer player) {
        anchor.setProfile(profile);
        profile.cells(Drawn.FIRST).forEach(cell -> put(level, GreatArcs.place(anchor.getBlockPos(), profile, cell), Blocks.STONE));
        GreatArcs.fuse(level, anchor, Drawn.FIRST, player);
    }

    private static void use(ServerPlayer player, ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, player.serverLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter().add(0.0D, 0.0D, 0.5D), Direction.SOUTH, pos, false));
    }

    private static void put(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void clear(ServerLevel level, BlockPos middle, ServerPlayer player) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-26, -1, -26), middle.offset(26, 12, 26))) {
            if (!level.getBlockState(pos).isAir()) {
                Clearable.tryClear(level.getBlockEntity(pos));
                put(level, pos, Blocks.AIR);
            }
        }
        level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(26.0D)).forEach(ItemEntity::discard);
        player.setNoGravity(false);
        RitualGameTests.finish(level, middle, player);
    }
}
