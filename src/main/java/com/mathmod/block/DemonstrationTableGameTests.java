package com.mathmod.block;

import com.mathmod.MathMod;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.ProofFormula;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.screen.RuneProgrammerMenu;
import com.mathmod.screen.TalismanResourcesMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** The table opens the Proof Desk and is the only place that inscribes proofs above tier I. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DemonstrationTableGameTests {
    private static final ProofFormula HOP = ProofFormula.defaults(
            ProofFormula.Effect.PUSH, ProofFormula.Target.SELF, ProofFormula.Argument.UP);
    /** Pushing the nearest creatures needs a tier II search. */
    private static final ProofFormula LIFT = ProofFormula.defaults(
            ProofFormula.Effect.PUSH, ProofFormula.Target.NEARBY, ProofFormula.Argument.UP);

    private DemonstrationTableGameTests() {
    }

    @GameTest(template = "empty")
    public static void higherTiersAreInscribedOnlyAtTheTable(GameTestHelper helper) {
        BlockPos table = place(helper);
        ServerPlayer player = player(helper, table);
        try {
            RuneProgrammerMenu inHand = new RuneProgrammerMenu(1, player.getInventory(), InteractionHand.MAIN_HAND);
            player.containerMenu = inHand;
            helper.assertTrue(!inHand.inscribeFormula(player, LIFT), "tier II must be refused away from a table");
            inHand.clickMenuButton(player, RuneProgrammerMenu.SAVE_LIFT_BUTTON);
            helper.assertTrue(ProgramStorage.get(held(player)).isEmpty(), "a refused theorem must not be written");
            helper.assertTrue(inHand.inscribeFormula(player, HOP), "tier I must still be inscribed in hand");

            use(helper, player, table);
            helper.assertTrue(player.containerMenu instanceof RuneProgrammerMenu desk && desk.atTable(), "the table must open the desk");
            RuneProgrammerMenu desk = (RuneProgrammerMenu) player.containerMenu;
            helper.assertTrue(desk.inscribeFormula(player, LIFT), "the table must accept tier II");
            helper.assertTrue(ProgramStorage.get(held(player)).orElseThrow().equals(LIFT.toGraph()), "the talisman must hold it");
            desk.clickMenuButton(player, ProgramPresets.presetForId("axiom_of_parsimony").orElseThrow().buttonId());
            helper.assertTrue(ProgramStorage.get(held(player)).orElseThrow().equals(LIFT.toGraph()),
                    "the table does not replace study: tier IV stays closed until it is learned");
        } finally {
            helper.getLevel().setBlockAndUpdate(table, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theDeskFollowsItsTable(GameTestHelper helper) {
        BlockPos table = place(helper);
        ServerPlayer player = player(helper, table);
        try {
            use(helper, player, table);
            ((RuneProgrammerMenu) player.containerMenu).inscribeFormula(player, HOP);
            player.containerMenu.clickMenuButton(player, RuneProgrammerMenu.OPEN_RESOURCES_BUTTON);
            helper.assertTrue(player.containerMenu instanceof TalismanResourcesMenu, "the desk must open the resources");
            player.containerMenu.clickMenuButton(player, TalismanResourcesMenu.PROGRAMMER_BUTTON);
            helper.assertTrue(player.containerMenu instanceof RuneProgrammerMenu back && back.atTable(), "the way back must lead to the table");

            RuneProgrammerMenu desk = (RuneProgrammerMenu) player.containerMenu;
            helper.assertTrue(desk.stillValid(player), "the desk must stay open next to the table");
            helper.getLevel().setBlockAndUpdate(table, Blocks.AIR.defaultBlockState());
            helper.assertTrue(!desk.stillValid(player), "a broken table must close its desk");
            helper.assertTrue(!desk.inscribeFormula(player, LIFT), "a broken table must not inscribe");
        } finally {
            helper.getLevel().setBlockAndUpdate(table, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theTableNeedsATalisman(GameTestHelper helper) {
        BlockPos table = place(helper);
        ServerPlayer player = player(helper, table);
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            use(helper, player, table);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "nothing opens without a talisman");
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
            use(helper, player, table);
            helper.assertTrue(player.containerMenu instanceof RuneProgrammerMenu desk && desk.hand() == InteractionHand.OFF_HAND,
                    "a talisman in the other hand must be found");
        } finally {
            helper.getLevel().setBlockAndUpdate(table, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    private static BlockPos place(GameTestHelper helper) {
        BlockPos table = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
        return table;
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos table) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setPos(Vec3.atBottomCenterOf(table).add(0.0D, 0.0D, 1.5D));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
        return player;
    }

    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos table) {
        helper.getLevel().getBlockState(table).useWithoutItem(helper.getLevel(), player,
                new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false));
    }

    private static ItemStack held(ServerPlayer player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND);
    }
}
