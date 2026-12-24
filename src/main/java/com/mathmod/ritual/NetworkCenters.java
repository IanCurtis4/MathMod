package com.mathmod.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * The centers that are lit now, so that a sheet or a drawing can find its own: the nearest one that reaches it. Nothing is
 * saved. Each center says again on every beat that it is there. Only the server thread uses this.
 */
public final class NetworkCenters {
    /** A center that says nothing for this many ticks is in a chunk that is not loaded any more. */
    private static final int SILENCE = 2 * NetworkCenter.BEAT;
    private static final Map<ServerLevel, Map<BlockPos, Lit>> LIT = new WeakHashMap<>();

    private record Lit(NetworkCenter center, double reach, long heard) {
    }

    private NetworkCenters() {
    }

    static void keep(ServerLevel level, BlockPos anchor, NetworkCenter center, double reach) {
        LIT.computeIfAbsent(level, any -> new HashMap<>()).put(anchor.immutable(), new Lit(center, reach, level.getGameTime()));
    }

    /** For a center that went out, and for an Anchor that is gone. */
    public static void drop(ServerLevel level, BlockPos anchor) {
        LIT.getOrDefault(level, new HashMap<>()).remove(anchor);
    }

    /** The network that a place belongs to. */
    public static Optional<NetworkCenter> of(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Lit> lit = LIT.getOrDefault(level, Map.of());
        long now = level.getGameTime();
        return lit.entrySet().stream()
                .filter(entry -> now - entry.getValue().heard <= SILENCE && entry.getKey().distSqr(pos) <= entry.getValue().reach * entry.getValue().reach)
                .min(Comparator.comparingDouble((Map.Entry<BlockPos, Lit> entry) -> entry.getKey().distSqr(pos)).thenComparing(Map.Entry::getKey))
                .map(entry -> entry.getValue().center);
    }

    /** A sheet or a drawing changed here, so its network looks again on its next beat. */
    public static void changed(ServerLevel level, BlockPos pos) {
        of(level, pos).ifPresent(NetworkCenter::lookAgain);
    }

    /** The areas changed, so what belongs to one network may belong to another now. */
    static void lookAgain(ServerLevel level) {
        LIT.getOrDefault(level, Map.of()).values().forEach(lit -> lit.center.lookAgain());
    }
}
