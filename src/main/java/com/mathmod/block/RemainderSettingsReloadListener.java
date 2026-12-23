package com.mathmod.block;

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

/** Loads {@code data/mathmod/mathmod/remainder.json}. A refused file is logged, and the last valid numbers stay. */
public final class RemainderSettingsReloadListener extends SimplePreparableReloadListener<Optional<RemainderSettings>> {
    static final ResourceLocation FILE = MathMod.id("mathmod/remainder.json");

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new RemainderSettingsReloadListener());
    }

    /** Keeps one world's numbers from leaking into the next one opened in the same game. */
    public static void onServerStopped(ServerStoppedEvent event) {
        RemainderSettings.publish(RemainderSettings.DEFAULT);
    }

    @Override
    protected Optional<RemainderSettings> prepare(ResourceManager resources, ProfilerFiller profiler) {
        return resources.getResource(FILE).map(RemainderSettingsReloadListener::read)
                .orElseGet(() -> Optional.of(RemainderSettings.DEFAULT));
    }

    @Override
    protected void apply(Optional<RemainderSettings> loaded, ResourceManager resources, ProfilerFiller profiler) {
        loaded.ifPresent(RemainderSettings::publish);
        MathMod.LOGGER.info("Remainder settings in force: {}", RemainderSettings.current());
    }

    /** @return empty when the file is refused */
    static Optional<RemainderSettings> read(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return Optional.of(RemainderSettings.parse(JsonParser.parseReader(reader)));
        } catch (Exception exception) {
            MathMod.LOGGER.error("Rejected {} from {}: {}. The last valid numbers stay",
                    FILE, resource.sourcePackId(), exception.getMessage());
            return Optional.empty();
        }
    }
}
