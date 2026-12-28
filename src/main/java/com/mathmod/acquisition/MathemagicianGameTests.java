package com.mathmod.acquisition;

import com.mathmod.MathMod;
import com.mathmod.cipher.Cipher;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.fold.FoldedMagic;
import com.mathmod.item.CipherSheets;
import net.minecraft.world.item.trading.ItemCost;
import java.util.Map;
import java.util.Optional;
import com.mathmod.manuscript.ManuscriptDefinitions;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModPoiTypes;
import com.mathmod.registry.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** How a villager becomes a Mathemagician, and what each level trades. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MathemagicianGameTests {
    private MathemagicianGameTests() {
    }

    @GameTest(template = "empty", batch = "mathemagician_job", timeoutTicks = 400)
    public static void joblessVillagerTakesTheJobAtTheTable(GameTestHelper helper) {
        // Walled in beside the table: a villager that strolls away can take longer than the test to come back.
        // The villager stands on the origin of the test, the only place whose chunk is sure to tick it.
        BlockPos home = new BlockPos(0, 2, 0);
        BlockPos table = home.east();
        List<BlockPos> walls = List.of(table.below(), home.below(), table.above(), home.west(), home.west().above(),
                home.north(), home.north().above(), home.south(), home.south().above());
        walls.forEach(wall -> helper.setBlock(wall, Blocks.STONE));
        helper.setBlock(table, ModBlocks.DEMONSTRATION_TABLE.get());
        Villager villager = helper.spawn(EntityType.VILLAGER, home);
        helper.succeedWhen(() -> {
            helper.assertTrue(villager.getVillagerData().getProfession() == ModVillagers.MATHEMAGICIAN.get(),
                    "a jobless villager beside a free table must become a Mathemagician");
            villager.discard();
            helper.setBlock(table, Blocks.AIR);
            walls.forEach(wall -> helper.setBlock(wall, Blocks.AIR));
        });
    }

    @GameTest(template = "empty")
    public static void everyLevelTradesItsOwnGoods(GameTestHelper helper) {
        ManuscriptAcquisitionConfig before = ManuscriptDefinitions.acquisitionConfig();
        try {
            configure(before, true, true);
            List<MerchantOffer> first = goods(helper, 1);
            helper.assertTrue(first.size() == 2, "level 1 must have two exchanges, got " + first.size());
            helper.assertTrue(first.stream().anyMatch(offer -> exchanges(offer, Items.PAPER, 24, Items.EMERALD, 1)),
                    "level 1 must still buy paper");
            helper.assertTrue(first.stream().anyMatch(offer -> exchanges(offer, Items.EMERALD, 1, ModItems.CHALK.get(), 2)),
                    "level 1 must sell chalk");
            helper.assertTrue(exchanges(only(helper, 2), Items.AMETHYST_SHARD, 10, Items.EMERALD, 1), "level 2 must buy amethyst");
            helper.assertTrue(exchanges(only(helper, 5), Items.EMERALD, 14, ModItems.NOCTILUCENT_LENS.get(), 1),
                    "level 5 must sell the lens");

            Set<Item> witnesses = ModItems.PREPARED_WITNESSES.values().stream().map(item -> (Item) item.get())
                    .collect(Collectors.toSet());
            Set<Item> materials = Set.of(ModItems.VITAL_SALT.get(), ModItems.MERCURIAL_DRAUGHT.get(), ModItems.UMBRAL_POWDER.get());
            Set<Item> soldAtThree = new HashSet<>();
            Set<Item> soldAtFour = new HashSet<>();
            for (int i = 0; i < 200; i++) {
                MerchantOffer three = only(helper, 3);
                soldAtThree.add(three.getResult().getItem());
                helper.assertTrue(exchanges(three, Items.EMERALD, 1, three.getResult().getItem(), 4), "level 3 must sell 4 witnesses");
                MerchantOffer four = only(helper, 4);
                soldAtFour.add(four.getResult().getItem());
                helper.assertTrue(exchanges(four, Items.EMERALD, 2, four.getResult().getItem(), 1), "level 4 must sell one material");
            }
            helper.assertTrue(soldAtThree.equals(witnesses), "villagers must differ in the witness they sell, got " + soldAtThree);
            helper.assertTrue(soldAtFour.equals(materials), "villagers must differ in the material they sell, got " + soldAtFour);
        } finally {
            ManuscriptDefinitions.refreshAcquisitionConfig(before);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theConfigTurnsTradesAndProfessionOff(GameTestHelper helper) {
        ManuscriptAcquisitionConfig before = ManuscriptDefinitions.acquisitionConfig();
        var table = helper.getLevel().registryAccess()
                .registryOrThrow(Registries.POINT_OF_INTEREST_TYPE)
                .getHolderOrThrow(ModPoiTypes.DEMONSTRATION_TABLE.getKey());
        VillagerProfession profession = ModVillagers.MATHEMAGICIAN.get();
        try {
            configure(before, true, true);
            helper.assertTrue(VillagerProfession.NONE.acquirableJobSite().test(table), "jobless villagers must look for the table");
            helper.assertTrue(profession.heldJobSite().test(table) && profession.acquirableJobSite().test(table),
                    "the table must be the Mathemagician's workplace");

            configure(before, true, false);
            helper.assertTrue(goods(helper, 1).size() == 1, "without trades only the paper exchange stays");
            for (int level = 2; level <= 5; level++) {
                helper.assertTrue(villager(helper, level).getOffers().isEmpty(), "without trades level " + level + " must be empty");
            }

            configure(before, false, true);
            helper.assertFalse(profession.heldJobSite().test(table), "a disabled profession must not be given at the table");
            for (int level = 1; level <= 5; level++) {
                helper.assertTrue(villager(helper, level).getOffers().isEmpty(), "a disabled profession must not trade");
            }
        } finally {
            ManuscriptDefinitions.refreshAcquisitionConfig(before);
        }
        helper.succeed();
    }

    /** Also a villager who was there before there were Ciphers to sell. */
    @GameTest(template = "empty")
    public static void aVillagerSellsACipherOfTheirLand(GameTestHelper helper) {
        ManuscriptAcquisitionConfig before = ManuscriptDefinitions.acquisitionConfig();
        try {
            configure(before, true, true);
            Map<VillagerType, Set<String>> lands = Map.of(VillagerType.PLAINS, Set.of("mathmod:vigor"), VillagerType.SAVANNA, Set.of("mathmod:census"),
                    VillagerType.DESERT, Set.of("mathmod:stride", "mathmod:tide"), VillagerType.TAIGA, Set.of("mathmod:rampart", "mathmod:tide"), VillagerType.SNOW, Set.of("mathmod:thrift"));
            lands.forEach((land, ciphers) -> {
                Set<String> sold = new HashSet<>();
                for (int i = 0; i < 40; i++) {
                    Villager villager = villager(helper, 2);
                    villager.setVillagerData(villager.getVillagerData().setType(land));
                    int goods = villager.getOffers().size();
                    MathemagicianOfferReconciler.reconcile(villager);
                    MathemagicianOfferReconciler.reconcile(villager);
                    List<MerchantOffer> offers = villager.getOffers().stream().filter(CipherSales::is).toList();
                    helper.assertTrue(offers.size() == 1 && villager.getOffers().size() > goods, "one Cipher, and the rest stays: " + offers.size());
                    helper.assertTrue(exchanges(offers.getFirst(), Items.EMERALD, 8, ModItems.RITUAL_SHEET.get(), 1), "for eight emeralds");
                    List<MerchantOffer> folded = villager.getOffers().stream().filter(CipherSales::isFolded).toList();
                    helper.assertTrue(folded.size() == (land == VillagerType.SAVANNA ? 0 : 1) && folded.stream().allMatch(offer -> exchanges(offer, Items.EMERALD, 3, ModItems.RITUAL_SHEET.get(), 1)
                            && ciphers.contains(FoldedMagic.on(offer.getResult()).orElseThrow().cipher().orElseThrow().id())), "and one that works once, but no count: " + land + folded.size());
                    sold.add(CipherSheets.on(offers.getFirst().getResult()).orElseThrow().cipher().orElseThrow().id());
                }
                helper.assertTrue(sold.equals(ciphers), "of the land " + land + ": " + sold);
            });
            Villager apprentice = villager(helper, 1);
            MathemagicianOfferReconciler.reconcile(apprentice);
            helper.assertTrue(apprentice.getOffers().stream().noneMatch(CipherSales::is), "not from the first level on");

            // One that the data does not have any more is no longer sold.
            Villager villager = villager(helper, 2);
            Cipher gone = new Cipher("mathmod:gone", "Gone", "", Optional.empty(), List.of(), ChalkFunction.FIRST);
            villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 8), CipherSheets.sheet(gone, true).orElseThrow(), 3, 10, 0.05F));
            MathemagicianOfferReconciler.reconcile(villager);
            helper.assertTrue(villager.getOffers().stream().filter(CipherSales::is).map(offer -> CipherSheets.on(offer.getResult()).orElseThrow().cipher().orElseThrow().id()).toList()
                    .equals(List.of("mathmod:vigor")), "a good one takes its place");
        } finally {
            ManuscriptDefinitions.refreshAcquisitionConfig(before);
        }
        helper.succeed();
    }

    private static void configure(ManuscriptAcquisitionConfig before, boolean profession, boolean trades) {
        ManuscriptDefinitions.refreshAcquisitionConfig(new ManuscriptAcquisitionConfig(
                before.manuscriptLootEnabled(), profession, trades, before.mathematicianHouseEnabled(),
                before.surplusPolicy(), before.villageLootChanceNumerator(), before.villageLootChanceDenominator()));
    }

    /** What a new villager of that level offers, apart from manuscripts. */
    private static List<MerchantOffer> goods(GameTestHelper helper, int level) {
        return villager(helper, level).getOffers().stream()
                .filter(offer -> !offer.getResult().has(ModDataComponents.MATHEMAGICIAN_TRADE.get())).toList();
    }

    private static MerchantOffer only(GameTestHelper helper, int level) {
        List<MerchantOffer> goods = goods(helper, level);
        helper.assertTrue(goods.size() == 1, "level " + level + " must have one exchange besides manuscripts, got " + goods.size());
        return goods.getFirst();
    }

    private static boolean exchanges(MerchantOffer offer, Item cost, int costCount, Item result, int resultCount) {
        return offer.getBaseCostA().is(cost) && offer.getBaseCostA().getCount() == costCount && offer.getCostB().isEmpty()
                && offer.getResult().is(result) && offer.getResult().getCount() == resultCount;
    }

    private static Villager villager(GameTestHelper helper, int level) {
        Villager villager = new Villager(EntityType.VILLAGER, helper.getLevel());
        villager.setVillagerData(new VillagerData(VillagerType.PLAINS, ModVillagers.MATHEMAGICIAN.get(), level));
        return villager;
    }
}
