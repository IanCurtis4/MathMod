package com.mathmod.program;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.knowledge.KnowledgePolicy;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.Arrays;
import java.util.List;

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
        ItemStack dyed = craft(helper, 3, 3, c, c, c, c, Items.YELLOW_DYE, c, c, c, c);
        helper.assertTrue(dyed.is(ModItems.DYED_CHALK.get(ChalkColor.ENERGY).get()) && dyed.getCount() == 8, "one dye must dye 8 chalk: " + dyed);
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
    public static void craftedAnchorCastsAndReturnsOneEmptyItemWhenBroken(GameTestHelper helper) {
        Item c = ModItems.CHALK.get();
        ItemStack anchor = craft(helper, 3, 3,
                Items.AMETHYST_SHARD, c, Items.AMETHYST_SHARD,
                Items.COPPER_INGOT, Items.REDSTONE, Items.COPPER_INGOT,
                Items.COBBLED_DEEPSLATE, Items.COBBLED_DEEPSLATE, Items.COBBLED_DEEPSLATE);
        helper.assertTrue(anchor.is(ModItems.RUNE_ANCHOR.get()), "the anchor must be craftable");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
        RuneAnchorBlockEntity placed = placeInscribed(helper, player, pos);
        helper.assertTrue(placed.execute(helper.getLevel()).success(), "a crafted anchor must enact its proof");
        helper.assertFalse(PistonBaseBlock.isPushable(helper.getLevel().getBlockState(pos), helper.getLevel(), pos,
                Direction.NORTH, true, Direction.NORTH), "pistons must not move or break the anchor");

        player.setGameMode(GameType.SURVIVAL);
        helper.assertTrue(player.gameMode.destroyBlock(pos), "a survival player must break the anchor");
        List<ItemEntity> drops = drops(helper, pos);
        helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst().getItem(), anchor),
                "breaking an inscribed anchor must return exactly one clean anchor");
        drops.forEach(ItemEntity::discard);

        placeInscribed(helper, player, pos);
        player.setGameMode(GameType.CREATIVE);
        helper.assertTrue(player.gameMode.destroyBlock(pos), "a creative player must break the anchor");
        helper.assertTrue(drops(helper, pos).isEmpty(), "creative must not drop an anchor");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void explosionsReturnTheAnchorAndTheTable(GameTestHelper helper) {
        for (Block block : List.of(ModBlocks.RUNE_ANCHOR.get(), ModBlocks.DEMONSTRATION_TABLE.get())) {
            var loot = new LootParams.Builder(helper.getLevel())
                    .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
                    .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                    .withParameter(LootContextParams.EXPLOSION_RADIUS, 100.0F);
            List<ItemStack> drops = block.defaultBlockState().getDrops(loot);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1,
                    "an explosion must return exactly one " + block);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void survivalBreakReturnsTheDemonstrationTable(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        helper.assertTrue(player.gameMode.destroyBlock(pos), "a survival player must break the table");
        List<ItemEntity> drops = drops(helper, pos);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().getItem().is(ModItems.DEMONSTRATION_TABLE.get()),
                "breaking the table must return exactly one table");
        drops.forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void startingRecipesUnlockInTheRecipeBook(GameTestHelper helper) {
        for (String id : new String[]{"chalk", "programmed_talisman", "rune_anchor"}) {
            var advancement = helper.getLevel().getServer().getAdvancements()
                    .get(ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, "recipes/misc/" + id));
            helper.assertTrue(advancement != null && advancement.value().rewards().recipes()
                    .contains(ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, id)), id + " must unlock its recipe");
        }
        helper.succeed();
    }

    private static RuneAnchorBlockEntity placeInscribed(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        ItemStack held = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get()));
        ChalkItem.inscribe(player, pos, AnchorProgramPreset.ANCHOR_PULSE.id());
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) helper.getLevel().getBlockEntity(pos);
        helper.assertTrue(anchor != null && anchor.hasProgram(), "chalk must inscribe the anchor");
        return anchor;
    }

    private static List<ItemEntity> drops(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0D));
    }

    private static ItemStack craft(GameTestHelper helper, int width, int height, Item... grid) {
        CraftingInput input = CraftingInput.of(width, height, Arrays.stream(grid).map(ItemStack::new).toList());
        var matches = helper.getLevel().getRecipeManager()
                .getRecipesFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(matches.size() == 1, "exactly one recipe must match the grid, found " + matches);
        return matches.getFirst().value().assemble(input, helper.getLevel().registryAccess());
    }
}
