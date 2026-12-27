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

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Loads {@code data/<ns>/mathmod/structures/*.json}. A refused file is logged, and its last valid rule stays. Without one, as
 * when a server starts, a structure of the mod goes back to the rule in its jar, and any other is left out.
 */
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
        Map<String, String> refused = new TreeMap<>();
        Map<String, StructureRule> shipped = new TreeMap<>();
        files.forEach((location, resource) -> {
            String path = location.getPath();
            String id = location.getNamespace() + ":" + path.substring(PATH.length() + 1, path.length() - ".json".length());
            try (Reader reader = resource.openAsReader()) {
                if (rules.size() >= MAX_RULES) {
                    throw new IllegalArgumentException("more than " + MAX_RULES + " structures");
                }
                rules.put(id, read(id, reader));
            } catch (Exception exception) {
                refused.put(id, location + " from " + resource.sourcePackId() + ": " + exception.getMessage());
                shipped(location, id).ifPresent(rule -> shipped.put(id, rule));
            }
        });
        return new Loaded(rules, refused, shipped);
    }

    private static StructureRule read(String id, Reader reader) {
        StructureRule rule = StructureRule.parse(id, JsonParser.parseReader(reader));
        BlockSelectors.exactBlock(rule.core());
        rule.blocks().keySet().forEach(BlockSelectors::validate);
        rule.pedestals().keySet().forEach(ItemSelectors::validate);
        return rule;
    }

    /** The rule in the jar of the mod, which the file of a pack hides from the resource manager. */
    private static Optional<StructureRule> shipped(ResourceLocation location, String id) {
        if (!location.getNamespace().equals(MathMod.MOD_ID)) {
            return Optional.empty();
        }
        try (InputStream file = StructureRuleReloadListener.class.getResourceAsStream("/data/" + MathMod.MOD_ID + "/" + location.getPath())) {
            return file == null ? Optional.empty() : Optional.of(read(id, new InputStreamReader(file, StandardCharsets.UTF_8)));
        } catch (IOException | RuntimeException exception) {
            MathMod.LOGGER.error("The mod's own structure {} could not be read: {}", location, exception.getMessage());
            return Optional.empty();
        }
    }

    @Override
    protected void apply(Loaded loaded, ResourceManager resources, ProfilerFiller profiler) {
        publish(loaded);
        MathMod.LOGGER.info("Structures in force: {}", new TreeSet<>(StructureRules.ids()));
    }

    static Map<String, StructureRules.Fallback> publish(Loaded loaded) {
        Map<String, StructureRules.Fallback> fallbacks = StructureRules.publish(loaded.rules(), loaded.refused().keySet(), loaded.shipped());
        fallbacks.forEach((id, fallback) -> MathMod.LOGGER.error("Rejected structure {}. {}", loaded.refused().get(id), switch (fallback) {
            case LAST_VALID -> "Its last valid rule stays";
            case OF_THE_MOD -> "It has no last valid rule, so the rule of the mod is used";
            case LEFT_OUT -> "It has no last valid rule, so this structure is left out";
        }));
        return fallbacks;
    }

    /**
     * @param refused the files that could not be read, and why
     * @param shipped the rules in the jar of the mod for those files, where it has one
     */
    record Loaded(Map<String, StructureRule> rules, Map<String, String> refused, Map<String, StructureRule> shipped) {
    }
}
