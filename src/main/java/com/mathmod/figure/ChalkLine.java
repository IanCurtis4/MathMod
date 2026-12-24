package com.mathmod.figure;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A line of chalk blocks on the floor, each touching the next by a side or a corner. */
public final class ChalkLine {
    private ChalkLine() {
    }

    /** The whole line that a block belongs to, in loaded chunks only. @param reach how far to follow it, in blocks of line */
    public static Set<BlockPos> of(ServerLevel level, BlockPos start, int reach) {
        Set<BlockPos> line = new HashSet<>(Set.of(start.immutable()));
        List<BlockPos> ends = List.of(start.immutable());
        for (int length = 0; length < reach && !ends.isEmpty(); length++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos pos : ends) {
                for (Direction8 side : Direction8.values()) {
                    BlockPos neighbor = pos.offset(side.getStepX(), 0, side.getStepZ());
                    if (isChalk(level, neighbor) && line.add(neighbor)) {
                        next.add(neighbor);
                    }
                }
            }
            ends = next;
        }
        return line;
    }

    public static boolean isChalk(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get());
    }

    /** True for the first and the last block of a line: at most one other is joined to it. */
    public static boolean isEnd(ServerLevel level, BlockPos pos) {
        if (!isChalk(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return Arrays.stream(Direction8.values())
                .filter(side -> ChalkGlyphBlock.linked(state, side) && isChalk(level, pos.offset(side.getStepX(), 0, side.getStepZ())))
                .count() <= 1;
    }

    /** The chalk beside a block, on its four sides. */
    public static List<BlockPos> beside(ServerLevel level, BlockPos pos) {
        return Direction.Plane.HORIZONTAL.stream().map(pos::relative).filter(side -> isChalk(level, side)).toList();
    }
}
