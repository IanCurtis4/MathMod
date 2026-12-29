package com.mathmod.pace;

import com.mathmod.MathMod;
import com.mathmod.network.PacePayload;
import com.mathmod.solid.Shoal;
import com.mathmod.tables.Ranges;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Things whose clocks fall behind. Each one saves up a part of every tick, and when it has a whole one, it lives through it.
 * So whatever a tick does with it happens as often as it should: it moves, falls, burns and grows more slowly.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID)
public final class Paces {
    /** Those who see it are told again so often, because some of them came later. */
    public static final int TELL_TICKS = 10;
    private static final double SAME = 1.0E-3D;
    private static final Map<Entity, Clock> CLOCKS = new WeakHashMap<>();

    private Paces() {
    }

    private static final class Clock {
        /** Along the fourth axis, as a part of the speed of light. */
        private double speed;
        private long pushed = Long.MIN_VALUE;
        private double saved;
        private double told = -1.0D;
        private long toldAt;
    }

    /** For the next tick of that thing. Two that push it at once add up as speeds do. */
    public static void push(ServerLevel level, Entity entity, double speed) {
        Clock clock = CLOCKS.computeIfAbsent(entity, any -> new Clock());
        long now = level.getGameTime();
        clock.speed = clock.pushed == now ? Shoal.together(clock.speed, speed) : speed;
        clock.pushed = now;
    }

    /** Ticks that it lives through for each one of the world. */
    public static double of(Entity entity) {
        Clock clock = CLOCKS.get(entity);
        return clock == null || stale(clock, entity.level().getGameTime()) ? 1.0D : pace(clock.speed);
    }

    private static double pace(double speed) {
        return Math.max(Ranges.SHOAL_SLOWEST.now(), Shoal.pace(speed));
    }

    private static boolean stale(Clock clock, long now) {
        return now - clock.pushed > 1L || now < clock.pushed;
    }

    /** Last, so that a mod that stops a thing altogether has done so. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (CLOCKS.isEmpty() || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        Clock clock = CLOCKS.get(entity);
        if (clock == null) {
            return;
        }
        long now = level.getGameTime();
        if (stale(clock, now)) {
            CLOCKS.remove(entity);
            PacketDistributor.sendToPlayersTrackingEntity(entity, new PacePayload(entity.getId(), 1.0D));
            return;
        }
        double pace = pace(clock.speed);
        if (Math.abs(clock.told - pace) > SAME || now - clock.toldAt >= TELL_TICKS) {
            clock.told = pace;
            clock.toldAt = now;
            PacketDistributor.sendToPlayersTrackingEntity(entity, new PacePayload(entity.getId(), pace));
        }
        clock.saved += pace;
        if (clock.saved >= 1.0D) {
            clock.saved -= 1.0D;
        } else {
            event.setCanceled(true);
        }
    }
}
