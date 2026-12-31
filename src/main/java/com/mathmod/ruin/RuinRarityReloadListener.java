package com.mathmod.ruin;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import java.io.Reader;

/** Looks at the rarity of the ruins at each {@code /reload}, while the server still runs. See {@link RuinRarity}. */
public final class RuinRarityReloadListener {
    private RuinRarityReloadListener() {
    }

    public static void register(AddReloadListenerEvent event) {
        RegistryAccess registries = event.getRegistryAccess();
        event.addListener((ResourceManagerReloadListener) resources -> check(resources, registries));
    }

    private static void check(ResourceManager resources, RegistryAccess registries) {
        for (String set : new String[]{"small_ruins", "great_ruins"}) {
            ResourceLocation file = MathMod.id(RuinRarity.FOLDER + "/" + set + ".json");
            for (Resource resource : resources.getResourceStack(file)) {
                try (Reader reader = resource.openAsReader()) {
                    String wrong = wrong(JsonParser.parseReader(reader), registries);
                    if (wrong != null) {
                        warn(file, resource, wrong);
                    }
                } catch (Exception exception) {
                    warn(file, resource, exception.getMessage());
                }
            }
        }
    }

    /** @return why the game would refuse it, or {@code null} */
    static String wrong(JsonElement file, RegistryAccess registries) {
        return StructureSet.DIRECT_CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), file).error().map(error -> error.message()).orElse(null);
    }

    private static void warn(ResourceLocation file, Resource resource, String wrong) {
        MathMod.LOGGER.error("Wrong {} from {}: {}. The open world keeps the last valid rarity, but the server will not start again until this is right",
                file, resource.sourcePackId(), wrong);
    }
}
