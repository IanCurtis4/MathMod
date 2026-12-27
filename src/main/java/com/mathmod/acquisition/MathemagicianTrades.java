package com.mathmod.acquisition;

import com.mathmod.manuscript.ManuscriptDefinitions;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModVillagers;
import com.mathmod.tables.TradeList;
import com.mathmod.tables.TradeReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What the Mathemagician trades. Every level has one listing of its own and, from level 2, one manuscript:
 * the game picks two per level, so both always appear when there is a manuscript to sell. The common ones are in a data file,
 * and the game asks for all of them again after each reload.
 */
public final class MathemagicianTrades {
    private MathemagicianTrades() {
    }

    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != ModVillagers.MATHEMAGICIAN.get()) {
            return;
        }
        for (int level = 2; level <= 5; level++) {
            listings(event, level).add(new ManuscriptSale(level));
        }
        TradeList.now().exchanges().forEach(exchange -> listings(event, exchange.level()).add(new Goods(exchange)));
    }

    private static List<VillagerTrades.ItemListing> listings(VillagerTradesEvent event, int level) {
        return event.getTrades().computeIfAbsent(level, ignored -> new ArrayList<>());
    }

    /** A plain exchange. With more than one result, each villager settles on one of them. */
    private record Goods(TradeList.Exchange exchange) implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            ManuscriptAcquisitionConfig config = ManuscriptDefinitions.acquisitionConfig();
            if (!(exchange.withoutTrades() ? config.mathematicianProfessionEnabled() : config.effectiveTradesEnabled())) {
                return null;
            }
            TradeList.Goods given = exchange.gives().get(random.nextInt(exchange.gives().size()));
            return new MerchantOffer(new ItemCost(TradeReloadListener.item(exchange.asks()), exchange.asks().count()),
                    new ItemStack(TradeReloadListener.item(given), given.count()), exchange.maxUses(), exchange.villagerXp(), (float) exchange.multiplier());
        }
    }

    private record ManuscriptSale(int level) implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            ManuscriptAcquisitionConfig config = ManuscriptDefinitions.acquisitionConfig();
            if (!config.effectiveTradesEnabled()) {
                return null;
            }
            Optional<ManuscriptAcquisitionSnapshot.Candidate> candidate = MathemagicianTradeCatalog.offersForLevel(
                    ManuscriptDefinitions.acquisitionSnapshot(),
                    trader.getUUID(),
                    ManuscriptDefinitions.acquisitionGeneration(),
                    level
            ).stream().findFirst();
            if (candidate.isEmpty()) {
                return null;
            }
            return createManuscriptOffer(candidate.orElseThrow());
        }
    }

    static MerchantOffer createManuscriptOffer(ManuscriptAcquisitionSnapshot.Candidate candidate) {
        ManuscriptTradeDefinition trade = candidate.trade().orElseThrow();
        ItemStack manuscript = new ItemStack(ModItems.FIELD_MANUSCRIPT.get());
        manuscript.set(ModDataComponents.MANUSCRIPT_ID.get(), candidate.manuscriptId().toString());
        manuscript.set(ModDataComponents.MATHEMAGICIAN_TRADE.get(), candidate.id().toString());
        Optional<ItemCost> secondCost = trade.requiresBook()
                ? Optional.of(new ItemCost(Items.BOOK))
                : Optional.empty();
        return new MerchantOffer(
                new ItemCost(Items.EMERALD, trade.emeraldCost()),
                secondCost,
                manuscript,
                trade.maxUses(),
                trade.villagerXp(),
                0.05F
        );
    }
}
