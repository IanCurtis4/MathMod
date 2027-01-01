package com.mathmod.drawing;

import com.mathmod.drawing.DrawnFigures.Figure;
import com.mathmod.tables.Prices;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * A drawing in the order in which a hand would make it again: around each middle the circles from the outside in, then the
 * figures, then loose lines, and the symbols last. Guides are left out, because they are no part of what was written.
 */
public record Writing(List<Piece> pieces) {
    /** Ticks for the shortest piece, for each block of chalk line, and for the longest piece. */
    private static final double LEAST_TICKS = 10.0D;
    private static final double TICKS_PER_BLOCK = 1.5D;
    private static final double MOST_TICKS = 50.0D;
    /** The straight parts of a circle that is not closed yet. */
    private static final int ARCS = 72;
    private static final double ARCS_PER_BLOCK = 2.5D;

    public enum Tool { RULER, COMPASS, STRING, GEAR, CHALK }

    /**
     * One thing that is drawn at once.
     *
     * @param shape   the figure that the strokes make, or {@code null}
     * @param strokes empty for a symbol
     * @param mark    the symbol, or {@code null}
     */
    public record Piece(Tool tool, Shape shape, List<Stroke> strokes, Mark mark) {
        /** Blocks of chalk line that it takes. */
        public int chalk() {
            return mark != null ? Prices.BLOCKS_PER_SYMBOL.count() : strokes.stream().mapToInt(Stroke::chalk).sum();
        }

        public double length() {
            return strokes.stream().mapToDouble(Stroke::length).sum();
        }

        public double ticks() {
            return Math.min(MOST_TICKS, LEAST_TICKS + TICKS_PER_BLOCK * length());
        }

        /** The strokes as far as the hand got, from 0 to 1. */
        public List<Stroke> upTo(double share) {
            double left = share * length();
            List<Stroke> drawn = new ArrayList<>();
            for (Stroke stroke : strokes) {
                if (left >= stroke.length() - Spot.SAME) {
                    drawn.add(stroke);
                } else if (left > Spot.SAME) {
                    drawn.addAll(part(stroke, left / stroke.length()));
                }
                left -= stroke.length();
            }
            return drawn;
        }

        private static List<Stroke> part(Stroke stroke, double share) {
            return switch (stroke) {
                case Stroke.Line line -> List.of(new Stroke.Line(line.from(), line.from().toward(line.to(), share), false, line.color(), line.waxed()));
                case Stroke.Circle circle -> {
                    List<Stroke> arcs = new ArrayList<>();
                    int count = (int) Math.ceil(share * ARCS);
                    for (int i = 0; i < count; i++) {
                        arcs.add(new Stroke.Line(circle.center().at(circle.radius(), Math.PI * 2.0D * i / ARCS),
                                circle.center().at(circle.radius(), Math.PI * 2.0D * Math.min(share, (i + 1.0D) / ARCS)), false, circle.color(), circle.waxed()));
                    }
                    yield arcs;
                }
                case Stroke.Bend bend -> {
                    List<Stroke> parts = new ArrayList<>();
                    int arcs = Math.max(ARCS, (int) Math.ceil(stroke.length() * ARCS_PER_BLOCK));
                    int count = (int) Math.ceil(share * arcs);
                    for (int i = 0; i < count; i++) {
                        parts.add(new Stroke.Line(bend.curve().trace().on((double) i / arcs), bend.curve().trace().on(Math.min(share, (i + 1.0D) / arcs)), false, bend.color(), bend.waxed()));
                    }
                    yield parts;
                }
            };
        }
    }

    /**
     * The drawing at one time.
     *
     * @param done  what is finished
     * @param fresh the part of the next piece that is there
     * @param piece the number of that piece, or how many there are when nothing is left
     */
    public record Moment(ChalkDrawing done, List<Stroke> fresh, int piece) {
    }

    public Writing {
        pieces = List.copyOf(pieces);
    }

    public static Writing of(ChalkDrawing drawing) {
        List<Stroke> left = new ArrayList<>(drawing.strokes().stream().filter(stroke -> !stroke.guide()).toList());
        List<Piece> pieces = new ArrayList<>();
        for (Spot middle : middles(left)) {
            for (Stroke.Circle circle : DrawnFigures.circles(drawing, middle)) {
                pieces.add(new Piece(Tool.COMPASS, null, List.of(circle), null));
                left.remove(circle);
            }
            for (Figure figure : DrawnFigures.figures(drawing, middle)) {
                List<Stroke> sides = sides(figure, left);
                // A figure whose sides all belong to one before it, as in a net of triangles, is there already.
                if (!sides.isEmpty()) {
                    pieces.add(new Piece(Tool.RULER, new Shape(figure.corners(), figure.step()), sides, null));
                }
            }
        }
        left.forEach(stroke -> pieces.add(new Piece(stroke instanceof Stroke.Circle ? Tool.COMPASS : stroke instanceof Stroke.Bend bend ? bend.curve() instanceof Curve.Wheels ? Tool.GEAR : Tool.STRING : Tool.RULER, null, List.of(stroke), null)));
        marks(drawing).forEach(mark -> pieces.add(new Piece(Tool.CHALK, null, List.of(), mark)));
        return new Writing(pieces);
    }

    /** The Anchor first, then the middles of the other circles, from the nearest to the farthest. */
    private static List<Spot> middles(List<Stroke> strokes) {
        List<Spot> middles = new ArrayList<>(List.of(Spot.CENTER));
        strokes.stream().filter(Stroke.Circle.class::isInstance).map(stroke -> ((Stroke.Circle) stroke).center())
                .sorted(Comparator.comparingDouble(Spot.CENTER::distanceTo))
                .filter(center -> middles.stream().noneMatch(center::same)).forEach(middles::add);
        return middles;
    }

    /** Takes the lines along the sides of a figure, each in the direction in which the hand goes around. */
    private static List<Stroke> sides(Figure figure, List<Stroke> left) {
        List<Stroke> sides = new ArrayList<>();
        for (int i = 0; i < figure.corners(); i++) {
            // A star goes on from where its last line ended.
            Spot from = figure.corner(i * figure.step());
            Stroke.Line side = new Stroke.Line(from, figure.corner((i + 1) * figure.step()), false);
            List<Stroke.Line> along = left.stream().filter(Stroke.Line.class::isInstance).map(Stroke.Line.class::cast)
                    .filter(line -> side.distanceTo(line.from()) < Spot.SAME && side.distanceTo(line.to()) < Spot.SAME).toList();
            left.removeAll(along);
            along.stream()
                    .map(line -> from.distanceTo(line.from()) <= from.distanceTo(line.to()) ? line
                            : new Stroke.Line(line.to(), line.from(), false, line.color(), line.waxed()))
                    .sorted(Comparator.comparingDouble(line -> from.distanceTo(line.from()))).forEach(sides::add);
        }
        return sides;
    }

    /** From the outside in. Each ring goes clockwise from the symbol that starts its figure, and the middle is last. */
    private static List<Mark> marks(ChalkDrawing drawing) {
        List<Mark> left = new ArrayList<>(drawing.marks());
        left.sort(Comparator.<Mark>comparingLong(mark -> -Math.round(mark.spot().distanceTo(Spot.CENTER) / Spot.SAME))
                .thenComparingLong(mark -> Math.round(Spot.CENTER.angleTo(mark.spot()) / Spot.SAME)));
        List<Mark> marks = new ArrayList<>();
        while (!left.isEmpty()) {
            double radius = left.getFirst().spot().distanceTo(Spot.CENTER);
            List<Mark> ring = new ArrayList<>(left.stream().filter(mark -> Math.abs(mark.spot().distanceTo(Spot.CENTER) - radius) < 2.0D * Spot.SAME).toList());
            left.removeAll(ring);
            for (int i = 0; i < ring.size(); i++) {
                if (DrawnPixels.startsAt(drawing, ring.get(i))) {
                    Collections.rotate(ring, -i);
                    break;
                }
            }
            marks.addAll(ring);
        }
        return marks;
    }

    public int chalk() {
        return pieces.stream().mapToInt(Piece::chalk).sum();
    }

    /** How long it takes to draw everything, in ticks. */
    public double ticks() {
        return start(pieces.size());
    }

    /** When a piece begins. */
    public double start(int piece) {
        return pieces.stream().limit(piece).mapToDouble(Piece::ticks).sum();
    }

    public Moment at(double time) {
        List<Stroke> strokes = new ArrayList<>();
        List<Mark> marks = new ArrayList<>();
        double left = time;
        for (int i = 0; i < pieces.size(); i++) {
            Piece piece = pieces.get(i);
            if (left < piece.ticks() - Spot.SAME) {
                return new Moment(new ChalkDrawing(strokes, marks), piece.upTo(Math.max(0.0D, left) / piece.ticks()), i);
            }
            left -= piece.ticks();
            strokes.addAll(piece.strokes());
            if (piece.mark() != null) {
                marks.add(piece.mark());
            }
        }
        return new Moment(new ChalkDrawing(strokes, marks), List.of(), pieces.size());
    }
}
