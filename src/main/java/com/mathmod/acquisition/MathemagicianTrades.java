package com.mathmod.acquisition;

import com.mathmod.manuscript.ManuscriptDefinitions;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModVillagers;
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
 * the game picks two per level, so both always appear when there is a manuscript to sell.
 */
public final class MathemagicianTrades {
    private MathemagicianTrades() {
    }

    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != ModVillagers.MATHEMAGICIAN.get()) {
            return;
        }
        listings(event, 1).add(new PaperBuyback());
        for (int level = 2; level <= 5; level++) {
            listings(event, level).add(new ManuscriptSale(level));
        }
        listings(event, 1).add(sale(1, List.of(new ItemStack(ModItems.CHALK.get(), 2)), 12, 1));
        listings(event, 2).add(new Goods(
                new ItemCost(Items.AMETHYST_SHARD, 10), List.of(new ItemStack(Items.EMERALD)), 12, 10));
        listings(event, 3).add(sale(1, ModItems.PREPARED_WITNESSES.values().stream()
                .map(witness -> new ItemStack(witness.get(), 4)).toList(), 12, 10));
        listings(event, 4).add(sale(2, List.of(
                new ItemStack(ModItems.VITAL_SALT.get()),
                new ItemStack(ModItems.MERCURIAL_DRAUGHT.get()),
                new ItemStack(ModItems.UMBRAL_POWDER.get())), 12, 15));
        listings(event, 5).add(sale(14, List.of(new ItemStack(ModItems.NOCTILUCENT_LENS.get())), 3, 30));
    }

    private static List<VillagerTrades.ItemListing> listings(VillagerTradesEvent event, int level) {
        return event.getTrades().computeIfAbsent(level, ignored -> new ArrayList<>());
    }

    private static Goods sale(int emeralds, List<ItemStack> results, int maxUses, int villagerXp) {
        return new Goods(new ItemCost(Items.EMERALD, emeralds), results, maxUses, villagerXp);
    }

    /** A plain exchange. With more than one result, each villager settles on one of them. */
    private record Goods(ItemCost cost, List<ItemStack> results, int maxUses, int villagerXp)
            implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            if (!ManuscriptDefinitions.acquisitionConfig().effectiveTradesEnabled()) {
                return null;
            }
            return new MerchantOffer(
                    cost, results.get(random.nextInt(results.size())).copy(), maxUses, villagerXp, 0.05F);
        }
    }

    private static final class PaperBuyback implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            if (!ManuscriptDefinitions.acquisitionConfig().mathematicianProfessionEnabled()) {
                return null;
            }
            return new MerchantOffer(
                    new ItemCost(Items.PAPER, 24),
                    new ItemStack(Items.EMERALD),
                    16,
                    2,
                    0.05F
            );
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
