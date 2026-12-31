package com.mathmod.ritual;

import com.mathmod.item.CipherTalisman;
import com.mathmod.item.ChalkPurse;
import com.mathmod.tables.Prices;
import java.util.Optional;
import java.util.ArrayList;
import com.mathmod.drawing.Formula;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.Cipher;
import com.google.gson.JsonObject;
import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.library.RitualLibrary;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualEdits;
import com.mathmod.scene.RitualScene;
import com.mathmod.scene.RitualScenes;
import com.mathmod.solid.Node;
import com.mathmod.solid.SolidForm;
import com.mathmod.structure.Cell;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.structure.StructureScan;
import com.mathmod.structure.Symmetry;
import com.mathmod.tables.MagicTablesGameTests;
import com.mathmod.tables.RitualSwitch;
import io.netty.buffer.Unpooled;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;
import java.util.Map;

/** Altars of Correspondence around a real Anchor: what lights them, what they keep and pay, and what puts them out. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RitualGameTests {
    private static final String KEY = Ritual.CORRESPONDENCE.key();
    private static final String PAGE = "rituals/correspondence_altar";
    /** With this one, an altar reaches six blocks, so that no other test is inside. */
    private static final double OUTER = 1.5D;

    private RitualGameTests() {
    }

    @GameTest(template = "empty")
    public static void theAltarOfTheManualKeepsAStateInItsArea(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(manual("pt_br").equals(manual("en_us")), "the manual must show the same altar in both languages");
        // Away from the ground, where the players of other tests stand.
        RuneAnchorBlockEntity anchor = altar(level, helper, 86, square(Sign.SELF, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        try {
            ProgramExecutionResult refused = anchor.execute(level, player);
            helper.assertTrue(refused.messageKey().equals(KEY + "incomplete") && offering.getItem().getCount() == 64 && !player.hasEffect(MobEffects.MOVEMENT_SPEED),
                    "without witnesses nothing may happen or be spent: " + refused);
            helper.assertTrue(!shines(level, center), "an Anchor without a lit altar is dark");
            helper.assertTrue(said(level, anchor).equals(List.of("needs", "witnesses")), "only the witnesses are missing: " + said(level, anchor));

            hold(level, center, Items.QUARTZ);
            ProgramExecutionResult lit = anchor.execute(level, player);
            int shards = CirclePayment.amethyst(CirclePayment.price(anchor.circle()));
            helper.assertTrue(lit.success() && anchor.ritual().lit() && offering.getItem().getCount() == 64 - shards, "it must cost as much as the circle: " + lit);
            helper.assertTrue(shines(level, center) && level.getBlockEntity(center) == anchor, "the same Anchor shines");
            int paid = anchor.ritual().paid();
            helper.assertTrue(paid == new KeptCircle(anchor.circle()).period(), "a full payment: " + paid);
            beat(level, anchor);
            helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED) && anchor.ritual().paid() == paid - CorrespondenceRitual.BEAT, "one beat keeps the state and uses its time");

            player.removeAllEffects();
            player.moveTo(center.getX() + 7.5D, center.getY(), center.getZ() + 0.5D);
            beat(level, anchor);
            helper.assertTrue(!player.hasEffect(MobEffects.MOVEMENT_SPEED) && anchor.ritual().paid() == paid - CorrespondenceRitual.BEAT, "nobody inside: no state and no time used");

            helper.assertTrue(anchor.execute(level, player).messageKey().equals(KEY + "put_out_paid") && !anchor.ritual().lit() && !shines(level, center), "another touch puts it out");
            RuneAnchorBlockEntity loaded = reloaded(level, anchor);
            ProgramExecutionResult again = loaded.execute(level, player);
            helper.assertTrue(again.messageKey().equals(KEY + "lit_again") && offering.getItem().getCount() == 64 - shards, "time already paid is not paid twice: " + again);
            helper.assertTrue(reloaded(level, loaded).ritual().lit(), "it is still lit after the world is loaded again");
        } finally {
            finish(level, center, offering, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aLineOverAnAltarMakesItSmaller(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 122, square(Sign.SELF, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        Node one = new Node(-3, 6, 0);
        Node other = new Node(3, 6, 0);
        SolidForm line = new SolidForm(List.of(one, other), Node.between(one, other)).with(one, new Mark(Spot.CENTER, Sign.PART_REACH, 0)).with(other, new Mark(Spot.CENTER, Sign.AMOUNT, 4));
        try {
            hold(level, center, Items.QUARTZ);
            helper.assertTrue(anchor.execute(level, player).success(), "it must light");
            int shards = offering.getItem().getCount();
            player.moveTo(center.getX() + 5.0D, center.getY(), center.getZ() + 0.5D);
            beat(level, anchor);
            helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED), "the whole circle reaches 4 blocks and more");
            player.removeAllEffects();
            anchor.setSolid(line);
            int paid = anchor.ritual().paid();
            beat(level, anchor);
            helper.assertTrue(anchor.ritual().lit() && !player.hasEffect(MobEffects.MOVEMENT_SPEED) && anchor.ritual().paid() == paid, "half of it does not");
            player.moveTo(center.getX() + 2.5D, center.getY(), center.getZ() + 0.5D);
            beat(level, anchor);
            helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED) && anchor.ritual().paid() >= paid - CorrespondenceRitual.BEAT && anchor.ritual().paid() < paid, "nearer it does, for no more than before");
            helper.assertTrue(offering.getItem().getCount() == shards && reloaded(level, anchor).solid().equals(Optional.of(line)), "the symbols of the nodes are saved");
        } finally {
            anchor.setSolid(null);
            finish(level, center, offering, player);
        }
        helper.succeed();
    }

    /** The screen is told what is there and what is missing, and only players who are near are told. */
    @GameTest(template = "empty")
    public static void aSceneShowsWhatIsMissing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 146, square(Sign.SELF, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        try {
            hold(level, center, Items.QUARTZ);
            RitualScene whole = RitualScenes.read(player, center).orElseThrow();
            helper.assertTrue(whole.gaps().isEmpty() && whole.radius() > 0 && whole.drawing().equals(anchor.drawing()), "nothing is missing: " + whole.gaps());

            BlockPos gone = center.offset(4, 3, 4);
            BlockPos empty = center.offset(3, 0, 3);
            Block crystal = level.getBlockState(gone).getBlock();
            level.setBlock(gone, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            ((WitnessPedestalBlockEntity) level.getBlockEntity(empty)).setItem(ItemStack.EMPTY);
            RitualScene broken = RitualScenes.read(player, center).orElseThrow();
            helper.assertTrue(crystal == Blocks.AMETHYST_BLOCK && broken.gaps().contains(new RitualScene.Gap(gone, crystal, false)), "the missing block has its place: " + broken.gaps());
            helper.assertTrue(broken.gaps().contains(new RitualScene.Gap(empty, Blocks.AIR, true)), "and so has the empty pedestal: " + broken.gaps());
            helper.assertTrue(broken.words().size() > whole.words().size(), "and the words name it");

            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            RitualScene.STREAM_CODEC.encode(buffer, broken);
            RitualScene.STREAM_CODEC.encode(buffer, broken);
            RitualScene told = RitualScene.STREAM_CODEC.decode(buffer);
            helper.assertTrue(told.gaps().equals(broken.gaps()) && told.pos().equals(center) && told.radius() == broken.radius() && told.height() == broken.height(),
                    "the places reach the client: " + told);
            helper.assertTrue(told.words().stream().map(Component::getString).toList().equals(broken.words().stream().map(Component::getString).toList()),
                    "the words reach the client: " + told.words());
            helper.assertTrue(told.drawing().strokes().size() == anchor.drawing().strokes().size() && told.drawing().marks().size() == anchor.drawing().marks().size(),
                    "the drawing reaches the client: " + told.drawing());
            // The screen starts the writing again when the drawing is another one, so the same news must be equal.
            helper.assertTrue(RitualScene.STREAM_CODEC.decode(buffer).equals(told) && !buffer.isReadable(), "the same scene twice is the same");

            helper.assertTrue(RitualScenes.mayLook(player, center), "from nearby");
            player.moveTo(center.getX() + 80.5D, center.getY(), center.getZ() + 0.5D);
            helper.assertTrue(!RitualScenes.mayLook(player, center), "past the reach of the library only a board shows it");
        } finally {
            finish(level, center, player);
        }
        helper.succeed();
    }

    /** Dots change at once. Another symbol or circle waits as a guide, and the chalk makes it true. */
    @GameTest(template = "empty")
    public static void theScreenPlansAndTheChalkTraces(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 150, square(Sign.SELF, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ServerPlayer other = player(helper, center);
        try {
            anchor.setDrawing(anchor.drawing().mark(new Mark(corner(2), Sign.AMOUNT, 2)).drawing());
            RitualEdits.mark(player, center, new Mark(corner(2), Sign.AMOUNT, 6));
            helper.assertTrue(anchor.drawing().markAt(corner(2), Spot.SAME).orElseThrow().dots() == 6 && anchor.plan().isEmpty(), "dots are free");

            ChalkDrawing before = anchor.drawing();
            Mark resistance = new Mark(corner(1), Sign.RESISTANCE, 0);
            RitualEdits.mark(player, center, new Mark(corner(1), Sign.UP, 0));
            helper.assertTrue(anchor.plan().isEmpty(), "a direction is no state");
            RitualEdits.mark(player, center, resistance);
            helper.assertTrue(anchor.drawing().equals(before) && anchor.plan().marks().equals(List.of(resistance)), "the old drawing holds: " + anchor.plan());
            helper.assertTrue(reloaded(level, anchor).plan().equals(anchor.plan()), "the guide is saved: " + reloaded(level, anchor).plan());
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            RitualScene.STREAM_CODEC.encode(buffer, RitualScenes.read(player, center).orElseThrow());
            helper.assertTrue(RitualScene.STREAM_CODEC.decode(buffer).plan().equals(anchor.plan()), "and told to the client");
            RitualEdits.mark(player, center, new Mark(corner(1), Sign.SWIFTNESS, 0));
            helper.assertTrue(anchor.plan().isEmpty(), "the symbol that is there takes it back");

            RitualEdits.mark(player, center, resistance);
            int radius = 2;
            RitualEdits.reach(player, center, radius);
            helper.assertTrue(anchor.plan().circle().isPresent() && anchor.drawing().equals(before), "a new circle waits too: " + anchor.plan());

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 64));
            trace(player, center, corner(1));
            helper.assertTrue(anchor.circle().phrases().getFirst().state() == Sign.RESISTANCE && ChalkPurse.count(player, ModItems.CHALK.get()) == 64 * ChalkPurse.whole() - Prices.BLOCKS_PER_SYMBOL.count(), "traced for one symbol");
            // Two uses in the same tick would be one held button, so another player traces the circle.
            other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 64));
            trace(other, center, Spot.CENTER.at(radius, 0.7D));
            helper.assertTrue(Math.abs(anchor.circle().until() - radius) < Spot.SAME && anchor.plan().isEmpty(), "and the circle: " + anchor.circle().until());
            helper.assertTrue(ChalkPurse.count(other, ModItems.CHALK.get()) == 64 * ChalkPurse.whole() - (int) Math.ceil(2.0D * Math.PI * radius), "which costs what the compass asks");

            player.moveTo(center.getX() + 40.5D, center.getY(), center.getZ() + 0.5D);
            RitualEdits.mark(player, center, new Mark(corner(2), Sign.AMOUNT, 1));
            helper.assertTrue(anchor.drawing().markAt(corner(2), Spot.SAME).orElseThrow().dots() == 6, "nobody changes it from far away");
        } finally {
            finish(level, center, player, other);
        }
        helper.succeed();
    }

    /** The corners say who is served and how much is paid for, and the players around are told about it. */
    @GameTest(template = "empty")
    public static void aLitAltarSaysHowItGoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 151, square(Sign.CREATURES, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        hold(level, center, Items.QUARTZ);
        level.setBlockAndUpdate(center.below(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        Pig pig = pig(level, center.offset(2, 0, 0));
        try {
            helper.assertTrue(RitualGauges.of(level, anchor, true).isEmpty(), "a dark altar says nothing");
            ((RemainderCisternBlockEntity) level.getBlockEntity(center.below())).add(CirclePayment.price(anchor.circle()).points());
            helper.assertTrue(anchor.trigger(level, null), "it must light");
            int full = anchor.ritual().paid();
            beat(level, anchor);
            helper.assertTrue(Gauge.at(anchor.gauges(), corner(0)).filter(gauge -> gauge.kind() == Gauge.Kind.SERVED && gauge.value().equals("1")
                    && gauge.mood() == Mood.WORKS).isPresent(), "one pig is served: " + anchor.gauges());
            helper.assertTrue(Gauge.load(anchor.getUpdateTag(level.registryAccess()).getList("state", Tag.TAG_COMPOUND)).equals(anchor.gauges()), "the players around are told");
            pig.discard();
            beat(level, anchor);
            helper.assertTrue(Gauge.at(anchor.gauges(), corner(0)).filter(gauge -> gauge.value().equals("0") && gauge.mood() == Mood.WAITS).isPresent(),
                    "without anybody it waits: " + anchor.gauges());
            Pig other = pig(level, center.offset(2, 0, 0));
            for (int left = full; left > 0; left -= CorrespondenceRitual.BEAT) {
                beat(level, anchor);
            }
            other.discard();
            helper.assertTrue(Gauge.at(anchor.gauges(), corner(3)).filter(gauge -> gauge.part() == 0 && gauge.mood() == Mood.STOPPED).isPresent(),
                    "with nothing left it stops: " + anchor.gauges());
            Pig last = pig(level, center.offset(2, 0, 0));
            ServerPlayer viewer = player(helper, center.offset(-2, 0, 0));
            Effect effect = RitualEffects.of(viewer, anchor);
            helper.assertTrue(effect.act() == Effect.Act.KEEP && effect.until() == OUTER * KeptCircle.REACH && effect.bodies().size() == 2
                    && effect.bodies().stream().anyMatch(body -> body.entity() == last.getId() && body.counts() && body.states().equals(List.of(new Mark(Spot.CENTER, Sign.SWIFTNESS, 0))))
                    && effect.bodies().stream().anyMatch(body -> body.entity() == viewer.getId() && body.why() == Effect.Why.NO_PLAYERS), "who would get it: " + effect);
            last.discard();
            viewer.discard();
            anchor.execute(level);
            beat(level, anchor);
            helper.assertTrue(anchor.gauges().isEmpty(), "and dark again it says nothing");
        } finally {
            finish(level, center, pig);
        }
        helper.succeed();
    }

    /** Uses the chalk in the hand on a spot of the floor. */
    /** A Cipher on the corner of the level counts again at every beat. */
    @GameTest(template = "empty")
    public static void aCipherCountsAtEveryBeatOfAnAltar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkFunction count = new ChalkFunction(List.of(new Phrase(Phrase.Kind.MEASURE, Spot.CENTER, List.of(new Answer.Symbol(Sign.CREATURES, 0), new Answer.Symbol(Sign.COUNT, 0),
                new Answer.Usual(), new Answer.Usual(), new Answer.Usual()), Sign.SIGNAL)), List.of(), 5.0D, 0.0D, Optional.empty());
        Cipher cipher = new Cipher("count", "Contar", "", Optional.empty(), List.of(), count);
        ChalkDrawing drawing = square(Sign.SELF, Sign.SWIFTNESS);
        Spot corner = Formula.of(drawing).clauses().getFirst().pieces().get(2).spot();
        RuneAnchorBlockEntity anchor = altar(level, helper, 206, drawing.mark(new Mark(corner, Sign.CIPHER, 0, CipherText.of(cipher))).drawing());
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        List<Pig> pigs = new ArrayList<>();
        try {
            hold(level, center, Items.QUARTZ);
            helper.assertTrue(!anchor.execute(level, player).success() && !anchor.ritual().lit() && offering.getItem().getCount() == 64, "at 0 it is not lit and nothing is spent");
            pigs.add(pig(level, center.offset(1, 0, 1)));
            helper.assertTrue(anchor.execute(level, player).success() && anchor.ritual().lit(), "with one near it is lit");
            beat(level, anchor);
            helper.assertTrue(player.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 0, "one is the first level");
            for (int i = 0; i < 5; i++) {
                pigs.add(pig(level, center.offset(1, 0, 1)));
            }
            beat(level, anchor);
            helper.assertTrue(player.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 1, "six are the second one, without a touch");
            pigs.forEach(Entity::discard);
            int paid = anchor.ritual().paid();
            beat(level, anchor);
            helper.assertTrue(anchor.ritual().lit() && anchor.ritual().paid() == paid, "at 0 the altar waits, and what is paid stays");
        } finally {
            pigs.forEach(Entity::discard);
            finish(level, center, offering, player);
        }
        helper.succeed();
    }

    private static void trace(ServerPlayer player, BlockPos anchor, Spot spot) {
        Vec3 at = new Vec3(anchor.getX() + 0.5D + spot.x(), anchor.getY(), anchor.getZ() + 0.5D + spot.z());
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(at, Direction.UP, BlockPos.containing(at.x, at.y - 0.5D, at.z), false)));
    }

    /** One in two: each creature has a draw of its own, which counts for as long as the state would last. */
    @GameTest(template = "empty")
    public static void luckIsDrawnOnceForEachCreatureOfAnAltar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkFunction sure = ChalkFunction.of(square(Sign.CREATURES, Sign.SWIFTNESS)).orElseThrow();
        ChalkFunction half = sure.choices(sure.slots().stream().filter(slot -> slot.ask() == ChalkFunction.Ask.CHANCE).findFirst().orElseThrow()).stream()
                .filter(choice -> "1/2".equals(choice.matter())).findFirst().orElseThrow().then();
        RuneAnchorBlockEntity anchor = altar(level, helper, 177, half.drawing());
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        List<Pig> pigs = new ArrayList<>();
        int swift = 0;
        try {
            hold(level, center, Items.QUARTZ);
            helper.assertTrue(anchor.execute(level, player).success() && anchor.ritual().lit(), "it is lit whether Luck comes or not");
            for (int round = 0; round < 12; round++) {
                pigs.forEach(Entity::discard);
                pigs.clear();
                for (int i = 0; i < 8; i++) {
                    pigs.add(pig(level, center.offset(1, 0, 1)));
                }
                beat(level, anchor);
                List<Boolean> first = pigs.stream().map(pig -> pig.hasEffect(MobEffects.MOVEMENT_SPEED)).toList();
                beats(level, anchor, 3);
                helper.assertTrue(first.equals(pigs.stream().map(pig -> pig.hasEffect(MobEffects.MOVEMENT_SPEED)).toList()), "nobody gets a second draw at the next beat: " + first);
                swift += (int) first.stream().filter(got -> got).count();
            }
            helper.assertTrue(swift > 20 && swift < 76, "about half of 96: " + swift);
            helper.assertTrue(CipherTalisman.refusal(player, new Cipher("half", "Meio", "", Optional.empty(), List.of(), half)).isPresent(), "a talisman does not take it");
        } finally {
            pigs.forEach(Entity::discard);
            finish(level, center, offering, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCisternPaysUntilItIsEmpty(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 4, square(Sign.CREATURES, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        hold(level, center, Items.QUARTZ);
        level.setBlockAndUpdate(center.below(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(center.below());
        Pig pig = pig(level, center.offset(2, 0, 0));
        int points = CirclePayment.price(anchor.circle()).points();
        try {
            cistern.add(2 * points - 1);
            helper.assertTrue(anchor.trigger(level, null) && cistern.amount() == points - 1, "a step on a trigger lights it");
            helper.assertTrue(anchor.trigger(level, null) && anchor.ritual().lit() && cistern.amount() == points - 1, "another step leaves it as it is");
            for (int left = anchor.ritual().paid(); left > 0; left -= CorrespondenceRitual.BEAT) {
                beat(level, anchor);
            }
            helper.assertTrue(anchor.ritual().paid() == 0 && pig.hasEffect(MobEffects.MOVEMENT_SPEED), "the whole payment serves the pig");

            pig.removeAllEffects();
            beats(level, anchor, 10);
            helper.assertTrue(anchor.ritual().lit() && cistern.amount() == points - 1 && !pig.hasEffect(MobEffects.MOVEMENT_SPEED), "without the whole price it waits");
            helper.assertTrue(!shines(level, center) && !reloaded(level, anchor).ritual().shines(), "an altar that waits is dark, also after the world is loaded again");
            cistern.add(1);
            beats(level, anchor, 5);
            helper.assertTrue(cistern.amount() == 0 && anchor.ritual().paid() > 0 && pig.hasEffect(MobEffects.MOVEMENT_SPEED) && shines(level, center), "it goes on as soon as it can pay");
        } finally {
            finish(level, center, pig);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whatChangesPutsItOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChalkDrawing drawing = square(Sign.CREATURES, Sign.SWIFTNESS);
        RuneAnchorBlockEntity anchor = altar(level, helper, 116, drawing);
        BlockPos center = anchor.getBlockPos();
        BlockPos odd = center.offset(3, 0, 3);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        try {
            hold(level, center, Items.QUARTZ);
            anchor.execute(level);
            int paid = anchor.ritual().paid();
            ((WitnessPedestalBlockEntity) level.getBlockEntity(odd)).setItem(new ItemStack(Items.LAPIS_LAZULI));
            beats(level, anchor, 5);
            helper.assertTrue(!anchor.ritual().lit() && anchor.ritual().paid() == paid, "one witness that disagrees puts it out, and the time stays");
            helper.assertTrue(!shines(level, center), "an altar that went out by itself is dark");
            helper.assertTrue(anchor.execute(level).messageKey().equals(KEY + "incomplete"), "and it does not light again");

            hold(level, center, Items.LAPIS_LAZULI);
            helper.assertTrue(anchor.execute(level).success() && anchor.ritual().lit(), "four of another kind will do");
            level.setBlockAndUpdate(center.offset(4, 3, 4), Blocks.AIR.defaultBlockState());
            beats(level, anchor, 5);
            helper.assertTrue(!anchor.ritual().lit() && said(level, anchor).equals(List.of("needs", "symmetry.quarter_turns", "missing")),
                    "a missing block puts it out and is named: " + said(level, anchor));

            level.setBlockAndUpdate(center.offset(4, 3, 4), Blocks.AMETHYST_BLOCK.defaultBlockState());
            helper.assertTrue(anchor.execute(level).success(), "it lights again once it is whole");
            anchor.setDrawing(drawing.line(new Spot(0.0D, 2.0D), new Spot(1.0D, 2.0D), false).drawing());
            helper.assertTrue(anchor.ritual().lit(), "chalk that says nothing changes nothing");
            anchor.setDrawing(square(Sign.CREATURES, Sign.INVISIBILITY));
            helper.assertTrue(!anchor.ritual().lit() && anchor.ritual().paid() == 0, "another circle has to be paid anew");
            helper.assertTrue(!shines(level, center), "and the Anchor goes dark at once");

            helper.assertTrue(anchor.execute(level).success(), "the other circle lights too");
            anchor.setProgram(AnchorProgramPreset.ANCHOR_PULSE);
            helper.assertTrue(!anchor.ritual().lit() && anchor.ritual().paid() == 0, "a theorem takes the place of the circle");
        } finally {
            finish(level, center, offering);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theWitnessesReachTheTierOfTheMagic(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 204, square(Sign.SELF, Sign.ABSORPTION));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        ItemEntity salt = drop(level, center, ModItems.VITAL_SALT.get(), 1);
        try {
            hold(level, center, Items.QUARTZ);
            helper.assertTrue(!anchor.execute(level, player).success() && said(level, anchor).equals(List.of("needs", "witnesses")), "quartz is too weak for tier III");
            hold(level, center, ModItems.HOMUNCULAR_MATRIX.get());
            ProgramExecutionResult lit = anchor.execute(level, player);
            helper.assertTrue(lit.success() && salt.isRemoved(), "the witnesses also serve as the catalyst of the circle: " + lit);
            beat(level, anchor);
            float hearts = player.getAbsorptionAmount();
            helper.assertTrue(hearts > 0.0F, "it gives the hearts");
            player.removeAllEffects();
            player.setAbsorptionAmount(0.0F);
            beats(level, anchor, 5);
            helper.assertTrue(player.getAbsorptionAmount() == 0.0F, "used hearts come back with the next period, not with the next beat");
        } finally {
            finish(level, center, offering, salt, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void withoutAnAltarACircleActsOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 218, square(Sign.SELF, Sign.HEAL));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        try {
            hold(level, center, Items.QUARTZ);
            player.setHealth(2.0F);
            helper.assertTrue(anchor.execute(level, player).success() && player.getHealth() > 2.0F && !anchor.ritual().lit(), "healing happens at once, with or without an altar");

            // Emptied first. A pedestal that breaks drops its item, and another test would find it on the floor.
            ((WitnessPedestalBlockEntity) level.getBlockEntity(center.offset(3, 0, 3))).setItem(ItemStack.EMPTY);
            level.setBlockAndUpdate(center.offset(3, 0, 3), Blocks.AIR.defaultBlockState());
            anchor.setDrawing(square(Sign.SELF, Sign.SWIFTNESS));
            helper.assertTrue(anchor.execute(level, player).success() && player.hasEffect(MobEffects.MOVEMENT_SPEED) && !anchor.ritual().lit(),
                    "three pedestals are no altar");
        } finally {
            finish(level, center, offering, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itBeatsByItself(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 280, square(Sign.CREATURES, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        hold(level, center, Items.QUARTZ);
        Pig pig = pig(level, center.offset(2, 0, 0));
        ServerPlayer player = player(helper, center);
        player.setGameMode(GameType.CREATIVE);
        helper.assertTrue(anchor.execute(level, player).messageKey().equals(KEY + "lit"), "a player in creative mode pays nothing");
        helper.runAfterDelay(3 * CorrespondenceRitual.BEAT, () -> {
            boolean served = pig.hasEffect(MobEffects.MOVEMENT_SPEED);
            boolean lit = anchor.ritual().lit() && anchor.ritual().paid() == 0;
            finish(level, center, pig, player);
            helper.assertTrue(served && lit, "the Anchor must keep the state while the world runs: served " + served + ", lit " + lit);
            helper.succeed();
        });
    }

    /** Fire goes on and is given again in time. Growing happens at once, so an altar does not keep it. */
    @GameTest(template = "empty")
    public static void theAltarKeepsAPropertyThatLasts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 231, property(Sign.CREATURES, "mathmod:fire"));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        Pig pig = pig(level, center.offset(2, 0, 0));
        try {
            hold(level, center, Items.QUARTZ);
            helper.assertTrue(anchor.execute(level, player).success() && anchor.ritual().lit(), "an altar keeps fire");
            beat(level, anchor);
            int burns = pig.getRemainingFireTicks();
            helper.assertTrue(burns > CorrespondenceRitual.BEAT && !player.isOnFire(), "the pig burns, and the player does not: " + burns);
            pig.setRemainingFireTicks(burns - 1);
            beat(level, anchor);
            helper.assertTrue(pig.getRemainingFireTicks() == burns - 1, "not given again while it lasts: " + pig.getRemainingFireTicks());
            pig.setRemainingFireTicks(1);
            beat(level, anchor);
            helper.assertTrue(pig.getRemainingFireTicks() == burns, "and given again before it ends: " + pig.getRemainingFireTicks());
            anchor.execute(level, player);

            anchor.setDrawing(property(Sign.CREATURES, "mathmod:growth"));
            pig.setAge(-10_000);
            // Without the altar the circle is as small as it is drawn.
            pig.moveTo(center.getX() + 1.5D, center.getY(), center.getZ() + 0.5D);
            ProgramExecutionResult grown = anchor.execute(level, player);
            helper.assertTrue(grown.success() && pig.getAge() > -10_000 && !anchor.ritual().lit(),
                    "growing happens once, with or without an altar: " + grown + ", " + pig.getAge() + ", " + anchor.ritual().lit());
        } finally {
            finish(level, center, offering, pig, player);
        }
        helper.succeed();
    }

    /** The server turns a rune off while the altar burns: it stays lit, takes nothing, gives nothing, and goes on afterwards. */
    @GameTest(template = "empty")
    public static void aRuneTurnedOffHoldsTheAltar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 246, square(Sign.SELF, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        String off = "{'schema_version':1,'enabled':false}";
        String rune = CircleProgram.of(anchor.circle()).nodes().getLast().runeId();
        try {
            hold(level, center, Items.QUARTZ);
            MagicTablesGameTests.with(Map.of(), Map.of(rune, off), () -> {
                ProgramExecutionResult refused = anchor.execute(level, player);
                helper.assertTrue(refused.messageKey().equals("rune_table.mathmod.turned_off") && offering.getItem().getCount() == 64 && !anchor.ritual().lit(),
                        "it does not light and costs nothing: " + refused);
            });
            helper.assertTrue(anchor.execute(level, player).success(), "the rune is back, so it lights");
            int paid = anchor.ritual().paid();
            int left = offering.getItem().getCount();
            MagicTablesGameTests.with(Map.of(), Map.of(rune, off), () -> {
                beats(level, anchor, 3);
                helper.assertTrue(anchor.ritual().lit() && !anchor.ritual().shines() && anchor.ritual().paid() == paid && offering.getItem().getCount() == left
                        && !player.hasEffect(MobEffects.MOVEMENT_SPEED), "it waits: " + anchor.ritual().paid());
            });
            beat(level, anchor);
            helper.assertTrue(anchor.ritual().shines() && anchor.ritual().paid() < paid && player.hasEffect(MobEffects.MOVEMENT_SPEED), "and goes on by itself");
        } finally {
            finish(level, center, offering, player);
        }
        helper.succeed();
    }

    /** The server turns the ritual itself off. What is lit waits, and can still be put out. */
    @GameTest(template = "empty")
    public static void aRitualTurnedOffHoldsItsAltar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = altar(level, helper, 266, square(Sign.SELF, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = player(helper, center);
        ItemEntity offering = drop(level, center, Items.AMETHYST_SHARD, 64);
        try {
            hold(level, center, Items.QUARTZ);
            off(RitualSwitch.CORRESPONDENCE, () -> {
                refused(helper, anchor, player, RitualSwitch.CORRESPONDENCE);
                helper.assertTrue(offering.getItem().getCount() == 64 && !anchor.ritual().lit(), "it does not light and costs nothing");
                helper.assertTrue(anchor.rehearse(level, player).messageKey().equals("ritual_table.mathmod.off"), "a rehearsal says so too");
            });
            off(RitualSwitch.CHOIR, () -> helper.assertTrue(anchor.execute(level, player).success(), "another one that is off does not matter"));
            int paid = anchor.ritual().paid();
            off(RitualSwitch.CORRESPONDENCE, () -> {
                beats(level, anchor, 3);
                helper.assertTrue(anchor.ritual().lit() && !anchor.ritual().shines() && anchor.ritual().paid() == paid && !player.hasEffect(MobEffects.MOVEMENT_SPEED), "it waits: " + anchor.ritual().paid());
                helper.assertTrue(RitualLibrary.at(level, center).orElseThrow().toString().contains("ritual_table.mathmod.off.here"), "and the library says why: " + RitualLibrary.at(level, center));
            });
            beat(level, anchor);
            helper.assertTrue(anchor.ritual().shines() && anchor.ritual().paid() < paid && player.hasEffect(MobEffects.MOVEMENT_SPEED), "and goes on by itself");
            off(RitualSwitch.CORRESPONDENCE, () -> helper.assertTrue(anchor.execute(level, player).success() && !anchor.ritual().lit(), "nobody is kept from putting it out"));

            player.removeAllEffects();
            clearAround(level, center);
            anchor.setDrawing(square(Sign.SELF, Sign.SWIFTNESS));
            off(RitualSwitch.CORRESPONDENCE, () -> helper.assertTrue(anchor.execute(level, player).success() && player.hasEffect(MobEffects.MOVEMENT_SPEED), "a circle without an altar is no ritual"));
        } finally {
            finish(level, center, offering, player);
        }
        helper.succeed();
    }

    /** Runs this while the server has that ritual turned off. No other test sees it, because all of it is one moment. */
    static void off(RitualSwitch ritual, Runnable test) {
        RitualSwitch.turnOff(List.of(ritual));
        try {
            test.run();
        } finally {
            RitualSwitch.turnOff(List.of());
        }
    }

    /** That a touch is told which ritual is off. */
    static void refused(GameTestHelper helper, RuneAnchorBlockEntity anchor, ServerPlayer player, RitualSwitch ritual) {
        ProgramExecutionResult result = anchor.execute((ServerLevel) anchor.getLevel(), player);
        helper.assertTrue(result.messageKey().equals("ritual_table.mathmod.off") && result.messageArguments().toString().contains(ritual.titleKey()), "it says which ritual is off: " + result);
    }

    @GameTest(template = "empty")
    public static void itsAreaFollowsTheDimension(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        RuneAnchorBlockEntity anchor = altar(end, helper, 200, square(Sign.CREATURES, Sign.SWIFTNESS));
        BlockPos center = anchor.getBlockPos();
        ItemEntity offering = drop(end, center, Items.AMETHYST_SHARD, 64);
        try {
            helper.assertTrue(anchor.altar(end).isEmpty(), "the pedestals of the manual stand too far away for the End");
            clearAround(end, center);
            Symmetry.QUARTER_TURNS.images(new Cell(2, 0, 2))
                    .forEach(cell -> end.setBlockAndUpdate(StructureScan.at(center, cell), ModBlocks.WITNESS_PEDESTAL.get().defaultBlockState()));
            helper.assertTrue(said(end, anchor).equals(List.of("needs_there", "mass", "witnesses")), "the Anchor must name the dimension: " + said(end, anchor));
        } finally {
            finish(end, center, offering);
        }
        helper.succeed();
    }

    // ---- the altar

    /** The square of the state, with half of the longest time, inside the smallest circle. */
    static ChalkDrawing square(Sign who, Sign state) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(0.0D, -OUTER), false).drawing();
        for (int side = 0; side < 4; side++) {
            drawing = drawing.line(corner(side), corner(side + 1), false).drawing();
        }
        return drawing.mark(new Mark(corner(0), who, 0)).drawing().mark(new Mark(corner(1), state, 0)).drawing();
    }

    private static ChalkDrawing property(Sign who, String property) {
        return square(who, Sign.SWIFTNESS).without(new Mark(corner(1), Sign.SWIFTNESS, 0)).mark(new Mark(corner(1), Sign.PROPERTY, 0, property)).drawing();
    }

    private static Spot corner(int side) {
        return Spot.CENTER.at(1.0D, Math.PI * side / 2.0D);
    }

    private static JsonObject manual(String locale) {
        return StructureGameTests.sample(PAGE, locale, 0);
    }

    /** The altar of the manual around an Anchor with that drawing, in the middle of its chunk. Its pedestals are empty. */
    private static RuneAnchorBlockEntity altar(ServerLevel level, GameTestHelper helper, int y, ChalkDrawing drawing) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return built(level, new BlockPos((origin.getX() & ~15) + 8, y, (origin.getZ() & ~15) + 8), manual("en_us"), drawing);
    }

    /** A structure of the manual on a stone floor, around an Anchor with that drawing. */
    static RuneAnchorBlockEntity built(ServerLevel level, BlockPos center, JsonObject manual, ChalkDrawing drawing) {
        clearAround(level, center);
        BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState()));
        StructureGameTests.build(level, center, manual);
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
        anchor.setDrawing(drawing);
        return anchor;
    }

    static void hold(ServerLevel level, BlockPos center, Item item) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, 0, -4), center.offset(4, 0, 4))) {
            if (level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal) {
                pedestal.setItem(new ItemStack(item));
            }
        }
    }

    static void beats(ServerLevel level, RuneAnchorBlockEntity anchor, int count) {
        for (int i = 0; i < count; i++) {
            beat(level, anchor);
        }
    }

    private static void beat(ServerLevel level, RuneAnchorBlockEntity anchor) {
        anchor.beat(level);
    }

    /** The block itself shows whether the altar is at work. */
    static boolean shines(ServerLevel level, BlockPos anchor) {
        return level.getBlockState(anchor).getValue(RuneAnchorBlock.LIT) && level.getBlockState(anchor).getLightEmission(level, anchor) > 0;
    }

    /** What the Anchor says is missing, without the numbers and names. */
    static List<String> said(ServerLevel level, RuneAnchorBlockEntity anchor) {
        RitualAltar altar = anchor.altar(level).orElseThrow();
        return altar.lines(DimensionConstantsServices.forLevel(level)).stream()
                .map(line -> ((TranslatableContents) line.getContents()).getKey())
                .map(key -> key.replace(altar.ritual().key(), "").replace("structure.mathmod.", "")).toList();
    }

    /** The same Anchor as it comes back from the disk. */
    static RuneAnchorBlockEntity reloaded(ServerLevel level, RuneAnchorBlockEntity anchor) {
        HolderLookup.Provider registries = level.registryAccess();
        RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(anchor.getBlockPos(), anchor.getBlockState());
        loaded.setLevel(level);
        loaded.loadWithComponents(anchor.saveWithFullMetadata(registries), registries);
        return loaded;
    }

    // ---- world

    static ServerPlayer player(GameTestHelper helper, BlockPos center) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
        return player;
    }

    static Pig pig(ServerLevel level, BlockPos pos) {
        Pig pig = EntityType.PIG.create(level);
        pig.setNoAi(true);
        pig.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level.addFreshEntity(pig);
        return pig;
    }

    static ItemEntity drop(ServerLevel level, BlockPos anchor, Item item, int count) {
        ItemEntity entity = new ItemEntity(level, anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D, new ItemStack(item, count), 0.0D, 0.0D, 0.0D);
        entity.setNeverPickUp();
        level.addFreshEntity(entity);
        return entity;
    }

    static void clearAround(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, 0, -5), center.offset(5, 4, 5))) {
            if (level.getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal) {
                pedestal.setItem(ItemStack.EMPTY);
            }
            if (!pos.equals(center) || !level.getBlockState(pos).is(ModBlocks.RUNE_ANCHOR.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    /** Leaves nothing behind that another test could meet. Players go far away instead. */
    static void finish(ServerLevel level, BlockPos center, Entity... entities) {
        for (Entity entity : entities) {
            if (entity instanceof ServerPlayer player) {
                player.moveTo(center.getX() + 0.5D, 319.0D, center.getZ() + 0.5D);
            } else {
                entity.discard();
            }
        }
        clearAround(level, center);
        level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center.below(), Blocks.AIR.defaultBlockState());
    }
}
