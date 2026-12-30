package com.mathmod.ritual;

import com.mathmod.block.ChalkPowderBlockEntity;
import com.mathmod.block.ChalkSurface;
import com.mathmod.item.ChalkPowder;
import net.minecraft.core.Direction;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.SolidPieces;
import com.mathmod.path.PathLine;
import com.mathmod.path.PathLine.At;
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
        return ChalkSurface.isChalk(level.getBlockState(pos));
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
        Direction face = ChalkSurface.face(state);
        if (face != null) {
            for (Direction8 side : Direction8.values()) {
                if (ChalkGlyphBlock.linked(state, side)) {
                    ChalkSurface.beyond(level, pos, face, side).forEach(beside -> next.add(at(beside)));
                }
            }
        }
        return next;
    }

    @Override
    public double half(At at) {
        return ChalkPowderBlockEntity.in(level, pos(at)).map(ChalkPowder::half).orElseGet(Ranges.PATH_HALF::now);
    }

    /** Chalk over a node of chalk, or over a block of gems in the floor or wall. */
    @Override
    public boolean isNode(At at) {
        return SolidPieces.isNode(level.getBlockState(ChalkSurface.ground(level, pos(at))));
    }
}
