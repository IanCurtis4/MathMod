package com.mathmod.block;

import com.mathmod.environment.EnvironmentalFieldServices;
import com.mathmod.field.SamplePoint;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.util.NamespacedId;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** Turns the local resonance into Remainder. All lasting state is the chunk's {@link GnomonClock}. */
public class GnomonBlockEntity extends BlockEntity {
    private static final NamespacedId RESONANCE = NamespacedId.of("mathmod", "resonance");
    /** Wait between searches while no Cistern can take the finished unit. */
    private static final int SEARCH_INTERVAL_TICKS = 100;

    private long sampledGeneration = -1L;
    private int strength;
    private long nextSearchAt = Long.MIN_VALUE;

    public GnomonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GNOMON.get(), pos, state);
    }

    public static void serverTick(ServerLevel level, BlockPos pos, GnomonBlockEntity gnomon) {
        long now = level.getGameTime();
        if (Math.floorMod(now + pos.hashCode(), GnomonClock.MAX_STEP_TICKS) == 0) {
            gnomon.work(level, now);
        }
    }

    /** One step, at most once a second. A finished unit waits for room, and only one can wait. */
    void work(ServerLevel level, long now) {
        var chunk = level.getChunkAt(worldPosition);
        GnomonClock clock = chunk.getData(ModAttachments.GNOMON_CLOCK)
                .work(now, RemainderSettings.current().pointsPerTick(strength(level)));
        if (clock.unitReady() && now >= nextSearchAt) {
            Optional<RemainderCisternBlockEntity> cistern = cistern(level);
            if (cistern.isPresent()) {
                cistern.get().add(1);
                clock = clock.unitTaken();
            } else {
                nextSearchAt = now + SEARCH_INTERVAL_TICKS;
            }
        }
        chunk.setData(ModAttachments.GNOMON_CLOCK, clock);
    }

    /** Only the Gnomon's own chunk is searched, so Gnomons of several chunks cannot share a Cistern. */
    Optional<RemainderCisternBlockEntity> cistern(ServerLevel level) {
        return RemainderCisternBlockEntity.nearest(
                level, worldPosition, new ChunkPos(worldPosition), cistern -> cistern.room() > 0);
    }

    /** Absolute resonance from 0 to 15, read again only when the environment data is reloaded. */
    int strength(ServerLevel level) {
        var session = EnvironmentalFieldServices.capture(level);
        if (session.generation() != sampledGeneration) {
            double value = 0.0D;
            if (session.snapshot().channel(EnvironmentalFieldServices.resolveChannel(RESONANCE)).isPresent()) {
                value = session.sample(RESONANCE, new SamplePoint(
                        worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D));
            }
            strength = (int) Math.round(Math.min(1.0D, Math.abs(value)) * 15.0D);
            sampledGeneration = session.generation();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        return strength;
    }

    int lastStrength() {
        return strength;
    }
}
