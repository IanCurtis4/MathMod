package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.network.BalancePayload;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.Reader;
import java.util.Optional;
import java.util.function.Function;

/**
 * Loads {@code data/mathmod/mathmod/prices.json} and {@code ranges.json}, and puts both in force at once. A refused file is
 * logged, and the last valid numbers stay, which are those of the mod when a server starts.
 */
public final class BalanceReloadListener extends SimplePreparableReloadListener<BalanceReloadListener.Loaded> {
    /** What each file says, or {@code null} for a refused one. */
    public record Loaded(double[] prices, double[] ranges) {
    }

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new BalanceReloadListener());
    }

    /** Screens show prices and ranges, so players have to know them. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        BalancePayload payload = BalancePayload.now();
        event.getRelevantPlayers().forEach(player -> {
            if (!(player.getServer() instanceof GameTestServer)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
    }

    /** Keeps one world's numbers from leaking into the next one opened in the same game. */
    public static void onServerStopped(ServerStoppedEvent event) {
        Balance.reset();
    }

    @Override
    protected Loaded prepare(ResourceManager resources, ProfilerFiller profiler) {
        return new Loaded(read(resources, Balance.PRICES, Balance::parsePrices), read(resources, Balance.RANGES, Balance::parseRanges));
    }

    private static double[] read(ResourceManager resources, String name, Function<JsonElement, double[]> parse) {
        ResourceLocation file = MathMod.id("mathmod/" + name + ".json");
        Optional<Resource> top = resources.getResource(file);
        try (Reader reader = top.orElseThrow(() -> new IllegalArgumentException("there is no such file")).openAsReader()) {
            return parse.apply(JsonParser.parseReader(reader));
        } catch (Exception exception) {
            MathMod.LOGGER.error("Rejected {} from {}: {}. The last valid numbers stay", file, top.map(Resource::sourcePackId).orElse("nowhere"), exception.getMessage());
            return null;
        }
    }

    @Override
    protected void apply(Loaded loaded, ResourceManager resources, ProfilerFiller profiler) {
        Balance.publish(loaded.prices(), loaded.ranges());
        MathMod.LOGGER.info("Prices and ranges in force. Changed from the mod: {}", Balance.changed());
    }
}
