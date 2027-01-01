package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * When the figures of a drawing act, as straight lines with the symbol of Luck on both ends say it. A line that touches one
 * figure, or the circle around all of them, is a chance: the fewer dots out of the more. A line across two figures chooses one
 * of them, and the dots on each end are the weight of the figure on that side. Reading it draws no lots: only what acts does.
 *
 * @param chances each of them has to come out
 * @param choices each of them lets only one of its two figures act
 */
public record Luck(List<Chance> chances, List<Choice> choices) {
    /** All of it always acts. */
    public static final Luck NONE = new Luck(List.of(), List.of());

    /** How near a line has to come to the chalk that it touches, in blocks. */
    private static final double TOUCHES = 0.1D;
    /** Two figures that are nearer to each other than this along a line have no sides. */
    private static final double SIDES = 0.02D;
    /** Symbols that are nearer than this seem to touch. */
    private static final double CLEAR = 2.0D;
    /** How far an end stays from the other strokes, where there is room for that. */
    private static final double APART = 0.75D;
    private static final int LONGEST = 7;
    /** Then every chance is a number that can be told. */
    public static final int MOST_LINES = 6;
    private static final int PART_OF = 1_000_000_000;
    /** Where the window may put a line, the best first: short, and near the Anchor. */
    private static final List<Spot> SPOTS = spots();
    private static final List<Place> PLACES = places();
    private static final int MOST_ROOMS = 512;
    /** The places that were found lately. */
    private static final Map<Room, Optional<Stroke.Line>> ROOMS = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Room, Optional<Stroke.Line>> eldest) {
            return size() > MOST_ROOMS;
        }
    };

    /** @param from the number of the spot @param to that of the other end */
    private record Place(int from, int to, Stroke.Line line) {
    }

    /**
     * @param figures the numbers of those that it is for, all at once, or none for the whole circle
     * @param times   never more than {@code of}
     */
    public record Chance(List<Integer> figures, int times, int of) {
        public Chance {
            figures = List.copyOf(figures);
        }
    }

    /** One of two figures, the one with the smaller number first. */
    public record Choice(int one, int weight, int other, int otherWeight) {
        private static Choice of(int one, int weight, int other, int otherWeight) {
            return one < other ? new Choice(one, weight, other, otherWeight) : new Choice(other, otherWeight, one, weight);
        }
    }

    /** So many times in so many, without a common divisor. */
    public record Odds(long times, long of) {
        private static final Odds ALWAYS = new Odds(1L, 1L);

        private Odds and(long more, long outOf) {
            long up = times * more;
            long down = of * outOf;
            long common = common(up, down);
            return new Odds(up / common, down / common);
        }

        public double value() {
            return (double) times / of;
        }

        private static long common(long one, long other) {
            return other == 0L ? one : common(other, one % other);
        }
    }

    /** @param figures one bit for each figure that acts */
    public record Outcome(int figures, double odds) {
        public boolean has(int figure) {
            return (figures & 1 << figure) != 0;
        }
    }

    /** What keeps a line from working. */
    public enum Problem {
        /** The symbol without a line that has it on both ends. */
        LUCK_LINE,
        /** It touches no figure that says something, and no circle around the Anchor. */
        LUCK_AWAY,
        /** It touches more than two figures, or nobody could tell on which side each one is. */
        LUCK_MANY,
        /** Two lines choose between the same figures. */
        LUCK_TWICE,
        /** More lines than {@link #MOST_LINES}. */
        LUCK_LIMIT,
        /** Nothing here takes a chance. */
        LUCK_ALONE
    }

    /** A line on the floor. */
    public record Line(Spot from, int fromDots, Spot to, int toDots) {
        private Stroke.Line stroke() {
            return new Stroke.Line(from, to, false);
        }

        private Line dotted(int first, int second) {
            return new Line(from, first, to, second);
        }
    }

    /** @param loose the first symbol that is on no such line @param rest the drawing without all of that */
    public record Found(List<Line> lines, Optional<Mark> loose, ChalkDrawing rest) {
        public boolean isEmpty() {
            return lines.isEmpty() && loose.isEmpty();
        }

        Spot spot() {
            return lines.isEmpty() ? loose.map(Mark::spot).orElse(Spot.CENTER) : lines.getLast().from();
        }
    }

    /** What a line can touch. @param figures the sides of each one that says something, in the order in which they are read */
    record Site(List<List<Stroke.Line>> figures, List<Stroke.Circle> circles, List<Curve> curves) {
    }

    /** @param problem {@code null} when all of it can be read */
    record Read(Luck luck, Problem problem, Spot spot) {
        private static Read wrong(Problem problem, Spot spot) {
            return new Read(NONE, problem, spot);
        }
    }

    public Luck {
        chances = chances.stream().sorted(Comparator.comparing((Chance chance) -> chance.figures().toString()).thenComparingInt(Chance::of).thenComparingInt(Chance::times)).toList();
        choices = choices.stream().sorted(Comparator.comparingInt(Choice::one).thenComparingInt(Choice::other)).toList();
    }

    // ---- on the floor

    public static Found in(ChalkDrawing drawing) {
        List<Line> found = new ArrayList<>();
        if (drawing.marks().stream().noneMatch(mark -> mark.sign() == Sign.LUCK)) {
            return new Found(found, Optional.empty(), drawing);
        }
        List<Stroke> strokes = new ArrayList<>(drawing.strokes());
        List<Mark> marks = new ArrayList<>(drawing.marks());
        for (Stroke.Line line : DrawnFigures.lines(drawing)) {
            Mark from = drawing.markAt(line.from(), Spot.SAME).filter(mark -> mark.sign() == Sign.LUCK).orElse(null);
            Mark to = drawing.markAt(line.to(), Spot.SAME).filter(mark -> mark.sign() == Sign.LUCK).orElse(null);
            if (from == null || to == null || !marks.contains(from) || !marks.contains(to)) {
                continue;
            }
            found.add(new Line(from.spot(), Math.max(1, from.dots()), to.spot(), Math.max(1, to.dots())));
            strokes.removeIf(stroke -> stroke instanceof Stroke.Line piece && !piece.guide() && line.aligned(piece) && line.holds(line.share(piece.from())) && line.holds(line.share(piece.to())));
            marks.remove(from);
            marks.remove(to);
        }
        Optional<Mark> loose = marks.stream().filter(mark -> mark.sign() == Sign.LUCK).findFirst();
        marks.removeIf(mark -> mark.sign() == Sign.LUCK);
        return new Found(List.copyOf(found), loose, new ChalkDrawing(strokes, marks));
    }

    /** The figures that a line touches, in the order from one end to the other, or {@code null} when that is not clear. */
    private static List<Integer> touched(Stroke.Line line, Site site) {
        record Met(int figure, double where) {
        }
        List<Met> met = new ArrayList<>();
        for (int i = 0; i < site.figures.size(); i++) {
            List<Double> shares = new ArrayList<>();
            for (Stroke.Line side : site.figures.get(i)) {
                Stroke.crossings(line, side).forEach(spot -> shares.add(line.share(spot)));
                if (side.distanceTo(line.from()) <= TOUCHES) {
                    shares.add(0.0D);
                }
                if (side.distanceTo(line.to()) <= TOUCHES) {
                    shares.add(1.0D);
                }
            }
            if (!shares.isEmpty()) {
                met.add(new Met(i, shares.stream().mapToDouble(Double::doubleValue).average().orElseThrow()));
            }
        }
        met.sort(Comparator.comparingDouble(Met::where));
        return met.size() > 2 || met.size() == 2 && met.get(1).where() - met.get(0).where() < SIDES ? null : met.stream().map(Met::figure).toList();
    }

    private static boolean touchesCircle(Stroke.Line line, Site site) {
        double near = line.distanceTo(Spot.CENTER);
        double far = Math.max(line.from().distanceTo(Spot.CENTER), line.to().distanceTo(Spot.CENTER));
        return site.circles.stream().anyMatch(circle -> near <= circle.radius() + TOUCHES && far >= circle.radius() - TOUCHES)
                || site.curves.stream().map(Curve::trace).anyMatch(curve -> curve.distanceTo(line.from()) <= TOUCHES || curve.distanceTo(line.to()) <= TOUCHES || !curve.crossings(line).isEmpty());
    }

    static Read read(Found found, Site site) {
        if (found.loose.isPresent()) {
            return Read.wrong(Problem.LUCK_LINE, found.loose.get().spot());
        }
        if (found.lines.size() > MOST_LINES) {
            return Read.wrong(Problem.LUCK_LIMIT, found.spot());
        }
        List<Chance> chances = new ArrayList<>();
        List<Choice> choices = new ArrayList<>();
        int[] groups = IntStream.range(0, site.figures.size()).toArray();
        for (Line line : found.lines) {
            List<Integer> touched = touched(line.stroke(), site);
            if (touched == null) {
                return Read.wrong(Problem.LUCK_MANY, line.from);
            }
            if (touched.size() == 2) {
                int one = groups[touched.get(0)];
                int other = groups[touched.get(1)];
                if (one == other) {
                    return Read.wrong(Problem.LUCK_TWICE, line.from);
                }
                IntStream.range(0, groups.length).filter(i -> groups[i] == other).forEach(i -> groups[i] = one);
                choices.add(Choice.of(touched.get(0), line.fromDots, touched.get(1), line.toDots));
                continue;
            }
            if (touched.isEmpty() && !touchesCircle(line.stroke(), site)) {
                return Read.wrong(Problem.LUCK_AWAY, line.from);
            }
            chances.add(new Chance(touched, Math.min(line.fromDots, line.toDots), Math.max(line.fromDots, line.toDots)));
        }
        return new Read(new Luck(chances, choices).among(site.figures.size()), null, null);
    }

    /** A chance of the only figure is one of the whole circle. */
    Luck among(int figures) {
        return figures != 1 || chances.stream().allMatch(chance -> chance.figures.isEmpty()) ? this
                : new Luck(chances.stream().map(chance -> new Chance(List.of(), chance.times, chance.of)).toList(), choices);
    }

    /** With those of a Cipher, whose figures come after the ones of this drawing. */
    Luck then(Luck called, int own, int more) {
        if (called.equals(NONE)) {
            return this;
        }
        List<Chance> all = new ArrayList<>(chances);
        called.chances.forEach(chance -> all.add(new Chance((chance.figures.isEmpty() ? IntStream.range(0, more).boxed() : chance.figures.stream()).map(figure -> figure + own).toList(), chance.times, chance.of)));
        List<Choice> both = new ArrayList<>(choices);
        called.choices.forEach(choice -> both.add(new Choice(choice.one + own, choice.weight, choice.other + own, choice.otherWeight)));
        return new Luck(all, both);
    }

    // ---- drawing it

    /**
     * A drawing with these lines, each where it has room and touches only what it is about.
     *
     * @param before lines that stood there, which stay in their places when they are about the same
     */
    static ChalkDrawing over(ChalkDrawing drawing, Luck luck, Site site, List<Line> before) {
        ChalkDrawing next = drawing;
        List<Line> old = new ArrayList<>(before);
        for (Chance chance : luck.chances) {
            List<Integer> about = chance.figures.isEmpty() && site.figures.size() == 1 ? List.of(0) : chance.figures;
            next = with(next, site, old, about, chance.times, chance.of);
        }
        for (Choice choice : luck.choices) {
            next = with(next, site, old, List.of(choice.one, choice.other), choice.weight, choice.otherWeight);
        }
        return next;
    }

    private static ChalkDrawing with(ChalkDrawing drawing, Site site, List<Line> old, List<Integer> about, int first, int second) {
        for (Line line : old) {
            Line same = turned(line.stroke(), site, about, first, second);
            if (same == null && site.figures.size() == 1) {
                same = turned(line.stroke(), site, List.of(), first, second);
            }
            if (same != null) {
                old.remove(line);
                return drawn(drawing, about.size() < 2 && line.fromDots > line.toDots ? same.dotted(second, first) : same);
            }
        }
        // Then the reading says something else, and nobody is offered it.
        return room(new Room(drawing.strokes(), drawing.marks().stream().map(Mark::spot).toList(), site, List.copyOf(about)))
                .map(line -> drawn(drawing, turned(line, site, about, first, second))).orElse(drawing);
    }

    /** What decides where a line has room. Which symbols stand there does not matter. */
    private record Room(List<Stroke> strokes, List<Spot> marks, Site site, List<Integer> about) {
    }

    /** The window asks for hundreds of drawings at once, and most of them only differ in their symbols. */
    private static Optional<Stroke.Line> room(Room room) {
        synchronized (ROOMS) {
            Optional<Stroke.Line> known = ROOMS.get(room);
            if (known != null) {
                return known;
            }
        }
        Optional<Stroke.Line> found = search(room);
        synchronized (ROOMS) {
            ROOMS.put(room, found);
        }
        return found;
    }

    private static Optional<Stroke.Line> search(Room room) {
        for (double apart : new double[]{APART, 0.0D}) {
            boolean[] free = new boolean[SPOTS.size()];
            for (int i = 0; i < free.length; i++) {
                free[i] = isFree(room, SPOTS.get(i), apart);
            }
            for (Place place : PLACES) {
                Stroke.Line line = place.line;
                if (free[place.from] && free[place.to] && room.marks.stream().allMatch(mark -> line.distanceTo(mark) >= 1.0D)
                        && room.strokes.stream().noneMatch(stroke -> stroke instanceof Stroke.Line other && line.aligned(other))
                        && turned(line, room.site, room.about, 1, 1) != null) {
                    return Optional.of(line);
                }
            }
        }
        return Optional.empty();
    }

    private static List<Spot> spots() {
        List<Spot> spots = new ArrayList<>();
        for (int x = -ChalkDrawing.UNITS; x <= ChalkDrawing.UNITS; x++) {
            for (int z = -ChalkDrawing.UNITS; z <= ChalkDrawing.UNITS; z++) {
                if (new Spot(x, z).distanceTo(Spot.CENTER) >= CLEAR - Spot.SAME) {
                    spots.add(new Spot(x, z));
                }
            }
        }
        return List.copyOf(spots);
    }

    private static List<Place> places() {
        List<Place> lines = new ArrayList<>();
        for (int i = 0; i < SPOTS.size(); i++) {
            for (int j = i + 1; j < SPOTS.size(); j++) {
                double length = SPOTS.get(i).distanceTo(SPOTS.get(j));
                if (length >= CLEAR + 1.0D - Spot.SAME && length <= LONGEST) {
                    lines.add(new Place(i, j, new Stroke.Line(SPOTS.get(i), SPOTS.get(j), false)));
                }
            }
        }
        lines.sort(Comparator.comparingDouble(place -> place.line.length() + (place.line.from().distanceTo(Spot.CENTER) + place.line.to().distanceTo(Spot.CENTER)) / 4.0D));
        return List.copyOf(lines);
    }

    private static boolean isFree(Room room, Spot spot, double apart) {
        return room.marks.stream().allMatch(mark -> mark.distanceTo(spot) >= CLEAR - Spot.SAME) && room.strokes.stream().allMatch(stroke -> stroke.guide() || stroke.distanceTo(spot) >= apart);
    }

    /** The line with its dots, the way around that it says this, or {@code null} when it is about something else. */
    private static Line turned(Stroke.Line line, Site site, List<Integer> about, int first, int second) {
        List<Integer> touched = touched(line, site);
        if (touched == null || touched.size() != about.size() || !touched.containsAll(about) || about.isEmpty() && !touchesCircle(line, site)) {
            return null;
        }
        return touched.equals(about) ? new Line(line.from(), first, line.to(), second) : new Line(line.from(), second, line.to(), first);
    }

    private static ChalkDrawing drawn(ChalkDrawing drawing, Line line) {
        return drawing.line(line.from, line.to, false).drawing().mark(new Mark(line.from, Sign.LUCK, line.fromDots)).drawing().mark(new Mark(line.to, Sign.LUCK, line.toDots)).drawing();
    }

    // ---- as a function

    /** The chance of the whole circle, when a single line says it. */
    public Optional<Chance> whole() {
        List<Chance> all = chances.stream().filter(chance -> chance.figures.isEmpty()).toList();
        return all.size() == 1 ? Optional.of(all.getFirst()) : Optional.empty();
    }

    /** With this chance for the whole circle in the place of all others for it. @param times 0 for always */
    public Luck whole(int times, int of) {
        List<Chance> all = new ArrayList<>(chances.stream().filter(chance -> !chance.figures.isEmpty()).toList());
        if (times > 0) {
            all.add(new Chance(List.of(), times, of));
        }
        return new Luck(all, choices);
    }

    public Optional<Choice> between(int one, int other) {
        return choices.stream().filter(choice -> choice.one == one && choice.other == other).findFirst();
    }

    /** @param weight 0 for both of them */
    public Luck between(int one, int weight, int other, int otherWeight) {
        List<Choice> all = new ArrayList<>(choices.stream().filter(choice -> choice.one != one || choice.other != other).toList());
        if (weight > 0) {
            all.add(new Choice(one, weight, other, otherWeight));
        }
        return new Luck(chances, all);
    }

    /** What is left when a figure goes. */
    public Luck without(int figure) {
        return new Luck(chances.stream().filter(chance -> !chance.figures.contains(figure))
                .map(chance -> new Chance(chance.figures.stream().map(other -> other > figure ? other - 1 : other).toList(), chance.times, chance.of)).toList(),
                choices.stream().filter(choice -> choice.one != figure && choice.other != figure)
                        .map(choice -> new Choice(choice.one > figure ? choice.one - 1 : choice.one, choice.weight, choice.other > figure ? choice.other - 1 : choice.other, choice.otherWeight)).toList());
    }

    /** For one figure more. Without a circle, what was for the only figure stays with it. */
    public Luck grown(boolean circle) {
        return circle ? this : new Luck(chances.stream().map(chance -> chance.figures.isEmpty() ? new Chance(List.of(0), chance.times, chance.of) : chance).toList(), choices);
    }

    /**
     * For a circle that has only some of the figures. The others are not forgotten, because one of them may come out instead.
     *
     * @param kept the numbers of those that stay, which come first from now on
     */
    Luck keeping(List<Integer> kept, int count) {
        if (equals(NONE)) {
            return this;
        }
        List<Integer> order = new ArrayList<>(kept);
        IntStream.range(0, all(count)).filter(figure -> !kept.contains(figure)).forEach(order::add);
        return new Luck(chances.stream().map(chance -> new Chance(chance.figures.stream().map(order::indexOf).toList(), chance.times, chance.of)).toList(),
                choices.stream().map(choice -> Choice.of(order.indexOf(choice.one), choice.weight, order.indexOf(choice.other), choice.otherWeight)).toList());
    }

    /** With those that are only somewhere else. */
    private int all(int count) {
        return Math.max(count, 1 + Math.max(chances.stream().flatMap(chance -> chance.figures.stream()).mapToInt(Integer::intValue).max().orElse(-1),
                choices.stream().mapToInt(Choice::other).max().orElse(-1)));
    }

    // ---- what comes out

    /** True when all of it always acts. */
    public boolean sure() {
        return choices.isEmpty() && chances.stream().allMatch(chance -> chance.times >= chance.of);
    }

    /** The weights of the figures that are chosen from together, or 0 for one that is not among them. */
    private long[] weights(int figure, int count) {
        long[] weights = new long[count];
        weights[figure] = 1L;
        for (boolean grew = true; grew; ) {
            grew = false;
            for (Choice choice : choices) {
                boolean one = weights[choice.one] > 0L;
                if (one == weights[choice.other] > 0L) {
                    continue;
                }
                int known = one ? choice.one : choice.other;
                long base = weights[known];
                for (int i = 0; i < count; i++) {
                    weights[i] *= one ? choice.weight : choice.otherWeight;
                }
                weights[one ? choice.other : choice.one] = base * (one ? choice.otherWeight : choice.weight);
                grew = true;
            }
        }
        return weights;
    }

    /** How often one figure acts. @param count how many figures there are */
    public Odds odds(int figure, int count) {
        long[] weights = weights(figure, all(count));
        Odds odds = Odds.ALWAYS.and(weights[figure], Arrays.stream(weights).sum());
        for (Chance chance : chances) {
            odds = chance.figures.isEmpty() || chance.figures.contains(figure) ? odds.and(chance.times, chance.of) : odds;
        }
        return odds;
    }

    /** What this says of one figure, for a circle with only that one. */
    public Luck only(int figure, int count) {
        Odds odds = odds(figure, count);
        return odds.times >= odds.of ? NONE : odds.of <= PART_OF ? new Luck(List.of(new Chance(List.of(), (int) odds.times, (int) odds.of)), List.of())
                : new Luck(List.of(new Chance(List.of(), (int) Math.max(1L, Math.round(odds.value() * PART_OF)), PART_OF)), List.of());
    }

    /** All that may come out, each with its part of 1. */
    public List<Outcome> outcomes(int figuresHere) {
        int count = all(figuresHere);
        double[] odds = new double[1 << count];
        odds[odds.length - 1] = 1.0D;
        for (Chance chance : chances) {
            int about = chance.figures.isEmpty() ? odds.length - 1 : chance.figures.stream().mapToInt(figure -> 1 << figure).sum();
            double[] next = new double[odds.length];
            for (int figures = 0; figures < odds.length; figures++) {
                next[figures] += odds[figures] * chance.times / chance.of;
                next[figures & ~about] += odds[figures] * (chance.of - chance.times) / chance.of;
            }
            odds = next;
        }
        boolean[] done = new boolean[count];
        for (int figure = 0; figure < count; figure++) {
            long[] weights = weights(figure, count);
            int group = IntStream.range(0, count).filter(i -> weights[i] > 0L).map(i -> 1 << i).sum();
            if (done[figure] || Integer.bitCount(group) < 2) {
                continue;
            }
            double all = Arrays.stream(weights).sum();
            double[] next = new double[odds.length];
            for (int i = 0; i < count; i++) {
                if (weights[i] > 0L) {
                    done[i] = true;
                    for (int figures = 0; figures < odds.length; figures++) {
                        next[figures & ~group | figures & 1 << i] += odds[figures] * weights[i] / all;
                    }
                }
            }
            odds = next;
        }
        double[] said = odds;
        return IntStream.range(0, odds.length).filter(figures -> said[figures] > 0.0D).mapToObj(figures -> new Outcome(figures, said[figures])).toList();
    }

    /** Draws lots. @param roll from 0 up to 1, without 1 */
    public Outcome drawn(int count, double roll) {
        List<Outcome> all = outcomes(count);
        double left = roll;
        for (Outcome outcome : all) {
            left -= outcome.odds();
            if (left < 0.0D) {
                return outcome;
            }
        }
        return all.getLast();
    }
}
