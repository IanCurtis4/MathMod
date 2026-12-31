package com.mathmod.errand;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * How the last beat of an errand went.
 *
 * @param matter the id of what is missing, or of a group of it. Otherwise empty
 * @param number how much was carried, how much is already there, or the value of a count. Otherwise 0
 */
public record ErrandReport(State state, int number, String matter) {
    public enum State {
        CARRIED,
        /** The place already has as many as it should. */
        ENOUGH,
        /** The place has nothing that the errand could bring to the network. */
        NOTHING_HERE,
        /** The network has nothing that the errand could bring to the place. */
        NOTHING_THERE,
        NO_ROOM,
        /** Nothing around it holds what the errand is about. */
        NO_INVENTORY,
        /** Its place is a part of the store already. */
        IN_STORE,
        UNPAID,
        /** What a count or a judgement says now, from 0 to 8. */
        VALUE,
        /** So many were made, or came out of a machine. */
        MADE,
        /** A machine works on it. */
        MAKING,
        /** The network has not got something that goes in. */
        MISSING,
        /** The network has nothing that becomes it. */
        NO_INPUT,
        /** The furnace has something to smelt and nothing to burn. */
        NO_FUEL,
        /** The machine is full of something else. */
        BUSY,
        /** This block does not make it. */
        NO_RECIPE,
        /** A machine whose recipes nobody knows, and the figure does not say what goes in. */
        NO_SOURCE,
        /** Nothing around it makes things. */
        NO_BENCH,
        /** The value that says how many is 0. */
        HELD,
        /** It only works when something calls its Anchor. */
        UNCALLED,
        /** Nothing in the network gives a value to the name that says how many. */
        NO_VALUE,
        /** The list that it is, or that says how many, has no beads, and its drawing says that this is no answer. */
        NOTHING,
        /** Nothing around it shows whether it works. */
        NO_MACHINE,
        /** More errands than one network runs. */
        CROWDED,
        /** Not in the area of a network that is lit. */
        ASLEEP,
        /** A player turned it off at a board. */
        OFF,
        /** Lots were drawn, and it was not its turn. */
        NOT_NOW,
        /** In a network, which has not come to it yet. */
        WAITS,
        /** The network may not change this block. */
        NO_STATE,
        /** Nothing in the circle has lain there for long enough. */
        NOTHING_LOOSE,
        /** All that lies in the circle was thrown by somebody who did not sign. */
        NOT_SIGNED,
        /** There is no sky here to feel. */
        NO_SKY,
        /** What the disc names is not raw, or no furnace makes anything of it. */
        NOT_RAW,
        /** One batch of a disc is done. */
        PARTED,
        /** An engine gave energy. */
        POWERED,
        /** So many furnaces are hot enough to cook. */
        HEATING,
        /** A beam burns a creature. */
        BURNING,
        /** Furnaces without anything to cook, which get no heat. */
        NOTHING_COOKS,
        /** A beam that meets nothing. */
        NOTHING_LIT,
        /** There is no furnace where the heat goes. */
        NO_FURNACE,
        /** Not even the closest furnace gets enough. */
        TOO_FAR,
        /** The batteries of the network are empty, or there are none. */
        NO_POWER,
        /** The network has nothing that holds energy. */
        NO_BATTERY,
        /** What the engine should burn does not burn. */
        NOT_FUEL,
        /** Nothing beside the engine is colder than its fuel. */
        NO_COLD,
        /** No other Anchor is below the engine. */
        NO_LANDING,
        /** Something stands between the two Anchors. */
        IN_THE_WAY,
        /** The block is as light as the air. */
        NO_WEIGHT,
        /** Over the Anchor is no closed piece with precious nodes. */
        NO_PIECE,
        /** Nobody says how much order this block is. */
        NOT_LISTED,
        /** It would take more Remainder than a Cistern holds. */
        TOO_RARE,
        /** So many percent of the energy for a block are there. */
        GATHERING,
        /** No Cistern has all the Remainder of a batch. */
        NO_ORDER,
        /** Fewer than one batch of raw matter. */
        TOO_FEW,
        /** Neither fuel nor energy for a batch. */
        NO_HEAT,
        /** A square keeps so much more order around it. */
        ORDERED,
        /** No Cistern has the Remainder for the next minute. */
        NO_REMAINDER,
        /** The slice of entropy is larger than this server lets it be. */
        TOO_PURE;

        public Mood mood() {
            return switch (this) {
                case CARRIED, ENOUGH, VALUE, MADE, PARTED, POWERED, HEATING, BURNING, MAKING, GATHERING, ORDERED -> Mood.WORKS;
                case NOTHING_COOKS, NOTHING_LIT, NOTHING_HERE, NOTHING_THERE, NO_ROOM, HELD, UNCALLED, NOTHING, MISSING, NO_INPUT, BUSY, WAITS, NOTHING_LOOSE, NOT_SIGNED, TOO_FEW, NOT_NOW -> Mood.WAITS;
                case NO_INVENTORY, IN_STORE, UNPAID, NO_VALUE, NO_MACHINE, NO_FUEL, NO_RECIPE, NO_SOURCE, NO_BENCH, CROWDED, ASLEEP, OFF, NO_STATE, NO_SKY, NOT_RAW, NO_FURNACE, TOO_FAR, NO_POWER, NO_BATTERY, NOT_FUEL, NO_COLD, NO_LANDING, IN_THE_WAY, NO_WEIGHT, NO_PIECE, NOT_LISTED, TOO_RARE, NO_ORDER, NO_REMAINDER, NO_HEAT, TOO_PURE -> Mood.STOPPED;
            };
        }
    }

    public ErrandReport(State state, int number) {
        this(state, number, "");
    }

    static ErrandReport missing(String matter) {
        return new ErrandReport(State.MISSING, 0, matter);
    }

    public static ErrandReport of(State state) {
        return new ErrandReport(state, 0);
    }

    /** How much a player has to care. */
    public enum Mood { WORKS, WAITS, STOPPED }

    public Component line() {
        return Component.translatable("errand.mathmod.state." + state.name().toLowerCase(Locale.ROOT),
                state == State.MISSING ? NetworkWords.matter(new Mark(Spot.CENTER, Sign.MATTER, 0, matter)) : number);
    }
}
