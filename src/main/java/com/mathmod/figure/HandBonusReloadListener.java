package com.mathmod.figure;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.drawing.HandBonus;
import com.mathmod.network.HandBonusPayload;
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

/** Loads {@code data/mathmod/mathmod/hand_drawing.json}. A refused file is logged, and the last valid number stays. */
public final class HandBonusReloadListener extends SimplePreparableReloadListener<Optional<HandBonus>> {
    static final ResourceLocation FILE = MathMod.id("mathmod/hand_drawing.json");

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new HandBonusReloadListener());
    }

    /** The window of the chalk tells the bonus, so clients have to know it. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(player -> {
            if (!(player.getServer() instanceof GameTestServer)) {
                PacketDistributor.sendToPlayer(player, new HandBonusPayload(HandBonus.current().dots()));
            }
        });
    }

    /** Keeps the number of one world from leaking into the next one opened in the same game. */
    public static void onServerStopped(ServerStoppedEvent event) {
        HandBonus.publish(HandBonus.DEFAULT);
    }

    @Override
    protected Optional<HandBonus> prepare(ResourceManager resources, ProfilerFiller profiler) {
        return resources.getResource(FILE).map(HandBonusReloadListener::read).orElseGet(() -> Optional.of(HandBonus.DEFAULT));
    }

    @Override
    protected void apply(Optional<HandBonus> loaded, ResourceManager resources, ProfilerFiller profiler) {
        loaded.ifPresent(HandBonus::publish);
        MathMod.LOGGER.info("Bonus of figures drawn by hand in force: {}", HandBonus.current());
    }

    /** @return empty when the file is refused */
    private static Optional<HandBonus> read(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return Optional.of(HandBonus.parse(JsonParser.parseReader(reader)));
        } catch (Exception exception) {
            MathMod.LOGGER.error("Rejected {} from {}: {}. The last valid number stays", FILE, resource.sourcePackId(), exception.getMessage());
            return Optional.empty();
        }
    }
}
