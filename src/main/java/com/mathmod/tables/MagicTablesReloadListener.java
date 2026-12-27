package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.network.MagicTablesPayload;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Loads {@code data/<namespace>/mathmod/materials/*.json} and {@code data/<namespace>/mathmod/runes/*.json}, and puts both in
 * force at once. A refused file is logged, and its last valid version stays.
 */
public final class MagicTablesReloadListener extends SimplePreparableReloadListener<MagicTables.Files> {
    /** The files of the mod itself. They say what it has, so they must not go over a startup script. */
    static final String OWN_PACK = "mod/" + MathMod.MOD_ID;
    private static final String END = ".json";
    private static final int MOST_FILES = 512;

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new MagicTablesReloadListener());
    }

    /** Screens show prices and lists, so players have to know them. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        MagicTablesPayload payload = new MagicTablesPayload(MagicTables.inForce());
        event.getRelevantPlayers().forEach(player -> {
            if (!(player.getServer() instanceof GameTestServer)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        MagicTables.reset();
    }

    @Override
    protected MagicTables.Files prepare(ResourceManager resources, ProfilerFiller profiler) {
        return new MagicTables.Files(
                read(resources, MaterialEdit.FOLDER, MaterialEdit::parse, MaterialEdit::quantities,
                        (namespace, name) -> namespace.equals(MathMod.MOD_ID) ? name : namespace + ":" + name),
                read(resources, RuneEdit.FOLDER, RuneEdit::parse, RuneEdit::quantities, (namespace, name) -> namespace + ":" + name));
    }

    private static <T> Map<String, MagicTables.Read<T>> read(ResourceManager resources, String folder, Function<JsonElement, T> parse,
                                                             Function<T, Map<String, Integer>> quantities, BiFunction<String, String, String> id) {
        Map<String, MagicTables.Read<T>> files = new TreeMap<>();
        resources.listResources(folder, file -> file.getPath().endsWith(END)).forEach((file, resource) -> {
            if (resource.sourcePackId().equals(OWN_PACK)) {
                return;
            }
            String name = id.apply(file.getNamespace(), name(file, folder));
            String from = file + " from " + resource.sourcePackId();
            try (Reader reader = resource.openAsReader()) {
                if (files.size() >= MOST_FILES) {
                    throw new IllegalArgumentException("a pack can have at most " + MOST_FILES + " files in " + folder);
                }
                T edit = parse.apply(JsonParser.parseReader(reader));
                List<String> strangers = Fields.strangers(quantities.apply(edit));
                if (!strangers.isEmpty()) {
                    MathMod.LOGGER.warn("{}: {} is none of the 8 quantities, so it only pays what asks for the same name", from, strangers);
                }
                files.put(name, new MagicTables.Read<>(edit, from, null));
            } catch (Exception exception) {
                files.put(name, new MagicTables.Read<>(null, from, exception.getMessage()));
            }
        });
        return files;
    }

    private static String name(ResourceLocation file, String folder) {
        return file.getPath().substring(folder.length() + 1, file.getPath().length() - END.length());
    }

    @Override
    protected void apply(MagicTables.Files files, ResourceManager resources, ProfilerFiller profiler) {
        MagicTables.publish(files, MagicTablesPayload::size, MagicTablesPayload.MOST_BYTES, MathMod.LOGGER::error);
        MagicTables.Lists lists = MagicTables.inForce();
        MathMod.LOGGER.info("Magic in force: {} materials and {} runes, changed by {} and {} files. Turned off: {}", lists.materials().size(), lists.runes().size(),
                files.materials().size(), files.runes().size(), MagicTables.turnedOff());
    }
}
