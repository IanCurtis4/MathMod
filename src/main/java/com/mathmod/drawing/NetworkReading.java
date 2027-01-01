package com.mathmod.drawing;

import com.mathmod.drawing.Errand.Answer;
import com.mathmod.drawing.Errand.Kind;
import com.mathmod.drawing.Errand.Question;
import com.mathmod.drawing.Errand.Result;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * What a drawing says to a network of items. It is read like any {@linkplain CircleReading circle}, from the outside in and
 * clockwise from the corner with two rings, and it is either up to three errands, one judgement or one list. Figures without symbols
 * say nothing here, because matter has no direction to turn.
 *
 * @param until the radius of the outer circle, or 0 without circles
 * @param sight the dots of the line that joins this center to others, or 0 without that line
 * @param trouble why it says nothing, or {@code null}
 */
public record NetworkReading(List<Errand> errands, Optional<Judgement> judgement, Optional<Listing> list, double until, int sight, Trouble trouble, Luck luck) {
    public static final int MAX_ERRANDS = 3;
    /** Nearest a symbol of a judgement can be to the line of a circle, in blocks. Closer, nobody could tell its side. */
    public static final double EDGE = 0.25D;

    public enum Problem {
        /** A symbol that nothing reads. */
        LOOSE_SIGN,
        /** No corner says what. */
        NO_START,
        TWO_STARTS,
        /** The symbol does not answer what its corner asks. */
        WRONG_SIGN,
        /** The rest of the figure leaves nothing to say on this corner. */
        NOT_ASKED,
        /** The symbol of an item or a block that does not say which one. */
        NO_ITEM,
        /** A count without a symbol on the Anchor that says what it becomes. */
        NO_RESULT,
        /** The line of a list reaches the Anchor, and nothing there says what the value becomes. */
        NO_LIST_RESULT,
        /** Counts share the middle, so nothing else goes with them. */
        ALONE,
        TOO_MANY_ERRANDS,
        TOO_MANY_CIRCLES,
        TOO_MANY_CONDITIONS,
        /** A hexagon with two items, and without {@link Sign#HERE} to tell which one is made. */
        NO_PLACE,
        /** On the line of a circle a symbol is neither inside nor outside. */
        ON_THE_EDGE,
        /** Outside of every condition, only the circle around the Anchor says where the drawing ends. */
        NO_OUTSIDE,
        /** A symbol that only works beside the line of a list, and there is none. */
        NO_LIST,
        /** Chalk that neither crosses the line of a list nor touches it. */
        OFF_THE_LINE,
        /** A sieve without what it lets through. */
        NO_SIEVE,
        /** A circle that rolls along a list and does not say what it does. */
        NO_FUNCTION,
        /** A function needs one answer and one gap, which each bead fills. */
        NO_GAP,
        /** A property was drawn on a list of items, which have none. */
        READS_CREATURES,
        /** This server has no such property. */
        UNKNOWN_PROPERTY,
        /** A Cipher beside a list needs only the gap on its circle. */
        ONLY_GAP,
        /** The line brings many beads to the Anchor, which takes one value. */
        NOT_ROLLED,
        /** A Cipher that acts, where no creature comes to it. */
        NOT_LIVING,
        /** Something stands between a Cipher that acts and the Anchor. */
        ACT_LAST,
        /** A Cipher that acts and leaves nothing open has nothing on its circle. */
        GAPLESS,
        /** A state that harms, for those who signed. */
        HARMS_PEOPLE,
        /** A state that only means something for a player. */
        ONLY_PEOPLE,
        /** What picks things up from the floor needs a circle, which says from where. */
        NO_RING,
        /** What takes blocks out of the ground goes only with a line that puts one kind of item in their place. */
        HARVEST_ALONE,
        /** What turns blocks into others goes with nothing else. */
        TURN_ALONE,
        /** There is no list left here, only one value. */
        ONE_VALUE,
        /** Nobody could tell which one the beads meet first. */
        TWO_AT_ONCE,
        TOO_MANY_STAGES,
        /** A disc without its circle. */
        NO_RIM,
        /** A symbol on the circle of a disc, without a line from the middle to it. */
        NO_RAY,
        /** A ray without a symbol. */
        EMPTY_RAY,
        /** The slices of a disc are eighths of a turn. */
        NOT_AN_EIGHTH,
        /** To part something takes a ray with raw matter and one with its entropy. */
        TWO_RAYS,
        /** Only matter melts. */
        ONLY_MATTER,
        /** What keeps a {@link FallLine} from working. */
        FALL_SIGN,
        TWO_FALLS,
        FALL_AWAY,
        /** In a network only an engine needs somewhere for its heat to go. */
        FALL_IDLE,
        /** What keeps the lines of {@link Luck} from working. */
        LUCK_LINE,
        LUCK_AWAY,
        LUCK_MANY,
        LUCK_TWICE,
        LUCK_LIMIT,
        LUCK_ALONE
    }

    /** @param question what the corner asks, when the symbol on it does not answer that. Otherwise {@code null} */
    public record Trouble(Problem problem, Spot spot, Question question) {
    }

    public NetworkReading {
        errands = List.copyOf(errands);
    }

    /** All of it always acts. */
    public NetworkReading(List<Errand> errands, Optional<Judgement> judgement, Optional<Listing> list, double until, int sight, Trouble trouble) {
        this(errands, judgement, list, until, sight, trouble, Luck.NONE);
    }

    /** True when the drawing is about matter, even if it cannot be read. Then it is nothing for {@link CircleReading}. */
    public boolean speaks() {
        return trouble != null || found();
    }

    public boolean found() {
        return trouble == null && (!errands.isEmpty() || judgement.isPresent() || list.isPresent());
    }

    /** The figure that takes blocks out of the ground. No network does it: somebody starts it, and it ends. */
    public Optional<Errand> harvest() {
        return errands.stream().filter(Errand::harvests).findFirst();
    }

    /** The hexagon that turns blocks into others where they stand. Like a harvest it is started by somebody, and ends. */
    public Optional<Errand> turning() {
        return errands.stream().filter(Errand::turns).findFirst();
    }

    /** The line that says what stands afterwards where some of those blocks stood. */
    public Optional<Errand> filling() {
        return harvest().flatMap(harvest -> errands.stream().filter(errand -> errand != harvest).findFirst());
    }

    public static NetworkReading of(ChalkDrawing drawing) {
        Luck.Found lots = Luck.in(Rebound.in(drawing).rest());
        NetworkReading said = certain(lots.rest());
        if (lots.isEmpty() || !said.found()) {
            return said;
        }
        Luck.Read read = said.errands.isEmpty() || !said.errands.stream().allMatch(Errand::takesChance) ? null : Luck.read(lots, site(lots.rest()));
        Problem problem = read == null ? Problem.LUCK_ALONE : read.problem() == null ? null : Problem.valueOf(read.problem().name());
        return problem == null ? new NetworkReading(said.errands, said.judgement, said.list, said.until, said.sight, null, read.luck())
                : new NetworkReading(List.of(), Optional.empty(), Optional.empty(), said.until, 0, new Trouble(problem, read == null ? lots.spot() : read.spot(), null));
    }

    private static Luck.Site site(ChalkDrawing drawing) {
        List<Stroke.Circle> circles = DrawnFigures.circles(drawing, Spot.CENTER);
        Reader reader = new Reader(FallLine.in(drawing).rest());
        reader.errands(circles.size());
        return new Luck.Site(reader.sides, circles, DrawnFigures.curves(drawing));
    }

    private static NetworkReading certain(ChalkDrawing drawing) {
        FallLine.Found falls = FallLine.in(drawing);
        NetworkReading said = without(falls.rest());
        if (falls.lines().isEmpty() || !said.found()) {
            return said;
        }
        boolean cools = falls.lines().getFirst().sign() == Sign.HEAT && said.errands.stream().anyMatch(errand -> errand.burns() && !errand.drops() || errand.heats());
        return falls.problem().map(problem -> Problem.valueOf(problem.name())).or(() -> cools ? Optional.empty() : Optional.of(Problem.FALL_IDLE))
                .map(problem -> new NetworkReading(List.of(), Optional.empty(), Optional.empty(), said.until, 0, new Trouble(problem, falls.spot(), null))).orElse(said);
    }

    private static NetworkReading without(ChalkDrawing drawing) {
        if (CircleReading.seals(drawing) || CircleReading.chorded(drawing)) {
            return new NetworkReading(List.of(), Optional.empty(), Optional.empty(), 0.0D, 0, null);
        }
        NetworkReading said = read(drawing);
        // Half a list looks like loose symbols to every other reading, which could not tell what comes next.
        return !said.found() && ListingReader.waits(drawing) && !CircleReading.of(drawing).found()
                ? new NetworkReading(List.of(), Optional.empty(), Optional.empty(), said.until, 0, new Trouble(Problem.NO_LIST_RESULT, Spot.CENTER, null)) : said;
    }

    private static NetworkReading read(ChalkDrawing drawing) {
        List<Stroke.Circle> circles = DrawnFigures.circles(drawing, Spot.CENTER);
        double until = circles.isEmpty() ? 0.0D : circles.getFirst().radius();
        if (AlloyDisc.drawn(drawing)) {
            // No network melts anything, but it is read by the same rules.
            try {
                AlloyDisc.read(drawing);
                return new NetworkReading(List.of(), Optional.empty(), Optional.empty(), until, 0, null);
            } catch (Unreadable unreadable) {
                return new NetworkReading(List.of(), Optional.empty(), Optional.empty(), until, 0, unreadable.trouble);
            }
        }
        if (Disc.drawn(drawing)) {
            try {
                return new NetworkReading(List.of(Disc.errand(drawing)), Optional.empty(), Optional.empty(), until, 0, null);
            } catch (Unreadable unreadable) {
                return new NetworkReading(List.of(), Optional.empty(), Optional.empty(), until, 0, unreadable.trouble);
            }
        }
        if (ListingReader.drawn(drawing)) {
            try {
                return new NetworkReading(List.of(), Optional.empty(), Optional.of(new ListingReader(drawing).read()), until, 0, null);
            } catch (Unreadable unreadable) {
                return new NetworkReading(List.of(), Optional.empty(), Optional.empty(), until, 0, unreadable.trouble);
            }
        }
        boolean place = CircleReading.readsPlace(drawing);
        boolean judges = Judgement.drawn(drawing) && drawing.marks().stream()
                .anyMatch(mark -> mark.sign().ofNetwork() || mark.sign() == Sign.SIGNAL || Seal.of(drawing, mark).isPresent());
        if (!judges && drawing.marks().stream().noneMatch(mark -> mark.sign().ofNetwork() && !(place && mark.sign().ofPlace())) || CircleReading.notes(drawing)) {
            return new NetworkReading(List.of(), Optional.empty(), Optional.empty(), until, 0, null);
        }
        try {
            Reader reader = new Reader(drawing);
            if (judges) {
                return new NetworkReading(List.of(), Optional.of(reader.judgement(circles)), Optional.empty(), until, 0, null);
            }
            List<Errand> errands = reader.errands(circles.size());
            return new NetworkReading(errands, Optional.empty(), Optional.empty(), until, reader.sight, null);
        } catch (Unreadable unreadable) {
            return new NetworkReading(List.of(), Optional.empty(), Optional.empty(), until, 0, unreadable.trouble);
        }
    }

    /** The errands, or the judgement, with the spot of each corner. None when the drawing cannot be read. */
    static List<Formula.Clause> clauses(ChalkDrawing said) {
        NetworkReading reading = of(said);
        ChalkDrawing drawing = FallLine.in(Luck.in(Rebound.in(said).rest()).rest()).rest();
        if (!reading.found()) {
            return List.of();
        }
        if (reading.list().isPresent()) {
            ListingReader reader = new ListingReader(drawing);
            reader.read();
            return reader.clauses();
        }
        if (reading.judgement().isPresent()) {
            return List.of(clause(drawing, reading.judgement().get()));
        }
        if (Disc.drawn(drawing)) {
            return List.of(Disc.clause(drawing));
        }
        Reader reader = new Reader(drawing);
        reader.errands(DrawnFigures.circles(drawing, Spot.CENTER).size());
        return reader.clauses;
    }

    /** First the conditions, then what stands between them. */
    private static Formula.Clause clause(ChalkDrawing drawing, Judgement judgement) {
        return new Formula.Clause("network.judge", Stream.concat(
                judgement.conditions().stream().map(condition -> piece(drawing, "condition", condition.circle().center())),
                judgement.outcomes().stream().map(outcome -> piece(drawing, "outcome", outcome.spot()))).toList());
    }

    private static Formula.Piece piece(ChalkDrawing drawing, String question, Spot spot) {
        return new Formula.Piece(question, spot, drawing.markAt(spot, Spot.SAME), Optional.empty());
    }

    /** What a value becomes by a symbol, or empty for a symbol that is no result. */
    static Optional<Result> result(ChalkDrawing drawing, Mark mark) {
        Optional<Seal> seal = Seal.of(drawing, mark);
        if (seal.isPresent()) {
            checkItem(mark);
            return Optional.of(new Result.Named(seal.get()));
        }
        return mark.sign() == Sign.SIGNAL ? Optional.of(new Result.Signal())
                : mark.sign() == Sign.NOTE ? Optional.of(new Result.Note())
                : mark.sign() == Sign.CALL ? Optional.of(new Result.Call()) : Optional.empty();
    }

    static void checkItem(Mark mark) {
        if ((mark.sign() == Sign.MATTER || mark.sign() == Sign.BLOCK) && mark.matter().isBlank()) {
            throw new Unreadable(Problem.NO_ITEM, mark.spot(), null);
        }
    }

    private static final class Reader {
        private final ChalkDrawing drawing;
        private final List<Mark> unread;
        /** Where the outer errands stand, and the smaller ones by the corner that they stand on. */
        private final List<Formula.Clause> clauses = new ArrayList<>();
        private final Map<Spot, Formula.Clause> inners = new HashMap<>();
        /** The sides of each outer errand. */
        private final List<List<Stroke.Line>> sides = new ArrayList<>();
        private int sight;

        private Reader(ChalkDrawing drawing) {
            this.drawing = drawing;
            this.unread = new ArrayList<>(drawing.marks());
        }

        // ---- errands

        private List<Errand> errands(int circles) {
            List<Errand> errands = new ArrayList<>();
            for (DrawnFigures.Figure figure : DrawnFigures.figures(drawing, Spot.CENTER)) {
                if (speaks(figure)) {
                    errands.add(errand(figure, true));
                    sides.add(DrawnFigures.sides(figure));
                }
            }
            for (Stroke.Line line : DrawnFigures.lines(drawing)) {
                if (errands.stream().anyMatch(Errand::stores) && sees(line)) {
                    continue;
                }
                carried(line).ifPresent(errand -> {
                    errands.add(errand);
                    sides.add(List.of(line));
                });
            }
            Answer pace = pace(errands);
            if (circles == 0 && pace instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.HERE) {
                throw new Unreadable(Problem.NO_RING, Spot.CENTER, null);
            }
            if (!unread.isEmpty()) {
                throw new Unreadable(Problem.LOOSE_SIGN, unread.getFirst().spot(), null);
            }
            if (circles > 1) {
                throw new Unreadable(Problem.TOO_MANY_CIRCLES, Spot.CENTER, null);
            }
            if (errands.size() > MAX_ERRANDS) {
                throw new Unreadable(Problem.TOO_MANY_ERRANDS, Spot.CENTER, null);
            }
            long counts = errands.stream().filter(errand -> errand.kind() == Kind.COUNT).count();
            if (counts > 0 && counts < errands.size()) {
                throw new Unreadable(Problem.ALONE, Spot.CENTER, null);
            }
            checkHarvest(errands);
            if (errands.size() > 1 && errands.stream().anyMatch(Errand::turns)) {
                throw new Unreadable(Problem.TURN_ALONE, errands.stream().filter(errand -> !errand.turns()).findFirst().orElse(errands.getLast()).center(), null);
            }
            return pace == null ? errands : errands.stream().map(errand -> paced(errand, pace)).toList();
        }

        private static void checkHarvest(List<Errand> errands) {
            Errand harvest = errands.stream().filter(Errand::harvests).findFirst().orElse(null);
            List<Errand> others = errands.stream().filter(errand -> errand != harvest).toList();
            if (harvest != null && !others.isEmpty() && (others.size() > 1 || !others.getFirst().fills())) {
                throw new Unreadable(Problem.HARVEST_ALONE, others.getLast().center(), null);
            }
        }

        /** What stands in the middle of errands says how fast all of them go. In the middle of a count it is the result. */
        private Answer pace(List<Errand> errands) {
            Mark middle = symbol(Spot.CENTER).filter(unread::contains).orElse(null);
            if (middle == null || errands.isEmpty() || errands.getFirst().kind() == Kind.COUNT) {
                return null;
            }
            Optional<Seal> seal = Seal.of(drawing, middle);
            if (seal.isEmpty() && middle.sign() != Sign.TIME && middle.sign() != Sign.IMPULSE && middle.sign() != Sign.HERE && middle.sign() != Sign.SIGNAL) {
                return null;
            }
            checkItem(middle);
            unread.remove(middle);
            return seal.isPresent() ? new Answer.Named(seal.get()) : new Answer.Symbol(middle);
        }

        private static Errand paced(Errand errand, Answer pace) {
            // The store does nothing by itself, what changes the ground has a corner for its pace, and a block that already is so gains nothing from
            // being told again.
            if (errand.stores() || errand.byHand() || (errand.keepsOrder() || (errand.heats() || errand.shines()) && !errand.at(pace).waits()) && pace instanceof Answer.Symbol || errand.writes() && pace instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.IMPULSE) {
                throw new Unreadable(Problem.NOT_ASKED, Spot.CENTER, null);
            }
            Errand paced = errand.at(pace);
            if (pace instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.HERE
                    && (!paced.gathers() || errand.what().sign() != Sign.ANYTHING && errand.what().sign() != Sign.MATTER || errand.place() != Sign.NETWORK)) {
                // Only items lie on a floor, and the network is where they go.
                throw new Unreadable(Problem.NOT_ASKED, Spot.CENTER, null);
            }
            return paced;
        }

        /** A star is a name, so only a polygon asks questions. */
        private boolean speaks(DrawnFigures.Figure figure) {
            return kind(figure).isPresent()
                    && corners(figure).stream().anyMatch(corner -> symbol(corner).isPresent() || inner(corner).isPresent());
        }

        private static Optional<Kind> kind(DrawnFigures.Figure figure) {
            for (Kind kind : Kind.values()) {
                if (figure.step() == 1 && kind != Kind.PART && kind.questions().size() == figure.corners()) {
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

        private Optional<Mark> symbol(Spot spot) {
            return drawing.markAt(spot, Spot.SAME);
        }

        /** The largest pentagon with symbols that has a corner of another figure as its middle. */
        private Optional<DrawnFigures.Figure> inner(Spot corner) {
            return DrawnFigures.figures(drawing, corner).stream()
                    .filter(figure -> kind(figure).filter(kind -> kind == Kind.COUNT).isPresent())
                    .filter(figure -> figure.radius() < corner.distanceTo(Spot.CENTER) - Spot.SAME)
                    .filter(figure -> corners(figure).stream().anyMatch(spot -> symbol(spot).isPresent()))
                    .findFirst();
        }

        private Errand errand(DrawnFigures.Figure figure, boolean outer) {
            Kind kind = kind(figure).orElseThrow();
            List<Spot> corners = corners(figure);
            Question first = kind.questions().getFirst();
            // A name may have the symbol of an item too, and it starts nothing.
            List<Spot> starts = corners.stream()
                    .filter(corner -> symbol(corner).filter(mark -> starts(kind, mark.sign()) && Seal.of(drawing, mark).isEmpty()).isPresent())
                    .toList();
            if (starts.isEmpty()) {
                // Blocks are a place, but where nothing else says what, they are what is taken.
                starts = corners.stream().filter(corner -> symbol(corner).filter(mark -> named(kind, mark.sign())).isPresent()).toList();
            }
            if (kind == Kind.MAKE && starts.size() == 2) {
                // Two corners of a hexagon can hold an item: what comes out, and three corners later what goes in.
                starts = List.of(made(corners, starts));
            }
            if (starts.size() != 1) {
                throw new Unreadable(starts.isEmpty() ? Problem.NO_START : Problem.TWO_STARTS,
                        starts.isEmpty() ? corners.getFirst() : starts.get(1), null);
            }
            Collections.rotate(corners, -corners.indexOf(starts.getFirst()));
            List<Answer> answers = new ArrayList<>();
            for (int i = 0; i < corners.size(); i++) {
                answers.add(answer(kind, kind.questions().get(i), corners.get(i)));
            }
            Errand errand = new Errand(kind, figure.center(), answers, kind == Kind.COUNT && outer ? result() : null,
                    new Answer.Usual(), DrawnFigures.color(drawing, figure));
            check(errand, corners);
            // A smaller count looks where the errand around it does.
            require(errand, corners, errand.where(), outer || errand.block().isEmpty());
            Formula.Clause clause = clause(kind, corners);
            if (outer) {
                clauses.add(clause);
            } else {
                inners.put(figure.center(), clause);
            }
            return errand;
        }

        private Formula.Clause clause(Kind kind, List<Spot> corners) {
            String about = null;
            List<Formula.Piece> pieces = new ArrayList<>();
            if (kind == Kind.STOCK && symbol(corners.getFirst()).filter(mark -> mark.sign() == Sign.HEAT).isPresent()) {
                about = "network.heat";
            } else if (kind == Kind.STOCK && symbol(corners.getFirst()).filter(mark -> mark.sign() == Sign.ORDER).isPresent()) {
                about = "network.order";
            } else if (kind == Kind.CARRY && symbol(corners.get(1)).filter(mark -> mark.sign() == Sign.GAZE).isPresent()) {
                about = "network.beam";
            }
            for (int i = 0; i < corners.size(); i++) {
                Spot corner = corners.get(i);
                pieces.add(Formula.Piece.of(kind.questions().get(i), corner, symbol(corner),
                        inners.entrySet().stream().filter(entry -> entry.getKey().same(corner)).map(Map.Entry::getValue).findFirst()));
            }
            // What a hexagon is made of may be blocks, and then it is told in another way.
            boolean turns = kind == Kind.MAKE && symbol(corners.get(kind.questions().indexOf(Question.FROM))).filter(mark -> mark.sign() == Sign.BLOCK).isPresent();
            boolean burns = kind == Kind.MAKE && symbol(corners.getFirst()).filter(mark -> mark.sign() == Sign.SPARK).isPresent();
            boolean condenses = kind == Kind.MAKE && !burns && symbol(corners.get(kind.questions().indexOf(Question.FROM))).filter(mark -> mark.sign() == Sign.SPARK).isPresent();
            return about != null ? new Formula.Clause(about, pieces) : condenses ? new Formula.Clause("network.condense", pieces) : burns ? new Formula.Clause(turns ? "network.height" : "network.engine", pieces) : turns ? new Formula.Clause("network.turn", pieces) : Formula.Clause.of("network", kind, pieces);
        }

        /** What comes out and what goes in are opposite corners. The place is two corners after what comes out. */
        private Spot made(List<Spot> corners, List<Spot> starts) {
            int one = corners.indexOf(starts.get(0));
            int other = corners.indexOf(starts.get(1));
            if (other - one != 3) {
                throw new Unreadable(Problem.TWO_STARTS, starts.get(1), null);
            }
            // Energy comes out, unless the other corner has a place as in a recipe.
            boolean energy = symbol(starts.get(0)).filter(mark -> mark.sign() == Sign.SPARK).isPresent();
            if (energy != symbol(starts.get(1)).filter(mark -> mark.sign() == Sign.SPARK).isPresent()) {
                int matter = energy ? other : one;
                boolean condenses = symbol(corners.get((matter + 2) % 6)).filter(mark -> mark.sign() == Sign.HERE).isPresent();
                return energy == condenses ? starts.get(1) : starts.get(0);
            }
            boolean placeAfterOne = symbol(corners.get((one + 2) % 6)).filter(mark -> mark.sign() == Sign.HERE || mark.sign() == Sign.BLOCK).isPresent();
            boolean placeAfterOther = symbol(corners.get((other + 2) % 6)).filter(mark -> mark.sign() == Sign.HERE || mark.sign() == Sign.BLOCK).isPresent();
            if (placeAfterOne == placeAfterOther) {
                throw new Unreadable(Problem.NO_PLACE, starts.get(1), null);
            }
            return placeAfterOne ? starts.get(0) : starts.get(1);
        }

        /** Beside the square of a center, a line from everything to a gaze says how far another center may be. */
        private boolean sees(Stroke.Line line) {
            Mark from = symbol(line.from()).filter(unread::contains).orElse(null);
            Mark to = symbol(line.to()).filter(unread::contains).orElse(null);
            if (from == null || to == null || (from.sign() == Sign.GAZE) == (to.sign() == Sign.GAZE)) {
                return false;
            }
            Mark gaze = from.sign() == Sign.GAZE ? from : to;
            Mark what = gaze == from ? to : from;
            if (what.sign() != Sign.ANYTHING) {
                return false;
            }
            if (sight > 0 || what.dots() > 0) {
                throw new Unreadable(Problem.NOT_ASKED, sight > 0 ? gaze.spot() : what.spot(), null);
            }
            sight = gaze.dots() > 0 ? gaze.dots() : Errand.USUAL_DOTS;
            unread.remove(gaze);
            unread.remove(what);
            return true;
        }

        /** A line that is not the side of a figure, with one end that says what and one that says where. */
        private Optional<Errand> carried(Stroke.Line line) {
            Mark from = symbol(line.from()).filter(unread::contains).orElse(null);
            Mark to = symbol(line.to()).filter(unread::contains).orElse(null);
            if (from == null || to == null) {
                return Optional.empty();
            }
            boolean first = starts(Kind.CARRY, from.sign());
            boolean second = starts(Kind.CARRY, to.sign());
            if (!first && !second) {
                first = named(Kind.CARRY, from.sign());
                second = named(Kind.CARRY, to.sign());
            }
            if (first == second) {
                throw new Unreadable(first ? Problem.TWO_STARTS : Problem.NO_START, to.spot(), null);
            }
            Mark what = first ? from : to;
            Mark where = what == from ? to : from;
            Errand errand = new Errand(Kind.CARRY, line.from().toward(line.to(), 0.5D),
                    List.of(answer(Kind.CARRY, Question.WHAT, what.spot()), answer(Kind.CARRY, Question.WHERE_TO, where.spot())), null,
                    new Answer.Usual(), DrawnFigures.color(drawing, line));
            check(errand, List.of(what.spot(), where.spot()));
            clauses.add(clause(Kind.CARRY, List.of(what.spot(), where.spot())));
            return Optional.of(errand);
        }

        /** What a figure can be about. Redstone and the work of a block have no second ring, because elsewhere they are results. */
        private static boolean starts(Kind kind, Sign sign) {
            return switch (sign) {
                case SIGNAL -> true;
                case HEAT -> kind == Kind.STOCK || kind == Kind.COUNT;
                case WORKING -> kind == Kind.CARRY || kind == Kind.MOVE;
                // A place is kept in order, or asked how much it is.
                case ORDER -> kind == Kind.STOCK || sign.starts();
                default -> sign.starts();
            };
        }

        /** Blocks that are taken from where they stand. */
        private static boolean named(Kind kind, Sign sign) {
            return sign == Sign.BLOCK && (kind == Kind.CARRY || kind == Kind.MOVE);
        }

        private Answer answer(Kind kind, Question question, Spot corner) {
            Mark mark = symbol(corner).orElse(null);
            boolean amount = asksForAmount(kind, question);
            if (mark == null) {
                Optional<DrawnFigures.Figure> inner = inner(corner);
                if (inner.isEmpty()) {
                    return new Answer.Usual();
                }
                if (!amount) {
                    throw new Unreadable(Problem.WRONG_SIGN, corner, question);
                }
                return new Answer.Inner(errand(inner.get(), false));
            }
            Optional<Seal> seal = Seal.of(drawing, mark);
            if (seal.isPresent() ? !amount : !answers(kind, question, mark.sign())) {
                throw new Unreadable(Problem.WRONG_SIGN, corner, question);
            }
            checkItem(mark);
            unread.remove(mark);
            return seal.isPresent() ? new Answer.Named(seal.get()) : new Answer.Symbol(mark);
        }

        /** A value from elsewhere can stand for these. */
        private static boolean asksForAmount(Kind kind, Question question) {
            return question == Question.HOW_MANY || question == Question.AT_ONCE || kind == Kind.MAKE && question == Question.UNTIL;
        }

        private static boolean answers(Kind kind, Question question, Sign sign) {
            return switch (question) {
                case WHAT -> named(kind, sign) || starts(kind, sign) && (sign.group() != Sign.Group.WHO && sign.group() != Sign.Group.SKY
                        // Who is there and what the sky does can only be counted.
                        || kind == Kind.STOCK && sign == Sign.ORDER || kind == Kind.COUNT && sign != Sign.SELF && sign != Sign.ORE);
                case MADE -> sign == Sign.MATTER || sign == Sign.SPARK;
                case FROM -> sign == Sign.SPARK || sign == Sign.MATTER || sign == Sign.BLOCK || sign == Sign.REMAINDER;
                case WHERE_TO, WHERE -> sign.group() == Sign.Group.SITE && sign != Sign.CHAMBER || kind == Kind.CARRY && sign == Sign.GAZE;
                case HOW_MANY, AT_ONCE, OF_EACH, UNTIL -> sign == Sign.AMOUNT || sign == Sign.COUNT || sign == Sign.FULL;
                case HOW_OFTEN -> sign == Sign.TIME || sign == Sign.AMOUNT;
                case MEASURE -> sign == Sign.COUNT || sign == Sign.FULL || sign == Sign.WORKING || sign == Sign.ENTROPY;
                case TIMES -> sign == Sign.AMOUNT;
                case ORDER -> sign == Sign.ENTROPY;
            };
        }

        private static void check(Errand errand, List<Spot> corners) {
            // Dots on a corner that says what have nothing to count.
            errand.answers().forEach(answer -> {
                if (answer instanceof Answer.Symbol symbol && symbol.mark().sign().group() == Sign.Group.MATTER && symbol.mark().dots() > 0) {
                    throw new Unreadable(Problem.NOT_ASKED, symbol.mark().spot(), null);
                }
            });
            // An Anchor only speaks to, and hears, what touches it.
            require(errand, corners, errand.where(), errand.what().sign() != Sign.SIGNAL || errand.block().isEmpty());
            switch (errand.kind()) {
                case CARRY, MOVE -> {
                    // Only energy leaves as a beam.
                    require(errand, corners, Question.WHERE_TO, errand.place() != Sign.GAZE || errand.shines());
                    if (errand.harvests() && errand.kind() == Kind.MOVE) {
                        // Its dots are a pace, which has nothing to do with stacks, and it does not wait for a value.
                        require(errand, corners, Question.HOW_MANY, errand.answer(Question.HOW_MANY) instanceof Answer.Usual
                                || errand.answer(Question.HOW_MANY) instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.AMOUNT);
                    }
                    if (errand.writes()) {
                        require(errand, corners, Question.WHERE_TO, errand.place() == Sign.HERE);
                        if (errand.kind() == Kind.MOVE) {
                            require(errand, corners, Question.HOW_MANY, errand.amount(Question.HOW_MANY).unit() == Errand.Unit.EIGHTHS_OF_A_STACK);
                        }
                    }
                }
                case STOCK -> {
                    require(errand, corners, Question.WHAT, errand.what().sign() != Sign.SIGNAL);
                    if (errand.stores()) {
                        // The store takes everything, so it has no number to keep.
                        require(errand, corners, Question.WHERE, errand.place() == Sign.NETWORK);
                        leaveEmpty(errand, corners, Question.HOW_MANY);
                        leaveEmpty(errand, corners, Question.HOW_OFTEN);
                    } else {
                        require(errand, corners, Question.WHERE, errand.place() == Sign.HERE);
                    }
                    if (errand.heats() || errand.keepsOrder()) {
                        leaveEmpty(errand, corners, Question.HOW_OFTEN);
                    }
                    if (errand.keepsOrder()) {
                        require(errand, corners, Question.WHERE, errand.block().isEmpty());
                    }
                }
                case COUNT -> {
                    if (errand.what().sign() == Sign.SIGNAL) {
                        // Redstone goes from 0 to 15 anyway, so there is no goal to say.
                        require(errand, corners, Question.MEASURE, errand.measure() == Sign.COUNT);
                        require(errand, corners, Question.WHERE, errand.place() == Sign.HERE);
                        leaveEmpty(errand, corners, Question.UNTIL);
                    }
                    if (errand.measure() == Sign.WORKING) {
                        require(errand, corners, Question.WHAT, errand.what().sign() == Sign.ANYTHING);
                        require(errand, corners, Question.WHERE, errand.place() == Sign.HERE);
                    }
                    if (errand.measure() == Sign.ENTROPY) {
                        // Only things that are many kinds can be mixed.
                        require(errand, corners, Question.WHAT, errand.what().sign() == Sign.ANYTHING || errand.what().sign() == Sign.MATTER);
                    }
                    if (errand.ofLiving() || errand.readsPlace()) {
                        require(errand, corners, Question.MEASURE, errand.measure() == Sign.COUNT);
                        require(errand, corners, Question.WHERE, errand.block().isEmpty() && (errand.ofLiving() || errand.place() == Sign.HERE));
                        require(errand, corners, Question.UNTIL, errand.amount(Question.UNTIL).unit() == Errand.Unit.EIGHTHS_OF_A_STACK);
                    }
                    if (errand.readsPlace()) {
                        leaveEmpty(errand, corners, Question.UNTIL);
                    }
                    if (errand.answer(Question.MEASURE) instanceof Answer.Symbol symbol && symbol.mark().dots() > 0) {
                        throw new Unreadable(Problem.NOT_ASKED, symbol.mark().spot(), null);
                    }
                    if (errand.measure() != Sign.COUNT) {
                        leaveEmpty(errand, corners, Question.UNTIL);
                    }
                }
                case PART -> {
                }
                case MAKE -> {
                    if (errand.what().group()) {
                        // A recipe has one outcome, and a group has many.
                        throw new Unreadable(Problem.WRONG_SIGN, corners.getFirst(), Question.MADE);
                    }
                    require(errand, corners, Question.WHERE, errand.place() == Sign.HERE);
                    Sign from = errand.from().map(Mark::sign).orElse(null);
                    if (errand.burns()) {
                        // Nothing burns or falls by chance, so it has to be named. The cold is what touches the drawing.
                        require(errand, corners, Question.FROM, from == Sign.MATTER || from == Sign.REMAINDER || from == Sign.BLOCK);
                        require(errand, corners, Question.WHERE, errand.block().isEmpty());
                        leaveEmpty(errand, corners, Question.OF_EACH);
                        return;
                    }
                    if (errand.condenses()) {
                        require(errand, corners, Question.WHERE, errand.block().isEmpty());
                        leaveEmpty(errand, corners, Question.AT_ONCE);
                        leaveEmpty(errand, corners, Question.OF_EACH);
                        return;
                    }
                    require(errand, corners, Question.FROM, from != Sign.REMAINDER);
                    if (errand.answer(Question.FROM) instanceof Answer.Usual || errand.turns()) {
                        leaveEmpty(errand, corners, Question.OF_EACH);
                    }
                    if (errand.turns()) {
                        // It goes on to the last block in sight, and its dots are a pace, as in a harvest.
                        leaveEmpty(errand, corners, Question.UNTIL);
                        require(errand, corners, Question.AT_ONCE, errand.answer(Question.AT_ONCE) instanceof Answer.Usual
                                || errand.answer(Question.AT_ONCE) instanceof Answer.Symbol symbol && symbol.mark().sign() == Sign.AMOUNT);
                    }
                }
            }
        }

        private static void require(Errand errand, List<Spot> corners, Question question, boolean right) {
            if (!right) {
                throw new Unreadable(Problem.WRONG_SIGN, corners.get(errand.kind().questions().indexOf(question)), question);
            }
        }

        private static void leaveEmpty(Errand errand, List<Spot> corners, Question question) {
            if (!(errand.answer(question) instanceof Answer.Usual)) {
                throw new Unreadable(Problem.NOT_ASKED, corners.get(errand.kind().questions().indexOf(question)), null);
            }
        }

        private Result result() {
            Mark middle = symbol(Spot.CENTER).orElseThrow(() -> new Unreadable(Problem.NO_RESULT, Spot.CENTER, null));
            Result result = NetworkReading.result(drawing, middle).orElseThrow(() -> new Unreadable(Problem.NO_RESULT, Spot.CENTER, null));
            unread.remove(middle);
            return result;
        }

        // ---- judgement

        private Judgement judgement(List<Stroke.Circle> around) {
            if (around.size() > 1) {
                throw new Unreadable(Problem.TOO_MANY_CIRCLES, Spot.CENTER, null);
            }
            List<Judgement.Condition> conditions = Judgement.circles(drawing).stream()
                    .map(circle -> new Judgement.Condition(circle, source(circle.center()))).toList();
            if (conditions.size() > Judgement.MAX_CONDITIONS) {
                throw new Unreadable(Problem.TOO_MANY_CONDITIONS, conditions.getLast().circle().center(), null);
            }
            List<Judgement.Outcome> outcomes = new ArrayList<>();
            for (Mark mark : List.copyOf(unread)) {
                Result result = NetworkReading.result(drawing, mark).orElseThrow(() -> new Unreadable(Problem.LOOSE_SIGN, mark.spot(), null));
                outcomes.add(new Judgement.Outcome(result, mark.spot(), inside(conditions, around, mark.spot())));
            }
            if (outcomes.isEmpty()) {
                throw new Unreadable(Problem.NO_RESULT, Spot.CENTER, null);
            }
            return new Judgement(conditions, outcomes);
        }

        private Judgement.Source source(Spot middle) {
            Mark mark = symbol(middle).orElse(null);
            if (mark == null) {
                return new Judgement.Source.Wire();
            }
            Optional<Seal> seal = Seal.of(drawing, mark);
            if (seal.isEmpty() && mark.sign().group() != Sign.Group.MATTER) {
                throw new Unreadable(Problem.WRONG_SIGN, middle, Question.WHAT);
            }
            checkItem(mark);
            unread.remove(mark);
            return seal.isPresent() ? new Judgement.Source.Named(seal.get()) : new Judgement.Source.Stored(mark, mark.dots());
        }

        private static List<Boolean> inside(List<Judgement.Condition> conditions, List<Stroke.Circle> around, Spot spot) {
            List<Boolean> inside = new ArrayList<>();
            for (Judgement.Condition condition : conditions) {
                if (condition.circle().distanceTo(spot) < EDGE) {
                    throw new Unreadable(Problem.ON_THE_EDGE, spot, null);
                }
                inside.add(spot.distanceTo(condition.circle().center()) < condition.circle().radius());
            }
            if (!inside.contains(true) && (around.isEmpty() || spot.distanceTo(Spot.CENTER) > around.getFirst().radius() - EDGE)) {
                throw new Unreadable(Problem.NO_OUTSIDE, spot, null);
            }
            return inside;
        }
    }

    static final class Unreadable extends RuntimeException {
        private final transient Trouble trouble;

        Unreadable(Problem problem, Spot spot, Question question) {
            super(null, null, false, false);
            trouble = new Trouble(problem, spot, question);
        }
    }
}
