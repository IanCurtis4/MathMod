package com.mathmod.ritual;

import com.google.gson.JsonObject;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramStorage;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.structure.Cell;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.structure.StructureScan;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Harmonic Choirs around a real Anchor: which notes make them sing, how hard they push, and whom. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HarmonicChoirGameTests {
    private static final String KEY = Ritual.CHOIR.key();
    private static final String CIRCLE = "block.mathmod.rune_anchor.circle.";
    private static final String PAGE = "rituals/harmonic_choir";
    /** The note block to the northeast in the drawing of the manual. */
    private static final Cell VOICE = new Cell(4, 2, -4);
    /** Half a wave adds up to 2, and Simpson's rule says a little more. The usual four dots take half of it. */
    private static final double WAVE = Math.PI / 3.0D;
    private static final int[] MAJOR = {0, 7, 4, 12};
    private static final int[] SERIES = {0, 12, 19, 24};

    private HarmonicChoirGameTests() {
    }

    @GameTest(template = "empty")
    public static void aChordThrowsHarderAndLandsSoftly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(manual("pt_br").equals(manual("en_us")), "the manual must show the same choir in both languages");
        RuneAnchorBlockEntity anchor = choir(helper, 12, Sign.SELF);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = RitualGameTests.player(helper, center);
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        int price = CirclePayment.amethyst(CirclePayment.price(anchor.circle()));
        try {
            player.setDeltaMovement(Vec3.ZERO);
            ProgramExecutionResult refused = anchor.execute(level, player);
            helper.assertTrue(refused.messageKey().equals(KEY + "incomplete") && player.getDeltaMovement().equals(Vec3.ZERO) && shards.getItem().getCount() == 64,
                    "four equal notes are no chord: " + refused);
            helper.assertTrue(RitualGameTests.said(level, anchor).equals(List.of("needs", "tune", "tune", "tune")),
                    "three of them have to change: " + RitualGameTests.said(level, anchor));

            tune(level, center, MAJOR);
            ProgramExecutionResult sung = anchor.execute(level, player);
            helper.assertTrue(sung.messageKey().equals(CIRCLE + "sung_amethyst") && shards.getItem().getCount() == 64 - price, "it costs what the circle costs: " + sung);
            helper.assertTrue(near(player.getDeltaMovement(), 2.75D * WAVE), "a major chord is 2.75 times as strong: " + player.getDeltaMovement());
            helper.assertTrue(RitualGameTests.shines(level, center), "a choir in tune shines");

            helper.assertTrue(!player.causeFallDamage(40.0F, 1.0F, level.damageSources().fall()), "whoever comes down where they went up is not hurt");
            player.moveTo(player.getX(), player.getY() - 20.0D, player.getZ());
            helper.assertTrue(player.causeFallDamage(60.0F, 1.0F, level.damageSources().fall()), "a fall below that place hurts");
        } finally {
            RitualGameTests.finish(level, center, shards, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theHarmonicSeriesReachesTheLimit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = choir(helper, 26, Sign.CREATURES);
        BlockPos center = anchor.getBlockPos();
        Pig pig = RitualGameTests.pig(level, center.offset(1, 0, 1));
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        try {
            tune(level, center, 0, 12, 18, 24);
            helper.assertTrue(!anchor.trigger(level, null) && RitualGameTests.said(level, anchor).equals(List.of("needs", "tune")), "one voice is half a tone too low");
            tune(level, center, SERIES);
            for (int[] corner : new int[][]{{4, 4}, {4, -4}, {-4, 4}, {-4, -4}}) {
                level.setBlockAndUpdate(center.offset(corner[0], 3, corner[1]), Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
            }
            helper.assertTrue(!anchor.execute(level).success() && RitualGameTests.said(level, anchor).equals(List.of("needs", "muffled", "muffled", "muffled", "muffled")),
                    "note blocks need air above them: " + RitualGameTests.said(level, anchor));
            for (int[] corner : new int[][]{{4, 4}, {4, -4}, {-4, 4}, {-4, -4}}) {
                level.setBlockAndUpdate(center.offset(corner[0], 3, corner[1]), Blocks.AIR.defaultBlockState());
            }
            helper.assertTrue(pig.getDeltaMovement().equals(Vec3.ZERO) && shards.getItem().getCount() == 64, "nothing happened and nothing was spent so far");

            helper.assertTrue(anchor.execute(level).success() && near(pig.getDeltaMovement(), Ranges.PUSH_SUNG.now()),
                    "four times the wave is more than the limit: " + pig.getDeltaMovement());
        } finally {
            RitualGameTests.finish(level, center, shards, pig);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void talismansThatPushWithAWaveAreSungToo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = choir(helper, 38, Sign.SELF);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = RitualGameTests.player(helper, center);
        player.setGameMode(GameType.CREATIVE);
        try {
            double alone = cast(player, ProgramPresets.harmonicStep());
            tune(level, center, MAJOR);
            double sung = cast(player, ProgramPresets.harmonicStep());
            helper.assertTrue(alone > 1.0D && Math.abs(sung - 2.75D * alone) < 0.001D, "the choir makes the wave of a talisman stronger: " + alone + ", " + sung);
            tune(level, center, 0, 0, 0, 0);
            double hop = cast(player, ProgramPresets.hop());
            tune(level, center, MAJOR);
            helper.assertTrue(cast(player, ProgramPresets.hop()) == hop, "a push without a wave stays as it is");
            player.moveTo(center.getX() + 6.5D, center.getY(), center.getZ() + 0.5D);
            helper.assertTrue(cast(player, ProgramPresets.harmonicStep()) == alone, "nor does the choir help whoever stands outside of it");
        } finally {
            RitualGameTests.finish(level, center, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aChoirTurnedOffIsSilent(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = choir(helper, 74, Sign.SELF);
        BlockPos center = anchor.getBlockPos();
        ServerPlayer player = RitualGameTests.player(helper, center);
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        try {
            player.setGameMode(GameType.CREATIVE);
            double alone = cast(player, ProgramPresets.harmonicStep());
            tune(level, center, MAJOR);
            RitualGameTests.off(RitualSwitch.CHOIR, () -> helper.assertTrue(cast(player, ProgramPresets.harmonicStep()) == alone, "a talisman pushes there as anywhere else"));
            player.setGameMode(GameType.SURVIVAL);
            anchor.beat(level);
            player.setDeltaMovement(Vec3.ZERO);
            RitualGameTests.off(RitualSwitch.CHOIR, () -> {
                RitualGameTests.refused(helper, anchor, player, RitualSwitch.CHOIR);
                helper.assertTrue(player.getDeltaMovement().equals(Vec3.ZERO) && shards.getItem().getCount() == 64, "nobody is thrown, and nothing is spent");
            });
            player.setDeltaMovement(Vec3.ZERO);
            helper.assertTrue(anchor.execute(level, player).success() && near(player.getDeltaMovement(), 2.75D * WAVE), "it sings again: " + player.getDeltaMovement());
        } finally {
            RitualGameTests.finish(level, center, shards, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whatSilencesTheChoir(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RuneAnchorBlockEntity anchor = choir(helper, 50, Sign.CREATURES);
        BlockPos center = anchor.getBlockPos();
        Pig pig = RitualGameTests.pig(level, center.offset(1, 0, 1));
        ItemEntity shards = RitualGameTests.drop(level, center, Items.AMETHYST_SHARD, 64);
        try {
            anchor.beat(level);
            helper.assertTrue(!RitualGameTests.shines(level, center), "an untouched choir is dark");
            tune(level, center, SERIES);
            RitualGameTests.beats(level, anchor, 5);
            helper.assertTrue(RitualGameTests.shines(level, center), "the Anchor hears by itself that the choir is in tune");
            level.setBlockAndUpdate(center.offset(3, 1, 4), Blocks.AIR.defaultBlockState());
            RitualGameTests.beats(level, anchor, 5);
            helper.assertTrue(!RitualGameTests.shines(level, center) && RitualGameTests.said(level, anchor).equals(List.of("needs", "symmetry.quarter_turns", "missing")),
                    "and that something is missing: " + RitualGameTests.said(level, anchor));

            level.setBlockAndUpdate(StructureScan.at(center, VOICE), Blocks.AIR.defaultBlockState());
            ProgramExecutionResult once = anchor.execute(level);
            helper.assertTrue(once.messageKey().equals(CIRCLE + "executed_amethyst") && near(pig.getDeltaMovement(), Ranges.PUSH_CREATURES.now()),
                    "three note blocks are no choir, and the circle pushes as always: " + once + pig.getDeltaMovement());

            StructureGameTests.build(level, center, manual("en_us"));
            tune(level, center, SERIES);
            RitualGameTests.beats(level, anchor, 5);
            helper.assertTrue(RitualGameTests.shines(level, center), "it is whole again");
            anchor.setProgram(AnchorProgramPreset.ANCHOR_PULSE);
            helper.assertTrue(!RitualGameTests.shines(level, center) && anchor.altar(level).isEmpty(), "a theorem takes the place of the circle");
        } finally {
            RitualGameTests.finish(level, center, shards, pig);
        }
        helper.succeed();
    }

    // ---- the choir

    /** The choir of the manual, with note blocks that nobody touched, around a wave that pushes them up. */
    private static RuneAnchorBlockEntity choir(GameTestHelper helper, int y, Sign who) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return RitualGameTests.built(helper.getLevel(), new BlockPos((origin.getX() & ~15) + 8, y, (origin.getZ() & ~15) + 8), manual("en_us"), wave(who));
    }

    /** A triangle whose northern corner gathers half a wave between two small circles. */
    static ChalkDrawing wave(Sign who) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY;
        for (int side = 0; side < 3; side++) {
            drawing = drawing.line(corner(side), corner(side + 1), false).drawing();
        }
        for (double radius : new double[]{1.0D, 2.0D}) {
            Spot north = corner(0).at(radius, 0.0D);
            drawing = drawing.circle(corner(0), north, false).drawing().mark(new Mark(north, radius == 1.0D ? Sign.TURN_0 : Sign.TURN_4, 0)).drawing();
        }
        return drawing.mark(new Mark(corner(1), who, 0)).drawing().mark(new Mark(corner(2), Sign.UP, 0)).drawing()
                .mark(new Mark(corner(0), Sign.WAVE, 0)).drawing();
    }

    private static Spot corner(int side) {
        return Spot.CENTER.at(3.0D, Math.PI * 2.0D * side / 3.0D);
    }

    /** The notes clockwise from the northeast. */
    static void tune(ServerLevel level, BlockPos center, int... notes) {
        Cell voice = VOICE;
        for (int note : notes) {
            level.setBlockAndUpdate(StructureScan.at(center, voice), Blocks.NOTE_BLOCK.defaultBlockState().setValue(NoteBlock.NOTE, note));
            voice = voice.turned();
        }
    }

    static JsonObject manual(String locale) {
        return StructureGameTests.sample(PAGE, locale, 0);
    }

    /** How hard a talisman pushes its caster. */
    private static double cast(ServerPlayer player, ProgramGraph graph) {
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        ProgramStorage.saveValidated(talisman, graph);
        player.setDeltaMovement(Vec3.ZERO);
        ProgramExecutionResult result = ProgramExecutor.execute(talisman, player);
        if (!result.success()) {
            throw new IllegalStateException("the cast must succeed: " + result);
        }
        return player.getDeltaMovement().length();
    }

    private static boolean near(Vec3 push, double up) {
        return push.distanceTo(new Vec3(0.0D, up, 0.0D)) < 0.001D;
    }
}
