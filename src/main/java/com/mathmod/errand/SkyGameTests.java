package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Errand.Answer;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.errand.ErrandReport.State;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** What a network makes of the light, the hour and the rain. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SkyGameTests {
    private SkyGameTests() {
    }

    @GameTest(template = "empty")
    public static void theSkyIsAValue(GameTestHelper helper) {
        int[][] nights = {{0, 0}, {6000, 0}, {12000, 0}, {12001, 1}, {13000, 2}, {15000, 4}, {18000, 8}, {21000, 4}, {23999, 1}, {24000, 0}, {42000, 8}};
        for (int[] night : nights) {
            helper.assertTrue(Senses.night(night[0]) == night[1], "at " + night[0] + " the night is " + night[1] + ": " + Senses.night(night[0]));
        }
        helper.assertTrue(Senses.light(15) == 8 && Senses.light(4) == 0 && Senses.light(0) == 0 && Senses.light(-11) == 0 && Senses.light(9) == 4, "noon, midnight and a cave");

        ServerLevel level = helper.getLevel();
        BlockPos open = helper.absolutePos(BlockPos.ZERO).atY(300);
        float rain = level.getRainLevel(1.0F);
        float thunder = level.getThunderLevel(1.0F);
        try {
            level.setRainLevel(0.0F);
            helper.assertTrue(feel(level, Sign.RAIN, open) == 0, "a dry day");
            level.setRainLevel(1.0F);
            level.setThunderLevel(0.0F);
            helper.assertTrue(feel(level, Sign.RAIN, open) == 4, "rain is half: " + feel(level, Sign.RAIN, open));
            level.setThunderLevel(1.0F);
            helper.assertTrue(feel(level, Sign.RAIN, open) == 8, "a storm is all: " + feel(level, Sign.RAIN, open));
            // A place takes its biome from the ones around it too.
            BlockPos low = open.offset(-6, -6, -6);
            BlockPos high = open.offset(6, 6, 6);
            level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(), "fillbiome " + low.getX() + " " + low.getY() + " " + low.getZ() + " " + high.getX() + " " + high.getY() + " " + high.getZ() + " minecraft:desert");
            helper.assertTrue(feel(level, Sign.RAIN, open) == 0, "it never rains in a desert: " + level.getBiome(open));
        } finally {
            level.setRainLevel(rain);
            level.setThunderLevel(thunder);
        }
        ServerLevel nether = level.getServer().getLevel(Level.NETHER);
        for (Sign sign : List.of(Sign.LIGHT, Sign.NIGHT, Sign.RAIN)) {
            helper.assertTrue(Senses.NOWHERE.feel(nether, count(sign), BlockPos.ZERO, 1).state() == State.NO_SKY, "there is no sky in the Nether");
        }
        helper.succeed();
    }

    private static int feel(ServerLevel level, Sign sign, BlockPos pos) {
        return Senses.NOWHERE.feel(level, count(sign), pos, 1).number();
    }

    private static Errand count(Sign sign) {
        Answer usual = new Answer.Usual();
        return new Errand(Errand.Kind.COUNT, Spot.CENTER, List.of(new Answer.Symbol(new Mark(Spot.CENTER, sign, 0)), usual, usual, usual, usual), null, usual, ChalkColor.WHITE);
    }
}
