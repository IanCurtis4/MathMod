package com.mathmod.seal;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.item.Matters;
import com.mathmod.program.CirclePrice;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/** The circle that seals the blocks of one kind around its Anchor. {@link SealWork} closes all of those that it finds, or none. */
public final class SealCircle {
    private SealCircle() {
    }

    /** True for a circle that is the square of the seal. */
    public static boolean says(CircleReading circle) {
        return circle.found() && circle.phrases().getFirst().sealsBlocks();
    }

    /** What the circle would seal now, the nearest to the Anchor first. */
    public static List<BlockPos> around(ServerLevel level, BlockPos anchor, CircleReading circle) {
        return around(level, anchor, circle.phrases().getFirst().whoMark(), circle.until() > 0.0D ? circle.until() : BlockPlaces.USUAL_REACH, circle.from());
    }

    public static List<BlockPos> around(ServerLevel level, BlockPos anchor, Mark block, double until, double from) {
        return BlockPlaces.find(level, anchor, Matters.block(block), until).stream()
                .filter(pos -> pos.distSqr(anchor) >= from * from).limit(Ranges.SEALED_AT_ONCE.count()).toList();
    }

    /** What it costs to seal these. The price of the circle is that of one block, which is also what it says without any. */
    public static CirclePrice price(CirclePrice circle, List<BlockPos> blocks) {
        return circle.times(Math.max(1, blocks.size()));
    }
}
