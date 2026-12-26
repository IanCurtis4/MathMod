package com.mathmod.block;

import com.mathmod.program.ProgramExecutionResult;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Set;

/** What a comparator reads on an Anchor. Its place in this list is the strength of the signal. */
public enum AnchorState {
    /** Nothing is written. */
    EMPTY,
    /** It would act now. */
    READY,
    /** It is lit, measures the sun, or gives a signal. */
    WORKS,
    /** It is lit but has nothing to go on with, or was refused because something of the price is missing. */
    WAITS,
    /** The last try was refused for another reason, or the drawing cannot be read. */
    REFUSED;

    /** The ends of the messages that ask for something of the price. */
    private static final Set<String> UNPAID = Set.of("missing_payment", "missing_material", "missing_sacrifice", "execute_missing_items",
            "execute_missing_attributes", "no_payment", "cistern_empty", "waits_blocks");

    public int signal() {
        return ordinal();
    }

    public String translationKey() {
        return "block.mathmod.rune_anchor.comparator." + name().toLowerCase(Locale.ROOT);
    }

    /**
     * What an Anchor is that does not work now.
     *
     * @param last why the last try did nothing, or {@code null} after one that worked
     */
    public static AnchorState resting(boolean written, boolean readable, @Nullable ProgramExecutionResult last) {
        if (!written) {
            return EMPTY;
        }
        if (!readable) {
            return REFUSED;
        }
        return last == null ? READY : UNPAID.contains(last.messageKey().substring(last.messageKey().lastIndexOf('.') + 1)) ? WAITS : REFUSED;
    }
}
