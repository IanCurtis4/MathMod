package com.mathmod.ritual;

/**
 * Who may open and close the Chamber of somebody, and take what is sealed in it to another one. The server chooses. A Chamber
 * belongs to whoever opened it first with a hand.
 */
public enum ChamberRule {
    /** Everybody, as with a chest. */
    ANYONE,
    /** Its owner, and those who signed a Roll of the owner that chalk joins to the Anchor. */
    OWNER_OR_SIGNATURE,
    OWNER;

    public static final ChamberRule USUAL = ANYONE;

    /** @param signed true for a signature on a Roll of the owner. The Roll of somebody else says nothing here */
    public boolean allows(boolean owner, boolean signed) {
        return switch (this) {
            case ANYONE -> true;
            case OWNER_OR_SIGNATURE -> owner || signed;
            case OWNER -> owner;
        };
    }
}
