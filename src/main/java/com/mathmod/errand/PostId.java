package com.mathmod.errand;

import net.minecraft.core.BlockPos;

/**
 * One figure of a drawing in the world.
 *
 * @param pos   the Anchor or the sheet that says it
 * @param index which of the figures of its drawing it is
 */
public record PostId(BlockPos pos, int index) {
}
