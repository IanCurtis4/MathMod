package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.acquisition.HelperRule;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.HoleWheelBlock;
import com.mathmod.block.RollerPlateBlock;
import com.mathmod.block.RollerPlateBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.cipher.Gap;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Machine;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.guide.Lessons;
import com.mathmod.item.ChalkPurse;
import com.mathmod.item.CipherSheets;
import com.mathmod.item.HeldButton;
import com.mathmod.item.TracerItem;
import com.mathmod.knowledge.Experiments;
import com.mathmod.knowledge.Helpers;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

/** A Tracer of blocks and the one in the pocket: what a hand sets, what the chalk draws, and who may have it drawn. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TracerGameTests {
    private static final String BATCH = "tracer_";
    private static final int HEIGHT = 291;
    private static final int RADIUS = 11;

    private TracerGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1)
    public static void aTracerDrawsWhatItsPiecesDo(GameTestHelper helper) {
        Site site = new Site(helper);
        ServerLevel level = site.level;
        BlockPos crank = site.center.offset(0, 0, 9);
        level.setBlockAndUpdate(crank, ModBlocks.TRACER_CRANK.get().defaultBlockState());
        ItemStack chalk = site.chalk;
        site.use(chalk, crank, Direction.UP, false);
        helper.assertTrue(site.anchor.drawing().isEmpty(), "a crank alone draws nothing");

        // To the east one at the edge, and to the north one in the middle that another one pushes.
        level.setBlockAndUpdate(crank.east(), plate(8));
        level.setBlockAndUpdate(crank.north(), plate(0));
        level.setBlockAndUpdate(crank.north(2), plate(3));
        site.hand(crank.north(2), Direction.UP, false);
        helper.assertTrue(Tracer.read(level, crank).text().equals("both n=p0,p4 e=p8"), "a touch moves the roller: " + Tracer.read(level, crank).text());
        helper.assertTrue(Tracer.crank(level, crank.north(2)).equals(Optional.of(crank)) && Tracer.anchor(level, crank).equals(Optional.of(site.anchor)), "the last piece knows its crank, and that its Anchor");

        site.use(chalk, crank, Direction.UP, true);
        helper.assertTrue(site.anchor.drawing().strokes().size() == 1 && site.anchor.drawing().strokes().getFirst().guide() && chalk.getCount() == 64, "a guide is free");
        site.use(chalk, crank, Direction.UP, false);
        Stroke first = site.anchor.drawing().strokes().getLast();
        helper.assertTrue(first instanceof Stroke.Bend bend && bend.curve().text().equals("traced both n=p0,p4 e=p8") && !first.guide(), "the curve remembers its pieces: " + site.anchor.drawing());
        helper.assertTrue(site.spent() == first.chalk() && first.chalk() > 16, "a block of chalk for each block: " + site.spent());
        helper.assertTrue(!Experiments.has(site.player, Helpers.MOTION), "one curve alone teaches nothing");
        RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(site.center, site.anchor.getBlockState());
        loaded.loadWithComponents(site.anchor.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(loaded.drawing().equals(site.anchor.drawing()), "saved with the world: " + loaded.drawing());

        // The same pieces with one of them elsewhere.
        site.anchor.setDrawing(ChalkDrawing.EMPTY);
        site.hand(crank.north(2), Direction.UP, true);
        site.hand(crank.north(2), Direction.UP, true);
        site.use(chalk, crank, Direction.UP, false);
        helper.assertTrue(site.anchor.drawing().strokes().size() == 1 && Experiments.has(site.player, Helpers.MOTION), "two curves with one notch between them teach: " + site.anchor.drawing());

        // A wheel instead, and a crank that only goes ahead.
        site.anchor.setDrawing(ChalkDrawing.EMPTY);
        level.setBlockAndUpdate(crank.north(), ModBlocks.HOLE_WHEEL.get().defaultBlockState().setValue(HoleWheelBlock.HOLE, 2));
        site.hand(crank.north(), Direction.EAST, false);
        site.hand(crank.north(), Direction.UP, false);
        site.hand(crank, Direction.UP, true);
        level.setBlockAndUpdate(crank.above(), plate(1));
        helper.assertTrue(Tracer.read(level, crank).text().equals("ahead n=w3e,p2 e=p8 u=p1"), "a side turns the hole to there: " + Tracer.read(level, crank).text());
        site.hand(crank, Direction.UP, false);
        level.removeBlock(crank.above(), false);

        // Nothing is drawn under the machine itself.
        level.setBlockAndUpdate(crank.offset(0, 0, -9).east(4), ModBlocks.TRACER_CRANK.get().defaultBlockState());
        level.setBlockAndUpdate(crank.north(), plate(0));
        level.setBlockAndUpdate(crank.north(2), plate(0));
        int before = site.spent();
        site.use(chalk, crank, Direction.UP, false);
        helper.assertTrue(site.anchor.drawing().isEmpty() && site.spent() == before, "a crank stands in the way: " + site.anchor.drawing());
        site.finish();
    }

    /** String and a cut edge, and what becomes of them. */
    @GameTest(template = "empty", batch = BATCH + 2)
    public static void stringAndACipherChangeAPlate(GameTestHelper helper) {
        Site site = new Site(helper);
        ServerLevel level = site.level;
        BlockPos plate = site.center.offset(0, 0, 9);
        level.setBlockAndUpdate(plate, plate(2));
        ItemStack string = new ItemStack(Items.STRING, 3);
        site.use(string, plate, Direction.UP, false);
        helper.assertTrue(string.getCount() == 2 && level.getBlockState(plate).getValue(RollerPlateBlock.TIED), "string ties it");
        site.use(string, plate, Direction.UP, false);
        helper.assertTrue(string.getCount() == 2 && !level.getBlockState(plate).getValue(RollerPlateBlock.TIED) && site.dropped(Items.STRING) == 1, "and comes back");
        site.use(string, plate, Direction.UP, false);

        // Each number times whoever is near, and that is one pig.
        ChalkFunction count = new ChalkFunction(List.of(new Phrase(Phrase.Kind.MEASURE, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.CREATURES, 0), new Phrase.Answer.Symbol(Sign.COUNT, 0),
                new Phrase.Answer.Usual(), new Phrase.Answer.Usual(), new Phrase.Answer.Usual()), Sign.SIGNAL)), List.of(), 6.0D, 0.0D, Optional.empty());
        List<Gap> times = Gap.of(count).stream().filter(gap -> gap.question() == Phrase.Question.TIMES).toList();
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(plate.getX() + 1.5D, plate.getY(), plate.getZ() + 0.5D);
        level.addFreshEntity(pig);
        site.player.moveTo(site.center.getX() + 0.5D, site.center.getY(), site.center.getZ() - 8.0D);
        ItemStack closed = CipherSheets.sheet(new Cipher("closed", "Outra", "Ada", CipherPixels.parse(Lessons.ARROW).result(), List.of(), count), false).orElseThrow();
        site.use(closed, plate, Direction.UP, false);
        helper.assertTrue(!level.getBlockState(plate).getValue(RollerPlateBlock.CUT), "one that takes no number cuts nothing");
        ItemStack open = CipherSheets.sheet(new Cipher("open", "Contar", "Ada", CipherPixels.parse(Lessons.FORK).result(), times, count), false).orElseThrow();
        site.use(open, plate, Direction.UP, false);
        Machine.Piece piece = ((RollerPlateBlock) ModBlocks.ROLLER_PLATE.get()).piece(level, plate, level.getBlockState(plate)).orElseThrow();
        helper.assertTrue(piece.equals(new Machine.Cam(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8))) && open.getCount() == 1 && site.dropped(Items.STRING) == 2, "the answers are its edge: " + piece);
        BlockState state = level.getBlockState(plate);
        RollerPlateBlockEntity loaded = new RollerPlateBlockEntity(plate, state);
        BlockEntity cut = level.getBlockEntity(plate);
        loaded.loadWithComponents(cut.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(loaded.edge().equals(Optional.of(piece)) && loaded.cipher().equals("Contar"), "saved with the world");
        site.hand(plate, Direction.UP, false);
        helper.assertTrue(level.getBlockState(plate).equals(plate(2)), "a hand makes it whole, with its roller where it was: " + level.getBlockState(plate));
        site.use(string, plate, Direction.UP, false);
        level.destroyBlock(plate, false);
        helper.assertTrue(site.dropped(Items.STRING) == 3, "a broken one gives the string back");
        pig.discard();
        site.finish();
    }

    /** It keeps what stands, draws it elsewhere for whoever has learned, and the server has the last word. */
    @GameTest(template = "empty", batch = BATCH + 3)
    public static void aPocketTracerWorksForWhoeverBuiltOne(GameTestHelper helper) {
        Site site = new Site(helper);
        ServerLevel level = site.level;
        BlockPos crank = site.center.offset(0, 0, 9);
        BlockPos floor = site.center.offset(3, -1, 3);
        ItemStack pocket = new ItemStack(ModItems.POCKET_TRACER.get());
        try {
            option().set(HelperRule.FREE);
            site.use(pocket, floor, Direction.UP, false);
            helper.assertTrue(site.anchor.drawing().isEmpty() && TracerItem.kept(pocket).isEmpty(), "an empty one draws nothing");
            level.setBlockAndUpdate(crank, ModBlocks.TRACER_CRANK.get().defaultBlockState());
            level.setBlockAndUpdate(crank.east(), plate(8));
            level.setBlockAndUpdate(crank.north(), ModBlocks.HOLE_WHEEL.get().defaultBlockState().setValue(HoleWheelBlock.HOLE, 3).setValue(HoleWheelBlock.SIDE, Direction.EAST));
            site.use(pocket, crank.north(), Direction.UP, false);
            String kept = "both n=w3e e=p8";
            helper.assertTrue(TracerItem.kept(pocket).map(Machine::text).equals(Optional.of(kept)), "it keeps the pieces: " + TracerItem.kept(pocket));
            level.removeBlock(crank, false);
            level.removeBlock(crank.east(), false);
            level.removeBlock(crank.north(), false);

            option().set(HelperRule.EARNED);
            site.use(pocket, floor, Direction.UP, false);
            helper.assertTrue(site.anchor.drawing().isEmpty() && site.spent() == 0, "not before the epiphany");
            Experiments.note(site.player, Machine.read(kept).orElseThrow());
            Experiments.note(site.player, Machine.read("both n=w5e e=p8").orElseThrow());
            option().set(HelperRule.NEVER);
            site.use(pocket, floor, Direction.UP, false);
            helper.assertTrue(Experiments.has(site.player, Helpers.MOTION) && site.anchor.drawing().isEmpty(), "and never where the server says so");
            option().set(HelperRule.EARNED);
            site.use(pocket, floor, Direction.UP, true);
            helper.assertTrue(site.anchor.drawing().strokes().size() == 1 && site.anchor.drawing().strokes().getFirst().guide() && site.spent() == 0, "a guide is free");
            site.use(pocket, floor, Direction.UP, false);
            helper.assertTrue(site.anchor.drawing().strokes().getLast() instanceof Stroke.Bend bend && bend.curve().text().equals("traced " + kept) && !bend.guide() && site.spent() == bend.chalk(), "the same curve, with chalk: " + site.anchor.drawing());

            // In the air it turns, and on the Anchor it opens the curve that is there.
            HeldButton.release(site.player);
            pocket.use(level, site.player, InteractionHand.MAIN_HAND);
            helper.assertTrue(TracerItem.kept(pocket).map(Machine::text).equals(Optional.of("both e=w3s s=p8")), "a quarter: " + TracerItem.kept(pocket));
            site.use(pocket, site.center, Direction.UP, true);
            helper.assertTrue(TracerItem.kept(pocket).map(Machine::text).equals(Optional.of(kept)), "opened: " + TracerItem.kept(pocket));
        } finally {
            option().set(HelperRule.USUAL);
            site.finish();
        }
    }

    /** A wave is a path, and a closed curve around the Anchor says how far. */
    @GameTest(template = "empty", batch = BATCH + 4, timeoutTicks = 1100)
    public static void aMagicFollowsATracedCurve(GameTestHelper helper) {
        Site site = new Site(helper);
        Curve wave = ((Stroke.Bend) Machine.read("both n=w3n,p1 e=p7").flatMap(machine -> machine.stroke(false, ChalkColor.WHITE, false)).orElseThrow()).curve();
        Spot from = wave.at(0.0D);
        Spot to = wave.at(1.0D);
        ChalkDrawing drawing = ChalkDrawing.EMPTY.curve(wave, false, ChalkColor.WHITE, false).drawing().circle(Spot.CENTER, new Spot(0.0D, -8.0D), false).drawing()
                .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing();
        Sign[] signs = {Sign.CREATURES, Sign.CHORD, Sign.IMPULSE};
        for (int i = 0; i < 3; i++) {
            drawing = drawing.mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 2.0D * i / 3.0D), signs[i], i == 2 ? 1 : 0)).drawing();
        }
        drawing = drawing.line(from, to, false).drawing().mark(new Mark(from, Sign.GAP, 0)).drawing().mark(new Mark(to, Sign.REFINE, 0)).drawing();
        site.anchor.setDrawing(drawing);
        helper.assertTrue(site.anchor.circle().found() && site.anchor.circle().phrases().getFirst().chord().map(chord -> chord.curve() != null && chord.curve().same(wave)).orElse(false), "the wave is the path: " + site.anchor.circle());
        Pig pig = EntityType.PIG.create(site.level);
        pig.goalSelector.removeAllGoals(goal -> true);
        Spot start = wave.trace().on(0.05D);
        pig.moveTo(site.center.getX() + 0.5D + start.x(), site.center.getY(), site.center.getZ() + 0.5D + start.z(), 0.0F, 0.0F);
        site.level.addFreshEntity(pig);
        ItemEntity offering = new ItemEntity(site.level, site.center.getX() + 0.5D, site.center.getY() + 1.0D, site.center.getZ() + 0.5D, new ItemStack(Items.AMETHYST_SHARD, 64), 0.0D, 0.0D, 0.0D);
        offering.setNeverPickUp();
        site.level.addFreshEntity(offering);
        double[] seen = {0.0D, 0.0D};
        for (int tick = 1; tick <= 1000; tick++) {
            int now = tick;
            helper.runAfterDelay(tick, () -> {
                offering.setItem(new ItemStack(Items.AMETHYST_SHARD, 64));
                if (now % 4 == 0) {
                    site.anchor.execute(site.level);
                }
                Spot at = new Spot(pig.getX() - site.center.getX() - 0.5D, pig.getZ() - site.center.getZ() - 0.5D);
                seen[0] = Math.max(seen[0], wave.trace().share(at));
                seen[1] = Math.max(seen[1], wave.trace().distanceTo(at));
            });
        }
        helper.runAfterDelay(1001, () -> {
            MathMod.LOGGER.info("A pig on a wave got to {} of it, {} blocks beside it at most", seen[0], seen[1]);
            helper.assertTrue(seen[0] > 0.9D && seen[1] < 1.0D, "from one end to the other: " + java.util.Arrays.toString(seen));
            pig.discard();
            offering.discard();
            site.finish();
        });
    }

    private static BlockState plate(int notch) {
        return ModBlocks.ROLLER_PLATE.get().defaultBlockState().setValue(RollerPlateBlock.NOTCH, notch + Machine.NOTCHES);
    }

    private static ModConfigSpec.EnumValue<HelperRule> option() {
        return MathModServerConfig.SPEC.getValues().get("helpers.helpersWork");
    }

    /** A floor with an Anchor in the middle, and somebody in survival with a stack of chalk. */
    private static final class Site {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final BlockPos center;
        private final RuneAnchorBlockEntity anchor;
        private final ServerPlayer player;
        /** What it holds to draw. */
        private final ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        private final int before;

        Site(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
            clear();
            BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, -1, RADIUS)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            level.setBlockAndUpdate(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
            player = RitualGameTests.player(helper, center);
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 5.5D);
            player.getInventory().clearContent();
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
            before = 2 * ChalkPurse.count(player, ModItems.CHALK.get());
        }

        /** Blocks of chalk that are gone, wherever they came from. */
        int spent() {
            ItemStack held = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, chalk);
            int left = ChalkPurse.count(player, ModItems.CHALK.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            return before - left;
        }

        /** As the game does it: first the item, then the block, and then the item on the block. */
        void use(ItemStack stack, BlockPos pos, Direction side, boolean sneaks) {
            HeldButton.release(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.setShiftKeyDown(sneaks);
            BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.5D, pos.getY() + (side == Direction.UP ? 1.0D : 0.25D), pos.getZ() + 0.5D), side, pos, false);
            player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
            player.setShiftKeyDown(false);
        }

        void hand(BlockPos pos, Direction side, boolean sneaks) {
            use(ItemStack.EMPTY, pos, side, sneaks);
        }

        int dropped(net.minecraft.world.item.Item item) {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(RADIUS + 2.0D)).stream().filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
        }

        private void clear() {
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 3, RADIUS))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }

        void finish() {
            player.discard();
            level.getServer().getPlayerList().remove(player);
            clear();
            level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(RADIUS + 2.0D)).forEach(ItemEntity::discard);
            helper.succeed();
        }
    }
}
