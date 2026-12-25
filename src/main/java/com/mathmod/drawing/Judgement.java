package com.mathmod.drawing;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Up to three circles, each a condition, and the symbols between them. Where a symbol stands is what it says: inside a
 * circle it asks for that condition, and outside for the lack of it. The same symbol in many places asks for any of them.
 * Every value goes from 0, which is no, to 8.
 *
 * @param outcomes what stands in each place, in the order it was drawn
 */
public record Judgement(List<Condition> conditions, List<Outcome> outcomes) {
    public static final int MAX_CONDITIONS = 3;
    /** The most a value can be. */
    public static final int YES = Mark.MOST_DOTS;

    /** Where a condition takes its value from. */
    public sealed interface Source {
        /** The chalk line that touches its circle. */
        record Wire() implements Source {
        }

        /**
         * What the store of the network has.
         *
         * @param stacks how many make a full yes, or 0 when a single unit does
         */
        record Stored(Mark what, int stacks) implements Source {
        }

        record Named(Seal seal) implements Source {
        }
    }

    public record Condition(Stroke.Circle circle, Source source) {
    }

    /** @param inside for each condition, in order, whether the symbol stands inside of it */
    public record Outcome(Errand.Result result, Spot spot, List<Boolean> inside) {
        public Outcome {
            inside = List.copyOf(inside);
        }
    }

    public Judgement {
        conditions = List.copyOf(conditions);
        outcomes = List.copyOf(outcomes);
    }

    /** @param values one for each condition, from 0 to 8 */
    public Map<Errand.Result, Integer> judge(List<Integer> values) {
        Map<Errand.Result, Integer> judged = new LinkedHashMap<>();
        for (Outcome outcome : outcomes) {
            int least = YES;
            for (int i = 0; i < conditions.size(); i++) {
                least = Math.min(least, outcome.inside().get(i) ? values.get(i) : YES - values.get(i));
            }
            judged.merge(outcome.result(), least, Math::max);
        }
        return judged;
    }

    /** A count as a value. It is only 8 once the goal is met, so what is missing is never rounded away. */
    public static int value(long count, long goal) {
        return count >= goal ? YES : Math.min(YES - 1, (int) (Math.max(0L, count) * (double) YES / goal));
    }

    /** The circles that can be conditions: chalk, not around the Anchor, and not the ring of a symbol that is an outcome. */
    static List<Stroke.Circle> circles(ChalkDrawing drawing) {
        return drawing.strokes().stream()
                .filter(stroke -> !stroke.guide())
                .filter(Stroke.Circle.class::isInstance)
                .map(Stroke.Circle.class::cast)
                .filter(circle -> !circle.center().same(Spot.CENTER))
                .filter(circle -> drawing.markAt(circle.center(), Spot.SAME)
                        .filter(mark -> mark.sign().group() == Sign.Group.BECOMES && Seal.of(drawing, mark).isEmpty()).isEmpty())
                .toList();
    }

    /** True for circles away from the middle with no straight chalk but the stars of names: nothing else is drawn like that. */
    public static boolean drawn(ChalkDrawing drawing) {
        List<Stroke.Circle> circles = circles(drawing);
        if (circles.isEmpty()) {
            return false;
        }
        List<Stroke.Line> lines = drawing.strokes().stream()
                .filter(stroke -> !stroke.guide())
                .filter(Stroke.Line.class::isInstance)
                .map(Stroke.Line.class::cast)
                .toList();
        if (lines.isEmpty()) {
            return true;
        }
        List<DrawnFigures.Figure> stars = Stream.concat(circles.stream().map(Stroke.Circle::center),
                        Stream.concat(Stream.of(Spot.CENTER), drawing.marks().stream().map(Mark::spot)))
                .flatMap(middle -> DrawnFigures.figures(drawing, middle).stream())
                .filter(figure -> figure.step() > 1)
                .toList();
        return lines.stream().allMatch(line -> stars.stream().anyMatch(star -> isSide(line, star)));
    }

    /** True for a line of the star that makes a name of the symbol on the Anchor. */
    static boolean ofStar(ChalkDrawing drawing, Stroke.Line line) {
        return DrawnFigures.figures(drawing, Spot.CENTER).stream().anyMatch(figure -> figure.step() > 1 && isSide(line, figure));
    }

    private static boolean isSide(Stroke.Line line, DrawnFigures.Figure star) {
        for (int i = 0; i < star.corners(); i++) {
            Stroke.Line side = new Stroke.Line(star.corner(i), star.corner(i + star.step()), false);
            if (side.distanceTo(line.from()) < Spot.SAME && side.distanceTo(line.to()) < Spot.SAME) {
                return true;
            }
        }
        return false;
    }
}
