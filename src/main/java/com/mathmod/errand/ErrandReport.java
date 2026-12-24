package com.mathmod.errand;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * How the last beat of an errand went.
 *
 * @param number the items that were carried, or those that are already there. Otherwise 0
 */
public record ErrandReport(State state, int number) {
    public enum State {
        CARRIED,
        /** The place already has as many as it should. */
        ENOUGH,
        /** The place has nothing that the errand could bring to the network. */
        NOTHING_HERE,
        /** The network has nothing that the errand could bring to the place. */
        NOTHING_THERE,
        NO_ROOM,
        /** Nothing around it opens an inventory. */
        NO_INVENTORY,
        /** Its place is a part of the store already. */
        IN_STORE,
        UNPAID,
        /** More errands than one network runs. */
        CROWDED,
        /** Not in the area of a network that is lit. */
        ASLEEP,
        /** In a network, which has not come to it yet. */
        WAITS,
        /** A kind of errand that networks do not run yet. */
        NOT_YET
    }

    public static ErrandReport of(State state) {
        return new ErrandReport(state, 0);
    }

    public Component line() {
        return Component.translatable("errand.mathmod.state." + state.name().toLowerCase(Locale.ROOT), number);
    }
}
