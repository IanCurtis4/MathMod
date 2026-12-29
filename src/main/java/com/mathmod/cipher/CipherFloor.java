package com.mathmod.cipher;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.CipherPixels.Pixel;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** The large Ciphers on the floor, each pixel a block of chalk. */
public final class CipherFloor {
    private CipherFloor() {
    }

    public static BlockPos place(BlockPos anchor, Pixel pixel) {
        return anchor.offset(pixel.x(), 0, pixel.z());
    }

    private static boolean isPixel(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.CIPHER_PIXEL.get());
    }

    /** The first pixel that is not there. What is not loaded counts as there. */
    public static Optional<Pixel> missing(Level level, BlockPos anchor, CipherPixels meant) {
        return meant.pixels().stream().filter(pixel -> level.isLoaded(place(anchor, pixel)) && !isPixel(level, place(anchor, pixel))).findFirst();
    }

    /** What lines of chalk around an Anchor look like as pixels. A trigger is a line of its own. */
    public static CipherPixels lines(Level level, BlockPos anchor) {
        CipherPixels found = CipherPixels.EMPTY;
        for (int x = -CipherPixels.HALF; x <= CipherPixels.HALF; x++) {
            for (int z = -CipherPixels.HALF; z <= CipherPixels.HALF; z++) {
                BlockPos pos = anchor.offset(x, 0, z);
                BlockState state = level.isLoaded(pos) ? level.getBlockState(pos) : null;
                if (state != null && (state.is(ModBlocks.CIPHER_PIXEL.get()) || state.is(ModBlocks.CHALK_GLYPH.get()) && !state.getValue(ChalkGlyphBlock.TRIGGER) && state.getValue(ChalkGlyphBlock.WAX) != ChalkGlyphBlock.Wax.WET)) {
                    found = found.with(x, z, true);
                }
            }
        }
        return found;
    }

    /** The Anchor in the middle of the large Cipher that has a pixel here. */
    public static Optional<RuneAnchorBlockEntity> anchorOf(Level level, BlockPos pos) {
        for (int x = -CipherPixels.HALF; x <= CipherPixels.HALF; x++) {
            for (int z = -CipherPixels.HALF; z <= CipherPixels.HALF; z++) {
                BlockPos middle = pos.offset(-x, 0, -z);
                if (level.isLoaded(middle) && level.getBlockEntity(middle) instanceof RuneAnchorBlockEntity anchor
                        && anchor.written().flatMap(WrittenCipher::floor).orElse(CipherPixels.EMPTY).has(x, z) && !middle.equals(pos)) {
                    return Optional.of(anchor);
                }
            }
        }
        return Optional.empty();
    }

    /** Takes the pixels off the floor. */
    public static void erase(ServerLevel level, BlockPos anchor, CipherPixels pixels) {
        pixels.pixels().stream().map(pixel -> place(anchor, pixel)).filter(pos -> level.isLoaded(pos) && isPixel(level, pos)).forEach(pos -> level.removeBlock(pos, false));
    }

    /** The symbol lights up when it takes effect. */
    public static void glow(ServerLevel level, BlockPos anchor, WrittenCipher written) {
        level.sendParticles(ParticleTypes.GLOW, anchor.getX() + 0.5D, anchor.getY() + 1.2D, anchor.getZ() + 0.5D, 4, 0.2D, 0.05D, 0.2D, 0.0D);
        written.floor().ifPresent(pixels -> pixels.pixels().forEach(pixel ->
                level.sendParticles(ParticleTypes.GLOW, anchor.getX() + pixel.x() + 0.5D, anchor.getY() + 0.2D, anchor.getZ() + pixel.z() + 0.5D, 1, 0.2D, 0.05D, 0.2D, 0.0D)));
    }
}
