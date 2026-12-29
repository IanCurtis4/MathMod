package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.KeptCipher;
import com.mathmod.cipher.WrittenCipher;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatVerb;
import com.mathmod.item.CipherScribe;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.scene.RitualScene;
import com.mathmod.scene.RitualScenes;
import com.mathmod.tables.RitualSwitch;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/** A Cipher in the middle of a great figure. As large as a Ward, so each of these tests runs by itself. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatSpreadGameTests {
    private static final String BATCH = "great_spread";
    private static final GreatFigure TRIANGLE = new GreatFigure(new Shape(3, 1), new Cell(0, -20), Set.of(0, 1, 2));
    private static final GreatFigure SQUARE = new GreatFigure(new Shape(4, 1), new Cell(0, -20), Set.of(0, 1, 2, 3));
    private static final GreatProfile ARC = new GreatProfile(true, 3);

    private GreatSpreadGameTests() {
    }

    private static Cipher cipher(Kind kind, Answer... answers) {
        return new Cipher("spread", "Pulo", "Ada", Optional.empty(), List.of(),
                new ChalkFunction(List.of(new Phrase(kind, Spot.CENTER, List.of(answers), null)), List.of(), 0.0D, 0.0D, Optional.empty()));
    }

    private static Cipher jump() {
        return cipher(Kind.PUSH, new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.UP, 0), new Answer.Symbol(Sign.IMPULSE, 4));
    }

    private static RuneAnchorBlockEntity figure(ServerLevel level, BlockPos middle, GreatFigure figure, Cipher cipher, ServerPlayer player) {
        IntStream.range(0, figure.corners()).forEach(side -> figure.floor(side).forEach(cell -> GreatWardGameTests.put(level, middle.offset(cell.x(), -1, cell.z()), Blocks.STONE)));
        RuneAnchorBlockEntity anchor = GreatWardGameTests.drawn(level, middle, com.mathmod.drawing.ChalkDrawing.EMPTY);
        anchor.setCipher(new WrittenCipher(KeptCipher.of(cipher), false, false));
        anchor.setGreat(figure);
        anchor.setProfile(ARC);
        ARC.cells().forEach(cell -> GreatWardGameTests.put(level, GreatArcs.place(middle, ARC, cell), Blocks.STONE));
        GreatArcs.fuse(level, anchor, GreatProfile.Drawn.ALL, player);
        GreatWardGameTests.home(player, middle);
        // Other tests leave their players where they stood, and everybody inside counts here.
        return anchor;
    }

    private static void said(GameTestHelper helper, ProgramExecutionResult result, String key) {
        helper.assertTrue(result.messageKey().equals(key), "expected " + key + ", got " + result);
    }

    /** Other tests leave their players where they stood, and here everybody inside counts. */
    private static void alone(ServerLevel level) {
        level.players().forEach(player -> player.setPos(player.getX(), player.getY() + 200.0D, player.getZ()));
    }

    private static void still(ServerPlayer... players) {
        for (ServerPlayer player : players) {
            player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        }
    }

    /** The jump of one is a jump of everybody inside, until a Roll says who. */
    @GameTest(template = "empty", batch = BATCH + 1)
    public static void aJumpLiftsEverybodyInsideOfTheForm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = GreatWardGameTests.middle(helper);
        alone(level);
        ServerPlayer one = RitualGameTests.player(helper, middle);
        ServerPlayer two = RitualGameTests.player(helper, middle);
        ServerPlayer far = RitualGameTests.player(helper, middle);
        RuneAnchorBlockEntity anchor = figure(level, middle, TRIANGLE, jump(), one);
        Mob pig = GreatWardGameTests.mob(level, EntityType.PIG, middle.offset(5, 0, 5));
        ModConfigSpec.EnumValue<PeopleRule> people = MathModServerConfig.SPEC.getValues().get("automatic_magic.automaticMagicOnPeople");
        try {
            GreatWardGameTests.hold(two, middle, 30.0D, 1.0D, 10.0D);
            GreatWardGameTests.hold(far, middle, 70.0D, 1.0D, 0.0D);
            helper.assertTrue(anchor.isSpread() && !anchor.isDrill() && GreatFigures.read(level, middle, TRIANGLE).verb().equals(Optional.of(GreatVerb.SPREAD_PUSH)), "a Cipher makes no drill of a triangle");
            anchor.setCipher(null);
            helper.assertTrue(CipherScribe.obstacle(one, anchor, jump(), false).filter(CipherScribe.Obstacle.NO_CHALK::equals).isPresent(), "chalk writes one into the middle of a figure");
            anchor.setCipher(new WrittenCipher(KeptCipher.of(jump()), false, false));
            RuneAnchorBlockEntity loaded = RitualGameTests.reloaded(level, anchor);
            helper.assertTrue(loaded.isSpread() && loaded.great().equals(anchor.great()) && loaded.profile().equals(anchor.profile()), "all of it is saved");

            ProgramExecutionResult poor = anchor.execute(level, one);
            helper.assertTrue(!poor.success() && one.getDeltaMovement().y == 0.0D && two.getDeltaMovement().y == 0.0D, "nobody moves before it is paid: " + poor);
            anchor.offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 64));
            said(helper, anchor.rehearse(level, one), "errand.mathmod.act.would");
            helper.assertTrue(one.getDeltaMovement().y == 0.0D, "a look changes nothing");
            RitualGameTests.off(RitualSwitch.SPREAD, () -> RitualGameTests.refused(helper, anchor, one, RitualSwitch.SPREAD));
            said(helper, anchor.execute(level, one), "errand.mathmod.act.done");
            helper.assertTrue(one.getDeltaMovement().y > 0.3D && two.getDeltaMovement().y == one.getDeltaMovement().y, "both go up the same way: " + one.getDeltaMovement() + two.getDeltaMovement());
            helper.assertTrue(two.isIgnoringFallDamageFromCurrentImpulse(), "and land without harm");
            helper.assertTrue(far.getDeltaMovement().y == 0.0D && pig.getDeltaMovement().y == 0.0D, "not who is outside, nor a pig");
            int left = shards(anchor);
            helper.assertTrue(left < 64, "the place paid: " + left);

            RitualScene scene = RitualScenes.read(one, middle).orElseThrow();
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            RitualScene.STREAM_CODEC.encode(buffer, scene);
            RitualScene.Great told = RitualScene.STREAM_CODEC.decode(buffer).great().orElseThrow();
            helper.assertTrue(told.formula(List.of()).clauses().getFirst().kind().equals("great.spread_push"), "the screen knows what it is: " + told);

            // Whoever nobody asked is only reached when the server or a Roll lets it.
            double up = one.getDeltaMovement().y;
            still(one, two);
            said(helper, anchor.execute(level, null), "errand.mathmod.act.nobody_left");
            RuneAnchorBlockEntity roll = GreatWardGameTests.drawn(level, GreatFigures.place(middle, TRIANGLE, 0), GreatWardGameTests.drawing("roll"));
            said(helper, anchor.execute(level, one), "great.mathmod.ward.nobody_signed");
            roll.execute(level, two);
            said(helper, anchor.execute(level, null), "errand.mathmod.act.done");
            helper.assertTrue(one.getDeltaMovement().y == 0.0D && two.getDeltaMovement().y == up, "only who signed: " + one.getDeltaMovement() + two.getDeltaMovement());
            people.set(PeopleRule.NOBODY);
            still(one, two);
            said(helper, anchor.execute(level, null), "errand.mathmod.act.nobody_left");
            people.set(PeopleRule.USUAL);

            // The other two corners: along the ground, and a count that is 0.
            GreatWardGameTests.put(level, roll.getBlockPos(), Blocks.AIR);
            BlockPos second = GreatFigures.place(middle, TRIANGLE, 1);
            RuneAnchorBlockEntity way = GreatWardGameTests.drawn(level, second, com.mathmod.drawing.ChalkDrawing.EMPTY);
            one.setYRot(180.0F);
            one.setXRot(0.0F);
            still(one, two);
            way.setCipher(new WrittenCipher(KeptCipher.of(cipher(Kind.PUSH, new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.GAZE, 0), new Answer.Symbol(Sign.IMPULSE, 1))), false, false));
            said(helper, anchor.execute(level, one), "errand.mathmod.act.done");
            helper.assertTrue(Math.abs(one.getDeltaMovement().horizontalDistance() - up) < 0.01D && Math.abs(one.getDeltaMovement().y) < 0.01D && Math.abs(two.getDeltaMovement().horizontalDistance() - up) < 0.01D, "the corner changes the way and keeps how much: " + one.getDeltaMovement());
            way.setCipher(new WrittenCipher(KeptCipher.of(cipher(Kind.KEEP, new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.SWIFTNESS, 0), new Answer.Usual(), new Answer.Usual())), false, false));
            said(helper, anchor.execute(level, one), "great.mathmod.spread.needs_push");
            way.setCipher(null);
            way.setDrawing(GreatWardGameTests.drawing("measure"));
            said(helper, anchor.execute(level, one), "great.mathmod.spread.counts_nothing");
            GreatWardGameTests.put(level, second, Blocks.AIR);

            anchor.setCipher(null);
            helper.assertTrue(anchor.isDrill(), "without the Cipher it is a drill again");
        } finally {
            people.set(PeopleRule.USUAL);
            GreatWardGameTests.clear(level, middle, new Mob[]{pig}, one, two, far);
        }
        helper.succeed();
    }

    /** A square has the four questions of a state. */
    @GameTest(template = "empty", batch = BATCH + 2)
    public static void aStateIsSpreadByASquare(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = GreatWardGameTests.middle(helper);
        alone(level);
        ServerPlayer one = RitualGameTests.player(helper, middle);
        ServerPlayer two = RitualGameTests.player(helper, middle);
        RuneAnchorBlockEntity anchor = figure(level, middle, SQUARE,
                cipher(Kind.KEEP, new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.SWIFTNESS, 0), new Answer.Symbol(Sign.AMOUNT, 2), new Answer.Symbol(Sign.TIME, 2)), one);
        try {
            GreatWardGameTests.hold(two, middle, 30.0D, 1.0D, 10.0D);
            // Each state asks for its own material, which other tests pay.
            one.getAbilities().instabuild = true;
            anchor.offerings().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 64));
            said(helper, anchor.execute(level, one), "errand.mathmod.act.done");
            helper.assertTrue(one.hasEffect(MobEffects.MOVEMENT_SPEED) && two.hasEffect(MobEffects.MOVEMENT_SPEED), "both have it: " + two.getActiveEffects());
            helper.assertTrue(!anchor.ward().lit() && anchor.wardView().isEmpty(), "and it is no Ward");
            one.removeAllEffects();
            two.removeAllEffects();
            RuneAnchorBlockEntity kept = GreatWardGameTests.drawn(level, GreatFigures.place(middle, SQUARE, 1), com.mathmod.drawing.ChalkDrawing.EMPTY);
            kept.setCipher(new WrittenCipher(KeptCipher.of(cipher(Kind.KEEP, new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.INVISIBILITY, 0), new Answer.Usual(), new Answer.Usual())), false, false));
            ProgramExecutionResult other = anchor.execute(level, one);
            said(helper, other, "errand.mathmod.act.done");
            helper.assertTrue(two.hasEffect(MobEffects.INVISIBILITY) && !two.hasEffect(MobEffects.MOVEMENT_SPEED), "the corner names another state: " + one.getActiveEffects() + two.getActiveEffects() + other + two.position() + middle);
            anchor.setCipher(new WrittenCipher(KeptCipher.of(jump()), false, false));
            said(helper, anchor.execute(level, one), "great.mathmod.trouble.no_spread");
        } finally {
            GreatWardGameTests.clear(level, middle, new Mob[0], one, two);
        }
        helper.succeed();
    }

    private static int shards(RuneAnchorBlockEntity anchor) {
        return IntStream.range(0, anchor.offerings().getSlots()).mapToObj(anchor.offerings()::getStackInSlot).filter(stack -> stack.is(Items.AMETHYST_SHARD)).mapToInt(ItemStack::getCount).sum();
    }
}
