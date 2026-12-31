package com.mathmod.drawing;

/**
 * A symbol on a spot of a drawing.
 *
 * @param dots how much, in eighths of the most there can be. None means the usual amount
 * @param matter for {@link Sign#MATTER}, the id of an item, or of a group of items after a {@code #}. For {@link Sign#LIQUID},
 *               the id of a fluid, or empty for any. For {@link Sign#BLOCK}, a block or a group like an item. For
 *               {@link Sign#TOWARD}, the name of a value of the place. For {@link Sign#CIPHER}, the copy of the Cipher. Otherwise empty
 */
public record Mark(Spot spot, Sign sign, int dots, String matter) {
    public static final int MOST_DOTS = 8;

    public Mark {
        dots = sign.measured() ? Math.clamp(dots, sign.fewestDots(), MOST_DOTS) : sign.ofShape() ? Math.clamp(dots, 0, MOST_DOTS) : 0;
        matter = sign.names() ? matter : "";
    }

    public Mark(Spot spot, Sign sign, int dots) {
        this(spot, sign, dots, "");
    }

    /** True for a group of items, which many different ones belong to. */
    public boolean group() {
        return matter.startsWith("#");
    }
}
