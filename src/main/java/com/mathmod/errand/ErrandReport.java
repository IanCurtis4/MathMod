package com.mathmod.errand;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * How the last beat of an errand went.
 *
 * @param number the items that were carried, those that are already there, or the value of a count. Otherwise 0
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
        /** What a count or a judgement says now, from 0 to 8. */
        VALUE,
        /** The value that says how many is 0. */
        HELD,
        /** Nothing in the network gives a value to the name that says how many. */
        NO_VALUE,
        /** Nothing around it shows whether it works. */
        NO_MACHINE,
        /** More errands than one network runs. */
        CROWDED,
        /** Not in the area of a network that is lit. */
        ASLEEP,
        /** A player turned it off at a board. */
        OFF,
        /** In a network, which has not come to it yet. */
        WAITS,
        /** A kind of errand that networks do not run yet. */
        NOT_YET;

        public Mood mood() {
            return switch (this) {
                case CARRIED, ENOUGH, VALUE -> Mood.WORKS;
                case NOTHING_HERE, NOTHING_THERE, NO_ROOM, HELD, WAITS -> Mood.WAITS;
                case NO_INVENTORY, IN_STORE, UNPAID, NO_VALUE, NO_MACHINE, CROWDED, ASLEEP, OFF, NOT_YET -> Mood.STOPPED;
            };
        }
    }

    public static ErrandReport of(State state) {
        return new ErrandReport(state, 0);
    }

    /** How much a player has to care. */
    public enum Mood { WORKS, WAITS, STOPPED }

    public Component line() {
        return Component.translatable("errand.mathmod.state." + state.name().toLowerCase(Locale.ROOT), number);
    }
}
