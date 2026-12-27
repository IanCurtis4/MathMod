package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.network.PropertiesPayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Loads {@code data/<namespace>/mathmod/properties/*.json}. A refused file is logged, and the last valid property of that name
 * stays.
 */
public final class PropertyReloadListener extends SimplePreparableReloadListener<Map<String, Optional<Property>>> {
    private static final String END = ".json";

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new PropertyReloadListener());
    }

    /** Players draw and read them, so they have to know them. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        PropertiesPayload payload = PropertiesPayload.now();
        event.getRelevantPlayers().forEach(player -> {
            if (!(player.getServer() instanceof GameTestServer)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        PropertyTable.reset();
    }

    /** @return each property by its id, with nothing for one that is turned off or refused */
    @Override
    protected Map<String, Optional<Property>> prepare(ResourceManager resources, ProfilerFiller profiler) {
        Map<String, Optional<Property>> read = new TreeMap<>();
        resources.listResources(Property.FOLDER, file -> file.getPath().endsWith(END)).forEach((file, resource) -> {
            String id = file.getNamespace() + ":" + file.getPath().substring(Property.FOLDER.length() + 1, file.getPath().length() - END.length());
            read.put(id, read(id, file, resource));
        });
        return read;
    }

    static Optional<Property> read(String id, ResourceLocation file, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return Optional.ofNullable(Property.parse(id, JsonParser.parseReader(reader))).map(PropertyReloadListener::checked);
        } catch (Exception exception) {
            Optional<Property> last = PropertyTable.find(id);
            MathMod.LOGGER.error("Rejected {} from {}: {}. {}", file, resource.sourcePackId(), exception.getMessage(),
                    last.isPresent() ? "The last valid one stays" : "There is no such property now");
            return last;
        }
    }

    /** What the game itself knows better: whether the thing exists, and whether an effect is a bad one. */
    static Property checked(Property property) {
        ResourceLocation of = property.of().isEmpty() || property.ofBlocks() ? null : ResourceLocation.parse(property.of());
        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(property.icon()))) {
            throw new IllegalArgumentException("icon: there is no item " + property.icon());
        }
        return switch (property.way()) {
            case EFFECT -> {
                if (!BuiltInRegistries.MOB_EFFECT.containsKey(of)) {
                    throw new IllegalArgumentException("effect: there is no effect " + of);
                }
                yield BuiltInRegistries.MOB_EFFECT.get(of).getCategory() == MobEffectCategory.HARMFUL ? property.harmful() : property;
            }
            case ATTRIBUTE -> {
                if (!BuiltInRegistries.ATTRIBUTE.containsKey(of)) {
                    throw new IllegalArgumentException("attribute: there is no attribute " + of);
                }
                yield property;
            }
            // A group of blocks is not there yet when this is read, and an empty one is no mistake.
            default -> property;
        };
    }

    @Override
    protected void apply(Map<String, Optional<Property>> read, ResourceManager resources, ProfilerFiller profiler) {
        List<Property> next = read.values().stream().flatMap(Optional::stream).toList();
        if (next.size() > PropertyTable.MOST) {
            MathMod.LOGGER.error("There are {} properties, and only the first {} are used", next.size(), PropertyTable.MOST);
            next = next.subList(0, PropertyTable.MOST);
        }
        PropertyTable.publish(next);
        MathMod.LOGGER.info("Properties in force: {}", next.stream().map(Property::id).toList());
    }
}
