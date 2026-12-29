package com.mathmod.dimension;

import com.mathmod.MathMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Places where a block counts as more or as less than one for how far magic reaches. It is what a dimension says about itself, for
 * a part of one. Only the server knows them, and each has to be told again before it is forgotten.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID)
public final class StretchedPlaces {
    private static final int REMEMBERED = 25;
    private static final Map<ResourceKey<Level>, Map<BlockPos, Place>> PLACES = new HashMap<>();

    private record Place(double reach, double times, long until) {
    }

    private StretchedPlaces() {
    }

    public static void tell(Level level, BlockPos middle, double reach, double times) {
        PLACES.computeIfAbsent(level.dimension(), any -> new HashMap<>()).put(middle.immutable(), new Place(reach, times, level.getGameTime() + REMEMBERED));
    }

    public static void forget(Level level, BlockPos middle) {
        PLACES.getOrDefault(level.dimension(), new HashMap<>()).remove(middle);
    }

    /** What is in force at a point. Of several places around it, only the one that changes most counts. */
    static DimensionConstants at(Level level, Vec3 point, DimensionConstants usual) {
        Map<BlockPos, Place> here = level.isClientSide ? null : PLACES.get(level.dimension());
        if (here == null || here.isEmpty()) {
            return usual;
        }
        here.values().removeIf(place -> place.until < level.getGameTime());
        double times = 1.0D;
        for (Map.Entry<BlockPos, Place> place : here.entrySet()) {
            if (place.getKey().getCenter().distanceToSqr(point) <= place.getValue().reach * place.getValue().reach && Math.abs(Math.log(place.getValue().times)) > Math.abs(Math.log(times))) {
                times = place.getValue().times;
            }
        }
        return times == 1.0D ? usual : new DimensionConstants(usual.dimensionId(), Math.clamp(usual.rangeScale() * times, DimensionConstants.MIN_RANGE_SCALE, DimensionConstants.MAX_RANGE_SCALE), usual.blockedAspects());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        PLACES.clear();
    }
}
