package com.mathmod.block;

import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * How lines of chalk go over the surface of the world: along floor, wall and ceiling, around their corners, and up and down steps.
 * Each block of the world has at most one line in it, on one of its sides.
 */
public final class ChalkSurface {
    private ChalkSurface() {
    }

    /** The side of its block on which chalk lies, or {@code null} for anything else. */
    @Nullable
    public static Direction face(BlockState state) {
        return state.is(ModBlocks.CHALK_GLYPH.get()) ? Direction.DOWN : state.is(ModBlocks.SURFACE_CHALK.get()) ? state.getValue(SurfaceChalkBlock.FACE) : null;
    }

    public static boolean isChalk(BlockState state) {
        return face(state) != null;
    }

    private static boolean lies(BlockGetter level, BlockPos pos, Direction face) {
        return face(level.getBlockState(pos)) == face;
    }

    /** The four ways along a side, as the model of a floor calls them: north, east, south and west. */
    static List<Direction> ways(Direction face) {
        return switch (face) {
            case DOWN -> List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
            case UP -> List.of(Direction.SOUTH, Direction.EAST, Direction.NORTH, Direction.WEST);
            default -> List.of(Direction.DOWN, face.getOpposite().getClockWise(), Direction.UP, face.getOpposite().getCounterClockWise());
        };
    }

    /** Lines that go on this way, but not in the same plane. */
    static List<BlockPos> bends(BlockGetter level, BlockPos pos, Direction face, Direction way) {
        BlockPos beside = pos.relative(way);
        if (lies(level, beside, face)) {
            return List.of();
        }
        BlockPos over = beside.relative(face.getOpposite());
        BlockPos under = beside.relative(face);
        List<BlockPos> found = new ArrayList<>();
        // Into a corner, seen from both of its sides, then around an edge, and one step up or down.
        Map.of(pos.relative(face.getOpposite()), way, beside, way).forEach((at, side) -> add(level, at, side, found));
        add(level, under, way.getOpposite(), found);
        add(level, over, face, found);
        add(level, under, face, found);
        return found;
    }

    /** The lines that a link of this one leads to. What is not loaded counts as one, because nobody knows. */
    public static List<BlockPos> beyond(Level level, BlockPos pos, Direction face, Direction8 side) {
        BlockPos beside = SurfaceChalkBlock.beside(pos, face, side);
        return !level.isLoaded(beside) || lies(level, beside, face) ? List.of(beside) : side.ordinal() % 2 == 0 ? bends(level, pos, face, ways(face).get(side.ordinal() / 2)) : List.of();
    }

    private static void add(BlockGetter level, BlockPos pos, Direction face, List<BlockPos> found) {
        if (lies(level, pos, face)) {
            found.add(pos);
        }
    }

    /** The middle of the line in this block, on its surface. What is no chalk counts as a floor. */
    public static Vec3 point(BlockGetter level, BlockPos pos) {
        Direction face = face(level.getBlockState(pos));
        return Vec3.atCenterOf(pos).relative(face == null ? Direction.DOWN : face, 0.5D);
    }

    /** What the line is drawn on. */
    public static BlockPos ground(BlockGetter level, BlockPos pos) {
        Direction face = face(level.getBlockState(pos));
        return pos.relative(face == null ? Direction.DOWN : face);
    }

    /** Blocks only tell their six neighbours about a change. Around an edge and over a step a line is not one of those. */
    static void tellBends(LevelAccessor level, BlockPos pos, int flags, int recursionLeft) {
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos at = pos.offset(x, y, z);
                    if (Math.abs(x) + Math.abs(y) + Math.abs(z) != 2) {
                        continue;
                    }
                    BlockState now = level.getBlockState(at);
                    BlockState next = now.getBlock() instanceof ChalkGlyphBlock floor ? floor.link(now, level, at) : now.getBlock() instanceof SurfaceChalkBlock ? SurfaceChalkBlock.link(now, level, at) : now;
                    if (next != now) {
                        Block.updateOrDestroy(now, next, level, at, flags, recursionLeft);
                    }
                }
            }
        }
    }
}
