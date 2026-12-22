package com.mathmod.dimension;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.network.DimensionConstantsPayload;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Loads {@code data/<ns>/mathmod/dimension_constants/<dimension>.json}. A rejected file is logged
 * and affects only its dimension, which keeps its last good profile or inherits the Overworld.
 */
public final class DimensionConstantsReloadListener implements PreparableReloadListener {
    static final String PATH = "mathmod/dimension_constants";
    private static final int MAX_PROFILES = 256;

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new DimensionConstantsReloadListener());
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(player -> {
            if (!(player.getServer() instanceof GameTestServer)) {
                PacketDistributor.sendToPlayer(player,
                        new DimensionConstantsPayload(List.copyOf(DimensionConstantsServices.serverProfiles().values())));
            }
        });
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        DimensionConstantsServices.reset();
    }

    @Override
    public CompletableFuture<Void> reload(
            PreparationBarrier barrier, ResourceManager resourceManager, ProfilerFiller preparationsProfiler,
            ProfilerFiller reloadProfiler, Executor backgroundExecutor, Executor gameExecutor
    ) {
        return CompletableFuture.supplyAsync(() -> load(resourceManager), backgroundExecutor)
                .thenCompose(barrier::wait)
                .thenAcceptAsync(DimensionConstantsReloadListener::apply, gameExecutor);
    }

    static LoadResult load(ResourceManager resources) {
        return load(resources.listResources(PATH, location -> location.getPath().endsWith(".json")));
    }

    static LoadResult load(Map<ResourceLocation, Resource> files) {
        Map<String, DimensionConstants> profiles = new TreeMap<>();
        Set<String> rejected = new TreeSet<>();
        files.forEach((location, resource) -> {
            String dimension = dimensionId(location);
            try (Reader reader = resource.openAsReader()) {
                if (profiles.size() >= MAX_PROFILES) {
                    throw new IllegalArgumentException("more than " + MAX_PROFILES + " profiles");
                }
                profiles.put(dimension, DimensionConstantsParser.parse(
                        dimension, JsonParser.parseReader(reader), field -> MathMod.LOGGER.warn(
                                "Dimension constants {}: {} is reserved and has no effect yet", location, field)));
            } catch (Exception exception) {
                rejected.add(dimension);
                MathMod.LOGGER.error("Rejected dimension constants {} from {}: {}. {} keeps its last valid constants, or the Overworld ones",
                        location, resource.sourcePackId(), exception.getMessage(), dimension);
            }
        });
        return new LoadResult(profiles, rejected);
    }

    private static void apply(LoadResult result) {
        DimensionConstantsServices.publishServer(DimensionConstantsServices.merge(
                DimensionConstantsServices.serverProfiles(), result.profiles(), result.rejected()));
        MathMod.LOGGER.info("Published dimension constants for {}", DimensionConstantsServices.serverProfiles().keySet());
    }

    private static String dimensionId(ResourceLocation location) {
        String path = location.getPath();
        return location.getNamespace() + ":" + path.substring(PATH.length() + 1, path.length() - ".json".length());
    }

    record LoadResult(Map<String, DimensionConstants> profiles, Set<String> rejected) {
    }
}
