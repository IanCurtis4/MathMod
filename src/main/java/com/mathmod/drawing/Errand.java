package com.mathmod.drawing;

import java.util.List;
import java.util.Optional;

/**
 * A figure about matter: what a network carries, keeps, counts or makes. The figures and their order are those of a
 * {@link Phrase}. Only the corner with two rings is different, because it says what instead of who.
 *
 * @param answers one for each question of the kind, in order
 * @param result what a count around the Anchor becomes, or {@code null}
 * @param pace   the symbol in the middle of the drawing, which says how fast it goes: {@link Sign#TIME}, {@link Sign#IMPULSE}
 *               or a name. {@link Answer.Usual} for once a beat. {@link Sign#HERE} says that it picks up what lies in its circle
 */
public record Errand(Kind kind, Spot center, List<Answer> answers, Result result, Answer pace, ChalkColor color) {
    /** Dots of an amount that does not say how many. */
    public static final int USUAL_DOTS = 4;

    public enum Question { WHAT, WHERE_TO, WHERE, HOW_MANY, HOW_OFTEN, MEASURE, UNTIL, TIMES, MADE, AT_ONCE, FROM, OF_EACH, ORDER }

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
        MAKE(Question.MADE, Question.AT_ONCE, Question.WHERE, Question.FROM, Question.OF_EACH, Question.UNTIL),
        /** What a {@link Disc} does to raw matter. It is no polygon: its corners are rays, and the last answer is the size of a slice. */
        PART(Question.WHAT, Question.ORDER);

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

        /** A bell and words, each time that the value goes up from 0. */
        record Call() implements Result {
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

    Errand at(Answer next) {
        return new Errand(kind, center, answers, result, next, color);
    }

    /** How many times it is done on one beat. */
    public int times() {
        return pace instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.IMPULSE ? dots(symbol.mark()) : 1;
    }

    /** How many beats pass from one time to the next. */
    public int period() {
        if (kind == Kind.STOCK && answer(Question.HOW_OFTEN) instanceof Answer.Symbol symbol) {
            return Math.max(1, symbol.mark().dots());
        }
        return pace instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.TIME ? dots(symbol.mark()) : 1;
    }

    /** True for one that does nothing until something calls its Anchor. */
    public boolean waits() {
        return pace instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.SIGNAL;
    }

    private static int dots(Mark mark) {
        return mark.dots() == 0 ? USUAL_DOTS : mark.dots();
    }

    /** True for a figure that changes a block instead of carrying something: redstone, or what the block does. */
    public boolean writes() {
        return kind != Kind.COUNT && (what().sign() == Sign.SIGNAL || what().sign() == Sign.WORKING);
    }

    /** True for a triangle that takes what lies loose inside of its circle to the network. */
    public boolean gathers() {
        return kind == Kind.MOVE && pace instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.HERE;
    }

    /** True for a line or a triangle that takes blocks out of the ground, because its first corner names some. */
    public boolean harvests() {
        return what().sign() == Sign.BLOCK;
    }

    /** True for a line that brings one kind of item to some blocks. Beside a harvest it stands where they stood. */
    boolean fills() {
        return kind == Kind.CARRY && what().sign() == Sign.MATTER && !what().group() && block().isPresent();
    }

    /** True for a hexagon that is made of blocks, which become something else where they stand. */
    public boolean turns() {
        return !burns() && from().filter(from -> from.sign() == Sign.BLOCK).isPresent();
    }

    /** True for a square that keeps furnaces hot. */
    public boolean heats() {
        return kind == Kind.STOCK && what().sign() == Sign.HEAT;
    }

    /** True for a square that keeps its place in order. */
    public boolean keepsOrder() {
        return kind == Kind.STOCK && what().sign() == Sign.ORDER;
    }

    /** True for a line of energy that leaves toward where it points. */
    public boolean shines() {
        return kind == Kind.CARRY && what().sign() == Sign.SPARK && place() == Sign.GAZE;
    }

    /** The symbol at the far end of a beam, which says how far it goes. */
    public Mark gaze() {
        return ((Answer.Symbol) answer(Question.WHERE_TO)).mark();
    }

    /** True for what is done again and again, so that it can be left out now and then. What only holds something as it is cannot. */
    public boolean takesChance() {
        return kind != Kind.COUNT && kind != Kind.PART && !stores() && !harvests() && !turns() && !heats() && !keepsOrder() && !shines();
    }

    /** True for a hexagon that makes energy, out of heat or of height. */
    public boolean burns() {
        return kind == Kind.MAKE && what().sign() == Sign.SPARK;
    }

    /** True for one that lets blocks fall. As an item a thing burns, and as a block it has a weight. */
    public boolean drops() {
        return burns() && from().filter(from -> from.sign() == Sign.BLOCK).isPresent();
    }

    /** True for a hexagon that makes something out of nothing but energy. */
    public boolean condenses() {
        return !burns() && from().filter(from -> from.sign() == Sign.SPARK).isPresent();
    }

    /** What it is made of, when the drawing says so. */
    public Optional<Mark> from() {
        return kind == Kind.MAKE && answer(Question.FROM) instanceof Answer.Symbol symbol ? Optional.of(symbol.mark()) : Optional.empty();
    }

    /** True for what somebody has to start by hand, because it changes the ground. */
    public boolean byHand() {
        return harvests() || turns();
    }

    /** True for a count of living things. */
    public boolean ofLiving() {
        return kind == Kind.COUNT && what().sign().group() == Sign.Group.WHO;
    }

    /** True for a count of what the place is like. */
    public boolean readsPlace() {
        return kind == Kind.COUNT && what().sign().ofPlace();
    }

    public Answer answer(Question question) {
        return answers.get(kind.questions().indexOf(question));
    }

    /** The answer of the corner with two rings. */
    public Mark what() {
        return ((Answer.Symbol) answers.getFirst()).mark();
    }

    /** How many eighths of a disc are entropy. More of them make more out of raw matter, and cost more. */
    public int order() {
        return amount(Question.ORDER).dots();
    }

    /** The question about its place. */
    public Question where() {
        return kind.questions().contains(Question.WHERE_TO) ? Question.WHERE_TO : Question.WHERE;
    }

    /** The kind of block that it is about, when it names one. */
    public Optional<Mark> block() {
        return kind != Kind.PART && answer(where()) instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.BLOCK ? Optional.of(symbol.mark()) : Optional.empty();
    }

    /** {@link Sign#HERE} or {@link Sign#NETWORK}. Blocks that have a name are here too. */
    public Sign place() {
        if (kind != Kind.PART && answer(where()) instanceof Answer.Symbol symbol) {
            return symbol.mark().sign() == Sign.BLOCK ? Sign.HERE : symbol.mark().sign();
        }
        return switch (kind) {
            case CARRY, MOVE, PART -> Sign.NETWORK;
            case STOCK -> what().sign() == Sign.ANYTHING ? Sign.NETWORK : Sign.HERE;
            case COUNT -> measure() == Sign.WORKING || readsPlace() ? Sign.HERE : Sign.NETWORK;
            case MAKE -> Sign.HERE;
        };
    }

    /** {@link Sign#COUNT}, {@link Sign#FULL}, {@link Sign#WORKING} or {@link Sign#ENTROPY}. */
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
        return new Amount(unit, dots(symbol.mark()));
    }
}
