package com.mathmod.ruin;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.guide.Lessons;

/** What the sheets and the floor of a house say. Every one of these can be drawn by hand, and most are a lesson of the guide. */
public final class HouseDrawings {
    /** From the middle of a drawing on a sheet to its corners. */
    private static final double SIZE = 2.0D;

    private HouseDrawings() {
    }

    /** What stands at the end of a lesson, without guides. */
    public static ChalkDrawing lesson(String id) {
        return Lessons.of(id).steps().getLast().after().withoutGuides();
    }

    /** One item, or a group with a hash in front of it. */
    public static Mark matter(String id) {
        return new Mark(Spot.CENTER, Sign.MATTER, 0, id);
    }

    public static Mark sign(Sign sign) {
        return new Mark(Spot.CENTER, sign, 0);
    }

    private static Mark dots(int dots) {
        return new Mark(Spot.CENTER, Sign.AMOUNT, dots);
    }

    /** A line: this goes there. */
    public static ChalkDrawing carry(Mark what, Sign where) {
        Spot start = new Spot(0.0D, -SIZE);
        Spot end = new Spot(0.0D, SIZE);
        return with(with(ChalkDrawing.EMPTY.line(start, end, false).drawing(), start, what), end, sign(where));
    }

    /** A square: always so many eighths of a stack here. */
    public static ChalkDrawing keep(Mark what, int dots) {
        return figure(4, what, sign(Sign.HERE), dots(dots));
    }

    /** A square: this block is a part of the store. */
    public static ChalkDrawing store() {
        return figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK));
    }

    /** A hexagon: always so many eighths of a stack of it, made here. */
    public static ChalkDrawing make(String made, int dots) {
        return figure(6, matter(made), null, null, null, null, dots(dots));
    }

    /** A disc: one eighth of it is the disorder that it takes away. */
    public static ChalkDrawing purify(String what) {
        Spot start = new Spot(0.0D, -SIZE);
        Spot end = Spot.CENTER.at(SIZE, Math.PI * 1.75D);
        ChalkDrawing disc = ChalkDrawing.EMPTY.circle(Spot.CENTER, start, false).drawing().line(Spot.CENTER, start, false).drawing().line(Spot.CENTER, end, false).drawing();
        return with(with(with(disc, Spot.CENTER, sign(Sign.SPLIT)), start, matter(what)), end, sign(Sign.ENTROPY));
    }

    /** A hexagon: this burns, and becomes energy until so many eighths are full. */
    public static ChalkDrawing engine(String fuel, int dots) {
        return figure(6, sign(Sign.SPARK), null, null, matter(fuel), null, dots(dots));
    }

    /** What lies in a circle goes to the store. */
    public static ChalkDrawing gather(double radius) {
        return figure(3, sign(Sign.ANYTHING)).circle(Spot.CENTER, new Spot(radius, 0.0D), false).drawing()
                .mark(sign(Sign.HERE)).drawing();
    }

    /** The lamp of the lesson, which obeys foes that are near and not the night. */
    public static ChalkDrawing alarm() {
        ChalkDrawing night = lesson("night");
        Mark feels = night.marks().stream().filter(mark -> mark.sign() == Sign.NIGHT).findFirst().orElseThrow();
        ChalkDrawing door = lesson("door");
        Mark near = door.marks().stream().filter(mark -> mark.sign() == Sign.HERE && night.marks().stream().noneMatch(other -> other.spot().same(mark.spot()))).findFirst().orElseThrow();
        return with(with(night.without(feels), feels.spot(), sign(Sign.FOES)), near.spot(), sign(Sign.HERE));
    }

    /** Throws every foe into the air. */
    public static ChalkDrawing throwsFoes() {
        return figure(3, sign(Sign.FOES), sign(Sign.UP), new Mark(Spot.CENTER, Sign.IMPULSE, 8));
    }

    private static ChalkDrawing figure(int corners, Mark... marks) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY.figure(new Shape(corners, 1), Spot.CENTER, new Spot(0.0D, -SIZE), false, ChalkColor.WHITE).drawing();
        for (int i = 0; i < marks.length; i++) {
            if (marks[i] != null) {
                drawing = with(drawing, Spot.CENTER.at(SIZE, Math.PI * 2.0D * i / corners), marks[i]);
            }
        }
        return drawing;
    }

    private static ChalkDrawing with(ChalkDrawing drawing, Spot spot, Mark mark) {
        ChalkDrawing.Drawn drawn = drawing.mark(new Mark(spot, mark.sign(), mark.dots(), mark.matter()));
        if (drawn.problem() != null) {
            throw new IllegalStateException(mark + " at " + spot + ": " + drawn.problem());
        }
        return drawn.drawing();
    }
}
