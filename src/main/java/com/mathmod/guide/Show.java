package com.mathmod.guide;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;

import java.util.List;

/**
 * What a finished drawing does in a lesson, told by hand: nothing here is read from a world.
 *
 * @param until  how far its area reaches, or 0 without one
 * @param beams  where a light goes to from the Anchor, along the floor
 */
public record Show(double until, List<Actor> actors, List<Trip> trips, List<Dial> dials, List<Label> labels, List<Held> held, List<Spot> beams) {
    public static final Show NOTHING = new Show(0.0D, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());

    public enum Body { PLAYER, PIG, ZOMBIE }

    /**
     * A creature on the floor.
     *
     * @param to    where it ends
     * @param rise  how high it flies on the way there, in blocks
     * @param jumps true for one that is gone from one place and there in the other
     * @param gets  the states that it gets
     */
    public record Actor(Body body, Spot from, Spot to, double rise, boolean jumps, List<Mark> gets) {
        public Actor {
            gets = List.copyOf(gets);
        }
    }

    /** One item, from the middle of a block to another. All of the {@code back} ones go after the others. */
    public record Trip(String item, Place from, Place to, boolean back) {
    }

    /** Blocks from the Anchor. */
    public record Place(double x, double y, double z) {
    }

    /**
     * The ring of a symbol while it works.
     *
     * @param part how much of it is full, in percent
     */
    public record Dial(Spot spot, int part) {
    }

    /** A number in the air. */
    public record Label(Place place, String text) {
    }

    /** A symbol in the air. */
    public record Held(Place place, Mark mark) {
    }

    public Show {
        actors = List.copyOf(actors);
        trips = List.copyOf(trips);
        dials = List.copyOf(dials);
        labels = List.copyOf(labels);
        held = List.copyOf(held);
        beams = List.copyOf(beams);
    }
}
