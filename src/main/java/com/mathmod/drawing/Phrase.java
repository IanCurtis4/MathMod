package com.mathmod.drawing;

import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A figure that says something. Each corner answers one question, clockwise from the one that says who.
 *
 * @param becomes what a measure turns into. Only a measure around the Anchor has it, and {@code null} is no symbol there
 * @param color the chalk of the figure, which says what else can pay for it
 * @param byHand true for a figure that was drawn block by block. {@link HandBonus} says what that is worth
 * @param support the dots that a {@link Fall} adds, on the same corner as the hand. Only what acts now has any
 */
public record Phrase(Kind kind, Spot center, List<Answer> answers, Sign becomes, ChalkColor color, boolean byHand, int support) {
    /** What a corner asks. */
    public enum Question { WHO, WHAT, WHERE, HOW_FAR, HOW_MUCH, STATE, LEVEL, HOW_LONG, MEASURE, TOGETHER, HOW_MANY, TIMES }

    /** The number of corners is the number of questions. */
    public enum Kind {
        CARRY(Question.WHO, Question.HOW_FAR),
        PUSH(Question.WHO, Question.WHERE, Question.HOW_MUCH),
        KEEP(Question.WHO, Question.STATE, Question.LEVEL, Question.HOW_LONG),
        MEASURE(Question.WHAT, Question.MEASURE, Question.TOGETHER, Question.HOW_MANY, Question.TIMES);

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

        /** @param matter what the symbol names, as its {@link Mark} does */
        record Symbol(Sign sign, int dots, String matter) implements Answer {
            public Symbol(Sign sign, int dots) {
                this(sign, dots, "");
            }
        }

        /** A smaller figure, which is worked out first. */
        record Inner(Phrase phrase) implements Answer {
        }

        /**
         * A symbol between two turns, those of the inner and the outer circle around it, in eighths of a turn. A wave adds up
         * from one to the other. For a gaze they are two hours of the sun.
         */
        record Gathered(int dots, int from, int to) implements Answer {
        }

        /** A symbol for a line that is drawn somewhere else, between two places of a path. */
        record Along(Chord chord) implements Answer {
        }

        /** A symbol for a line that is drawn somewhere else, along which the place is read. */
        record Summed(PlaceRead read) implements Answer {
        }
    }

    /**
     * What a square gives, and what is true of it: the symbol knows that itself, or the file of the property does.
     *
     * @param property the id of the property, for {@link Sign#PROPERTY}
     */
    public record Given(Sign sign, String property) {
        /** Empty for a symbol of the mod, and for a property that this server does not have. */
        public Optional<Property> file() {
            return sign == Sign.PROPERTY ? PropertyTable.find(property) : Optional.empty();
        }

        /** False for a property that is not there, or that can only be read. */
        public boolean known() {
            return sign != Sign.PROPERTY || file().filter(property -> property.writes() && !property.ofBlocks()).isPresent();
        }

        /** It only works on others. */
        public boolean harms() {
            return sign.harms() || file().filter(Property::harms).isPresent();
        }

        public boolean hasLevel() {
            return sign == Sign.PROPERTY ? file().filter(Property::hasLevel).isPresent() : sign.hasLevel();
        }

        /** False for what happens at once. */
        public boolean lasts() {
            return sign == Sign.PROPERTY ? file().filter(Property::lasts).isPresent() : sign.lasts();
        }
    }

    public Phrase {
        answers = List.copyOf(answers);
    }

    /** With ruler and compass. */
    public Phrase(Kind kind, Spot center, List<Answer> answers, Sign becomes, ChalkColor color) {
        this(kind, center, answers, becomes, color, false);
    }

    /** Without anything that falls beside it. */
    public Phrase(Kind kind, Spot center, List<Answer> answers, Sign becomes, ChalkColor color, boolean byHand) {
        this(kind, center, answers, becomes, color, byHand, 0);
    }

    /** In white chalk. */
    public Phrase(Kind kind, Spot center, List<Answer> answers, Sign becomes) {
        this(kind, center, answers, becomes, ChalkColor.WHITE);
    }

    /** The same phrase as ruler and compass would write it. */
    public Phrase plain() {
        return byHand || support > 0 ? new Phrase(kind, center, answers, becomes, color) : this;
    }

    /** The same phrase with some dots more from a fall. */
    Phrase supported(int dots) {
        return new Phrase(kind, center, answers, becomes, color, byHand, dots);
    }

    /** The same state with another number of dots for its level, when somebody wrote one. */
    public Phrase leveled(int dots) {
        if (kind != Kind.KEEP || !(answer(Question.LEVEL) instanceof Answer.Symbol symbol) || symbol.dots() == dots) {
            return this;
        }
        List<Answer> next = new ArrayList<>(answers);
        next.set(kind.questions().indexOf(Question.LEVEL), new Answer.Symbol(symbol.sign(), dots, symbol.matter()));
        return new Phrase(kind, center, next, becomes, color, byHand, support);
    }

    /** The dyed chalk of the figure and of the smaller ones on its corners. */
    public Set<ChalkColor> dyes() {
        Set<ChalkColor> dyes = EnumSet.noneOf(ChalkColor.class);
        dyes.add(color);
        answers.forEach(answer -> {
            if (answer instanceof Answer.Inner inner) {
                dyes.addAll(inner.phrase().dyes());
            }
        });
        dyes.remove(ChalkColor.WHITE);
        return dyes;
    }

    public Answer answer(Question question) {
        return answers.get(kind.questions().indexOf(question));
    }

    /** The symbol that answers, or the usual one for a corner without a symbol. */
    private Sign sign(Question question, Sign usual) {
        return answer(question) instanceof Answer.Symbol symbol ? symbol.sign() : usual;
    }

    /** The answer of the corner with two rings. */
    public Sign who() {
        return sign(kind.questions().getFirst(), null);
    }

    /** The same answer as a symbol, with what it names. Only for a corner that has one. */
    public Mark whoMark() {
        return new Mark(Spot.CENTER, who(), 0, answers.getFirst() instanceof Answer.Symbol symbol ? symbol.matter() : "");
    }

    public Sign where() {
        return answer(Question.WHERE) instanceof Answer.Along || climb().isPresent() ? Sign.CHORD : sign(Question.WHERE, Sign.UP);
    }

    /** The line that a push goes along, for one that does. */
    public Optional<Chord> chord() {
        return kind == Kind.PUSH && answer(Question.WHERE) instanceof Answer.Along along ? Optional.of(along.chord()) : Optional.empty();
    }

    /** The line that a push reads its direction from, for one that goes where the place grows. */
    public Optional<PlaceRead> climb() {
        return kind == Kind.PUSH && answer(Question.WHERE) instanceof Answer.Summed summed ? Optional.of(summed.read()) : Optional.empty();
    }

    /** The name of the point that it goes to, or nothing. */
    public String toward() {
        return answer(Question.WHERE) instanceof Answer.Symbol symbol && symbol.sign() == Sign.TOWARD ? symbol.matter() : "";
    }

    /** The copy of the Cipher that answers a corner, or nothing. */
    public String cipher(Question question) {
        return kind.questions().contains(question) && answer(question) instanceof Answer.Symbol symbol && symbol.sign() == Sign.CIPHER ? symbol.matter() : "";
    }

    /** What is read from the place for a corner, if anything. */
    public Optional<PlaceRead> reading(Question question) {
        return !kind.questions().contains(question) || question == Question.WHERE ? Optional.empty() : answer(question) instanceof Answer.Summed summed ? Optional.of(summed.read())
                : answer(question) instanceof Answer.Symbol symbol && symbol.sign().ofPlace() ? Optional.of(new PlaceRead(symbol.sign())) : Optional.empty();
    }

    public Sign state() {
        return sign(Question.STATE, null);
    }

    /** True for a line that takes sealed blocks somewhere else, and nobody with them. */
    public boolean carriesSealed() {
        return kind == Kind.CARRY && who() == Sign.SEALED;
    }

    /** True for a line that takes the sun to an hour. */
    public boolean carriesSun() {
        return kind == Kind.CARRY && who() == Sign.SUN;
    }

    /** That hour, in eighths of a turn since the sun rose. Only for a line that {@linkplain #carriesSun() takes the sun}. */
    public int hour() {
        return sign(Question.HOW_FAR, Sign.TURN_2).ordinal() - Sign.TURN_0.ordinal();
    }

    /** True for a square that seals the blocks of one kind where they stand. */
    public boolean sealsBlocks() {
        return kind == Kind.KEEP && state() == Sign.SEALED;
    }

    /** The state, with what is true of it. */
    public Given given() {
        return new Given(state(), answer(Question.STATE) instanceof Answer.Symbol symbol ? symbol.matter() : "");
    }

    /** The state as a symbol, to show it. */
    public Mark givenMark() {
        return new Mark(Spot.CENTER, state(), 0, given().property());
    }

    /** A measure that becomes a mark is a place, and any other one is a count. */
    public Sign measure() {
        return sign(Question.MEASURE, becomes == Sign.FLAG ? Sign.PLACE : Sign.COUNT);
    }

    /** A count adds up. Places and speeds are shared out, which gives the middle one. */
    public Sign together() {
        return sign(Question.TOGETHER, measure() == Sign.COUNT ? Sign.JOIN : Sign.SPLIT);
    }

    /** True for a push that is as strong as what a wave adds up to. */
    public boolean waves() {
        return kind == Kind.PUSH && answer(Question.HOW_MUCH) instanceof Answer.Gathered;
    }

    /** The dots of the corner, or {@code usual} without any, and what the hand adds. */
    public int dots(Question question, int usual) {
        int dots = switch (answer(question)) {
            // It counts when the circle acts. Until then it is the most that it can be.
            case Answer.Symbol symbol when symbol.sign() == Sign.CIPHER || symbol.sign().ofPlace() -> Mark.MOST_DOTS;
            case Answer.Summed summed -> Mark.MOST_DOTS;
            case Answer.Symbol symbol -> symbol.dots();
            case Answer.Gathered gathered -> gathered.dots();
            default -> 0;
        };
        return HandBonus.counted(this, question, dots > 0 ? dots : usual);
    }
}
