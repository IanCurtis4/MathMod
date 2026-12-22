package com.mathmod.program;

import com.mathmod.MathMod;
import com.mathmod.registry.ModItems;
import com.mathmod.screen.RuneProgrammerMenu;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** The Proof Desk's server side: inscribe, change, prepare and cast through one open menu. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProofDeskGameTests {
    private static final ProofFormula HOP = ProofFormula.defaults(
            ProofFormula.Effect.PUSH, ProofFormula.Target.SELF, ProofFormula.Argument.UP);

    private ProofDeskGameTests() {
    }

    @GameTest(template = "empty")
    public static void formulasCanBeInscribedAgainFromTheSameMenu(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        RuneProgrammerMenu menu = open(player);

        helper.assertTrue(menu.inscribeFormula(player, HOP), "the first formula must be inscribed");
        helper.assertTrue(ProgramStorage.get(held(player)).orElseThrow().equals(ProgramPresets.hop()),
                "an unchanged formula must be the catalog theorem");
        ProofFormula stronger = HOP.withAmount(0.5D);
        helper.assertTrue(menu.inscribeFormula(player, stronger), "the same menu must accept a second formula");
        helper.assertTrue(ProgramStorage.get(held(player)).orElseThrow().equals(stronger.toGraph()),
                "the talisman must hold the last formula");
        helper.assertTrue(ProgramResources.get(held(player)).equals(ProgramResources.recommendedFor(stronger.toGraph())),
                "inscribing must also choose the items that pay for the formula");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void refusesFormulasOutsideTheDeskAndForeignTalismans(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        RuneProgrammerMenu menu = open(player);

        helper.assertTrue(!menu.inscribeFormula(player, new ProofFormula(
                        HOP.effect(), HOP.target(), HOP.argument(), 50.0D, HOP.limit(), HOP.radius())),
                "a strength outside the limits must be refused");
        helper.assertTrue(ProgramStorage.get(held(player)).isEmpty(), "a refused formula must not be written");
        helper.assertTrue(menu.inscribeFormula(player, HOP), "a valid formula must still be accepted");
        ItemStack other = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, other);
        helper.assertTrue(!menu.inscribeFormula(player, HOP), "a swapped talisman must be refused");
        helper.assertTrue(ProgramStorage.get(other).isEmpty(), "the swapped talisman must stay blank");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void preparesAndCastsFromTheMenu(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        RuneProgrammerMenu menu = open(player);

        helper.assertTrue(!menu.clickMenuButton(player, RuneProgrammerMenu.PREPARE_BUTTON), "a blank talisman has nothing to prepare");
        helper.assertTrue(!menu.clickMenuButton(player, RuneProgrammerMenu.CAST_BUTTON), "a blank talisman has nothing to cast");
        menu.inscribeFormula(player, HOP);
        ProgramResources.clear(held(player));
        RuneProgrammerMenu reopened = reopen(player);
        helper.assertTrue(reopened.clickMenuButton(player, RuneProgrammerMenu.PREPARE_BUTTON), "an inscribed talisman can be prepared");
        helper.assertTrue(!ProgramResources.get(held(player)).isEmpty(), "preparing must choose items again");

        player.getInventory().add(new ItemStack(Items.FEATHER, 4));
        helper.assertTrue(reopened.clickMenuButton(player, RuneProgrammerMenu.CAST_BUTTON), "a prepared talisman can be cast");
        helper.assertTrue(player.containerMenu != reopened, "casting must close the desk");
        helper.assertTrue(player.getInventory().countItem(Items.FEATHER) == 3, "casting must spend the witness once");
        helper.succeed();
    }

    private static RuneProgrammerMenu open(ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
        return reopen(player);
    }

    private static RuneProgrammerMenu reopen(ServerPlayer player) {
        RuneProgrammerMenu menu = new RuneProgrammerMenu(1, player.getInventory(), InteractionHand.MAIN_HAND);
        player.containerMenu = menu;
        return menu;
    }

    private static ItemStack held(ServerPlayer player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND);
    }
}
