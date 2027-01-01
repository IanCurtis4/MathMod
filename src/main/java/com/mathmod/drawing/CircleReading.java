package com.mathmod.drawing;

import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * What the drawing around an Anchor says, read from the outside in. Around the middle, an empty figure is a frame that
 * turns directions, and a figure with symbols is a phrase. A straight line with a symbol on each end is one too.
 *
 * @param frames what turns the directions, the largest first
 * @param until the radius of the outer circle, or 0 without circles
 * @param from the radius of the inner circle, or 0 with fewer than two
 * @param trouble why it says nothing, or {@code null}
 * @param slice   what a drawing without symbols is the shape of
 * @param notice  what it tells the next Anchors once it has acted
 * @param call    the Cipher in the middle, whose phrases are the last ones
 * @param few     how many of those that it finds get it, or {@code null} for all. Only a piece in the air says so
 * @param luck    how often each phrase acts
 * @param outline the curves that stand where a circle could, which {@code until} and {@code from} only go around
 */
public record CircleReading(List<Phrase> phrases, List<Frame> frames, double until, double from, Trouble trouble, Optional<Slice> slice, Optional<Notice> notice, Optional<Call> call, Few few, Luck luck, Outline outline) {
    /** More phrases than this would not fit in one proof. */
    public static final int MAX_PHRASES = 3;

    public enum Problem {
        /** A symbol that no figure reads. */
        LOOSE_SIGN,
        /** The symbol of the Roll on the Anchor, without its circle or with something else around it. */
        ROLL_ALONE,
        /** No corner says who. */
        NO_START,
        TWO_STARTS,
        /** The symbol does not answer what its corner asks. */
        WRONG_SIGN,
        /** The rest of the figure leaves nothing to say on this corner. */
        NOT_ASKED,
        /** This corner has no usual answer. */
        EMPTY_CORNER,
        /** A state that would do nothing to those the figure names. */
        WRONG_TARGET,
        /** The symbol of the blocks that are sealed does not say which ones. */
        NO_BLOCK,
        /** This server has no such property, or it can only be read. */
        UNKNOWN_PROPERTY,
        /** The symbol of the chord, and no line with a symbol on one end. Or a line for a chord, and nothing that goes along it. */
        NO_CHORD,
        /** An end of the chord is on no circle and no figure around the Anchor. */
        CHORD_OFF_PATH,
        /** It is refined on a corner, where the path has no direction. */
        NO_LIMIT,
        /** A step has no figure around it to walk on. */
        NO_FRAME,
        TOO_MANY_CIRCLES,
        /** A line drawn block by block goes around the Anchor, and has fewer corners than its symbols need. */
        HAND_FEW_CORNERS,
        /** One corner of such a figure is not marked, and the spot says where it would be. */
        HAND_CORNER_MISSING,
        HAND_MANY_CORNERS,
        HAND_TOO_LARGE,
        /** A corner that is not at an even angle or distance. */
        HAND_UNEVEN,
        /** A corner that is not joined to the next one. */
        HAND_OPEN,
        /** A block that belongs to no side. */
        HAND_STRAY,
        /** A closed line without corners that is not as far from the Anchor everywhere. */
        HAND_NOT_ROUND,
        /** A wave without two circles that say where it starts and ends. */
        NO_LIMITS,
        /** A gaze whose turns are no two hours of the day. As the sun rises and sets, a shadow has no end to measure. */
        NO_HOURS,
        /** A measure without a symbol on the Anchor that says what it becomes. */
        NO_RESULT,
        /** The measure cannot become that. */
        WRONG_RESULT,
        /** A sum without its line, or a line without its sum. */
        NO_SUM,
        /** The note in the middle, and nothing around it that acts. */
        NOTE_ALONE,
        /** This phrase cannot share the circle with others. */
        ALONE,
        TOO_MANY_PHRASES,
        /** What keeps a {@link FallLine} from working. */
        FALL_SIGN,
        TWO_FALLS,
        FALL_AWAY,
        /** A line that reads the place, and no magic for it. */
        FALL_ALONE,
        /** A chord on a line whose reading goes in leaps, so that it has no way in which it grows. */
        CLIMB_SIGN,
        /** What keeps the lines of {@link Luck} from working. */
        LUCK_LINE,
        LUCK_AWAY,
        LUCK_MANY,
        LUCK_TWICE,
        LUCK_LIMIT,
        LUCK_ALONE
    }

    /** @param question what the corner asks, when the symbol on it does not answer that. Otherwise {@code null} */
    public record Trouble(Problem problem, Spot spot, Phrase.Question question) {
    }

    /** Each step clockwise is {@code step} out of {@code corners} of a turn. */
    public record Frame(int corners, int step) {
    }

    /**
     * The note in the middle, which goes along the chalk to other Anchors.
     *
     * @param delay how long it waits before that, in dots
     */
    public record Notice(int delay) {
        /** For the symbol of time without dots. */
        public static final int USUAL_DELAY = 4;
    }

    /**
     * A Cipher in the middle does what it says too. The circles and the figures around it count for its phrases. Where the
     * drawing has none, those of the Cipher count for all.
     *
     * @param cipher its copy
     * @param own    how many of the phrases are drawn here
     * @param frames the figures that are drawn here, and so are the two circles
     * @param luck   what is drawn here of it
     */
    public record Call(String cipher, int own, List<Frame> frames, double until, double from, Luck luck) {
    }

    /** With circles and no curves. */
    public CircleReading(List<Phrase> phrases, List<Frame> frames, double until, double from, Trouble trouble, Optional<Slice> slice, Optional<Notice> notice, Optional<Call> call, Few few, Luck luck) {
        this(phrases, frames, until, from, trouble, slice, notice, call, few, luck, Outline.NONE);
    }

    /** All of it always acts. */
    public CircleReading(List<Phrase> phrases, List<Frame> frames, double until, double from, Trouble trouble, Optional<Slice> slice, Optional<Notice> notice, Optional<Call> call, Few few) {
        this(phrases, frames, until, from, trouble, slice, notice, call, few, Luck.NONE);
    }

    /** For all that it finds. */
    public CircleReading(List<Phrase> phrases, List<Frame> frames, double until, double from, Trouble trouble, Optional<Slice> slice, Optional<Notice> notice, Optional<Call> call) {
        this(phrases, frames, until, from, trouble, slice, notice, call, null);
    }

    /** Without a Cipher in the middle. */
    public CircleReading(List<Phrase> phrases, List<Frame> frames, double until, double from, Trouble trouble, Optional<Slice> slice, Optional<Notice> notice) {
        this(phrases, frames, until, from, trouble, slice, notice, Optional.empty());
    }

    /** A drawing with symbols. */
    public CircleReading(List<Phrase> phrases, List<Frame> frames, double until, double from, Trouble trouble) {
        this(phrases, frames, until, from, trouble, Optional.empty(), Optional.empty());
    }

    /** True when the drawing was meant to say something: it has symbols, even if they cannot be read. */
    public boolean speaks() {
        return trouble != null || !phrases.isEmpty();
    }

    public boolean found() {
        return trouble == null && !phrases.isEmpty();
    }

    /** Goes a little past a curve that it also leads creatures along. */
    private CircleReading walked(Chord chord) {
        if (chord == null || !chord.each() || chord.curve() == null || outline.isEmpty()) {
            return this;
        }
        Outline wide = outline.walked(chord.curve(), Outline.BESIDE);
        return new CircleReading(phrases, frames, until + wide.past(), Math.max(0.0D, from - wide.before()), trouble, slice, notice, call, few, luck, wide);
    }

    /** True when it goes up to a curve, or along one. */
    public boolean bends() {
        return !outline.isEmpty() || phrases.stream().flatMap(phrase -> phrase.chord().stream()).anyMatch(chord -> chord.curve() != null);
    }

    /** The same circle with a single one of its phrases. */
    public CircleReading only(Phrase phrase) {
        int index = phrases.indexOf(phrase);
        return new CircleReading(List.of(phrase), frames, until, from, null, Optional.empty(), Optional.empty(), Optional.empty(), few, index < 0 ? Luck.NONE : luck.only(index, phrases.size()), outline);
    }

    /** The same circle for all that it finds. */
    public CircleReading forAll() {
        return few == null ? this : new CircleReading(phrases, frames, until, from, trouble, slice, notice, call, null, luck, outline);
    }

    /** The same words as ruler and compass would write them, which is what is paid for. */
    public CircleReading plain() {
        return phrases.stream().allMatch(phrase -> phrase.plain() == phrase) ? this
                : new CircleReading(phrases.stream().map(Phrase::plain).toList(), frames, until, from, trouble, slice, notice, call, few, luck, outline);
    }

    /** The same circle with what a fall adds to it. The price stays, because it is that of the {@linkplain #plain() plain} one. */
    public CircleReading supported(int dots) {
        return dots == 0 ? this : new CircleReading(phrases.stream().map(phrase -> phrase.supported(dots)).toList(), frames, until, from, trouble, slice, notice, call, few, luck, outline);
    }

    /** The same circle, which acts this often. */
    public CircleReading with(Luck luck) {
        return luck.equals(this.luck) ? this : new CircleReading(phrases, frames, until, from, trouble, slice, notice, call, few, luck, outline);
    }

    /** The same circle with curves where it ends. They stand inside of its two radii. */
    public CircleReading within(Outline outline) {
        return outline.equals(this.outline) ? this : new CircleReading(phrases, frames, until, from, trouble, slice, notice, call, few, luck, outline);
    }

    /** Only the figures that are about somebody, or nothing. Each of them acts as often as before. */
    public Optional<CircleReading> keeping(Predicate<Phrase> which) {
        List<Integer> kept = IntStream.range(0, phrases.size()).filter(i -> which.test(phrases.get(i))).boxed().toList();
        return kept.isEmpty() ? Optional.empty() : Optional.of(new CircleReading(kept.stream().map(phrases::get).toList(), frames, until, from, null).with(luck.keeping(kept, phrases.size())).within(outline));
    }

    /** What of it acts when this comes out, or nothing. */
    public Optional<CircleReading> having(Luck.Outcome outcome) {
        List<Phrase> acts = IntStream.range(0, phrases.size()).filter(outcome::has).mapToObj(phrases::get).toList();
        return acts.isEmpty() ? Optional.empty() : Optional.of(new CircleReading(acts, frames, until, from, trouble, slice, notice, Optional.empty(), few).within(outline));
    }

    /** Draws lots for what acts this time, or gives nothing. @param roll from 0 up to 1, without 1 */
    public Optional<CircleReading> drawn(double roll) {
        return luck.sure() ? Optional.of(this) : having(luck.drawn(phrases.size(), roll));
    }

    public static CircleReading of(ChalkDrawing drawing) {
        return of(drawing, List.of());
    }

    /** @param byHand the corners of the figures that were drawn block by block */
    public static CircleReading of(ChalkDrawing drawing, Collection<Spot> byHand) {
        return of(drawing, byHand, false);
    }

    /** @param line true for a circle with a line that goes out of it, on which a chord without a line of its own is */
    public static CircleReading of(ChalkDrawing drawing, Collection<Spot> byHand, boolean line) {
        Luck.Found lots = Luck.in(Rebound.in(drawing).rest());
        FallLine.Found falls = FallLine.in(lots.rest());
        CircleReading said = new Reader(falls.rest(), byHand, line).read(lots);
        if (falls.lines().isEmpty() || said.trouble != null) {
            return said;
        }
        return (said.found() ? falls.problem().map(problem -> Problem.valueOf(problem.name())) : Optional.of(Problem.FALL_ALONE))
                .map(problem -> new CircleReading(List.of(), said.frames, said.until, said.from, new Trouble(problem, falls.spot(), null))).orElse(said);
    }

    /** What a line of Luck can touch in a drawing. */
    static Luck.Site site(ChalkDrawing drawing) {
        Reader reader = new Reader(FallLine.in(Luck.in(Rebound.in(drawing).rest()).rest()).rest(), List.of(), false);
        reader.read();
        return reader.site();
    }

    /** True for a drawing about sealed blocks. No network seals anything, so it is one of a circle, also with the symbol of a block in it. */
    static boolean seals(ChalkDrawing drawing) {
        return drawing.marks().stream().anyMatch(mark -> mark.sign() == Sign.SEALED);
    }

    /** True for a drawing with a limit or a chord on it, whose other symbols a network has too. */
    static boolean chorded(ChalkDrawing drawing) {
        return drawing.marks().stream().anyMatch(mark -> mark.sign() == Sign.CHORD || mark.sign() == Sign.REFINE) || asks(drawing, sign -> sign == Sign.SUM);
    }

    /**
     * True for a note in the middle of a drawing about creatures. With any symbol of matter, or a signal that is counted, it
     * is a value of a network.
     */
    static boolean notes(ChalkDrawing drawing) {
        Mark middle = drawing.markAt(Spot.CENTER, Spot.SAME).filter(mark -> mark.sign() == Sign.NOTE).orElse(null);
        return middle != null && Seal.of(drawing, middle).isEmpty() && !Judgement.drawn(drawing) && (chorded(drawing) || !ListingReader.drawn(drawing))
                && drawing.marks().stream().allMatch(mark -> mark == middle || mark.sign() == Sign.BLOCK && seals(drawing) || (mark.sign() == Sign.GAP || mark.sign() == Sign.SUM || mark.sign().ofPlace()) && chorded(drawing) || mark.sign().ofPlace() && readsPlace(drawing) || !mark.sign().ofNetwork() && mark.sign() != Sign.SIGNAL);
    }

    /**
     * True for a push or a state with a reading of the place on a corner. A network has no triangle or square about somebody, so
     * such a drawing is never one of its own.
     */
    static boolean readsPlace(ChalkDrawing drawing) {
        return drawing.marks().stream().anyMatch(mark -> mark.sign().ofPlace()) && asks(drawing, Sign::ofPlace);
    }

    /** True for a push or a state with such a symbol on a corner. */
    private static boolean asks(ChalkDrawing drawing, Predicate<Sign> what) {
        return drawing.marks().stream().anyMatch(mark -> what.test(mark.sign())) && DrawnFigures.figures(drawing, Spot.CENTER).stream()
                .filter(figure -> figure.corners() == Phrase.Kind.PUSH.questions().size() || figure.corners() == Phrase.Kind.KEEP.questions().size())
                .map(figure -> IntStream.range(0, figure.corners()).mapToObj(figure::corner).flatMap(corner -> drawing.markAt(corner, Spot.SAME).stream()).map(Mark::sign).toList())
                .anyMatch(signs -> signs.stream().anyMatch(what) && signs.stream().anyMatch(sign -> sign.group() == Sign.Group.WHO));
    }

    /** The phrases with the spot of each corner, or none when the drawing cannot be read. */
    static List<Formula.Clause> clauses(ChalkDrawing drawing) {
        Luck.Found lots = Luck.in(Rebound.in(drawing).rest());
        Reader reader = new Reader(FallLine.in(lots.rest()).rest(), List.of(), false);
        return lots.loose().isEmpty() && reader.read().found() ? reader.clauses : List.of();
    }

    private static final class Reader {
        private final ChalkDrawing drawing;
        private final Collection<Spot> byHand;
        private final boolean outside;
        private final List<Mark> unread;
        /** Where the outer phrases stand, and the smaller ones by the corner that they stand on. */
        private final List<Formula.Clause> clauses = new ArrayList<>();
        private final Map<Spot, Formula.Clause> inners = new HashMap<>();
        /** The sides of each outer phrase. */
        private final List<List<Stroke.Line>> sides = new ArrayList<>();
        /** What the drawing has a chord on, or {@code null}. */
        private Chord chord;
        /** The line that the drawing reads the place along, or {@code null}. */
        private PlaceRead sum;
        /** The line that says which way order grows, or {@code null}. */
        private PlaceRead climb;

        private Reader(ChalkDrawing drawing, Collection<Spot> byHand, boolean outside) {
            this.outside = outside;
            this.drawing = drawing;
            this.byHand = byHand;
            this.unread = new ArrayList<>(drawing.marks());
        }

        private Luck.Site site() {
            return new Luck.Site(List.copyOf(sides), DrawnFigures.circles(drawing, Spot.CENTER), DrawnFigures.curves(drawing));
        }

        /** With how often it acts. */
        private CircleReading read(Luck.Found lots) {
            CircleReading said = read();
            if (lots.isEmpty() || said.trouble != null) {
                return said;
            }
            if (!said.found()) {
                return new CircleReading(List.of(), said.frames, said.until, said.from, new Trouble(Problem.LUCK_ALONE, lots.spot(), null));
            }
            Luck.Read read = Luck.read(lots, site());
            if (read.problem() != null) {
                return new CircleReading(List.of(), said.frames, said.until, said.from, new Trouble(Problem.valueOf(read.problem().name()), read.spot(), null));
            }
            Optional<Call> call = said.call.map(called -> new Call(called.cipher(), called.own(), called.frames(), called.until(), called.from(), read.luck()));
            return new CircleReading(said.phrases, said.frames, said.until, said.from, null, said.slice, said.notice, call, said.few, read.luck().then(said.luck, sides.size(), said.phrases.size() - sides.size()), said.outline);
        }

        private CircleReading read() {
            List<Edge> circles = edges();
            double until = circles.isEmpty() ? 0.0D : circles.getFirst().farthest();
            double from = circles.size() < 2 ? 0.0D : circles.get(1).nearest();
            Outline outline = circles.stream().allMatch(edge -> edge.curve() == null) ? Outline.NONE
                    : new Outline(circles.getFirst().curve(), circles.size() < 2 ? null : circles.get(1).curve());
            List<Phrase> phrases = new ArrayList<>();
            List<Frame> frames = new ArrayList<>();
            if (RollDrawing.is(drawing) || ChamberDrawing.is(drawing) || AlloyDisc.drawn(drawing)) {
                // People sign there, items are kept, or materials melt. It asks for nothing to be done.
                return new CircleReading(List.of(), List.of(), until, from, null);
            }
            try {
                Optional<Notice> notice = notice();
                Cipher called = called();
                sum = sum();
                if (!drawing.marks().isEmpty()) {
                    List<DrawnFigures.Figure> figures = DrawnFigures.figures(drawing, Spot.CENTER);
                    List<DrawnFigures.Figure> speaking = figures.stream().filter(figure -> speaks(figure, figures)).toList();
                    DrawnFigures.Figure walked = chorded(Sign.CHORD) && climb == null || unread.stream().anyMatch(mark -> mark.sign() == Sign.REFINE) ? chord(figures.stream().filter(figure -> !speaking.contains(figure)).toList()) : null;
                    figures.stream().filter(figure -> !speaking.contains(figure) && figure != walked)
                            .forEach(figure -> frames.add(new Frame(figure.corners(), figure.step())));
                    for (DrawnFigures.Figure figure : speaking) {
                        phrases.add(phrase(figure, true));
                    }
                    for (Stroke.Line line : DrawnFigures.lines(drawing)) {
                        carried(line).ifPresent(phrases::add);
                    }
                    int own = phrases.size();
                    if (called != null && own > 0) {
                        Call call = new Call(CipherText.of(called), own, List.copyOf(frames), until, from, Luck.NONE);
                        CircleReading said = called.reading(false);
                        said.phrases().forEach(phrase -> phrases.add(new Phrase(phrase.kind(), Spot.CENTER, phrase.answers(), phrase.becomes(), phrase.color())));
                        if (frames.isEmpty()) {
                            frames.addAll(said.frames());
                        }
                        boolean bare = until == 0.0D;
                        check(phrases, frames, circles.size());
                        return new CircleReading(List.copyOf(phrases), List.copyOf(frames), bare ? said.until() : until, bare ? said.from() : from, null, Slice.of(drawing), notice, Optional.of(call), null, Luck.NONE.then(said.luck(), own, said.phrases().size()), outline).walked(chord);
                    }
                    if (called != null) {
                        throw new Unreadable(Problem.LOOSE_SIGN, Spot.CENTER, null);
                    }
                    check(phrases, frames, circles.size());
                    if (phrases.isEmpty() && notice.isPresent()) {
                        throw new Unreadable(Problem.NOTE_ALONE, Spot.CENTER, null);
                    }
                }
                return new CircleReading(List.copyOf(phrases), List.copyOf(frames), until, from, null, Slice.of(drawing), notice).within(outline).walked(chord);
            } catch (Unreadable unreadable) {
                return new CircleReading(List.of(), List.copyOf(frames), until, from, unreadable.trouble);
            }
        }

        /** What can say how far: a circle around the Anchor, or a curve that every way out from it meets once. */
        private record Edge(double farthest, double nearest, Curve curve) {
        }

        /** From the largest to the smallest. */
        private List<Edge> edges() {
            List<Edge> edges = new ArrayList<>();
            DrawnFigures.circles(drawing, Spot.CENTER).forEach(circle -> edges.add(new Edge(circle.radius(), circle.radius(), null)));
            DrawnFigures.curves(drawing).stream().filter(curve -> curve.trace().reaches())
                    .forEach(curve -> edges.add(new Edge(curve.trace().farthest(), curve.trace().nearest(), curve)));
            edges.sort(Comparator.comparingDouble(Edge::farthest).reversed());
            return edges;
        }

        /**
         * The one line with a gap where it starts, or the symbol of a limit where it ends, or both.
         *
         * @return the figure that it is on, or {@code null} for a circle
         */
        private DrawnFigures.Figure chord(List<DrawnFigures.Figure> around) {
            Spot named = spotOf(chorded(Sign.CHORD) ? Sign.CHORD : Sign.REFINE);
            List<Stroke.Line> ended = DrawnFigures.lines(drawing).stream().filter(line -> (ends(line, Sign.GAP) || ends(line, Sign.REFINE)) && !reads(line)).toList();
            // A side of a figure is a chord of it too, and shares its corners with the next ones.
            List<Stroke.Line> both = ended.stream().filter(line -> ends(line, Sign.GAP) && ends(line, Sign.REFINE)).toList();
            ended = both.isEmpty() ? ended : both;
            if (outside && ended.isEmpty() && chorded(Sign.CHORD)) {
                chord = Chord.LINE;
                return null;
            }
            if (ended.size() != 1 || !chorded(Sign.CHORD)) {
                throw new Unreadable(Problem.NO_CHORD, named, null);
            }
            Stroke.Line line = ended.getFirst();
            boolean each = ends(line, Sign.GAP);
            boolean refined = ends(line, Sign.REFINE);
            boolean turned = each ? is(line.to(), Sign.GAP) : is(line.from(), Sign.REFINE);
            Spot from = turned ? line.to() : line.from();
            Spot to = turned ? line.from() : line.to();
            if (each && refined && !is(to, Sign.REFINE)) {
                throw new Unreadable(Problem.NO_CHORD, named, null);
            }
            DrawnFigures.Figure walked = null;
            for (Stroke.Circle circle : DrawnFigures.circles(drawing, Spot.CENTER)) {
                chord = chord != null ? chord : Chord.between(0, 0.0D, circle.radius(), from, to, each, refined).orElse(null);
            }
            for (Curve curve : DrawnFigures.curves(drawing)) {
                chord = chord != null ? chord : Chord.between(curve, from, to, each, refined).orElse(null);
            }
            for (DrawnFigures.Figure figure : chord != null ? List.<DrawnFigures.Figure>of() : around) {
                Chord found = figure.step() == 1 && chord == null ? Chord.between(figure.corners(), figure.first(), figure.radius(), from, to, each, refined).orElse(null) : null;
                if (found != null) {
                    chord = found;
                    walked = figure;
                }
            }
            if (chord == null) {
                throw new Unreadable(Problem.CHORD_OFF_PATH, to, null);
            }
            if (!each && chord.direction().isEmpty()) {
                throw new Unreadable(Problem.NO_LIMIT, from, null);
            }
            unread.removeIf(mark -> (mark.sign() == Sign.GAP || mark.sign() == Sign.REFINE) && (mark.spot().same(from) || mark.spot().same(to)));
            return walked;
        }

        /** The one line with a reading of the place where it starts, and the symbol of a limit where it ends. */
        private PlaceRead sum() {
            List<Stroke.Line> lines = DrawnFigures.lines(drawing).stream().filter(this::reads).toList();
            if (lines.isEmpty() && !chorded(Sign.SUM)) {
                return null;
            }
            // The same line serves both: what it adds up to, and which way it grows.
            boolean climbs = !lines.isEmpty() && chorded(Sign.CHORD)
                    && DrawnFigures.lines(drawing).stream().noneMatch(line -> !lines.contains(line) && (ends(line, Sign.GAP) || ends(line, Sign.REFINE)));
            if (lines.size() != 1 || !chorded(Sign.SUM) && !climbs) {
                throw new Unreadable(Problem.NO_SUM, chorded(Sign.SUM) ? spotOf(Sign.SUM) : lines.getFirst().from(), null);
            }
            Stroke.Line line = lines.getFirst();
            boolean turned = is(line.from(), Sign.REFINE);
            Spot from = turned ? line.to() : line.from();
            Spot to = turned ? line.from() : line.to();
            Sign what = drawing.markAt(from, Spot.SAME).orElseThrow().sign();
            take(from);
            take(to);
            PlaceRead read = new PlaceRead(what, from, to);
            if (climbs && what != Sign.ORDER) {
                throw new Unreadable(Problem.CLIMB_SIGN, from, null);
            }
            climb = climbs ? read : null;
            return chorded(Sign.SUM) ? read : null;
        }

        private boolean reads(Stroke.Line line) {
            return is(line.to(), Sign.REFINE) && drawing.markAt(line.from(), Spot.SAME).filter(mark -> mark.sign().ofPlace()).isPresent()
                    || is(line.from(), Sign.REFINE) && drawing.markAt(line.to(), Spot.SAME).filter(mark -> mark.sign().ofPlace()).isPresent();
        }

        private boolean chorded(Sign sign) {
            return drawing.marks().stream().anyMatch(mark -> mark.sign() == sign);
        }

        private boolean ends(Stroke.Line line, Sign sign) {
            return is(line.from(), sign) || is(line.to(), sign);
        }

        private boolean is(Spot spot, Sign sign) {
            return drawing.markAt(spot, Spot.SAME).filter(mark -> mark.sign() == sign).isPresent();
        }

        /** The note, and the symbol of time at the other end of a line from it. */
        private Optional<Notice> notice() {
            if (!notes(drawing)) {
                return Optional.empty();
            }
            take(Spot.CENTER);
            List<Mark> waits = DrawnFigures.lines(drawing).stream()
                    .filter(line -> line.from().same(Spot.CENTER) || line.to().same(Spot.CENTER))
                    .map(line -> line.from().same(Spot.CENTER) ? line.to() : line.from())
                    .flatMap(end -> drawing.markAt(end, Spot.SAME).filter(mark -> mark.sign() == Sign.TIME).stream()).toList();
            if (waits.isEmpty()) {
                return Optional.of(new Notice(0));
            }
            // More than one would be left over, and is told as a loose symbol.
            take(waits.getFirst().spot());
            return Optional.of(new Notice(waits.getFirst().dots() == 0 ? Notice.USUAL_DELAY : waits.getFirst().dots()));
        }

        /** The Cipher in the middle, or {@code null}. Only one that does something can stand there. */
        private Cipher called() {
            Mark middle = drawing.markAt(Spot.CENTER, Spot.SAME).filter(mark -> mark.sign() == Sign.CIPHER).orElse(null);
            if (middle == null) {
                return null;
            }
            Cipher cipher = CipherText.inside(middle.matter()).filter(Cipher::acts).orElseThrow(() -> new Unreadable(Problem.LOOSE_SIGN, Spot.CENTER, null));
            take(Spot.CENTER);
            return cipher;
        }

        private void take(Spot spot) {
            unread.removeIf(mark -> mark.spot().same(spot));
        }

        private void check(List<Phrase> phrases, List<Frame> frames, int circles) {
            if (unread.stream().anyMatch(mark -> mark.sign() == Sign.ROLL && mark.spot().same(Spot.CENTER))) {
                throw new Unreadable(Problem.ROLL_ALONE, Spot.CENTER, null);
            }
            if (!unread.isEmpty()) {
                throw new Unreadable(Problem.LOOSE_SIGN, unread.getFirst().spot(), null);
            }
            if (circles > 2) {
                throw new Unreadable(Problem.TOO_MANY_CIRCLES, Spot.CENTER, null);
            }
            if (phrases.size() > MAX_PHRASES) {
                throw new Unreadable(Problem.TOO_MANY_PHRASES, Spot.CENTER, null);
            }
            for (Phrase phrase : phrases) {
                if (phrases.size() > 1 && !joins(phrase, phrases)) {
                    throw new Unreadable(Problem.ALONE, phrase.center(), null);
                }
                if (phrase.kind() == Phrase.Kind.PUSH && frames.isEmpty()
                        && phrase.answer(Phrase.Question.WHERE) instanceof Phrase.Answer.Symbol symbol && symbol.sign() == Sign.STEP) {
                    throw new Unreadable(Problem.NO_FRAME, spotOf(Sign.STEP), null);
                }
            }
        }

        /** Pushes and states go together, and signals add up. Anything else is the whole circle. */
        private static boolean joins(Phrase phrase, List<Phrase> phrases) {
            return switch (phrase.kind()) {
                case CARRY -> false;
                case PUSH -> true;
                case KEEP -> !phrase.state().defends() && !phrase.sealsBlocks();
                case MEASURE -> phrase.becomes() != Sign.FLAG && phrases.stream().allMatch(other -> other.kind() == Phrase.Kind.MEASURE);
            };
        }

        private Spot spotOf(Sign sign) {
            return drawing.marks().stream().filter(mark -> mark.sign() == sign).findFirst().map(Mark::spot).orElse(Spot.CENTER);
        }

        /** A polygon and a star on the same corners: the polygon says the phrase and the star is a frame. */
        private boolean speaks(DrawnFigures.Figure figure, List<DrawnFigures.Figure> figures) {
            return kind(figure).isPresent() && corners(figure).stream().anyMatch(this::hasAnswer)
                    && (figure.step() == 1 || figures.stream().noneMatch(other -> other.step() == 1 && other.corners() == figure.corners()
                            && Math.abs(other.radius() - figure.radius()) < Spot.SAME && Math.abs(other.first() - figure.first()) < Spot.SAME));
        }

        private boolean hasAnswer(Spot corner) {
            return drawing.markAt(corner, Spot.SAME).filter(mark -> mark.sign() != Sign.GAP && mark.sign() != Sign.REFINE).isPresent() || inner(corner).isPresent();
        }

        /** The largest figure with symbols that has a corner of another one as its middle. */
        private Optional<DrawnFigures.Figure> inner(Spot corner) {
            return DrawnFigures.figures(drawing, corner).stream()
                    .filter(figure -> kind(figure).isPresent() && figure.radius() < corner.distanceTo(Spot.CENTER) - Spot.SAME)
                    .filter(figure -> corners(figure).stream().anyMatch(spot -> drawing.markAt(spot, Spot.SAME).isPresent()))
                    .findFirst();
        }

        private static Optional<Phrase.Kind> kind(DrawnFigures.Figure figure) {
            for (Phrase.Kind kind : Phrase.Kind.values()) {
                if (kind.questions().size() == figure.corners()) {
                    return Optional.of(kind);
                }
            }
            return Optional.empty();
        }

        private static List<Spot> corners(DrawnFigures.Figure figure) {
            List<Spot> corners = new ArrayList<>();
            for (int i = 0; i < figure.corners(); i++) {
                corners.add(figure.corner(i));
            }
            return corners;
        }

        private Phrase phrase(DrawnFigures.Figure figure, boolean outer) {
            Phrase.Kind kind = kind(figure).orElseThrow();
            List<Spot> corners = corners(figure);
            List<Spot> starts = corners.stream()
                    .filter(corner -> drawing.markAt(corner, Spot.SAME).filter(mark -> starts(kind, mark.sign())).isPresent()).toList();
            if (starts.size() != 1) {
                throw new Unreadable(starts.isEmpty() ? Problem.NO_START : Problem.TWO_STARTS,
                        starts.isEmpty() ? corners.getFirst() : starts.get(1), null);
            }
            Collections.rotate(corners, -corners.indexOf(starts.getFirst()));
            List<Phrase.Answer> answers = new ArrayList<>();
            for (int i = 0; i < corners.size(); i++) {
                Phrase.Answer answer = answer(kind, kind.questions().get(i), corners.get(i));
                // One of blocks was measured on the floor already.
                answers.add(answer instanceof Phrase.Answer.Symbol symbol && symbol.sign().ofShape() && symbol.dots() == 0
                        ? new Phrase.Answer.Symbol(symbol.sign(), FigureShape.dots(symbol.sign(), corners, figure.step(), i, 0, figure.center(), 0.0D)) : answer);
            }
            Phrase phrase = new Phrase(kind, figure.center(), answers, kind == Phrase.Kind.MEASURE && outer ? becomes() : null,
                    DrawnFigures.color(drawing, figure), byHand.stream().anyMatch(starts.getFirst()::same));
            if (kind == Phrase.Kind.KEEP) {
                checkState(phrase, corners);
            } else if (kind == Phrase.Kind.MEASURE) {
                checkMeasure(phrase, corners);
            }
            Formula.Clause clause = clause(kind, corners);
            if (outer) {
                clauses.add(clause);
                sides.add(DrawnFigures.sides(figure));
            } else {
                inners.put(figure.center(), clause);
            }
            return phrase;
        }

        /** A block has no second ring, because elsewhere it is a place. */
        private static boolean starts(Phrase.Kind kind, Sign sign) {
            return sign.starts() && !sign.ofPlace() || kind == Phrase.Kind.KEEP && sign == Sign.BLOCK;
        }

        private Formula.Clause clause(Phrase.Kind kind, List<Spot> corners) {
            List<Formula.Piece> pieces = new ArrayList<>();
            for (int i = 0; i < corners.size(); i++) {
                Spot corner = corners.get(i);
                pieces.add(Formula.Piece.of(kind.questions().get(i), corner, drawing.markAt(corner, Spot.SAME),
                        inners.entrySet().stream().filter(entry -> entry.getKey().same(corner)).map(Map.Entry::getValue).findFirst()));
            }
            return Formula.Clause.of("circle", kind, pieces);
        }

        private static void checkState(Phrase phrase, List<Spot> corners) {
            Sign state = phrase.state();
            Phrase.Given given = phrase.given();
            if (!given.known()) {
                throw new Unreadable(Problem.UNKNOWN_PROPERTY, corners.get(1), null);
            }
            if (phrase.sealsBlocks() != (phrase.who() == Sign.BLOCK)) {
                // Only blocks are sealed, and nothing else is done to them.
                throw new Unreadable(Problem.WRONG_TARGET, corners.get(1), null);
            }
            if (phrase.sealsBlocks() && phrase.whoMark().matter().isBlank()) {
                throw new Unreadable(Problem.NO_BLOCK, corners.getFirst(), null);
            }
            boolean self = phrase.who() == Sign.SELF;
            if (given.harms() && self || state.needsSelf() && !self) {
                throw new Unreadable(Problem.WRONG_TARGET, corners.get(1), null);
            }
            if (!given.hasLevel()) {
                leaveEmpty(phrase, corners, Phrase.Question.LEVEL);
            }
            if (!given.lasts()) {
                leaveEmpty(phrase, corners, Phrase.Question.HOW_LONG);
            }
        }

        private static void checkMeasure(Phrase phrase, List<Spot> corners) {
            Sign measure = phrase.measure();
            if (measure == Sign.SPEED && phrase.who() == Sign.ORE) {
                throw new Unreadable(Problem.WRONG_SIGN, corners.get(1), Phrase.Question.MEASURE);
            }
            if (phrase.becomes() == Sign.FLAG && measure != Sign.PLACE) {
                throw new Unreadable(Problem.WRONG_RESULT, Spot.CENTER, null);
            }
            if (phrase.becomes() == Sign.NOTE && measure != Sign.COUNT) {
                // The note goes on when there is something, and only a count tells that.
                throw new Unreadable(Problem.WRONG_SIGN, corners.get(1), Phrase.Question.MEASURE);
            }
            if (phrase.becomes() == null && measure == Sign.PLACE) {
                // It stands for "how much", and a place is not an amount.
                throw new Unreadable(Problem.WRONG_SIGN, corners.get(1), Phrase.Question.MEASURE);
            }
            if (measure == Sign.PLACE && phrase.together() == Sign.JOIN || measure == Sign.COUNT && phrase.together() == Sign.SPLIT) {
                throw new Unreadable(Problem.NOT_ASKED, corners.get(2), null);
            }
            if (phrase.becomes() == Sign.FLAG || phrase.becomes() == Sign.NOTE) {
                leaveEmpty(phrase, corners, Phrase.Question.TIMES);
            }
        }

        private static void leaveEmpty(Phrase phrase, List<Spot> corners, Phrase.Question question) {
            if (!(phrase.answer(question) instanceof Phrase.Answer.Usual)) {
                throw new Unreadable(Problem.NOT_ASKED, corners.get(phrase.kind().questions().indexOf(question)), null);
            }
        }

        private Sign becomes() {
            Mark middle = drawing.markAt(Spot.CENTER, Spot.SAME).orElse(null);
            if (middle == null || middle.sign() != Sign.FLAG && middle.sign() != Sign.SIGNAL && middle.sign() != Sign.NOTE) {
                throw new Unreadable(Problem.NO_RESULT, Spot.CENTER, null);
            }
            unread.remove(middle);
            return middle.sign();
        }

        /** A line that is not the side of a figure, with one end that says who and one that says how far. */
        private Optional<Phrase> carried(Stroke.Line line) {
            Mark from = drawing.markAt(line.from(), Spot.SAME).orElse(null);
            Mark to = drawing.markAt(line.to(), Spot.SAME).orElse(null);
            if (from == null || to == null || !unread.contains(from) || !unread.contains(to)) {
                return Optional.empty();
            }
            Mark who = to.sign() == Sign.GAZE || to.sign().group() == Sign.Group.TURN ? from : to;
            Mark far = who == from ? to : from;
            if ((who.sign() == Sign.SUN) != (far.sign().group() == Sign.Group.TURN)) {
                // The sun only goes to an hour, and nothing else goes to one.
                throw new Unreadable(Problem.WRONG_SIGN, far.spot(), Phrase.Question.HOW_FAR);
            }
            Phrase.Answer carried = answer(Phrase.Kind.CARRY, Phrase.Question.WHO, who.spot());
            Phrase.Answer reach = answer(Phrase.Kind.CARRY, Phrase.Question.HOW_FAR, far.spot());
            if (who.sign() == Sign.SELF && !turns(far).isEmpty()) {
                reach = between(far, 1, 3, Problem.NO_HOURS);
            }
            clauses.add(clause(Phrase.Kind.CARRY, List.of(who.spot(), far.spot())));
            sides.add(List.of(line));
            return Optional.of(new Phrase(Phrase.Kind.CARRY, line.from().toward(line.to(), 0.5D), List.of(carried, reach), null,
                    DrawnFigures.color(drawing, line)));
        }

        private Phrase.Answer answer(Phrase.Kind kind, Phrase.Question question, Spot corner) {
            Mark mark = drawing.markAt(corner, Spot.SAME).orElse(null);
            if (mark == null) {
                Optional<DrawnFigures.Figure> inner = inner(corner);
                if (inner.isPresent()) {
                    Phrase phrase = phrase(inner.get(), false);
                    if (question != Phrase.Question.HOW_MUCH || phrase.kind() != Phrase.Kind.MEASURE) {
                        throw new Unreadable(Problem.WRONG_SIGN, corner, question);
                    }
                    return new Phrase.Answer.Inner(phrase);
                }
                if (question == Phrase.Question.STATE) {
                    throw new Unreadable(Problem.EMPTY_CORNER, corner, question);
                }
                return new Phrase.Answer.Usual();
            }
            if (!answers(kind, question, mark.sign()) || mark.sign() == Sign.CIPHER && CipherText.inside(mark.matter()).filter(Cipher::counts).isEmpty()) {
                throw new Unreadable(Problem.WRONG_SIGN, corner, question);
            }
            if (mark.sign().ofPlace() && mark.dots() > 0) {
                // The place says how much.
                throw new Unreadable(Problem.NOT_ASKED, corner, null);
            }
            unread.remove(mark);
            if (mark.sign() == Sign.CHORD) {
                return climb == null ? new Phrase.Answer.Along(chord) : new Phrase.Answer.Summed(climb);
            }
            if (mark.sign() == Sign.SUM) {
                return new Phrase.Answer.Summed(sum);
            }
            return mark.sign() == Sign.WAVE ? between(mark, 0, 4, Problem.NO_LIMITS) : new Phrase.Answer.Symbol(mark.sign(), mark.dots(), mark.matter());
        }

        /** The turns on the circles around a symbol, from the inside out. */
        private List<Mark> turns(Mark symbol) {
            return DrawnFigures.circles(drawing, symbol.spot()).stream()
                    .sorted(Comparator.comparingDouble(Stroke.Circle::radius))
                    .map(circle -> unread.stream().filter(mark -> mark.sign().group() == Sign.Group.TURN
                            && circle.distanceTo(mark.spot()) < Spot.SAME).findFirst().orElse(null))
                    .filter(Objects::nonNull).toList();
        }

        /** Two circles around a symbol, each with a turn on it: the inner one is where it starts, the outer one where it ends. */
        private Phrase.Answer between(Mark symbol, int least, int most, Problem otherwise) {
            List<Mark> turns = turns(symbol);
            if (turns.size() != 2 || eighths(turns.get(0)) < least || eighths(turns.get(1)) > most
                    || eighths(turns.get(0)) >= eighths(turns.get(1))) {
                throw new Unreadable(otherwise, symbol.spot(), null);
            }
            unread.removeAll(turns);
            return new Phrase.Answer.Gathered(symbol.dots(), eighths(turns.get(0)), eighths(turns.get(1)));
        }

        private static int eighths(Mark turn) {
            return turn.sign().ordinal() - Sign.TURN_0.ordinal();
        }

        /** What only says a number when the circle acts. */
        private static boolean counted(Sign sign) {
            return sign == Sign.CIPHER || sign == Sign.SUM || sign.ofPlace();
        }

        private static boolean answers(Phrase.Kind kind, Phrase.Question question, Sign sign) {
            return switch (question) {
                case WHO -> sign == Sign.SELF || (kind == Phrase.Kind.CARRY ? sign == Sign.FLAG || sign == Sign.SEALED || sign == Sign.SUN
                        : sign == Sign.CREATURES || sign == Sign.FOES || kind == Phrase.Kind.KEEP && sign == Sign.BLOCK);
                case WHAT -> sign == Sign.CREATURES || sign == Sign.FOES || sign == Sign.ORE;
                case WHERE -> sign.group() == Sign.Group.WHERE;
                case HOW_FAR -> sign == Sign.GAZE || sign.group() == Sign.Group.TURN;
                case HOW_MUCH -> sign == Sign.IMPULSE || sign == Sign.AMOUNT || sign == Sign.WAVE || counted(sign) || sign.ofShape();
                case STATE -> sign.group() == Sign.Group.STATE;
                case LEVEL -> sign == Sign.AMOUNT || sign == Sign.IMPULSE || counted(sign) || sign.ofShape();
                case HOW_LONG -> sign == Sign.TIME || sign == Sign.AMOUNT || counted(sign) || sign.ofShape();
                case MEASURE -> sign == Sign.PLACE || sign == Sign.SPEED || sign == Sign.COUNT;
                case TOGETHER -> sign == Sign.JOIN || sign == Sign.SPLIT;
                case HOW_MANY -> sign == Sign.COUNT || sign == Sign.AMOUNT;
                case TIMES -> sign == Sign.AMOUNT;
            };
        }
    }

    private static final class Unreadable extends RuntimeException {
        private final transient Trouble trouble;

        private Unreadable(Problem problem, Spot spot, Phrase.Question question) {
            super(null, null, false, false);
            trouble = new Trouble(problem, spot, question);
        }
    }
}
