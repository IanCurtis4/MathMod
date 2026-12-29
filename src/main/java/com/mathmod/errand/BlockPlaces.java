package com.mathmod.errand;

import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.item.Matters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Finds the blocks that an errand names, inside of its circle. An errand that names none is about what touches it. */
public final class BlockPlaces {
    /** The most blocks that one errand works with. */
    public static final int MOST = 16;
    /** How far a drawing without a circle looks, in blocks. */
    public static final double USUAL_REACH = 4.0D;

    private BlockPlaces() {
    }

    /**
     * @param usual what it means by "here"
     * @param until the radius of the circle around the drawing, or 0 without one
     */
    public static List<ItemPlace> of(Level level, BlockPos pos, Errand errand, List<ItemPlace> usual, double until) {
        return errand.block().map(block -> named(level, pos, block, until == 0.0D ? USUAL_REACH : until)).orElseGet(() ->
                errand.heats() && until > 0.0D ? near(level, pos, state -> state.getBlock() instanceof AbstractFurnaceBlock, until) : usual);
    }

    /** The nearest first. Each one opens on the side that looks at the drawing. */
    private static List<ItemPlace> named(Level level, BlockPos middle, Mark block, double reach) {
        return near(level, middle, Matters.block(block), reach);
    }

    private static List<ItemPlace> near(Level level, BlockPos middle, Predicate<BlockState> wanted, double reach) {
        return find(level, middle, wanted, reach).stream().limit(MOST).map(pos -> new ItemPlace(pos, side(middle.subtract(pos)))).toList();
    }

    /** All of them in the chunks that are there, the nearest first. */
    public static List<BlockPos> find(Level level, BlockPos middle, Predicate<BlockState> wanted, double reach) {
        return find(level, middle, wanted, reach, pos -> pos.distSqr(middle) <= reach * reach);
    }

    /** @param inside which of the places up to there, in a cube */
    public static List<BlockPos> find(Level level, BlockPos middle, Predicate<BlockState> wanted, double reach, Predicate<BlockPos> inside) {
        int blocks = Mth.floor(reach);
        BlockPos from = middle.offset(-blocks, -blocks, -blocks);
        BlockPos to = middle.offset(blocks, blocks, blocks);
        List<BlockPos> found = new ArrayList<>();
        SectionPos.betweenClosedStream(SectionPos.blockToSectionCoord(from.getX()), Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(from.getY())),
                SectionPos.blockToSectionCoord(from.getZ()), SectionPos.blockToSectionCoord(to.getX()),
                Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(to.getY())), SectionPos.blockToSectionCoord(to.getZ())).forEach(at -> {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(at.x(), at.z());
                    LevelChunkSection section = chunk == null ? null : chunk.getSection(level.getSectionIndexFromSectionY(at.y()));
                    if (section == null || !section.maybeHas(wanted)) {
                        return;
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(Math.max(from.getX(), at.minBlockX()), Math.max(from.getY(), at.minBlockY()), Math.max(from.getZ(), at.minBlockZ()),
                            Math.min(to.getX(), at.maxBlockX()), Math.min(to.getY(), at.maxBlockY()), Math.min(to.getZ(), at.maxBlockZ()))) {
                        if (!pos.equals(middle) && wanted.test(section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15)) && inside.test(pos)) {
                            found.add(pos.immutable());
                        }
                    }
                });
        return found.stream().sorted(Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(middle)).thenComparing(Comparator.naturalOrder())).toList();
    }

    private static Direction side(BlockPos way) {
        return Direction.getNearest(way.getX(), way.getY(), way.getZ());
    }
}
