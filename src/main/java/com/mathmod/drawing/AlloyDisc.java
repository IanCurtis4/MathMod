package com.mathmod.drawing;

import com.mathmod.drawing.NetworkReading.Problem;
import com.mathmod.drawing.NetworkReading.Unreadable;

import java.util.List;
import java.util.Optional;

/**
 * A {@link Disc} with {@link Sign#JOIN} in its middle: each slice is a material, and its size is its part of the mixture.
 *
 * @param parts clockwise
 */
public record AlloyDisc(List<Part> parts) {
    /** @param mark names the material, and is where its slice starts */
    public record Part(Mark mark, int eighths) {
    }

    public AlloyDisc {
        parts = List.copyOf(parts);
    }

    /** True for a drawing that means to be one, even if it cannot be read yet. */
    static boolean drawn(ChalkDrawing drawing) {
        return drawing.markAt(Spot.CENTER, Spot.SAME).filter(mark -> mark.sign() == Sign.JOIN).isPresent()
                && drawing.marks().stream().anyMatch(mark -> mark.sign() == Sign.MATTER);
    }

    static AlloyDisc read(ChalkDrawing drawing) {
        List<Disc.Slice> slices = Disc.slices(drawing);
        for (Disc.Slice slice : slices) {
            if (slice.mark().sign() != Sign.MATTER) {
                throw new Unreadable(Problem.ONLY_MATTER, slice.mark().spot(), null);
            }
            NetworkReading.checkItem(slice.mark());
            if (slice.mark().dots() > 0) {
                throw new Unreadable(Problem.NOT_ASKED, slice.mark().spot(), null);
            }
        }
        return new AlloyDisc(slices.stream().map(slice -> new Part(slice.mark(), slice.eighths())).toList());
    }

    /** Empty also for one that cannot be read. Its {@link NetworkReading} says why. */
    public static Optional<AlloyDisc> of(ChalkDrawing drawing) {
        if (!drawn(drawing)) {
            return Optional.empty();
        }
        try {
            return Optional.of(read(drawing));
        } catch (Unreadable unreadable) {
            return Optional.empty();
        }
    }
}
