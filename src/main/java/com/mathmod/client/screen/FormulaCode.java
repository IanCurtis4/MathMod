package com.mathmod.client.screen;

import com.mathmod.drawing.Formula;
import com.mathmod.drawing.FormulaEdits;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Luck;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.NetworkWords;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.scene.PieceLinks;
import com.mathmod.scene.RitualScene;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A formula as a function that is applied. It is only read. Each argument is tied to its corner, and a corner with nothing on
 * it is a gap that the usual answer fills.
 */
final class FormulaCode {
    private static final String KEY = "screen.mathmod.ritual_scene.code.";
    private static final String GAP = "_";

    private FormulaCode() {
    }

    static List<Component> of(RitualScene scene, Formula formula) {
        if (scene.great().isPresent()) {
            return formula.clauses().stream().map(clause -> PieceLinks.figure(0, text(clause.kind(), clause.pieces().stream()
                    .map(piece -> PieceLinks.piece(piece.question(), whole(scene, piece))).toArray()))).toList();
        }
        if (!formula.clauses().isEmpty() && formula.clauses().getFirst().kind().equals("network.list")) {
            return list(formula);
        }
        Optional<Double> reach = FormulaEdits.reach(scene.drawing());
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < formula.clauses().size(); i++) {
            Formula.Clause clause = formula.clauses().get(i);
            Component line = clause(clause, reach, true);
            // On a disc it is the verb, which its line says already.
            if (formula.middle().isPresent() && !clause.kind().endsWith(".part")) {
                Component middle = PieceLinks.piece(PieceLinks.MIDDLE, answer(formula.middle().get()));
                line = text(clause.kind().endsWith(".measure") || clause.kind().endsWith(".count") ? "becomes"
                        : formula.middle().get().sign() == Sign.HERE ? "loose" : formula.middle().get().sign() == Sign.SIGNAL ? "called" : "pace", middle, line);
            }
            lines.add(PieceLinks.figure(i, line));
        }
        Luck luck = NetworkReading.of(scene.drawing()).found() ? NetworkReading.of(scene.drawing()).luck() : CircleReading.of(scene.drawing()).luck();
        luck.choices().forEach(choice -> lines.add(text("luck_choice", choice.one() + 1, choice.weight(), choice.other() + 1, choice.otherWeight())));
        luck.chances().forEach(chance -> lines.add(chance.figures().isEmpty() ? text("luck", chance.times(), chance.of()) : text("luck_figure", chance.figures().getFirst() + 1, chance.times(), chance.of())));
        return lines;
    }

    /** What is done last stands first, as when functions are applied. Each stage has a line, tied to its own figure. */
    private static List<Component> list(Formula formula) {
        List<Component> lines = new ArrayList<>();
        formula.middle().ifPresent(middle -> lines.add(PieceLinks.figure(0, Component.empty().append(PieceLinks.piece(PieceLinks.MIDDLE, answer(middle))).append(" ("))));
        int last = formula.clauses().size() - 1;
        for (int i = last; i >= 0; i--) {
            Formula.Clause clause = formula.clauses().get(i);
            List<Formula.Piece> pieces = clause.pieces();
            boolean flipped = pieces.size() == 3 && pieces.get(1).question().equals("gap");
            Object[] arguments = pieces.stream().filter(piece -> !piece.question().equals("gap")).map(piece -> PieceLinks.piece(piece.question(), told(piece, pieces.getFirst()))).toArray();
            // Without an open number before the drawn one, the gap is simply what is still to come.
            lines.add(PieceLinks.figure(i, Component.literal(" ".repeat(last - i + 1)).append(text(clause.kind() + (flipped ? "_flipped" : ""), arguments)).append(i == 0 ? ")".repeat(last + 1) : " (")));
        }
        return lines;
    }

    /** @param function without dots, a coil starts where its function says */
    private static Component told(Formula.Piece piece, Formula.Piece function) {
        Mark mark = piece.mark().orElseThrow();
        return mark.sign() == Sign.AMOUNT || mark.sign() == Sign.MAYBE ? Component.literal(Integer.toString(mark.dots()))
                : mark.sign() == Sign.COIL ? Component.literal(Integer.toString(mark.dots() > 0 ? mark.dots()
                        : Listing.Function.of(function.mark().orElseThrow().sign()).orElseThrow().start())) : answer(mark);
    }

    /** The name of the drawing that stands on a corner, without the end of its sentence. Its own pieces are none of this formula. */
    private static Component whole(RitualScene scene, Formula.Piece piece) {
        return piece.usual() ? Component.literal(GAP) : scene.links().stream().filter(link -> link.corner().filter(piece.spot()::same).isPresent()).findFirst()
                .<Component>map(link -> Component.literal("(" + link.name().getString().replaceAll("[.]$", "") + ")")).orElseGet(() -> Component.literal(GAP));
    }

    private static Component clause(Formula.Clause clause, Optional<Double> reach, boolean outer) {
        if (clause.kind().equals("network.judge")) {
            return text(clause.kind(), list(clause, "condition"), list(clause, "outcome"));
        }
        boolean sealed = clause.pieces().stream().flatMap(piece -> piece.mark().stream()).anyMatch(mark -> mark.sign() == Sign.SEALED);
        String kind = sealed && clause.kind().equals("circle.keep") ? "circle.seal" : clause.kind();
        List<Object> arguments = new ArrayList<>();
        clause.pieces().forEach(piece -> arguments.add(outer ? PieceLinks.piece(piece.question(), answer(piece)) : answer(piece)));
        // A line takes one person, so a circle says nothing about it, unless it takes sealed blocks.
        boolean sieve = reach.isPresent() && kind.startsWith("circle.") && (sealed || !kind.endsWith(".carry"));
        if (sieve) {
            Component blocks = ProgramMessageComponents.number(Math.round(reach.get() * 100.0D) / 100.0D);
            arguments.add(outer ? PieceLinks.piece(PieceLinks.REACH, blocks) : blocks);
        }
        return text(kind + (sieve ? "_within" : ""), arguments.toArray());
    }

    private static Component list(Formula.Clause clause, String question) {
        var list = Component.empty();
        clause.pieces().stream().filter(piece -> piece.question().equals(question)).forEach(piece ->
                list.append(list.getSiblings().isEmpty() ? "" : ", ").append(answer(piece)));
        return list;
    }

    private static Component answer(Formula.Piece piece) {
        return piece.inner().<Component>map(inner -> Component.literal("(").append(clause(inner, Optional.empty(), false)).append(")"))
                .or(() -> piece.mark().map(FormulaCode::answer)).orElseGet(() -> Component.literal(GAP));
    }

    private static Component answer(Mark mark) {
        String dots = mark.dots() + "/" + Mark.MOST_DOTS;
        return mark.sign() == Sign.AMOUNT ? Component.literal(dots)
                : mark.dots() == 0 ? NetworkWords.matter(mark) : Component.empty().append(NetworkWords.matter(mark)).append(" " + dots);
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }
}
