package com.mathmod.place;

import com.mathmod.block.PlaceSigilBlockEntity;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Sign;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** What the place around a block knows. Only what is loaded counts, and nothing is kept: the chalk on the floor is all there is. */
public final class PlaceValues {
    /** How far a value is known, in blocks, as far as the library lists drawings. */
    public static final int REACH = 64;
    /** The most values that one place knows, the nearest ones. */
    public static final int MOST = 64;

    /** @param sigil where its chalk is */
    public record Known(BlockPos sigil, PlaceValue value) {
    }

    private PlaceValues() {
    }

    /** The nearest first. The window asks this on a client too, for the chunks that it has. */
    public static List<Known> around(Level level, BlockPos middle) {
        List<Known> known = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(middle.getX() - REACH); x <= SectionPos.blockToSectionCoord(middle.getX() + REACH); x++) {
            for (int z = SectionPos.blockToSectionCoord(middle.getZ() - REACH); z <= SectionPos.blockToSectionCoord(middle.getZ() + REACH); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().forEach(entity -> {
                        if (entity instanceof PlaceSigilBlockEntity sigil && sigil.getBlockPos().distSqr(middle) <= REACH * REACH) {
                            sigil.value().ifPresent(value -> known.add(new Known(sigil.getBlockPos(), value)));
                        }
                    });
                }
            }
        }
        return known.stream().sorted(Comparator.comparingDouble((Known one) -> one.sigil().distSqr(middle)).thenComparing(Known::sigil)).limit(MOST).toList();
    }

    public static Optional<Known> named(Level level, BlockPos middle, String name) {
        return around(level, middle).stream().filter(known -> PlaceGlyph.same(known.value().name(), name)).findFirst();
    }

    /** The first name in a circle that its place does not know as a point of its own dimension. */
    public static Optional<String> missing(List<Phrase> phrases, Level level, BlockPos anchor) {
        return names(phrases).stream().filter(name -> way(level, anchor, name).isEmpty()).findFirst();
    }

    private static List<String> names(List<Phrase> phrases) {
        return phrases.stream().filter(phrase -> phrase.kind() == Phrase.Kind.PUSH && phrase.where() == Sign.TOWARD).map(Phrase::toward).toList();
    }

    private static Optional<BlockPos> point(Level level, BlockPos anchor, String name) {
        return named(level, anchor, name).flatMap(known -> known.value().held() instanceof PlaceValue.Point point && point.dimension() == level.dimension()
                ? Optional.of(point.at()) : Optional.empty());
    }

    /** From the Anchor to the point, one block long. Nothing when nobody knows the name, and never a way of no length. */
    public static Optional<Vec3> way(Level level, BlockPos anchor, String name) {
        return point(level, anchor, name).map(at -> Vec3.atLowerCornerOf(at.subtract(anchor)).normalize()).filter(way -> !way.equals(Vec3.ZERO));
    }
}
