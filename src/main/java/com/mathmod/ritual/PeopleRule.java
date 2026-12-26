package com.mathmod.ritual;

import java.util.Locale;

/**
 * What magic that nobody started needs before it may act on a person. The server chooses one. Magic that somebody started,
 * with a hand or a step, does not ask.
 */
public enum PeopleRule {
    /** Only a lit Altar of Correspondence, on those in its area. */
    ALTAR,
    /** Only on those who signed a Roll that chalk joins to the Anchor. */
    SIGNATURE,
    ALTAR_OR_SIGNATURE,
    /** Only an altar, and only on those who signed. */
    ALTAR_AND_SIGNATURE,
    /** On any player in reach. Nothing is asked. */
    ANYONE,
    /** On no player. */
    NOBODY;

    /**
     * As safe as before there was a choice: an altar serves its area, which people walk into, and anything else needs a
     * signature.
     */
    public static final PeopleRule USUAL = ALTAR_OR_SIGNATURE;

    /**
     * @param altar  true when a lit altar acts, and the person is in its area
     * @param signed true when the person signed a Roll of that Anchor
     */
    public boolean allows(boolean altar, boolean signed) {
        return switch (this) {
            case ALTAR -> altar;
            case SIGNATURE -> signed;
            case ALTAR_OR_SIGNATURE -> altar || signed;
            case ALTAR_AND_SIGNATURE -> altar && signed;
            case ANYONE -> true;
            case NOBODY -> false;
        };
    }

    /** What a player reads about it. */
    public String translationKey() {
        return "automatic.mathmod.rule." + name().toLowerCase(Locale.ROOT);
    }
}
