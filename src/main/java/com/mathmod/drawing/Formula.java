package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * A drawing as a row of pieces, each tied to the spot of the floor that says it. The readings say what a drawing does, and
 * this says where. A drawing that cannot be read has no formula.
 *
 * @param middle the symbol on the Anchor, which is a result or a pace
 */
public record Formula(List<Clause> clauses, Optional<Mark> middle) {
    public static final Formula EMPTY = new Formula(List.of(), Optional.empty());

    /**
     * One figure, line, or judgement.
     *
     * @param kind   what it does, as the last part of a translation key
     * @param pieces clockwise from the corner that starts it
     */
    public record Clause(String kind, List<Piece> pieces) {
        public Clause {
            pieces = List.copyOf(pieces);
        }

        static Clause of(String about, Enum<?> kind, List<Piece> pieces) {
            return new Clause(about + "." + id(kind), pieces);
        }
    }

    /**
     * A corner.
     *
     * @param question what it asks, as the last part of a translation key
     * @param mark     the symbol there, if any
     * @param inner    the smaller figure there, if any. A corner with neither has its usual answer
     */
    public record Piece(String question, Spot spot, Optional<Mark> mark, Optional<Clause> inner) {
        static Piece of(Enum<?> question, Spot spot, Optional<Mark> mark, Optional<Clause> inner) {
            return new Piece(id(question), spot, mark, inner);
        }

        public boolean usual() {
            return mark.isEmpty() && inner.isEmpty();
        }
    }

    public Formula {
        clauses = List.copyOf(clauses);
    }

    private static String id(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    public static Formula of(ChalkDrawing drawing) {
        List<Clause> clauses = NetworkReading.of(drawing).speaks() ? NetworkReading.clauses(drawing) : CircleReading.clauses(drawing);
        if (clauses.isEmpty()) {
            return EMPTY;
        }
        Formula formula = new Formula(clauses, Optional.empty());
        // A judgement may have an outcome there, which is a piece already.
        return formula.at(Spot.CENTER).isPresent() ? formula : new Formula(clauses, drawing.markAt(Spot.CENTER, Spot.SAME));
    }

    /** Every piece, those of the smaller figures after the corner that they stand on. */
    public List<Piece> pieces() {
        List<Piece> all = new ArrayList<>();
        clauses.forEach(clause -> gather(clause, all));
        return all;
    }

    private static void gather(Clause clause, List<Piece> all) {
        for (Piece piece : clause.pieces()) {
            all.add(piece);
            piece.inner().ifPresent(inner -> gather(inner, all));
        }
    }

    /** The symbol on a corner or in the middle. */
    public Optional<Mark> markAt(Spot spot) {
        return at(spot).flatMap(Piece::mark).or(() -> middle.filter(mark -> mark.spot().same(spot)));
    }

    public Optional<Piece> at(Spot spot) {
        return pieces().stream().filter(piece -> piece.spot().same(spot)).findFirst();
    }
}
