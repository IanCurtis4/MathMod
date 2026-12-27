package com.mathmod.errand;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.tables.Prices;
import org.jetbrains.annotations.Nullable;

/**
 * What a network carries that has no pieces.
 *
 * @see Vessel
 */
public enum Substance {
    /** In thousandths of a bucket. A dot is a bucket. */
    LIQUID(8_000),
    /** The energy of other mods. It never becomes Remainder, or any generator would take the place of a Gnomon. */
    SPARK(64_000),
    REMAINDER(64);

    private final int stack;

    Substance(int stack) {
        this.stack = stack;
    }

    /** What counts as a whole stack, which is also the most that one errand carries in one beat. */
    public int stack() {
        return stack;
    }

    /** How much of it costs as much as one item. */
    public int perItem() {
        return switch (this) {
            case LIQUID -> Prices.LIQUID_PER_ITEM.count();
            case SPARK -> Prices.ENERGY_PER_ITEM.count();
            case REMAINDER -> 1;
        };
    }

    /** {@code null} for items, and for what is not carried at all. */
    @Nullable
    public static Substance of(Mark what) {
        return of(what.sign());
    }

    @Nullable
    static Substance of(Sign sign) {
        return switch (sign) {
            case LIQUID -> LIQUID;
            case SPARK -> SPARK;
            case REMAINDER -> REMAINDER;
            default -> null;
        };
    }
}
