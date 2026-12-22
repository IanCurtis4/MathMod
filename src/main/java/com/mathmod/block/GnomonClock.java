package com.mathmod.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Remainder work already done in one chunk. It belongs to the chunk and not to a Gnomon, so
 * replacing the block, adding more of them or ticking them faster never produces more: world time
 * passes once for the whole chunk.
 *
 * @param version  format of the saved data
 * @param progress points towards the next unit, at most one unit's worth
 * @param lastTick world time up to which work was counted
 */
public record GnomonClock(int version, int progress, long lastTick) {
    public static final int VERSION = 1;
    /** Six minutes at full strength for one unit. */
    public static final int POINTS_PER_UNIT = 720_000;
    public static final int MIN_POINTS_PER_TICK = 25;
    public static final int MAX_POINTS_PER_TICK = 100;
    /** Longest gap that counts. Time in which the chunk was not loaded is not worked. */
    public static final int MAX_STEP_TICKS = 20;

    public static final Codec<GnomonClock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("version").forGetter(GnomonClock::version),
            Codec.INT.fieldOf("progress").forGetter(GnomonClock::progress),
            Codec.LONG.fieldOf("last_tick").forGetter(GnomonClock::lastTick)
    ).apply(instance, GnomonClock::new));

    public GnomonClock {
        progress = Math.max(0, Math.min(POINTS_PER_UNIT, progress));
    }

    public static GnomonClock empty() {
        return new GnomonClock(VERSION, 0, Long.MIN_VALUE);
    }

    /** @param strength local field strength, 0 to 15 */
    public GnomonClock work(long now, int strength) {
        long elapsed = lastTick == Long.MIN_VALUE || now <= lastTick ? 0L : Math.min(MAX_STEP_TICKS, now - lastTick);
        return new GnomonClock(VERSION, progress + (int) elapsed * pointsPerTick(strength), now);
    }

    public boolean unitReady() {
        return progress >= POINTS_PER_UNIT;
    }

    public GnomonClock unitTaken() {
        return new GnomonClock(VERSION, progress - POINTS_PER_UNIT, lastTick);
    }

    public int percent() {
        return progress / (POINTS_PER_UNIT / 100);
    }

    public static int pointsPerTick(int strength) {
        return MIN_POINTS_PER_TICK
                + (MAX_POINTS_PER_TICK - MIN_POINTS_PER_TICK) * Math.max(0, Math.min(15, strength)) / 15;
    }

    public static double unitsPerHour(int strength) {
        return 72_000.0D * pointsPerTick(strength) / POINTS_PER_UNIT;
    }
}
