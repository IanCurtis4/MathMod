package com.mathmod.drawing;

import java.util.Optional;

/**
 * A name: a star with a symbol in its middle. Two equal ones in a network are the same value, wherever they stand. Size
 * and turn say nothing, and neither do dots.
 *
 * @param matter which item the symbol is, or empty
 */
public record Seal(Shape star, Sign sign, String matter) {
    /** The name around a symbol, or empty for a symbol without a star. The smallest star is the nearest one. */
    static Optional<Seal> of(ChalkDrawing drawing, Mark mark) {
        return DrawnFigures.figures(drawing, mark.spot()).reversed().stream()
                .filter(figure -> figure.step() > 1)
                .findFirst()
                .map(figure -> new Seal(new Shape(figure.corners(), figure.step()), mark.sign(), mark.matter()));
    }
}
