package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Where a {@link ChalkFunction} goes on the floor. The one that says who stands to the north and the others follow it
 * clockwise. The same function always gives the same drawing, so what the window shows is what the server draws.
 */
final class FunctionLayout {
    /** Blocks between two symbols whose rings do not touch, and between a symbol and a circle that goes around it. */
    private static final double CLEAR = 2.0D;
    /** A figure without circles, and one that has a smaller figure on a corner. */
    private static final int USUAL_RADIUS = 3;
    private static final int WIDE_RADIUS = 4;
    private static final int LEAST_RADIUS = 2;
    private static final int MOST_RADIUS = 7;
    /** Blocks from the Anchor to each end of a line. */
    private static final double HALF_LINE = 2.0D;
    private static final double HALF_LONG_LINE = 3.0D;
    private static final double INNER_RADIUS = 2.0D;
    /** The two circles around a symbol that adds up between two turns. */
    private static final double START_CIRCLE = 1.25D;
    private static final double END_CIRCLE = 2.25D;
    private static final double NEAREST_TIME = 2.0D;
    private static final double TIME_STEP = 0.5D;
    private static final int TIME_DIRECTIONS = 8;

    private final ChalkFunction function;
    private ChalkDrawing drawing = ChalkDrawing.EMPTY;

    private FunctionLayout(ChalkFunction function) {
        this.function = function;
    }

    static ChalkDrawing of(ChalkFunction function) {
        return lots(new FunctionLayout(function).fresh(), function, List.of());
    }

    /** Fits the function into what is there already, or gives nothing when its figures are not those of the floor. */
    static Optional<ChalkDrawing> over(ChalkFunction function, ChalkDrawing floor) {
        Luck.Found lots = Luck.in(floor);
        return sure(function.sure(), lots.rest()).map(drawing -> lots(drawing, function, lots.lines()));
    }

    /** Lines of Luck go around what is there, so they come last. */
    private static ChalkDrawing lots(ChalkDrawing drawing, ChalkFunction function, List<Luck.Line> before) {
        return function.luck().equals(Luck.NONE) ? drawing : Luck.over(drawing, function.luck(), CircleReading.site(drawing), before);
    }

    private static Optional<ChalkDrawing> sure(ChalkFunction function, ChalkDrawing floor) {
        ChalkFunction before = ChalkFunction.of(floor).orElse(null);
        if (before == null || !before.frames().equals(function.frames()) || before.phrases().size() != function.phrases().size()
                || !before.notice().equals(function.notice())
                // A chord moves with the circle that it is on, and the line of a sum comes and goes with its symbol.
                || !before.equals(function) && (before.phrases().stream().anyMatch(FunctionLayout::lined) || function.phrases().stream().anyMatch(FunctionLayout::lined))) {
            return Optional.empty();
        }
        FunctionLayout layout = new FunctionLayout(function);
        layout.drawing = floor.withoutGuides();
        List<Formula.Clause> clauses = Formula.of(floor).clauses();
        for (int i = 0; i < clauses.size(); i++) {
            if (!layout.change(before.phrases().get(i), function.phrases().get(i), clauses.get(i))) {
                return Optional.empty();
            }
            Sign becomes = function.phrases().get(i).becomes();
            if (becomes != null && becomes != before.phrases().get(i).becomes()) {
                layout.mark(Spot.CENTER, becomes, 0);
            }
        }
        if (!before.call().equals(function.call())) {
            layout.drawing.markAt(Spot.CENTER, Spot.SAME).ifPresent(mark -> layout.drawing = layout.drawing.without(mark));
            layout.call();
        }
        if (before.until() != function.until() || before.from() != function.from()) {
            DrawnFigures.circles(floor, Spot.CENTER).forEach(circle -> layout.drawing = layout.drawing.without(circle));
            layout.circles();
        }
        return Optional.of(layout.drawing);
    }

    /** True for a phrase that has a line somewhere else in the drawing. */
    private static boolean lined(Phrase phrase) {
        return phrase.chord().isPresent() || sums(phrase).findAny().isPresent();
    }

    private static Stream<PlaceRead> sums(Phrase phrase) {
        return phrase.answers().stream().flatMap(answer -> answer instanceof Phrase.Answer.Summed summed ? Stream.of(summed.read()) : Stream.empty());
    }

    private boolean change(Phrase before, Phrase after, Formula.Clause clause) {
        if (before.kind() != after.kind()) {
            return false;
        }
        for (int i = 0; i < after.answers().size(); i++) {
            Phrase.Answer old = before.answers().get(i);
            Phrase.Answer next = after.answers().get(i);
            Formula.Piece piece = clause.pieces().get(i);
            if (old.equals(next)) {
                continue;
            }
            if (old instanceof Phrase.Answer.Inner one && next instanceof Phrase.Answer.Inner other) {
                if (!change(one.phrase(), other.phrase(), piece.inner().orElseThrow())) {
                    return false;
                }
                continue;
            }
            if (!(old instanceof Phrase.Answer.Usual || old instanceof Phrase.Answer.Symbol)) {
                return false;
            }
            switch (next) {
                case Phrase.Answer.Symbol symbol -> mark(piece.spot(), symbol.sign(), symbol.dots(), symbol.matter());
                case Phrase.Answer.Usual usual -> drawing.markAt(piece.spot(), Spot.SAME).ifPresent(mark -> drawing = drawing.without(mark));
                default -> {
                    return false;
                }
            }
        }
        return true;
    }

    private ChalkDrawing fresh() {
        circles();
        List<Double> radii = radii();
        double outside = radii.stream().mapToDouble(Double::doubleValue).max().orElse(0.0D);
        for (CircleReading.Frame frame : function.frames()) {
            // On the outer circle, as the corners of a figure that was made with it, or else just outside of the others.
            double radius = beside(function.until() >= outside + CLEAR ? function.until() : Math.min(outside + CLEAR, ChalkDrawing.UNITS), radii);
            keep(drawing.figure(new Shape(frame.corners(), frame.step()), Spot.CENTER, Spot.CENTER.at(radius, 0.0D), false, ChalkColor.WHITE));
        }
        function.phrases().stream().flatMap(phrase -> phrase.chord().stream()).findFirst().ifPresent(chord -> chord(chord, outside, radii));
        // It says which blocks are read, so it never moves.
        function.phrases().stream().flatMap(FunctionLayout::sums).distinct().forEach(read -> {
            keep(drawing.line(read.from(), read.to(), false));
            mark(read.from(), read.what(), 0);
            mark(read.to(), Sign.REFINE, 0);
        });
        for (int i = 0; i < function.phrases().size(); i++) {
            Phrase phrase = function.phrases().get(i);
            if (phrase.kind() == Phrase.Kind.CARRY) {
                line(phrase);
            } else {
                figure(phrase, Spot.CENTER, Spot.CENTER.at(radii.get(i), 0.0D));
            }
            if (phrase.becomes() != null) {
                mark(Spot.CENTER, phrase.becomes(), 0);
            }
        }
        call();
        function.notice().ifPresent(notice -> {
            mark(Spot.CENTER, Sign.NOTE, 0);
            if (notice.delay() > 0) {
                Spot time = free();
                keep(drawing.line(Spot.CENTER, time, false));
                mark(time, Sign.TIME, notice.delay());
            }
        });
        return drawing;
    }

    /** On the outer circle, or on its figure, which goes around the others. */
    private void chord(Chord chord, double outside, List<Double> radii) {
        double radius = function.until();
        if (chord.corners() > 0) {
            // Even the middle of a side is outside of the figures that speak.
            double least = (outside + CLEAR / 2.0D) / Math.cos(Math.PI / chord.corners());
            radius = beside(Math.min(Math.max(radius, Math.ceil(least)), ChalkDrawing.UNITS), radii);
            keep(drawing.figure(new Shape(chord.corners(), 1), Spot.CENTER, Spot.CENTER.at(radius, chord.first()), false, ChalkColor.WHITE));
        }
        Spot from = chord.on(radius, chord.from());
        Spot to = chord.on(radius, chord.from() + chord.step());
        keep(drawing.line(from, to, false));
        if (chord.each()) {
            mark(from, Sign.GAP, 0);
        }
        if (chord.refined()) {
            mark(to, Sign.REFINE, 0);
        }
    }

    private void call() {
        if (!function.call().isEmpty()) {
            mark(Spot.CENTER, Sign.CIPHER, 0, function.call());
        }
    }

    /** A corner of a frame may not meet the outer corner of a smaller figure, because its symbol would then belong to both. */
    private double beside(double radius, List<Double> radii) {
        for (int i = 0; i < radii.size(); i++) {
            boolean inner = function.phrases().get(i).answers().stream().anyMatch(answer -> answer instanceof Phrase.Answer.Inner);
            if (inner && Math.abs(radii.get(i) + INNER_RADIUS - radius) < Spot.SAME) {
                return radius + 1.0D <= ChalkDrawing.UNITS ? radius + 1.0D : radius - 1.0D;
            }
        }
        return radius;
    }

    private void circles() {
        for (double radius : new double[]{function.until(), function.from()}) {
            if (radius > 0.0D) {
                keep(drawing.circle(Spot.CENTER, new Spot(radius, 0.0D), false));
            }
        }
    }

    /** One for each phrase, from the largest to the smallest, which is the order in which they are read. */
    private List<Double> radii() {
        int many = function.phrases().size();
        boolean wide = function.phrases().stream().flatMap(phrase -> phrase.answers().stream())
                .anyMatch(answer -> answer instanceof Phrase.Answer.Inner || answer instanceof Phrase.Answer.Gathered);
        List<Double> best = List.of();
        double worst = Double.POSITIVE_INFINITY;
        for (List<Double> radii : descending(many, MOST_RADIUS)) {
            double cost = 0.0D;
            for (int i = 0; i < many; i++) {
                double radius = radii.get(i);
                cost += Math.abs(radius - usual(wide)) / 10.0D;
                cost += radius > LEAST_RADIUS && wide || !wide ? 0.0D : 10.0D;
                for (double circle : new double[]{function.until(), function.from()}) {
                    cost += circle > 0.0D ? Math.max(0.0D, CLEAR - Math.abs(circle - radius)) : 0.0D;
                }
                cost += i > 0 ? 5.0D * Math.max(0.0D, CLEAR - (radii.get(i - 1) - radius)) : 0.0D;
            }
            if (cost < worst - Spot.SAME) {
                worst = cost;
                best = radii;
            }
        }
        return best;
    }

    /** Near the outer circle, with room for the rings of the symbols. */
    private double usual(boolean wide) {
        int least = wide ? WIDE_RADIUS : USUAL_RADIUS;
        return function.until() == 0.0D ? least : Math.max(least, function.until() - CLEAR);
    }

    private static List<List<Double>> descending(int many, int most) {
        if (many == 0) {
            return List.of(List.of());
        }
        List<List<Double>> all = new ArrayList<>();
        for (int radius = LEAST_RADIUS; radius <= most; radius++) {
            for (List<Double> rest : descending(many - 1, radius - 1)) {
                List<Double> radii = new ArrayList<>(List.of((double) radius));
                radii.addAll(rest);
                all.add(radii);
            }
        }
        return all;
    }

    private void figure(Phrase phrase, Spot center, Spot first) {
        int corners = phrase.answers().size();
        keep(drawing.figure(new Shape(corners, 1), center, first, false, ChalkColor.WHITE));
        double radius = center.distanceTo(first);
        for (int i = 0; i < corners; i++) {
            double turn = Math.PI * 2.0D / corners;
            double angle = center.angleTo(first) + turn * i;
            Spot corner = center.at(radius, angle);
            answer(phrase, i, corner, center.at(radius, angle - turn), center.at(radius, angle + turn));
        }
    }

    private void line(Phrase phrase) {
        double half = phrase.answers().get(1) instanceof Phrase.Answer.Gathered ? HALF_LONG_LINE : HALF_LINE;
        Spot who = Spot.CENTER.at(half, 0.0D);
        Spot far = Spot.CENTER.at(half, Math.PI);
        keep(drawing.line(who, far, false));
        answer(phrase, 0, who, far, far);
        answer(phrase, 1, far, who, far.toward(who, -1.0D));
    }

    /** @param one where the stroke that comes to this corner goes, and {@code other} the next one. The two turns stand on them */
    private void answer(Phrase phrase, int index, Spot corner, Spot one, Spot other) {
        switch (phrase.answers().get(index)) {
            case Phrase.Answer.Usual usual -> {
            }
            case Phrase.Answer.Symbol symbol -> mark(corner, symbol.sign(), symbol.dots(), symbol.matter());
            case Phrase.Answer.Along along -> mark(corner, Sign.CHORD, 0);
            case Phrase.Answer.Summed summed -> mark(corner, phrase.kind() == Phrase.Kind.PUSH && index == 1 ? Sign.CHORD : Sign.SUM, 0);
            case Phrase.Answer.Inner inner -> figure(inner.phrase(), corner, corner.at(INNER_RADIUS, Spot.CENTER.angleTo(corner)));
            case Phrase.Answer.Gathered gathered -> {
                mark(corner, phrase.kind() == Phrase.Kind.CARRY ? Sign.GAZE : Sign.WAVE, gathered.dots());
                turn(corner, START_CIRCLE, one, gathered.from());
                turn(corner, END_CIRCLE, other, gathered.to());
            }
        }
    }

    private void turn(Spot corner, double radius, Spot toward, int eighths) {
        keep(drawing.circle(corner, corner.at(radius, 0.0D), false));
        mark(corner.at(radius, corner.angleTo(toward)), Sign.values()[Sign.TURN_0.ordinal() + eighths], 0);
    }

    /** The place nearest to the Anchor for the symbol of time that is clear of the others, or the clearest one. */
    private Spot free() {
        List<Spot> spots = new ArrayList<>();
        for (double far = NEAREST_TIME; far < ChalkDrawing.UNITS; far += TIME_STEP) {
            for (int i = 0; i < TIME_DIRECTIONS; i++) {
                spots.add(Spot.CENTER.at(far, Math.PI + Math.PI * 2.0D * i / TIME_DIRECTIONS));
            }
        }
        // No line may run along another stroke, which would join it.
        spots.removeIf(spot -> drawing.strokes().stream().anyMatch(stroke -> stroke instanceof Stroke.Line line && line.aligned(new Stroke.Line(Spot.CENTER, spot, false))));
        return spots.stream().max(Comparator.comparingDouble((Spot spot) -> Math.min(CLEAR, room(spot))).thenComparingDouble(this::apart).thenComparingDouble(spot -> -Spot.CENTER.distanceTo(spot)))
                .orElse(Spot.CENTER.at(NEAREST_TIME, Math.PI));
    }

    /** Up to one block from the nearest stroke, so that a symbol does not seem to stand on the side of a figure. */
    private double apart(Spot spot) {
        return drawing.strokes().stream().mapToDouble(stroke -> Math.min(1.0D, stroke.distanceTo(spot))).min().orElse(1.0D);
    }

    private double room(Spot spot) {
        return drawing.marks().stream().mapToDouble(mark -> mark.spot().distanceTo(spot)).min().orElse(CLEAR);
    }

    private void mark(Spot spot, Sign sign, int dots) {
        mark(spot, sign, dots, "");
    }

    private void mark(Spot spot, Sign sign, int dots, String matter) {
        keep(drawing.mark(new Mark(spot, sign, dots, matter)));
    }

    /** What does not fit is left out. The reading then says something else, and nobody is offered that function. */
    private void keep(ChalkDrawing.Drawn drawn) {
        drawing = drawn.drawing();
    }
}
