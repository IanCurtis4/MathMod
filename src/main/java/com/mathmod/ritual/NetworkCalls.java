package com.mathmod.ritual;

import com.mathmod.errand.Beads;
import com.mathmod.errand.LogicPost;
import com.mathmod.errand.NetworkWords;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModAttachments;
import com.mathmod.tables.Ranges;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * An Anchor that calls. Its bell is heard by whoever is near, and whoever signed a Roll in the area of the Center reads where it
 * rang and why, wherever they are. The words always say which Anchor it was, so that no drawing speaks for the server.
 */
public final class NetworkCalls {
    private static final String KEY = "call.mathmod.";
    // Safety. Many Anchors may ring in the same moment.
    /** Between two calls that one person reads. */
    static final int GAP_TICKS = 20;
    /** Calls that wait for one person. More of them are not told. */
    static final int MOST_WAITING = 5;

    private static final Map<GlobalPos, Integer> RUNG = new HashMap<>();
    private static final Map<UUID, Deque<Component>> WAITING = new HashMap<>();
    private static final Map<UUID, Integer> READ = new HashMap<>();

    private NetworkCalls() {
    }

    /** @return false while the bell still rests */
    static boolean ring(ServerLevel level, LogicPost post, Beads.Area area) {
        MinecraftServer server = level.getServer();
        GlobalPos place = GlobalPos.of(level.dimension(), post.pos());
        int now = server.getTickCount();
        Integer last = RUNG.get(place);
        if (last != null && now - last < Ranges.CALL_PAUSE.ticks()) {
            return false;
        }
        RUNG.put(place, now);
        BlockPos pos = post.pos();
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, 3, 0.3D, 0.1D, 0.3D, 0.0D);
        for (UUID person : Beads.signers(level, area)) {
            ServerPlayer reader = reader(server, person);
            if (reader == null || reader.getData(ModAttachments.CALLS_OFF)) {
                continue;
            }
            Deque<Component> waiting = WAITING.computeIfAbsent(person, any -> new ArrayDeque<>());
            if (waiting.size() < MOST_WAITING) {
                waiting.add(words(level, post, reader));
            }
        }
        return true;
    }

    @Nullable
    private static ServerPlayer reader(MinecraftServer server, UUID person) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getPlayerByUUID(person) instanceof ServerPlayer reader) {
                return reader;
            }
        }
        return null;
    }

    private static Component words(ServerLevel level, LogicPost post, ServerPlayer reader) {
        BlockPos pos = post.pos();
        MutableComponent where = Component.translatable(KEY + "at", pos.getX(), pos.getY(), pos.getZ());
        if (reader.level() != level) {
            where = Component.translatable(KEY + "in", where, ProgramMessageComponents.dimension(level.dimension().location().toString()));
        }
        return Component.translatable(KEY + "says", where, NetworkWords.called(post)).withStyle(style -> style.withColor(ChatFormatting.AQUA)
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable(KEY + "stop_hint")))
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/mathmod calls off")));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        for (Iterator<Map.Entry<UUID, Deque<Component>>> all = WAITING.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<UUID, Deque<Component>> entry = all.next();
            ServerPlayer reader = reader(server, entry.getKey());
            if (reader == null || entry.getValue().isEmpty()) {
                all.remove();
                continue;
            }
            Integer last = READ.get(entry.getKey());
            if (last != null && now - last < GAP_TICKS) {
                continue;
            }
            READ.put(entry.getKey(), now);
            reader.sendSystemMessage(entry.getValue().poll());
            reader.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        if (now % 1200 == 0) {
            RUNG.values().removeIf(last -> now - last >= Ranges.CALL_PAUSE.ticks());
            READ.values().removeIf(last -> now - last >= GAP_TICKS);
        }
    }

    /** What waits for somebody, for a test. */
    static int waiting(UUID person) {
        return WAITING.getOrDefault(person, new ArrayDeque<>()).size();
    }

    static String next(UUID person) {
        return WAITING.get(person).peek().getString();
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        RUNG.clear();
        WAITING.clear();
        READ.clear();
    }

    /** {@code /mathmod calls off}: only the owner of a Roll takes a name away, but whoever signed may stop reading. */
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mathmod").then(Commands.literal("calls")
                .then(Commands.literal("on").executes(context -> read(context.getSource(), true)))
                .then(Commands.literal("off").executes(context -> read(context.getSource(), false)))));
    }

    private static int read(CommandSourceStack source, boolean reads) throws CommandSyntaxException {
        source.getPlayerOrException().setData(ModAttachments.CALLS_OFF, !reads);
        source.sendSuccess(() -> Component.translatable(KEY + (reads ? "on" : "off")), false);
        return 1;
    }
}
