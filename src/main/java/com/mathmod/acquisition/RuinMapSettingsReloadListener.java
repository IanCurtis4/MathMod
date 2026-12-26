package com.mathmod.acquisition;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.io.Reader;
import java.util.Optional;

/** Loads {@code data/mathmod/mathmod/ruin_map.json}. A refused file is logged, and the last valid numbers stay. */
public final class RuinMapSettingsReloadListener extends SimplePreparableReloadListener<Optional<RuinMapSettings>> {
    static final ResourceLocation FILE = MathMod.id("mathmod/ruin_map.json");

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new RuinMapSettingsReloadListener());
    }

    /** Keeps one world's numbers from leaking into the next one opened in the same game. */
    public static void onServerStopped(ServerStoppedEvent event) {
        RuinMapSettings.publish(RuinMapSettings.DEFAULT);
    }

    @Override
    protected Optional<RuinMapSettings> prepare(ResourceManager resources, ProfilerFiller profiler) {
        return resources.getResource(FILE).map(RuinMapSettingsReloadListener::read)
                .orElseGet(() -> Optional.of(RuinMapSettings.DEFAULT));
    }

    @Override
    protected void apply(Optional<RuinMapSettings> loaded, ResourceManager resources, ProfilerFiller profiler) {
        loaded.ifPresent(RuinMapSettings::publish);
        MathMod.LOGGER.info("Settings of the map to a ruin in force: {}", RuinMapSettings.current());
    }

    /** @return empty when the file is refused */
    static Optional<RuinMapSettings> read(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return Optional.of(RuinMapSettings.parse(JsonParser.parseReader(reader)));
        } catch (Exception exception) {
            MathMod.LOGGER.error("Rejected {} from {}: {}. The last valid numbers stay",
                    FILE, resource.sourcePackId(), exception.getMessage());
            return Optional.empty();
        }
    }
}
