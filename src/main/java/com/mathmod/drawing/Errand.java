package com.mathmod.drawing;

import java.util.List;

/**
 * A figure about matter: what a network carries, keeps, counts or makes. The figures and their order are those of a
 * {@link Phrase}. Only the corner with two rings is different, because it says what instead of who.
 *
 * @param answers one for each question of the kind, in order
 * @param result what a count around the Anchor becomes, or {@code null}
 */
public record Errand(Kind kind, Spot center, List<Answer> answers, Result result, ChalkColor color) {
    /** Dots of an amount that does not say how many. */
    public static final int USUAL_DOTS = 4;

    public enum Question { WHAT, WHERE_TO, WHERE, HOW_MANY, HOW_OFTEN, MEASURE, UNTIL, TIMES, MADE, AT_ONCE, FROM, OF_EACH }

    /** The number of corners is the number of questions. */
    public enum Kind {
        /** Without a stop. */
        CARRY(Question.WHAT, Question.WHERE_TO),
        /** So many each beat. */
        MOVE(Question.WHAT, Question.WHERE_TO, Question.HOW_MANY),
        /** Always so many in a place. */
        STOCK(Question.WHAT, Question.WHERE, Question.HOW_MANY, Question.HOW_OFTEN),
        COUNT(Question.WHAT, Question.MEASURE, Question.WHERE, Question.UNTIL, Question.TIMES),
        /** By a recipe. */
        MAKE(Question.MADE, Question.AT_ONCE, Question.WHERE, Question.FROM, Question.OF_EACH, Question.UNTIL);

        private final List<Question> questions;

        Kind(Question... questions) {
            this.questions = List.of(questions);
        }

        public List<Question> questions() {
            return questions;
        }
    }

    /** What stands on a corner. */
    public sealed interface Answer {
        /** Nothing: the usual answer. */
        record Usual() implements Answer {
        }

        record Symbol(Mark mark) implements Answer {
        }

        /** The value that has this name in the network. */
        record Named(Seal seal) implements Answer {
        }

        /** A smaller figure, which is counted first. */
        record Inner(Errand count) implements Answer {
        }
    }

    /** Where a value goes. */
    public sealed interface Result {
        /** Redstone. */
        record Signal() implements Result {
        }

        /** The chalk line that touches the drawing. */
        record Note() implements Result {
        }

        /** Every equal name in the network. */
        record Named(Seal seal) implements Result {
        }
    }

    /** What one dot of an amount is worth. */
    public enum Unit { EIGHTHS_OF_A_STACK, STACKS, EIGHTHS_OF_THE_ROOM }

    /** @param dots from 1 to 8 */
    public record Amount(Unit unit, int dots) {
    }

    public Errand {
        answers = List.copyOf(answers);
    }

    public Answer answer(Question question) {
        return answers.get(kind.questions().indexOf(question));
    }

    /** The answer of the corner with two rings. */
    public Mark what() {
        return ((Answer.Symbol) answers.getFirst()).mark();
    }

    /** {@link Sign#HERE} or {@link Sign#NETWORK}. */
    public Sign place() {
        Question question = kind.questions().contains(Question.WHERE_TO) ? Question.WHERE_TO : Question.WHERE;
        if (answer(question) instanceof Answer.Symbol symbol) {
            return symbol.mark().sign();
        }
        return switch (kind) {
            case CARRY, MOVE -> Sign.NETWORK;
            case STOCK -> what().sign() == Sign.ANYTHING ? Sign.NETWORK : Sign.HERE;
            case COUNT -> measure() == Sign.WORKING ? Sign.HERE : Sign.NETWORK;
            case MAKE -> Sign.HERE;
        };
    }

    /** {@link Sign#COUNT}, {@link Sign#FULL} or {@link Sign#WORKING}. */
    public Sign measure() {
        return answer(Question.MEASURE) instanceof Answer.Symbol symbol ? symbol.mark().sign() : Sign.COUNT;
    }

    /** True for a place that belongs to the store of the network. Around an Anchor it is what makes one. */
    public boolean stores() {
        return kind == Kind.STOCK && what().sign() == Sign.ANYTHING;
    }

    /** What the corner says without a value from elsewhere. Dots alone are eighths of a stack. */
    public Amount amount(Question question) {
        if (!(answer(question) instanceof Answer.Symbol symbol)) {
            return new Amount(Unit.EIGHTHS_OF_A_STACK, USUAL_DOTS);
        }
        Unit unit = switch (symbol.mark().sign()) {
            case COUNT -> Unit.STACKS;
            case FULL -> Unit.EIGHTHS_OF_THE_ROOM;
            default -> Unit.EIGHTHS_OF_A_STACK;
        };
        return new Amount(unit, symbol.mark().dots() == 0 ? USUAL_DOTS : symbol.mark().dots());
    }
}
