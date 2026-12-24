package com.mathmod.block;

import com.mathmod.MathMod;
import com.mathmod.program.PlayerProgramCosts;
import com.mathmod.program.PreparedWitnesses;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProofFormula;
import com.mathmod.program.ResourceSelection;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.screen.RuneProgrammerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;

/** The Press keeps the value of what it takes, and preparations use what it makes. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WitnessPressGameTests {
    private WitnessPressGameTests() {
    }

    @GameTest(template = "empty")
    public static void pressingGivesOneWitnessPerPoint(GameTestHelper helper) {
        BlockPos press = place(helper);
        ServerPlayer player = player(helper, press);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD, 2));
        use(helper, player, press);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "one unit must be taken");
        helper.assertTrue(count(player, "energy") == 2 && count(player, "precision") == 1 && count(player, "stability") == 1,
                "an amethyst must become its 4 points");
        helper.assertTrue(helper.getLevel().getBlockState(press).getValue(WitnessPressBlock.PRESSING), "the plate must come down");

        // The last unit empties the hand, and a full inventory drops what does not fit.
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.DIRT, 64));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FEATHER));
        use(helper, player, press);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the feather must be taken");
        var dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(press).inflate(4.0D),
                entity -> entity.getItem().is(witness("energy")));
        helper.assertTrue(dropped.stream().mapToInt(entity -> entity.getItem().getCount()).sum() == 1,
                "what does not fit must be dropped, not lost");
        dropped.forEach(ItemEntity::discard);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!helper.getLevel().getBlockState(press).getValue(WitnessPressBlock.PRESSING), "the plate must go back up");
            helper.getLevel().setBlockAndUpdate(press, Blocks.AIR.defaultBlockState());
            helper.succeed();
        });
    }

    /** Hoppers and networks put things in and take the witnesses out. */
    @GameTest(template = "empty")
    public static void aPressWorksByItself(GameTestHelper helper) {
        BlockPos press = place(helper);
        ServerLevel level = helper.getLevel();
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, press, Direction.UP);
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt cannot be pressed");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.AMETHYST_SHARD, 2), false).isEmpty(), "amethyst goes in");
        helper.assertTrue(items.extractItem(0, 1, false).isEmpty(), "and does not come out again");
        helper.succeedWhen(() -> {
            int witnesses = 0;
            for (int slot = 1; slot < items.getSlots(); slot++) {
                witnesses += items.extractItem(slot, 64, true).getCount();
            }
            helper.assertTrue(witnesses == 8 && items.getStackInSlot(0).isEmpty(), "two amethysts are 8 points: " + witnesses);
            ((WitnessPressBlockEntity) level.getBlockEntity(press)).items().setSize(10);
            level.setBlockAndUpdate(press, Blocks.AIR.defaultBlockState());
        });
    }

    @GameTest(template = "empty")
    public static void whatCannotBePressedStaysInTheHand(GameTestHelper helper) {
        BlockPos press = place(helper);
        ServerPlayer player = player(helper, press);
        for (ItemStack refused : List.of(new ItemStack(Items.QUARTZ), new ItemStack(witness("energy")),
                new ItemStack(Items.DIRT), ItemStack.EMPTY)) {
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, refused.copy());
            use(helper, player, press);
            helper.assertTrue(ItemStack.matches(player.getMainHandItem(), refused), refused + " must stay as it is");
            helper.assertTrue(!helper.getLevel().getBlockState(press).getValue(WitnessPressBlock.PRESSING), refused + " must not be pressed");
        }
        helper.getLevel().setBlockAndUpdate(press, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void preparationsUseTheWitnessesAtHand(GameTestHelper helper) {
        ServerPlayer player = player(helper, helper.absolutePos(new BlockPos(1, 2, 1)));
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, talisman);
        var hop = ProgramPresets.hop();
        List<ResourceSelection> plain = ProgramResources.recommendedFor(hop);
        List<ResourceSelection> pressed = List.of(new ResourceSelection(PreparedWitnesses.id("energy"), 1));
        RuneProgrammerMenu menu = new RuneProgrammerMenu(1, player.getInventory(), InteractionHand.MAIN_HAND);
        player.containerMenu = menu;

        player.getInventory().add(new ItemStack(Items.FEATHER));
        helper.assertTrue(menu.inscribeFormula(player, ProofFormula.defaults(
                ProofFormula.Effect.PUSH, ProofFormula.Target.SELF, ProofFormula.Argument.UP)), "the formula must be inscribed");
        helper.assertTrue(stored(player).equals(plain), "without witnesses the preparation must be the usual one");
        helper.assertTrue(!PlayerProgramCosts.canPrepareAgain(player, hop, stored(player)), "there is nothing to prepare again");

        player.getInventory().add(new ItemStack(witness("energy")));
        helper.assertTrue(PlayerProgramCosts.canPrepareAgain(player, hop, stored(player)), "a witness at hand must be offered");
        menu.clickMenuButton(player, RuneProgrammerMenu.PREPARE_BUTTON);
        helper.assertTrue(stored(player).equals(pressed), "Prepare must choose the witness");
        helper.assertTrue(PlayerProgramCosts.planFor(player, hop, stored(player)).success(), "the witness must pay");
        helper.assertTrue(!PlayerProgramCosts.canPrepareAgain(player, hop, stored(player)), "the witness is already chosen");

        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(witness("energy")), -1, player.inventoryMenu.getCraftSlots());
        helper.assertTrue(PlayerProgramCosts.canPrepareAgain(player, hop, stored(player)), "without the witness the feather must be offered");
        menu.clickMenuButton(player, RuneProgrammerMenu.PREPARE_BUTTON);
        helper.assertTrue(stored(player).equals(plain), "Prepare must go back to the feather");
        helper.succeed();
    }

    private static List<ResourceSelection> stored(ServerPlayer player) {
        return ProgramResources.get(player.getMainHandItem());
    }

    private static Item witness(String quantity) {
        return ModItems.PREPARED_WITNESSES.get(quantity).get();
    }

    private static int count(ServerPlayer player, String quantity) {
        return player.getInventory().countItem(witness(quantity));
    }

    private static BlockPos place(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.WITNESS_PRESS.get().defaultBlockState());
        return pos;
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos near) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        player.setPos(Vec3.atBottomCenterOf(near).add(0.0D, 0.0D, 1.5D));
        return player;
    }

    /** The same order the game follows: the held item first, then the block itself. */
    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var state = helper.getLevel().getBlockState(pos);
        if (!state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            state.useWithoutItem(helper.getLevel(), player, hit);
        }
    }
}
