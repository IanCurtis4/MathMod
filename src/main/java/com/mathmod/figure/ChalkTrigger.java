package com.mathmod.figure;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.CipherFloor;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;

/**
 * A chalk line with redstone on it. A creature that steps on it makes the Anchors of that line enact their proofs,
 * once for each time it steps on. So does a redstone signal, once for each time it starts.
 */
public final class ChalkTrigger {
    /** How far a line carries the step, counted in blocks of line. */
    public static final int REACH = 32;
    /** One step enacts the nearest Anchors only, so that a long line cannot start any number of proofs. */
    public static final int MAX_ANCHORS = 8;
    /** A creature off the line for longer than this steps on it anew. */
    private static final int AWAY_TICKS = 5;
    /** A creature that jumps over the line does not step on it. */
    private static final double STEP_HEIGHT = 0.25D;
    private static final Map<Entity, Step> STEPS = new WeakHashMap<>();

    /** @param answered true once an Anchor enacted its proof, or when the line has none */
    private record Step(long lastTick, boolean answered) {
    }

    private ChalkTrigger() {
    }

    /** Called every tick for each creature over the line. Returns true while its step waits for an answer. */
    public static boolean touch(ServerLevel level, BlockPos pos, Entity entity) {
        if (!stepsOn(pos, entity)) {
            return false;
        }
        long now = level.getGameTime();
        Step last = STEPS.get(entity);
        boolean answered = last != null && last.answered && now >= last.lastTick && now - last.lastTick <= AWAY_TICKS;
        STEPS.put(entity, new Step(now, answered));
        return !answered;
    }

    /** Someone was brought here, so a trigger under their feet counts as one that they already stepped on. */
    public static void arrive(ServerLevel level, Entity entity) {
        STEPS.put(entity, new Step(level.getGameTime(), true));
    }

    /** Enacts the Anchors of the line for the creatures that wait on this block. A refused step is tried again while they stay. */
    public static void answer(ServerLevel level, BlockPos pos) {
        List<LivingEntity> waiting = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos),
                entity -> stepsOn(pos, entity) && STEPS.containsKey(entity) && !STEPS.get(entity).answered);
        if (waiting.isEmpty()) {
            return;
        }
        List<RuneAnchorBlockEntity> anchors = speaking(level, pos);
        ServerPlayer stepper = waiting.stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).findFirst().orElse(null);
        boolean enacted = enact(level, pos, anchors, stepper);
        if (enacted || anchors.isEmpty()) {
            waiting.forEach(entity -> STEPS.put(entity, new Step(level.getGameTime(), true)));
        } else {
            level.scheduleTick(pos, level.getBlockState(pos).getBlock(), RuneAnchorBlockEntity.TRIGGER_REST_TICKS);
        }
    }

    /**
     * Enacts the Anchors of the line for a signal that started. Nobody is there for it, and a refusal is not tried again. An
     * Anchor that gives a signal does not listen, because it could hear itself.
     */
    public static void wake(ServerLevel level, BlockPos pos) {
        enact(level, pos, speaking(level, pos).stream().filter(anchor -> anchor.signalPower() == 0).toList(), null);
    }

    private static List<RuneAnchorBlockEntity> speaking(ServerLevel level, BlockPos pos) {
        return anchors(level, pos).stream()
                .map(level::getBlockEntity)
                .filter(RuneAnchorBlockEntity.class::isInstance)
                .map(RuneAnchorBlockEntity.class::cast)
                .filter(RuneAnchorBlockEntity::speaks)
                .toList();
    }

    /** @return true when at least one of them acted */
    private static boolean enact(ServerLevel level, BlockPos pos, List<RuneAnchorBlockEntity> anchors, @Nullable ServerPlayer stepper) {
        boolean enacted = false;
        ChalkWave wave = new ChalkWave(stepper);
        wave.joins(anchors.stream().map(RuneAnchorBlockEntity::getBlockPos).toList());
        for (RuneAnchorBlockEntity anchor : anchors) {
            enacted |= anchor.trigger(level, stepper, wave);
        }
        if (enacted) {
            level.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.6F, 1.2F);
            level.sendParticles(DustParticleOptions.REDSTONE, pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D,
                    10, 0.3D, 0.05D, 0.3D, 0.0D);
        }
        return enacted;
    }

    /** The Anchors that the line touches or surrounds as a figure, the nearest first. */
    public static List<BlockPos> anchors(ServerLevel level, BlockPos start) {
        Set<BlockPos> line = ChalkLine.of(level, start, REACH);
        Set<BlockPos> anchors = new HashSet<>();
        List<BlockPos> corners = new ArrayList<>();
        for (BlockPos pos : line) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (isAnchor(level, pos.relative(side))) {
                    anchors.add(pos.relative(side));
                } else if (level.hasChunkAt(pos.relative(side)) && level.getBlockState(pos.relative(side)).is(ModBlocks.CIPHER_PIXEL.get())) {
                    // A line that ends at a large Cipher has reached its Anchor.
                    CipherFloor.anchorOf(level, pos.relative(side)).ifPresent(anchor -> anchors.add(anchor.getBlockPos()));
                }
            }
            if (level.getBlockState(pos).getValue(ChalkGlyphBlock.CORNER)) {
                corners.add(pos);
            }
        }
        if (corners.size() >= ChalkFigure.MIN_CORNERS && corners.size() <= ChalkFigure.MAX_CORNERS) {
            BlockPos middle = new BlockPos(
                    (int) Math.round(corners.stream().mapToInt(BlockPos::getX).average().orElseThrow()), start.getY(),
                    (int) Math.round(corners.stream().mapToInt(BlockPos::getZ).average().orElseThrow()));
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
                if (isAnchor(level, pos) && ChalkFigure.read(cells(line, pos), cells(corners, pos)).found()) {
                    anchors.add(pos.immutable());
                }
            }
        }
        return anchors.stream()
                .sorted(Comparator.<BlockPos>comparingDouble(start::distSqr).thenComparing(Comparator.naturalOrder()))
                .limit(MAX_ANCHORS)
                .toList();
    }

    private static Set<ChalkFigure.Cell> cells(Collection<BlockPos> blocks, BlockPos anchor) {
        return blocks.stream()
                .map(pos -> new ChalkFigure.Cell(pos.getX() - anchor.getX(), pos.getZ() - anchor.getZ()))
                .collect(Collectors.toSet());
    }

    private static boolean isAnchor(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(ModBlocks.RUNE_ANCHOR.get());
    }

    private static boolean stepsOn(BlockPos pos, Entity entity) {
        return entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator() && !entity.isSteppingCarefully()
                && !entity.isIgnoringBlockTriggers() && entity.getY() < pos.getY() + STEP_HEIGHT;
    }
}
