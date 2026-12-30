package com.mathmod.alloy;

import com.mathmod.item.ChalkPowder;
import com.mathmod.item.ChalkPurse;
import net.minecraft.world.item.Item;
import java.util.Map;
import com.mathmod.MathMod;
import com.mathmod.block.AlloyBlockEntity;
import com.mathmod.block.WitnessPedestals;
import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.guide.Lessons;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import java.util.stream.Stream;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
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
        AlloyDisc lesson = AlloyDisc.of(Lessons.of("alloy").steps().getLast().after()).orElseThrow();
        Mixture crystal = Sheets.mix(lesson).mixture().orElseThrow();
        helper.assertTrue(AlloyContent.of(lesson, crystal, true).sheet().equals(Sheets.sheet(crystal)), "the disc says what the ingot keeps");
        helper.assertTrue(Sheets.mix(AlloyDisc.of(Lessons.of("alloy").steps().getLast().after()).orElseThrow()).mixture().orElseThrow().crystal(), "the lesson makes a crystal");
        helper.succeed();
    }

    private static AlloyContent content(String... items) {
        List<AlloyDisc.Part> parts = List.of(items).stream().map(item -> new AlloyDisc.Part(new Mark(Spot.CENTER, Sign.MATTER, 0, item), 8 / items.length)).toList();
        AlloyDisc disc = new AlloyDisc(parts);
        return AlloyContent.of(disc, Sheets.mix(disc).mixture().orElseThrow(), false);
    }

    private static ItemStack ingot(AlloyContent content) {
        return AlloyTools.of(new ItemStack(ModItems.ALLOY_INGOT.get()), content);
    }

    /** What the crafting table makes of three rows, from the top. */
    private static ItemStack craft(GameTestHelper helper, int width, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(width, grid.length / width, List.of(grid));
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(found -> found.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    /** The part of the plan: one chalk and one block of any material make a mineral chalk, also of an alloy that somebody invented. */
    @GameTest(template = "empty")
    public static void anyMetalBecomesChalk(GameTestHelper helper) {
        ItemStack chalk = new ItemStack(ModItems.CHALK.get());
        // Blocks until half, blocks that it reaches with 8 dots, and blocks of line in one, as the plan says.
        Map<Item, List<Integer>> table = Map.of(Items.COPPER_BLOCK, List.of(8, 32, 40), Items.QUARTZ_BLOCK, List.of(12, 48, 32), Items.DIAMOND_BLOCK, List.of(16, 64, 144), Items.GOLD_BLOCK, List.of(20, 80, 24),
                Items.LAPIS_BLOCK, List.of(20, 80, 24), Items.NETHERITE_BLOCK, List.of(20, 80, 160), Items.EMERALD_BLOCK, List.of(24, 96, 80), Items.AMETHYST_BLOCK, List.of(32, 128, 32));
        table.forEach((block, figures) -> {
            ItemStack made = craft(helper, 2, chalk.copy(), new ItemStack(block));
            helper.assertTrue(made.is(ModItems.MINERAL_CHALK.get()) && made.getCount() == 1, "it makes one: " + block + ", " + made);
            ChalkPowder powder = ChalkPowder.in(made).orElseThrow();
            helper.assertTrue(List.of((int) powder.half(), powder.reach(), powder.blocks()).equals(figures) && ChalkPurse.left(made) == figures.getLast(), "as the plan says: " + block + ", " + powder);
        });
        AlloyContent content = content("minecraft:diamond", "minecraft:amethyst_shard");
        ItemStack block = AlloyTools.of(new ItemStack(ModItems.ALLOY_BLOCK.get()), content);
        ItemStack made = craft(helper, 2, block, chalk.copy());
        helper.assertTrue(made.is(ModItems.MINERAL_CHALK.get()) && ChalkPowder.in(made).filter(powder -> powder.magic() == content.sheet().magic() && powder.strength() == content.sheet().strength()).isPresent(),
                "an alloy too: " + made + ", " + content.sheet());
        helper.assertTrue(made.getHoverName().toString().contains("alloy.mathmod.name"), "with its name: " + made.getHoverName());
        ItemStack worn = chalk.copy();
        worn.set(ModDataComponents.CHALK_USED.get(), 10);
        helper.assertTrue(craft(helper, 2, worn, new ItemStack(Items.GOLD_BLOCK)).isEmpty() && craft(helper, 2, chalk.copy(), new ItemStack(Items.DIRT)).isEmpty()
                && craft(helper, 2, chalk.copy(), new ItemStack(ModItems.ALLOY_BLOCK.get())).isEmpty(), "nothing else does");
        helper.succeed();
    }

    private static ItemStack pickaxe(GameTestHelper helper, ItemStack one, ItemStack two, ItemStack three) {
        ItemStack stick = new ItemStack(Items.STICK);
        return craft(helper, 3, one, two, three, ItemStack.EMPTY, stick, ItemStack.EMPTY, ItemStack.EMPTY, stick, ItemStack.EMPTY);
    }

    @GameTest(template = "empty")
    public static void aToolHasTheFiguresThatWereForeseen(GameTestHelper helper) {
        AlloyContent light = content("minecraft:iron_ingot", "minecraft:obsidian", "minecraft:breeze_rod", "minecraft:iron_ingot");
        AlloyContent weak = content("minecraft:gold_ingot", "minecraft:glass");
        ToolFigures figures = ToolFigures.of(light.sheet());
        ItemStack made = pickaxe(helper, ingot(light), ingot(light), ingot(light));
        helper.assertTrue(made.is(ModItems.ALLOY_PICKAXE.get()) && light.equals(made.get(ModDataComponents.ALLOY.get())), "a pickaxe of the same alloy: " + made);
        helper.assertTrue(made.getMaxDamage() == figures.uses() && Math.abs(made.getDestroySpeed(Blocks.STONE.defaultBlockState()) - figures.speed()) < 0.01D, "with the foreseen figures: " + figures);
        helper.assertTrue(made.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()) && made.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()) == figures.digs().compareTo(ToolFigures.Digs.IRON) >= 0,
                "digs what it says: " + figures.digs());
        helper.assertTrue(made.getAttributeModifiers().modifiers().stream().anyMatch(entry -> entry.attribute().is(Attributes.MOVEMENT_SPEED)), "a breeze in it is quick in the hand");
        helper.assertTrue(!pickaxe(helper, ingot(weak), ingot(weak), ingot(weak)).isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()), "a weak one digs no iron");
        helper.assertTrue(pickaxe(helper, ingot(light), ingot(weak), ingot(light)).isEmpty(), "two alloys make nothing");
        helper.assertTrue(pickaxe(helper, ingot(light), new ItemStack(Items.IRON_INGOT), ingot(light)).isEmpty(), "nor does an ingot of the game");
        helper.assertTrue(made.getItem().isValidRepairItem(made, ingot(light)) && !made.getItem().isValidRepairItem(made, ingot(weak)), "only its own alloy mends it");
        ItemStack hurt = made.copy();
        hurt.setDamageValue(10);
        helper.assertTrue(craft(helper, 2, hurt, hurt.copy()).isEmpty(), "two of them are not put together by hand");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBlockOfAlloyRemembersIt(GameTestHelper helper) {
        AlloyContent content = content("minecraft:obsidian", "minecraft:breeze_rod");
        ItemStack ingot = ingot(content);
        ingot.set(DataComponents.CUSTOM_NAME, Component.literal("Night"));
        ItemStack block = craft(helper, 3, Stream.generate(ingot::copy).limit(9).toArray(ItemStack[]::new));
        helper.assertTrue(block.is(ModItems.ALLOY_BLOCK.get()) && block.getHoverName().getString().equals("Night"), "nine make a block: " + block);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.ALLOY_BLOCK.get().defaultBlockState());
        AlloyBlockEntity placed = (AlloyBlockEntity) helper.getLevel().getBlockEntity(pos);
        placed.applyComponentsFromItemStack(block);
        placed.loadWithComponents(placed.saveWithoutMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        List<ItemStack> drops = Block.getDrops(placed.getBlockState(), helper.getLevel(), pos, placed);
        helper.assertTrue(drops.size() == 1 && ItemStack.isSameItemSameComponents(drops.getFirst(), block), "it drops as it was: " + drops);
        helper.assertTrue(placed.getBlockState().getExplosionResistance(helper.getLevel(), pos, null) > 5.0F, "strong as its sheet");
        ItemStack back = craft(helper, 1, drops.getFirst());
        helper.assertTrue(back.getCount() == 9 && ItemStack.isSameItemSameComponents(back, ingot), "and gives its ingots back: " + back);
        helper.getLevel().removeBlock(pos, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anAlloyOnAPedestalHasLives(GameTestHelper helper) {
        ItemStack stack = ingot(content("minecraft:iron_ingot", "minecraft:quartz"));
        int lives = ToolFigures.lives(stack.get(ModDataComponents.ALLOY.get()).sheet());
        helper.assertTrue(lives > 1, "strong enough for the test: " + lives);
        helper.assertTrue(WitnessPedestals.catalyst(stack).equals(WitnessPedestals.catalyst(new ItemStack(Items.QUARTZ))) && WitnessPedestals.catalyst(stack).isPresent(), "quartz in it is quartz");
        helper.assertTrue(WitnessPedestals.catalyst(ingot(content("minecraft:iron_ingot", "minecraft:gold_ingot"))).isEmpty(), "without a catalyst it is none");
        for (int life = 1; life < lives; life++) {
            stack = Alloys.worn(stack);
            helper.assertTrue(!stack.isEmpty() && !Alloys.isIn(stack), "life " + life);
        }
        helper.assertTrue(pickaxe(helper, stack.copy(), stack.copy(), stack.copy()).isEmpty(), "a worn one makes no tool");
        helper.assertTrue(Alloys.worn(stack).isEmpty() && Alloys.worn(new ItemStack(Items.QUARTZ)).isEmpty(), "then it is gone, as plain quartz is at once");
        helper.succeed();
    }
}
