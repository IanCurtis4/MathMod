package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A line that bends, known by the rule that keeps the chalk on it and never by straight pieces. Two curves with the same rule
 * are the same one, whoever drew them.
 */
public sealed interface Curve {
    /** Where the chalk is at a moment, from 0 to 1. */
    Spot at(double moment);

    /** True when it ends where it starts. */
    boolean closed();

    /** What it is called in the texts and in files. */
    String id();

    /** The numbers that say all of it. */
    List<Double> numbers();

    boolean same(Curve other);

    /** The same one after so many quarters of a turn around the Anchor, clockwise. */
    Curve turned(int quarters);

    /** False for one too thin or too small to be seen as a curve. */
    boolean drawable();

    /** What the string went around. */
    List<Spot> nails();

    /** Everything that is measured along it, which is worked out once. */
    default CurveTrace trace() {
        return CurveTrace.of(this);
    }

    /** All of it in one line, for files, for the players and for programs. */
    default String text() {
        StringBuilder text = new StringBuilder(id());
        numbers().forEach(number -> text.append(' ').append(number));
        return text.toString();
    }

    /** @return nothing for a text that says no curve that could be drawn */
    static Optional<Curve> read(String text) {
        String[] words = text.split(" ");
        List<Double> numbers = new ArrayList<>();
        try {
            for (int i = 1; i < words.length; i++) {
                double number = Double.parseDouble(words[i]);
                if (!(Math.abs(number) <= 1024.0D)) {
                    return Optional.empty();
                }
                numbers.add(number);
            }
        } catch (NumberFormatException wrong) {
            return Optional.empty();
        }
        Curve curve = words[0].equals(Ellipse.ID) && numbers.size() == 5
                ? new Ellipse(new Spot(numbers.get(0), numbers.get(1)), new Spot(numbers.get(2), numbers.get(3)), numbers.get(4)) : null;
        return Optional.ofNullable(curve).filter(Curve::drawable);
    }

    private static Spot turned(Spot spot, int quarters) {
        return switch (Math.floorMod(quarters, 4)) {
            case 1 -> new Spot(-spot.z(), spot.x());
            case 2 -> new Spot(-spot.x(), -spot.z());
            case 3 -> new Spot(spot.z(), -spot.x());
            default -> spot;
        };
    }

    /**
     * A string with its ends on two nails, and the chalk that keeps it tight. Both ways to the nails are always as long together.
     *
     * @param string the length of the string
     */
    record Ellipse(Spot one, Spot other, double string) implements Curve {
        static final String ID = "ellipse";

        /** Which nail was first makes no difference. */
        public Ellipse {
            if (one.x() > other.x() || one.x() == other.x() && one.z() > other.z()) {
                Spot first = one;
                one = other;
                other = first;
            }
        }

        /** The string that reaches from both nails to a spot. */
        public static Ellipse through(Spot one, Spot other, Spot spot) {
            return new Ellipse(one, other, one.distanceTo(spot) + spot.distanceTo(other));
        }

        /** Half of its length. */
        public double half() {
            return string / 2.0D;
        }

        /** Half of its width. */
        public double halfWidth() {
            double nail = one.distanceTo(other) / 2.0D;
            return Math.sqrt(Math.max(0.0D, half() * half() - nail * nail));
        }

        @Override
        public Spot at(double moment) {
            double apart = one.distanceTo(other);
            double dx = (other.x() - one.x()) / apart;
            double dz = (other.z() - one.z()) / apart;
            double along = Math.cos(Math.PI * 2.0D * moment) * half();
            double aside = Math.sin(Math.PI * 2.0D * moment) * halfWidth();
            return new Spot((one.x() + other.x()) / 2.0D + dx * along - dz * aside, (one.z() + other.z()) / 2.0D + dz * along + dx * aside);
        }

        @Override
        public boolean closed() {
            return true;
        }

        @Override
        public String id() {
            return ID;
        }

        @Override
        public List<Double> numbers() {
            return List.of(one.x(), one.z(), other.x(), other.z(), string);
        }

        @Override
        public List<Spot> nails() {
            return List.of(one, other);
        }

        @Override
        public boolean same(Curve curve) {
            return curve instanceof Ellipse ellipse && Math.abs(string - ellipse.string) < Spot.SAME
                    && (one.same(ellipse.one) && other.same(ellipse.other) || one.same(ellipse.other) && other.same(ellipse.one));
        }

        @Override
        public Curve turned(int quarters) {
            return new Ellipse(Curve.turned(one, quarters), Curve.turned(other, quarters), string);
        }

        @Override
        public boolean drawable() {
            return one.distanceTo(other) >= ChalkDrawing.MIN_SIZE && halfWidth() >= ChalkDrawing.MIN_SIZE;
        }
    }
}
