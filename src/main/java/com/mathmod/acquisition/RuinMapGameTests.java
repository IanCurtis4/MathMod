package com.mathmod.acquisition;

import com.mathmod.MathMod;
import com.mathmod.registry.ModVillagers;
import com.mathmod.ruin.Ruin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

/** The map to a ruin. The world of these tests is flat and has none, so the visual check follows a map to one. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RuinMapGameTests {
    private RuinMapGameTests() {
    }

    private static Villager villager(GameTestHelper helper, VillagerProfession profession, int level) {
        Villager villager = new Villager(EntityType.VILLAGER, helper.getLevel());
        villager.setPos(helper.absolutePos(BlockPos.ZERO).getCenter());
        villager.setVillagerData(new VillagerData(VillagerType.PLAINS, profession, level));
        return villager;
    }

    @GameTest(template = "empty", timeoutTicks = 800, batch = "ruin_maps")
    public static void withoutARuinThereIsNoMap(GameTestHelper helper) {
        helper.assertFalse(RuinMaps.looks(villager(helper, ModVillagers.MATHEMAGICIAN.get(), 2)), "a beginner knows of no ruins");
        helper.assertFalse(RuinMaps.looks(villager(helper, VillagerProfession.CARTOGRAPHER, 5)), "other villagers do not either");
        Villager villager = villager(helper, ModVillagers.MATHEMAGICIAN.get(), 3);
        int before = villager.getOffers().size();
        helper.assertTrue(before == 2 && RuinMaps.looks(villager), "at level 3 it looks for one, and still has both other offers: " + before);
        villager.setNoAi(true);
        helper.getLevel().addFreshEntity(villager);
        helper.succeedWhen(() -> {
            helper.assertTrue(villager.getPersistentData().contains(RuinMaps.SEARCHED), "it is still looking");
            helper.assertTrue(!RuinMaps.sells(villager), "there is no ruin, so there is no empty map");
        helper.assertTrue(villager.getPersistentData().getInt(RuinMaps.SEARCHED) == RuinMapSettings.current().searchBlocks() && !RuinMaps.looks(villager), "and it does not look again and again");
            villager.discard();
        });
    }

    @GameTest(template = "empty")
    public static void theMapStaysOnOffer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = villager(helper, ModVillagers.MATHEMAGICIAN.get(), 3);
        ItemStack map = RuinMaps.map(level, new BlockPos(1_600, 0, -800), Ruin.CHOIR);
        var marks = map.get(DataComponents.MAP_DECORATIONS).decorations().values();
        helper.assertTrue(marks.size() == 1 && marks.iterator().next().type().is(MapDecorationTypes.RED_X.unwrapKey().orElseThrow())
                && marks.iterator().next().x() == 1_600.0D && marks.iterator().next().z() == -800.0D, "a cross where the ruin is: " + marks);
        villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 12), Optional.of(new ItemCost(Items.COMPASS)), map, 3, 10, 0.2F));
        MathemagicianOfferReconciler.reconcile(villager);
        MathemagicianOfferReconciler.reconcile(villager);
        helper.assertTrue(villager.getOffers().stream().filter(RuinMaps::is).count() == 1L && !RuinMaps.looks(villager), "a new look at the offers keeps the map, and makes no second one");
        helper.succeed();
    }

    /** What is bought is never sold for as much, so nothing here makes emeralds out of nothing. */
    @GameTest(template = "empty")
    public static void nobodyBuysTheMapBack(GameTestHelper helper) {
        for (VillagerProfession profession : BuiltInRegistries.VILLAGER_PROFESSION) {
            for (int level = 1; level <= VillagerData.MAX_VILLAGER_LEVEL; level++) {
                for (MerchantOffer offer : villager(helper, profession, level).getOffers()) {
                    helper.assertFalse(offer.getBaseCostA().is(Items.FILLED_MAP) || offer.getCostB().is(Items.FILLED_MAP), profession + " buys maps");
                }
            }
        }
        helper.succeed();
    }
}
