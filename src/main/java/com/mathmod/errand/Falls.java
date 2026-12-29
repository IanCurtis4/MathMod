package com.mathmod.errand;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Fall;
import com.mathmod.drawing.FallLine;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What a line reads in the world, on both of its ends. An end reads the block near it that is the farthest from the air, so lava and
 * water never have to touch the chalk. A block only speaks to the end that is the nearest to it, whatever Anchor that line belongs
 * to: one block of ice does not serve a whole village.
 *
 * @param high the end that it falls from
 * @param low  the end that it falls to
 */
public record Falls(Sign sign, End high, End low) {
    /** Who takes a block that two ends are as near to does not matter, but it has to be the same one each time. */
    private static final Comparator<Vec3> ORDER = Comparator.comparingDouble(Vec3::x).thenComparingDouble(Vec3::z).thenComparingDouble(Vec3::y);

    /** @param from the block that says so, or {@code null} for the place itself */
    public record End(int degree, @Nullable Block from, @Nullable Orders order) {
        private End(int degree, @Nullable Block from) {
            this(degree, from, null);
        }
    }

    public static Falls of(ServerLevel level, BlockPos anchor, FallLine line) {
        return between(level, line.sign(), place(anchor, line.from()), place(anchor, line.to()));
    }

    /** What a line from one place to the other would read. */
    public static Falls between(ServerLevel level, Sign sign, Vec3 from, Vec3 to) {
        End one = at(level, sign, from);
        End other = at(level, sign, to);
        return one.degree >= other.degree ? new Falls(sign, one, other) : new Falls(sign, other, one);
    }

    public Fall fall() {
        return new Fall(high.degree, low.degree);
    }

    /** What the end of a line reads that is here. */
    public static End at(ServerLevel level, Sign sign, Vec3 end) {
        BlockPos pos = BlockPos.containing(end);
        boolean ordered = sign == Sign.ORDER;
        Orders here = ordered ? Orders.here(level, pos, true) : null;
        int air = ordered ? here.degree() : Warmth.air(level, pos);
        End said = new End(air, null, here);
        List<Vec3> others = null;
        int reach = Ranges.FALL_REACH.count();
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-reach, -reach, -reach), pos.offset(reach, reach, reach))) {
            Integer degree = !level.isLoaded(near) ? null : ordered ? Orders.of(level.getBlockState(near)) : Warmth.of(level.getBlockState(near));
            if (degree == null || !Warmth.farther(air, degree, said.degree)) {
                continue;
            }
            others = others == null ? ends(level, sign, pos, reach) : others;
            if (nearest(near.getCenter(), end, others)) {
                said = new End(degree, level.getBlockState(near).getBlock());
            }
        }
        return said;
    }

    private static Vec3 place(BlockPos anchor, Spot spot) {
        return anchor.getCenter().add(spot.x(), 0.0D, spot.z());
    }

    private static boolean nearest(Vec3 block, Vec3 end, List<Vec3> others) {
        double mine = block.distanceToSqr(end);
        for (Vec3 other : others) {
            double theirs = block.distanceToSqr(other);
            if (theirs < mine - Spot.SAME || Math.abs(theirs - mine) <= Spot.SAME && ORDER.compare(other, end) < 0) {
                return false;
            }
        }
        return true;
    }

    /** The ends of every line about the same that could read the same blocks as an end here. */
    private static List<Vec3> ends(ServerLevel level, Sign sign, BlockPos pos, int reach) {
        // From a block to another end, and from that to its Anchor.
        int far = 2 * reach + 1 + (int) Math.ceil(ChalkDrawing.REACH);
        List<Vec3> ends = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(pos.getX() - far); x <= SectionPos.blockToSectionCoord(pos.getX() + far); x++) {
            for (int z = SectionPos.blockToSectionCoord(pos.getZ() - far); z <= SectionPos.blockToSectionCoord(pos.getZ() + far); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (var entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof RuneAnchorBlockEntity anchor && Math.abs(anchor.getBlockPos().getY() - pos.getY()) <= 2 * reach) {
                        anchor.fallLine().filter(line -> line.sign() == sign).ifPresent(line -> {
                            ends.add(place(anchor.getBlockPos(), line.from()));
                            ends.add(place(anchor.getBlockPos(), line.to()));
                        });
                    }
                }
            }
        }
        // An end is at the same distance as itself, which takes nothing from it.
        return ends;
    }
}
