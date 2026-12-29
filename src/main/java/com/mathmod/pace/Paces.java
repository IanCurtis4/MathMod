package com.mathmod.pace;

import com.mathmod.MathMod;
import com.mathmod.network.PacePayload;
import com.mathmod.solid.Shoal;
import com.mathmod.tables.Ranges;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.Level;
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
    private static final Map<Object, Clock> CLOCKS = new WeakHashMap<>();

    private Paces() {
    }

    /** Whole ticks that somebody has not lived through, for somebody else. */
    public static final class Given {
        private int ticks;

        public int ticks() {
            return ticks;
        }

        public void take() {
            ticks--;
        }

        /** Nobody was there to take the others. */
        public void keep(int most) {
            ticks = Math.min(ticks, most);
        }
    }

    /** Ticks more than usual, for all who get some in this tick. */
    private static long hurried = Long.MIN_VALUE;
    private static int more;

    /** Whoever pushes does it at the end of a tick, some blocks later than others. So what was pushed counts from the next one on. */
    private static final class Clock {
        /** Along the fourth axis, as a part of the speed of light. */
        private double speed;
        private long pushed = Long.MIN_VALUE;
        /** What it was in the tick before that. */
        private double before;
        private double saved;
        private double told = -1.0D;
        private long toldAt;
        /** Who gets what it does not live through, or {@code null}. */
        private Given given;
        private long kept = Long.MIN_VALUE;
        private long hurried = Long.MIN_VALUE;
        private int more;
        /** True while it lives through such a tick, which nobody takes away. */
        private boolean extra;

        private void push(double more, long now) {
            if (pushed == now) {
                speed = Shoal.together(speed, more);
                return;
            }
            before = pushed == now - 1L ? speed : 0.0D;
            speed = more;
            pushed = now;
        }

        private double speed(long now) {
            return pushed == now ? before : pushed == now - 1L ? speed : 0.0D;
        }

        /** True when a whole tick has come together. */
        private boolean lives(double pace) {
            saved += pace;
            if (saved < 1.0D) {
                if (given != null) {
                    given.ticks++;
                }
                return false;
            }
            saved -= 1.0D;
            return true;
        }
    }

    /** For the next tick of a creature, a thing or a block. Several that push it at once add up as speeds do. */
    public static void push(ServerLevel level, Object thing, double speed, @Nullable Given given) {
        Clock clock = CLOCKS.computeIfAbsent(thing, any -> new Clock());
        clock.push(speed, level.getGameTime());
        clock.given = given;
    }

    /** One tick more for something, right now. @return false when it or the server cannot take any more in this tick */
    public static boolean hurry(ServerLevel level, Object thing) {
        long now = level.getServer().getTickCount();
        if (hurried != now) {
            hurried = now;
            more = 0;
        }
        Clock clock = CLOCKS.computeIfAbsent(thing, any -> new Clock());
        if (clock.hurried != now) {
            clock.hurried = now;
            clock.more = 0;
        }
        if (more >= Ranges.SHOAL_EXTRA.count() || clock.more + 1 > Ranges.SHOAL_FASTEST.now() - 1.0D) {
            return false;
        }
        more++;
        clock.more++;
        if (thing instanceof BlockEntity block) {
            tick(level, block);
        } else if (thing instanceof Entity entity) {
            clock.extra = true;
            level.tickNonPassenger(entity);
            clock.extra = false;
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> void tick(ServerLevel level, T block) {
        BlockEntityTicker<T> ticker = block.getBlockState().getTicker(level, (BlockEntityType<T>) block.getType());
        if (ticker != null) {
            ticker.tick(level, block.getBlockPos(), block.getBlockState(), block);
        }
    }

    /** Something that stays, and gets the time of others at this pace. */
    public static void keep(ServerLevel level, Object thing, double pace) {
        Clock clock = CLOCKS.computeIfAbsent(thing, any -> new Clock());
        clock.kept = level.getGameTime();
        if (thing instanceof Entity entity && !(entity instanceof LivingEntity)) {
            tell(level, clock, entity, pace);
        }
    }

    /** For those who see it. */
    private static void tell(ServerLevel level, Clock clock, Entity entity, double pace) {
        long now = level.getGameTime();
        if (Math.abs(clock.told - pace) > SAME || now - clock.toldAt >= TELL_TICKS) {
            clock.told = pace;
            clock.toldAt = now;
            PacketDistributor.sendToPlayersTrackingEntity(entity, new PacePayload(entity.getId(), pace));
        }
    }

    /** Ticks that it lives through for each one of the world. */
    public static double of(Level level, Object thing) {
        Clock clock = CLOCKS.get(thing);
        return clock == null ? 1.0D : pace(clock.speed(level.getGameTime()));
    }

    private static double pace(double speed) {
        return speed <= 0.0D ? 1.0D : Math.max(Ranges.SHOAL_SLOWEST.now(), Shoal.pace(speed));
    }

    /** True when its lost ticks went there last. */
    public static boolean gives(Object thing, Given given) {
        Clock clock = CLOCKS.get(thing);
        return clock != null && clock.given == given;
    }

    /** Whether a block gets this tick. */
    public static boolean lives(Level level, BlockEntity block) {
        Clock clock = CLOCKS.isEmpty() || level.isClientSide ? null : CLOCKS.get(block);
        if (clock == null) {
            return true;
        }
        double speed = clock.speed(level.getGameTime());
        if (speed <= 0.0D && Math.max(clock.pushed, clock.kept) < level.getGameTime() - 1L) {
            CLOCKS.remove(block);
        }
        return speed <= 0.0D || clock.lives(pace(speed));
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
        double speed = clock.speed(now);
        if (clock.extra || clock.kept >= now - 1L && speed <= 0.0D) {
            return;
        }
        if (speed <= 0.0D) {
            CLOCKS.remove(entity);
            PacketDistributor.sendToPlayersTrackingEntity(entity, new PacePayload(entity.getId(), 1.0D));
            return;
        }
        double pace = pace(speed);
        tell(level, clock, entity, pace);
        if (!clock.lives(pace)) {
            event.setCanceled(true);
        }
    }
}
