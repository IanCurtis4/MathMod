package com.mathmod.client.screen;

import com.mathmod.drawing.Formula;
import com.mathmod.drawing.FormulaEdits;
import com.mathmod.drawing.Mark;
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
        Optional<Double> reach = FormulaEdits.reach(scene.drawing());
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < formula.clauses().size(); i++) {
            Formula.Clause clause = formula.clauses().get(i);
            Component line = clause(clause, reach, true);
            if (formula.middle().isPresent()) {
                Component middle = PieceLinks.piece(PieceLinks.MIDDLE, answer(formula.middle().get()));
                line = text(clause.kind().endsWith(".measure") || clause.kind().endsWith(".count") ? "becomes" : "pace", middle, line);
            }
            lines.add(PieceLinks.figure(i, line));
        }
        return lines;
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
        List<Object> arguments = new ArrayList<>();
        clause.pieces().forEach(piece -> arguments.add(outer ? PieceLinks.piece(piece.question(), answer(piece)) : answer(piece)));
        boolean sieve = reach.isPresent() && clause.kind().startsWith("circle.") && !clause.kind().endsWith(".carry");
        if (sieve) {
            Component blocks = ProgramMessageComponents.number(Math.round(reach.get() * 100.0D) / 100.0D);
            arguments.add(outer ? PieceLinks.piece(PieceLinks.REACH, blocks) : blocks);
        }
        return text(clause.kind() + (sieve ? "_within" : ""), arguments.toArray());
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
