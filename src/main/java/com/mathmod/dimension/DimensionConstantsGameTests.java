package com.mathmod.dimension;

import com.mathmod.MathMod;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.ResourceSelection;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneAspect;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Server-side proof that range and rules follow the dimension (E3.7). */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DimensionConstantsGameTests {
    private DimensionConstantsGameTests() {
    }

    @GameTest(template = "empty")
    public static void sameProofReachesThreeLimitsInThreeDimensions(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getAbilities().instabuild = true;
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        helper.assertTrue(ProgramStorage.saveValidated(talisman, farSearch("mathmod:player_position")).valid(),
                "the search must inscribe");
        for (Map.Entry<ResourceKey<Level>, Double> expected
                : Map.of(Level.OVERWORLD, 8.0D, Level.NETHER, 16.0D, Level.END, 4.0D).entrySet()) {
            player.setServerLevel(level(helper, expected.getKey()));
            assertApplied(helper, ProgramExecutor.execute(talisman, player), expected);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anchorUsesTheDimensionItStandsIn(GameTestHelper helper) {
        for (Map.Entry<ResourceKey<Level>, Double> expected
                : Map.of(Level.OVERWORLD, 8.0D, Level.NETHER, 16.0D, Level.END, 4.0D).entrySet()) {
            assertApplied(helper, ProgramExecutor.executeFromAnchor(
                    farSearch("mathmod:anchor_origin"), level(helper, expected.getKey()), new Vec3(0.5D, 80.5D, 0.5D)), expected);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void forbiddenProofSpendsNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        helper.assertTrue(ProgramStorage.saveValidated(talisman, ProgramPresets.hop()).valid(), "hop must inscribe");
        ProgramResources.set(talisman, List.of(new ResourceSelection("feather", 1)));
        player.getInventory().items.set(0, new ItemStack(Items.FEATHER, 2));
        player.setServerLevel(level(helper, Level.NETHER));

        Map<String, DimensionConstants> original = DimensionConstantsServices.serverProfiles();
        Map<String, DimensionConstants> kineticForbidden = new HashMap<>(original);
        kineticForbidden.put("minecraft:the_nether",
                new DimensionConstants("minecraft:the_nether", 2.0D, Set.of(RuneAspect.KINETIC)));
        ProgramExecutionResult result;
        ProgramExecutionResult anchor;
        try {
            DimensionConstantsServices.publishServer(kineticForbidden);
            result = ProgrammedTalismanItem.cast(talisman, player);
            anchor = ProgramExecutor.executeFromAnchor(ProgramPresets.hop(), player.serverLevel(), Vec3.ZERO);
        } finally {
            DimensionConstantsServices.publishServer(original);
        }
        String forbidden = "item.mathmod.programmed_talisman.execute_dimension_blocked";
        helper.assertTrue(!result.success() && result.messageKey().equals(forbidden), "got " + result.messageKey());
        helper.assertTrue(result.messageArguments().size() == 3, "the message must name aspect, dimension and rune");
        helper.assertTrue(anchor.messageKey().equals(forbidden), "anchors must obey the dimension too");
        helper.assertTrue(player.getInventory().countItem(Items.FEATHER) == 2, "no material may be spent");
        helper.assertTrue(player.getData(ModAttachments.CATALYST_WEAR).uses().isEmpty(), "no catalyst may wear");
        helper.assertFalse(player.getCooldowns().isOnCooldown(talisman.getItem()), "no cooldown may start");
        helper.assertTrue(player.getDeltaMovement().equals(Vec3.ZERO), "no effect may happen");

        helper.assertTrue(ProgrammedTalismanItem.cast(talisman, player).success(),
                "the same cast must work once the aspect is allowed");
        helper.succeed();
    }

    /** The same leap goes farther in the End, for the same feather. */
    @GameTest(template = "empty")
    public static void aLeapIsStrongerInTheEnd(GameTestHelper helper) {
        double usual = 0.0D;
        for (ResourceKey<Level> dimension : List.of(Level.OVERWORLD, Level.END)) {
            ServerPlayer player = player(helper);
            ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
            helper.assertTrue(ProgramStorage.saveValidated(talisman, ProgramPresets.hop()).valid(), "hop must inscribe");
            ProgramResources.set(talisman, List.of(new ResourceSelection("feather", 1)));
            player.getInventory().items.set(0, new ItemStack(Items.FEATHER, 2));
            player.setServerLevel(level(helper, dimension));
            player.setDeltaMovement(Vec3.ZERO);
            helper.assertTrue(ProgrammedTalismanItem.cast(talisman, player).success(), "it must work in " + dimension.location());
            double speed = player.getDeltaMovement().length();
            if (dimension == Level.OVERWORLD) {
                usual = speed;
            } else {
                helper.assertTrue(Math.abs(speed - usual * 1.5D) < 1.0E-6D, "half as strong again: " + speed + " for " + usual);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shippedProfilesAreLoaded(GameTestHelper helper) {
        ResourceManager resources = helper.getLevel().getServer().getResourceManager();
        DimensionConstantsReloadListener.LoadResult loaded = DimensionConstantsReloadListener.load(resources);
        helper.assertTrue(loaded.rejected().isEmpty(), "shipped profiles must be valid");
        helper.assertTrue(loaded.profiles().equals(DimensionConstantsServices.serverProfiles()),
                "the server must publish what the datapacks define");
        helper.assertTrue(loaded.profiles().keySet().equals(
                Set.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end")), "three shipped profiles");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void invalidFileAffectsOnlyItsDimension(GameTestHelper helper) {
        ResourceManager resources = helper.getLevel().getServer().getResourceManager();
        Map<ResourceLocation, Resource> files = new HashMap<>(resources.listResources(
                DimensionConstantsReloadListener.PATH, location -> location.getPath().endsWith(".json")));
        ResourceLocation nether = ResourceLocation.withDefaultNamespace(
                DimensionConstantsReloadListener.PATH + "/the_nether.json");
        files.put(nether, new Resource(files.get(nether).source(),
                () -> new ByteArrayInputStream("{\"schema_version\":1,".getBytes(StandardCharsets.UTF_8))));
        DimensionConstantsReloadListener.LoadResult loaded = DimensionConstantsReloadListener.load(files);
        helper.assertTrue(loaded.rejected().equals(Set.of("minecraft:the_nether")), "only the broken file is rejected");
        helper.assertTrue(loaded.profiles().size() == 2, "the other profiles still load");
        helper.assertTrue(DimensionConstantsServices.resolve(DimensionConstantsServices.merge(
                        Map.of(), loaded.profiles(), loaded.rejected()), "minecraft:the_nether").isNeutral(),
                "without an earlier valid profile the dimension follows the neutral Overworld");
        helper.succeed();
    }

    /** Doubles the test level itself, so no real Nether terrain is needed. */
    @GameTest(template = "empty")
    public static void doubledBlinkKeepsItsSpaceCheck(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getAbilities().instabuild = true;
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        helper.assertTrue(ProgramStorage.saveValidated(talisman, ProgramPresets.blink()).valid(), "blink must inscribe");
        ServerLevel level = helper.getLevel();
        BlockPos feet = helper.absolutePos(BlockPos.ZERO).atY(200);
        Vec3 start = Vec3.atBottomCenterOf(feet);
        BlockPos wall = feet.offset(0, 1, 20);
        BlockPos low = feet.offset(0, 2, 19);
        Map<String, DimensionConstants> original = DimensionConstantsServices.serverProfiles();
        Map<String, DimensionConstants> doubled = new HashMap<>(original);
        String here = level.dimension().location().toString();
        doubled.put(here, new DimensionConstants(here, 2.0D, Set.of()));
        try {
            level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            helper.assertTrue(blink(player, talisman, start).messageKey().endsWith("execute_miss"),
                    "20 blocks is beyond the 12 written");
            DimensionConstantsServices.publishServer(doubled);
            level.setBlockAndUpdate(low, Blocks.STONE.defaultBlockState());
            ProgramExecutionResult blocked = blink(player, talisman, start);
            helper.assertTrue(blocked.messageKey().endsWith("execute_no_space"), "got " + blocked.messageKey());
            helper.assertTrue(player.position().equals(start), "a refused blink must not move the player");
            level.removeBlock(low, false);
            ProgramExecutionResult free = blink(player, talisman, start);
            helper.assertTrue(free.success(), "20 blocks is inside the doubled reach: " + free.messageKey());
            helper.assertTrue(player.blockPosition().equals(wall.north()), "the player must land before the wall");
        } finally {
            DimensionConstantsServices.publishServer(original);
            level.removeBlock(low, false);
            level.removeBlock(wall, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blinkRefusesLavaBeforeSpending(GameTestHelper helper) {
        for (ResourceKey<Level> dimension : List.of(Level.OVERWORLD, Level.NETHER)) {
            ServerPlayer player = player(helper);
            ServerLevel level = level(helper, dimension);
            player.setServerLevel(level);
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
            ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
            helper.assertTrue(ProgramStorage.saveValidated(talisman, ProgramPresets.blink()).valid(), "blink must inscribe");
            player.getInventory().items.set(0, new ItemStack(Items.ENDER_PEARL, 16));
            player.getInventory().items.set(1, new ItemStack(Items.AMETHYST_SHARD, 16));
            BlockPos feet = helper.absolutePos(BlockPos.ZERO).atY(dimension == Level.NETHER ? 200 : 220);
            Vec3 start = Vec3.atBottomCenterOf(feet);
            BlockPos wall = feet.offset(0, 1, 6);
            BlockPos landing = wall.north();
            String place = dimension.location().toString();
            try {
                level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
                for (BlockPos touched : List.of(landing, landing.above())) {
                    level.setBlock(touched, Blocks.LAVA.defaultBlockState(), 2);
                    player.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
                    ProgramExecutionResult refused = ProgrammedTalismanItem.cast(talisman, player);
                    helper.assertTrue(refused.messageKey().endsWith("execute_lava"), place + ": " + refused.messageKey());
                    helper.assertTrue(player.position().equals(start), "a refused blink must not move the player");
                    helper.assertTrue(player.getInventory().countItem(Items.ENDER_PEARL) == 16
                            && player.getInventory().countItem(Items.AMETHYST_SHARD) == 16, "nothing may be spent");
                    helper.assertTrue(player.getData(ModAttachments.CATALYST_WEAR).uses().isEmpty(), "no catalyst may wear");
                    helper.assertFalse(player.getCooldowns().isOnCooldown(talisman.getItem()), "no cooldown may start");
                    level.setBlock(touched, Blocks.AIR.defaultBlockState(), 2);
                }
                for (BlockState accepted : List.of(Blocks.WATER.defaultBlockState(), Blocks.AIR.defaultBlockState())) {
                    level.setBlock(landing, accepted, 2);
                    player.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
                    ProgramExecutionResult result = ProgramExecutor.execute(talisman, player);
                    helper.assertTrue(result.success() && player.blockPosition().equals(landing),
                            place + " " + accepted + ": " + result.messageKey());
                }
                helper.assertTrue(player.getInventory().countItem(Items.ENDER_PEARL) == 14, "each accepted blink costs a pearl");
            } finally {
                level.setBlock(landing, Blocks.AIR.defaultBlockState(), 2);
                level.setBlock(landing.above(), Blocks.AIR.defaultBlockState(), 2);
                level.removeBlock(wall, false);
            }
        }
        helper.succeed();
    }

    /** The offering feeds the ray's range, so it would be eaten before the blink if the check came late. */
    @GameTest(template = "empty")
    public static void refusedBlinkLeavesTheOfferingOnTheGround(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getAbilities().instabuild = true;
        ServerLevel level = helper.getLevel();
        BlockPos feet = helper.absolutePos(BlockPos.ZERO).atY(240);
        Vec3 start = Vec3.atBottomCenterOf(feet);
        BlockPos wall = feet.offset(0, 1, 6);
        ProgramGraph graph = new ProgramGraph(List.of(
                new ProgramNode("self", "mathmod:self_player"),
                new ProgramNode("place", "mathmod:player_position"),
                new ProgramNode("offering", "mathmod:consume_nearby_item",
                        Map.of("item", "minecraft:diamond", "count", "1", "radius", "3")),
                new ProgramNode("range", "mathmod:vector_length"),
                new ProgramNode("hit", "mathmod:raycast_block"),
                new ProgramNode("blink", "mathmod:blink_self_to_hit")), List.of(
                new ProgramEdge("self", "place", "player"),
                new ProgramEdge("place", "offering", "position"),
                new ProgramEdge("offering", "range", "vector"),
                new ProgramEdge("self", "hit", "player"),
                new ProgramEdge("range", "hit", "range"),
                new ProgramEdge("self", "blink", "player"),
                new ProgramEdge("hit", "blink", "hit")), "blink", 64);
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        var saved = ProgramStorage.saveValidated(talisman, graph);
        helper.assertTrue(saved.valid(), "the proof must inscribe: " + saved.issues());
        ItemEntity offering = new ItemEntity(level, start.x, start.y, start.z, new ItemStack(Items.DIAMOND));
        level.addFreshEntity(offering);
        try {
            level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            level.setBlock(wall.north(), Blocks.LAVA.defaultBlockState(), 2);
            ProgramExecutionResult refused = blink(player, talisman, start);
            helper.assertTrue(refused.messageKey().endsWith("execute_lava"), "got " + refused.messageKey());
            helper.assertTrue(offering.isAlive() && offering.getItem().getCount() == 1, "the offering must stay");
            level.setBlock(wall.north(), Blocks.AIR.defaultBlockState(), 2);
            helper.assertTrue(blink(player, talisman, start).success(), "the same proof must work without lava");
            helper.assertFalse(offering.isAlive(), "a successful proof takes the offering");
        } finally {
            offering.discard();
            level.setBlock(wall.north(), Blocks.AIR.defaultBlockState(), 2);
            level.removeBlock(wall, false);
        }
        helper.succeed();
    }

    private static ProgramExecutionResult blink(ServerPlayer player, ItemStack talisman, Vec3 start) {
        player.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        return ProgramExecutor.execute(talisman, player);
    }

    private static void assertApplied(
            GameTestHelper helper, ProgramExecutionResult result, Map.Entry<ResourceKey<Level>, Double> expected) {
        String place = expected.getKey().location().toString();
        helper.assertTrue(result.success(), place + ": " + result.messageKey());
        helper.assertTrue(result.saturations().size() == 1
                && result.saturations().getFirst().applied() == expected.getValue(), place + ": " + result.saturations());
    }

    private static ServerLevel level(GameTestHelper helper, ResourceKey<Level> dimension) {
        ServerLevel level = helper.getLevel().getServer().getLevel(dimension);
        helper.assertTrue(level != null, "the test server must have " + dimension.location());
        return level;
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        return player;
    }

    /** Asks for 99 blocks, then marks a point scaled by how many creatures it found. */
    private static ProgramGraph farSearch(String centerRune) {
        boolean fromPlayer = centerRune.equals("mathmod:player_position");
        List<ProgramNode> nodes = new ArrayList<>(List.of(
                new ProgramNode("center", centerRune),
                new ProgramNode("search", "mathmod:sense_nearby_entities",
                        Map.of("predicate", "any_living", "radius", "99", "limit", "4")),
                new ProgramNode("count", "mathmod:count_entities"),
                new ProgramNode("point", "mathmod:scale_vector"),
                new ProgramNode("marker", "mathmod:debug_marker")));
        List<ProgramEdge> edges = new ArrayList<>(List.of(
                new ProgramEdge("center", "search", "center"),
                new ProgramEdge("search", "count", "entities"),
                new ProgramEdge("center", "point", "vector"),
                new ProgramEdge("count", "point", "factor"),
                new ProgramEdge("point", "marker", "position")));
        if (fromPlayer) {
            nodes.add(new ProgramNode("self", "mathmod:self_player"));
            edges.add(new ProgramEdge("self", "center", "player"));
        }
        return new ProgramGraph(nodes, edges, "marker", 64);
    }
}
