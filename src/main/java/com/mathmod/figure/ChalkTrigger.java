package com.mathmod.figure;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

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
 * once for each time it steps on.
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
        List<RuneAnchorBlockEntity> anchors = anchors(level, pos).stream()
                .map(level::getBlockEntity)
                .filter(RuneAnchorBlockEntity.class::isInstance)
                .map(RuneAnchorBlockEntity.class::cast)
                .filter(RuneAnchorBlockEntity::speaks)
                .toList();
        ServerPlayer stepper = waiting.stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).findFirst().orElse(null);
        boolean enacted = false;
        for (RuneAnchorBlockEntity anchor : anchors) {
            enacted |= anchor.trigger(level, stepper);
        }
        if (enacted) {
            level.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.6F, 1.2F);
            level.sendParticles(DustParticleOptions.REDSTONE, pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D,
                    10, 0.3D, 0.05D, 0.3D, 0.0D);
        }
        if (enacted || anchors.isEmpty()) {
            waiting.forEach(entity -> STEPS.put(entity, new Step(level.getGameTime(), true)));
        } else {
            level.scheduleTick(pos, level.getBlockState(pos).getBlock(), RuneAnchorBlockEntity.TRIGGER_REST_TICKS);
        }
    }

    /** The Anchors that the line touches or surrounds as a figure, the nearest first. */
    public static List<BlockPos> anchors(ServerLevel level, BlockPos start) {
        Set<BlockPos> line = line(level, start);
        Set<BlockPos> anchors = new HashSet<>();
        List<BlockPos> corners = new ArrayList<>();
        for (BlockPos pos : line) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (isAnchor(level, pos.relative(side))) {
                    anchors.add(pos.relative(side));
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

    private static Set<BlockPos> line(ServerLevel level, BlockPos start) {
        Set<BlockPos> line = new HashSet<>(Set.of(start));
        List<BlockPos> ends = List.of(start);
        for (int length = 0; length < REACH && !ends.isEmpty(); length++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos pos : ends) {
                for (Direction8 side : Direction8.values()) {
                    BlockPos neighbor = pos.offset(side.getStepX(), 0, side.getStepZ());
                    if (level.hasChunkAt(neighbor) && level.getBlockState(neighbor).is(ModBlocks.CHALK_GLYPH.get()) && line.add(neighbor)) {
                        next.add(neighbor);
                    }
                }
            }
            ends = next;
        }
        return line;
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
