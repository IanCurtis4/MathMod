package com.mathmod.program;

import com.mathmod.MathMod;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.knowledge.KnowledgePolicy;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.Arrays;

/** Walks a new player from vanilla items to the first Hop through the loaded recipes. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SurvivalStartGameTests {
    private SurvivalStartGameTests() {
    }

    @GameTest(template = "empty")
    public static void vanillaItemsReachTheTableAndTheFirstHop(GameTestHelper helper) {
        Item none = Items.AIR;
        ItemStack chalk = craft(helper, 2, 1, Items.CALCITE, Items.BONE_MEAL);
        helper.assertTrue(chalk.is(ModItems.CHALK.get()) && chalk.getCount() == 4, "calcite and bone meal must make 4 chalk");
        Item c = chalk.getItem();
        ItemStack table = craft(helper, 3, 3,
                Items.OAK_PLANKS, Items.BOOK, Items.OAK_PLANKS,
                c, Items.LAPIS_LAZULI, c,
                Items.OAK_PLANKS, Items.BIRCH_PLANKS, Items.OAK_PLANKS);
        helper.assertTrue(table.is(ModItems.DEMONSTRATION_TABLE.get()), "the table must be craftable");
        ItemStack talisman = craft(helper, 3, 3,
                none, Items.GOLD_INGOT, none,
                Items.PAPER, Items.AMETHYST_SHARD, Items.PAPER,
                none, c, none);
        helper.assertTrue(talisman.is(ModItems.PROGRAMMED_TALISMAN.get()), "the talisman must be craftable");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        TalismanPreset hop = ProgramPresets.talismanPresets().stream()
                .filter(preset -> preset.id().equals("mathmod:hop")).findFirst().orElseThrow();
        helper.assertTrue(KnowledgePolicy.canConstruct(KnowledgeService.get(player), hop), "Hop must need no prior knowledge");
        helper.assertTrue(ProgramStorage.saveValidated(talisman, ProgramPresets.hop()).valid(), "Hop must inscribe");
        player.getInventory().items.set(0, new ItemStack(Items.FEATHER));
        helper.assertTrue(ProgrammedTalismanItem.cast(talisman, player).success(), "the first Hop must need only a feather");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void startingRecipesUnlockInTheRecipeBook(GameTestHelper helper) {
        for (String id : new String[]{"chalk", "programmed_talisman"}) {
            var advancement = helper.getLevel().getServer().getAdvancements()
                    .get(ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, "recipes/misc/" + id));
            helper.assertTrue(advancement != null && advancement.value().rewards().recipes()
                    .contains(ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, id)), id + " must unlock its recipe");
        }
        helper.succeed();
    }

    private static ItemStack craft(GameTestHelper helper, int width, int height, Item... grid) {
        CraftingInput input = CraftingInput.of(width, height, Arrays.stream(grid).map(ItemStack::new).toList());
        var matches = helper.getLevel().getRecipeManager()
                .getRecipesFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(matches.size() == 1, "exactly one recipe must match the grid, found " + matches);
        return matches.getFirst().value().assemble(input, helper.getLevel().registryAccess());
    }
}
