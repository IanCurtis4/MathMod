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
    NOTHING;

    /** @param sheet true for a sheet, which has no Anchor and so stands on no corner */
    public static Gives of(Does does, boolean sheet) {
        return sheet ? NOTHING : switch (does) {
            case PUSH, KEEP, CARRY, STOCK, MAKE, CHANGE -> ACTION;
            case MEASURE, COUNT, JUDGE -> VALUE;
            case STORE -> STORE;
            case TRAVEL -> WAY;
            case SUN, SOLID, THEOREM, DRAWING -> NOTHING;
        };
    }
}
