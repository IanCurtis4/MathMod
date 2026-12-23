package com.mathmod.structure;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.program.BlockSelectors;
import com.mathmod.program.ItemSelectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.io.Reader;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Loads {@code data/<ns>/mathmod/structures/*.json}. A refused file is logged, and its last valid rule stays. */
public final class StructureRuleReloadListener extends SimplePreparableReloadListener<StructureRuleReloadListener.Loaded> {
    static final String PATH = "mathmod/structures";
    private static final int MAX_RULES = 256;

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new StructureRuleReloadListener());
    }

    /** Keeps one world's structures from leaking into the next one opened in the same game. */
    public static void onServerStopped(ServerStoppedEvent event) {
        StructureRules.publish(Map.of());
    }

    @Override
    protected Loaded prepare(ResourceManager resources, ProfilerFiller profiler) {
        return load(resources.listResources(PATH, location -> location.getPath().endsWith(".json")));
    }

    static Loaded load(Map<ResourceLocation, Resource> files) {
        Map<String, StructureRule> rules = new TreeMap<>();
        Set<String> refused = new TreeSet<>();
        files.forEach((location, resource) -> {
            String path = location.getPath();
            String id = location.getNamespace() + ":" + path.substring(PATH.length() + 1, path.length() - ".json".length());
            try (Reader reader = resource.openAsReader()) {
                if (rules.size() >= MAX_RULES) {
                    throw new IllegalArgumentException("more than " + MAX_RULES + " structures");
                }
                StructureRule rule = StructureRule.parse(id, JsonParser.parseReader(reader));
                BlockSelectors.exactBlock(rule.core());
                rule.blocks().keySet().forEach(BlockSelectors::validate);
                rule.pedestals().keySet().forEach(ItemSelectors::validate);
                rules.put(id, rule);
            } catch (Exception exception) {
                refused.add(id);
                MathMod.LOGGER.error("Rejected structure {} from {}: {}. Its last valid rule stays",
                        location, resource.sourcePackId(), exception.getMessage());
            }
        });
        return new Loaded(rules, refused);
    }

    @Override
    protected void apply(Loaded loaded, ResourceManager resources, ProfilerFiller profiler) {
        StructureRules.publish(loaded.rules(), loaded.refused());
        MathMod.LOGGER.info("Structures in force: {}", new TreeSet<>(StructureRules.ids()));
    }

    record Loaded(Map<String, StructureRule> rules, Set<String> refused) {
    }
}
