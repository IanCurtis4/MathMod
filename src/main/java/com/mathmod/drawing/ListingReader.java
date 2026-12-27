package com.mathmod.drawing;

import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.Listing.Function;
import com.mathmod.drawing.Listing.Stage;
import com.mathmod.drawing.NetworkReading.Problem;
import com.mathmod.drawing.NetworkReading.Unreadable;
import com.mathmod.tables.PropertyTable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Reads a {@link Listing}. A circle whose middle is on the line is a sieve, one that only touches the line rolls along it, and a
 * line at a right angle cuts it.
 */
final class ListingReader {
    private static final double TURN = Math.PI * 2.0D;
    private final ChalkDrawing drawing;
    private final List<Mark> unread;
    private final List<Met> met = new ArrayList<>();
    /** From what is listed to the Anchor. */
    private Stroke.Line line;
    /** What stands on the line for a list without beads, or {@code null}. */
    private Mark maybe;

    /** @param at how far along the line, from 0 to 1 */
    private record Met(double at, Spot spot, Stage stage, Formula.Clause clause) {
    }

    ListingReader(ChalkDrawing drawing) {
        this.drawing = drawing;
        this.unread = new ArrayList<>(drawing.marks());
    }

    /** True when there is a line from something that can be listed to a result, or a symbol that only a list uses. */
    static boolean drawn(ChalkDrawing drawing) {
        return drawing.marks().stream().anyMatch(mark -> mark.sign().ofList()) || becomes(drawing) && !lines(drawing).isEmpty();
    }

    /** True when the symbol on the Anchor says what a value becomes. */
    static boolean becomes(ChalkDrawing drawing) {
        return drawing.markAt(Spot.CENTER, Spot.SAME).flatMap(mark -> NetworkReading.result(drawing, mark)).isPresent();
    }

    /** True for a line from something that can be listed to an Anchor without a symbol. */
    static boolean waits(ChalkDrawing drawing) {
        return drawing.markAt(Spot.CENTER, Spot.SAME).isEmpty() && !lines(drawing).isEmpty();
    }

    /** The lines that end at the Anchor and start at something that can be listed, in that direction. */
    private static List<Stroke.Line> lines(ChalkDrawing drawing) {
        return DrawnFigures.lines(drawing).stream()
                .filter(line -> line.from().same(Spot.CENTER) || line.to().same(Spot.CENTER))
                .map(line -> new Stroke.Line(line.from().same(Spot.CENTER) ? line.to() : line.from(), Spot.CENTER, false))
                .filter(line -> drawing.markAt(line.from(), Spot.SAME).filter(mark -> Listing.lists(mark.sign()) && Seal.of(drawing, mark).isEmpty()).isPresent())
                .toList();
    }

    static boolean rolls(ChalkDrawing drawing, Spot center) {
        return lines(drawing).stream().anyMatch(line -> drawing.strokes().stream().anyMatch(stroke -> !stroke.guide() && stroke instanceof Stroke.Circle circle
                && circle.center().same(center) && Math.abs(line.foot(center).distanceTo(center) - circle.radius()) < Spot.SAME));
    }

    Listing read() {
        List<Stroke.Line> lines = lines(drawing);
        if (lines.isEmpty()) {
            throw new Unreadable(Problem.NO_LIST, drawing.marks().stream().filter(mark -> mark.sign().ofList()).findFirst().orElseThrow().spot(), null);
        }
        if (lines.size() > 1) {
            throw new Unreadable(Problem.TWO_STARTS, lines.get(1).from(), null);
        }
        line = lines.getFirst();
        Mark source = take(line.from());
        NetworkReading.checkItem(source);
        Mark middle = drawing.markAt(Spot.CENTER, Spot.SAME).orElseThrow(() -> new Unreadable(Problem.NO_LIST_RESULT, Spot.CENTER, null));
        Errand.Result result = NetworkReading.result(drawing, middle).orElseThrow(() -> new Unreadable(Problem.NO_LIST_RESULT, Spot.CENTER, null));
        take(Spot.CENTER);
        circles(source);
        cuts();
        boolean acts = met.stream().anyMatch(one -> one.stage() instanceof Stage.Act);
        // What an act is worth is a count, which is never missing.
        maybe = acts ? null : unread.stream().filter(mark -> mark.sign() == Sign.MAYBE && line.distanceTo(mark.spot()) < Spot.SAME && between(line.share(mark.spot()))).findFirst().orElse(null);
        unread.remove(maybe);
        reads(source);
        if (!unread.isEmpty()) {
            throw new Unreadable(Problem.LOOSE_SIGN, unread.getFirst().spot(), null);
        }
        met.sort(Comparator.comparingDouble(Met::at));
        check();
        return new Listing(source, met.stream().map(Met::stage).toList(), result, maybe == null ? OptionalInt.empty() : OptionalInt.of(maybe.dots()));
    }

    /** The list, then everything along the line, and what it says without beads, which holds for all of it. */
    List<Formula.Clause> clauses() {
        List<Formula.Clause> clauses = new ArrayList<>();
        clauses.add(new Formula.Clause("network.list", List.of(piece("list_of", line.from()))));
        met.forEach(one -> clauses.add(one.clause()));
        if (maybe != null) {
            clauses.add(new Formula.Clause(maybe.dots() == 0 ? "network.maybe" : "network.otherwise", List.of(piece("otherwise", maybe.spot()))));
        }
        return clauses;
    }

    private Mark take(Spot spot) {
        Mark mark = drawing.markAt(spot, Spot.SAME).orElseThrow();
        unread.remove(mark);
        return mark;
    }

    private Formula.Piece piece(String question, Spot spot) {
        return new Formula.Piece(question, spot, drawing.markAt(spot, Spot.SAME), Optional.empty());
    }

    /** True for a place between what is listed and the Anchor, and on neither. */
    private boolean between(double share) {
        double slack = Spot.SAME / line.length();
        return share > slack && share < 1.0D - slack;
    }

    private void circles(Mark source) {
        int around = 0;
        for (Stroke stroke : drawing.strokes()) {
            if (stroke.guide() || !(stroke instanceof Stroke.Circle circle)) {
                continue;
            }
            if (circle.center().same(Spot.CENTER)) {
                if (++around > 1) {
                    throw new Unreadable(Problem.TOO_MANY_CIRCLES, Spot.CENTER, null);
                }
                continue;
            }
            Spot foot = line.foot(circle.center());
            double share = line.share(circle.center());
            double away = foot.distanceTo(circle.center());
            if (between(share) && away < Spot.SAME) {
                met.add(sieve(share, circle, source));
            } else if (between(share) && Math.abs(away - circle.radius()) < Spot.SAME) {
                met.add(rolling(share, circle, foot, source));
            } else {
                throw new Unreadable(Problem.OFF_THE_LINE, circle.center(), null);
            }
        }
    }

    private Met sieve(double share, Stroke.Circle circle, Mark source) {
        Mark keeps = drawing.markAt(circle.center(), Spot.SAME)
                .filter(mark -> mark.sign() == Sign.AMOUNT || mark.sign() == Sign.MATTER && mark.dots() == 0 && source.sign().group() == Sign.Group.MATTER)
                .orElseThrow(() -> new Unreadable(Problem.NO_SIEVE, circle.center(), null));
        NetworkReading.checkItem(keeps);
        take(circle.center());
        return new Met(share, circle.center(), new Stage.Sieve(keeps), new Formula.Clause("network.sieve", List.of(piece("keeps", circle.center()))));
    }

    /** Its two questions are read clockwise from where it touches the line. */
    private Met rolling(double share, Stroke.Circle circle, Spot foot, Mark source) {
        Spot center = circle.center();
        Mark cipher = drawing.markAt(center, Spot.SAME).filter(mark -> CipherText.function(mark.matter()).isPresent() && mark.sign() == Sign.CIPHER).orElse(null);
        if (cipher != null) {
            return through(share, circle, cipher);
        }
        Mark acting = drawing.markAt(center, Spot.SAME).filter(mark -> mark.sign() == Sign.CIPHER && CipherText.acting(mark.matter()).isPresent()).orElse(null);
        if (acting != null) {
            return act(share, circle, acting, source);
        }
        Function function = drawing.markAt(center, Spot.SAME).flatMap(mark -> Function.of(mark.sign()))
                .orElseThrow(() -> new Unreadable(Problem.NO_FUNCTION, center, null));
        take(center);
        double start = center.angleTo(foot);
        List<Mark> answers = drawing.marks().stream().filter(mark -> circle.distanceTo(mark.spot()) < Spot.SAME && mark.sign() != Sign.MAYBE)
                .sorted(Comparator.comparingDouble(mark -> (center.angleTo(mark.spot()) - start + TURN) % TURN)).toList();
        if (answers.size() != 2 || (answers.get(0).sign() == Sign.GAP) == (answers.get(1).sign() == Sign.GAP)) {
            throw new Unreadable(Problem.NO_GAP, center, null);
        }
        boolean gapFirst = answers.get(0).sign() == Sign.GAP;
        Mark held = answers.get(gapFirst ? 1 : 0);
        if (held.sign() != Sign.AMOUNT && held.sign() != Sign.COIL) {
            throw new Unreadable(Problem.NO_GAP, held.spot(), null);
        }
        answers.forEach(unread::remove);
        boolean rolls = held.sign() == Sign.COIL;
        String other = rolls ? "start" : "held";
        List<Formula.Piece> pieces = List.of(piece("function", center), piece(gapFirst ? "gap" : other, answers.get(0).spot()), piece(gapFirst ? other : "gap", answers.get(1).spot()));
        return new Met(share, center, rolls ? new Stage.RollUp(function, held.dots() == 0 ? function.start() : held.dots(), gapFirst) : new Stage.Each(function, held.dots(), gapFirst),
                new Formula.Clause(rolls ? "network.roll_up" : "network.each", pieces));
    }

    /** A Cipher has its other answers in itself, so only the gap is drawn. */
    private Met through(double share, Stroke.Circle circle, Mark cipher) {
        List<Mark> answers = drawing.marks().stream().filter(mark -> circle.distanceTo(mark.spot()) < Spot.SAME && mark.sign() != Sign.MAYBE).toList();
        if (answers.size() != 1 || answers.getFirst().sign() != Sign.GAP) {
            throw new Unreadable(Problem.ONLY_GAP, circle.center(), null);
        }
        take(circle.center());
        unread.removeAll(answers);
        return new Met(share, circle.center(), new Stage.Through(cipher.matter()),
                new Formula.Clause("network.through", List.of(piece("function", circle.center()), piece("gap", answers.getFirst().spot()))));
    }

    /** With an open number, the gap is drawn. Without one, nothing is. */
    private Met act(double share, Stroke.Circle circle, Mark acting, Mark source) {
        Spot center = circle.center();
        Cipher cipher = CipherText.acting(acting.matter()).orElseThrow();
        if (source.sign().group() == Sign.Group.MATTER) {
            throw new Unreadable(Problem.NOT_LIVING, center, null);
        }
        if (!cipher.suits(source.sign() == Sign.ROLL)) {
            throw new Unreadable(source.sign() == Sign.ROLL ? Problem.HARMS_PEOPLE : Problem.ONLY_PEOPLE, center, null);
        }
        List<Mark> answers = drawing.marks().stream().filter(mark -> circle.distanceTo(mark.spot()) < Spot.SAME && mark.sign() != Sign.MAYBE).toList();
        if (cipher.gaps().isEmpty() ? !answers.isEmpty() : answers.size() != 1 || answers.getFirst().sign() != Sign.GAP) {
            throw new Unreadable(cipher.gaps().isEmpty() ? Problem.GAPLESS : Problem.ONLY_GAP, center, null);
        }
        take(center);
        unread.removeAll(answers);
        List<Formula.Piece> pieces = new ArrayList<>(List.of(piece("function", center)));
        answers.forEach(gap -> pieces.add(piece("gap", gap.spot())));
        return new Met(share, center, new Stage.Act(acting.matter()), new Formula.Clause("network.act", pieces));
    }

    /** The symbol of a property on the line itself. */
    private void reads(Mark source) {
        for (Mark mark : List.copyOf(unread)) {
            if (mark.sign() != Sign.PROPERTY || line.distanceTo(mark.spot()) >= Spot.SAME || !between(line.share(mark.spot()))) {
                continue;
            }
            if (source.sign().group() == Sign.Group.MATTER) {
                throw new Unreadable(Problem.READS_CREATURES, mark.spot(), null);
            }
            if (PropertyTable.find(mark.matter()).filter(property -> !property.ofBlocks()).isEmpty()) {
                throw new Unreadable(Problem.UNKNOWN_PROPERTY, mark.spot(), null);
            }
            unread.remove(mark);
            met.add(new Met(line.share(mark.spot()), mark.spot(), new Stage.Reads(mark.matter()), new Formula.Clause("network.reads", List.of(piece("property", mark.spot())))));
        }
    }

    private void cuts() {
        for (Stroke.Line cut : DrawnFigures.lines(drawing)) {
            if (cut.aligned(line) && line.covers(new Stroke.Line(cut.from(), cut.to(), false)) || Judgement.ofStar(drawing, cut)) {
                continue;
            }
            Spot middle = cut.from().toward(cut.to(), 0.5D);
            double along = ((cut.to().x() - cut.from().x()) * (line.to().x() - line.from().x()) + (cut.to().z() - cut.from().z()) * (line.to().z() - line.from().z()))
                    / cut.length() / line.length();
            List<Spot> crossed = Stroke.crossings(line, cut);
            if (Math.abs(along) > Spot.SAME || crossed.isEmpty() || !between(line.share(crossed.getFirst()))) {
                throw new Unreadable(Problem.OFF_THE_LINE, middle, null);
            }
            Spot spot = crossed.getFirst();
            boolean half = cut.from().same(spot) || cut.to().same(spot);
            met.add(new Met(line.share(spot), spot, half ? new Stage.Rest() : new Stage.First(), new Formula.Clause(half ? "network.rest" : "network.first", List.of())));
        }
    }

    private void check() {
        if (met.size() > Listing.MOST_STAGES) {
            throw new Unreadable(Problem.TOO_MANY_STAGES, met.getLast().spot(), null);
        }
        boolean one = false;
        for (int i = 0; i < met.size(); i++) {
            Met now = met.get(i);
            if (i > 0 && (now.at() - met.get(i - 1).at()) * line.length() < Spot.SAME) {
                throw new Unreadable(Problem.TWO_AT_ONCE, now.spot(), null);
            }
            if (now.stage() instanceof Stage.Act && i < met.size() - 1) {
                throw new Unreadable(Problem.ACT_LAST, now.spot(), null);
            }
            if (now.stage() instanceof Stage.Act) {
                // One that was rolled up is a number, and nobody any more. The first of a list still is somebody.
                if (met.stream().anyMatch(before -> before.stage() instanceof Stage.RollUp)) {
                    throw new Unreadable(Problem.NOT_LIVING, now.spot(), null);
                }
                return;
            }
            if (one && !(now.stage() instanceof Stage.Each || now.stage() instanceof Stage.Through)) {
                throw new Unreadable(Problem.ONE_VALUE, now.spot(), null);
            }
            one |= Listing.ends(now.stage());
        }
        if (!one) {
            throw new Unreadable(Problem.NOT_ROLLED, Spot.CENTER, null);
        }
    }
}
