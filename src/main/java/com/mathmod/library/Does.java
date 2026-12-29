package com.mathmod.library;

import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Phrase;

/** What a ritual does. It is one of the tags that a ritual has by itself. */
public enum Does {
    PUSH, KEEP, TRAVEL, SUN, MEASURE, SOLID,
    STORE, CARRY, STOCK, MAKE, COUNT, JUDGE, LIST, CHANGE,
    /** A figure between Anchors, with a whole drawing on each corner. */
    GREAT,
    /** People sign there. */
    ROLL,
    /** A solid that keeps items. */
    CHAMBER,
    /** A disc that joins materials. */
    MIX,
    /** What an inscribed theorem says. */
    THEOREM,
    /** Chalk that says nothing, or nothing that can be read. */
    DRAWING;

    static Does of(Phrase phrase) {
        return switch (phrase.kind()) {
            // Between two hours the line measures the sun.
            case CARRY -> phrase.answer(Phrase.Question.HOW_FAR) instanceof Phrase.Answer.Gathered ? SUN : TRAVEL;
            case PUSH -> PUSH;
            case KEEP -> phrase.sealsBlocks() ? CHANGE : KEEP;
            case MEASURE -> MEASURE;
        };
    }

    static Does of(Errand errand) {
        return errand.stores() ? STORE : errand.writes() ? CHANGE : switch (errand.kind()) {
            case CARRY, MOVE -> CARRY;
            case STOCK -> STOCK;
            case MAKE, PART -> MAKE;
            case COUNT -> COUNT;
        };
    }
}
