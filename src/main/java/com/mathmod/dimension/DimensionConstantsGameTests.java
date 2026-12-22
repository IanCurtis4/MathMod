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
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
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
