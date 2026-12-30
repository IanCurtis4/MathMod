package com.mathmod.ritual;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.SolidPieces;
import com.mathmod.path.PathLine;
import com.mathmod.path.PathLine.At;
import com.mathmod.registry.ModBlocks;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction8;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** The lines of chalk in a world, as a path goes over them. It loads nothing. */
record PathFloor(ServerLevel level) implements PathLine.Floor {
    static BlockPos pos(At at) {
        return new BlockPos(at.x(), at.y(), at.z());
    }

    static At at(BlockPos pos) {
        return new At(pos.getX(), pos.getY(), pos.getZ());
    }

    static boolean isChalk(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get());
    }

    @Override
    public boolean isLoaded(At at) {
        return level.isLoaded(pos(at));
    }

    /** Along the links that somebody sees, so that a corner counts as many blocks as it has. */
    @Override
    public List<At> next(At at) {
        BlockPos pos = pos(at);
        if (!level.isLoaded(pos)) {
            return List.of();
        }
        BlockState state = level.getBlockState(pos);
        List<At> next = new ArrayList<>();
        if (state.is(ModBlocks.CHALK_GLYPH.get())) {
            for (Direction8 side : Direction8.values()) {
                BlockPos beside = pos.offset(side.getStepX(), 0, side.getStepZ());
                if (ChalkGlyphBlock.linked(state, side) && (!level.isLoaded(beside) || level.getBlockState(beside).is(ModBlocks.CHALK_GLYPH.get()))) {
                    next.add(at(beside));
                }
            }
        }
        return next;
    }

    @Override
    public double half(At at) {
        return Ranges.PATH_HALF.now();
    }

    /** Chalk over a node of chalk, or over a block of gems in the floor. */
    @Override
    public boolean isNode(At at) {
        return SolidPieces.isNode(level.getBlockState(pos(at).below()));
    }
}
