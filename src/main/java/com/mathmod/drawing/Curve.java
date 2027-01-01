package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleFunction;
import java.util.stream.Stream;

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

    /** In how many pieces it is looked at first. Only one with many bends needs more than the others. */
    default int parts() {
        return 512;
    }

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
        if (text.startsWith(Traced.ID + " ")) {
            return Machine.read(text.substring(Traced.ID.length() + 1)).<Curve>map(Traced::new).filter(Curve::drawable);
        }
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
        Curve curve = null;
        if (numbers.size() >= 5) {
            Spot one = new Spot(numbers.get(0), numbers.get(1));
            Spot other = new Spot(numbers.get(2), numbers.get(3));
            curve = words[0].equals(Ellipse.ID) && numbers.size() == 5 ? new Ellipse(one, other, numbers.get(4))
                    : words[0].equals(Parabola.ID) && numbers.size() == 5 ? new Parabola(one, other, numbers.get(4))
                    : words[0].equals(Hyperbola.ID) && numbers.size() == 6 ? new Hyperbola(one, other, numbers.get(4), numbers.get(5)) : null;
        }
        if (words[0].equals(Wheels.ID)) {
            curve = Wheels.read(numbers);
        }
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

    /** How far an open curve goes to each side when nobody says it: as far as the drawing does. */
    private static double widest(DoubleFunction<Curve> curves) {
        double side = 0.0D;
        double over = 4.0D * ChalkDrawing.UNITS;
        for (int i = 0; i < 40; i++) {
            double middle = (side + over) / 2.0D;
            Curve curve = curves.apply(middle);
            if (Stream.of(curve.at(0.0D), curve.at(1.0D)).allMatch(end -> Math.max(Math.abs(end.x()), Math.abs(end.z())) <= ChalkDrawing.UNITS)) {
                side = middle;
            } else {
                over = middle;
            }
        }
        return side;
    }

    /** Blocks from one spot to another along the line from a third one to a fourth. */
    private static double along(Spot from, Spot to, Spot start, Spot end) {
        return ((to.x() - from.x()) * (end.x() - start.x()) + (to.z() - from.z()) * (end.z() - start.z())) / start.distanceTo(end);
    }

    /** From a spot, some blocks along the way between two others, and some to the right of it. */
    private static Spot moved(Spot spot, Spot start, Spot end, double along, double aside) {
        double length = start.distanceTo(end);
        double dx = (end.x() - start.x()) / length;
        double dz = (end.z() - start.z()) / length;
        return new Spot(spot.x() + dx * along - dz * aside, spot.z() + dz * along + dx * aside);
    }

    /**
     * A string as long as the leg of a set square that slides along a straight line, from the end of that leg to a nail. What is left
     * of the leg, from the chalk to the line, is always as long as the string from the chalk to the nail.
     *
     * @param foot the place of the line that is nearest to the nail
     * @param side how far it goes to each side of the nail, along the line
     */
    record Parabola(Spot nail, Spot foot, double side) implements Curve {
        static final String ID = "parabola";

        /** As far as a spot on both sides. One right before the nail says nothing, and then it goes on to the edge of the drawing. */
        public static Parabola until(Spot nail, Spot foot, Spot spot) {
            if (nail.distanceTo(foot) < ChalkDrawing.MIN_SIZE) {
                return new Parabola(nail, foot, 0.0D);
            }
            double ahead = along(foot, spot, foot, nail);
            double side = Math.sqrt(Math.max(0.0D, foot.distanceTo(spot) * foot.distanceTo(spot) - ahead * ahead));
            return new Parabola(nail, foot, side >= ChalkDrawing.MIN_SIZE ? side : widest(wide -> new Parabola(nail, foot, wide)));
        }

        @Override
        public Spot at(double moment) {
            double aside = side * (2.0D * moment - 1.0D);
            double apart = nail.distanceTo(foot);
            return moved(foot, foot, nail, (aside * aside / apart + apart) / 2.0D, aside);
        }

        @Override
        public boolean closed() {
            return false;
        }

        @Override
        public String id() {
            return ID;
        }

        @Override
        public List<Double> numbers() {
            return List.of(nail.x(), nail.z(), foot.x(), foot.z(), side);
        }

        @Override
        public List<Spot> nails() {
            return List.of(nail);
        }

        @Override
        public boolean same(Curve curve) {
            return curve instanceof Parabola other && nail.same(other.nail) && foot.same(other.foot) && Math.abs(side - other.side) < Spot.SAME;
        }

        @Override
        public Curve turned(int quarters) {
            return new Parabola(Curve.turned(nail, quarters), Curve.turned(foot, quarters), side);
        }

        @Override
        public boolean drawable() {
            return nail.distanceTo(foot) >= ChalkDrawing.MIN_SIZE && side >= ChalkDrawing.MIN_SIZE;
        }
    }

    /**
     * A ruler that turns around the far nail, and a string from its end to the near one. The chalk is always as much farther from one
     * nail than from the other. The same with both nails the other way around is the other branch.
     *
     * @param more how much farther it is from the far nail
     * @param side how far it goes to each side of the line through the nails
     */
    record Hyperbola(Spot near, Spot far, double more, double side) implements Curve {
        static final String ID = "hyperbola";

        /** The branch through a spot, up to there on both sides. One between the nails lets it go on to the edge of the drawing. */
        public static Hyperbola through(Spot one, Spot other, Spot spot) {
            boolean first = one.distanceTo(spot) < other.distanceTo(spot);
            Spot near = first ? one : other;
            Spot far = first ? other : one;
            double more = far.distanceTo(spot) - near.distanceTo(spot);
            double apart = near.distanceTo(far);
            if (apart - more < ChalkDrawing.MIN_SIZE || more < ChalkDrawing.MIN_SIZE) {
                return new Hyperbola(near, far, more, 0.0D);
            }
            double ahead = along(far, spot, far, near);
            double side = Math.sqrt(Math.max(0.0D, far.distanceTo(spot) * far.distanceTo(spot) - ahead * ahead));
            return new Hyperbola(near, far, more, side >= ChalkDrawing.MIN_SIZE ? side : widest(wide -> new Hyperbola(near, far, more, wide)));
        }

        private double opening() {
            double nail = near.distanceTo(far) / 2.0D;
            return Math.sqrt(Math.max(0.0D, nail * nail - more * more / 4.0D));
        }

        @Override
        public Spot at(double moment) {
            double share = side / opening();
            double turn = Math.log(share + Math.sqrt(share * share + 1.0D)) * (2.0D * moment - 1.0D);
            return moved(far.toward(near, 0.5D), far, near, more / 2.0D * Math.cosh(turn), opening() * Math.sinh(turn));
        }

        @Override
        public boolean closed() {
            return false;
        }

        @Override
        public String id() {
            return ID;
        }

        @Override
        public List<Double> numbers() {
            return List.of(near.x(), near.z(), far.x(), far.z(), more, side);
        }

        @Override
        public List<Spot> nails() {
            return List.of(near, far);
        }

        @Override
        public boolean same(Curve curve) {
            return curve instanceof Hyperbola other && near.same(other.near) && far.same(other.far) && Math.abs(more - other.more) < Spot.SAME && Math.abs(side - other.side) < Spot.SAME;
        }

        @Override
        public Curve turned(int quarters) {
            return new Hyperbola(Curve.turned(near, quarters), Curve.turned(far, quarters), more, side);
        }

        @Override
        public boolean drawable() {
            return more >= ChalkDrawing.MIN_SIZE && near.distanceTo(far) - more >= ChalkDrawing.MIN_SIZE && side >= ChalkDrawing.MIN_SIZE;
        }
    }

    /**
     * An arm that turns evenly.
     *
     * @param speed whole turns until the curve is closed. Less than 0 is the other way
     * @param arm   from the middle to the end of it at the start, in blocks
     */
    record Turn(int speed, Spot arm) {
        /** The end of it at a moment, when its middle is at a spot. */
        public Spot from(Spot middle, double moment) {
            double angle = Math.PI * 2.0D * speed * moment;
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            return new Spot(middle.x() + arm.x() * cos - arm.z() * sin, middle.z() + arm.x() * sin + arm.z() * cos);
        }

        public double size() {
            return arm.distanceTo(Spot.CENTER);
        }
    }

    /**
     * Arms that turn, each on the end of the one before, and the chalk on the last. A toothed wheel in a ring is two of them. Whole
     * turns close it, and the order of the arms makes no difference.
     */
    record Wheels(Spot center, List<Turn> turns) implements Curve {
        static final String ID = "wheels";
        /** The fastest arm that keeps its bends wider than the chalk. */
        static final int FASTEST = 32;
        public static final int MOST_TURNS = 16;
        private static final int PARTS_PER_TURN = 48;

        /** The longest arm first, and that one clockwise. */
        public Wheels {
            List<Turn> sorted = new ArrayList<>(turns);
            sorted.sort(Comparator.<Turn>comparingLong(turn -> -Math.round(turn.size() / Spot.SAME)).thenComparingInt(turn -> Math.abs(turn.speed())).thenComparingInt(Turn::speed));
            turns = List.copyOf(!sorted.isEmpty() && sorted.getFirst().speed() < 0 ? sorted.stream().map(turn -> new Turn(-turn.speed(), turn.arm())).toList() : sorted);
        }

        private static Wheels read(List<Double> numbers) {
            if (numbers.size() < 2 || numbers.size() % 3 != 2) {
                return null;
            }
            List<Turn> turns = new ArrayList<>();
            for (int i = 2; i < numbers.size(); i += 3) {
                turns.add(new Turn((int) Math.round(numbers.get(i)), new Spot(numbers.get(i + 1), numbers.get(i + 2))));
            }
            return new Wheels(new Spot(numbers.get(0), numbers.get(1)), turns);
        }

        /** How often it goes around its middle. */
        public int laps() {
            return turns.getFirst().speed();
        }

        /** How many times the same piece comes again on the way, for two arms. */
        public int points() {
            return Math.abs(turns.get(0).speed() - turns.get(1).speed());
        }

        @Override
        public Spot at(double moment) {
            Spot spot = center;
            for (Turn turn : turns) {
                spot = turn.from(spot, moment);
            }
            return spot;
        }

        @Override
        public int parts() {
            return Math.max(512, PARTS_PER_TURN * turns.stream().mapToInt(turn -> Math.abs(turn.speed())).max().orElse(0));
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
            List<Double> numbers = new ArrayList<>(List.of(center.x(), center.z()));
            turns.forEach(turn -> numbers.addAll(List.of((double) turn.speed(), turn.arm().x(), turn.arm().z())));
            return List.copyOf(numbers);
        }

        @Override
        public List<Spot> nails() {
            return List.of(center);
        }

        /** It may start anywhere on it, so the other one is looked at from each moment at which one of its arms points the same way. */
        @Override
        public boolean same(Curve curve) {
            if (!(curve instanceof Wheels other) || !center.same(other.center) || turns.size() != other.turns.size()) {
                return false;
            }
            for (int way : new int[]{1, -1}) {
                Turn first = turns.getFirst();
                Turn like = other.of(first.speed() * way);
                for (int i = 0; like != null && i < Math.abs(first.speed()); i++) {
                    double start = (Spot.CENTER.angleTo(like.arm()) - Spot.CENTER.angleTo(first.arm()) + Math.PI * 2.0D * i) / (Math.PI * 2.0D * first.speed());
                    if (turns.stream().allMatch(turn -> other.of(turn.speed() * way) != null && turn.from(Spot.CENTER, start).same(other.of(turn.speed() * way).arm()))) {
                        return true;
                    }
                }
            }
            return false;
        }

        private Turn of(int speed) {
            return turns.stream().filter(turn -> turn.speed() == speed).findFirst().orElse(null);
        }

        @Override
        public Curve turned(int quarters) {
            return new Wheels(Curve.turned(center, quarters), turns.stream().map(turn -> new Turn(turn.speed(), Curve.turned(turn.arm(), quarters))).toList());
        }

        @Override
        public boolean drawable() {
            return turns.size() >= 2 && turns.size() <= MOST_TURNS && turns.getFirst().size() >= ChalkDrawing.MIN_SIZE
                    && turns.stream().allMatch(turn -> turn.speed() != 0 && Math.abs(turn.speed()) <= FASTEST && turn.size() > Spot.SAME)
                    && turns.stream().mapToInt(Turn::speed).distinct().count() == turns.size();
        }
    }

    /** What a machine draws whose pieces somebody put together. Its text says each of them, so whoever gets the curve also gets the machine. */
    record Traced(Machine machine) implements Curve {
        static final String ID = "traced";
        /** Turns of all its bends together, before they are closer than the chalk is wide. */
        public static final int MOST_TURNS = 24;
        private static final int PARTS_PER_TURN = 48;
        private static final int LOOKS = 64;

        @Override
        public Spot at(double moment) {
            return machine.way().at(closed() ? moment - Math.floor(moment) : moment);
        }

        @Override
        public int parts() {
            return Math.max(512, (int) Math.ceil(PARTS_PER_TURN * machine.way().turns()));
        }

        @Override
        public boolean closed() {
            return machine.way().closed();
        }

        @Override
        public String id() {
            return ID;
        }

        /** Its text says it better. */
        @Override
        public List<Double> numbers() {
            return List.of();
        }

        @Override
        public String text() {
            return ID + " " + machine.text();
        }

        @Override
        public List<Spot> nails() {
            return List.of();
        }

        /** Two machines may draw the same. */
        @Override
        public boolean same(Curve curve) {
            if (!(curve instanceof Traced other) || machine.equals(other.machine)) {
                return curve instanceof Traced;
            }
            if (closed() != other.closed() || Math.abs(trace().length() - other.trace().length()) > Spot.SAME) {
                return false;
            }
            for (int i = 0; i <= LOOKS; i++) {
                if (other.trace().distanceTo(at((double) i / LOOKS)) > Spot.SAME) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public Curve turned(int quarters) {
            return new Traced(machine.turned(quarters));
        }

        @Override
        public boolean drawable() {
            return !machine.isEmpty() && machine.way().starts() && machine.way().turns() <= MOST_TURNS && trace().length() >= ChalkDrawing.MIN_SIZE;
        }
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
