package com.mathmod.ritual;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.ChalkPowderBlockEntity;
import com.mathmod.block.ChalkSurface;
import com.mathmod.block.SolidPieces;
import com.mathmod.item.ChalkPowder;
import com.mathmod.path.PathLine;
import com.mathmod.path.PathLine.At;
import com.mathmod.registry.ModBlocks;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The lines of chalk in a world, as a path goes over them: lines on a surface, and rows of bars in the air or in the ground. The
 * end of a line that lies on a bar goes on over the bar. It loads nothing.
 */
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

    private static boolean isBar(BlockState state) {
        return state.is(ModBlocks.CHALK_BAR.get()) || state.is(ModBlocks.MINERAL_BAR.get());
    }

    private static boolean isOfRow(BlockState state) {
        return !state.isAir() && (isBar(state) || SolidPieces.isNode(state));
    }

    /** The middle of the line in this block. Of a bar it is the top, because whoever follows it walks there. */
    static Vec3 point(ServerLevel level, BlockPos pos) {
        return isOfRow(level.getBlockState(pos)) ? Vec3.atBottomCenterOf(pos.above()) : ChalkSurface.point(level, pos);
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
        if (face == null) {
            if (isOfRow(state) && !Plotter.isRow(level, pos)) {
                row(pos, next);
                if (isBar(state)) {
                    chalkOn(pos).stream().filter(chalk -> isEnd(level.getBlockState(chalk))).forEach(chalk -> next.add(at(chalk)));
                }
            }
            return next;
        }
        for (Direction8 side : Direction8.values()) {
            if (ChalkGlyphBlock.linked(state, side)) {
                ChalkSurface.beyond(level, pos, face, side).forEach(beside -> next.add(at(beside)));
            }
        }
        BlockPos ground = pos.relative(face);
        BlockState under = level.getBlockState(ground);
        if (isBar(under)) {
            if (isEnd(state) && !Plotter.isRow(level, ground)) {
                next.add(at(ground));
            }
        } else if (SolidPieces.isNode(under)) {
            row(ground, next);
        }
        return next;
    }

    /** A line that only crosses a row does not go down into it. */
    private static boolean isEnd(BlockState chalk) {
        int links = 0;
        for (Direction8 side : Direction8.values()) {
            links += ChalkGlyphBlock.linked(chalk, side) ? 1 : 0;
        }
        return links <= 1;
    }

    private List<BlockPos> chalkOn(BlockPos block) {
        List<BlockPos> found = new ArrayList<>();
        for (Direction side : List.of(Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)) {
            BlockPos beside = block.relative(side);
            if (ChalkSurface.face(level.getBlockState(beside)) == side.getOpposite()) {
                found.add(beside);
            }
        }
        return found;
    }

    /** The bars and nodes that touch this one. Two that only touch at an edge or a corner count when nothing leads around it. */
    private void row(BlockPos pos, List<At> next) {
        boolean[] there = new boolean[27];
        for (int i = 0; i < there.length; i++) {
            BlockPos beside = pos.offset(i / 9 - 1, i / 3 % 3 - 1, i % 3 - 1);
            there[i] = i != 13 && isOfRow(level.getBlockState(beside)) && !Plotter.isRow(level, beside);
        }
        for (int i = 0; i < there.length; i++) {
            if (!there[i]) {
                continue;
            }
            int x = i / 9 - 1;
            int y = i / 3 % 3 - 1;
            int z = i % 3 - 1;
            boolean around = false;
            // Every block between the two, of which each coordinate is that of one of them.
            for (int part = 1; part < 7; part++) {
                int beside = ((part & 1) == 0 ? 0 : x) * 9 + ((part & 2) == 0 ? 0 : y) * 3 + ((part & 4) == 0 ? 0 : z) + 13;
                around |= beside != 13 && beside != i && there[beside];
            }
            if (!around) {
                BlockPos other = pos.offset(x, y, z);
                // A node with chalk on it is one place, whichever way somebody comes to it.
                next.add(at(isBar(level.getBlockState(other)) ? other : chalkOn(other).stream().findFirst().orElse(other)));
            }
        }
    }

    @Override
    public double half(At at) {
        return ChalkPowderBlockEntity.in(level, pos(at)).map(ChalkPowder::half).orElseGet(Ranges.PATH_HALF::now);
    }

    /** Chalk over a node of chalk, or over a block of gems in the floor or wall, or such a node in a row of bars. */
    @Override
    public boolean isNode(At at) {
        BlockState state = level.getBlockState(pos(at));
        return SolidPieces.isNode(ChalkSurface.isChalk(state) ? level.getBlockState(ChalkSurface.ground(level, pos(at))) : state);
    }
}
