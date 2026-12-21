package com.mathmod.program;

import com.mathmod.MathMod;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModMobEffects;
import com.mathmod.runes.ProgramGraph;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;
import java.util.Map;

/** Server-side proof of cooldown (B1), catalyst wear (B2) and refused renewal (B4). */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CastBalanceGameTests {
    private static final String MATRIX = "homuncular_matrix";

    private CastBalanceGameTests() {
    }

    @GameTest(template = "empty")
    public static void successfulCastCoolsDownEveryTalisman(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack hop = talisman(ProgramPresets.hop(), "feather");
        ItemStack dash = talisman(ProgramPresets.dash(), "feather");

        helper.assertFalse(ProgrammedTalismanItem.cast(hop, player).success(), "a cast without its feather must fail");
        helper.assertFalse(player.getCooldowns().isOnCooldown(hop.getItem()), "a failed cast must not start the cooldown");

        player.getInventory().items.set(0, new ItemStack(Items.FEATHER, 2));
        helper.assertTrue(ProgrammedTalismanItem.cast(hop, player).success(), "a funded cast must succeed");
        helper.assertTrue(player.getCooldowns().isOnCooldown(hop.getItem()), "a successful cast must start the cooldown");
        ProgramExecutionResult second = ProgrammedTalismanItem.cast(dash, player);
        helper.assertTrue(second.messageKey().equals("item.mathmod.programmed_talisman.execute_cooldown"),
                "another talisman must share the cooldown");
        helper.assertTrue(count(player, Items.FEATHER) == 1, "a cast refused by the cooldown must spend nothing");

        int ticks = CastCooldown.ticks(ProgramStorage.validate(ProgramPresets.hop()).budgetUsed());
        for (int tick = 0; tick < ticks - 1; tick++) {
            player.getCooldowns().tick();
        }
        helper.assertTrue(player.getCooldowns().isOnCooldown(hop.getItem()), "the cooldown must last its full length");
        player.getCooldowns().tick();
        helper.assertFalse(player.getCooldowns().isOnCooldown(hop.getItem()), "the cooldown must end on time");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeCastHasNoCooldownAndNoWear(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getAbilities().instabuild = true;
        ItemStack stack = talisman(ProgramPresets.resistanceLemma(), null);
        helper.assertTrue(ProgrammedTalismanItem.cast(stack, player).success(), "a creative cast must succeed");
        helper.assertFalse(player.getCooldowns().isOnCooldown(stack.getItem()), "creative must have no cooldown");
        helper.assertTrue(wear(player).uses().isEmpty(), "creative must not wear catalysts");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sixtyFourthUseSpendsTheCatalystEvenUnderConservation(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        fundResistance(player);
        helper.assertTrue(ProgramExecutor.execute(ProgramPresets.resistanceLemma(), player).success(), "first cast must succeed");
        helper.assertTrue(wear(player).uses().equals(Map.of(MATRIX, 1)), "one successful cast must add one use");
        helper.assertTrue(count(player, ModItems.HOMUNCULAR_MATRIX.get()) == 1, "an early use must not spend the catalyst");

        for (int attempt = 0; attempt < 12; attempt++) {
            player.removeAllEffects();
            player.getInventory().clearContent();
            fundResistance(player);
            player.addEffect(new MobEffectInstance(ModMobEffects.CONSERVATION, 200, 2));
            player.setData(ModAttachments.CATALYST_WEAR, new CatalystWear(Map.of(MATRIX, 63)));
            helper.assertTrue(ProgramExecutor.execute(ProgramPresets.resistanceLemma(), player).success(), "the 64th use must succeed");
            helper.assertTrue(count(player, ModItems.HOMUNCULAR_MATRIX.get()) == 0,
                    "the 64th use must spend one catalyst, with no Conservation roll");
            helper.assertTrue(wear(player).uses().isEmpty(), "the count must restart after a unit is spent");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void activeDefenseRefusesRenewalWithoutCostOrWear(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (var defense : List.of(
                Map.entry(ProgramPresets.resistanceLemma(), MobEffects.DAMAGE_RESISTANCE),
                Map.entry(ProgramPresets.absorptionMantle(), MobEffects.ABSORPTION)
        )) {
            player.removeAllEffects();
            player.getInventory().clearContent();
            fundResistance(player);
            player.setData(ModAttachments.CATALYST_WEAR, new CatalystWear(Map.of(MATRIX, 63)));
            player.addEffect(new MobEffectInstance(defense.getValue(), 5, 0));

            ProgramExecutionResult result = ProgramExecutor.execute(defense.getKey(), player);
            helper.assertTrue(result.messageKey().equals("item.mathmod.programmed_talisman.execute_effect_active"),
                    "a weaker, nearly finished effect must still refuse renewal");
            helper.assertTrue(player.getEffect(defense.getValue()).getDuration() <= 5, "the active effect must not be extended");
            helper.assertTrue(count(player, ModItems.VITAL_SALT.get()) == 1, "the refused cast must return its salt");
            helper.assertTrue(count(player, ModItems.HOMUNCULAR_MATRIX.get()) == 1, "the refused cast must return the worn catalyst");
            helper.assertTrue(wear(player).uses().equals(Map.of(MATRIX, 63)), "the refused cast must not add wear");
        }
        helper.succeed();
    }

    /** Theorems fully paid by fixed items have no recommended resources and must still inscribe. */
    @GameTest(template = "empty")
    public static void everyTheoremCanBeInscribed(GameTestHelper helper) {
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            ItemStack stack = talisman(preset.graph(), null);
            helper.assertTrue(ProgramStorage.get(stack).filter(preset.graph()::equals).isPresent(),
                    preset.id() + " must be stored on the talisman");
        }
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        return player;
    }

    private static ItemStack talisman(ProgramGraph graph, String material) {
        ItemStack stack = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        var saved = ProgramStorage.saveValidated(stack, graph);
        if (!saved.valid()) {
            throw new GameTestAssertException("inscription failed: " + saved.issues());
        }
        if (material != null) {
            ProgramResources.set(stack, List.of(new ResourceSelection(material, 1)));
        }
        return stack;
    }

    private static void fundResistance(ServerPlayer player) {
        player.getInventory().items.set(0, new ItemStack(ModItems.VITAL_SALT.get()));
        player.getInventory().items.set(1, new ItemStack(ModItems.HOMUNCULAR_MATRIX.get()));
    }

    private static CatalystWear wear(ServerPlayer player) {
        return player.getData(ModAttachments.CATALYST_WEAR);
    }

    private static int count(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }
}
