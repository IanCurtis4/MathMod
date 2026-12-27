package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.network.RitualsPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.io.Reader;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Loads {@code data/mathmod/mathmod/rituals/*.json}. A refused file is logged, and leaves its ritual as it was. */
public final class RitualReloadListener extends SimplePreparableReloadListener<Map<RitualSwitch, Boolean>> {
    private static final String END = ".json";

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new RitualReloadListener());
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        RitualSwitch.turnOff(List.of());
    }

    /** The guide says which of them do nothing here. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        RitualsPayload payload = RitualsPayload.now();
        event.getRelevantPlayers().forEach(player -> {
            if (!(player.getServer() instanceof GameTestServer)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
    }

    @Override
    protected Map<RitualSwitch, Boolean> prepare(ResourceManager resources, ProfilerFiller profiler) {
        return read(resources.listResources(RitualSwitch.FOLDER, file -> file.getPath().endsWith(END)));
    }

    static Map<RitualSwitch, Boolean> read(Map<ResourceLocation, Resource> files) {
        Map<RitualSwitch, Boolean> read = new EnumMap<>(RitualSwitch.class);
        files.forEach((file, resource) -> {
            Optional<RitualSwitch> ritual = file.getNamespace().equals(MathMod.MOD_ID)
                    ? RitualSwitch.of(file.getPath().substring(RitualSwitch.FOLDER.length() + 1, file.getPath().length() - END.length())) : Optional.empty();
            ritual.ifPresentOrElse(known -> read.put(known, read(known, file, resource)), () -> MathMod.LOGGER.warn(
                    "There is no ritual with the name of the file {}, so it is left out. The names are {}, all of the namespace {}", file,
                    Arrays.stream(RitualSwitch.values()).map(RitualSwitch::id).toList(), MathMod.MOD_ID));
        });
        return read;
    }

    private static boolean read(RitualSwitch ritual, ResourceLocation file, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return RitualSwitch.parse(JsonParser.parseReader(reader));
        } catch (Exception exception) {
            MathMod.LOGGER.error("Rejected {} from {}: {}. The ritual stays {}", file, resource.sourcePackId(), exception.getMessage(), ritual.on() ? "on" : "off");
            return ritual.on();
        }
    }

    @Override
    protected void apply(Map<RitualSwitch, Boolean> read, ResourceManager resources, ProfilerFiller profiler) {
        RitualSwitch.turnOff(read.keySet().stream().filter(ritual -> !read.get(ritual)).toList());
        if (!RitualSwitch.off().isEmpty()) {
            MathMod.LOGGER.info("Rituals that are turned off: {}", RitualSwitch.off().stream().map(RitualSwitch::id).toList());
        }
    }
}
