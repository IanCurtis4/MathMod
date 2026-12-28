package com.mathmod.errand;

/** Pays for what an errand moves. */
public interface Purse {
    /** How many of so many items can be paid for now. Nothing is spent yet. */
    int afford(int items);

    void spend(int items);

    /** True when so much Remainder can be paid at once, for what is more than carrying. Nothing is spent yet. */
    boolean covers(int remainder);

    void pay(int remainder);
}
