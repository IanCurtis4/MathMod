package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.network.TheoremsPayload;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.TalismanPreset;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.ValidationIssue;
import com.mathmod.runes.ValidationResult;
import com.mathmod.util.NamespacedId;
import net.minecraft.server.packs.resources.ResourceProvider;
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
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Loads {@code data/<namespace>/mathmod/theorems/*.json}, after the runes that they are made of. */
public final class TheoremReloadListener extends SimplePreparableReloadListener<Map<String, TheoremTable.Read>> {
    private static final String END = ".json";
    private static final int MOST_FILES = 256;

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new TheoremReloadListener());
    }

    /** Players choose from the list, so they have to know it. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        TheoremsPayload payload = TheoremsPayload.now();
        event.getRelevantPlayers().forEach(player -> {
            if (!(player.getServer() instanceof GameTestServer)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        TheoremTable.reset();
    }

    /** True for a theorem that something may teach. Asked while files are read, so a file with its name is enough. */
    public static boolean knows(ResourceProvider resources, NamespacedId id) {
        return ProgramPresets.ofTheMod(id.toString()).isPresent()
                || resources.getResource(ResourceLocation.fromNamespaceAndPath(id.namespace(), TheoremEdit.FOLDER + "/" + id.path() + END)).isPresent();
    }

    @Override
    protected Map<String, TheoremTable.Read> prepare(ResourceManager resources, ProfilerFiller profiler) {
        Map<String, TheoremTable.Read> files = new TreeMap<>();
        resources.listResources(TheoremEdit.FOLDER, file -> file.getPath().endsWith(END)).forEach((file, resource) -> {
            String id = file.getNamespace() + ":" + file.getPath().substring(TheoremEdit.FOLDER.length() + 1, file.getPath().length() - END.length());
            String from = file + " from " + resource.sourcePackId();
            try (Reader reader = resource.openAsReader()) {
                if (files.size() >= MOST_FILES) {
                    throw new IllegalArgumentException("there are more than " + MOST_FILES + " theorem files");
                }
                files.put(id, new TheoremTable.Read(TheoremEdit.parse(JsonParser.parseReader(reader)), from, null));
            } catch (Exception exception) {
                files.put(id, new TheoremTable.Read(null, from, exception.getMessage()));
            }
        });
        return files;
    }

    @Override
    protected void apply(Map<String, TheoremTable.Read> files, ResourceManager resources, ProfilerFiller profiler) {
        publish(files);
        if (!files.isEmpty()) {
            MathMod.LOGGER.info("Theorems in force: {}, with {} files about them", ProgramPresets.talismanPresets().size(), files.size());
        }
    }

    static void publish(Map<String, TheoremTable.Read> files) {
        TheoremTable.publish(files, TheoremReloadListener::check, TheoremsPayload::size, TheoremsPayload.MOST_BYTES, MathMod.LOGGER::error);
    }

    /** It has to be something that a talisman takes. A rune that is only turned off is no mistake: the magic waits for it, as any other. */
    static void check(TalismanPreset theorem) {
        if (!theorem.iconRuneId().startsWith(MathMod.MOD_ID + ":") || ProgramStorage.definition(theorem.iconRuneId()).isEmpty()) {
            throw new IllegalArgumentException("icon: the mod has no rune " + theorem.iconRuneId());
        }
        ProgramGraph program = theorem.graph();
        boolean waits = false;
        for (ProgramNode node : program.nodes()) {
            Optional<RuneDefinition> rune = ProgramStorage.definition(node.runeId());
            waits |= !rune.orElseThrow(() -> new IllegalArgumentException("program: there is no rune " + node.runeId())).enabled();
        }
        ValidationResult result = ProgramStorage.validateInscription(program);
        if (!waits && !result.valid()) {
            throw new IllegalArgumentException("program: " + result.issues().stream().filter(issue -> issue.severity() == ValidationIssue.Severity.ERROR)
                    .map(ValidationIssue::message).distinct().collect(Collectors.joining("; ")));
        }
    }
}
