package com.mathmod.knowledge;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.util.NamespacedId;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Loads {@code data/<namespace>/mathmod/experiences/<name>.json}. With a wrong file, all of the last valid ones stay. */
public final class ExperienceReloadListener extends SimplePreparableReloadListener<Map<NamespacedId, Experience>> {
    private static final String FOLDER = "mathmod/experiences";
    private static final String END = ".json";
    private static volatile Map<NamespacedId, Experience> active = Map.of();

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new ExperienceReloadListener());
    }

    /** In the order of their ids. */
    public static List<Experience> all() {
        return List.copyOf(active.values());
    }

    @Override
    protected Map<NamespacedId, Experience> prepare(ResourceManager resources, ProfilerFiller profiler) {
        Map<NamespacedId, Experience> read = new TreeMap<>();
        boolean[] wrong = {false};
        resources.listResources(FOLDER, file -> file.getPath().endsWith(END)).forEach((file, resource) -> {
            try (Reader reader = resource.openAsReader()) {
                NamespacedId id = NamespacedId.of(file.getNamespace(), file.getPath().substring(FOLDER.length() + 1, file.getPath().length() - END.length()));
                read.put(id, Experience.parse(id, JsonParser.parseReader(reader)));
            } catch (Exception exception) {
                wrong[0] = true;
                MathMod.LOGGER.error("Rejected experience {} from {}: {}. The last valid ones stay", file, resource.sourcePackId(), exception.getMessage());
            }
        });
        return wrong[0] ? null : read;
    }

    @Override
    protected void apply(Map<NamespacedId, Experience> read, ResourceManager resources, ProfilerFiller profiler) {
        if (read != null) {
            active = java.util.Collections.unmodifiableMap(read);
        }
        MathMod.LOGGER.info("Experiences in force: {}", active.keySet());
    }
}
