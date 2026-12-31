package com.mathmod.figure;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.CircleReading.Problem;
import com.mathmod.drawing.CircleReading.Trouble;
import com.mathmod.drawing.FigureShape;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.figure.ChalkFigure.Cell;
import java.util.stream.IntStream;
import java.util.HashMap;
import java.util.Map;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Lines that were drawn block by block, as the exact drawing that a player meant. The one reader of drawings reads that, so
 * a symbol says the same on a corner of blocks as on one of ruler and compass.
 *
 * <p>A block is as wide as a small figure is uneven, so the blocks alone never say how many corners there are: the marked
 * corners do, and the symbols on them. Nothing is guessed. What does not fit is told, with its place.
 *
 * @param said    the exact drawing, with everything that ruler and compass drew
 * @param corners each corner of a figure or a line, where it is meant to be and on which block it is
 * @param trouble why the blocks are no drawing, or {@code null}
 */
public record Freehand(ChalkDrawing said, List<Corner> corners, Trouble trouble) {
    /** Blocks from the Anchor at which a line still counts. A little past the largest figure, so that a corner too far is told. */
    public static final int REACH = ChalkFigure.MAX_RADIUS + 3;
    /** How much nearer the corners must be to a figure with one more of them, before that one is said to be missing. */
    private static final double CLEARLY = 0.35D;
    private static final double TURN = Math.PI * 2.0D;

    public record Corner(Spot spot, Cell at) {
        private Spot place() {
            return new Spot(at.x(), at.z());
        }
    }

    /** A mark that stands on a line of blocks and not on the exact chalk. */
    public static boolean onBlock(ChalkDrawing drawing, Mark mark) {
        return onBlock(drawing, mark.spot());
    }

    /** True for the middle of a block that ruler and compass did not draw on. */
    public static boolean onBlock(ChalkDrawing drawing, Spot spot) {
        return !spot.same(Spot.CENTER) && spot.same(new Spot(Math.rint(spot.x()), Math.rint(spot.z()))) && !Judgement.drawn(drawing)
                && drawing.strokes().stream().noneMatch(stroke -> !stroke.guide() && stroke.distanceTo(spot) < Spot.SAME
                        || stroke instanceof Stroke.Circle circle && circle.center().same(spot));
    }

    public static Cell cell(Spot spot) {
        return new Cell((int) Math.round(spot.x()), (int) Math.round(spot.z()));
    }

    /** What the exact drawing says. A trouble is told where it is on the floor. */
    public CircleReading circle() {
        return circle(false);
    }

    /** @param line true for a circle with a line that goes out of it and has a way */
    public CircleReading circle(boolean line) {
        CircleReading read = trouble != null ? new CircleReading(List.of(), List.of(), 0.0D, 0.0D, trouble) : CircleReading.of(said, spots(), line);
        return read.trouble() == null ? read : new CircleReading(read.phrases(), read.frames(), read.until(), read.from(),
                new Trouble(read.trouble().problem(), real(read.trouble().spot()), read.trouble().question()), read.slice(), read.notice());
    }

    /** What it says to a network. Blocks that are no drawing say nothing there. */
    public NetworkReading network() {
        NetworkReading read = NetworkReading.of(trouble != null ? ChalkDrawing.EMPTY : said);
        return read.trouble() == null ? read : new NetworkReading(read.errands(), read.judgement(), read.list(), read.until(), read.sight(),
                new NetworkReading.Trouble(read.trouble().problem(), real(read.trouble().spot()), read.trouble().question()));
    }

    /** Where a spot of the exact drawing is on the floor. */
    public Spot real(Spot spot) {
        return corners.stream().filter(corner -> corner.spot().same(spot)).findFirst().map(Corner::place).orElse(spot);
    }

    /** Where a spot on the floor is in the exact drawing. */
    public Spot meant(Spot spot) {
        return corners.stream().filter(corner -> corner.place().same(spot)).findFirst().map(Corner::spot).orElse(spot);
    }

    /** The same symbol where it is on the floor. */
    public Mark real(Mark mark) {
        return new Mark(real(mark.spot()), mark.sign(), mark.dots(), mark.matter());
    }

    /** The spots of the corners, by which the reader knows a figure drawn by hand. */
    public List<Spot> spots() {
        return corners.stream().map(Corner::spot).toList();
    }

    /**
     * @param drawing what the Anchor has, with the symbols on blocks in the middle of those
     * @param drawn   the lines of blocks around it
     * @param marked  the ones that are corners
     * @param signed  the ones with a symbol, of this Anchor or of another one
     * @return empty when no line of blocks has a symbol of this Anchor, and then blocks say nothing
     */
    public static Optional<Freehand> read(ChalkDrawing drawing, Set<Cell> drawn, Set<Cell> marked, Set<Cell> signed) {
        return read(drawing, drawn, marked, signed, Set.of());
    }

    /** @param waxed the ones in waxed chalk. One of them makes its whole line a waxed one */
    public static Optional<Freehand> read(ChalkDrawing drawing, Set<Cell> drawn, Set<Cell> marked, Set<Cell> signed, Set<Cell> waxed) {
        List<Mark> marks = drawing.marks().stream().filter(mark -> onBlock(drawing, mark) && signed.contains(cell(mark.spot()))).toList();
        return marks.isEmpty() ? Optional.empty() : Optional.of(new Reader(drawing, marks, marked, signed, waxed).read(drawn));
    }

    private static final class Unreadable extends RuntimeException {
        private final transient Trouble trouble;

        private Unreadable(Problem problem, Cell where) {
            super(null, null, false, false);
            trouble = new Trouble(problem, where == null ? Spot.CENTER : new Spot(where.x(), where.z()), null);
        }
    }

    private static final class Reader {
        private final ChalkDrawing drawing;
        private final List<Mark> marks;
        private final Set<Cell> marked;
        private final Set<Cell> signed;
        private final Set<Cell> waxed;
        private final List<Stroke> strokes;
        private final List<Corner> corners = new ArrayList<>();
        /** What the figures say by their own shape, for the symbols that ask that. */
        private final Map<Mark, Integer> shapes = new HashMap<>();

        private Reader(ChalkDrawing drawing, List<Mark> marks, Set<Cell> marked, Set<Cell> signed, Set<Cell> waxed) {
            this.drawing = drawing;
            this.marks = marks;
            this.marked = marked;
            this.signed = signed;
            this.waxed = waxed;
            strokes = new ArrayList<>(drawing.strokes());
        }

        private Freehand read(Set<Cell> drawn) {
            try {
                // In one order, so that the first trouble is always the same one.
                ChalkFigure.groups(drawn).stream().sorted(Comparator.comparing((Set<Cell> group) -> own(group).isEmpty())
                        .thenComparingDouble(group -> group.stream().mapToDouble(cell -> cell.distanceTo(0.0D, 0.0D)).min().orElseThrow())).forEach(this::add);
                List<Mark> said = new ArrayList<>();
                for (Mark mark : drawing.marks()) {
                    said.add(shapes.containsKey(mark) ? new Mark(meant(mark.spot()), mark.sign(), shapes.get(mark)) : marks.contains(mark) ? corners.stream().filter(corner -> corner.place().same(mark.spot())).findFirst()
                            .map(corner -> new Mark(corner.spot(), mark.sign(), mark.dots(), mark.matter())).orElse(mark) : mark);
                }
                return new Freehand(new ChalkDrawing(strokes, said), List.copyOf(corners), null);
            } catch (Unreadable unreadable) {
                return new Freehand(new ChalkDrawing(drawing.strokes(), drawing.marks().stream().filter(mark -> !marks.contains(mark)).toList()), List.of(), unreadable.trouble);
            }
        }

        private List<Mark> own(Collection<Cell> group) {
            return marks.stream().filter(mark -> group.contains(cell(mark.spot()))).toList();
        }

        /** One line of blocks that touch each other. */
        private void add(Set<Cell> group) {
            List<Mark> own = own(group);
            if (own.isEmpty() && group.stream().anyMatch(signed::contains)) {
                // It speaks to another Anchor.
                return;
            }
            List<Cell> ring = new ArrayList<>(group.stream().filter(marked::contains).toList());
            ring.sort(Comparator.comparingDouble(cell -> Math.atan2(cell.z(), cell.x())));
            boolean around = surrounds(group);
            int asked = asked(own);
            if (around && ring.isEmpty()) {
                addCircle(group);
            } else if (around && !own.isEmpty() && ring.size() < Math.max(asked, ChalkFigure.MIN_CORNERS)) {
                throw missing(group, ring, asked);
            } else if (ring.size() >= ChalkFigure.MIN_CORNERS && (around || !own.isEmpty())) {
                addFigure(group, ring, asked);
            } else if (around) {
                throw missing(group, ring, 0);
            } else if (!own.isEmpty()) {
                addLine(group, ring);
            }
            // Any other line is a wire or an ornament, and says nothing here.
        }

        private Spot meant(Spot spot) {
            return corners.stream().filter(corner -> corner.place().same(spot)).findFirst().map(Corner::spot).orElse(spot);
        }

        /** Measures the corners as they are on the floor. What the chalk takes for even counts as even. */
        private void measure(List<Mark> own, List<Cell> ring, int step) {
            List<Spot> places = ring.stream().map(cell -> new Spot(cell.x(), cell.z())).toList();
            int who = IntStream.range(0, ring.size()).filter(i -> own.stream().anyMatch(mark -> mark.sign().starts() && !mark.sign().ofPlace() && cell(mark.spot()).equals(ring.get(i)))).findFirst().orElse(0);
            own.stream().filter(mark -> mark.sign().ofShape() && ring.contains(cell(mark.spot()))).forEach(mark ->
                    shapes.put(mark, FigureShape.dots(mark.sign(), places, step, ring.indexOf(cell(mark.spot())), who, Spot.CENTER, ChalkFigure.TOLERANCE)));
        }

        private boolean waxed(Set<Cell> group) {
            return group.stream().anyMatch(waxed::contains);
        }

        private void addCircle(Set<Cell> group) {
            double radius = group.stream().mapToDouble(cell -> cell.distanceTo(0.0D, 0.0D)).average().orElseThrow();
            Cell worst = group.stream().max(Comparator.comparingDouble(cell -> Math.abs(cell.distanceTo(0.0D, 0.0D) - radius))).orElseThrow();
            if (Math.abs(worst.distanceTo(0.0D, 0.0D) - radius) > ChalkFigure.TOLERANCE) {
                throw new Unreadable(Problem.HAND_NOT_ROUND, worst);
            }
            strokes.add(new Stroke.Circle(Spot.CENTER, radius, false, ChalkColor.WHITE, waxed(group)));
        }

        private void addFigure(Set<Cell> group, List<Cell> ring, int asked) {
            // Symbols that only one kind of figure takes have the last word.
            List<Mark> own = own(group);
            // Whoever asks what the shape says may want any shape.
            boolean crooked = own.stream().anyMatch(mark -> mark.sign().ofShape());
            if (asked != ring.size() && !crooked && lacksOne(ring)) {
                throw missing(group, ring, asked);
            }
            ChalkFigure.Reading reading = ChalkFigure.readGroup(group, ring, crooked);
            if (!reading.found()) {
                throw new Unreadable(switch (reading.problem()) {
                    case NO_CORNERS -> Problem.HAND_FEW_CORNERS;
                    case TOO_MANY_CORNERS, UNCONSTRUCTIBLE -> Problem.HAND_MANY_CORNERS;
                    case TOO_LARGE -> Problem.HAND_TOO_LARGE;
                    case UNEVEN -> Problem.HAND_UNEVEN;
                    case OPEN -> Problem.HAND_OPEN;
                    case STRAY -> Problem.HAND_STRAY;
                }, reading.where());
            }
            ChalkFigure figure = reading.figure();
            double phase = ChalkFigure.phase(ring);
            List<Spot> exact = new ArrayList<>();
            for (int i = 0; i < ring.size(); i++) {
                Spot spot = corner(figure.radius(), phase, i, ring.size());
                exact.add(spot);
                corners.add(new Corner(spot, ring.get(i)));
            }
            measure(own, ring, figure.step());
            for (int i = 0; i < exact.size(); i++) {
                strokes.add(new Stroke.Line(exact.get(i), exact.get((i + figure.step()) % exact.size()), false, ChalkColor.WHITE, waxed(group)));
            }
        }

        /** A straight line between two symbols, or from the note on the Anchor to how long it waits. */
        private void addLine(Set<Cell> group, List<Cell> ends) {
            Cell middle = new Cell(0, 0);
            boolean waits = ends.size() == 1 && group.stream().anyMatch(middle::touches)
                    && drawing.markAt(Spot.CENTER, Spot.SAME).filter(mark -> mark.sign() == Sign.NOTE).isPresent();
            if (ends.size() != 2 && !waits) {
                throw new Unreadable(Problem.HAND_FEW_CORNERS, ends.isEmpty() ? cell(own(group).getFirst().spot()) : ends.getFirst());
            }
            Cell from = waits ? middle : ends.getFirst();
            Cell to = ends.getLast();
            Stroke.Line line = new Stroke.Line(new Spot(from.x(), from.z()), new Spot(to.x(), to.z()), false, ChalkColor.WHITE, waxed(group));
            for (Cell cell : group) {
                if (line.distanceTo(new Spot(cell.x(), cell.z())) > ChalkFigure.TOLERANCE) {
                    throw new Unreadable(Problem.HAND_STRAY, cell);
                }
            }
            if (!waits) {
                corners.add(new Corner(line.from(), from));
            }
            corners.add(new Corner(line.to(), to));
            strokes.add(line);
        }

        private static Spot corner(double radius, double phase, int index, int count) {
            double angle = phase + TURN * index / count;
            return new Spot(Math.cos(angle) * radius, Math.sin(angle) * radius);
        }

        /** True when these corners are clearly those of a figure with one more. */
        private static boolean lacksOne(List<Cell> ring) {
            return ring.size() < ChalkFigure.MAX_CORNERS && new Fit(ring, -1).error() - bestGap(ring).error() > CLEARLY;
        }

        private static Fit bestGap(List<Cell> ring) {
            Fit best = null;
            for (int gap = 0; gap < ring.size(); gap++) {
                Fit fit = new Fit(ring, gap);
                best = best == null || fit.error() < best.error() ? fit : best;
            }
            return best;
        }

        private static Unreadable missing(Set<Cell> group, List<Cell> ring, int asked) {
            if (ring.size() < 2 || asked > ring.size() + 1) {
                return new Unreadable(Problem.HAND_FEW_CORNERS, ring.isEmpty() ? null : ring.getFirst());
            }
            Spot corner = bestGap(ring).missing();
            return new Unreadable(Problem.HAND_CORNER_MISSING, group.stream().filter(cell -> !ring.contains(cell))
                    .min(Comparator.comparingDouble((Cell cell) -> cell.distanceTo(corner.x(), corner.z())).thenComparingInt(Cell::x).thenComparingInt(Cell::z)).orElse(null));
        }

        /**
         * How many corners the symbols ask for: the second question of each kind of figure has symbols of its own. None when they
         * leave that open, or ask for two kinds at once.
         */
        private static int asked(List<Mark> own) {
            if (own.stream().anyMatch(mark -> mark.sign() == Sign.SEALED)) {
                // The only figure about sealed blocks is the square. Elsewhere it is the end of a line.
                return 4;
            }
            Set<Integer> asked = new HashSet<>();
            for (Mark mark : own) {
                Sign sign = mark.sign();
                if (sign.ofPlace() || sign.ofShape()) {
                    // It says how much in a triangle and in a square.
                    continue;
                }
                if (sign.ofNetwork()) {
                    return 0;
                }
                if (sign.group() == Sign.Group.WHERE || sign == Sign.WAVE) {
                    asked.add(3);
                } else if (sign.group() == Sign.Group.STATE || sign == Sign.TIME) {
                    asked.add(4);
                } else if (sign.group() == Sign.Group.MEASURE || sign == Sign.COUNT || sign == Sign.ORE) {
                    asked.add(5);
                }
            }
            return asked.size() == 1 ? asked.iterator().next() : 0;
        }

        /** True when nobody could walk from the Anchor to the outside without stepping over the line. */
        private static boolean surrounds(Set<Cell> group) {
            Set<Cell> seen = new HashSet<>();
            Deque<Cell> open = new ArrayDeque<>(List.of(new Cell(0, 0)));
            while (!open.isEmpty()) {
                Cell cell = open.poll();
                if (Math.max(Math.abs(cell.x()), Math.abs(cell.z())) > REACH) {
                    return false;
                }
                if (!group.contains(cell) && seen.add(cell)) {
                    open.addAll(List.of(new Cell(cell.x() + 1, cell.z()), new Cell(cell.x() - 1, cell.z()), new Cell(cell.x(), cell.z() + 1), new Cell(cell.x(), cell.z() - 1)));
                }
            }
            return true;
        }
    }

    /**
     * The even figure that lies nearest to some corners.
     *
     * @param error   blocks from the worst corner to its even place
     * @param missing where the corner that was left out would be
     */
    private record Fit(double error, Spot missing) {
        /** @param gap the corner after which one is left out, or -1 for none */
        private Fit(List<Cell> ring, int gap) {
            this(ring, gap, ring.size() + (gap < 0 ? 0 : 1), ring.stream().mapToDouble(cell -> cell.distanceTo(0.0D, 0.0D)).average().orElseThrow());
        }

        private Fit(List<Cell> ring, int gap, int count, double radius) {
            this(ring, gap, count, radius, phase(ring, gap, count));
        }

        private Fit(List<Cell> ring, int gap, int count, double radius, double phase) {
            this(worst(ring, gap, count, radius, phase), Reader.corner(radius, phase, gap + 1, count));
        }

        private static int index(int corner, int gap) {
            return gap >= 0 && corner > gap ? corner + 1 : corner;
        }

        private static double phase(List<Cell> ring, int gap, int count) {
            double sin = 0.0D;
            double cos = 0.0D;
            for (int i = 0; i < ring.size(); i++) {
                double offset = Math.atan2(ring.get(i).z(), ring.get(i).x()) - TURN * index(i, gap) / count;
                sin += Math.sin(offset);
                cos += Math.cos(offset);
            }
            return Math.atan2(sin, cos);
        }

        private static double worst(List<Cell> ring, int gap, int count, double radius, double phase) {
            double worst = 0.0D;
            for (int i = 0; i < ring.size(); i++) {
                Spot even = Reader.corner(radius, phase, index(i, gap), count);
                worst = Math.max(worst, ring.get(i).distanceTo(even.x(), even.z()));
            }
            return worst;
        }
    }
}
