package com.mathmod.program;

import com.mathmod.MathMod;
import com.mathmod.cipher.Cipher;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.item.CipherTalisman;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A magic acts whole or not at all, and what does not act costs nothing. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CastCheckGameTests {
    private static final int TRIES = 3;

    private CastCheckGameTests() {
    }

    /** A push and a cure for somebody in full health: once this pushed, again and again, and gave everything back. */
    @GameTest(template = "empty")
    public static void castCheckGivesNoFreePush(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack talisman = talisman(player, push(Sign.SELF), state(Sign.SELF, Sign.HEAL));
        int before = items(player);
        for (int i = 0; i < TRIES; i++) {
            ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, player);
            helper.assertTrue(!result.success() && result.messageKey().equals("item.mathmod.programmed_talisman.execute_nobody_hurt") && player.getDeltaMovement().equals(Vec3.ZERO), "try " + i + " must not push: " + result + player.getDeltaMovement());
            helper.assertTrue(items(player) == before && !player.getCooldowns().isOnCooldown(talisman.getItem()), "and costs nothing");
        }
        player.setHealth(10.0F);
        ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, player);
        helper.assertTrue(result.success() && player.getDeltaMovement().y > 0.1D && player.getHealth() > 10.0F, "who is hurt gets both: " + result);
        helper.assertTrue(items(player) < before && player.getCooldowns().isOnCooldown(talisman.getItem()), "and pays");
        helper.succeed();
    }

    /** Whatever cannot act now stops what stands before it and after it too. */
    @GameTest(template = "empty")
    public static void castCheckStopsEveryPair(GameTestHelper helper) {
        List<String> halves = new ArrayList<>();
        List<Phrase> can = List.of(push(Sign.SELF), state(Sign.SELF, Sign.SWIFTNESS), state(Sign.SELF, Sign.NIGHT_SIGHT), state(Sign.SELF, Sign.INVISIBILITY),
                state(Sign.SELF, Sign.PARSIMONY), state(Sign.SELF, Sign.CONSERVATION));
        // Nobody is hurt, and there is no creature around.
        List<Phrase> cannot = List.of(state(Sign.SELF, Sign.HEAL), push(Sign.CREATURES), state(Sign.CREATURES, Sign.HEAL), state(Sign.CREATURES, Sign.SWIFTNESS),
                state(Sign.CREATURES, Sign.WITHERING), state(Sign.CREATURES, Sign.SOUL_BIND));
        int tried = 0;
        for (Phrase one : can) {
            for (Phrase other : cannot) {
                for (List<Phrase> both : List.of(List.of(one, other), List.of(other, one))) {
                    ServerPlayer player = player(helper);
                    Optional<ItemStack> talisman = inscribed(player, both);
                    if (talisman.isEmpty()) {
                        continue;
                    }
                    tried++;
                    int before = items(player);
                    ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman.get(), player);
                    if (result.success() || items(player) != before || !player.getActiveEffects().isEmpty() || !player.getDeltaMovement().equals(Vec3.ZERO)) {
                        halves.add(both.stream().map(CastCheckGameTests::name).toList() + " " + result.messageKey());
                    }
                }
            }
        }
        MathMod.LOGGER.info("castcheck pairs: {} tried, {} by half: {}", tried, halves.size(), halves);
        helper.assertTrue(tried > 0 && halves.isEmpty(), halves.size() + " of " + tried + " acted by half: " + halves);
        helper.succeed();
    }

    /** More life leaves room for a cure, even in full health, so this pair still acts whole. */
    @GameTest(template = "empty")
    public static void castCheckLetsMoreLifeBeFilled(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        float full = player.getHealth();
        ItemStack talisman = talisman(player, state(Sign.SELF, Sign.INFUSION), state(Sign.SELF, Sign.HEAL));
        ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, player);
        helper.assertTrue(result.success() && player.getHealth() > full, "the new life is filled: " + result + " " + player.getHealth());
        player.getCooldowns().removeCooldown(talisman.getItem());
        int before = items(player);
        player.setHealth(player.getMaxHealth());
        ProgramExecutionResult again = ProgrammedTalismanItem.cast(talisman, player);
        helper.assertTrue(!again.success() && items(player) == before, "nothing is left to fill, so nothing is paid: " + again);
        helper.succeed();
    }

    /** The first cure can leave nothing to do for the second. The magic acted, so it is paid. */
    @GameTest(template = "empty")
    public static void castCheckGivesNoFreeCure(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setHealth(player.getMaxHealth() - 1.0F);
        ItemStack talisman = talisman(player, push(Sign.SELF), state(Sign.SELF, Sign.HEAL), state(Sign.SELF, Sign.HEAL));
        int before = items(player);
        ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, player);
        helper.assertTrue(result.success() && items(player) < before && player.getCooldowns().isOnCooldown(talisman.getItem()), "a push and two cures act and are paid: " + result + " " + player.getHealth());
        helper.succeed();
    }

    /** An Anchor takes the offering only when what comes after it can be done. */
    @GameTest(template = "empty")
    public static void castCheckKeepsTheOffering(GameTestHelper helper) {
        Vec3 origin = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        ItemEntity offering = new ItemEntity(helper.getLevel(), origin.x, origin.y, origin.z, new ItemStack(Items.AMETHYST_SHARD, 8), 0.0D, 0.0D, 0.0D);
        offering.setNoGravity(true);
        helper.getLevel().addFreshEntity(offering);
        ProgramGraph graph = new ProgramGraph(List.of(
                new ProgramNode("here", "mathmod:anchor_origin"),
                new ProgramNode("offer", "mathmod:consume_nearby_item", Map.of("item", "minecraft:amethyst_shard", "count", "1")),
                new ProgramNode("give", "mathmod:spawn_item", Map.of("item", "mathmod:no_such_item"))),
                List.of(new ProgramEdge("here", "offer", "position"), new ProgramEdge("offer", "give", "position")), "give", 64);
        ProgramExecutionResult result = ProgramExecutor.executeFromAnchor(graph, helper.getLevel(), origin);
        int left = offering.getItem().getCount();
        offering.discard();
        helper.assertTrue(!result.success() && left == 8, "nothing comes of it, so nothing is taken: " + left + " " + result);
        helper.succeed();
    }

    private static Phrase push(Sign who) {
        return new Phrase(Kind.PUSH, Spot.CENTER, List.of(new Answer.Symbol(who, 0), new Answer.Symbol(Sign.UP, 0), new Answer.Symbol(Sign.IMPULSE, 4)), null);
    }

    private static Phrase state(Sign who, Sign state) {
        return new Phrase(Kind.KEEP, Spot.CENTER, List.of(new Answer.Symbol(who, 0), new Answer.Symbol(state, 0), new Answer.Usual(), new Answer.Usual()), null);
    }

    private static String name(Phrase phrase) {
        return phrase.who() + " " + (phrase.kind() == Kind.PUSH ? "PUSH" : phrase.state());
    }

    private static ItemStack talisman(ServerPlayer player, Phrase... phrases) {
        return inscribed(player, List.of(phrases)).orElseThrow();
    }

    /** One with a Cipher of these phrases, and twice what it costs in the bag of its owner. Empty for a Cipher that no talisman takes. */
    private static Optional<ItemStack> inscribed(ServerPlayer player, List<Phrase> phrases) {
        double until = phrases.stream().anyMatch(phrase -> phrase.who() == Sign.CREATURES) ? 4.0D : 0.0D;
        ChalkFunction function = new ChalkFunction(phrases, List.of(), until, 0.0D, Optional.empty());
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        if (!CipherTalisman.inscribe(player, talisman, new Cipher("test", "Teste", "Ada", Optional.empty(), List.of(), function)).valid()) {
            return Optional.empty();
        }
        ProgramGraph graph = ProgramStorage.get(talisman).orElseThrow();
        for (ProgramCostLine line : PlayerProgramCosts.planFor(player, graph, ProgramResources.get(talisman)).lines()) {
            player.getInventory().add(new ItemStack(ItemSelectors.exactItem(line.selector()), line.quantity() * 2));
        }
        return Optional.of(talisman);
    }

    private static int items(ServerPlayer player) {
        return player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(1.5D, 60.0D, 1.5D)));
        player.setDeltaMovement(Vec3.ZERO);
        player.getInventory().clearContent();
        return player;
    }
}
