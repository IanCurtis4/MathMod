package com.mathmod.library;

/** What a whole drawing gives when it stands on the corner of a larger one. A corner only takes what it asks for. */
public enum Gives {
    /** Something that is done: a push, a state, a transport. */
    ACTION,
    /** From 0 to 8. */
    VALUE,
    /** The store of a network. */
    STORE,
    /** A place to travel to. */
    WAY,
    /** Those who signed a roll. */
    PEOPLE,
    /** What pays. Only a Cistern gives it. */
    REMAINDER,
    /** What a figure between Anchors does, which no corner takes: rituals only go one level deep. */
    GREAT,
    /** What melts into an alloy. */
    MIXTURE,
    NOTHING;

    /** @param sheet true for a sheet, which has no Anchor and so stands on no corner */
    public static Gives of(Does does, boolean sheet) {
        return sheet ? NOTHING : switch (does) {
            case PUSH, KEEP, CARRY, STOCK, MAKE, CHANGE -> ACTION;
            case MEASURE, COUNT, JUDGE, LIST -> VALUE;
            case STORE, CHAMBER -> STORE;
            case TRAVEL -> WAY;
            case GREAT -> GREAT;
            case ROLL -> PEOPLE;
            case MIX -> MIXTURE;
            case SUN, SOLID, THEOREM, DRAWING -> NOTHING;
        };
    }
}
