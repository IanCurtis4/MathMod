package com.mathmod.figure;

import com.mathmod.MathMod;
import com.mathmod.block.AccumulatorBlockEntity;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.cipher.FunctionCodec;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.ritual.RitualEffects;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Flight;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;

/** Circles with symbols around a real Anchor: what they do, who "I" is, what pays them and what keeps them silent. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CircleGameTests {
    private static final String KEY = "block.mathmod.rune_anchor.circle.";

    private CircleGameTests() {
    }

    @GameTest(template = "empty")
    public static void aCircleThrowsWhereItsFramePoints(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkDrawing drawing = signed(polygon(polygon(circle(4.5D), 6, 4.5D), 3, 3.0D), 3.0D, sign(Sign.CREATURES), sign(Sign.STEP), sign(Sign.IMPULSE, 8));
        RuneAnchorBlockEntity anchor = anchor(helper, 20, drawing);
        BlockPos center = anchor.getBlockPos();
        CirclePrice price = price(anchor);
        int shards = CirclePayment.amethyst(price);
        Pig inside = pig(level, center.offset(2, 0, 1));
        Pig outside = pig(level, center.offset(5, 0, 5));
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, shards - 1);

        ProgramExecutionResult poor = anchor.execute(level);
        helper.assertTrue(!poor.success() && poor.messageKey().equals(KEY + "missing_payment") && offering.getItem().getCount() == shards - 1
                && inside.getDeltaMovement().equals(Vec3.ZERO), "a circle that is not paid must take and do nothing: " + poor);
        ItemEntity more = drop(level, center, Items.AMETHYST_SHARD, 3);
        ProgramExecutionResult result = anchor.execute(level);
        Vec3 thrown = inside.getDeltaMovement();
        double angle = Math.toRadians(60.0D);
        helper.assertTrue(result.success() && result.messageKey().equals(KEY + "executed_amethyst")
                        && thrown.distanceTo(new Vec3(Math.sin(angle), 0.0D, -Math.cos(angle))) < 0.001D,
                "one step on a hexagon is 60 degrees from north: " + result + ", " + thrown);
        helper.assertTrue(outside.getDeltaMovement().equals(Vec3.ZERO), "a creature outside the circle must stay");
        helper.assertTrue(offering.getItem().getCount() + more.getItem().getCount() == 2, "the circle must take exactly its price");
        finish(helper, center, inside, outside, offering, more);
    }

    /** One in four: it is paid each time, and lots are drawn at that moment. Then one of two figures, and never both. */
    @GameTest(template = "empty")
    public static void luckIsPaidAndDrawnWhenItActs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkDrawing sure = signed(polygon(circle(5.0D), 3, 3.0D), 3.0D, sign(Sign.CREATURES), sign(Sign.UP), sign(Sign.IMPULSE, 8));
        Spot one = new Spot(0.0D, -6.0D);
        Spot four = new Spot(6.0D, 0.0D);
        ChalkDrawing lucky = sure.line(one, four, false).drawing().mark(new Mark(one, Sign.LUCK, 1)).drawing().mark(new Mark(four, Sign.LUCK, 4)).drawing();
        RuneAnchorBlockEntity anchor = anchor(helper, 131, lucky);
        BlockPos center = anchor.getBlockPos();
        int shards = CirclePayment.amethyst(price(anchor));
        Pig pig = pig(level, center.offset(2, 0, 1));
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        int thrown = 0;
        for (int i = 0; i < 400; i++) {
            pig.setDeltaMovement(Vec3.ZERO);
            offering.getItem().setCount(64);
            ProgramExecutionResult result = anchor.execute(level);
            boolean flew = pig.getDeltaMovement().y > 0.1D;
            helper.assertTrue(result.success() && result.missed() != flew && offering.getItem().getCount() == 64 - shards, "it says what came out, and is paid: " + result);
            thrown += flew ? 1 : 0;
        }
        helper.assertTrue(thrown > 50 && thrown < 150, "about one in four of 400: " + thrown);
        offering.getItem().setCount(0);
        ProgramExecutionResult poor = anchor.execute(level);
        helper.assertTrue(!poor.success() && !poor.missed(), "without a payment nothing is drawn: " + poor);

        ChalkFunction up = ChalkFunction.of(sure).orElseThrow();
        ChalkFunction two = up.choices(ask(up, ChalkFunction.Ask.MORE)).stream().filter(choice -> choice.kind() == Phrase.Kind.KEEP).findFirst().orElseThrow().then();
        ChalkFunction either = two.choices(ask(two, ChalkFunction.Ask.CHOICE)).stream().filter(choice -> "5:3".equals(choice.matter())).findFirst().orElseThrow().then();
        helper.assertTrue(FunctionCodec.CODEC.encodeStart(NbtOps.INSTANCE, either).flatMap(tag -> FunctionCodec.CODEC.parse(NbtOps.INSTANCE, tag)).getOrThrow().equals(either), "a Cipher keeps its Luck");
        anchor.setDrawing(either.drawing());
        ItemEntity more = drop(level, center, Items.AMETHYST_SHARD, 64);
        int first = 0;
        for (int i = 0; i < 400; i++) {
            pig.setDeltaMovement(Vec3.ZERO);
            pig.removeAllEffects();
            more.getItem().setCount(64);
            ProgramExecutionResult result = anchor.execute(level);
            boolean flew = pig.getDeltaMovement().y > 0.1D;
            helper.assertTrue(result.success() && !result.missed() && flew == pig.getActiveEffects().isEmpty(), "one of them, and never both: " + result);
            first += flew ? 1 : 0;
        }
        helper.assertTrue(first > 190 && first < 310, "about five in eight of 400: " + first);
        finish(helper, center, pig, offering, more);
    }

    private static ChalkFunction.Slot ask(ChalkFunction function, ChalkFunction.Ask ask) {
        return function.slots().stream().filter(slot -> slot.ask() == ask).findFirst().orElseThrow();
    }

    /** The screen says who would go where, and then they go there. To know it costs nothing. */
    @GameTest(template = "empty")
    public static void theEffectIsForeseen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkDrawing sideways = signed(polygon(polygon(circle(4.5D), 6, 4.5D), 3, 3.0D), 3.0D, sign(Sign.CREATURES), sign(Sign.STEP), sign(Sign.IMPULSE, 8));
        ChalkDrawing up = signed(polygon(circle(4.5D), 3, 3.0D), 3.0D, sign(Sign.CREATURES), sign(Sign.UP), sign(Sign.IMPULSE, 6));
        RuneAnchorBlockEntity anchor = anchor(helper, 104, sideways);
        BlockPos center = anchor.getBlockPos();
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        Pig pig = pig(level, center.offset(-2, 0, 1));
        ServerPlayer player = player(helper, center);
        pig.setNoAi(false);
        pig.goalSelector.removeAllGoals(goal -> true);
        try {
            for (ChalkDrawing drawing : List.of(sideways, up)) {
                anchor.setDrawing(drawing);
                pig.moveTo(center.getX() - 1.5D, center.getY(), center.getZ() + 1.5D);
                pig.setDeltaMovement(Vec3.ZERO);
                ticks(pig, 5);
                Vec3 before = pig.position();
                Effect effect = RitualEffects.of(player, anchor);
                helper.assertTrue(effect.act() == Effect.Act.PUSH && effect.until() == 4.5D && effect.note().isEmpty(), "a push as far as its circle: " + effect);
                helper.assertTrue(offering.getItem().getCount() == 64 && pig.position().equals(before) && pig.getDeltaMovement().horizontalDistance() < 0.001D,
                        "to look at it does nothing");
                helper.assertTrue(body(effect, player).why() == Effect.Why.NO_PLAYERS && body(effect, player).push().equals(Vec3.ZERO), "a player is no creature here: " + effect);
                List<Vec3> path = Flight.path(level, pig, body(effect, pig).push());
                double highest = path.stream().mapToDouble(Vec3::y).max().orElseThrow();
                helper.assertTrue(anchor.execute(level, player).success(), "the circle must work");
                double rose = before.y;
                for (int tick = 0; tick < 60; tick++) {
                    pig.tick();
                    rose = Math.max(rose, pig.getY());
                }
                helper.assertTrue(pig.position().distanceTo(path.getLast()) < 0.1D && Math.abs(rose - highest) < 0.1D && path.size() > 5
                                && (drawing == up ? rose > before.y + 1.0D : pig.position().distanceTo(before) > 1.5D),
                        "it must end where the screen says: " + before + " to " + pig.position() + ", said " + path.getLast() + ", up to " + rose + ", said " + highest);
                offering.getItem().setCount(64);
            }
            pig.discard();
            Effect nobody = RitualEffects.of(player, anchor);
            helper.assertTrue(nobody.note().isPresent() && nobody.bodies().stream().noneMatch(Effect.Body::counts), "without a target it says so: " + nobody);
        } finally {
            player.discard();
        }
        finish(helper, center, pig, offering);
    }

    private static void ticks(Entity entity, int count) {
        for (int i = 0; i < count; i++) {
            entity.tick();
        }
    }

    private static Effect.Body body(Effect effect, Entity entity) {
        return effect.bodies().stream().filter(body -> body.entity() == entity.getId()).findFirst().orElseThrow();
    }

    @GameTest(template = "empty")
    public static void iIsThePlayerWhoTouchesOrSteps(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 32, signed(polygon(ChalkDrawing.EMPTY, 3, 3.0D), 3.0D, sign(Sign.SELF), sign(Sign.UP), sign(Sign.IMPULSE, 4)));
        BlockPos center = anchor.getBlockPos();
        BlockPos trigger = center.west();
        level.setBlockAndUpdate(trigger, ModBlocks.CHALK_GLYPH.get().defaultBlockState().setValue(ChalkGlyphBlock.TRIGGER, true));
        int shards = CirclePayment.amethyst(price(anchor));
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 2 * shards);
        ServerPlayer player = player(helper, center);

        ProgramExecutionResult nobody = anchor.execute(level);
        helper.assertTrue(!nobody.success() && nobody.messageKey().equals(KEY + "needs_player") && offering.getItem().getCount() == 2 * shards,
                "without a player there is no \"I\": " + nobody);
        ProgramExecutionResult touched = anchor.execute(level, player);
        helper.assertTrue(touched.success() && player.getDeltaMovement().distanceTo(new Vec3(0.0D, 0.75D, 0.0D)) < 0.001D
                        && offering.getItem().getCount() == shards,
                "four dots are half of the strongest push: " + touched + ", " + player.getDeltaMovement());

        player.setDeltaMovement(Vec3.ZERO);
        player.setGameMode(GameType.CREATIVE);
        helper.assertTrue(anchor.execute(level, player).success() && offering.getItem().getCount() == shards, "a player in creative mode pays nothing");
        player.setGameMode(GameType.SURVIVAL);
        player.setDeltaMovement(Vec3.ZERO);
        player.moveTo(trigger.getX() + 0.5D, trigger.getY(), trigger.getZ() + 0.5D);
        level.getBlockState(trigger).entityInside(level, trigger, player);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(anchor.refusal().isEmpty() && (offering.isRemoved() || offering.getItem().isEmpty()),
                    "a step on the trigger must work the circle on the player: " + anchor.refusal());
            finish(helper, center, offering);
        });
    }

    @GameTest(template = "empty")
    public static void theRemainderPaysExactly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkDrawing drawing = signed(polygon(ChalkDrawing.EMPTY, 4, 3.0D), 3.0D, sign(Sign.SELF), sign(Sign.SWIFTNESS), sign(Sign.AMOUNT, 8), sign(Sign.TIME, 3));
        RuneAnchorBlockEntity anchor = anchor(helper, 44, drawing);
        BlockPos center = anchor.getBlockPos();
        level.setBlockAndUpdate(center.east(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(center.east(2));
        ServerPlayer player = player(helper, center);
        int points = price(anchor).points();
        cistern.add(points - 1);
        helper.assertTrue(!anchor.execute(level, player).success() && cistern.amount() == points - 1, "part of the price must not be taken");
        cistern.add(6);
        ProgramExecutionResult result = anchor.execute(level, player);
        var swiftness = player.getEffect(MobEffects.MOVEMENT_SPEED);
        helper.assertTrue(result.success() && result.messageKey().equals(KEY + "executed_remainder") && cistern.amount() == 5,
                "a Cistern pays the exact points: " + result + ", left " + cistern.amount());
        helper.assertTrue(swiftness != null && swiftness.getAmplifier() == 1 && swiftness.getDuration() == 450,
                "eight dots are the second level and three are 22.5 seconds: " + swiftness);
        finish(helper, center);
    }

    @GameTest(template = "empty")
    public static void theMaterialsOfTheRunesLieNearby(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = anchor(helper, 56, signed(polygon(ChalkDrawing.EMPTY, 4, 3.0D), 3.0D, sign(Sign.SELF), sign(Sign.RESISTANCE), null, null));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        int shards = CirclePayment.amethyst(price(anchor));
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 2 * shards);
        ItemEntity salt = drop(level, center, ModItems.VITAL_SALT.get(), 2);
        ProgramExecutionResult missing = anchor.execute(level, player);
        helper.assertTrue(!missing.success() && missing.messageKey().equals(KEY + "missing_material")
                && offering.getItem().getCount() == 2 * shards && salt.getItem().getCount() == 2, "nothing may be taken without the catalyst: " + missing);

        ItemEntity matrix = drop(level, center, ModItems.HOMUNCULAR_MATRIX.get(), 1);
        ProgramExecutionResult result = anchor.execute(level, player);
        helper.assertTrue(result.success() && player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "resistance must work: " + result);
        helper.assertTrue(offering.getItem().getCount() == shards && salt.getItem().getCount() == 1 && matrix.getItem().getCount() == 1,
                "the salt is spent and the catalyst stays");

        matrix.discard();
        level.setBlockAndUpdate(center.east(3), ModBlocks.WITNESS_PEDESTAL.get().defaultBlockState());
        ((WitnessPedestalBlockEntity) level.getBlockEntity(center.east(3))).setItem(new ItemStack(ModItems.HOMUNCULAR_MATRIX.get()));
        ProgramExecutionResult again = anchor.execute(level, player);
        helper.assertTrue(!again.success() && offering.getItem().getCount() == shards && salt.getItem().getCount() == 1,
                "an effect that is still there must not be paid again: " + again);
        player.removeAllEffects();
        ProgramExecutionResult onPedestal = anchor.execute(level, player);
        helper.assertTrue(onPedestal.success() && ((WitnessPedestalBlockEntity) level.getBlockEntity(center.east(3))).item().getCount() == 1,
                "a catalyst on a pedestal must serve and stay: " + onPedestal);
        ((WitnessPedestalBlockEntity) level.getBlockEntity(center.east(3))).setItem(ItemStack.EMPTY);
        finish(helper, center, offering, salt, matrix);
    }

    @GameTest(template = "empty")
    public static void aDyedFigureTakesItsOwnMaterials(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkDrawing white = signed(polygon(polygon(circle(4.5D), 6, 4.5D), 3, 3.0D), 3.0D, sign(Sign.CREATURES), sign(Sign.STEP), sign(Sign.IMPULSE, 7));
        RuneAnchorBlockEntity anchor = anchor(helper, 92, white);
        BlockPos center = anchor.getBlockPos();
        Pig pig = pig(level, center.offset(2, 0, 1));
        CirclePrice price = price(anchor);
        int energy = price.quantities().get("energy");
        ItemEntity feathers = drop(level, center, Items.FEATHER, 64);
        ItemEntity pearls = drop(level, center, Items.ENDER_PEARL, 4);
        ItemEntity amethyst = drop(level, center, Items.AMETHYST_SHARD, 16);

        helper.assertTrue(price.points() == 21 && energy == 12, "the example of the manual: " + price);
        ProgramExecutionResult plain = anchor.execute(level);
        helper.assertTrue(plain.success() && amethyst.getItem().getCount() == 10 && feathers.getItem().getCount() == 64,
                "white chalk only takes amethyst: " + plain + ", left " + amethyst.getItem());

        anchor.setDrawing(white.figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.ENERGY).drawing());
        helper.assertTrue(price(anchor).points() == 21, "the colour must not change the price");
        ProgramExecutionResult dyed = anchor.execute(level);
        helper.assertTrue(dyed.success() && dyed.messageKey().equals(KEY + "executed_dyed_amethyst") && amethyst.getItem().getCount() == 7
                        && feathers.getItem().getCount() == 55 && pearls.getItem().getCount() == 4,
                "nine feathers must take the place of three amethyst, and pearls have another quantity: " + dyed + ", left " + amethyst.getItem()
                        + ", " + feathers.getItem());

        amethyst.discard();
        ProgramExecutionResult poor = anchor.execute(level);
        helper.assertTrue(!poor.success() && poor.messageArguments().equals(java.util.List.of(3, 9)) && feathers.getItem().getCount() == 55,
                "feathers alone must not be taken: " + poor);
        level.setBlockAndUpdate(center.east(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(center.east(2));
        cistern.add(10);
        ItemEntity draughts = drop(level, center, ModItems.MERCURIAL_DRAUGHT.get(), 2);
        ProgramExecutionResult exact = anchor.execute(level);
        helper.assertTrue(exact.success() && exact.messageKey().equals(KEY + "executed_dyed_remainder") && cistern.amount() == 1
                        && draughts.isRemoved() && feathers.getItem().getCount() == 51,
                "two draughts and four feathers are twelve points, and the Cistern pays the other nine: " + exact + ", left " + cistern.amount());
        finish(helper, center, pig, feathers, pearls, draughts);
    }

    /** The network of a place pays as the Accumulators beside the Anchor do, because both are batteries to it. */
    @GameTest(template = "empty")
    public static void aYellowFigureTakesSpark(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkDrawing jump = ChalkDrawing.EMPTY.figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, ChalkColor.ENERGY).drawing();
        RuneAnchorBlockEntity anchor = anchor(helper, 116, signed(jump, 3.0D, sign(Sign.SELF), sign(Sign.UP), sign(Sign.IMPULSE, 2)));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        helper.assertTrue(price(anchor).points() == 1 && price(anchor).dyed().equals(java.util.Map.of("energy", 1)), "a small jump is one energy: " + price(anchor));
        level.setBlockAndUpdate(center.east(4), ModBlocks.ACCUMULATOR.get().defaultBlockState());
        IEnergyStorage battery = ((AccumulatorBlockEntity) level.getBlockEntity(center.east(4))).energy();
        battery.receiveEnergy(63_999, false);
        ProgramExecutionResult poor = anchor.execute(level, player);
        helper.assertTrue(!poor.success() && battery.getEnergyStored() == 63_999, "it is one short, and nothing is taken: " + poor);
        battery.receiveEnergy(1, false);
        ProgramExecutionResult result = anchor.execute(level, player);
        helper.assertTrue(result.success() && result.messageKey().equals(KEY + "executed_dyed") && battery.getEnergyStored() == 0 && player.getDeltaMovement().y > 0.1D,
                "Spark alone must pay the jump: " + result + ", left " + battery.getEnergyStored());

        battery.receiveEnergy(500_000, false);
        ItemEntity feather = drop(level, center, Items.FEATHER, 1);
        helper.assertTrue(anchor.execute(level, player).success() && feather.isRemoved() && battery.getEnergyStored() == 500_000, "what lies there goes first");

        for (ChalkColor color : List.of(ChalkColor.WHITE, ChalkColor.VITALITY, ChalkColor.ENERGY)) {
            anchor.setDrawing(signed(ChalkDrawing.EMPTY.figure(new Shape(4, 1), Spot.CENTER, new Spot(0.0D, -3.0D), false, color).drawing(), 3.0D, sign(Sign.SELF), sign(Sign.HEAL), null, null));
            player.setHealth(4.0F);
            ProgramExecutionResult heals = anchor.execute(level, player);
            helper.assertTrue(!heals.success() && heals.messageKey().equals(KEY + "missing_payment") && battery.getEnergyStored() == 500_000, "life is no energy, in " + color + ": " + heals);
        }
        finish(helper, center);
    }

    @GameTest(template = "empty")
    public static void aMeasureBecomesASignal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkDrawing drawing = signed(polygon(circle(4.5D), 5, 3.0D), 3.0D, sign(Sign.CREATURES), sign(Sign.COUNT), null, null, sign(Sign.AMOUNT, 2))
                .mark(new Mark(Spot.CENTER, Sign.SIGNAL, 0)).drawing();
        RuneAnchorBlockEntity anchor = anchor(helper, 68, drawing);
        BlockPos center = anchor.getBlockPos();
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 8);
        Entity[] pigs = {pig(level, center.offset(1, 0, 1)), pig(level, center.offset(-2, 0, 1)), pig(level, center.offset(0, 0, -2))};
        ProgramExecutionResult result = anchor.execute(level);
        helper.assertTrue(result.success() && anchor.signalPower() == 6, "three creatures, twice: " + result + ", " + anchor.signalPower());
        for (Entity pig : pigs) {
            pig.discard();
        }
        finish(helper, center, offering);
    }

    @GameTest(template = "empty")
    public static void anInscribedTheoremSpeaksInsteadOfTheCircle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkDrawing drawing = signed(polygon(circle(4.5D), 3, 3.0D), 3.0D, sign(Sign.CREATURES), sign(Sign.UP), sign(Sign.TIME, 2));
        RuneAnchorBlockEntity anchor = anchor(helper, 80, drawing);
        BlockPos center = anchor.getBlockPos();
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 8);
        Pig pig = pig(level, center.offset(2, 0, 1));
        ProgramExecutionResult wrong = anchor.execute(level);
        helper.assertTrue(!wrong.success() && wrong.messageKey().equals(KEY + "wrong_sign") && wrong.messageArguments().size() == 2
                && offering.getItem().getCount() == 8, "time is no answer to how much a push is: " + wrong);
        Spot corner = Spot.CENTER.at(3.0D, Math.PI * 4.0D / 3.0D);
        helper.assertTrue(anchor.circle().trouble().spot().same(corner), "the refusal must name the corner: " + anchor.circle().trouble());

        anchor.setDrawing(drawing.mark(new Mark(corner, Sign.IMPULSE, 2)).drawing());
        helper.assertTrue(anchor.speaks() && anchor.circle().found(), "another symbol must be read at once: " + anchor.circle());
        helper.assertTrue(anchor.setProgram(AnchorProgramPreset.SACRIFICE_PULSE), "the pulse must be inscribed");
        ProgramExecutionResult theorem = anchor.execute(level);
        helper.assertTrue(theorem.success() && !theorem.messageKey().startsWith(KEY), "the theorem must be enacted: " + theorem);
        anchor.clearProgram();
        pig.setDeltaMovement(Vec3.ZERO);
        ProgramExecutionResult circle = anchor.execute(level);
        helper.assertTrue(circle.success() && pig.getDeltaMovement().distanceTo(new Vec3(0.0D, 0.25D, 0.0D)) < 0.001D,
                "without the theorem the circle must speak: " + circle + ", " + pig.getDeltaMovement());

        anchor.setDrawing(polygon(circle(4.5D), 3, 3.0D));
        helper.assertTrue(!anchor.speaks() && anchor.execute(level).messageKey().equals("block.mathmod.rune_anchor.empty"), "without symbols a drawing says nothing");
        finish(helper, center, pig, offering);
    }

    // ---- drawing

    private static ChalkDrawing circle(double radius) {
        return ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -radius), false).drawing();
    }

    private static ChalkDrawing polygon(ChalkDrawing drawing, int corners, double radius) {
        for (int side = 0; side < corners; side++) {
            drawing = drawing.line(Spot.CENTER.at(radius, Math.PI * 2.0D * side / corners),
                    Spot.CENTER.at(radius, Math.PI * 2.0D * (side + 1) / corners), false).drawing();
        }
        return drawing;
    }

    /** One symbol for each corner, clockwise from north. {@code null} leaves a corner empty. */
    private static ChalkDrawing signed(ChalkDrawing drawing, double radius, Mark... marks) {
        for (int i = 0; i < marks.length; i++) {
            if (marks[i] != null) {
                drawing = drawing.mark(new Mark(Spot.CENTER.at(radius, Math.PI * 2.0D * i / marks.length), marks[i].sign(), marks[i].dots())).drawing();
            }
        }
        return drawing;
    }

    private static Mark sign(Sign sign) {
        return sign(sign, 0);
    }

    private static Mark sign(Sign sign, int dots) {
        return new Mark(Spot.CENTER, sign, dots);
    }

    // ---- world

    private static CirclePrice price(RuneAnchorBlockEntity anchor) {
        CircleReading circle = anchor.circle();
        if (!circle.found()) {
            throw new IllegalStateException("The circle must be readable: " + circle);
        }
        return CirclePayment.price(circle);
    }

    /** An Anchor without a theorem, in the middle of its drawing on an 11 by 11 stone floor. */
    private static RuneAnchorBlockEntity anchor(GameTestHelper helper, int y, ChalkDrawing drawing) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, y, (origin.getZ() & ~15) + 8);
        clear(level, center);
        BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        level.setBlockAndUpdate(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
        anchor.setDrawing(drawing);
        return anchor;
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos center) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static Pig pig(ServerLevel level, BlockPos pos) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level.addFreshEntity(pig);
        return pig;
    }

    private static ItemEntity drop(ServerLevel level, BlockPos anchor, Item item, int count) {
        ItemEntity entity = new ItemEntity(level, anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D, new ItemStack(item, count), 0.0D, 0.0D, 0.0D);
        entity.setNeverPickUp();
        level.addFreshEntity(entity);
        return entity;
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, 1, 5))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void finish(GameTestHelper helper, BlockPos center, Entity... entities) {
        for (Entity entity : entities) {
            entity.discard();
        }
        clear(helper.getLevel(), center);
        helper.succeed();
    }
}
