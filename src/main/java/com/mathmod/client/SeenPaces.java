package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.pace.Paces;
import net.minecraft.client.multiplayer.ClientLevel;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Arrows and items with a slow or a quick clock, as somebody sees them. This side moves them by itself, so it skips the same ticks, and
 * draws them on the way in between. Creatures go where the server says, which is slow already.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
public final class SeenPaces {
    private static final Map<Integer, Seen> SEEN = new HashMap<>();
    /** Those that a frame moved, and where they really are. */
    private static final Map<Entity, Vec3[]> MOVED = new HashMap<>();

    private SeenPaces() {
    }

    private static final class Seen {
        private double pace;
        private double saved;
        private int left;
        private Vec3 from;
    }

    public static void hear(int entity, double pace) {
        if (pace == 1.0D) {
            SEEN.remove(entity);
            return;
        }
        Seen seen = SEEN.computeIfAbsent(entity, any -> new Seen());
        seen.pace = pace;
        seen.left = Paces.TELL_TICKS * 2;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null) {
            SEEN.clear();
        } else if (!Minecraft.getInstance().isPaused()) {
            hurry(Minecraft.getInstance().level);
            SEEN.values().removeIf(seen -> --seen.left < 0);
        }
    }

    /** The ticks that others gave to things. */
    private static void hurry(ClientLevel level) {
        for (Map.Entry<Integer, Seen> entry : List.copyOf(SEEN.entrySet())) {
            Seen seen = entry.getValue();
            Entity entity = seen.pace > 1.0D ? level.getEntity(entry.getKey()) : null;
            if (entity == null || entity instanceof LivingEntity) {
                continue;
            }
            Vec3 from = seen.from;
            for (seen.saved += seen.pace - 1.0D; seen.saved >= 1.0D && !entity.isRemoved(); seen.saved -= 1.0D) {
                level.tickNonPassenger(entity);
            }
            seen.from = from;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        Seen seen = SEEN.isEmpty() || !entity.level().isClientSide || entity instanceof LivingEntity ? null : SEEN.get(entity.getId());
        if (seen == null) {
            return;
        }
        if (seen.pace > 1.0D) {
            seen.from = entity.position();
            return;
        }
        seen.saved += seen.pace;
        if (seen.saved >= 1.0D) {
            seen.saved -= 1.0D;
            seen.from = entity.position();
        } else {
            event.setCanceled(true);
        }
    }

    /** A step takes more than one tick here, so only a part of it is seen in each. */
    @SubscribeEvent
    public static void beforeFrame(RenderFrameEvent.Pre event) {
        if (SEEN.isEmpty() || Minecraft.getInstance().level == null) {
            return;
        }
        double partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        SEEN.forEach((id, seen) -> {
            Entity entity = Minecraft.getInstance().level.getEntity(id);
            if (entity == null || seen.from == null || entity instanceof LivingEntity) {
                return;
            }
            MOVED.put(entity, new Vec3[]{entity.position(), new Vec3(entity.xOld, entity.yOld, entity.zOld)});
            Vec3 at = seen.from.lerp(entity.position(), seen.pace > 1.0D ? partial : Math.min(1.0D, seen.saved + seen.pace * partial));
            put(entity, at, at);
        });
    }

    @SubscribeEvent
    public static void afterFrame(RenderFrameEvent.Post event) {
        MOVED.forEach((entity, real) -> put(entity, real[0], real[1]));
        MOVED.clear();
    }

    private static void put(Entity entity, Vec3 at, Vec3 old) {
        entity.setPosRaw(at.x, at.y, at.z);
        entity.xOld = old.x;
        entity.yOld = old.y;
        entity.zOld = old.z;
    }
}
