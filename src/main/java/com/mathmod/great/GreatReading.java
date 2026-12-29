package com.mathmod.great;

import com.mathmod.great.GreatVerb.Question;
import com.mathmod.library.Gives;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * What a great figure says. It does not look at how the drawings on its corners are made, only at what they give.
 *
 * @param verb    empty when nothing uses a figure of this shape
 * @param corners clockwise, from the first question. Without a verb, from the first corner
 * @param trouble why it does nothing, or {@code null}
 */
public record GreatReading(Optional<GreatVerb> verb, List<Corner> corners, Trouble trouble) {
    public enum Problem {
        /** A side is still a guide. */
        OPEN,
        NO_VERB,
        /** The Cipher in the middle acts on no creature, or asks another number of questions. */
        NO_SPREAD,
        /** A great figure stands on the corner of this one, and rituals only go one level deep. */
        NESTED,
        /** The corner gives something else than it is asked for. */
        WRONG_CORNER,
        /** Nobody answers the question that has no usual answer. */
        NO_START
    }

    /** @param corner the one to look at, or {@code null} */
    public record Trouble(Problem problem, Corner corner) {
    }

    /**
     * @param index    its number in the figure
     * @param question what it is asked, or {@code null} without a verb
     * @param given    what stands on it gives. Empty when nothing is drawn there
     */
    public record Corner(int index, Question question, Optional<Gives> given) {
        /** An empty corner is no mistake: it gets the usual answer. */
        public boolean right() {
            return question != null && (given.isEmpty() || given.get() == question.takes());
        }
    }

    /**
     * What stands in the middle.
     *
     * @param cipher true when a Cipher says what the figure does, and not its shape
     * @param verb   what it makes of the figure. Empty for a Cipher that cannot be spread
     */
    public record Middle(boolean cipher, Optional<GreatVerb> verb) {
        public static final Middle EMPTY = new Middle(false, Optional.empty());
    }

    public GreatReading {
        corners = List.copyOf(corners);
    }

    public boolean found() {
        return trouble == null;
    }

    public static GreatReading of(GreatFigure figure, List<Optional<Gives>> given) {
        return of(figure, given, false);
    }

    public static GreatReading of(GreatFigure figure, List<Optional<Gives>> given, boolean dives) {
        return of(figure, given, dives, Middle.EMPTY);
    }

    /**
     * @param given what each corner gives, by its number in the figure
     * @param dives true when a pole stands over the middle, or its guide. It makes another drill of a triangle
     */
    public static GreatReading of(GreatFigure figure, List<Optional<Gives>> given, boolean dives, Middle middle) {
        GreatReading best = null;
        int most = -1;
        // The figure starts where most of its corners answer. Between equals, the corner that was drawn first starts.
        for (GreatVerb verb : GreatVerb.values()) {
            if (middle.cipher() ? middle.verb().filter(verb::equals).isEmpty() : verb.spreads() || verb == (dives ? GreatVerb.DRILL : GreatVerb.DESCENT)) {
                continue;
            }
            for (int start = 0; start < figure.corners() && verb.shape().equals(figure.shape()); start++) {
                List<Corner> corners = corners(verb, start, given);
                // The one that has to be answered counts more than all the others.
                int fits = corners.stream().filter(corner -> corner.given().isPresent() && corner.right()).mapToInt(corner -> corner.question().starts() ? corners.size() : 1).sum();
                if (fits > most) {
                    most = fits;
                    best = new GreatReading(Optional.of(verb), corners, null);
                }
            }
        }
        if (best == null) {
            best = new GreatReading(Optional.empty(), IntStream.range(0, figure.corners()).mapToObj(index -> new Corner(index, null, given.get(index))).toList(), null);
        }
        return new GreatReading(best.verb, best.corners, trouble(figure, best, middle));
    }

    private static List<Corner> corners(GreatVerb verb, int start, List<Optional<Gives>> given) {
        List<Corner> corners = new ArrayList<>();
        for (Question question : verb.questions()) {
            int index = (start + corners.size()) % given.size();
            corners.add(new Corner(index, question, given.get(index)));
        }
        return corners;
    }

    private static Trouble trouble(GreatFigure figure, GreatReading reading, Middle middle) {
        if (reading.verb.isEmpty()) {
            return new Trouble(middle.cipher() ? Problem.NO_SPREAD : Problem.NO_VERB, null);
        }
        if (!figure.closed()) {
            return new Trouble(Problem.OPEN, null);
        }
        for (Corner corner : reading.corners) {
            if (!corner.right()) {
                return new Trouble(corner.given().get() == Gives.GREAT ? Problem.NESTED : Problem.WRONG_CORNER, corner);
            }
        }
        return reading.corners.getFirst().question().starts() && reading.corners.getFirst().given().isEmpty() ? new Trouble(Problem.NO_START, reading.corners.getFirst()) : null;
    }
}
