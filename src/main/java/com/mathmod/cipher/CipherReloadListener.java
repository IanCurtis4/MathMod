package com.mathmod.cipher;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.network.CipherLimitsPayload;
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

/** Loads {@code data/mathmod/mathmod/ciphers.json}. A refused file is logged, and the last valid numbers stay. */
public final class CipherReloadListener extends SimplePreparableReloadListener<Optional<CipherLimits>> {
    static final ResourceLocation FILE = MathMod.id("mathmod/ciphers.json");

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new CipherReloadListener());
    }

    /** The window tells prices and refusals before anything is sent, so clients have to know them. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(player -> {
            if (!(player.getServer() instanceof GameTestServer)) {
                PacketDistributor.sendToPlayer(player, new CipherLimitsPayload(CipherLimits.current()));
            }
        });
    }

    /** Keeps the numbers of one world from leaking into the next one opened in the same game. */
    public static void onServerStopped(ServerStoppedEvent event) {
        CipherLimits.publish(CipherLimits.DEFAULT);
    }

    @Override
    protected Optional<CipherLimits> prepare(ResourceManager resources, ProfilerFiller profiler) {
        return resources.getResource(FILE).map(CipherReloadListener::read).orElseGet(() -> Optional.of(CipherLimits.DEFAULT));
    }

    @Override
    protected void apply(Optional<CipherLimits> loaded, ResourceManager resources, ProfilerFiller profiler) {
        loaded.ifPresent(CipherLimits::publish);
        MathMod.LOGGER.info("Limits of Ciphers in force: {}", CipherLimits.current());
    }

    /** @return empty when the file is refused */
    private static Optional<CipherLimits> read(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return Optional.of(CipherLimits.parse(JsonParser.parseReader(reader)));
        } catch (Exception exception) {
            MathMod.LOGGER.error("Rejected {} from {}: {}. The last valid numbers stay", FILE, resource.sourcePackId(), exception.getMessage());
            return Optional.empty();
        }
    }
}
