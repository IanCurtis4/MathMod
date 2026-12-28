package com.mathmod.errand;

import com.mathmod.drawing.Mark;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * How hot a place is, on the one scale that fuels, engines and readings share.
 *
 * @param degree 0 for nothing at all, and more for hotter
 * @param from   the block that says so, or {@code null} for the air
 */
public record Warmth(int degree, @Nullable Block from) {
    /** From this temperature of a biome on it never rains, as in a desert. */
    private static final float HOT_LAND = 1.0F;

    /** What a reading tells: the block that touches the place and is the farthest from the air, or the air. */
    public static Warmth at(Level level, BlockPos pos) {
        int air = air(level, pos);
        Warmth said = new Warmth(air, null);
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            Integer degree = level.isLoaded(beside) ? of(level.getBlockState(beside)) : null;
            if (degree == null) {
                continue;
            }
            if (farther(air, degree, said.degree)) {
                said = new Warmth(degree, level.getBlockState(beside).getBlock());
            }
        }
        return said;
    }

    /** The same for a place that may have a block in it, which speaks too. */
    static Warmth on(Level level, BlockPos pos) {
        Warmth said = at(level, pos);
        Integer degree = of(level.getBlockState(pos));
        return degree != null && farther(air(level, pos), degree, said.degree) ? new Warmth(degree, level.getBlockState(pos).getBlock()) : said;
    }

    /** True for what is farther from the air than another block. Between two as far, the hotter one speaks. */
    static boolean farther(int air, int degree, int said) {
        int farther = Math.abs(degree - air) - Math.abs(said - air);
        return farther > 0 || farther == 0 && degree > said;
    }

    /** From 0 to 8. */
    public int dots() {
        return Math.clamp(degree, 0, Mark.MOST_DOTS);
    }

    /** The air of a place, by its biome. High up it is as cold as where it snows. */
    static int air(Level level, BlockPos pos) {
        if (level.dimensionType().ultraWarm()) {
            return Ranges.ENGINE_HOT_AIR.count();
        }
        Biome biome = level.getBiome(pos).value();
        return (biome.coldEnoughToSnow(pos) ? Ranges.ENGINE_SNOW_AIR : biome.getBaseTemperature() >= HOT_LAND ? Ranges.ENGINE_DESERT_AIR : Ranges.ENGINE_AIR).count();
    }

    /** How hot a block is, or {@code null} for one that is like the air. A fire that is out says nothing. */
    @Nullable
    static Integer of(BlockState state) {
        if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) {
            return null;
        }
        Integer hot = state.getBlockHolder().getData(HeatEngine.WARM);
        return hot != null ? hot : state.getBlockHolder().getData(HeatEngine.COLD);
    }
}
