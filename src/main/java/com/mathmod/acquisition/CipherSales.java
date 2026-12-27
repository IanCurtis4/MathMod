package com.mathmod.acquisition;

import com.mathmod.cipher.SheetCipher;
import com.mathmod.cipher.WorldCipher;
import com.mathmod.cipher.WorldCiphers;
import com.mathmod.item.CipherSheets;
import com.mathmod.ruin.Ruin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The Cipher that a Mathemagician sells: one that a ruin of their land teaches, or one that no place teaches. Each villager
 * settles on one. Villagers who were in the world before learn theirs the same way.
 */
final class CipherSales {
    private static final float DISCOUNT = 0.05F;

    private CipherSales() {
    }

    /** What a villager of this land and level could sell. */
    static List<WorldCipher> known(VillagerType land, int level) {
        Set<String> places = RuinMaps.known(land).stream().map(Ruin::getSerializedName).collect(Collectors.toSet());
        return WorldCiphers.all().stream().filter(cipher -> cipher.sale().filter(sale -> sale.level() <= level).isPresent())
                .filter(cipher -> cipher.taught().isEmpty() || cipher.taught().stream().anyMatch(places::contains)).toList();
    }

    static boolean is(MerchantOffer offer) {
        return CipherSheets.on(offer.getResult()).filter(SheetCipher::world).isPresent();
    }

    /** Keeps an offer that is still good, takes away one that the data changed, and adds one where there is none. */
    static void reconcile(Villager villager) {
        List<MerchantOffer> good = known(villager.getVillagerData().getType(), villager.getVillagerData().getLevel()).stream().map(CipherSales::offer).toList();
        villager.getOffers().removeIf(offer -> is(offer) && good.stream().noneMatch(one -> same(one, offer)));
        if (!good.isEmpty() && villager.getOffers().stream().noneMatch(CipherSales::is)) {
            villager.getOffers().add(good.get(Math.floorMod(villager.getUUID().hashCode(), good.size())));
        }
    }

    private static MerchantOffer offer(WorldCipher cipher) {
        WorldCipher.Sale sale = cipher.sale().orElseThrow();
        return new MerchantOffer(new ItemCost(Items.EMERALD, sale.emeralds()), CipherSheets.sheet(cipher.cipher(), true).orElseThrow(), sale.uses(), sale.experience(), DISCOUNT);
    }

    private static boolean same(MerchantOffer one, MerchantOffer other) {
        return ItemStack.isSameItemSameComponents(one.getResult(), other.getResult()) && one.getBaseCostA().getCount() == other.getBaseCostA().getCount()
                && one.getMaxUses() == other.getMaxUses();
    }
}
