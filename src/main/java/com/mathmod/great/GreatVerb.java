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
    WARD(new Shape(4, 1), Question.WHO, Question.STATE, Question.LEVEL, Question.HOW_LONG);

    /** What a corner asks, and what it takes for an answer. */
    public enum Question {
        WHO(Gives.PEOPLE, true),
        STATE(Gives.ACTION, false),
        LEVEL(Gives.VALUE, false),
        HOW_LONG(Gives.REMAINDER, false);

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

    /** Clockwise. The first one has no usual answer. */
    public List<Question> questions() {
        return questions;
    }
}
