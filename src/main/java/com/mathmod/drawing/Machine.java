package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Pieces that carry a chalk when one crank turns. Each row moves it to its own side, the first piece of a row does that, and each
 * of the others pushes the one before it. The row on top turns the arm that holds all of it. The crank goes half a turn to each
 * side, from -1 to 1, and the chalk is counted from the Anchor.
 *
 * @param both false when the crank only goes ahead, from 0 to 1
 * @param rows the pieces of each row, from the crank outwards. Only rows with a piece
 */
public record Machine(boolean both, Map<Row, List<Piece>> rows) {
    /** The farthest place of a hole and of a roller. */
    public static final int NOTCHES = 8;
    /** Pieces in a row that are read from a text. What may be built is {@code tracer.longest_row}. */
    public static final int MOST_PIECES = 8;
    /** How much faster a roller goes for each block that it is pushed. */
    private static final double PUSHED = 2.0D;
    /** Looks from the middle of the crank to one of its ends. */
    private static final int STEPS = 512;
    /** Nothing that comes this far comes back to the drawing in time. */
    private static final double LOST = 4096.0D;

    /** The sides in the order of the clock, and then the one on top. */
    public enum Row {
        NORTH, EAST, SOUTH, WEST, UP;

        String letter() {
            return name().substring(0, 1).toLowerCase(Locale.ROOT);
        }

        Row turned(int quarters) {
            return this == UP ? UP : values()[Math.floorMod(ordinal() + quarters, 4)];
        }
    }

    public sealed interface Piece {
    }

    /**
     * A wheel with a hole. What counts is how far the hole is to the side of the row.
     *
     * @param hole steps from its middle
     * @param side where the hole is when the crank is in the middle, clockwise from north
     */
    public record Wheel(int hole, int side) implements Piece {
    }

    /**
     * A plate that turns with the crank, and a roller on it that goes faster the farther it is from the middle.
     *
     * @param notch where the roller stands when nothing pushes it
     * @param tied  true when its own way pushes it too
     */
    public record Plate(int notch, boolean tied) implements Piece {
    }

    /** A plate with an edge cut by a Cipher: how far it pushes for each number from 0 to 8. */
    public record Cam(List<Integer> heights) implements Piece {
        public Cam {
            heights = List.copyOf(heights);
            if (heights.size() != NOTCHES + 1) {
                throw new IllegalArgumentException("A cut edge has " + (NOTCHES + 1) + " heights");
            }
        }

        double at(double number) {
            double place = Math.min(NOTCHES, Math.abs(number));
            int before = Math.min(NOTCHES - 1, (int) place);
            return heights.get(before) + (heights.get(before + 1) - heights.get(before)) * (place - before);
        }
    }

    public Machine {
        EnumMap<Row, List<Piece>> kept = new EnumMap<>(Row.class);
        rows.forEach((row, pieces) -> {
            if (!pieces.isEmpty()) {
                kept.put(row, List.copyOf(pieces));
            }
        });
        rows = java.util.Collections.unmodifiableMap(kept);
    }

    public boolean isEmpty() {
        return rows.keySet().stream().allMatch(row -> row == Row.UP);
    }

    /** The same machine on a floor that is turned by so many quarters, clockwise. */
    public Machine turned(int quarters) {
        Map<Row, List<Piece>> next = new EnumMap<>(Row.class);
        rows.forEach((row, pieces) -> next.put(row.turned(quarters), row == Row.UP ? pieces
                : pieces.stream().map(piece -> piece instanceof Wheel wheel ? new Wheel(wheel.hole(), Math.floorMod(wheel.side() + quarters, 4)) : piece).toList()));
        return new Machine(both, next);
    }

    // ---- as a text

    /** Such as {@code both e=p8 n=w3n,p2}. Files have it like this too. */
    public String text() {
        StringBuilder text = new StringBuilder(both ? "both" : "ahead");
        rows.forEach((row, pieces) -> text.append(' ').append(row.letter()).append('=').append(String.join(",", pieces.stream().map(Machine::text).toList())));
        return text.toString();
    }

    private static String text(Piece piece) {
        return switch (piece) {
            case Wheel wheel -> "w" + wheel.hole() + Row.values()[wheel.side()].letter();
            case Plate plate -> (plate.tied() ? "t" : "p") + plate.notch();
            case Cam cam -> "c" + String.join("", cam.heights().stream().map(String::valueOf).toList());
        };
    }

    public static Optional<Machine> read(String text) {
        String[] words = text.split(" ");
        if (!words[0].equals("both") && !words[0].equals("ahead")) {
            return Optional.empty();
        }
        Map<Row, List<Piece>> rows = new EnumMap<>(Row.class);
        for (int i = 1; i < words.length; i++) {
            String word = words[i];
            Row row = null;
            for (Row any : Row.values()) {
                row = word.startsWith(any.letter() + "=") ? any : row;
            }
            if (row == null || rows.containsKey(row)) {
                return Optional.empty();
            }
            List<Piece> pieces = new ArrayList<>();
            for (String said : word.substring(2).split(",", -1)) {
                Piece piece = piece(said);
                if (piece == null || pieces.size() == MOST_PIECES) {
                    return Optional.empty();
                }
                pieces.add(piece);
            }
            rows.put(row, pieces);
        }
        return Optional.of(new Machine(words[0].equals("both"), rows));
    }

    private static Piece piece(String said) {
        if (said.matches("w[0-8][nesw]")) {
            return new Wheel(said.charAt(1) - '0', "nesw".indexOf(said.charAt(2)));
        }
        if (said.matches("[pt]-?[0-8]")) {
            return new Plate(Integer.parseInt(said.substring(1)), said.charAt(0) == 't');
        }
        return said.matches("c[0-8]{9}") ? new Cam(said.substring(1).chars().mapToObj(digit -> digit - '0').toList()) : null;
    }

    // ---- how it moves

    /** How far a piece pushes at each place of the crank. */
    private interface Push {
        double at(double crank);
    }

    /** All of it, worked out once. */
    public Way way() {
        return Way.of(this);
    }

    private Push push(Row row) {
        List<Piece> pieces = rows.getOrDefault(row, List.of());
        Push push = null;
        for (int i = pieces.size() - 1; i >= 0; i--) {
            Push behind = push;
            push = switch (pieces.get(i)) {
                // The crank alone turns it as a roller on the first notch would.
                case Wheel wheel -> crank -> wheel.hole() * Math.cos(Math.PI * ((behind == null ? crank : behind.at(crank)) + (wheel.side() - side(row)) / 2.0D));
                case Cam cam -> crank -> cam.at(behind == null ? crank * NOTCHES : behind.at(crank));
                case Plate plate -> new Rolled(plate, behind, both);
            };
        }
        return push;
    }

    private static int side(Row row) {
        return row == Row.UP ? 0 : row.ordinal();
    }

    /**
     * The way of a roller: at each moment it goes as fast as it is far from the middle of its plate. It is added up in small steps
     * from the middle of the crank, and between two of them the curve has the right place and the right speed at both ends.
     */
    private static final class Rolled implements Push {
        private final double[] places = new double[2 * STEPS + 1];
        private final double[] speeds = new double[2 * STEPS + 1];
        private final Plate plate;
        private final Push behind;

        Rolled(Plate plate, Push behind, boolean both) {
            this.plate = plate;
            this.behind = behind;
            speeds[STEPS] = speed(0.0D, 0.0D);
            for (int way : both ? new int[]{1, -1} : new int[]{1}) {
                double step = (double) way / STEPS;
                for (int i = 0; i < STEPS; i++) {
                    int here = STEPS + way * i;
                    double crank = i * step;
                    double from = places[here];
                    double one = speed(crank, from);
                    double two = speed(crank + step / 2.0D, from + one * step / 2.0D);
                    double three = speed(crank + step / 2.0D, from + two * step / 2.0D);
                    double four = speed(crank + step, from + three * step);
                    places[here + way] = Math.clamp(from + (one + 2.0D * two + 2.0D * three + four) * step / 6.0D, -LOST, LOST);
                    speeds[here + way] = speed(crank + step, places[here + way]);
                }
            }
        }

        private double speed(double crank, double place) {
            return plate.notch() + PUSHED * ((behind == null ? 0.0D : behind.at(crank)) + (plate.tied() ? place : 0.0D));
        }

        @Override
        public double at(double crank) {
            double place = (Math.clamp(crank, -1.0D, 1.0D) + 1.0D) * STEPS;
            int before = Math.min(2 * STEPS - 1, (int) place);
            double part = place - before;
            double rest = 1.0D - part;
            return places[before] * (1.0D + 2.0D * part) * rest * rest + places[before + 1] * part * part * (3.0D - 2.0D * part)
                    + (speeds[before] * part * rest * rest - speeds[before + 1] * part * part * rest) / STEPS;
        }
    }

    /** Where the chalk goes, and what part of the turn of the crank counts. */
    public static final class Way {
        private static final int KNOWN = 128;
        private static final Map<Machine, Way> WAYS = new LinkedHashMap<>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Machine, Way> eldest) {
                return size() > KNOWN;
            }
        };
        /** Two places that are the same for the numbers. */
        private static final double SAME = 1.0E-6D;
        private static final int LOOKS = 96;

        private final Map<Row, Push> pushes = new EnumMap<>(Row.class);
        private double from;
        private double to;
        private final boolean closed;
        private final double turns;

        private Way(Machine machine) {
            for (Row row : machine.rows.keySet()) {
                pushes.put(row, machine.push(row));
            }
            to = edge(1);
            from = machine.both ? edge(-1) : 0.0D;
            boolean closed = false;
            if (to > from) {
                double all = to - from;
                // With even turns it may have gone the same way more than once.
                for (int times = 2 * NOTCHES; times > 1 && !closed; times--) {
                    double once = all / times;
                    if (like(from, 1, from + once, 1, all - once)) {
                        to = from + once;
                        closed = true;
                    }
                }
                closed |= place(from).distanceTo(place(to)) < SAME;
                // Nor does it draw a way again when it only comes back on it.
                double once = to - from;
                for (int i = 0; i < 16; i++) {
                    double turn = closed ? from + once * i / 16.0D : (from + to) / 2.0D;
                    if (closed ? around(turn, once) : like(turn, 1, turn, -1, once / 2.0D)) {
                        from = turn;
                        to = turn + once / 2.0D;
                        closed = false;
                        break;
                    }
                }
            }
            this.closed = closed;
            this.turns = bends();
        }

        static Way of(Machine machine) {
            synchronized (WAYS) {
                return WAYS.computeIfAbsent(machine, Way::new);
            }
        }

        /** The chalk at a place of the crank. */
        public Spot place(double crank) {
            double x = at(Row.EAST, crank) - at(Row.WEST, crank);
            double z = at(Row.SOUTH, crank) - at(Row.NORTH, crank);
            if (!pushes.containsKey(Row.UP)) {
                return new Spot(x, z);
            }
            double angle = Math.PI * at(Row.UP, crank);
            return new Spot(x * Math.cos(angle) - z * Math.sin(angle), x * Math.sin(angle) + z * Math.cos(angle));
        }

        private double at(Row row, double crank) {
            Push push = pushes.get(row);
            return push == null ? 0.0D : push.at(crank);
        }

        private boolean inside(double crank) {
            Spot spot = place(crank);
            return Math.max(Math.abs(spot.x()), Math.abs(spot.z())) <= ChalkDrawing.UNITS + SAME;
        }

        /** How far the crank turns until the chalk leaves the drawing. */
        private double edge(int way) {
            for (int i = 0; i <= STEPS; i++) {
                if (inside((double) way * i / STEPS)) {
                    continue;
                }
                double in = Math.max(0.0D, (i - 1.0D) / STEPS);
                double out = (double) i / STEPS;
                for (int round = 0; round < 40; round++) {
                    double middle = (in + out) / 2.0D;
                    if (inside(way * middle)) {
                        in = middle;
                    } else {
                        out = middle;
                    }
                }
                return i == 0 ? 0.0D : way * in;
            }
            return way;
        }

        private boolean like(double one, int oneWay, double other, int otherWay, double length) {
            for (int i = 0; i <= LOOKS; i++) {
                double along = length * i / LOOKS;
                if (place(one + oneWay * along).distanceTo(place(other + otherWay * along)) > SAME) {
                    return false;
                }
            }
            return true;
        }

        /** The same for one that is closed, where a look past one end goes on at the other. */
        private boolean around(double turn, double once) {
            for (int i = 1; i <= LOOKS; i++) {
                double along = once / 2.0D * i / LOOKS;
                if (place(wrapped(turn + along, once)).distanceTo(place(wrapped(turn - along, once))) > SAME) {
                    return false;
                }
            }
            return true;
        }

        private double wrapped(double crank, double once) {
            return crank > to ? crank - once : crank < from ? crank + once : crank;
        }

        /** Full turns of its direction, all bends together. */
        private double bends() {
            if (!(to > from)) {
                return 0.0D;
            }
            int looks = 4 * STEPS;
            double all = 0.0D;
            double last = Double.NaN;
            Spot before = place(from);
            for (int i = 1; i <= looks; i++) {
                Spot here = place(from + (to - from) * i / looks);
                if (here.distanceTo(before) > SAME) {
                    double way = before.angleTo(here);
                    all += Double.isNaN(last) ? 0.0D : Math.abs(Math.IEEEremainder(way - last, 2.0D * Math.PI));
                    last = way;
                }
                before = here;
            }
            return all / (2.0D * Math.PI);
        }

        /** From 0 to 1 over the part that is drawn. */
        public Spot at(double moment) {
            // One that only comes back on itself may start in the middle of a turn.
            double crank = from + (to - from) * moment;
            return place(closed ? crank : crank > 1.0D ? crank - 2.0D : crank);
        }

        /** Where the chalk is when the crank is at this place, as a part of what is drawn, or nothing when it draws nothing there. */
        public Optional<Spot> chalk(double crank) {
            return inside(crank) ? Optional.of(place(crank)) : Optional.empty();
        }

        public boolean closed() {
            return closed;
        }

        public double turns() {
            return turns;
        }

        /** False when the chalk starts outside of the drawing. */
        public boolean starts() {
            return to > from;
        }

        /** The same stroke that another instrument would make, if it is one: a straight line, or a circle around the Anchor. */
        Optional<Stroke> plain(boolean guide, ChalkColor color, boolean waxed) {
            Spot start = at(0.0D);
            Spot end = at(1.0D);
            double radius = start.distanceTo(Spot.CENTER);
            double length = start.distanceTo(end);
            boolean round = closed && radius >= ChalkDrawing.MIN_SIZE;
            boolean straight = length >= ChalkDrawing.MIN_SIZE;
            double last = 0.0D;
            for (int i = 1; i <= LOOKS && (round || straight); i++) {
                Spot here = at((double) i / LOOKS);
                round = round && Math.abs(here.distanceTo(Spot.CENTER) - radius) < SAME;
                double along = straight ? ((here.x() - start.x()) * (end.x() - start.x()) + (here.z() - start.z()) * (end.z() - start.z())) / length : 0.0D;
                straight = straight && along > last - SAME && here.distanceTo(start.toward(end, along / length)) < SAME;
                last = along;
            }
            return straight ? Optional.of(new Stroke.Line(start, end, guide, color, waxed)) : round ? Optional.of(new Stroke.Circle(Spot.CENTER, radius, guide, color, waxed)) : Optional.empty();
        }
    }

    /** What it draws. Nothing when the chalk stands still, starts outside of the drawing, or bends too often for its own width. */
    public Optional<Stroke> stroke(boolean guide, ChalkColor color, boolean waxed) {
        if (isEmpty() || !way().starts()) {
            return Optional.empty();
        }
        return way().plain(guide, color, waxed).or(() -> Optional.of(new Curve.Traced(this)).filter(Curve::drawable).map(curve -> new Stroke.Bend(curve, guide, color, waxed)));
    }
}
