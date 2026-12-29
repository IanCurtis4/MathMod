package com.mathmod.drawing;

import com.mathmod.drawing.ChalkFunction.Ask;
import com.mathmod.drawing.ChalkFunction.Choice;
import com.mathmod.drawing.ChalkFunction.Slot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PiecesTest {
    @Test
    void theFirstPushHasThreePieces() {
        assertEquals(Set.of("verb/push", "sign/self", "sign/up"), Pieces.of(ChalkFunction.FIRST));
    }

    /** A choice asks for nothing but what it shows, or somebody could know a piece and still not get to it. */
    @Test
    void whoeverKnowsWhatAChoiceShowsMayChooseIt() {
        List<ChalkFunction> functions = new ArrayList<>(List.of(ChalkFunction.FIRST));
        verbs(ChalkFunction.FIRST).forEach(choice -> functions.add(choice.then()));
        Set<String> without = new LinkedHashSet<>();
        for (ChalkFunction function : List.copyOf(functions)) {
            for (Slot slot : function.slots()) {
                for (Choice choice : function.choices(slot)) {
                    Set<String> known = new LinkedHashSet<>(Pieces.of(function));
                    if (choice.sign() != null) {
                        known.add(choice.sign() == Sign.PROPERTY ? Pieces.PROPERTY + choice.matter() : Pieces.of(choice.sign()));
                        if (choice.sign() == Sign.COUNT && slot.question() == Phrase.Question.HOW_MUCH) {
                            known.add(Pieces.INNER);
                        }
                    }
                    if (choice.kind() != null) {
                        known.add(Pieces.of(choice.kind()));
                    }
                    if (choice.frame() != null) {
                        known.add(Pieces.of(new Shape(choice.frame().corners(), choice.frame().step())));
                    }
                    Set<String> missing = new LinkedHashSet<>(Pieces.of(choice.then()));
                    missing.removeAll(Pieces.withStarts(known));
                    missing.forEach(piece -> without.add(slot.ask() + "/" + slot.question() + " " + choice.sign() + ": " + piece));
                }
            }
        }
        // These say what else they need: a second figure, a circle, a measure on a corner, the parts of a turn, or another symbol beside them.
        assertEquals(Set.of(), without.stream().filter(one -> !one.matches(".*: (join|circle|ring|inner|turn|sign/refine)") && !one.contains(" SUM: ") && !one.endsWith("WHERE CHORD: sign/order")).collect(java.util.stream.Collectors.toSet()));
    }

    private static List<Choice> verbs(ChalkFunction function) {
        return function.slots().stream().filter(slot -> slot.ask() == Ask.VERB).flatMap(slot -> function.choices(slot).stream()).toList();
    }

    @Test
    void piecesOfABiggerCircleAreAllThere() {
        ChalkFunction sum = verbs(ChalkFunction.FIRST).stream().map(Choice::then).filter(then -> then.phrases().getFirst().kind() == Phrase.Kind.MEASURE).findFirst().orElseThrow();
        assertTrue(Pieces.of(sum).containsAll(List.of("verb/measure", "sign/creatures", "sign/count", "sign/signal")), Pieces.of(sum).toString());
        ChalkFunction two = new ChalkFunction(List.of(ChalkFunction.FIRST.phrases().getFirst(), ChalkFunction.FIRST.phrases().getFirst()), List.of(), 5.0D, 2.0D, ChalkFunction.FIRST.notice());
        assertTrue(Pieces.of(two).containsAll(List.of("join", "circle", "ring")));
    }
}
