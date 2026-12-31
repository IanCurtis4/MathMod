package com.mathmod.solid;

import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.ChalkFunction.Ask;
import com.mathmod.drawing.ChalkFunction.Slot;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;

/**
 * What a hexagon in the air says: the magic below it with other answers, as something new. The circle on the floor stays as it
 * is. A node asks, and the one on the other side of the middle answers, so there is room for three.
 */
public record Rewriting(List<Swap> swaps) {
    public static final int CORNERS = 6;

    /**
     * @param part   what changes: a part of the circle, or {@link Sign#TIME} for how long
     * @param answer what it becomes. A count below says its number of that moment, and a Cipher goes in whole
     * @param node   where the answer is
     */
    public record Swap(Sign part, Mark answer, Node node) {
    }

    public enum Problem {
        EMPTY,
        /** The node on the other side is empty. */
        HALF,
        /** No question and answer that go together. */
        NO_PAIR,
        TWICE
    }

    /** Either is {@code null}. */
    public record Found(Rewriting said, Problem problem) {
    }

    /** Empty for a piece that is no hexagon. */
    public static Optional<Found> read(Solid solid, Map<Node, Mark> marks) {
        if (solid == null || solid.faces().size() != 1 || solid.nodes().size() != CORNERS) {
            return Optional.empty();
        }
        List<Node> around = solid.faces().getFirst().nodes();
        List<Swap> swaps = new ArrayList<>();
        for (int i = 0; i < CORNERS / 2; i++) {
            Node one = around.get(i);
            Node other = around.get(i + CORNERS / 2);
            Mark first = marks.get(one);
            Mark second = marks.get(other);
            if (first == null && second == null) {
                continue;
            }
            if (first == null || second == null) {
                return Optional.of(new Found(null, Problem.HALF));
            }
            Swap swap = goes(first.sign(), second) ? new Swap(first.sign(), second, other) : goes(second.sign(), first) ? new Swap(second.sign(), first, one) : null;
            if (swap == null) {
                return Optional.of(new Found(null, Problem.NO_PAIR));
            }
            if (swaps.stream().anyMatch(before -> before.part() == swap.part())) {
                return Optional.of(new Found(null, Problem.TWICE));
            }
            swaps.add(swap);
        }
        return Optional.of(swaps.isEmpty() ? new Found(null, Problem.EMPTY) : new Found(new Rewriting(List.copyOf(swaps)), null));
    }

    private static boolean goes(Sign part, Mark answer) {
        boolean number = answer.sign() == Sign.AMOUNT && answer.dots() > 0 || answer.sign() == Sign.PLUMB;
        return switch (part) {
            case PART_WAY -> isWay(answer.sign());
            case PART_WHO -> isKind(answer.sign());
            case PART_REACH, TIME -> number;
            case PART_STRENGTH -> number || answer.sign() == Sign.CIPHER;
            default -> false;
        };
    }

    /** A way that needs nothing else to be known. */
    public static boolean isWay(Sign sign) {
        return sign == Sign.UP || sign == Sign.AWAY || sign == Sign.STEP;
    }

    /** Whom a magic can be for, besides the one who touches it. */
    private static boolean isKind(Sign sign) {
        return sign == Sign.CREATURES || sign == Sign.FOES;
    }

    /**
     * The function with the new answers. Every phrase that asks gets them.
     *
     * @param counted the number of a node that hangs over a count, now
     * @return empty when one of them changes nothing here, or when nobody could write the result
     */
    public Optional<ChalkFunction> of(ChalkFunction function, Function<Node, OptionalInt> counted) {
        ChalkFunction next = function.plain();
        for (Swap swap : swaps) {
            OptionalInt number = swap.answer().sign() == Sign.PLUMB ? counted.apply(swap.node()) : OptionalInt.of(swap.answer().dots());
            // Nobody can draw 0 dots.
            if (number.isEmpty() || swap.answer().sign() == Sign.PLUMB && number.getAsInt() < 1) {
                return Optional.empty();
            }
            ChalkFunction changed = swapped(next, swap, number.getAsInt());
            if (changed.equals(next)) {
                return Optional.empty();
            }
            next = changed;
        }
        return Optional.of(next);
    }

    private static ChalkFunction swapped(ChalkFunction function, Swap swap, int number) {
        if (swap.part() == Sign.PART_REACH) {
            ChalkFunction wide = new ChalkFunction(function.phrases(), function.frames(), number, number > function.from() ? function.from() : 0.0D, function.notice(), function.call(), function.luck());
            return wide.fits() ? wide : function;
        }
        ChalkFunction next = function;
        for (Slot slot : function.slots()) {
            if (slot.ask() != Ask.CORNER || slot.inner() || !asks(swap.part(), slot.question())) {
                continue;
            }
            ChalkFunction one = next.with(slot, answer(next.answer(slot), slot.question(), swap.answer(), number));
            if (one.fits()) {
                next = one;
            }
        }
        return next;
    }

    private static boolean asks(Sign part, Question question) {
        return switch (part) {
            case PART_WAY -> question == Question.WHERE;
            case PART_WHO -> question == Question.WHO;
            case PART_STRENGTH -> question == Question.HOW_MUCH || question == Question.LEVEL;
            case TIME -> question == Question.HOW_LONG;
            default -> false;
        };
    }

    private static Answer answer(Answer before, Question question, Mark said, int number) {
        if (isWay(said.sign()) || isKind(said.sign())) {
            return new Answer.Symbol(said.sign(), 0);
        }
        if (said.sign() == Sign.CIPHER) {
            return new Answer.Symbol(Sign.CIPHER, 0, said.matter());
        }
        Sign sign = before instanceof Answer.Symbol symbol && symbol.sign().measured() ? symbol.sign()
                : question == Question.HOW_MUCH ? Sign.IMPULSE : question == Question.HOW_LONG ? Sign.TIME : Sign.AMOUNT;
        return new Answer.Symbol(sign, number);
    }
}
