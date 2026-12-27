package com.mathmod.cipher;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.ritual.Ritual;
import com.mathmod.ruin.GreatRuin;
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
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Loads {@code data/<namespace>/mathmod/world_ciphers/<name>.json}. A refused file is logged, and the last valid one stays, or that of the mod. */
public final class WorldCipherReloadListener extends SimplePreparableReloadListener<Map<String, WorldCiphers.Read>> {
    static final String FOLDER = "mathmod/world_ciphers";
    private static final String END = ".json";
    /** What has an epiphany: each ritual, which its small ruin shows, and each giant ruin. */
    static final Set<String> PLACES = Stream.concat(Arrays.stream(Ritual.values()).map(ritual -> ritual.name().toLowerCase(Locale.ROOT)),
            Arrays.stream(GreatRuin.values()).map(GreatRuin::id)).collect(Collectors.toUnmodifiableSet());

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new WorldCipherReloadListener());
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        WorldCiphers.forget();
    }

    @Override
    protected Map<String, WorldCiphers.Read> prepare(ResourceManager resources, ProfilerFiller profiler) {
        Map<String, WorldCiphers.Read> read = new TreeMap<>();
        resources.listResources(FOLDER, file -> file.getPath().endsWith(END)).forEach((file, resource) -> {
            String id = id(file);
            read.put(id, read(id, file, resource));
        });
        return read;
    }

    private static String id(ResourceLocation file) {
        String path = file.getPath();
        return file.getNamespace() + ":" + path.substring(FOLDER.length() + 1, path.length() - END.length());
    }

    @Override
    protected void apply(Map<String, WorldCiphers.Read> read, ResourceManager resources, ProfilerFiller profiler) {
        WorldCiphers.publish(read, MathMod.LOGGER::error);
        MathMod.LOGGER.info("Ciphers of the world in force: {}", WorldCiphers.all().stream().map(WorldCipher::id).toList());
    }

    static WorldCiphers.Read read(String id, ResourceLocation file, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return new WorldCiphers.Read(WorldCipher.parse(id, JsonParser.parseReader(reader), PLACES), null);
        } catch (Exception exception) {
            return new WorldCiphers.Read(null, exception.getMessage() + " (from " + resource.sourcePackId() + ")", shipped(id, file));
        }
    }

    /** The one in the jar of the mod, which the file of a pack hides from the resource manager. */
    private static WorldCipher shipped(String id, ResourceLocation file) {
        if (!file.getNamespace().equals(MathMod.MOD_ID)) {
            return null;
        }
        try (InputStream jar = WorldCipherReloadListener.class.getResourceAsStream("/data/" + MathMod.MOD_ID + "/" + file.getPath())) {
            return jar == null ? null : WorldCipher.parse(id, JsonParser.parseReader(new InputStreamReader(jar, StandardCharsets.UTF_8)), PLACES);
        } catch (IOException | RuntimeException exception) {
            MathMod.LOGGER.error("The mod's own Cipher {} could not be read: {}", file, exception.getMessage());
            return null;
        }
    }
}
