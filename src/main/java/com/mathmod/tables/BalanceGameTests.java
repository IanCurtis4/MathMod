package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.acquisition.MathemagicianTrades;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.network.BalancePayload;
import com.mathmod.program.CatalystWear;
import com.mathmod.program.ProgramCosts;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramSaturation;
import com.mathmod.program.ProgramStorage;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModVillagers;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Prices, ranges and trades of a pack, in the magic that already exists. Everything happens within one tick, so no other test sees them. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BalanceGameTests {
    private BalanceGameTests() {
    }

    /** Runs this while the server has these files. Each one is only the inside of its object. */
    public static void with(String prices, String ranges, Runnable test) {
        Balance.publish(Balance.parsePrices(JsonParser.parseString("{'schema_version':1," + prices + "}")), Balance.parseRanges(JsonParser.parseString("{'schema_version':1," + ranges + "}")));
        try {
            test.run();
        } finally {
            Balance.reset();
        }
    }

    /** The desk, the resources screen and the talisman ask the same place, so a new price is the same in all of them. */
    @GameTest(template = "empty")
    public static void theTalismanPaysThePriceThatIsShown(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        helper.assertTrue(ProgramStorage.saveValidated(talisman, ProgramPresets.hop()).valid(), "hop must inscribe");
        player.setItemInHand(InteractionHand.MAIN_HAND, talisman);
        player.getInventory().add(new ItemStack(Items.FEATHER, 32));
        // The feather that the push asks for is one of energy. Witnesses give the rest.
        player.getInventory().add(new ItemStack(ModItems.PREPARED_WITNESSES.get("energy").get(), 32));
        helper.assertTrue(energy() == 1 && spent(helper, player, talisman) == 1, "with the prices of the mod it costs one feather");
        // 0.35 squared is 0.1225.
        with("'effect_strength':{'speed_squared_per_energy':0.05}", "'push':{}", () -> {
            int shown = energy();
            ProgramResources.set(talisman, ProgramResources.recommendedFor(ProgramPresets.hop(), Map.of("energy", 32)));
            int paid = spent(helper, player, talisman);
            helper.assertTrue(shown == 3 && paid == shown, "three of energy, shown and paid: " + shown + ", " + paid);
        });
        ProgramResources.set(talisman, ProgramResources.recommendedFor(ProgramPresets.hop()));
        helper.assertTrue(energy() == 1 && spent(helper, player, talisman) == 1, "and one again without the pack");
        helper.succeed();
    }

    private static int energy() {
        return ProgramCosts.attributeRequirementsFor(ProgramPresets.hop()).get("energy");
    }

    private static int spent(GameTestHelper helper, ServerPlayer player, ItemStack talisman) {
        int before = energyOf(player);
        player.getCooldowns().removeCooldown(talisman.getItem());
        ProgramExecutionResult cast = ProgrammedTalismanItem.cast(talisman, player);
        helper.assertTrue(cast.success(), "it works: " + cast);
        return before - energyOf(player);
    }

    private static int energyOf(ServerPlayer player) {
        return player.getInventory().countItem(Items.FEATHER) + player.getInventory().countItem(ModItems.PREPARED_WITNESSES.get("energy").get());
    }

    /** What is over the range is lowered and the player hears of it, as with the ranges of the mod. */
    @GameTest(template = "empty")
    public static void aNarrowerRangeHoldsAPushBack(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        ProgramStorage.saveValidated(talisman, ProgramPresets.hop());
        player.setItemInHand(InteractionHand.MAIN_HAND, talisman);
        player.getInventory().add(new ItemStack(Items.FEATHER, 8));
        with("'chalk':{}", "'push':{'self':0.2}", () -> {
            player.setDeltaMovement(0.0D, 0.0D, 0.0D);
            ProgramExecutionResult cast = ProgrammedTalismanItem.cast(talisman, player);
            List<ProgramSaturation> held = cast.saturations();
            helper.assertTrue(cast.success() && Math.abs(player.getDeltaMovement().y - 0.2D) < 1.0E-6D, "it goes as fast as the server lets it: " + player.getDeltaMovement());
            helper.assertTrue(held.size() == 1 && held.getFirst().applied() == 0.2D, "and says so: " + held);
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thePlayerGetsTheNumbersOfTheServer(GameTestHelper helper) {
        double[] own = Balance.prices();
        ByteBuf buffer = Unpooled.buffer();
        with("'catalysts':{'uses_per_unit':10}", "'sight':{'blink':12}", () -> BalancePayload.STREAM_CODEC.encode(buffer, BalancePayload.now()));
        helper.assertTrue(Arrays.equals(Balance.prices(), own) && new CatalystWear(Map.of()).castsUntilSpent("diamond", 1) == 64, "without the pack everything is as before");
        // As on a client, which has no pack.
        BalancePayload told = BalancePayload.STREAM_CODEC.decode(buffer);
        helper.assertTrue(buffer.readableBytes() == 0, "nothing of it is left over");
        Balance.publish(told.prices(), told.ranges());
        try {
            helper.assertTrue(new CatalystWear(Map.of()).castsUntilSpent("diamond", 1) == 10 && Ranges.BLINK.now() == 12.0D, "the player sees the numbers of the server");
        } finally {
            Balance.reset();
        }
        helper.assertTrue(Arrays.equals(Balance.prices(), own) && Ranges.BLINK.now() == 16.0D, "whoever leaves has the own numbers again");
        helper.succeed();
    }

    /** The game asks for the trades again after each reload. A villager keeps the offers that were already made. */
    @GameTest(template = "empty")
    public static void tradesComeFromTheFile(GameTestHelper helper) {
        Villager villager = new Villager(EntityType.VILLAGER, helper.getLevel());
        List<String> before = offers(villager);
        helper.assertTrue(before.contains("1 minecraft:emerald for 2 mathmod:chalk"), "those of the mod: " + before);
        TradeList.publish(TradeReloadListener.checked(TradeList.parse(JsonParser.parseString("""
                {'schema_version':1,'trades':[{'level':1,'asks':{'item':'minecraft:diamond','count':2},'gives':[{'item':'mathmod:chalk','count':16}],'max_uses':5,'villager_xp':3}]}"""))));
        try {
            helper.assertTrue(offers(villager).equals(List.of("2 minecraft:diamond for 16 mathmod:chalk")), "those of the pack, and no other common one: " + offers(villager));
        } finally {
            TradeList.reset();
        }
        helper.assertTrue(offers(villager).equals(before), "and those of the mod again");
        refused(helper, "'item':'minecraft:nothing_like_it'", "trades[0].asks.item: there is no item minecraft:nothing_like_it");
        refused(helper, "'item':'minecraft:ender_pearl','count':17", "trades[0].asks.count must be between 1 and 16 for minecraft:ender_pearl, got 17");
        helper.succeed();
    }

    private static void refused(GameTestHelper helper, String asks, String why) {
        TradeList list = TradeList.parse(JsonParser.parseString("{'schema_version':1,'trades':[{'level':1,'asks':{" + asks + "},'gives':[{'item':'mathmod:chalk'}],'max_uses':5,'villager_xp':3}]}"));
        try {
            TradeReloadListener.checked(list);
            helper.fail("it must be refused: " + why);
        } catch (IllegalArgumentException refusal) {
            helper.assertTrue(refusal.getMessage().equals(why), refusal.getMessage());
        }
    }

    /** Every common trade of the first level, as the game would ask for it. */
    private static List<String> offers(Villager villager) {
        Int2ObjectOpenHashMap<List<VillagerTrades.ItemListing>> trades = new Int2ObjectOpenHashMap<>();
        MathemagicianTrades.onVillagerTrades(new VillagerTradesEvent(trades, ModVillagers.MATHEMAGICIAN.get()));
        return trades.get(1).stream().map(listing -> listing.getOffer(villager, villager.getRandom())).map(BalanceGameTests::told).toList();
    }

    private static String told(MerchantOffer offer) {
        return offer.getBaseCostA().getCount() + " " + offer.getBaseCostA().getItem() + " for " + offer.getResult().getCount() + " " + offer.getResult().getItem();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        player.moveTo(helper.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        return player;
    }
}
