package com.mathmod.guide;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Machine;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Rolling;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.drawing.Writing;
import com.mathmod.figure.ChalkFigure;
import com.mathmod.figure.Contour;
import com.mathmod.guide.Show.Actor;
import com.mathmod.guide.Show.Dial;
import com.mathmod.guide.Show.Label;
import com.mathmod.guide.Show.Place;
import com.mathmod.guide.Show.Trip;
import com.mathmod.guide.Step.Act;
import com.mathmod.guide.Step.Put;
import com.mathmod.guide.Step.Tool;
import com.mathmod.structure.Cell;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Writes a lesson with the same instruments as a player, so that a drawing that nobody could make is no lesson. */
final class LessonBuilder {
    /** From the floor to the middle of a number, in blocks. */
    private static final double OVER_FLOOR = 0.6D;
    private static final double OVER_ANCHOR = 1.6D;
    private final String id;
    private final Lesson.Group group;
    private final List<Step> steps = new ArrayList<>();
    private ChalkDrawing drawing = ChalkDrawing.EMPTY;
    private Tool tool;
    /** The blocks of the last line drawn by hand. */
    private Set<Cell> hand = Set.of();
    private ChalkDrawing before;
    private final List<Act> acts = new ArrayList<>();
    private final List<Spot> points = new ArrayList<>();
    private final List<Put> puts = new ArrayList<>();
    private double until;
    private final List<Actor> actors = new ArrayList<>();
    private final List<Trip> trips = new ArrayList<>();
    private final List<Dial> dials = new ArrayList<>();
    private final List<Label> labels = new ArrayList<>();
    private final List<Show.Held> held = new ArrayList<>();
    private final List<Spot> beams = new ArrayList<>();

    LessonBuilder(String id, Lesson.Group group) {
        this.id = id;
        this.group = group;
    }

    LessonBuilder step(Tool next) {
        finish();
        tool = next;
        before = drawing;
        return this;
    }

    Lesson build() {
        finish();
        return new Lesson(id, group, steps);
    }

    private void finish() {
        if (tool == null) {
            return;
        }
        steps.add(new Step(tool, before, drawing, acts, points, puts, new Show(until, actors, trips, dials, labels, held, beams)));
        acts.clear();
        points.clear();
        puts.clear();
        until = 0.0D;
        actors.clear();
        trips.clear();
        dials.clear();
        labels.clear();
        held.clear();
        beams.clear();
        tool = null;
    }

    // ---- instruments

    private LessonBuilder draw(ChalkDrawing.Drawn drawn, Shape shape, Spot... clicks) {
        if (drawn.problem() != null) {
            throw new IllegalStateException(id + ": " + drawn.problem());
        }
        acts.add(new Act(List.of(clicks), new Writing.Piece(tool == Tool.COMPASS ? Writing.Tool.COMPASS : tool == Tool.STRING ? Writing.Tool.STRING : tool == Tool.GEAR ? Writing.Tool.GEAR : Writing.Tool.RULER, shape,
                drawing.added(drawn.drawing()), null)));
        drawing = drawn.drawing();
        return this;
    }

    /** One line after another, each from where the last one ends. */
    LessonBuilder lines(Spot... spots) {
        for (int i = 0; i + 1 < spots.length; i++) {
            draw(drawing.line(spots[i], spots[i + 1], false), null, spots[i], spots[i + 1]);
        }
        return this;
    }

    LessonBuilder guideLine(Spot from, Spot to) {
        return draw(drawing.line(from, to, true), null, from, to);
    }

    LessonBuilder circle(Spot center, Spot through) {
        return draw(drawing.circle(center, through, false), null, center, through);
    }

    LessonBuilder guideCircle(Spot center, Spot through) {
        return draw(drawing.circle(center, through, true), null, center, through);
    }

    /** With a figure that the compass has learned. */
    LessonBuilder figure(Shape shape, Spot center, Spot corner, boolean guide) {
        return draw(drawing.figure(shape, center, corner, guide, ChalkColor.WHITE), shape, center, corner);
    }

    /** The string around two nails, and the chalk that keeps it tight. */
    LessonBuilder ellipse(Spot one, Spot other, Spot through) {
        return curve(Curve.Ellipse.through(one, other, through), one, other, through);
    }

    /** The string on a nail, and a set square on a straight line. */
    LessonBuilder parabola(Spot nail, Spot foot, Spot on, Spot until) {
        return curve(Curve.Parabola.until(nail, foot, until), nail, on, until);
    }

    /** The string and a ruler around two nails. */
    LessonBuilder hyperbola(Spot one, Spot other, Spot through) {
        return curve(Curve.Hyperbola.through(one, other, through), one, other, through);
    }

    /** A toothed wheel in a ring that is there, or around it. */
    LessonBuilder wheel(Spot touch, Spot middle, Spot hole) {
        return draw(drawing.stroke(Rolling.lay(drawing, touch, middle).rolling().stroke(hole, false, ChalkColor.WHITE, false).orElseThrow()), null, touch, middle, hole);
    }

    /** So many wheels on the line that a hand drew. Guides of fewer wheels go. The label says how far the line is where it is farthest. */
    LessonBuilder rims(int wheels, boolean guide) {
        Contour contour = Contour.of(hand.stream().map(cell -> new ChalkFigure.Cell(cell.x(), cell.z())).collect(Collectors.toSet()), new ChalkFigure.Cell(hand.iterator().next().x(), hand.iterator().next().z())).contour();
        Stroke stroke = contour.stroke(wheels, guide, ChalkColor.WHITE, false);
        Spot worst = contour.worst(stroke);
        drawing = drawing.withoutGuides();
        draw(drawing.stroke(stroke), null);
        return label(new Place(worst.x(), 0.8D, worst.z()), String.format(Locale.ROOT, "%.1f", contour.error(stroke)));
    }

    /** What the pieces of a Tracer draw with real chalk. */
    LessonBuilder trace(String machine) {
        Stroke stroke = Machine.read(machine).flatMap(pieces -> pieces.stroke(false, ChalkColor.WHITE, false)).orElseThrow();
        return draw(drawing.stroke(stroke), null);
    }

    private LessonBuilder curve(Curve curve, Spot... clicks) {
        return draw(drawing.curve(curve, false, ChalkColor.WHITE, false), null, clicks);
    }

    /** The set square on a direction of the Anchor, and then on a spot. */
    LessonBuilder square(Stroke line, Spot through) {
        return draw(drawing.perpendicular((Stroke.Line) line, through), null, Spot.CENTER, through);
    }

    LessonBuilder clearGuides() {
        drawing = drawing.withoutGuides();
        return this;
    }

    // ---- symbols

    /** An empty floor again, for another drawing. */
    LessonBuilder clear() {
        drawing = ChalkDrawing.EMPTY;
        return this;
    }

    LessonBuilder mark(Spot spot, Sign sign, int dots) {
        return mark(spot, sign, dots, "");
    }

    LessonBuilder mark(Spot spot, Sign sign, int dots, String matter) {
        Mark mark = new Mark(spot, sign, dots, matter);
        ChalkDrawing.Drawn drawn = drawing.mark(mark);
        if (drawn.problem() != null) {
            throw new IllegalStateException(id + ": " + drawn.problem());
        }
        acts.add(new Act(List.of(spot), new Writing.Piece(Writing.Tool.CHALK, null, List.of(), mark)));
        drawing = drawn.drawing();
        return this;
    }

    /**
     * Straight lines of chalk blocks, from each of these to the next and back to the first one.
     */
    LessonBuilder byHand(Spot... corners) {
        Set<Cell> line = new LinkedHashSet<>();
        for (int i = 0; i < corners.length; i++) {
            Spot from = corners[i];
            Spot to = corners[(i + 1) % corners.length];
            int blocks = (int) Math.max(Math.abs(to.x() - from.x()), Math.abs(to.z() - from.z()));
            for (int block = 0; block < blocks; block++) {
                Spot at = from.toward(to, (double) block / blocks);
                line.add(new Cell((int) Math.round(at.x()), 0, (int) Math.round(at.z())));
            }
        }
        line.forEach(cell -> put(cell.x(), 0, cell.z(), chalk(line, cell, false)));
        hand = line;
        return this;
    }

    /** A symbol on one of those lines, whose block becomes a corner. */
    LessonBuilder markByHand(Spot spot, Sign sign, int dots) {
        Cell cell = new Cell((int) spot.x(), 0, (int) spot.z());
        return mark(spot, sign, dots).turn(cell.x(), 0, cell.z(), chalk(hand, cell, true));
    }

    /** Joined as the block joins itself. */
    private static String chalk(Set<Cell> line, Cell cell, boolean corner) {
        StringJoiner state = new StringJoiner(",", "mathmod:chalk_glyph[", "]");
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean around = x != 0 && z != 0 && (line.contains(new Cell(cell.x() + x, 0, cell.z())) || line.contains(new Cell(cell.x(), 0, cell.z() + z)));
                if ((x != 0 || z != 0) && !around && line.contains(new Cell(cell.x() + x, 0, cell.z() + z))) {
                    state.add((z < 0 ? "north" : z > 0 ? "south" : "") + (x != 0 && z != 0 ? "_" : "") + (x < 0 ? "west" : x > 0 ? "east" : "") + "=true");
                }
            }
        }
        return state.add("corner=" + corner).toString();
    }

    // ---- places

    LessonBuilder points(Spot... spots) {
        points.addAll(List.of(spots));
        return this;
    }

    LessonBuilder points(List<Spot> spots) {
        points.addAll(spots);
        return this;
    }

    LessonBuilder structure(String entry) {
        puts.addAll(ManualStructures.read(entry));
        return this;
    }

    LessonBuilder put(int x, int y, int z, String block) {
        puts.add(new Put(new Cell(x, y, z), block, "", null, true));
        return this;
    }

    LessonBuilder puts(List<Put> more) {
        puts.addAll(more);
        return this;
    }

    /** A block that is closed with all that is in it. */
    LessonBuilder sealed(int x, int y, int z, String block) {
        puts.add(new Put(new Cell(x, y, z), Put.SEALED, block, null, true));
        return this;
    }

    /** The block there closes, with all that is in it. */
    LessonBuilder closes(int x, int y, int z, String block) {
        puts.add(new Put(new Cell(x, y, z), Put.SEALED, block, null, false));
        return this;
    }

    /** A block that is another one from now on. */
    LessonBuilder turn(int x, int y, int z, String block) {
        puts.add(new Put(new Cell(x, y, z), block, "", null, false));
        return this;
    }

    LessonBuilder sheet(int x, int y, int z, String facing, ChalkDrawing said) {
        puts.add(new Put(new Cell(x, y, z), "mathmod:ritual_sheet[facing=" + facing + "]", "", said, true));
        return this;
    }

    /** What was drawn so far stays around another Anchor, that many blocks away, and the one in the middle has nothing yet. */
    LessonBuilder leaves(int x, int z) {
        puts.add(new Put(new Cell(x, 0, z), "mathmod:rune_anchor", "", drawing, true));
        before = ChalkDrawing.EMPTY;
        drawing = ChalkDrawing.EMPTY;
        return this;
    }

    /** The same thing on every pedestal that stands by now. */
    LessonBuilder witnesses(String item) {
        puts.addAll(Stream.concat(steps.stream().flatMap(step -> step.puts().stream()), puts.stream())
                .filter(put -> put.block().equals("mathmod:witness_pedestal") && put.item().isEmpty())
                .map(put -> new Put(put.cell(), put.block(), item, null, false)).toList());
        return this;
    }

    LessonBuilder lit() {
        return turn(0, 0, 0, "mathmod:rune_anchor[lit=true]");
    }

    // ---- what it does

    LessonBuilder area(double radius) {
        until = radius;
        return this;
    }

    LessonBuilder flies(Show.Body body, Spot from, Spot to, double rise) {
        actors.add(new Actor(body, from, to, rise, false, List.of()));
        return this;
    }

    LessonBuilder jumps(Spot from, Spot to) {
        actors.add(new Actor(Show.Body.PLAYER, from, to, 0.0D, true, List.of()));
        return this;
    }

    LessonBuilder stands(Show.Body body, Spot at, Sign... gets) {
        actors.add(new Actor(body, at, at, 0.0D, false, Arrays.stream(gets).map(sign -> new Mark(Spot.CENTER, sign, 0)).toList()));
        return this;
    }

    LessonBuilder stands(Show.Body body, Spot at, Mark gets) {
        actors.add(new Actor(body, at, at, 0.0D, false, List.of(gets)));
        return this;
    }

    LessonBuilder trip(String item, Place from, Place to) {
        trips.add(new Trip(item, from, to, false));
        return this;
    }

    LessonBuilder tripBack(String item, Place from, Place to) {
        trips.add(new Trip(item, from, to, true));
        return this;
    }

    LessonBuilder dial(Spot spot, int part, String value) {
        dials.add(new Dial(spot, part));
        return value.isEmpty() ? this : label(new Place(spot.x(), spot.same(Spot.CENTER) ? OVER_ANCHOR : OVER_FLOOR, spot.z()), value);
    }

    /** @param place the middle of the words, from the floor under the Anchor */
    LessonBuilder label(Place place, String text) {
        labels.add(new Label(place, text));
        return this;
    }

    /** A symbol over a block in the air. */
    LessonBuilder holds(int x, int y, int z, Sign sign) {
        held.add(new Show.Held(new Place(x, y + 1.5D, z), new Mark(Spot.CENTER, sign, 0)));
        return this;
    }

    LessonBuilder beam(Spot to) {
        beams.add(to);
        return this;
    }

    ChalkDrawing drawing() {
        return drawing;
    }
}
