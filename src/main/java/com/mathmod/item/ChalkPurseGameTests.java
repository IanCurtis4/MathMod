package com.mathmod.item;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.ChalkPowderBlockEntity;
import com.mathmod.block.SurfaceChalkBlock;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import com.mathmod.MathMod;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Prices;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/** Chalk that wears down: the stack keeps whole ones, and the one in use has a bar. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChalkPurseGameTests {
    private ChalkPurseGameTests() {
    }

    @GameTest(template = "empty")
    public static void chalkWearsDownOutsideOfItsStack(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Item chalk = ModItems.CHALK.get();
        // The circle of the plan: a circle of 4 blocks, a triangle in it and three symbols.
        int drawing = new Stroke.Circle(Spot.CENTER, 4.0D, false).chalk() + 3 * new Stroke.Line(Spot.CENTER.at(4.0D, 0.0D), Spot.CENTER.at(4.0D, Math.PI * 2.0D / 3.0D), false).chalk()
                + 3 * Prices.BLOCKS_PER_SYMBOL.count();
        helper.assertTrue(drawing == 71 && 3 * drawing < ChalkPurse.whole(), "one chalk makes three circles: " + drawing);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(chalk, 64));
        for (int i = 0; i < 3; i++) {
            ChalkPurse.take(player, chalk, drawing);
        }
        List<ItemStack> worn = worn(player);
        helper.assertTrue(player.getMainHandItem().getCount() == 63 && worn.size() == 1 && worn.getFirst().getCount() == 1 && ChalkPurse.left(worn.getFirst()) == 256 - 213,
                "one leaves the stack, and the others stay whole: " + player.getMainHandItem() + ", " + worn);
        helper.assertTrue(chalk.isBarVisible(worn.getFirst()) && !chalk.isBarVisible(player.getMainHandItem()) && chalk.getBarWidth(worn.getFirst()) == 2, "only that one has a bar");
        helper.assertTrue(ItemStack.isSameItemSameComponents(player.getMainHandItem(), new ItemStack(chalk)), "whole chalk is like new chalk");

        ChalkPurse.take(player, chalk, 100);
        helper.assertTrue(worn(player).size() == 1 && player.getMainHandItem().getCount() == 62 && ChalkPurse.count(player, chalk) == 64 * 256 - 313, "the next one opens when it is gone: " + worn(player));

        // A single one wears down in the hand, and the hand goes on with the next.
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(chalk));
        ChalkPurse.take(player, chalk, 250);
        helper.assertTrue(ChalkPurse.left(player.getMainHandItem()) == 6 && !player.getMainHandItem().isStackable(), "in place");
        player.getInventory().setItem(20, new ItemStack(chalk, 2));
        ChalkPurse.take(player, chalk, 7);
        helper.assertTrue(ChalkPurse.left(player.getMainHandItem()) == 255 && player.getInventory().getItem(20).getCount() == 1, "the hand takes the next: " + player.getMainHandItem());

        // With no room left, nothing is lost.
        player.getInventory().clearContent();
        IntStream.range(0, 36).forEach(slot -> player.getInventory().setItem(slot, new ItemStack(slot == 0 ? chalk : Items.STONE, 64)));
        ChalkPurse.take(player, chalk, 1);
        helper.assertTrue(player.getInventory().getItem(0).getCount() == 63, "it falls to the feet, as a full bucket does");
        player.discard();
        helper.succeed();
    }

    /** Who guards a place says no after the line is there. */
    @GameTest(template = "empty")
    public static void refusedLinesTakeNoChalk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos floor = new BlockPos(helper.absolutePos(BlockPos.ZERO).getX(), 236, helper.absolutePos(BlockPos.ZERO).getZ());
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        ServerPlayer player = player(helper);
        player.moveTo(floor.getX() + 0.5D, floor.getY() + 1.0D, floor.getZ() + 1.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8));
        Consumer<BlockEvent.EntityPlaceEvent> guard = event -> event.setCanceled(event.isCanceled() || event.getPos().equals(floor.above()));
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, guard);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0.0D, 0.5D, 0.0D), Direction.UP, floor, false));
        NeoForge.EVENT_BUS.unregister(guard);
        helper.assertTrue(!level.getBlockState(floor.above()).is(ModBlocks.CHALK_GLYPH.get()) && ChalkPurse.count(player, ModItems.CHALK.get()) == 8 * ChalkPurse.whole() && worn(player).isEmpty(),
                "nothing drawn, nothing taken and nothing given: " + player.getInventory().items);
        level.removeBlock(floor, false);
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesTakeOnlyWholeChalk(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack honey = new ItemStack(Items.HONEYCOMB);
        for (boolean used : new boolean[]{false, true}) {
            List<ItemStack> grid = IntStream.range(0, 9).mapToObj(slot -> slot == 8 ? honey : used && slot == 0 ? ChalkPurse.with(ModItems.CHALK.get(), 5) : new ItemStack(ModItems.CHALK.get())).toList();
            CraftingInput input = CraftingInput.of(3, 3, grid);
            ItemStack made = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                    .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(used ? made.isEmpty() : made.getCount() == 8 && !ChalkPurse.inUse(made), "wax makes no new chalk out of a stub: " + made);
        }

        // A case from before this, and a case with one in use.
        ChalkStore old = ChalkStore.CODEC.parse(JsonOps.INSTANCE, com.google.gson.JsonParser.parseString("{\"white\": 12, \"energy_waxed\": 3}")).getOrThrow();
        helper.assertTrue(old.count(ModItems.CHALK.get()) == 12 && old.blocks(ModItems.CHALK.get()) == 12 * ChalkPurse.whole(), "each one in an old case is whole: " + old);
        ChalkStore worn = old.drawn(ModItems.CHALK.get(), 300);
        ChalkStore again = ChalkStore.CODEC.parse(JsonOps.INSTANCE, ChalkStore.CODEC.encodeStart(JsonOps.INSTANCE, worn).getOrThrow()).getOrThrow();
        helper.assertTrue(again.equals(worn) && worn.count(ModItems.CHALK.get()) == 11 && worn.left(ModItems.CHALK.get()) == 212, "and it keeps the one in use: " + worn);
        helper.assertTrue(worn.poured(ModItems.CHALK.get(), 100).count(ModItems.CHALK.get()) == 12 && worn.poured(ModItems.CHALK.get(), 44).equals(new ChalkStore(java.util.Map.of("white", 11, "energy_waxed", 3))),
                "two in use go together");
        player.discard();
        helper.succeed();
    }

    /** Mineral chalk draws on floor, wall and ceiling, wears by what is in it, and never takes that of another material. */
    @GameTest(template = "empty")
    public static void mineralChalkDrawsOnWalls(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ServerLevel level = helper.getLevel();
        BlockPos wall = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(wall.above(), Blocks.STONE.defaultBlockState());
        player.moveTo(wall.getX() - 1.5D, wall.getY(), wall.getZ() + 0.5D);
        ItemStack gold = MineralChalkRecipe.made(ChalkPowder.of(new ItemStack(Items.GOLD_BLOCK)).orElseThrow(), ItemStack.EMPTY, 1);
        ItemStack copper = MineralChalkRecipe.made(ChalkPowder.of(new ItemStack(Items.COPPER_BLOCK)).orElseThrow(), ItemStack.EMPTY, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, gold);
        player.getInventory().setItem(20, copper);
        for (Direction side : new Direction[]{Direction.WEST, Direction.DOWN}) {
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wall).relative(side, 0.5D), side, wall, false)));
            BlockState line = level.getBlockState(wall.relative(side));
            helper.assertTrue(line.is(ModBlocks.SURFACE_CHALK.get()) && line.getValue(SurfaceChalkBlock.FACE) == side.getOpposite(), "a line on this side: " + side + ", " + line);
            helper.assertTrue(ChalkPowderBlockEntity.in(level, wall.relative(side)).filter(powder -> powder.magic() == 5.0D).isPresent(), "of gold");
        }
        BlockState beside = level.getBlockState(wall.west());
        helper.assertTrue(beside.getValue(ChalkGlyphBlock.LINKS.getFirst()) && level.getBlockState(wall.below()).getValue(ChalkGlyphBlock.LINKS.get(6)), "both are joined around the edge: " + beside + ", " + level.getBlockState(wall.below()));
        Item mineral = ModItems.MINERAL_CHALK.get();
        helper.assertTrue(ChalkPurse.count(player, mineral) == 22, "two blocks are gone: " + ChalkPurse.count(player, mineral));
        ChalkPurse.take(player, mineral, 22);
        helper.assertTrue(player.getMainHandItem().isEmpty() && player.getInventory().getItem(20).getCount() == 3, "gold ends, and copper stays: " + player.getInventory().getItem(20));
        player.getInventory().setItem(21, new ItemStack(Items.STICK));
        player.setItemInHand(InteractionHand.MAIN_HAND, player.getInventory().removeItem(20, 3));
        ChalkPurse.take(player, mineral, 41);
        helper.assertTrue(ChalkPurse.count(player, mineral) == 79 && player.getInventory().items.stream().filter(stack -> stack.is(mineral)).allMatch(stack -> ChalkPowder.in(stack).isPresent()),
                "one in use keeps what is in it: " + ChalkPurse.count(player, mineral));
        level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        helper.assertTrue(level.getBlockState(wall.west()).isAir() && level.getBlockState(wall.below()).isAir(), "no wall, no line");
        level.setBlockAndUpdate(wall.above(), Blocks.AIR.defaultBlockState());
        player.discard();
        helper.succeed();
    }

    private static List<ItemStack> worn(ServerPlayer player) {
        return player.getInventory().items.stream().filter(stack -> stack.has(ModDataComponents.CHALK_USED.get())).toList();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }
}
