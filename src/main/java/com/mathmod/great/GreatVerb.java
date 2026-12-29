package com.mathmod.great;

import com.mathmod.drawing.Shape;
import com.mathmod.library.Gives;

import java.util.List;

/**
 * What a great figure does. The number of corners is the number of questions, as in a small one, and each corner is answered
 * by what the whole drawing on it gives. One of the questions has no usual answer, and the others are counted clockwise from it.
 */
public enum GreatVerb {
    /** Keeps a state on people, or on what comes near them. */
    WARD(new Shape(4, 1), Question.WHO, Question.STATE, Question.LEVEL, Question.HOW_LONG),
    /** The center of a network on a larger scale: what, where, how many and how often. */
    NEXUS(new Shape(4, 1), Question.WHERE, Question.HOW_MANY, Question.HOW_OFTEN, Question.WHAT),
    /** Takes something away: where to, how many at once and what. The outline over it says which way it goes. */
    DRILL(new Shape(3, 1), Question.WHERE_TO, Question.PACE, Question.WHAT),
    /** The same with a pole over it: a drill that goes down, sheet by sheet, and may lose all. Without the pole nobody means it. */
    DESCENT(new Shape(3, 1), Question.WHERE_TO, Question.SHEETS, Question.WHAT),
    /** Melts what a disc says, in the solid that the outline over it makes. */
    MELTING(new Shape(6, 1), Question.OF_WHAT, Question.MELTS_INTO, Question.HEAT, Question.ORDER, Question.AT_ONCE, Question.UNTIL),
    /** A Cipher that pushes stands in the middle. The corners ask what its triangle asks, and an empty one leaves the answer of the Cipher. */
    SPREAD_PUSH(new Shape(3, 1), Question.WHOM, Question.WAY, Question.HOW_MUCH),
    /** The same for a Cipher that gives a state, with the questions of its square. */
    SPREAD_KEEP(new Shape(4, 1), Question.WHOM, Question.KEPT, Question.LEVEL, Question.LASTS);

    /** What a corner asks, and what it takes for an answer. */
    public enum Question {
        WHO(Gives.PEOPLE, true),
        STATE(Gives.ACTION, false),
        LEVEL(Gives.VALUE, false),
        HOW_LONG(Gives.REMAINDER, false),
        WHERE(Gives.STORE, true),
        /** What the network is to make, or to keep somewhere. */
        HOW_MANY(Gives.ACTION, false),
        HOW_OFTEN(Gives.REMAINDER, false),
        /** The chest or the Chamber of what a drill takes. */
        WHERE_TO(Gives.STORE, true),
        /** How many blocks at once. */
        PACE(Gives.VALUE, false),
        /** How many sheets it goes down before it comes back. */
        SHEETS(Gives.VALUE, false),
        /** A list of what may go into the Chambers, or of the blocks that a drill takes. */
        WHAT(Gives.VALUE, false),
        /** The disc that joins. */
        OF_WHAT(Gives.MIXTURE, true),
        /** Where the materials are and the alloy goes. It has no usual answer either, but the disc is where the reading starts. */
        MELTS_INTO(Gives.STORE, false),
        HEAT(Gives.STORE, false),
        ORDER(Gives.REMAINDER, false),
        AT_ONCE(Gives.VALUE, false),
        UNTIL(Gives.VALUE, false),
        /** The arguments of a Cipher. */
        WHOM(Gives.PEOPLE, false),
        WAY(Gives.ACTION, false),
        HOW_MUCH(Gives.VALUE, false),
        KEPT(Gives.ACTION, false),
        LASTS(Gives.VALUE, false);

        private final Gives takes;
        private final boolean starts;

        Question(Gives takes, boolean starts) {
            this.takes = takes;
            this.starts = starts;
        }

        /** True for the one that has no usual answer. */
        public boolean starts() {
            return starts;
        }

        public Gives takes() {
            return takes;
        }
    }

    private final Shape shape;
    private final List<Question> questions;

    GreatVerb(Shape shape, Question... questions) {
        this.shape = shape;
        this.questions = List.of(questions);
    }

    public Shape shape() {
        return shape;
    }

    /** True for what only a Cipher in the middle makes of a figure. */
    public boolean spreads() {
        return this == SPREAD_PUSH || this == SPREAD_KEEP;
    }

    /** Clockwise. The first one has no usual answer, unless a Cipher gives it. */
    public List<Question> questions() {
        return questions;
    }
}
