package com.mathmod.guide;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.structure.Cell;

import java.util.List;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

/** How one drawing is made, step by step, and what it does. */
public record Lesson(String id, Group group, List<Step> steps) {
    /** In the order in which they are learned. */
    public enum Group { FIGURES, CIRCLES, RITUALS, GREAT, NETWORK }

    public Lesson {
        steps = List.copyOf(steps);
    }

    public String titleKey() {
        return "guide.mathmod." + id + ".title";
    }

    public String textKey(int step) {
        return "guide.mathmod." + id + "." + (step + 1);
    }

    /** Blocks from the Anchor to the farthest thing on the floor. */
    public int reach() {
        return (int) Math.ceil(steps.stream().flatMapToDouble(step -> DoubleStream.concat(DoubleStream.concat(
                step.after().strokes().stream().filter(stroke -> !stroke.guide()).mapToDouble(Lesson::extent),
                Stream.concat(step.after().marks().stream().map(Mark::spot),
                        Stream.concat(step.points().stream(), step.show().actors().stream().flatMap(actor -> Stream.of(actor.from(), actor.to())))).mapToDouble(Lesson::extent)),
                step.puts().stream().map(Step.Put::cell).mapToDouble(cell -> Math.max(Math.abs(cell.x()), Math.abs(cell.z()))))).max().orElse(1.0D));
    }

    /** Layers of blocks from the floor up. */
    public int height() {
        return steps.stream().flatMap(step -> step.puts().stream()).map(Step.Put::cell).mapToInt(Cell::y).filter(y -> y > 0).max().orElse(0) + 1;
    }

    private static double extent(Stroke stroke) {
        return switch (stroke) {
            case Stroke.Line line -> Math.max(extent(line.from()), extent(line.to()));
            case Stroke.Circle circle -> extent(circle.center()) + circle.radius();
            case Stroke.Bend bend -> bend.curve().trace().extent();
        };
    }

    private static double extent(Spot spot) {
        return Math.max(Math.abs(spot.x()), Math.abs(spot.z()));
    }
}
