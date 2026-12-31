package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.OverheadWords;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatShell;
import com.mathmod.great.Motion;
import com.mathmod.great.WardView;
import com.mathmod.great.WardView.State;
import com.mathmod.guide.Lessons;
import com.mathmod.knowledge.Experience;
import com.mathmod.knowledge.Experiments;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.knowledge.PlayerKnowledge;
import com.mathmod.library.Does;
import com.mathmod.library.Gives;
import com.mathmod.library.RitualLibrary;
import com.mathmod.network.RollErasePayload;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.PieceLinks;
import com.mathmod.scene.RitualScene;
import com.mathmod.scene.RitualScenes;
import com.mathmod.solid.Node;
import com.mathmod.solid.SolidForm;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.world.phys.Vec3;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The Roll that people sign, and the Ward that asks it who passes. Its shell is so large that each of these tests runs by itself. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatWardGameTests {
    private static final String BATCH = "great_ward";
    /** Clockwise from the north, closed. The shell has a radius of 5 x 20 = 100 blocks. */
    private static final GreatFigure FIGURE = new GreatFigure(new Shape(4, 1), new Cell(0, -20), Set.of(0, 1, 2, 3));
    private static final GreatProfile CIRCLE = new GreatProfile(true, 5);
    /** Five to each side on the floor and six high: a shell of a hundred blocks to each side. */
    private static final GreatProfile CONE = GreatProfile.aimedCorner(GreatProfile.aimedCorner(null, false, 0.0D, 1.0D, 10.0D, 5.0D, 0.0D, -10.0D, 40.0D).orElseThrow(),
            false, 0.0D, 1.0D, 10.0D, 0.0D, 6.0D, -10.0D, 40.0D).orElseThrow();
    private static final int HEIGHT = 260;
    private static final int WHO = 0;
    private static final int STATE = 1;
    private static final int LEVEL = 2;
    private static final int PAYS = 3;
    /** Half a turn and the growth, and then one beat. */
    private static final int FORMED = 155;
    private static final int BEAT = 25;

    private GreatWardGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1)
    public static void aRollIsSignedByHand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper);
        RuneAnchorBlockEntity roll = drawn(level, middle, drawing("roll"));
        ServerPlayer owner = RitualGameTests.player(helper, middle);
        ServerPlayer friend = RitualGameTests.player(helper, middle);
        try {
            helper.assertTrue(roll.isRoll() && roll.speaks() && roll.roll().isEmpty(), "a circle with the symbol is a Roll");
            said(helper, roll.execute(level, null), "roll.in_person");
            said(helper, roll.execute(level, FakePlayerFactory.getMinecraft(level)), "roll.in_person");
            said(helper, roll.execute(level, owner), "roll.signed_first");
            said(helper, roll.execute(level, owner), "roll.already");
            said(helper, roll.execute(level, friend), "roll.signed");
            helper.assertTrue(roll.roll().owns(owner.getUUID()) && roll.roll().has(friend.getUUID()), "both are on it: " + roll.roll());
            helper.assertTrue(RitualGameTests.reloaded(level, roll).roll().equals(roll.roll()), "it is saved");
            var entry = RitualLibrary.at(level, middle).orElseThrow();
            helper.assertTrue(entry.does() == Does.ROLL && entry.gives() == Gives.PEOPLE, "the library knows it: " + entry);

            helper.assertTrue(names(owner, middle) == 2L && names(friend, middle) == 0L, "only the owner is offered to erase names");
            helper.assertTrue(!RollErasePayload.erase(friend, middle, owner.getUUID()) && !RollErasePayload.erase(friend, middle, friend.getUUID()), "and nobody else can");
            helper.assertTrue(RollErasePayload.erase(owner, middle, friend.getUUID()) && !roll.roll().has(friend.getUUID()), "the owner can");
            owner.moveTo(middle.getX() + 60.5D, middle.getY(), middle.getZ() + 0.5D);
            helper.assertTrue(!RollErasePayload.erase(owner, middle, owner.getUUID()), "but not from far away");

            roll.setDrawing(ChalkDrawing.EMPTY);
            helper.assertTrue(roll.roll().isEmpty() && !roll.isRoll(), "without chalk it says nobody");
            roll.setDrawing(drawing("roll"));
            helper.assertTrue(roll.roll().owns(owner.getUUID()), "and drawn again it still knows them");
        } finally {
            RitualGameTests.finish(level, middle, owner, friend);
        }
        helper.succeed();
    }

    /** One signed and is inside, the other did not and stands on the shell. */
    @GameTest(template = "empty", batch = BATCH + 2, timeoutTicks = 500)
    public static void aWardOfAHundredBlocksPushesOnItsShell(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper);
        ServerPlayer signed = RitualGameTests.player(helper, middle);
        ServerPlayer other = RitualGameTests.player(helper, middle);
        RuneAnchorBlockEntity anchor = figure(level, middle, signed);
        RuneAnchorBlockEntity roll = corner(level, middle, WHO, drawing("roll"));
        BlockPos store = GreatFigures.place(middle, FIGURE, PAYS);
        put(level, store, ModBlocks.REMAINDER_CISTERN.get());
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(store);

        said(helper, anchor.execute(level, signed), "ward.nobody_signed");
        roll.execute(level, signed);
        said(helper, anchor.execute(level, other), "ward.only_signed");
        said(helper, anchor.execute(level, signed), "ward.cistern_empty");
        cistern.add(3);
        said(helper, anchor.execute(level, signed), "ward.lit");
        helper.assertTrue(cistern.amount() == 2 && anchor.ward().paid() == 60 * 60 * 20 / 16, "sixteen for an hour, one at a time: " + cistern.amount() + ", " + anchor.ward().paid());
        helper.assertTrue(anchor.wardView().filter(view -> view.state() == State.FORMING && view.shell().reach() == 100.0D).isPresent(), "everybody is told: " + anchor.wardView());

        // Loads the place on the shell, twenty blocks away from the other one there.
        double side = Math.sqrt(100.0D * 100.0D - 20.0D * 20.0D);
        BlockPos east = middle.offset(100, 6, 0);
        hold(other, middle, side, 6.0D, 20.0D);
        // The players of a test load less of the world around them than those of a game.
        ticking(level, east, true);
        Mob[] mobs = new Mob[4];
        helper.runAfterDelay(FORMED, () -> {
            mobs[0] = mob(level, EntityType.ZOMBIE, east);
            mobs[1] = mob(level, EntityType.PIG, east.south(3));
            mobs[2] = mob(level, EntityType.ZOMBIE, middle.offset(90, 6, 0));
            mobs[3] = mob(level, EntityType.ZOMBIE, middle.offset(110, 6, 0));
            hold(other, middle, side, 6.0D, 20.0D);
        });
        helper.runAfterDelay(FORMED + BEAT, () -> {
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.WORKS && level.getBlockState(middle).getValue(RuneAnchorBlock.LIT), "it is in force: " + anchor.wardView());
            helper.assertTrue(mobs[0].getX() > east.getX() + 1.0D, "a zombie on the shell is pushed out: " + mobs[0].position() + ", " + mobs[0].getDeltaMovement());
            helper.assertTrue(still(mobs[1], east.south(3)), "a pig is not hostile: " + mobs[1].position());
            helper.assertTrue(still(mobs[2], middle.offset(90, 6, 0)) && still(mobs[3], middle.offset(110, 6, 0)), "only the shell works, not what is on either side of it");
            helper.assertTrue(other.getDeltaMovement().horizontalDistance() < 0.01D, "and nobody pushes a player: " + other.getDeltaMovement());
            helper.assertTrue(signed.hasEffect(MobEffects.DAMAGE_RESISTANCE) && !other.hasEffect(MobEffects.DAMAGE_RESISTANCE), "who signed gets the usual state");

            // As if redstone had lit it. The server says whether it may still give something to people.
            ModConfigSpec.EnumValue<PeopleRule> people = MathModServerConfig.SPEC.getValues().get("automatic_magic.automaticMagicOnPeople");
            CompoundTag lit = anchor.ward().save();
            helper.assertTrue(!lit.getBoolean("automatic"), "a hand lit it");
            lit.putBoolean("automatic", true);
            anchor.ward().load(lit);
            for (PeopleRule rule : PeopleRule.values()) {
                people.set(rule);
                signed.removeAllEffects();
                IntStream.range(0, 5).forEach(beat -> anchor.beat(level));
                boolean may = rule.allows(false, true);
                helper.assertTrue(signed.hasEffect(MobEffects.DAMAGE_RESISTANCE) == may && !other.hasEffect(MobEffects.DAMAGE_RESISTANCE), rule + " for a Ward: " + signed.getActiveEffects());
                helper.assertTrue(anchor.ward().describe(level, anchor).stream().anyMatch(line -> line.toString().contains("automatic.mathmod.ward")) != may, rule + " is told to who reads it");
            }
            people.set(PeopleRule.USUAL);
            lit = anchor.ward().save();
            lit.putBoolean("automatic", false);
            anchor.ward().load(lit);

            ModConfigSpec.BooleanValue option = MathModServerConfig.SPEC.getValues().get("great_rituals.wardPushesOutsiders");
            option.set(true);
            for (int tick = 0; tick < GreatWard.PUSH_TICKS; tick++) {
                level.getServer().getWorldData().overworldData().setGameTime(level.getGameTime() + 1L);
                anchor.ward().tick(level, middle);
            }
            option.set(false);
            helper.assertTrue(other.getDeltaMovement().horizontalDistance() > 0.4D && signed.getDeltaMovement().horizontalDistance() < 0.01D, "the server can let it push who did not sign: " + other.getDeltaMovement());
            other.setDeltaMovement(0.0D, 0.0D, 0.0D);

            RitualScene scene = RitualScenes.read(signed, middle).orElseThrow();
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            RitualScene.STREAM_CODEC.encode(buffer, scene);
            RitualScene told = RitualScene.STREAM_CODEC.decode(buffer);
            helper.assertTrue(told.gauges().equals(scene.gauges()) && told.gauges().stream().map(Gauge::kind).toList().equals(List.of(Gauge.Kind.SERVED, Gauge.Kind.REMAINDER)), "the screen shows how it goes: " + told.gauges());
            WardView view = anchor.wardView().orElseThrow();
            helper.assertTrue(WardView.load(view.save()).orElseThrow().equals(view), "the client is told the same");

            RuneAnchorBlockEntity loaded = RitualGameTests.reloaded(level, anchor);
            helper.assertTrue(loaded.ward().lit() && loaded.ward().paid() == anchor.ward().paid(), "it is lit after the world is loaded again");

            int paid = anchor.ward().paid();
            signed.moveTo(middle.getX() + 0.5D, middle.getY() - 150.0D, middle.getZ() + 0.5D);
            anchor.beat(level);
            anchor.beat(level);
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.RESTS && anchor.ward().paid() == paid, "with nobody inside it rests and costs nothing: " + anchor.wardView());
            home(signed, middle);

            // As if all that was paid for were over, and nobody filled the Cistern.
            cistern.take(2);
            CompoundTag late = anchor.ward().save();
            late.putInt("paid", 0);
            anchor.ward().load(late);
            anchor.beat(level);
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.UNPAID && !level.getBlockState(middle).getValue(RuneAnchorBlock.LIT), "without Remainder it waits in the dark: " + anchor.wardView());
            cistern.add(1);
            IntStream.range(0, 5).forEach(beat -> anchor.beat(level));
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.WORKS && cistern.amount() == 0, "and comes back by itself: " + anchor.wardView());

            roll.setDrawing(ChalkDrawing.EMPTY);
            anchor.beat(level);
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.BROKEN, "without the Roll it blinks: " + anchor.wardView());
            roll.setDrawing(drawing("roll"));
            anchor.beat(level);
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.WORKS, "and somebody repaired it: " + anchor.wardView());
            roll.setDrawing(ChalkDrawing.EMPTY);
            IntStream.range(0, Ranges.WARD_PATIENCE.ticks() / CorrespondenceRitual.BEAT).forEach(beat -> anchor.beat(level));
            helper.assertTrue(anchor.ward().lit(), "it waits for half a minute");
            anchor.beat(level);
            helper.assertTrue(!anchor.ward().lit() && anchor.wardView().isEmpty(), "and then goes out");
            ticking(level, east, false);
            clear(level, middle, mobs, signed, other);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH + 3, timeoutTicks = 500)
    public static void theCornersOfAWardSayWhatItDoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper);
        ServerPlayer signed = RitualGameTests.player(helper, middle);
        RuneAnchorBlockEntity anchor = figure(level, middle, signed);
        corner(level, middle, WHO, drawing("roll")).execute(level, signed);
        RuneAnchorBlockEntity state = corner(level, middle, STATE, drawing("jump"));
        said(helper, anchor.execute(level, signed), "ward.pushes_self");
        state.setDrawing(drawing("carry"));
        said(helper, anchor.execute(level, signed), "ward.no_creatures");
        state.setDrawing(drawing("state"));
        said(helper, anchor.execute(level, signed), "ward.no_payment");
        // It counts what is hostile, and there is nothing yet.
        RuneAnchorBlockEntity level0 = corner(level, middle, LEVEL, drawing("measure"));
        // A network has no hand that could sign, but it may light what is ready. It pays as everybody.
        said(helper, anchor.execute(level, null), "ward.no_payment");
        signed.getAbilities().instabuild = true;
        said(helper, anchor.execute(level, signed), "ward.lit");
        signed.getAbilities().instabuild = false;
        helper.runAfterDelay(FORMED + BEAT, () -> {
            helper.assertTrue(anchor.ward().paid() == 0 && anchor.wardView().orElseThrow().state() == State.RESTS, "at level 0 it rests, and in creative mode it is free: " + anchor.wardView());
            put(level, level0.getBlockPos(), Blocks.AIR);
            anchor.beat(level);
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.WORKS, "an empty corner has the usual level: " + anchor.wardView());
            BlockPos sung = GreatFigures.place(middle, FIGURE, LEVEL);
            RuneAnchorBlockEntity choir = RitualGameTests.built(level, sung, HarmonicChoirGameTests.manual("pt_br"), HarmonicChoirGameTests.wave(Sign.CREATURES));
            HarmonicChoirGameTests.tune(level, sung, 0, 7, 4, 12);
            choir.beat(level);
            anchor.beat(level);
            helper.assertTrue(choir.choir().gain() > 1.0D && anchor.wardView().orElseThrow().state() == State.WORKS && anchor.ward().describe(level, anchor).stream()
                    .anyMatch(line -> line.getContents() instanceof TranslatableContents said && said.getKey().equals("great.mathmod.ward.gain")), "a choir there makes the push stronger: " + choir.choir().gain());
            put(level, sung, Blocks.AIR);
            Sign kept = state.circle().phrases().getFirst().state();
            helper.assertTrue(!signed.getActiveEffects().isEmpty(), "who signed gets what the corner keeps: " + kept);

            // A network beside the corner counts for the list on it: what is missing most is the level.
            BlockPos center = sung.east(11);
            RuneAnchorBlockEntity network = RitualGameTests.built(level, center, StructureGameTests.sample("rituals/network_center", "en_us", 0), drawing("center"));
            RitualGameTests.hold(level, center, Items.QUARTZ);
            level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
            Container barrel = (Container) level.getBlockEntity(center.below());
            barrel.setItem(0, new ItemStack(Items.RAW_IRON, 64));
            barrel.setItem(1, new ItemStack(Items.RAW_COPPER, 64));
            barrel.setItem(2, new ItemStack(Items.RAW_GOLD, 24));
            corner(level, middle, LEVEL, drawing("list"));
            helper.assertTrue(network.execute(level).success(), "the network is lit");
            network.center().beat(level, center, network.network());
            anchor.beat(level);
            helper.assertTrue(level(anchor) == 5 && anchor.wardView().orElseThrow().state() == State.WORKS, "three of eight parts of gold are there, so the level is 5: " + level(anchor));
            barrel.setItem(2, new ItemStack(Items.RAW_GOLD, 64));
            network.center().beat(level, center, network.network());
            anchor.beat(level);
            helper.assertTrue(level(anchor) == 0 && anchor.wardView().orElseThrow().state() == State.RESTS, "with nothing missing it rests: " + level(anchor));
            Clearable.tryClear(barrel);
            put(level, sung, Blocks.AIR);
            put(level, center, Blocks.AIR);
            anchor.beat(level);

            put(level, GreatArcs.place(middle, CIRCLE, new GreatProfile.Cell(0, 11)), Blocks.AIR);
            anchor.beat(level);
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.BROKEN, "an arc with a hole is broken: " + anchor.wardView());
            said(helper, anchor.execute(level, signed), "ward.put_out");
            helper.assertTrue(!anchor.ward().lit(), "but it can be put out");
            clear(level, middle, new Mob[0], signed);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH + 21, timeoutTicks = 500)
    public static void aWardTurnedOffPushesNobody(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper);
        ServerPlayer signed = RitualGameTests.player(helper, middle);
        RuneAnchorBlockEntity anchor = figure(level, middle, signed);
        corner(level, middle, WHO, drawing("roll")).execute(level, signed);
        corner(level, middle, STATE, drawing("state"));
        BlockPos store = GreatFigures.place(middle, FIGURE, PAYS);
        put(level, store, ModBlocks.REMAINDER_CISTERN.get());
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(store);
        cistern.add(3);
        RitualGameTests.off(RitualSwitch.WARD, () -> {
            RitualGameTests.refused(helper, anchor, signed, RitualSwitch.WARD);
            helper.assertTrue(cistern.amount() == 3 && !anchor.ward().lit(), "it does not light and costs nothing");
        });
        said(helper, anchor.execute(level, signed), "ward.lit");
        helper.runAfterDelay(FORMED + BEAT, () -> {
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.WORKS && !signed.getActiveEffects().isEmpty(), "it works: " + anchor.wardView());
            signed.removeAllEffects();
            int paid = anchor.ward().paid();
            RitualGameTests.off(RitualSwitch.WARD, () -> {
                RitualGameTests.beats(level, anchor, 3);
                helper.assertTrue(anchor.ward().lit() && anchor.ward().paid() == paid && signed.getActiveEffects().isEmpty() && anchor.wardView().orElseThrow().state() == State.RESTS, "it rests, and no hour is used: " + anchor.wardView());
            });
            anchor.beat(level);
            helper.assertTrue(anchor.wardView().orElseThrow().state() == State.WORKS && !signed.getActiveEffects().isEmpty(), "and goes on: " + anchor.wardView());
            RitualGameTests.off(RitualSwitch.WARD, () -> said(helper, anchor.execute(level, signed), "ward.put_out"));
            clear(level, middle, new Mob[0], signed);
            helper.succeed();
        });
    }

    // ---- helpers

    private static void said(GameTestHelper helper, ProgramExecutionResult result, String key) {
        helper.assertTrue(result.messageKey().equals("great.mathmod." + key), "expected " + key + ", got " + result);
    }

    /** The level that it says it has, or -1. */
    private static int level(RuneAnchorBlockEntity anchor) {
        return anchor.ward().describe((ServerLevel) anchor.getLevel(), anchor).stream().map(Component::getContents).filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                .filter(line -> line.getKey().equals("great.mathmod.ward.level")).map(line -> (Integer) line.getArgs()[0]).findFirst().orElse(-1);
    }

    private static long names(ServerPlayer reader, BlockPos pos) {
        return RitualScenes.read(reader, pos).orElseThrow().words().stream().filter(line -> PieceLinks.signature(line).isPresent()).count();
    }

    static ChalkDrawing drawing(String lesson) {
        return Lessons.of(lesson).steps().getLast().after();
    }

    static BlockPos middle(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
    }

    static RuneAnchorBlockEntity drawn(ServerLevel level, BlockPos pos, ChalkDrawing drawing) {
        BlockPos.betweenClosed(pos.offset(-5, -1, -5), pos.offset(5, -1, 5)).forEach(floor -> put(level, floor, Blocks.STONE));
        put(level, pos, ModBlocks.RUNE_ANCHOR.get());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(pos);
        anchor.setDrawing(drawing);
        return anchor;
    }

    private static RuneAnchorBlockEntity corner(ServerLevel level, BlockPos middle, int corner, ChalkDrawing drawing) {
        return drawn(level, GreatFigures.place(middle, FIGURE, corner), drawing);
    }

    /** The same Ward with a smaller arc costs less than its reach says, and who compares sees that. */
    @GameTest(template = "empty", batch = BATCH + 25)
    public static void aWardOfTwoSizesTeachesWhatAShellIs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper);
        ServerPlayer signed = RitualGameTests.player(helper, middle);
        KnowledgeService.replace(signed, PlayerKnowledge.empty());
        RuneAnchorBlockEntity anchor = figure(level, middle, signed, CIRCLE);
        RuneAnchorBlockEntity roll = corner(level, middle, WHO, drawing("roll"));
        BlockPos store = GreatFigures.place(middle, FIGURE, PAYS);
        put(level, store, ModBlocks.REMAINDER_CISTERN.get());
        ((RemainderCisternBlockEntity) level.getBlockEntity(store)).add(6);
        roll.execute(level, signed);
        said(helper, anchor.execute(level, signed), "ward.lit");
        said(helper, anchor.execute(level, signed), "ward.put_out");
        CIRCLE.cells().forEach(cell -> put(level, GreatArcs.place(middle, CIRCLE, cell), Blocks.AIR));
        anchor = figure(level, middle, signed, new GreatProfile(true, 4));
        said(helper, anchor.execute(level, signed), "ward.lit");
        Experience.Note note = signed.getData(ModAttachments.NOTEBOOK).notes().get("mathmod:shell");
        helper.assertTrue(Experiments.has(signed, "shell") && note.from().equals("100") && note.to().equals("80") && note.before().equals("16.0") && note.after().equals("10.2"), "a fifth less reach, a third less price: " + signed.getData(ModAttachments.NOTEBOOK));
        RitualGameTests.finish(level, middle, signed);
        helper.succeed();
    }

    /** What is under the slope is inside, and what is beside it at the same distance from the middle is not. */
    @GameTest(template = "empty", batch = BATCH + 24, timeoutTicks = 500)
    public static void aWardInTheShapeOfACone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper);
        ServerPlayer signed = RitualGameTests.player(helper, middle);
        ServerPlayer other = RitualGameTests.player(helper, middle);
        RuneAnchorBlockEntity anchor = figure(level, middle, signed, CONE);
        helper.assertTrue(anchor.profile().orElseThrow().drawn() == GreatProfile.Drawn.ALL && RitualGameTests.reloaded(level, anchor).profile().equals(anchor.profile()), "the cone stands and is saved: " + anchor.profile());
        RuneAnchorBlockEntity roll = corner(level, middle, WHO, drawing("roll"));
        BlockPos store = GreatFigures.place(middle, FIGURE, PAYS);
        put(level, store, ModBlocks.REMAINDER_CISTERN.get());
        ((RemainderCisternBlockEntity) level.getBlockEntity(store)).add(3);
        roll.execute(level, signed);
        said(helper, anchor.execute(level, signed), "ward.lit");
        BlockPos east = middle.offset(98, 0, 0);
        hold(other, middle, 75.0D, 0.5D, 60.0D);
        ticking(level, east, true);
        Mob[] mobs = new Mob[3];
        helper.runAfterDelay(FORMED, () -> {
            mobs[0] = mob(level, EntityType.ZOMBIE, east);
            mobs[1] = mob(level, EntityType.ZOMBIE, middle.offset(98, 40, 0));
            mobs[2] = mob(level, EntityType.ZOMBIE, middle.offset(80, 0, 0));
        });
        helper.runAfterDelay(FORMED + BEAT, () -> {
            try {
                helper.assertTrue(anchor.wardView().filter(view -> view.state() == State.WORKS).isPresent(), "somebody of the Roll is inside: " + anchor.wardView());
                helper.assertTrue(mobs[0].getX() > east.getX() + 1.5D, "the wall pushes out: " + mobs[0].position());
                helper.assertTrue(Math.abs(mobs[1].getX() - middle.getX() - 98.5D) < 0.5D, "over the slope there is nothing, though a ball would be there: " + mobs[1].position());
                helper.assertTrue(Math.abs(mobs[2].getX() - middle.getX() - 80.5D) < 0.5D, "and nothing inside: " + mobs[2].position());
            } finally {
                for (Mob mob : mobs) {
                    mob.discard();
                }
                ticking(level, east, false);
                RitualGameTests.finish(level, middle, signed, other);
            }
            helper.succeed();
        });
    }

    /** A square in the air over the Ward. One of its nodes hangs over a circle that counts who is hostile. */
    @GameTest(template = "empty", batch = BATCH + 26, timeoutTicks = 700)
    public static void aWardGrowsWithWhatIsHostile(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper);
        ServerPlayer signed = RitualGameTests.player(helper, middle);
        RuneAnchorBlockEntity anchor = figure(level, middle, signed);
        corner(level, middle, WHO, drawing("roll")).execute(level, signed);
        BlockPos store = GreatFigures.place(middle, FIGURE, PAYS);
        put(level, store, ModBlocks.REMAINDER_CISTERN.get());
        ((RemainderCisternBlockEntity) level.getBlockEntity(store)).add(3);
        BlockPos eye = middle.offset(5, 0, -5);
        BlockPos.betweenClosed(eye.offset(-5, -1, -5), eye.offset(5, -1, 5)).forEach(pos -> put(level, pos.immutable(), Blocks.STONE));
        put(level, eye, ModBlocks.RUNE_ANCHOR.get());
        ChalkDrawing counts = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -4.0D), false).drawing().figure(new Shape(5, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.WHITE).drawing()
                .mark(new Mark(Spot.CENTER.at(3.0D, 0.0D), Sign.FOES, 0)).drawing().mark(new Mark(Spot.CENTER.at(3.0D, Math.PI * 0.4D), Sign.COUNT, 0)).drawing().mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing();
        ((RuneAnchorBlockEntity) level.getBlockEntity(eye)).setDrawing(counts);
        List<Node> nodes = List.of(new Node(-5, 14, -5), new Node(5, 14, -5), new Node(5, 14, 5), new Node(-5, 14, 5));
        List<Node> bars = IntStream.range(0, 4).boxed().flatMap(side -> Node.between(nodes.get(side), nodes.get((side + 1) % 4)).stream()).toList();
        nodes.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_NODE.get()));
        bars.forEach(node -> put(level, SolidPieces.place(middle, node), ModBlocks.CHALK_BAR.get()));
        helper.assertTrue(SolidPieces.fuse(level, anchor, new SolidForm(nodes, bars), signed), "the square stands");
        anchor.writeNode(nodes.get(0), new Mark(Spot.CENTER, Sign.PART_REACH, 0));
        anchor.writeNode(nodes.get(1), new Mark(Spot.CENTER, Sign.PLUMB, 0));
        anchor.writeNode(nodes.get(2), new Mark(Spot.CENTER, Sign.AMOUNT, 4));
        anchor.writeNode(nodes.get(3), new Mark(Spot.CENTER, Sign.TIME, 2));
        said(helper, anchor.execute(level, signed), "ward.lit");
        int whole = anchor.ward().paid();
        ticking(level, middle.offset(30, 0, 0), true);
        Mob[] mobs = new Mob[3];
        helper.runAfterDelay(FORMED, () -> {
            helper.assertTrue(Math.abs(anchor.ward().reach() - 12.5D) < 0.01D, "nobody hostile: an eighth of what is written: " + anchor.ward().reach() + ", " + anchor.sense().value() + anchor.share(level, Sign.PART_REACH) + anchor.overhead());
            helper.assertTrue(anchor.ward().paid() < whole && whole - anchor.ward().paid() <= 10, "and it hardly uses anything: " + whole + ", " + anchor.ward().paid());
            mobs[0] = mob(level, EntityType.ZOMBIE, eye.offset(1, 0, 1));
            mobs[1] = mob(level, EntityType.ZOMBIE, eye.offset(-1, 0, 1));
            // In the way of the shell.
            mobs[2] = mob(level, EntityType.ZOMBIE, middle.offset(30, 5, 0));
        });
        helper.runAfterDelay(FORMED + 160, () -> {
            try {
                helper.assertTrue(Math.abs(anchor.ward().reach() - 50.0D) < 0.5D, "two of four: half of what is written: " + anchor.ward().reach() + ", " + anchor.sense().value() + mobs[0].position());
                helper.assertTrue(anchor.wardView().filter(view -> Math.abs(view.shell().reach() - 50.0D) < 0.5D).isPresent(), "everybody is told");
                double away = mobs[2].position().distanceTo(Vec3.atCenterOf(middle));
                helper.assertTrue(away > 48.0D, "the shell took along what stood in its way: " + away);
                helper.assertTrue(mobs[0].isAlive() && mobs[0].position().distanceTo(eye.getCenter()) < 3.0D, "and not what was inside: " + mobs[0].position());
                String told = String.join(" ", OverheadWords.ward(level, anchor).stream().map(Component::toString).toList());
                helper.assertTrue(told.contains("reach.follows") && told.contains("heard_share"), "the Anchor tells it: " + told);
            } finally {
                ticking(level, middle.offset(30, 0, 0), false);
                anchor.undoSolid();
                Stream.concat(nodes.stream(), bars.stream()).forEach(node -> put(level, SolidPieces.place(middle, node), Blocks.AIR));
                clear(level, middle, mobs, signed);
            }
            helper.succeed();
        });
    }

    /** A tube that goes around and up. It pushes away from itself, so also toward the axis, and between two turns there is nothing. */
    @GameTest(template = "empty", batch = BATCH + 25, timeoutTicks = 700)
    public static void aWardThatGoesUpAsAHelix(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper);
        ServerPlayer signed = RitualGameTests.player(helper, middle);
        signed.setNoGravity(true);
        GreatProfile ring = GreatProfile.aimedRing(null, 0.0D, 1.0D, 10.0D, -5.0D, 2.0D, -10.0D, 40.0D).orElseThrow();
        GreatProfile tube = GreatProfile.aimedRing(ring, 0.0D, 1.0D, 10.0D, -6.0D, 2.0D, -10.0D, 40.0D).orElseThrow();
        RuneAnchorBlockEntity anchor = figure(level, middle, signed, tube, GreatProfile.Drawn.SECOND);
        helper.assertTrue(anchor.profile().orElseThrow().drawn() == GreatProfile.Drawn.SECOND, "one ring stands: " + anchor.profile());
        // The set square lies on the Anchor, and looks at the place four blocks over the ring.
        GreatChamberGameTests.use(signed, new ItemStack(ModItems.SET_SQUARE.get()), middle);
        for (int turn = 1; turn <= 2; turn++) {
            int now = turn;
            helper.runAfterDelay(now * 10L, () -> {
                GreatChamberGameTests.aimAndUse(signed, middle, 5.0D, 7.0D);
                helper.assertTrue(anchor.profile().orElseThrow().motion().equals(new Motion(now, 0, 4, 0)), "turn " + now + ": " + anchor.profile());
            });
        }
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(anchor.profile().orElseThrow().stands() && RitualGameTests.reloaded(level, anchor).profile().equals(anchor.profile()), "the blocks stay, and it is saved: " + anchor.profile());
            RuneAnchorBlockEntity roll = corner(level, middle, WHO, drawing("roll"));
            BlockPos store = GreatFigures.place(middle, FIGURE, PAYS);
            put(level, store, ModBlocks.REMAINDER_CISTERN.get());
            ((RemainderCisternBlockEntity) level.getBlockEntity(store)).add(16);
            roll.execute(level, signed);
            said(helper, anchor.execute(level, signed), "ward.lit");
        });
        long formed = 30L + GreatShell.of(tube.with(GreatProfile.Drawn.SECOND).moving(new Motion(2, 0, 4, 0)), FIGURE).forming() + 30L;
        Mob[] mobs = new Mob[2];
        double[] from = new double[2];
        helper.runAfterDelay(formed, () -> {
            GreatShell shell = anchor.wardView().orElseThrow().shell();
            double scale = shell.reach() / tube.radius();
            double tubeAt = 5.0D * scale;
            // A quarter of a turn from its start, to the south.
            double high = shell.along(0.0D, 0.25D, shell.reach())[1] + scale;
            hold(signed, middle, 0.0D, high, tubeAt);
            helper.assertTrue(shell.holds(0.0D, high, tubeAt), "it goes through there");
            BlockPos inner = BlockPos.containing(middle.getX() + 0.5D, middle.getY() + 0.5D + high, middle.getZ() + 0.5D + tubeAt - scale);
            ticking(level, inner, true);
            mobs[0] = mob(level, EntityType.ZOMBIE, inner);
            mobs[1] = mob(level, EntityType.ZOMBIE, inner.above((int) (2.0D * scale)));
            from[0] = mobs[0].getZ();
            from[1] = mobs[1].getZ();
        });
        // The beat that finds somebody inside can be the last tick of these, and then the push needs its own.
        helper.runAfterDelay(formed + 2L * BEAT, () -> {
            try {
                helper.assertTrue(anchor.wardView().filter(view -> view.state() == State.WORKS).isPresent(), "somebody of the Roll is in the tube: " + anchor.wardView());
                helper.assertTrue(mobs[0].getZ() < from[0] - 1.0D, "its inner side pushes toward the axis: " + from[0] + ", " + mobs[0].position());
                helper.assertTrue(Math.abs(mobs[1].getZ() - from[1]) < 0.5D, "between two turns there is nothing: " + mobs[1].position());
            } finally {
                for (Mob mob : mobs) {
                    mob.discard();
                }
                RitualGameTests.finish(level, middle, signed);
            }
            helper.succeed();
        });
    }

    /** The closed square with a whole arc over it, and nothing on its corners. */
    private static RuneAnchorBlockEntity figure(ServerLevel level, BlockPos middle, ServerPlayer player) {
        return figure(level, middle, player, CIRCLE);
    }

    private static RuneAnchorBlockEntity figure(ServerLevel level, BlockPos middle, ServerPlayer player, GreatProfile profile) {
        return figure(level, middle, player, profile, GreatProfile.Drawn.ALL);
    }

    private static RuneAnchorBlockEntity figure(ServerLevel level, BlockPos middle, ServerPlayer player, GreatProfile profile, GreatProfile.Drawn part) {
        IntStream.range(0, 4).forEach(side -> FIGURE.floor(side).forEach(cell -> put(level, middle.offset(cell.x(), -1, cell.z()), Blocks.STONE)));
        put(level, middle.below(), Blocks.STONE);
        put(level, middle, ModBlocks.RUNE_ANCHOR.get());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        anchor.setGreat(FIGURE);
        anchor.setProfile(profile);
        profile.cells().forEach(cell -> put(level, GreatArcs.place(middle, profile, cell), Blocks.STONE));
        GreatArcs.fuse(level, anchor, part, player);
        home(player, middle);
        return anchor;
    }

    /** On the floor beside the Anchor, where it does not fall. */
    static void home(ServerPlayer player, BlockPos middle) {
        player.setNoGravity(true);
        player.moveTo(middle.getX() + 0.5D, middle.getY() + 1.0D, middle.getZ() + 2.5D);
        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
    }

    static void hold(ServerPlayer player, BlockPos middle, double x, double y, double z) {
        player.setNoGravity(true);
        player.teleportTo(middle.getX() + 0.5D + x, middle.getY() + 0.5D + y, middle.getZ() + 0.5D + z);
        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
    }

    static Mob mob(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = type.create(level);
        mob.getAttribute(Attributes.GRAVITY).setBaseValue(0.0D);
        mob.setNoGravity(true);
        mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level.addFreshEntity(mob);
        mob.removeFreeWill();
        return mob;
    }

    private static void ticking(ServerLevel level, BlockPos pos, boolean on) {
        BlockPos.betweenClosedStream(pos.offset(-16, 0, -16), pos.offset(16, 0, 16)).map(ChunkPos::new).distinct().forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, on));
    }

    private static boolean still(Entity entity, BlockPos pos) {
        return entity.position().distanceTo(pos.getBottomCenter()) < 0.5D;
    }

    static void put(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    static void clear(ServerLevel level, BlockPos middle, Mob[] mobs, ServerPlayer... players) {
        for (Mob mob : mobs) {
            mob.discard();
        }
        put(level, middle, Blocks.AIR);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-26, -1, -26), middle.offset(26, 12, 26))) {
            if (!level.getBlockState(pos).isAir()) {
                put(level, pos, Blocks.AIR);
            }
        }
        for (ServerPlayer player : players) {
            player.setNoGravity(false);
            RitualGameTests.finish(level, middle, player);
        }
    }
}
