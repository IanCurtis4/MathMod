package com.mathmod.worldgen;

import com.mathmod.MathMod;
import com.mathmod.acquisition.MathModServerConfig;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Adds the house of the Mathemagician to the houses of the villages of the game. A data pack can only replace the whole list of
 * a village, and then the houses of every other mod would be lost. So this adds to the lists after they were read, before the
 * first chunk is made. Nothing is taken out of them, and the same is done again each time a world is opened.
 *
 * <p>What is added comes from {@code worldgen/template_pool/village/*&#47;houses.json} of this mod, where a data pack changes how
 * often the house is picked, or leaves it out.
 */
public final class VillageHouses {
    public static final List<String> VILLAGES = List.of("plains", "desert", "savanna", "taiga", "snowy");

    private VillageHouses() {
    }

    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        if (!MathModServerConfig.mathemagicianInVillages()) {
            MathMod.LOGGER.info("Villages are built without a Mathemagician, as the server says");
            return;
        }
        Registry<StructureTemplatePool> pools = event.getServer().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        for (String village : VILLAGES) {
            StructureTemplatePool ours = pools.get(MathMod.id("village/" + village + "/houses"));
            StructureTemplatePool houses = pools.get(ResourceLocation.withDefaultNamespace("village/" + village + "/houses"));
            if (ours == null || houses == null) {
                MathMod.LOGGER.warn("There is no list of houses for the villages of the {}, so they get no Mathemagician", village);
                continue;
            }
            try {
                add(houses, ours);
            } catch (RuntimeException exception) {
                // A village without this house is better than a world that does not open.
                MathMod.LOGGER.error("The villages of the {} get no Mathemagician", village, exception);
            }
        }
    }

    private static void add(StructureTemplatePool houses, StructureTemplatePool ours) {
        List<Pair<StructurePoolElement, Integer>> added = raw(ours);
        List<Pair<StructurePoolElement, Integer>> all = new ArrayList<>(raw(houses));
        all.addAll(added);
        ObjectArrayList<StructurePoolElement> picked = ObfuscationReflectionHelper.getPrivateValue(StructureTemplatePool.class, houses, "templates");
        added.forEach(house -> {
            for (int i = 0; i < house.getSecond(); i++) {
                picked.add(house.getFirst());
            }
        });
        ObfuscationReflectionHelper.setPrivateValue(StructureTemplatePool.class, houses, all, "rawTemplates");
    }

    /** Every element of a list with its weight. */
    public static List<Pair<StructurePoolElement, Integer>> raw(StructureTemplatePool pool) {
        return ObfuscationReflectionHelper.getPrivateValue(StructureTemplatePool.class, pool, "rawTemplates");
    }
}
