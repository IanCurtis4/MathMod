package com.mathmod.block;

import com.mathmod.MathMod;
import com.mathmod.alloy.AlloyContent;
import com.mathmod.alloy.AlloyTools;
import com.mathmod.alloy.Sheet;
import com.mathmod.program.CatalystWear;
import com.mathmod.program.PlayerProgramCosts;
import com.mathmod.program.ProgramCostPlan;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import java.util.Optional;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.Map;

/** A pedestal serves the casts around it, near a table or an Anchor, at half the wear. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WitnessPedestalGameTests {
    private static final String MATRIX = "homuncular_matrix";

    private WitnessPedestalGameTests() {
    }

    @GameTest(template = "empty")
    public static void catalystOnAPedestalPaysAtHalfTheWear(GameTestHelper helper) {
        BlockPos pedestal = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos table = pedestal.east(2);
        ServerPlayer player = player(helper, pedestal);
        try {
            place(helper, pedestal, new ItemStack(ModItems.HOMUNCULAR_MATRIX.get()));
            fund(player);
            helper.assertTrue(!plan(player).success(), "a pedestal alone, with no table or Anchor, must not serve");
            helper.getLevel().setBlockAndUpdate(table, ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState());
            helper.assertTrue(plan(player).success(), "the table must put the pedestal to use");

            cast(helper, player);
            helper.assertTrue(player.getData(ModAttachments.CATALYST_WEAR).castsUntilSpent(MATRIX, 0, 1) == 127,
                    "one cast must add half a use");
            player.setData(ModAttachments.CATALYST_WEAR, new CatalystWear(Map.of(MATRIX, 63, MATRIX + "#half", 1)));
            cast(helper, player);
            helper.assertTrue(entity(helper, pedestal).item().isEmpty(), "the last use must take the unit off the pedestal");
            helper.assertTrue(player.getData(ModAttachments.CATALYST_WEAR).uses().isEmpty(), "the count must restart");
            fund(player);
            player.removeAllEffects();
            helper.assertTrue(!plan(player).success(), "an empty pedestal must not serve");

            ItemStack alloy = AlloyTools.of(new ItemStack(ModItems.ALLOY_INGOT.get()), new AlloyContent(List.of(new AlloyContent.Share(ModItems.HOMUNCULAR_MATRIX.getId(), 8)), false,
                    new Sheet(5.0D, 4.0D, 0.2D, 0.1D, 5.0D, 5.0D, Optional.empty(), 0)));
            entity(helper, pedestal).setItem(alloy);
            player.setData(ModAttachments.CATALYST_WEAR, new CatalystWear(Map.of(MATRIX, 63, MATRIX + "#half", 1)));
            cast(helper, player);
            helper.assertTrue(entity(helper, pedestal).item().is(ModItems.ALLOY_INGOT.get()), "an alloy with two lives must outlive the first");
            player.setData(ModAttachments.CATALYST_WEAR, new CatalystWear(Map.of(MATRIX, 63, MATRIX + "#half", 1)));
            cast(helper, player);
            helper.assertTrue(entity(helper, pedestal).item().isEmpty(), "and not the second");
        } finally {
            clear(helper, pedestal, table);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void refusedCastReturnsTheCatalystToThePedestal(GameTestHelper helper) {
        BlockPos pedestal = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos anchor = pedestal.east(2);
        ServerPlayer player = player(helper, pedestal);
        try {
            place(helper, pedestal, new ItemStack(ModItems.HOMUNCULAR_MATRIX.get()));
            helper.getLevel().setBlockAndUpdate(anchor, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            fund(player);
            CatalystWear worn = new CatalystWear(Map.of(MATRIX, 63, MATRIX + "#half", 1));
            player.setData(ModAttachments.CATALYST_WEAR, worn);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0));
            helper.assertTrue(!ProgramExecutor.execute(talisman(), player).success(), "an active defense must refuse renewal");
            helper.assertTrue(entity(helper, pedestal).item().is(ModItems.HOMUNCULAR_MATRIX.get()), "the unit must be back on the pedestal");
            helper.assertTrue(player.getData(ModAttachments.CATALYST_WEAR).equals(worn), "a refused cast must not add wear");

            player.setPos(player.position().add(0.0D, 5.0D, 0.0D));
            helper.assertTrue(PlayerProgramCosts.planFor(player, ProgramPresets.resistanceLemma(),
                    ProgramResources.recommendedFor(ProgramPresets.resistanceLemma())).modifiers().pedestals().isEmpty(),
                    "a pedestal out of reach must not serve");
        } finally {
            clear(helper, pedestal, anchor);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thePedestalHoldsOneCatalyst(GameTestHelper helper) {
        BlockPos pedestal = helper.absolutePos(new BlockPos(1, 2, 1));
        ServerPlayer player = player(helper, pedestal);
        try {
            place(helper, pedestal, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FEATHER, 2));
            use(helper, player, pedestal);
            helper.assertTrue(entity(helper, pedestal).item().isEmpty(), "a witness that is spent must be refused");

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.QUARTZ, 3));
            use(helper, player, pedestal);
            helper.assertTrue(entity(helper, pedestal).item().getCount() == 1 && player.getMainHandItem().getCount() == 2,
                    "one unit must move from the hand to the pedestal");
            helper.assertTrue(helper.getLevel().getBlockState(pedestal).getAnalogOutputSignal(helper.getLevel(), pedestal) == 15,
                    "a comparator must see the item");
            use(helper, player, pedestal);
            helper.assertTrue(entity(helper, pedestal).item().isEmpty() && player.getInventory().countItem(Items.QUARTZ) == 3,
                    "using it again must give the item back");

            use(helper, player, pedestal);
            helper.getLevel().setBlockAndUpdate(pedestal, Blocks.AIR.defaultBlockState());
            var dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pedestal).inflate(1.5D),
                    entity -> entity.getItem().is(Items.QUARTZ));
            helper.assertTrue(dropped.size() == 1, "breaking the pedestal must drop its item");
            dropped.forEach(ItemEntity::discard);
        } finally {
            clear(helper, pedestal);
        }
        helper.succeed();
    }

    private static ProgramCostPlan plan(ServerPlayer player) {
        var graph = ProgramPresets.resistanceLemma();
        return PlayerProgramCosts.planFor(player, graph, ProgramResources.recommendedFor(graph));
    }

    private static void cast(GameTestHelper helper, ServerPlayer player) {
        player.removeAllEffects();
        fund(player);
        helper.assertTrue(ProgramExecutor.execute(talisman(), player).success(), "the cast must succeed");
    }

    private static ItemStack talisman() {
        ItemStack stack = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        ProgramStorage.saveValidated(stack, ProgramPresets.resistanceLemma());
        return stack;
    }

    /** What the proof spends, without its catalyst. */
    private static void fund(ServerPlayer player) {
        player.getInventory().clearContent();
        player.getInventory().items.set(0, new ItemStack(ModItems.VITAL_SALT.get()));
        player.getInventory().items.set(1, new ItemStack(Items.COPPER_INGOT));
    }

    private static void place(GameTestHelper helper, BlockPos pos, ItemStack item) {
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.WITNESS_PEDESTAL.get().defaultBlockState());
        entity(helper, pos).setItem(item);
    }

    private static WitnessPedestalBlockEntity entity(GameTestHelper helper, BlockPos pos) {
        return (WitnessPedestalBlockEntity) helper.getLevel().getBlockEntity(pos);
    }

    private static void clear(GameTestHelper helper, BlockPos... blocks) {
        for (BlockPos pos : blocks) {
            if (helper.getLevel().getBlockEntity(pos) instanceof WitnessPedestalBlockEntity pedestal) {
                pedestal.setItem(ItemStack.EMPTY);
            }
            helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos pedestal) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        player.setPos(Vec3.atBottomCenterOf(pedestal).add(0.0D, 0.0D, 1.5D));
        return player;
    }

    /** The same order the game follows: the held item first, then the block itself. */
    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var state = helper.getLevel().getBlockState(pos);
        if (!state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            state.useWithoutItem(helper.getLevel(), player, hit);
        }
    }
}
