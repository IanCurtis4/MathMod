package com.mathmod.ritual;

import com.mathmod.ritual.Survey.Corner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The centers that are lit now, so that a sheet or a drawing can find its own: the nearest one that reaches it. Nothing is
 * saved. Each center says again on every beat that it is there. Only the server thread uses this.
 */
public final class NetworkCenters {
    /** A center that says nothing for this many ticks is in a chunk that is not loaded any more. */
    private static final int SILENCE = 2 * NetworkCenter.BEAT;
    private static final Map<ServerLevel, Map<BlockPos, Lit>> LIT = new WeakHashMap<>();

    /** @param corner what the line of the center says, or {@code null} for one that stands alone */
    private record Lit(NetworkCenter center, double reach, @Nullable Corner corner, long heard) {
    }

    /** One center of a network. */
    record Member(BlockPos anchor, NetworkCenter center) {
    }

    private NetworkCenters() {
    }

    static void keep(ServerLevel level, BlockPos anchor, NetworkCenter center, double reach, @Nullable Corner corner) {
        LIT.computeIfAbsent(level, any -> new HashMap<>()).put(anchor.immutable(), new Lit(center, reach, corner, level.getGameTime()));
    }

    /** For a center that went out, and for an Anchor that is gone. */
    public static void drop(ServerLevel level, BlockPos anchor) {
        LIT.getOrDefault(level, new HashMap<>()).remove(anchor);
    }

    /** The network that a place belongs to. */
    public static Optional<NetworkCenter> of(ServerLevel level, BlockPos pos) {
        return around(level, pos).map(Member::center);
    }

    /** The same, and where its center stands. */
    static Optional<Member> around(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Lit> lit = LIT.getOrDefault(level, Map.of());
        long now = level.getGameTime();
        return lit.entrySet().stream()
                .filter(entry -> now - entry.getValue().heard <= SILENCE && entry.getKey().distSqr(pos) <= entry.getValue().reach * entry.getValue().reach)
                .min(Comparator.comparingDouble((Map.Entry<BlockPos, Lit> entry) -> entry.getKey().distSqr(pos)).thenComparing(Map.Entry::getKey))
                .map(entry -> new Member(entry.getKey(), entry.getValue().center));
    }

    /** The corners that share a triangle with this center now, the nearest first. */
    static List<Corner> neighbors(ServerLevel level, Corner from) {
        return Survey.neighbors(from, corners(level).keySet());
    }

    static Map<Corner, Member> corners(ServerLevel level) {
        long now = level.getGameTime();
        Map<Corner, Member> corners = new HashMap<>();
        LIT.getOrDefault(level, Map.of()).forEach((anchor, lit) -> {
            if (lit.corner != null && now - lit.heard <= SILENCE) {
                corners.put(lit.corner, new Member(anchor, lit.center));
            }
        });
        return corners;
    }

    /** All the others that triangles join to a center, directly or through each other, the nearest first. */
    static List<Member> joined(ServerLevel level, Corner from) {
        Map<Corner, Member> corners = corners(level);
        Set<Corner> found = new HashSet<>(Set.of(from));
        Deque<Corner> next = new ArrayDeque<>(found);
        while (!next.isEmpty()) {
            for (Corner corner : Survey.neighbors(next.remove(), corners.keySet())) {
                if (found.add(corner)) {
                    next.add(corner);
                }
            }
        }
        found.remove(from);
        return found.stream().sorted(Comparator.comparingDouble(from::distanceTo).thenComparing(corner -> corners.get(corner).anchor))
                .map(corners::get).toList();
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
