package com.mathmod.terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** One block of a {@link TerrainWork}: what is there and what comes there. */
public record BlockChange(BlockPos pos, BlockState before, BlockState after) {
    public BlockChange {
        pos = pos.immutable();
    }

    static BlockChange removal(BlockPos pos, BlockState before) {
        return new BlockChange(pos, before, Blocks.AIR.defaultBlockState());
    }

    /** True when something that stands there goes away. */
    boolean breaks() {
        return !before.isAir();
    }

    /** True when something new stands there. */
    boolean places() {
        return !after.isAir();
    }
}
