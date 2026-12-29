package com.mathmod.dimension;

import com.mathmod.solid.WorldCube;
import net.minecraft.world.phys.Vec3;
import java.util.Set;
import java.util.Optional;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.TreeMap;

/**
 * Published profiles by dimension id. The server loads them from datapacks and sends the same
 * table to clients, so the screen and the cast resolve identical values. The two sides are kept
 * apart because an integrated server shares this class with its client.
 */
public final class DimensionConstantsServices {
    private static volatile Map<String, DimensionConstants> server = Map.of();
    private static volatile Map<String, DimensionConstants> client = Map.of();

    private DimensionConstantsServices() {
    }

    public static DimensionConstants forLevel(Level level) {
        return resolve(level.isClientSide ? client : server, level.dimension().location().toString());
    }

    /** The same for magic that starts at a point, which may be in a {@link StretchedPlaces stretched place}. */
    public static DimensionConstants forPlace(Level level, Vec3 point) {
        return StretchedPlaces.at(level, point, forLevel(level));
    }

    /** A dimension without a profile inherits the Overworld one, which is neutral unless a pack changes it. */
    static DimensionConstants resolve(Map<String, DimensionConstants> profiles, String dimensionId) {
        DimensionConstants own = profiles.get(dimensionId);
        if (own != null) {
            return own;
        }
        Optional<Double> written = WorldCube.law(dimensionId);
        if (written.isPresent()) {
            return new DimensionConstants(dimensionId, written.get(), Set.of());
        }
        DimensionConstants overworld = profiles.get(DimensionConstants.OVERWORLD);
        return overworld == null ? DimensionConstants.neutral(dimensionId) : overworld.in(dimensionId);
    }

    public static Map<String, DimensionConstants> serverProfiles() {
        return server;
    }

    public static void publishServer(Map<String, DimensionConstants> profiles) {
        server = Map.copyOf(profiles);
    }

    public static void publishClient(Map<String, DimensionConstants> profiles) {
        client = Map.copyOf(profiles);
    }

    /** Keeps a world's last good profiles from leaking into the next world opened in the same game. */
    public static void reset() {
        server = Map.of();
    }

    static Map<String, DimensionConstants> merge(
            Map<String, DimensionConstants> previous,
            Map<String, DimensionConstants> loaded,
            Iterable<String> rejected
    ) {
        Map<String, DimensionConstants> result = new TreeMap<>(loaded);
        for (String dimension : rejected) {
            DimensionConstants lastGood = previous.get(dimension);
            if (lastGood != null) {
                result.put(dimension, lastGood);
            }
        }
        return result;
    }
}
