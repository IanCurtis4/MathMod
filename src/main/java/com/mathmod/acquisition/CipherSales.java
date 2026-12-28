package com.mathmod.acquisition;

import com.mathmod.cipher.SheetCipher;
import com.mathmod.cipher.WorldCipher;
import com.mathmod.cipher.WorldCiphers;
import com.mathmod.fold.FoldedMagic;
import com.mathmod.item.CipherSheets;
import com.mathmod.ruin.Ruin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The Cipher that a Mathemagician sells: one that a ruin of their land teaches, or one that no place teaches. Each villager
 * settles on one, and on one that is folded, which works once and teaches nothing. Villagers who were in the world before learn theirs the same way.
 */
final class CipherSales {
    private static final float DISCOUNT = 0.05F;

    private CipherSales() {
    }

    /** What a villager of this land and level could sell. */
    static List<WorldCipher> known(VillagerType land, int level) {
        return known(land, level, WorldCipher::sale);
    }

    private static List<WorldCipher> known(VillagerType land, int level, Function<WorldCipher, Optional<WorldCipher.Sale>> sales) {
        Set<String> places = RuinMaps.known(land).stream().map(Ruin::getSerializedName).collect(Collectors.toSet());
        return WorldCiphers.all().stream().filter(cipher -> sales.apply(cipher).filter(sale -> sale.level() <= level).isPresent())
                .filter(cipher -> cipher.taught().isEmpty() || cipher.taught().stream().anyMatch(places::contains)).toList();
    }

    static boolean is(MerchantOffer offer) {
        return CipherSheets.on(offer.getResult()).filter(SheetCipher::world).isPresent();
    }

    static boolean isFolded(MerchantOffer offer) {
        return FoldedMagic.isOn(offer.getResult());
    }

    static void reconcile(Villager villager) {
        reconcile(villager, CipherSales::is, WorldCipher::sale, cipher -> CipherSheets.sheet(cipher.cipher(), true).stream());
        reconcile(villager, CipherSales::isFolded, WorldCipher::folded, cipher -> FoldedMagic.sheet(cipher.cipher()).stream());
    }

    /** Keeps an offer that is still good, takes away one that the data changed, and adds one where there is none. */
    private static void reconcile(Villager villager, Predicate<MerchantOffer> kind, Function<WorldCipher, Optional<WorldCipher.Sale>> sales, Function<WorldCipher, Stream<ItemStack>> goods) {
        List<MerchantOffer> good = known(villager.getVillagerData().getType(), villager.getVillagerData().getLevel(), sales).stream()
                .flatMap(cipher -> goods.apply(cipher).map(sheet -> offer(sales.apply(cipher).orElseThrow(), sheet))).toList();
        villager.getOffers().removeIf(offer -> kind.test(offer) && good.stream().noneMatch(one -> same(one, offer)));
        if (!good.isEmpty() && villager.getOffers().stream().noneMatch(kind)) {
            villager.getOffers().add(good.get(Math.floorMod(villager.getUUID().hashCode(), good.size())));
        }
    }

    private static MerchantOffer offer(WorldCipher.Sale sale, ItemStack sheet) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, sale.emeralds()), sheet, sale.uses(), sale.experience(), DISCOUNT);
    }

    private static boolean same(MerchantOffer one, MerchantOffer other) {
        return ItemStack.isSameItemSameComponents(one.getResult(), other.getResult()) && one.getBaseCostA().getCount() == other.getBaseCostA().getCount()
                && one.getMaxUses() == other.getMaxUses();
    }
}
