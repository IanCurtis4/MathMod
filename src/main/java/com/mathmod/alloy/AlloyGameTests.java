package com.mathmod.alloy;

import com.mathmod.MathMod;
import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.guide.Lessons;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlloyGameTests {
    private AlloyGameTests() {
    }

    private static Sheets.Found mix(String one, String other) {
        return Sheets.mix(new AlloyDisc(List.of(new AlloyDisc.Part(new Mark(Spot.CENTER, Sign.MATTER, 0, one), 4), new AlloyDisc.Part(new Mark(Spot.CENTER, Sign.MATTER, 0, other), 4))));
    }

    @GameTest(template = "empty")
    public static void materialsThatMeltHaveSheets(GameTestHelper helper) {
        for (var item : List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.NETHERITE_INGOT, Items.DIAMOND, Items.EMERALD, Items.LAPIS_LAZULI, Items.QUARTZ, Items.AMETHYST_SHARD, Items.GLASS, Items.OBSIDIAN, Items.BLAZE_ROD)) {
            helper.assertTrue(Sheets.of(item).isPresent(), item + " has a sheet");
        }
        helper.assertTrue(Sheets.of(Items.DIRT).isEmpty() && Sheets.of(Items.BREAD).isEmpty() && Sheets.of(Items.RAW_IRON).isEmpty(), "earth and bread do not melt");
        helper.assertTrue(Sheets.of(Items.IRON_INGOT).orElseThrow().strength() == 8.0D, "the sheet of the file");
        helper.assertTrue(mix("minecraft:iron_ingot", "minecraft:gold_ingot").mixture().isPresent(), "two metals");
        helper.assertTrue(mix("minecraft:iron_ingot", "#c:ingots/iron").mixture().isEmpty() && mix("minecraft:iron_ingot", "#c:ingots/iron").wrong() == null, "iron is iron");
        helper.assertTrue(mix("minecraft:iron_ingot", "#c:ingots").wrong() != null, "a group of different metals");
        helper.assertTrue(mix("minecraft:iron_ingot", "minecraft:dirt").wrong() != null, "earth");
        helper.assertTrue(Sheets.mix(AlloyDisc.of(Lessons.of("alloy").steps().getLast().after()).orElseThrow()).mixture().orElseThrow().crystal(), "the lesson makes a crystal");
        helper.succeed();
    }
}
