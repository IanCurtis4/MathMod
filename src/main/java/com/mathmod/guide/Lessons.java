package com.mathmod.guide;

import com.mathmod.cipher.Gap;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.FallLine;
import com.mathmod.drawing.Machine;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.PlaceRead;
import com.mathmod.drawing.Rebound;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.Outline;
import com.mathmod.guide.Lesson.Group;
import com.mathmod.guide.Show.Body;
import com.mathmod.guide.Show.Place;
import com.mathmod.guide.Step.Put;
import com.mathmod.guide.Step.Tool;
import com.mathmod.ritual.Piece;
import com.mathmod.solid.Node;
import com.mathmod.structure.Cell;
import java.util.stream.Stream;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** All that the guide teaches. The words are in the language files, one text for each step. */
public final class Lessons {
    /** Four pillars, each a quarter of a turn from the last one around the high end. */
    public static final int[][] ORDER_PILLARS = {{10, 1}, {6, 3}, {4, -1}, {8, -3}};

    private static final String COAL = "minecraft:coal";
    private static final Stroke ACROSS = ChalkDrawing.DIRECTIONS.get(0);
    private static final Stroke DOWN = ChalkDrawing.DIRECTIONS.get(1);
    /** The middle of a chest that stands for the store of a network, beside the drawing. */
    private static final Place STORE = new Place(-4.0D, 0.5D, -3.0D);

    /** The rituals by the start of their translation key, and the lesson of each. */
    private static final Map<String, String> RITUALS = Map.ofEntries(
            Map.entry("ritual.mathmod.correspondence.title", "correspondence"), Map.entry("ritual.mathmod.network.title", "center"),
            Map.entry("ritual.mathmod.triangulation.title", "triangulation"), Map.entry("ritual.mathmod.choir.title", "choir"),
            Map.entry("ritual.mathmod.gnomon.title", "gnomon"), Map.entry("ritual.mathmod.block_haul.title", "haul"),
            Map.entry("ritual.mathmod.block_turn.title", "turn"), Map.entry("ritual.mathmod.sun.title", "sun"),
            Map.entry("ritual.mathmod.lathe.title", "lathe"), Map.entry("ritual.mathmod.plotter.title", "plotter"), Map.entry("ritual.mathmod.tracer.title", "tracer"), Map.entry("ritual.mathmod.contour.title", "contour"),
            Map.entry("great.mathmod.roll", "roll"), Map.entry("great.mathmod.ward", "ward"),
            Map.entry("great.mathmod.title", "ward"), Map.entry("great.mathmod.chamber", "chamber"),
            Map.entry("great.mathmod.nexus", "nexus"), Map.entry("great.mathmod.drill", "drill"),
            Map.entry("great.mathmod.descent", "descent"), Map.entry("great.mathmod.melting", "melting"), Map.entry("great.mathmod.spread", "spread"),
            Map.entry("great.mathmod.spread_push", "spread"), Map.entry("great.mathmod.spread_keep", "spread"));

    /** The ritual that a lesson is about, by the start of its translation key. Empty for one about anything else. */
    public static List<String> rituals(Lesson lesson) {
        return RITUALS.entrySet().stream().filter(entry -> entry.getValue().equals(lesson.id())).map(Map.Entry::getKey).toList();
    }

    /** The items that have a lesson of their own. A chalk of any color has the one of the plain chalk. */
    private static final Map<String, String> ITEMS = Map.ofEntries(
            Map.entry("ruler", "points"), Map.entry("drawing_compass", "triangle"), Map.entry("set_square", "square"), Map.entry("marking_string", "ellipse"), Map.entry("toothed_wheel", "wheels"), Map.entry("tracer_crank", "tracer"), Map.entry("hole_wheel", "tracer"), Map.entry("roller_plate", "tracer"), Map.entry("pocket_tracer", "tracer"), Map.entry("builders_hand", "builder"), Map.entry("chalk", "symbols"),
            Map.entry("rune_anchor", "jump"), Map.entry("ritual_sheet", "sheet"), Map.entry("witness_pedestal", "correspondence"), Map.entry("gnomon", "gnomon"),
            Map.entry("network_board", "center"), Map.entry("dregs", "disc"), Map.entry("dregs_heap", "order"), Map.entry("alloy_ingot", "melting"), Map.entry("plumb", "lighthouse"), Map.entry("chalk_node", "lighthouse"), Map.entry("chalk_bar", "lighthouse"), Map.entry("accumulator", "engine"));

    /** The symbol that the lesson about Ciphers gives to the circle that lifts. */
    public static final List<String> ARROW = List.of(
            "...#...",
            "..###..",
            ".#.#.#.",
            "...#...",
            "...#...",
            "...#...",
            ".......");

    /** The symbol of the circle that counts, in the lesson about what fits in a corner. */
    public static final List<String> FORK = List.of(
            "#.....#",
            "#.....#",
            "#.....#",
            "#######",
            "...#...",
            "...#...",
            ".......");
    private static final String COUNT_NAME = "Contar";
    private static final String HEAL_NAME = "Curar";

    private static final String THROWN = "minecraft:iron_ingot";
    /** How far the parabola of these lessons goes. */
    private static final Spot OPEN = new Spot(4.0D, 0.0D);

    public static final List<Lesson> ALL = List.of(
            points(), triangle(), square(), hexagon(), pentagon(), star(), parabola(), hyperbola(), rebound(), mirrors(), wheels(), tracer(), contour(), symbols(), hand(), crooked(), cipher(), fitting(), through(), act(), pass(),
            jump(), sweep(), lighthouse(), heeds(), rewrites(), itself(), doorway(), structure(), shoal(), twins(), world(), rooms(), plotter(), builder(), path(), ellipse(), bend(), place(), sum(), climb(), fall(), order(), luck(), state(), property(), sealSquare(), line(), sealedLine(), measure(), chain(),
            correspondence(), wake(), choir(), triangulation(), gnomon(), sun(), lathe(), fold(),
            roll(), ward(), outline(), motion(), spread(), chamber(), nexus(), drill(), descent(), melting(),
            center(), carry(), sheet(), keep(), make(), disc(), alloy(), engine(), height(), matter(), oven(), orderSquare(), beam(), judgement(), night(), door(), call(), gather(), haul(), turn(), list(), people(), maybe(), union());

    private Lessons() {
    }

    public static Lesson of(String id) {
        return ALL.stream().filter(lesson -> lesson.id().equals(id)).findFirst().orElseThrow();
    }

    /** @param item the name of an item of the mod */
    public static Optional<Lesson> about(String item) {
        return Optional.ofNullable(ITEMS.get(item.endsWith("_chalk") ? "chalk" : item)).map(Lessons::of);
    }

    /**
     * The lesson that is the most like a drawing.
     *
     * @param title the translation key of what the screen calls it
     */
    public static Lesson like(String title, ChalkDrawing drawing) {
        if (RITUALS.containsKey(title)) {
            return of(RITUALS.get(title));
        }
        if (AlloyDisc.of(drawing).isPresent()) {
            return of("alloy");
        }
        NetworkReading network = NetworkReading.of(drawing);
        if (network.found()) {
            Optional<String> felt = network.errands().stream().map(Lessons::felt).filter(Objects::nonNull).findFirst();
            if (felt.isPresent()) {
                return of(felt.get());
            }
            return of(network.list().flatMap(Listing::act).isPresent() ? "act" : network.list().isPresent() ? network.list().get().otherwise().isPresent() ? "maybe" : network.list().get().ofItems() ? "list" : "people" : network.judgement().isPresent() ? "judgement" : switch (network.errands().getFirst().kind()) {
                case CARRY, MOVE -> network.errands().getFirst().shines() ? "beam" : "carry";
                case STOCK -> network.errands().getFirst().stores() ? "center" : network.errands().getFirst().heats() ? "oven" : network.errands().getFirst().keepsOrder() ? "order_square" : "keep";
                case COUNT -> "judgement";
                case MAKE -> network.errands().getFirst().drops() ? "height" : network.errands().getFirst().burns() ? "engine" : network.errands().getFirst().condenses() ? "matter" : "make";
                case PART -> "disc";
            });
        }
        CircleReading circle = CircleReading.of(drawing);
        if (circle.found() && circle.notice().isPresent()) {
            return of("chain");
        }
        if (circle.found() && !circle.luck().sure()) {
            return of("luck");
        }
        if (circle.found() && FallLine.in(drawing).line().isPresent()) {
            return of(FallLine.in(drawing).line().get().sign() == Sign.ORDER ? "order" : "fall");
        }
        if (circle.found()) {
            Phrase first = circle.phrases().getFirst();
            if (first.climb().isPresent()) {
                return of("climb");
            }
            if (first.kind().questions().stream().anyMatch(question -> first.reading(question).isPresent())) {
                return of(first.kind().questions().stream().anyMatch(question -> first.reading(question).filter(PlaceRead::sums).isPresent()) ? "sum" : "place");
            }
            return of(switch (first.kind()) {
                case CARRY -> circle.phrases().getFirst().carriesSun() ? "sun" : circle.phrases().getFirst().carriesSealed() ? "sealed_line" : "line";
                case PUSH -> circle.phrases().getFirst().chord().isPresent() ? circle.phrases().getFirst().chord().get().curve() != null ? "bend" : "path" : !circle.outline().isEmpty() ? "ellipse" : circle.phrases().getFirst().answer(Phrase.Question.WHERE) instanceof Phrase.Answer.Symbol symbol && symbol.sign() == Sign.STEP ? "sweep" : "jump";
                case KEEP -> circle.phrases().getFirst().sealsBlocks() ? "seal_square" : circle.phrases().getFirst().state() == Sign.PROPERTY ? "property" : "state";
                case MEASURE -> "measure";
            });
        }
        int walls = Rebound.in(drawing).walls().size();
        if (walls > 0) {
            return of(walls == 1 ? "rebound" : "mirrors");
        }
        return of(!drawing.marks().isEmpty() ? "symbols" : DrawnFigures.curves(drawing).isEmpty() ? "points" : DrawnFigures.curves(drawing).getLast() instanceof Curve.Traced ? "tracer" : DrawnFigures.curves(drawing).getLast() instanceof Curve.Wheels wheels && wheels.turns().size() > 2 ? "contour" : DrawnFigures.curves(drawing).getLast().id());
    }

    /** The lesson about what a phrase feels or picks up, or {@code null} when it does neither. */
    private static String felt(Errand errand) {
        return errand.gathers() ? "gather" : errand.harvests() ? "haul" : errand.turns() ? "turn" : errand.readsPlace() ? "night" : errand.ofLiving() ? errand.result() instanceof Errand.Result.Call ? "call" : "door"
                : errand.answers().stream().filter(Errand.Answer.Inner.class::isInstance).map(inner -> felt(((Errand.Answer.Inner) inner).count())).filter(Objects::nonNull).findFirst().orElse(null);
    }

    // ---- spots

    private static Spot north(double blocks) {
        return new Spot(0.0D, -blocks);
    }

    private static Spot east(double blocks) {
        return new Spot(blocks, 0.0D);
    }

    /** A corner of a figure around the Anchor, clockwise from the north. */
    private static Spot corner(int corners, double radius, int index) {
        return Spot.CENTER.at(radius, Math.PI * 2.0D * index / corners);
    }

    /** All the way around, and back to the first one. */
    private static Spot[] around(int corners, double radius, int step) {
        return IntStream.rangeClosed(0, corners).mapToObj(index -> corner(corners, radius, index * step % corners)).toArray(Spot[]::new);
    }

    // ---- figures

    private static Lesson points() {
        Spot near = new Spot(2.0D - Math.sqrt(0.5D), -2.0D - Math.sqrt(0.5D));
        Spot far = new Spot(2.0D + Math.sqrt(0.5D), -2.0D + Math.sqrt(0.5D));
        List<Spot> units = new ArrayList<>(List.of(Spot.CENTER));
        for (int unit = 1; unit <= 5; unit++) {
            units.addAll(List.of(north(unit), east(unit), north(-unit), east(-unit)));
        }
        return new LessonBuilder("points", Group.FIGURES)
                .step(Tool.HAND).points(units)
                .step(Tool.RULER).lines(north(4.0D), east(4.0D))
                .step(Tool.COMPASS).circle(Spot.CENTER, east(3.0D))
                .step(Tool.HAND).points(near, far)
                .step(Tool.RULER).lines(far, north(-4.0D))
                .step(Tool.RULER).guideLine(near, Spot.CENTER)
                .build();
    }

    private static Lesson triangle() {
        return new LessonBuilder("triangle", Group.FIGURES)
                .step(Tool.COMPASS).guideCircle(Spot.CENTER, north(4.0D))
                .step(Tool.COMPASS).guideCircle(north(-4.0D), Spot.CENTER)
                .step(Tool.HAND).points(corner(3, 4.0D, 0), corner(3, 4.0D, 1), corner(3, 4.0D, 2))
                .step(Tool.RULER).lines(around(3, 4.0D, 1))
                .step(Tool.SET_SQUARE).clearGuides()
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(2.0D), false)
                .build();
    }

    private static Lesson square() {
        return new LessonBuilder("square", Group.FIGURES)
                .step(Tool.RULER).lines(around(4, 4.0D, 1))
                .step(Tool.SET_SQUARE).square(ACROSS, east(2.0D))
                .step(Tool.SET_SQUARE).square(ACROSS, east(-2.0D)).square(DOWN, north(2.0D)).square(DOWN, north(-2.0D))
                .step(Tool.RULER).lines(new Spot(2.0D, -2.0D), new Spot(2.0D, 2.0D), new Spot(-2.0D, 2.0D), new Spot(-2.0D, -2.0D), new Spot(2.0D, -2.0D))
                .step(Tool.SET_SQUARE).clearGuides()
                .build();
    }

    private static Lesson hexagon() {
        return new LessonBuilder("hexagon", Group.FIGURES)
                .step(Tool.COMPASS).guideCircle(Spot.CENTER, north(4.0D))
                .step(Tool.COMPASS).guideCircle(north(4.0D), Spot.CENTER).guideCircle(north(-4.0D), Spot.CENTER)
                .step(Tool.RULER).lines(around(6, 4.0D, 1))
                .step(Tool.SET_SQUARE).clearGuides()
                .build();
    }

    /** By the way of Ptolemy. */
    private static Lesson pentagon() {
        Spot crossing = east(2.0D - Math.sqrt(20.0D));
        return new LessonBuilder("pentagon", Group.FIGURES)
                .step(Tool.COMPASS).guideCircle(Spot.CENTER, north(4.0D))
                .step(Tool.COMPASS).guideCircle(east(2.0D), north(4.0D))
                .step(Tool.COMPASS).guideCircle(north(4.0D), crossing)
                .step(Tool.COMPASS).guideCircle(corner(5, 4.0D, 1), north(4.0D)).guideCircle(corner(5, 4.0D, 4), north(4.0D))
                .step(Tool.RULER).lines(around(5, 4.0D, 1))
                .step(Tool.SET_SQUARE).clearGuides()
                .build();
    }

    private static Lesson star() {
        return new LessonBuilder("star", Group.FIGURES)
                .step(Tool.COMPASS).figure(new Shape(5, 1), Spot.CENTER, north(4.0D), true)
                .step(Tool.RULER).lines(around(5, 4.0D, 2))
                .step(Tool.SET_SQUARE).clearGuides()
                .build();
    }

    /** As far from a wall as from the Anchor: first some places of it, with rings and lines, and then all of them with the string. */
    private static Lesson parabola() {
        Spot wall = north(4.0D);
        Spot far = new Spot(Math.sqrt(32.0D), 2.0D);
        Spot farWest = new Spot(-far.x(), 2.0D);
        return new LessonBuilder("parabola", Group.FIGURES)
                .step(Tool.SET_SQUARE).square(DOWN, wall)
                .step(Tool.HAND).points(north(2.0D))
                .step(Tool.COMPASS).guideCircle(Spot.CENTER, east(4.0D)).points(east(4.0D), east(-4.0D))
                .step(Tool.SET_SQUARE).square(DOWN, north(-2.0D))
                .step(Tool.COMPASS).guideCircle(Spot.CENTER, north(-6.0D)).points(far, farWest)
                .step(Tool.HAND).points(north(2.0D), east(4.0D), east(-4.0D), far, farWest)
                .label(new Place(0.0D, 1.9D, -2.0D), "2 = 2").label(new Place(4.0D, 0.9D, 0.0D), "4 = 4").label(new Place(far.x(), 0.9D, 2.0D), "6 = 6")
                .step(Tool.STRING).parabola(Spot.CENTER, wall, new Spot(2.0D, -4.0D), far)
                .step(Tool.SET_SQUARE).clearGuides()
                .build();
    }

    /** As much farther from one nail than from the other. */
    private static Lesson hyperbola() {
        Spot high = north(4.0D);
        Spot low = north(-4.0D);
        return new LessonBuilder("hyperbola", Group.FIGURES)
                .step(Tool.HAND).points(high, low)
                .step(Tool.STRING).hyperbola(high, low, north(2.0D))
                .step(Tool.HAND).points(north(2.0D), new Spot(Math.sqrt(15.0D), -3.0D), new Spot(6.0D, -4.0D))
                .label(new Place(0.0D, 1.9D, -2.0D), "6 - 2").label(new Place(Math.sqrt(15.0D), 0.9D, -3.0D), "8 - 4").label(new Place(6.0D, 0.9D, -4.0D), "10 - 6")
                .step(Tool.STRING).hyperbola(high, low, north(-2.0D))
                .build();
    }

    /** Nothing says that it gathers: each thing only leaves the chalk at the angle at which it came. */
    private static Lesson rebound() {
        LessonBuilder lesson = new LessonBuilder("rebound", Group.FIGURES)
                .step(Tool.RULER).lines(east(-4.0D), north(-4.0D))
                .step(Tool.CHALK).mark(north(-4.0D), Sign.REBOUND, 0)
                .step(Tool.HAND).trip(THROWN, new Place(-2.0D, 0.0D, 6.0D), new Place(-2.0D, 0.0D, 2.0D)).tripBack(THROWN, new Place(-2.0D, 0.0D, 2.0D), new Place(-6.0D, 0.0D, 2.0D))
                .step(Tool.HAND).clear()
                .step(Tool.SET_SQUARE).square(DOWN, north(4.0D))
                .step(Tool.STRING).parabola(Spot.CENTER, north(4.0D), new Spot(2.0D, -4.0D), OPEN)
                .step(Tool.CHALK).mark(north(2.0D), Sign.REBOUND, 0)
                .step(Tool.HAND);
        return gathers(lesson, Spot.CENTER).build();
    }

    /** The second curve stands before the nail of the first one, and shares it. */
    private static Lesson mirrors() {
        Spot behind = north(4.0D);
        Spot through = new Spot(Math.sqrt(4.0D - 0.390625D), 0.625D);
        LessonBuilder lesson = new LessonBuilder("mirrors", Group.FIGURES)
                .step(Tool.SET_SQUARE).square(DOWN, behind)
                .step(Tool.STRING).parabola(Spot.CENTER, behind, new Spot(2.0D, -4.0D), OPEN)
                .step(Tool.COMPASS).guideCircle(Spot.CENTER, north(2.0D)).guideCircle(behind, north(-1.0D)).points(through)
                .step(Tool.STRING).hyperbola(Spot.CENTER, behind, through)
                .step(Tool.CHALK).mark(north(2.0D), Sign.REBOUND, 0).mark(through, Sign.REBOUND, 0)
                .step(Tool.BLOCKS).put(0, -1, -4, "minecraft:hopper")
                .step(Tool.HAND);
        return gathers(lesson, behind).build();
    }

    /** One inside and one outside. That some wheel draws a curve of another lesson is only said, and not which. */
    private static Lesson wheels() {
        return new LessonBuilder("wheels", Group.FIGURES)
                .step(Tool.COMPASS).guideCircle(Spot.CENTER, east(8.0D))
                .step(Tool.GEAR).wheel(east(8.0D), east(5.0D), east(7.0D))
                .step(Tool.HAND).points(IntStream.range(0, 8).mapToObj(point -> Spot.CENTER.at(7.0D, Math.PI / 4.0D * point)).toArray(Spot[]::new))
                .step(Tool.HAND).clear()
                .step(Tool.COMPASS).guideCircle(Spot.CENTER, east(2.0D))
                .step(Tool.GEAR).wheel(east(2.0D), east(4.0D), east(2.0D))
                .step(Tool.HAND).points(east(2.0D), east(-6.0D))
                .build();
    }

    private static LessonBuilder gathers(LessonBuilder lesson, Spot goal) {
        for (double x : new double[]{-3.75D, 3.0D, 3.5D, -2.75D}) {
            Place met = new Place(x, 0.0D, x * x / 8.0D - 2.0D);
            lesson.trip(THROWN, new Place(x, 0.0D, 6.0D), met).tripBack(THROWN, met, new Place(goal.x(), 0.0D, goal.z()));
        }
        return lesson;
    }

    private static Lesson symbols() {
        return new LessonBuilder("symbols", Group.FIGURES)
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.SELF, 0)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 1), Sign.UP, 0)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.HAND).points(corner(3, 3.0D, 0), corner(3, 3.0D, 1), corner(3, 3.0D, 2))
                .build();
    }

    /** One block after another, with a symbol on each corner and no instrument. */
    private static Lesson hand() {
        Spot who = new Spot(0.0D, -4.0D);
        Spot where = new Spot(3.0D, 2.0D);
        Spot much = new Spot(-3.0D, 2.0D);
        Spot place = new Spot(1.0D, 0.0D);
        return new LessonBuilder("hand", Group.FIGURES)
                .step(Tool.CHALK).byHand(who, where, much)
                .step(Tool.CHALK).markByHand(who, Sign.SELF, 0)
                .step(Tool.CHALK).markByHand(where, Sign.UP, 0).markByHand(much, Sign.IMPULSE, 4)
                .step(Tool.HAND).flies(Body.PLAYER, place, place, 3.0D).label(new Place(much.x(), 0.8D, much.z()), "4 + 1")
                .build();
    }

    /** Nobody chooses the number: the corner that is asked how much is a wide one. */
    private static Lesson crooked() {
        Spot who = new Spot(0.0D, -6.0D);
        Spot where = new Spot(4.0D, 3.0D);
        Spot much = new Spot(-1.0D, 3.0D);
        Spot place = new Spot(1.0D, 0.0D);
        return new LessonBuilder("crooked", Group.FIGURES)
                .step(Tool.CHALK).byHand(who, where, much)
                .step(Tool.CHALK).markByHand(who, Sign.SELF, 0).markByHand(where, Sign.UP, 0)
                .step(Tool.CHALK).markByHand(much, Sign.ANGLE, 0).label(new Place(much.x(), 0.8D, much.z()), "4")
                .step(Tool.HAND).flies(Body.PLAYER, place, place, 3.0D)
                .build();
    }

    /** A circle that has worked, and the same one as a symbol around another Anchor. */
    private static Lesson cipher() {
        Spot place = new Spot(1.0D, 1.0D);
        LessonBuilder lesson = new LessonBuilder("cipher", Group.FIGURES)
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.SELF, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.HAND).flies(Body.PLAYER, place, place, 3.0D)
                .step(Tool.CHALK).points(Spot.CENTER)
                .step(Tool.BLOCKS).leaves(-8, 0)
                .step(Tool.CHALK);
        CipherPixels.parse(ARROW).getOrThrow().pixels().forEach(pixel -> lesson.put(pixel.x(), 0, pixel.z(), "mathmod:cipher_pixel"));
        return lesson.step(Tool.HAND).flies(Body.PLAYER, place, place, 3.0D).build();
    }

    /** A circle that counts, and its symbol on the corner of a circle that lifts. */
    private static Lesson fitting() {
        Spot place = new Spot(1.0D, 1.0D);
        LessonBuilder lesson = new LessonBuilder("fitting", Group.FIGURES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(5, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(5, 3.0D, 0), Sign.CREATURES, 0).mark(corner(5, 3.0D, 1), Sign.COUNT, 0).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.HAND).area(5.0D);
        ChalkFunction counts = ChalkFunction.of(lesson.drawing()).orElseThrow();
        String copy = CipherText.of(new Cipher("count", COUNT_NAME, "", CipherPixels.parse(FORK).result(), List.of(), counts));
        lesson.step(Tool.CHALK).points(Spot.CENTER)
                .step(Tool.BLOCKS).leaves(-10, 0)
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.SELF, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.CIPHER, 0, copy)
                .step(Tool.HAND).flies(Body.PLAYER, place, place, 2.0D).label(new Place(corner(3, 3.0D, 2).x(), 0.8D, corner(3, 3.0D, 2).z()), "3");
        for (Spot pig : List.of(new Spot(-3.0D, -2.0D), new Spot(3.5D, -1.0D), new Spot(1.0D, 4.0D))) {
            lesson.stands(Body.PIG, pig);
        }
        return lesson.build();
    }

    /** The counting Cipher with its times left open, beside the line of a list. */
    private static Lesson through() {
        LessonBuilder lesson = new LessonBuilder("through", Group.FIGURES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(5, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(5, 3.0D, 0), Sign.CREATURES, 0).mark(corner(5, 3.0D, 1), Sign.COUNT, 0).mark(Spot.CENTER, Sign.SIGNAL, 0);
        ChalkFunction counts = ChalkFunction.of(lesson.drawing()).orElseThrow();
        List<Gap> times = Gap.of(counts).stream().filter(gap -> gap.question() == Phrase.Question.TIMES).toList();
        String copy = CipherText.open(new Cipher("count", COUNT_NAME, "", CipherPixels.parse(FORK).result(), times, counts));
        Spot metals = north(7.0D);
        Spot each = new Spot(2.0D, -5.0D);
        Spot most = new Spot(-2.0D, -3.0D);
        lesson.step(Tool.CHALK).points(Spot.CENTER)
                .step(Tool.BLOCKS).leaves(-10, 0)
                .step(Tool.RULER).lines(Spot.CENTER, metals)
                .step(Tool.CHALK).mark(metals, Sign.MATTER, 0, "#c:raw_materials").mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.COMPASS).square(DOWN, north(5.0D)).square(ACROSS, east(2.0D)).circle(each, north(5.0D))
                .step(Tool.CHALK).mark(each, Sign.CIPHER, 0, copy).mark(new Spot(4.0D, -5.0D), Sign.GAP, 0)
                .step(Tool.COMPASS).square(DOWN, north(3.0D)).square(ACROSS, east(-2.0D)).circle(most, north(3.0D))
                .step(Tool.CHALK).mark(most, Sign.GREATEST, 0).mark(new Spot(-2.0D, -1.0D), Sign.COIL, 0).mark(new Spot(-4.0D, -3.0D), Sign.GAP, 0).clearGuides();
        return dust(lesson.step(Tool.BLOCKS), 11).stands(Body.PIG, new Spot(-3.0D, 2.0D)).stands(Body.PIG, new Spot(3.0D, 2.0D))
                .dial(metals, 100, "3 2 1").dial(each, 100, "6 4 2").dial(Spot.CENTER, 75, "6").build();
    }

    /** The healing Cipher with its level left open, for each one on the Roll and as much as each one lacks. */
    private static Lesson act() {
        LessonBuilder lesson = new LessonBuilder("act", Group.FIGURES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(4, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(4, 3.0D, 0), Sign.SELF, 0).mark(corner(4, 3.0D, 1), Sign.HEAL, 0);
        ChalkFunction heals = ChalkFunction.of(lesson.drawing()).orElseThrow();
        List<Gap> level = Gap.of(heals).stream().filter(gap -> gap.question() == Phrase.Question.LEVEL).toList();
        String copy = CipherText.open(new Cipher("heal", HEAL_NAME, "", CipherPixels.parse(ARROW).result(), level, heals));
        Spot people = north(7.0D);
        Spot missing = new Spot(2.0D, -5.0D);
        Spot heal = new Spot(-2.0D, -3.0D);
        return lesson.step(Tool.CHALK).points(Spot.CENTER)
                .step(Tool.BLOCKS).leaves(-10, 0)
                .step(Tool.RULER).lines(Spot.CENTER, people)
                .step(Tool.CHALK).mark(people, Sign.ROLL, 0).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.COMPASS).square(DOWN, north(5.0D)).square(ACROSS, east(2.0D)).circle(missing, north(5.0D))
                .step(Tool.CHALK).mark(missing, Sign.MISSING, 0).mark(new Spot(2.0D, -7.0D), Sign.AMOUNT, 8).mark(new Spot(4.0D, -5.0D), Sign.GAP, 0)
                .step(Tool.COMPASS).square(DOWN, north(3.0D)).square(ACROSS, east(-2.0D)).circle(heal, north(3.0D))
                .step(Tool.CHALK).mark(heal, Sign.CIPHER, 0, copy).mark(new Spot(-4.0D, -3.0D), Sign.GAP, 0).clearGuides()
                .step(Tool.HAND).stands(Body.PLAYER, new Spot(-4.0D, 2.0D), Sign.HEAL).stands(Body.PLAYER, new Spot(0.0D, 3.0D)).stands(Body.PLAYER, new Spot(4.0D, 2.0D), Sign.HEAL)
                .dial(missing, 100, "6 0 2").dial(Spot.CENTER, 25, "2").build();
    }

    /** Two people and a sheet between them. */
    private static Lesson pass() {
        Spot one = new Spot(-1.0D, 4.0D);
        Spot other = new Spot(2.0D, 4.0D);
        List<CipherPixels.Pixel> arrow = CipherPixels.parse(ARROW).getOrThrow().pixels();
        LessonBuilder lesson = new LessonBuilder("pass", Group.FIGURES).step(Tool.CHALK);
        arrow.forEach(pixel -> lesson.put(pixel.x(), 0, pixel.z(), "mathmod:cipher_pixel"));
        lesson.step(Tool.SHEET).points(Spot.CENTER)
                .step(Tool.SHEET).points(one).stands(Body.PLAYER, one)
                .step(Tool.SHEET).points(other).stands(Body.PLAYER, one).stands(Body.PLAYER, other)
                .trip("mathmod:ritual_sheet", new Place(one.x(), 1.2D, one.z()), new Place(other.x(), 1.2D, other.z()))
                .step(Tool.CHALK).put(8, 0, 0, "mathmod:rune_anchor").stands(Body.PLAYER, new Spot(8.0D, 4.0D));
        arrow.forEach(pixel -> lesson.put(8 + pixel.x(), 0, pixel.z(), "mathmod:cipher_pixel"));
        Spot place = new Spot(9.0D, 1.0D);
        return lesson.step(Tool.HAND).flies(Body.PLAYER, place, place, 3.0D).build();
    }

    // ---- circles that act once

    private static Lesson jump() {
        Spot place = new Spot(1.5D, 0.0D);
        return new LessonBuilder("jump", Group.CIRCLES)
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.SELF, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 2)
                .step(Tool.HAND).flies(Body.PLAYER, place, place, 3.0D)
                .build();
    }

    private static Lesson sweep() {
        double push = Math.PI / 3.0D;
        LessonBuilder lesson = new LessonBuilder("sweep", Group.CIRCLES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(6.0D))
                .step(Tool.COMPASS).figure(new Shape(6, 1), Spot.CENTER, north(6.0D), false)
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(4.0D), false)
                .step(Tool.CHALK).mark(corner(3, 4.0D, 0), Sign.CREATURES, 0).mark(corner(3, 4.0D, 1), Sign.STEP, 0).mark(corner(3, 4.0D, 2), Sign.IMPULSE, 7)
                .step(Tool.HAND).area(6.0D);
        for (Spot pig : List.of(new Spot(-2.0D, -2.5D), new Spot(1.0D, 3.0D), new Spot(2.5D, -1.0D))) {
            lesson.flies(Body.PIG, pig, pig.at(5.0D, push), 0.8D);
        }
        return lesson.build();
    }

    /** The same push below a triangle in the air, which turns its way. */
    private static Lesson lighthouse() {
        List<Node> nodes = List.of(new Node(-3, 3, -2), new Node(3, 3, -2), new Node(0, 3, 3));
        LessonBuilder lesson = new LessonBuilder("lighthouse", Group.RITUALS)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(6.0D)).figure(new Shape(6, 1), Spot.CENTER, north(6.0D), false).figure(new Shape(3, 1), Spot.CENTER, north(4.0D), false)
                .step(Tool.CHALK).mark(corner(3, 4.0D, 0), Sign.CREATURES, 0).mark(corner(3, 4.0D, 1), Sign.STEP, 0).mark(corner(3, 4.0D, 2), Sign.IMPULSE, 7)
                .step(Tool.BLOCKS);
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            lesson.put(node.x(), node.y(), node.z(), "mathmod:chalk_node");
            Node.between(node, nodes.get((i + 1) % nodes.size())).forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar"));
        }
        lesson.step(Tool.CHALK).holds(-3, 3, -2, Sign.PART_WAY).holds(3, 3, -2, Sign.TIME);
        for (int quarter = 0; quarter < 2; quarter++) {
            lesson.step(Tool.HAND).lit().area(6.0D).holds(-3, 3, -2, Sign.PART_WAY).holds(3, 3, -2, Sign.TIME);
            for (Spot pig : List.of(new Spot(-2.0D, -2.5D), new Spot(1.0D, 3.0D), new Spot(2.5D, -1.0D))) {
                lesson.flies(Body.PIG, pig, pig.at(5.0D, Math.PI / 3.0D + quarter * Math.PI / 2.0D), 0.4D);
            }
        }
        return lesson.build();
    }

    /** A square in the air. One of its nodes hangs over a circle that counts, and the push below is as strong as that. */
    private static Lesson heeds() {
        List<Node> nodes = List.of(new Node(-5, 4, -5), new Node(5, 4, -5), new Node(5, 4, 5), new Node(-5, 4, 5));
        LessonBuilder lesson = new LessonBuilder("heeds", Group.RITUALS)
                // Without a circle of its own it counts as far as it can, which is past the Anchor of the push.
                .step(Tool.COMPASS).figure(new Shape(5, 1), Spot.CENTER, north(2.0D), false)
                .step(Tool.CHALK).mark(corner(5, 2.0D, 0), Sign.FOES, 0).mark(corner(5, 2.0D, 1), Sign.COUNT, 0).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.BLOCKS).leaves(5, -5)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(3.0D)).figure(new Shape(3, 1), Spot.CENTER, north(2.0D), false)
                .mark(corner(3, 2.0D, 0), Sign.FOES, 0).mark(corner(3, 2.0D, 1), Sign.AWAY, 0).mark(corner(3, 2.0D, 2), Sign.IMPULSE, 8)
                .step(Tool.BLOCKS);
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            lesson.put(node.x(), node.y(), node.z(), "mathmod:chalk_node");
            Node.between(node, nodes.get((i + 1) % nodes.size())).forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar"));
        }
        heeding(lesson.step(Tool.CHALK));
        heeding(lesson.step(Tool.HAND).lit()).flies(Body.ZOMBIE, new Spot(2.0D, -1.5D), new Spot(3.0D, -2.25D), 0.1D);
        return heeding(lesson.step(Tool.HAND).lit()).flies(Body.ZOMBIE, new Spot(2.0D, -1.5D), new Spot(7.0D, -5.25D), 0.4D)
                .flies(Body.ZOMBIE, new Spot(2.5D, -2.5D), new Spot(6.5D, -6.5D), 0.4D).flies(Body.ZOMBIE, new Spot(1.5D, -2.5D), new Spot(4.0D, -7.0D), 0.4D).build();
    }

    private static LessonBuilder heeding(LessonBuilder lesson) {
        return lesson.holds(-5, 4, -5, Sign.PART_STRENGTH).holds(5, 4, -5, Sign.PLUMB).holds(5, 4, 5, Sign.AMOUNT).holds(-5, 4, 5, Sign.TIME);
    }

    /** A hexagon in the air: a node asks, and the one across from it answers. */
    private static Lesson rewrites() {
        List<Node> nodes = List.of(new Node(-6, 3, 0), new Node(-3, 3, -5), new Node(3, 3, -5), new Node(6, 3, 0), new Node(3, 3, 5), new Node(-3, 3, 5));
        LessonBuilder lesson = new LessonBuilder("rewrites", Group.RITUALS)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.CREATURES, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.BLOCKS);
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            lesson.put(node.x(), node.y(), node.z(), "mathmod:chalk_node");
            Node.between(node, nodes.get((i + 1) % nodes.size())).forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar"));
        }
        return lesson.step(Tool.CHALK).holds(-6, 3, 0, Sign.PART_WAY)
                .step(Tool.CHALK).holds(-6, 3, 0, Sign.PART_WAY).holds(6, 3, 0, Sign.AWAY)
                .step(Tool.HAND).holds(-6, 3, 0, Sign.PART_WAY).holds(6, 3, 0, Sign.AWAY).build();
    }

    /** A square of eight nodes over a drawing that changes blocks. */
    private static Lesson itself() {
        List<Node> nodes = List.of(new Node(-6, 4, -6), new Node(0, 4, -6), new Node(6, 4, -6), new Node(6, 4, 0), new Node(6, 4, 6), new Node(0, 4, 6), new Node(-6, 4, 6), new Node(-6, 4, 0));
        LessonBuilder lesson = new LessonBuilder("itself", Group.RITUALS)
                .step(Tool.CHALK).put(1, 0, 0, "minecraft:stonecutter[facing=south]").circle(Spot.CENTER, east(4.0D)).figure(new Shape(6, 1), Spot.CENTER, north(3.0D), false)
                .mark(corner(6, 3.0D, 0), Sign.MATTER, 0, "minecraft:stone_bricks").mark(corner(6, 3.0D, 3), Sign.BLOCK, 0, "minecraft:stone")
                .step(Tool.BLOCKS);
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            lesson.put(node.x(), node.y(), node.z(), "mathmod:chalk_node");
            Node.between(node, nodes.get((i + 1) % nodes.size())).forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar"));
        }
        lesson.step(Tool.CHALK);
        nodes.forEach(node -> lesson.holds(node.x(), node.y(), node.z(), Sign.ITSELF));
        lesson.step(Tool.HAND);
        nodes.forEach(node -> lesson.holds(node.x(), node.y(), node.z(), Sign.ITSELF));
        return lesson.build();
    }

    /** A piece that stands on a point. The symbol on its top is the address. */
    private static Lesson doorway() {
        LessonBuilder lesson = new LessonBuilder("doorway", Group.RITUALS).step(Tool.BLOCKS);
        eightFaces(lesson, "mathmod:chalk_node");
        return lesson.step(Tool.CHALK).holds(0, 11, 0, Sign.STEP)
                .step(Tool.HAND).holds(0, 11, 0, Sign.STEP).build();
    }

    /** A piece that stands on an edge. Its ends are two corners, and the others say where to and how far around. */
    private static Lesson structure() {
        List<Node> nodes = List.of(new Node(-4, 2, 0), new Node(4, 2, 0), new Node(0, 10, -4), new Node(0, 10, 4));
        LessonBuilder lesson = new LessonBuilder("structure", Group.RITUALS).step(Tool.BLOCKS);
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            lesson.put(node.x(), node.y(), node.z(), "mathmod:chalk_node");
            nodes.subList(i + 1, nodes.size()).forEach(end -> Node.between(node, end).forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar")));
        }
        for (int x = 7; x <= 9; x++) {
            for (int z = -1; z <= 1; z++) {
                lesson.put(x, 0, z, "minecraft:oak_planks");
            }
        }
        lesson.put(7, 1, 1, "minecraft:gold_block").put(9, 1, -1, "minecraft:gold_block");
        for (int more = 0; more < 2; more++) {
            lesson.step(more == 0 ? Tool.CHALK : Tool.HAND).holds(-4, 2, 0, Sign.TOWARD).holds(4, 2, 0, Sign.TOWARD)
                    .label(new Place(7, 2, 1), "A").label(new Place(9, 2, -1), "B");
            if (more == 0) {
                lesson.step(Tool.CHALK).holds(-4, 2, 0, Sign.TOWARD).holds(4, 2, 0, Sign.TOWARD).holds(0, 10, -4, Sign.TOWARD).holds(0, 10, 4, Sign.TURN_2).label(new Place(-8, 1, 0), "C");
            }
        }
        lesson.holds(0, 10, -4, Sign.TOWARD).holds(0, 10, 4, Sign.TURN_2).label(new Place(-8, 1, 0), "C");
        return lesson.trip("minecraft:gold_block", new Place(7, 1, 1), new Place(-9, 1, -1)).trip("minecraft:gold_block", new Place(9, 1, -1), new Place(-7, 1, 1))
                .trip("minecraft:oak_planks", new Place(8, 0, 0), new Place(-8, 0, 0)).build();
    }

    /** A pyramid: a square that keeps, and triangles that take along. The way is on its top. */
    /** Three cubes at an angle would show five rooms, but the smallest piece is enough to say what a room is. */
    private static Lesson rooms() {
        LessonBuilder lesson = new LessonBuilder("rooms", Group.RITUALS).step(Tool.BLOCKS);
        cube(lesson);
        lesson.step(Tool.CHALK).holds(-3, 8, -3, Sign.OUTSIDE).holds(3, 8, -3, Sign.PLACE);
        lesson.step(Tool.CHALK).holds(-3, 8, -3, Sign.OUTSIDE).holds(3, 8, -3, Sign.PLACE).holds(3, 8, 3, Sign.BLOCK);
        return lesson.step(Tool.HAND).holds(-3, 8, -3, Sign.OUTSIDE).holds(3, 8, -3, Sign.PLACE).holds(3, 8, 3, Sign.BLOCK).build();
    }

    /** Three rows, the Anchor of the work between them with the guide of a plan, and a cube with sides of seven blocks. */
    private static Lesson plotter() {
        LessonBuilder lesson = new LessonBuilder("plotter", Group.RITUALS).step(Tool.BLOCKS).put(-1, 0, 0, "minecraft:chest[facing=west]");
        for (int i = 1; i <= 8; i++) {
            lesson.put(i, 0, 0, "mathmod:chalk_bar").put(0, 0, i, "mathmod:chalk_bar").put(0, i, 0, "mathmod:chalk_bar");
        }
        lesson.step(Tool.SHEET).put(5, 0, 5, "mathmod:rune_anchor").step(Tool.HAND);
        List<Node> low = List.of(new Node(2, 2, 2), new Node(8, 2, 2), new Node(8, 2, 8), new Node(2, 2, 8));
        for (int layer = 2; layer <= 8; layer++) {
            for (int i = 0; i < low.size(); i++) {
                Node node = low.get(i);
                Node next = low.get((i + 1) % low.size());
                lesson.put(node.x(), layer, node.z(), layer % 6 == 2 ? "mathmod:chalk_node" : "mathmod:chalk_bar");
                if (layer % 6 == 2) {
                    int level = layer;
                    Node.between(node, next).forEach(bar -> lesson.put(bar.x(), level, bar.z(), "mathmod:chalk_bar"));
                }
            }
        }
        return lesson.build();
    }

    /** The cube of a plan, one row and then the others. */
    private static Lesson builder() {
        LessonBuilder lesson = new LessonBuilder("builder", Group.RITUALS).step(Tool.SHEET).points(Spot.CENTER).step(Tool.BUILDER);
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            nodes.add(new Node((i & 1) * 6 - 3, 2 + (i >> 1 & 1) * 6, (i >> 2) * 6 - 3));
        }
        Set<Node> there = new HashSet<>();
        for (int bit = 1; bit < 8; bit *= 2) {
            for (int i = 0; i < 8; i++) {
                if ((i & bit) != 0) {
                    continue;
                }
                for (Node end : List.of(nodes.get(i), nodes.get(i | bit))) {
                    if (there.add(end)) {
                        lesson.put(end.x(), end.y(), end.z(), "mathmod:chalk_node");
                    }
                }
                Node.between(nodes.get(i), nodes.get(i | bit)).forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar"));
                if (i == 0 && bit == 1) {
                    lesson.step(Tool.BUILDER);
                }
            }
        }
        return lesson.build();
    }

    /** A crank to the south of the drawing. First one row, then another that it pushes, and then one piece changed. */
    private static Lesson tracer() {
        return new LessonBuilder("tracer", Group.FIGURES)
                .step(Tool.BLOCKS).put(0, 0, 9, "mathmod:tracer_crank[both=true]").put(1, 0, 9, plate(8))
                .step(Tool.CHALK).trace("both e=p8")
                .step(Tool.BLOCKS).clear().put(0, 0, 8, plate(0)).put(0, 0, 7, plate(4))
                .step(Tool.CHALK).trace("both n=p0,p4 e=p8")
                .step(Tool.BLOCKS).clear().put(0, 0, 8, "mathmod:hole_wheel[hole=3,facing=east]").turn(0, 0, 7, plate(2))
                .step(Tool.CHALK).trace("both n=w3e,p2 e=p8")
                .step(Tool.HAND).points(Spot.CENTER)
                .build();
    }

    /** A house by hand, and more and more wheels on it. */
    private static Lesson contour() {
        return new LessonBuilder("contour", Group.FIGURES)
                .step(Tool.CHALK).byHand(new Spot(0.0D, -6.0D), new Spot(5.0D, -1.0D), new Spot(5.0D, 4.0D), new Spot(-5.0D, 4.0D), new Spot(-5.0D, -1.0D))
                .step(Tool.GEAR).rims(1, true)
                .step(Tool.GEAR).rims(2, true)
                .step(Tool.GEAR).rims(5, true)
                .step(Tool.GEAR).rims(12, false)
                .step(Tool.HAND).points(Spot.CENTER)
                .build();
    }

    private static String plate(int notch) {
        return "mathmod:roller_plate[notch=" + (notch + Machine.NOTCHES) + ",tied=false,cut=false]";
    }

    private static Lesson world() {
        LessonBuilder lesson = new LessonBuilder("world", Group.RITUALS).step(Tool.BLOCKS);
        cube(lesson);
        lesson.step(Tool.CHALK).holds(-3, 8, -3, Sign.OUTSIDE);
        lesson.step(Tool.CHALK).holds(-3, 8, -3, Sign.OUTSIDE).holds(-3, 2, -3, Sign.WAVE).holds(3, 2, -3, Sign.PLACE);
        lesson.step(Tool.CHALK).holds(-3, 8, -3, Sign.OUTSIDE).holds(-3, 2, -3, Sign.WAVE).holds(3, 2, -3, Sign.PLACE).holds(3, 8, -3, Sign.TURN_2).holds(3, 8, 3, Sign.BLOCK);
        return lesson.step(Tool.HAND).holds(-3, 8, -3, Sign.OUTSIDE).holds(-3, 2, -3, Sign.WAVE).holds(3, 2, -3, Sign.PLACE).holds(3, 8, -3, Sign.TURN_2).holds(3, 8, 3, Sign.BLOCK).build();
    }

    private static void cube(LessonBuilder lesson) {
        List<Node> low = List.of(new Node(-3, 2, -3), new Node(3, 2, -3), new Node(3, 2, 3), new Node(-3, 2, 3));
        for (int i = 0; i < low.size(); i++) {
            Node node = low.get(i);
            Node next = low.get((i + 1) % low.size());
            Node up = new Node(node.x(), 8, node.z());
            Stream.of(node, up).forEach(end -> lesson.put(end.x(), end.y(), end.z(), "minecraft:amethyst_block"));
            Stream.of(Node.between(node, next), Node.between(node, up), Node.between(up, new Node(next.x(), 8, next.z()))).flatMap(List::stream)
                    .forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar"));
        }
    }

    private static Lesson shoal() {
        Node top = new Node(0, 8, 0);
        List<Node> base = List.of(new Node(-4, 2, -4), new Node(4, 2, -4), new Node(4, 2, 4), new Node(-4, 2, 4));
        LessonBuilder lesson = new LessonBuilder("shoal", Group.RITUALS).step(Tool.BLOCKS).put(0, 8, 0, "minecraft:amethyst_block");
        for (int i = 0; i < base.size(); i++) {
            Node node = base.get(i);
            lesson.put(node.x(), node.y(), node.z(), "minecraft:amethyst_block");
            Stream.of(top, base.get((i + 1) % base.size())).flatMap(end -> Node.between(node, end).stream()).forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar"));
        }
        lesson.step(Tool.CHALK).holds(0, 8, 0, Sign.OUTSIDE);
        lesson.step(Tool.CHALK).holds(0, 8, 0, Sign.OUTSIDE).holds(-4, 2, -4, Sign.CREATURES).holds(4, 2, -4, Sign.AMOUNT);
        return lesson.step(Tool.HAND).holds(0, 8, 0, Sign.OUTSIDE).holds(-4, 2, -4, Sign.CREATURES).holds(4, 2, -4, Sign.AMOUNT).area(8.0D)
                .trip("minecraft:arrow", new Place(-7, 3, 1), new Place(0, 3, 1)).build();
    }

    /** Two squares with triangles between them: what is kept below travels, and what is kept above gets its time. */
    private static Lesson twins() {
        List<Node> base = List.of(new Node(-4, 2, -4), new Node(4, 2, -4), new Node(4, 2, 4), new Node(-4, 2, 4));
        List<Node> top = List.of(new Node(6, 7, 0), new Node(0, 7, 6), new Node(-6, 7, 0), new Node(0, 7, -6));
        LessonBuilder lesson = new LessonBuilder("twins", Group.RITUALS).step(Tool.BLOCKS);
        Stream.concat(base.stream(), top.stream()).forEach(node -> lesson.put(node.x(), node.y(), node.z(), "minecraft:amethyst_block"));
        for (int i = 0; i < 4; i++) {
            Node low = base.get(i);
            Node up = top.get(i);
            Stream.of(Node.between(low, base.get((i + 1) % 4)), Node.between(up, top.get((i + 1) % 4)), Node.between(up, base.get((i + 1) % 4)), Node.between(up, base.get((i + 2) % 4)))
                    .flatMap(List::stream).forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar"));
        }
        lesson.step(Tool.CHALK).holds(-4, 2, -4, Sign.OUTSIDE).holds(4, 2, -4, Sign.WORKING).holds(4, 2, 4, Sign.AMOUNT);
        lesson.step(Tool.CHALK).holds(-4, 2, -4, Sign.OUTSIDE).holds(4, 2, -4, Sign.WORKING).holds(4, 2, 4, Sign.AMOUNT).holds(0, 7, -6, Sign.WORKING);
        return lesson.step(Tool.HAND).holds(-4, 2, -4, Sign.OUTSIDE).holds(4, 2, -4, Sign.WORKING).holds(4, 2, 4, Sign.AMOUNT).holds(0, 7, -6, Sign.WORKING)
                .put(1, 0, 0, "minecraft:furnace").put(3, 0, 0, "minecraft:furnace").put(-3, 0, 0, "minecraft:furnace").build();
    }

    /** A chord from each one's own place, first as it is drawn, and then as short as it can be. */
    private static Lesson path() {
        List<Spot> pigs = List.of(new Spot(0.5D, -4.0D), new Spot(3.0D, 2.5D), new Spot(-3.5D, 1.5D));
        LessonBuilder lesson = new LessonBuilder("path", Group.CIRCLES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.CREATURES, 0).mark(corner(3, 3.0D, 1), Sign.CHORD, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.RULER).lines(north(5.0D), east(5.0D))
                .step(Tool.CHALK).mark(north(5.0D), Sign.GAP, 0)
                .step(Tool.HAND).area(5.0D);
        pigs.forEach(pig -> lesson.flies(Body.PIG, pig, pig.at(3.0D, Spot.CENTER.angleTo(pig) + Math.PI * 0.75D), 0.4D));
        lesson.step(Tool.CHALK).mark(east(5.0D), Sign.REFINE, 0)
                .step(Tool.HAND).area(5.0D);
        pigs.forEach(pig -> lesson.flies(Body.PIG, pig, pig.at(3.0D, Spot.CENTER.angleTo(pig) + Math.PI / 2.0D), 0.4D));
        return lesson.build();
    }

    /** Two nails and a string. The sum of both ways never changes, and the magic goes up to the curve. */
    private static Lesson ellipse() {
        Spot west = east(-3.0D);
        Spot east = east(3.0D);
        Spot far = east(5.0D);
        Spot between = new Spot(10.0D / 3.0D, Math.sqrt(16.0D * (1.0D - 4.0D / 9.0D)));
        Spot in = new Spot(4.0D, 1.0D);
        Spot out = new Spot(0.5D, -5.5D);
        return new LessonBuilder("ellipse", Group.CIRCLES)
                .step(Tool.HAND).points(west, east)
                .step(Tool.STRING).ellipse(west, east, north(4.0D))
                .step(Tool.HAND).points(north(4.0D), between, far).label(new Place(0.0D, 0.9D, -4.0D), "5 + 5")
                .label(new Place(between.x(), 0.9D, between.z()), "7 + 3").label(new Place(5.0D, 0.9D, 0.0D), "8 + 2")
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.CREATURES, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.HAND).area(5.0D).flies(Body.PIG, in, in, 2.2D).stands(Body.PIG, out)
                .build();
    }

    /** The Chord that gets short, on an ellipse: everybody walks along it. */
    private static Lesson bend() {
        Curve curve = Curve.Ellipse.through(east(-3.0D), east(3.0D), north(4.0D));
        LessonBuilder lesson = new LessonBuilder("bend", Group.CIRCLES)
                .step(Tool.STRING).ellipse(east(-3.0D), east(3.0D), north(4.0D))
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.CREATURES, 0).mark(corner(3, 3.0D, 1), Sign.CHORD, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.RULER).lines(north(4.0D), east(5.0D))
                .step(Tool.CHALK).mark(north(4.0D), Sign.GAP, 0).mark(east(5.0D), Sign.REFINE, 0)
                .step(Tool.HAND).area(5.0D);
        for (double share : new double[]{0.05D, 0.4D, 0.7D}) {
            lesson.flies(Body.PIG, curve.trace().on(share), curve.trace().on(share + 0.08D), 0.3D);
        }
        return lesson.build();
    }

    /** The same push, stronger beside magma and weaker beside ice. The block stands where no side of the triangle passes. */
    private static Lesson sum() {
        Spot pig = new Spot(2.0D, 1.5D);
        Spot start = north(6.0D);
        Spot end = Spot.CENTER.at(6.0D, Math.PI / 2.0D);
        return new LessonBuilder("sum", Group.CIRCLES)
                .step(Tool.BLOCKS).put(2, -1, -4, "minecraft:magma_block").put(3, -1, -3, "minecraft:magma_block").put(4, -1, -2, "minecraft:magma_block")
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.CREATURES, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.SUM, 0)
                .step(Tool.RULER).lines(start, end)
                .step(Tool.CHALK).mark(start, Sign.HEAT, 0).mark(end, Sign.REFINE, 0)
                .step(Tool.HAND).area(5.0D).flies(Body.PIG, pig, pig, 2.2D)
                .build();
    }

    private static Lesson place() {
        Spot pig = new Spot(2.0D, 1.5D);
        return new LessonBuilder("place", Group.CIRCLES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.CREATURES, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.HEAT, 0)
                .step(Tool.HAND).area(5.0D).flies(Body.PIG, pig, pig, 1.5D)
                .step(Tool.BLOCKS).put(0, 0, -1, "minecraft:magma_block")
                .step(Tool.HAND).area(5.0D).flies(Body.PIG, pig, pig, 3.0D)
                .step(Tool.BLOCKS).put(0, 0, -1, "minecraft:ice")
                .step(Tool.HAND).area(5.0D).flies(Body.PIG, pig, pig, 0.5D)
                .build();
    }

    /** A push toward where order grows. The same line would also add it up. */
    private static Lesson climb() {
        Spot start = north(6.0D);
        Spot end = Spot.CENTER.at(6.0D, Math.PI / 2.0D);
        return new LessonBuilder("climb", Group.CIRCLES)
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.SELF, 0).mark(corner(3, 3.0D, 1), Sign.CHORD, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.RULER).lines(start, end)
                .step(Tool.CHALK).mark(start, Sign.ORDER, 0).mark(end, Sign.REFINE, 0)
                .step(Tool.HAND).flies(Body.PLAYER, new Spot(-1.0D, 1.0D), new Spot(5.0D, 3.0D), 0.6D)
                .build();
    }

    /** A line of order beside a push: a construction on its high end, and dregs on its low one. */
    private static Lesson order() {
        Spot pig = new Spot(2.0D, 1.5D);
        Spot high = east(7.0D);
        Spot low = north(7.0D);
        LessonBuilder lesson = new LessonBuilder("order", Group.CIRCLES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.CREATURES, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.RULER).lines(high, low)
                .step(Tool.CHALK).mark(high, Sign.ORDER, 0).mark(low, Sign.ORDER, 0)
                .step(Tool.BLOCKS).put(0, 0, -9, "mathmod:dregs_heap")
                .step(Tool.BLOCKS);
        for (int[] pillar : ORDER_PILLARS) {
            for (int y = 0; y < 4; y++) {
                lesson.put(pillar[0], y, pillar[1], "minecraft:stone_bricks");
            }
        }
        return lesson.step(Tool.HAND).area(5.0D).flies(Body.PIG, pig, pig, 1.9D).build();
    }

    /** A line beside a push, from something hot to something cold. */
    private static Lesson fall() {
        Spot pig = new Spot(2.0D, 1.5D);
        Spot hot = north(6.0D);
        Spot cold = east(6.0D);
        return new LessonBuilder("fall", Group.CIRCLES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.CREATURES, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.RULER).lines(hot, cold)
                .step(Tool.CHALK).mark(hot, Sign.HEAT, 0).mark(cold, Sign.HEAT, 0)
                .step(Tool.BLOCKS).put(0, 0, -8, "minecraft:magma_block").put(8, 0, 0, "minecraft:ice")
                .step(Tool.HAND).area(5.0D).flies(Body.PIG, pig, pig, 1.9D)
                .step(Tool.BLOCKS).put(8, 0, 0, "minecraft:blue_ice")
                .step(Tool.HAND).area(5.0D).flies(Body.PIG, pig, pig, 3.0D)
                .build();
    }

    /** Two lines across a push: how often all of it acts, and what comes out of two figures. */
    private static Lesson luck() {
        Spot pig = new Spot(1.5D, 0.0D);
        Spot one = north(6.0D);
        Spot four = east(6.0D);
        return new LessonBuilder("luck", Group.CIRCLES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(3, 3.0D, 0), Sign.CREATURES, 0).mark(corner(3, 3.0D, 1), Sign.UP, 0).mark(corner(3, 3.0D, 2), Sign.IMPULSE, 4)
                .step(Tool.RULER).lines(one, four)
                .step(Tool.CHALK).mark(one, Sign.LUCK, 1).mark(four, Sign.LUCK, 4)
                .step(Tool.HAND).area(5.0D)
                .step(Tool.HAND).area(5.0D).flies(Body.PIG, pig, pig, 1.9D)
                .build();
    }

    private static Lesson state() {
        return new LessonBuilder("state", Group.CIRCLES)
                .step(Tool.RULER).lines(around(4, 3.0D, 1))
                .step(Tool.CHALK).mark(corner(4, 3.0D, 0), Sign.SELF, 0).mark(corner(4, 3.0D, 1), Sign.SWIFTNESS, 0)
                .step(Tool.CHALK).mark(corner(4, 3.0D, 2), Sign.AMOUNT, 4).mark(corner(4, 3.0D, 3), Sign.TIME, 4)
                .step(Tool.HAND).stands(Body.PLAYER, new Spot(1.5D, -1.5D), Sign.SWIFTNESS)
                .build();
    }

    /** Four of eight dots, and the time of a square stays empty, because growing is done at once. */
    private static Lesson property() {
        Mark growth = new Mark(Spot.CENTER, Sign.PROPERTY, 0, "mathmod:growth");
        return new LessonBuilder("property", Group.CIRCLES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(4, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(4, 3.0D, 0), Sign.CREATURES, 0).mark(corner(4, 3.0D, 1), growth.sign(), 0, growth.matter())
                .step(Tool.CHALK).mark(corner(4, 3.0D, 2), Sign.AMOUNT, 8)
                .step(Tool.HAND).stands(Body.PIG, new Spot(1.5D, -1.5D), growth).stands(Body.PIG, new Spot(-2.0D, 1.0D), growth)
                .build();
    }

    private static Lesson sealSquare() {
        String barrel = "minecraft:barrel[facing=up]";
        return new LessonBuilder("seal_square", Group.CIRCLES)
                .step(Tool.BLOCKS).put(3, 0, -3, barrel).put(3, 1, -3, barrel).put(3, 0, 3, barrel).put(-3, 0, 3, barrel)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(4, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(4, 3.0D, 0), Sign.BLOCK, 0, "minecraft:barrel").mark(corner(4, 3.0D, 1), Sign.SEALED, 0)
                .step(Tool.HAND).area(5.0D).closes(3, 0, -3, barrel).closes(3, 1, -3, barrel).closes(3, 0, 3, barrel).closes(-3, 0, 3, barrel)
                .build();
    }

    private static Lesson line() {
        return new LessonBuilder("line", Group.CIRCLES)
                .step(Tool.RULER).lines(north(2.0D), north(-2.0D))
                .step(Tool.CHALK).mark(north(2.0D), Sign.SELF, 0).mark(north(-2.0D), Sign.GAZE, 8)
                .step(Tool.HAND).jumps(new Spot(-1.5D, 0.0D), new Spot(4.5D, -4.0D))
                .build();
    }

    /** The nearest one goes where the player looks, and the other one keeps its place beside it. */
    private static Lesson sealedLine() {
        String chest = "minecraft:chest[facing=west]";
        String barrel = "minecraft:barrel[facing=up]";
        return new LessonBuilder("sealed_line", Group.CIRCLES)
                .step(Tool.BLOCKS).sealed(2, 0, 0, chest).sealed(2, 0, 1, barrel)
                .step(Tool.RULER).lines(north(2.0D), north(-2.0D))
                .step(Tool.CHALK).mark(north(2.0D), Sign.SEALED, 0).mark(north(-2.0D), Sign.GAZE, 4)
                .step(Tool.COMPASS).circle(Spot.CENTER, east(4.0D))
                .step(Tool.HAND).turn(2, 0, 0, "minecraft:air").turn(2, 0, 1, "minecraft:air")
                .trip("minecraft:chest", new Place(2.0D, 0.5D, 0.0D), new Place(5.0D, 0.5D, -3.0D)).trip("minecraft:barrel", new Place(2.0D, 0.5D, 1.0D), new Place(5.0D, 0.5D, -2.0D))
                .sealed(5, 0, -3, chest).sealed(5, 0, -2, barrel)
                .build();
    }

    private static Lesson measure() {
        return new LessonBuilder("measure", Group.CIRCLES)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(5.0D)).figure(new Shape(5, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(5, 3.0D, 0), Sign.CREATURES, 0).mark(corner(5, 3.0D, 1), Sign.COUNT, 0)
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.BLOCKS).put(1, 0, 0, "minecraft:redstone_lamp")
                .step(Tool.HAND).area(5.0D).turn(1, 0, 0, "minecraft:redstone_lamp[lit=true]")
                .stands(Body.PIG, new Spot(-3.0D, 2.0D)).stands(Body.PIG, new Spot(3.0D, 2.5D)).stands(Body.PIG, new Spot(-2.5D, -3.0D))
                .build();
    }

    // ---- rituals

    private static Lesson correspondence() {
        return new LessonBuilder("correspondence", Group.RITUALS)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(4.0D)).figure(new Shape(4, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(4, 3.0D, 0), Sign.SELF, 0).mark(corner(4, 3.0D, 1), Sign.SWIFTNESS, 0)
                .mark(corner(4, 3.0D, 2), Sign.AMOUNT, 4).mark(corner(4, 3.0D, 3), Sign.TIME, 8)
                .step(Tool.BLOCKS).structure("rituals/correspondence_altar")
                .step(Tool.BLOCKS).witnesses("minecraft:quartz")
                .step(Tool.HAND).lit().stands(Body.PLAYER, new Spot(1.5D, -1.5D), Sign.SWIFTNESS).dial(corner(4, 3.0D, 0), 100, "1").dial(corner(4, 3.0D, 3), 100, "20 min")
                .build();
    }

    /** A light sensor that lights an altar, and a comparator that tells how it goes. */
    private static Lesson wake() {
        LessonBuilder lesson = new LessonBuilder("wake", Group.RITUALS)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(4.0D)).figure(new Shape(4, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(4, 3.0D, 0), Sign.SELF, 0).mark(corner(4, 3.0D, 1), Sign.SWIFTNESS, 0)
                .mark(corner(4, 3.0D, 2), Sign.AMOUNT, 4).mark(corner(4, 3.0D, 3), Sign.TIME, 8)
                .step(Tool.BLOCKS).structure("rituals/correspondence_altar").witnesses("minecraft:quartz")
                .step(Tool.BLOCKS);
        for (int x = 1; x <= 6; x++) {
            lesson.put(x, 0, 0, "mathmod:chalk_glyph[west=true" + (x < 6 ? ",east=true]" : "]"));
        }
        return lesson.step(Tool.BLOCKS).turn(6, 0, 0, "mathmod:chalk_glyph[west=true,trigger=true]")
                .step(Tool.BLOCKS).put(7, 0, 0, "minecraft:daylight_detector")
                .step(Tool.HAND).lit().stands(Body.PLAYER, new Spot(1.5D, -1.5D), Sign.SWIFTNESS).label(new Place(7.0D, 0.9D, 0.0D), "15")
                .step(Tool.BLOCKS).put(-1, 0, 0, "minecraft:comparator[facing=east,powered=true]").label(new Place(-1.0D, 0.8D, 0.0D), "2")
                .build();
    }

    /** Three Anchors: one counts foes, the next one throws them, and the last one sounds an alarm. */
    private static Lesson chain() {
        LessonBuilder lesson = new LessonBuilder("chain", Group.CIRCLES)
                .step(Tool.COMPASS).figure(new Shape(5, 1), Spot.CENTER, north(2.0D), false)
                .step(Tool.CHALK).mark(corner(5, 2.0D, 0), Sign.FOES, 0).mark(corner(5, 2.0D, 1), Sign.COUNT, 0)
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.NOTE, 0)
                .step(Tool.BLOCKS).leaves(-8, 0)
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(2.0D), false)
                .step(Tool.CHALK).mark(corner(3, 2.0D, 0), Sign.FOES, 0).mark(corner(3, 2.0D, 1), Sign.UP, 0).mark(corner(3, 2.0D, 2), Sign.IMPULSE, 8)
                .mark(Spot.CENTER, Sign.NOTE, 0)
                .step(Tool.BLOCKS).leaves(-4, 0)
                .step(Tool.COMPASS).figure(new Shape(5, 1), Spot.CENTER, north(2.0D), false)
                .step(Tool.CHALK).mark(corner(5, 2.0D, 0), Sign.FOES, 0).mark(corner(5, 2.0D, 1), Sign.COUNT, 0).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.BLOCKS).put(1, 0, 0, "minecraft:redstone_lamp")
                .step(Tool.BLOCKS);
        // Straight on: two lines that meet at a corner would be one, and wake both at once.
        for (int i = -7; i <= -5; i++) {
            String state = "mathmod:chalk_glyph[" + (i == -7 ? "east=true]" : i == -6 ? "east=true,west=true]" : "west=true]");
            lesson.put(i, 0, 0, state).put(i + 4, 0, 0, state);
        }
        lesson.step(Tool.HAND);
        numbers(lesson).step(Tool.HAND).turn(1, 0, 0, "minecraft:redstone_lamp[lit=true]");
        return numbers(lesson)
                .build();
    }

    private static LessonBuilder numbers(LessonBuilder lesson) {
        return lesson.label(new Place(-8.0D, 1.6D, 0.0D), "1").label(new Place(-4.0D, 1.6D, 0.0D), "2").label(new Place(0.0D, 1.6D, 0.0D), "3");
    }

    /** What the Choir sings, small enough to stay among its note blocks, for a place where the ground around belongs to others. */
    public static ChalkDrawing smallSong() {
        return song("choir", 2.0D).drawing().withoutGuides();
    }

    private static LessonBuilder song(String id, double size) {
        Spot wave = corner(3, size, 0);
        return new LessonBuilder(id, Group.RITUALS)
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(size), false)
                .step(Tool.COMPASS).circle(wave, north(size - 1.0D)).circle(wave, north(size - 2.0D))
                .step(Tool.CHALK).mark(corner(3, size, 1), Sign.SELF, 0).mark(corner(3, size, 2), Sign.UP, 0).mark(wave, Sign.WAVE, 0)
                .step(Tool.CHALK).mark(north(size + 1.0D), Sign.TURN_0, 0).mark(north(size + 2.0D), Sign.TURN_4, 0);
    }

    private static Lesson choir() {
        Spot wave = corner(3, 3.0D, 0);
        LessonBuilder lesson = tuned(song("choir", 3.0D).step(Tool.BLOCKS).structure("rituals/harmonic_choir").step(Tool.HAND));
        Spot place = new Spot(1.5D, 0.0D);
        return lesson.step(Tool.HAND).lit().flies(Body.PLAYER, place, place, 7.0D).dial(wave, 100, "4x").build();
    }

    /** What the choir sings goes away on a sheet, and pushes somebody far from it. */
    private static Lesson fold() {
        LessonBuilder lesson = tuned(song("fold", 3.0D).step(Tool.BLOCKS).structure("rituals/harmonic_choir"));
        Spot beside = new Spot(1.5D, 0.0D);
        Spot away = new Spot(9.0D, 0.0D);
        return lesson.step(Tool.SHEET).points(Spot.CENTER).stands(Body.PLAYER, beside)
                .step(Tool.HAND).jumps(beside, away)
                .step(Tool.SHEET).flies(Body.PLAYER, away, away, 7.0D)
                .build();
    }

    private static LessonBuilder tuned(LessonBuilder lesson) {
        int[] notes = {0, 12, 19, 24};
        int[][] places = {{-4, -4}, {4, -4}, {4, 4}, {-4, 4}};
        for (int i = 0; i < notes.length; i++) {
            lesson.turn(places[i][0], 2, places[i][1], "minecraft:note_block[note=" + notes[i] + "]").label(new Place(places[i][0], 3.6D, places[i][1]), Integer.toString(notes[i]));
        }
        return lesson;
    }

    private static Lesson triangulation() {
        return new LessonBuilder("triangulation", Group.RITUALS)
                .step(Tool.RULER).lines(north(3.0D), north(-3.0D))
                .step(Tool.CHALK).mark(north(3.0D), Sign.SELF, 0).mark(north(-3.0D), Sign.GAZE, 4)
                .step(Tool.BLOCKS).structure("rituals/triangulation")
                .step(Tool.BLOCKS).witnesses("minecraft:quartz")
                .step(Tool.HAND).lit().beam(Spot.CENTER.at(6.0D, Math.toRadians(20.0D))).beam(Spot.CENTER.at(6.0D, Math.toRadians(80.0D)))
                .step(Tool.HAND).beam(Spot.CENTER.at(6.0D, Math.toRadians(20.0D))).beam(Spot.CENTER.at(6.0D, Math.toRadians(80.0D)))
                .jumps(new Spot(-1.5D, 0.0D), Spot.CENTER.at(6.0D, Math.toRadians(80.0D)))
                .build();
    }

    private static Lesson gnomon() {
        Spot gaze = north(-2.0D);
        return new LessonBuilder("gnomon", Group.RITUALS)
                .step(Tool.RULER).lines(north(2.0D), gaze)
                .step(Tool.COMPASS).circle(gaze, north(-3.0D)).circle(gaze, Spot.CENTER)
                .step(Tool.CHALK).mark(north(2.0D), Sign.SELF, 0).mark(gaze, Sign.GAZE, 0)
                .step(Tool.CHALK).mark(north(-3.0D), Sign.TURN_1, 0).mark(north(-4.0D), Sign.TURN_2, 0)
                .step(Tool.BLOCKS).structure("rituals/eratosthenes_gnomon")
                .step(Tool.HAND).lit().dial(gaze, 100, "2/2")
                .step(Tool.HAND).jumps(new Spot(2.0D, -1.5D), new Spot(7.0D, 0.0D)).beam(new Spot(7.0D, 0.0D))
                .build();
    }

    private static Lesson sun() {
        return new LessonBuilder("sun", Group.RITUALS)
                .step(Tool.RULER).lines(north(2.0D), north(-2.0D))
                .step(Tool.CHALK).mark(north(2.0D), Sign.SUN, 0).mark(north(-2.0D), Sign.TURN_4, 0)
                .step(Tool.BLOCKS).structure("rituals/eratosthenes_gnomon")
                .step(Tool.CHALK)
                .step(Tool.HAND).lit()
                .build();
    }

    private static Lesson lathe() {
        LessonBuilder lesson = new LessonBuilder("lathe", Group.RITUALS)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(2.0D))
                .step(Tool.BLOCKS);
        List<Put> bench = ManualStructures.read("rituals/cavalieri_lathe");
        // The mould is what stands over the north side of the Anchor.
        List<Put> mould = bench.stream().filter(put -> put.cell().x() == 0 && put.cell().z() <= 0 && put.cell().y() > 0).toList();
        lesson.puts(bench.stream().filter(put -> !mould.contains(put)).toList()).step(Tool.BLOCKS).puts(mould).step(Tool.HAND).lit();
        Map<Cell, String> outline = mould.stream().collect(Collectors.toMap(put -> new Cell(-put.cell().z(), put.cell().y() - 1, 0), Put::block));
        Piece solid = new Piece(CircleReading.of(lesson.drawing()).slice().orElseThrow(), outline.keySet());
        Map<Cell, Put> taken = bench.stream().collect(Collectors.toMap(Put::cell, Function.identity()));
        List<Put> built = new ArrayList<>();
        for (int y = 0; y < solid.height(); y++) {
            int height = y;
            solid.parts(y).stream().filter(part -> !taken.containsKey(new Cell(part.x(), height, part.z())))
                    .forEach(part -> built.add(new Put(new Cell(part.x(), height, part.z()), outline.get(part.mould()), "", null, true)));
        }
        return lesson.puts(built).build();
    }

    // ---- the network

    private static LessonBuilder store(LessonBuilder lesson) {
        return lesson.step(Tool.COMPASS).circle(Spot.CENTER, north(4.0D)).figure(new Shape(4, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(4, 3.0D, 0), Sign.ANYTHING, 0).mark(corner(4, 3.0D, 1), Sign.NETWORK, 0);
    }

    private static Lesson center() {
        return store(new LessonBuilder("center", Group.NETWORK))
                .step(Tool.BLOCKS).structure("rituals/network_center")
                .step(Tool.BLOCKS).witnesses("minecraft:quartz")
                .step(Tool.HAND).lit().dial(corner(4, 3.0D, 0), 10, "3/27").dial(corner(4, 3.0D, 1), 100, "512")
                .build();
    }

    /** A furnace that touches the Anchor on the east, and a chest of the store. */
    private static LessonBuilder furnace(LessonBuilder lesson) {
        return lesson.step(Tool.BLOCKS).put(1, 0, 0, "minecraft:furnace[facing=south]").put(-4, 0, -3, "minecraft:chest[facing=south]");
    }

    private static Lesson carry() {
        return furnace(new LessonBuilder("carry", Group.NETWORK))
                .step(Tool.RULER).lines(north(2.0D), north(-2.0D))
                .step(Tool.CHALK).mark(north(2.0D), Sign.MATTER, 0, COAL)
                .step(Tool.CHALK).mark(north(-2.0D), Sign.HERE, 0)
                .step(Tool.HAND).trip(COAL, STORE, new Place(1.0D, 0.5D, 0.0D)).trip(COAL, STORE, new Place(1.0D, 0.5D, 0.0D)).trip(COAL, STORE, new Place(1.0D, 0.5D, 0.0D))
                .dial(north(2.0D), 100, "64").dial(north(-2.0D), 100, "")
                .build();
    }

    private static Lesson roll() {
        return new LessonBuilder("roll", Group.GREAT)
                .step(Tool.COMPASS).circle(Spot.CENTER, east(3.0D))
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.ROLL, 0)
                .step(Tool.HAND).stands(Body.PLAYER, north(-2.0D), Sign.ROLL)
                .step(Tool.HAND).stands(Body.PLAYER, north(-2.0D), Sign.ROLL).stands(Body.PLAYER, east(2.0D), Sign.ROLL)
                .build();
    }

    /** All of it is smaller than in the world, where the corners are at least twelve blocks away. */
    private static Lesson ward() {
        LessonBuilder lesson = new LessonBuilder("ward", Group.GREAT)
                .step(Tool.BLOCKS).put(0, 0, -5, "mathmod:rune_anchor").put(-5, 0, 0, "mathmod:remainder_cistern")
                .step(Tool.RULER).lines(around(4, 5.0D, 1))
                .step(Tool.CHALK).stands(Body.PLAYER, north(4.0D), Sign.ROLL)
                .step(Tool.BLOCKS);
        new GreatProfile(true, 3).cells(GreatProfile.Drawn.FIRST).forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        return lesson
                .step(Tool.HAND).lit().area(8.0D).stands(Body.PLAYER, new Spot(2.0D, 2.0D), Sign.RESISTANCE).flies(Body.ZOMBIE, new Spot(5.0D, 6.0D), new Spot(6.5D, 8.0D), 0.5D)
                .build();
    }

    /** The same with a cone that a ruler puts together, corner by corner. */
    private static Lesson outline() {
        List<GreatProfile.Cell> cone = Outline.first(3, 1).with(0, 7).orElseThrow().cells();
        LessonBuilder lesson = new LessonBuilder("outline", Group.GREAT)
                .step(Tool.BLOCKS).put(0, 0, -5, "mathmod:rune_anchor").put(-5, 0, 0, "mathmod:remainder_cistern")
                .step(Tool.RULER).lines(around(4, 5.0D, 1))
                .step(Tool.RULER);
        cone.stream().filter(cell -> cell.up() == 1).forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        lesson.step(Tool.BLOCKS);
        cone.stream().filter(cell -> cell.up() > 1).forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        return lesson
                .step(Tool.HAND).lit().area(8.0D).stands(Body.PLAYER, new Spot(2.0D, 2.0D), Sign.RESISTANCE).flies(Body.ZOMBIE, new Spot(5.0D, 6.0D), new Spot(6.5D, 8.0D), 0.5D)
                .build();
    }

    /** A circle beside the axis, and the set square that says where it is after one turn. */
    private static Lesson motion() {
        LessonBuilder lesson = new LessonBuilder("motion", Group.GREAT)
                .step(Tool.BLOCKS).put(0, 0, -5, "mathmod:rune_anchor").put(-5, 0, 0, "mathmod:remainder_cistern").put(0, 0, 0, "mathmod:rune_anchor")
                .step(Tool.RULER).lines(around(4, 5.0D, 1))
                .step(Tool.COMPASS);
        GreatProfile.free(true, Outline.ring(4, 3, 1, false)).cells(GreatProfile.Drawn.SECOND).forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        return lesson
                .step(Tool.SET_SQUARE).put(0, 0, 0, "mathmod:rune_anchor")
                .step(Tool.HAND).lit().flies(Body.ZOMBIE, new Spot(5.0D, 5.0D), new Spot(6.5D, 7.0D), 0.5D)
                .build();
    }

    /** The Cipher of a jump in the middle of a triangle, which then lifts everybody under the arc. */
    private static Lesson spread() {
        LessonBuilder lesson = new LessonBuilder("spread", Group.GREAT)
                .step(Tool.BLOCKS).put(0, 0, 0, "mathmod:rune_anchor").put(0, 0, -8, "mathmod:rune_anchor").put(7, 0, 4, "mathmod:rune_anchor").put(-7, 0, 4, "mathmod:rune_anchor")
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(8.0D), false)
                .step(Tool.CHALK);
        CipherPixels.parse(ARROW).getOrThrow().pixels().forEach(pixel -> lesson.put(pixel.x(), 0, pixel.z(), "mathmod:cipher_pixel"));
        lesson.step(Tool.CHALK).stands(Body.PLAYER, north(6.5D), Sign.ROLL).step(Tool.BLOCKS);
        new GreatProfile(true, 3).cells(GreatProfile.Drawn.FIRST).forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        return lesson
                .step(Tool.HAND).lit().area(10.0D).flies(Body.PLAYER, new Spot(2.0D, 2.0D), new Spot(2.0D, 2.0D), 2.0D).flies(Body.PLAYER, new Spot(-2.5D, 1.0D), new Spot(-2.5D, 1.0D), 2.0D)
                .build();
    }

    /** A column, because a ruler makes it and only a Chamber takes one. */
    private static Lesson chamber() {
        LessonBuilder lesson = new LessonBuilder("chamber", Group.GREAT)
                .step(Tool.COMPASS).circle(Spot.CENTER, east(3.0D))
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.CHAMBER, 0)
                .step(Tool.BLOCKS);
        GreatProfile.box(true, 2, 6).cells(GreatProfile.Drawn.FIRST).forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        return lesson
                .step(Tool.HAND).put(3, 0, 3, "mathmod:remainder_cistern").lit().dial(Spot.CENTER, 0, "0")
                .step(Tool.HAND).put(0, -1, 0, "minecraft:hopper").trip(COAL, STORE, new Place(0.0D, 3.5D, 0.0D)).trip(COAL, STORE, new Place(0.0D, 3.5D, 0.0D))
                .dial(Spot.CENTER, 40, "139k")
                .build();
    }

    /** All of it is smaller than in the world, as in the lesson of the Ward. */
    private static Lesson nexus() {
        LessonBuilder lesson = new LessonBuilder("nexus", Group.GREAT)
                .step(Tool.BLOCKS).put(0, 0, -5, "mathmod:rune_anchor").put(0, 0, 5, "mathmod:remainder_cistern")
                .step(Tool.RULER).lines(around(4, 5.0D, 1))
                .step(Tool.BLOCKS);
        GreatProfile.box(false, 2, 3).cells(GreatProfile.Drawn.FIRST).forEach(cell -> lesson.put(0, cell.up(), cell.across() - 5, "minecraft:deepslate_bricks"));
        lesson.step(Tool.BLOCKS);
        new GreatProfile(true, 3).cells(GreatProfile.Drawn.FIRST).forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        Place kept = new Place(0.0D, 3.0D, -5.0D);
        return lesson
                .step(Tool.HAND).lit().area(8.0D).trip(COAL, new Place(-5.0D, 0.5D, 3.0D), kept).trip("minecraft:raw_iron", new Place(5.0D, 0.5D, 3.0D), kept)
                .build();
    }

    /** All of it is smaller than in the world, and so is the Step. The gallery is a tunnel in one side of a rock. */
    private static Lesson drill() {
        LessonBuilder lesson = new LessonBuilder("drill", Group.GREAT)
                .step(Tool.BLOCKS).put(0, 0, -5, "mathmod:rune_anchor").put(0, 1, -5, "minecraft:chest[facing=south]")
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(5.0D), false)
                .step(Tool.BLOCKS);
        GreatProfile.tip(true, GreatProfile.MIN_STEP).cells(GreatProfile.Drawn.SECOND).forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        return lesson
                .step(Tool.HAND).area(8.0D)
                .step(Tool.HAND).lit().area(8.0D).trip("minecraft:cobblestone", new Place(8.0D, 1.0D, 0.0D), new Place(0.0D, 1.5D, -5.0D))
                .trip("minecraft:raw_iron", new Place(8.0D, 1.0D, 3.0D), new Place(0.0D, 1.5D, -5.0D)).dial(Spot.CENTER, 25, "25%")
                .build();
    }

    /** The disc and the chest on two corners of a hexagon, and the Cistern on the one of the order. */
    private static Lesson melting() {
        LessonBuilder lesson = new LessonBuilder("melting", Group.GREAT)
                .step(Tool.BLOCKS).put(0, 0, -6, "mathmod:rune_anchor").put(5, 0, -3, "mathmod:rune_anchor").put(5, 1, -3, "minecraft:chest[facing=south]").put(0, 0, 6, "mathmod:remainder_cistern")
                .step(Tool.COMPASS).figure(new Shape(6, 1), Spot.CENTER, north(6.0D), false)
                .step(Tool.BLOCKS);
        new GreatProfile(true, 3).cells(GreatProfile.Drawn.FIRST).forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        Place chest = new Place(5.0D, 1.5D, -3.0D);
        Place crucible = new Place(0.0D, 3.0D, 0.0D);
        return lesson
                .step(Tool.HAND).lit().trip("minecraft:iron_ingot", chest, crucible).trip("minecraft:amethyst_shard", chest, crucible).trip(COAL, chest, crucible).dial(Spot.CENTER, 50, "4/8")
                .step(Tool.HAND).trip("mathmod:alloy_ingot", crucible, chest)
                .build();
    }

    /** The same triangle with a pole in its middle. What comes back comes from under the floor. */
    private static Lesson descent() {
        LessonBuilder lesson = new LessonBuilder("descent", Group.GREAT)
                .step(Tool.BLOCKS).put(0, 0, -5, "mathmod:rune_anchor").put(0, 1, -5, "minecraft:chest[facing=south]")
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(5.0D), false)
                .step(Tool.BLOCKS);
        GreatProfile.pole(true).cells().forEach(cell -> lesson.put(cell.across(), cell.up(), 0, "minecraft:stone_bricks"));
        Place chest = new Place(0.0D, 1.5D, -5.0D);
        return lesson
                .step(Tool.HAND).area(8.0D)
                .step(Tool.HAND).lit().area(8.0D).trip("minecraft:raw_iron", new Place(6.0D, 0.0D, 3.0D), chest)
                .trip("minecraft:raw_gold", new Place(-6.0D, 0.0D, 3.0D), chest).trip("minecraft:diamond", new Place(3.0D, 0.0D, 6.0D), chest).dial(Spot.CENTER, 50, "2/6")
                .build();
    }

    private static Lesson sheet() {
        ChalkDrawing ore = ChalkDrawing.EMPTY.line(north(2.0D), north(-2.0D), false).drawing()
                .mark(new Mark(north(2.0D), Sign.MATTER, 0, "minecraft:raw_iron")).drawing().mark(new Mark(north(-2.0D), Sign.HERE, 0)).drawing();
        Place furnace = new Place(4.0D, 0.5D, 0.0D);
        return new LessonBuilder("sheet", Group.NETWORK)
                .step(Tool.BLOCKS).put(4, 0, 0, "minecraft:furnace[facing=south]").put(-4, 0, -3, "minecraft:chest[facing=south]")
                .step(Tool.RULER).lines(north(2.0D), north(-2.0D))
                .step(Tool.CHALK).mark(north(2.0D), Sign.MATTER, 0, "minecraft:raw_iron").mark(north(-2.0D), Sign.HERE, 0)
                .step(Tool.SHEET).points(Spot.CENTER)
                .step(Tool.SHEET).sheet(4, 1, 0, "up", ore)
                .step(Tool.HAND).trip("minecraft:raw_iron", STORE, new Place(4.0D, 1.0D, 0.0D)).trip("minecraft:raw_iron", STORE, new Place(4.0D, 1.0D, 0.0D))
                .turn(4, 0, 0, "minecraft:furnace[facing=south,lit=true]").tripBack("minecraft:iron_ingot", furnace, STORE)
                .build();
    }

    private static Lesson keep() {
        return furnace(new LessonBuilder("keep", Group.NETWORK))
                .step(Tool.RULER).lines(around(4, 3.0D, 1))
                .step(Tool.CHALK).mark(corner(4, 3.0D, 0), Sign.MATTER, 0, COAL).mark(corner(4, 3.0D, 1), Sign.HERE, 0)
                .step(Tool.CHALK).mark(corner(4, 3.0D, 2), Sign.AMOUNT, 1)
                .step(Tool.HAND).trip(COAL, STORE, new Place(1.0D, 0.5D, 0.0D)).dial(corner(4, 3.0D, 0), 100, "56").dial(corner(4, 3.0D, 2), 100, "8")
                .build();
    }

    private static Lesson make() {
        Place table = new Place(1.0D, 0.5D, 0.0D);
        LessonBuilder lesson = new LessonBuilder("make", Group.NETWORK)
                .step(Tool.BLOCKS).put(1, 0, 0, "minecraft:crafting_table").put(-4, 0, -3, "minecraft:chest[facing=south]")
                .step(Tool.COMPASS).figure(new Shape(6, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(6, 3.0D, 0), Sign.MATTER, 0, "minecraft:piston")
                .step(Tool.CHALK).mark(corner(6, 3.0D, 5), Sign.AMOUNT, 1)
                .step(Tool.HAND).dial(corner(6, 3.0D, 0), 100, "8").dial(corner(6, 3.0D, 5), 100, "8").tripBack("minecraft:piston", table, STORE);
        for (String item : List.of("oak_planks", "cobblestone", "iron_ingot", "redstone")) {
            lesson.trip("minecraft:" + item, STORE, table);
        }
        return lesson.build();
    }

    /** The Anchor stands beside blue ice, which is what makes it worth to burn. */
    private static Lesson engine() {
        Place middle = new Place(0.0D, 1.0D, 0.0D);
        LessonBuilder lesson = new LessonBuilder("engine", Group.NETWORK)
                .step(Tool.BLOCKS).put(-4, 0, -3, "minecraft:chest[facing=south]").put(4, 0, -3, "mathmod:accumulator[fill=0]")
                .step(Tool.COMPASS).figure(new Shape(6, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(6, 3.0D, 0), Sign.SPARK, 0).mark(corner(6, 3.0D, 3), Sign.MATTER, 0, COAL)
                .step(Tool.BLOCKS).put(1, 0, 0, "minecraft:blue_ice")
                .step(Tool.HAND);
        for (int i = 0; i < 3; i++) {
            lesson.trip(COAL, STORE, middle);
        }
        return lesson.turn(4, 0, -3, "mathmod:accumulator[fill=4]").build();
    }

    /** Below the Anchor is a shaft, with another Anchor on its floor. The model shows no more than the floor, so the words tell of it. */
    private static Lesson height() {
        Place middle = new Place(0.0D, 1.0D, 0.0D);
        LessonBuilder lesson = new LessonBuilder("height", Group.NETWORK)
                .step(Tool.BLOCKS).put(-4, 0, -3, "minecraft:chest[facing=south]").put(4, 0, -3, "mathmod:accumulator[fill=0]")
                .step(Tool.BLOCKS).put(0, -6, 0, "mathmod:rune_anchor")
                .step(Tool.COMPASS).figure(new Shape(6, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(6, 3.0D, 0), Sign.SPARK, 0).mark(corner(6, 3.0D, 3), Sign.BLOCK, 0, "minecraft:stone")
                .step(Tool.HAND);
        for (int i = 0; i < 3; i++) {
            lesson.trip("minecraft:stone", STORE, middle).trip("minecraft:cobblestone", middle, STORE);
        }
        return lesson.turn(4, 0, -3, "mathmod:accumulator[fill=2]").build();
    }

    /** Two nodes over the Anchor and four around, with a bar between those that are near. */
    private static void eightFaces(LessonBuilder lesson, String block) {
        Node low = new Node(0, 1, 0);
        Node top = new Node(0, 11, 0);
        List<Node> around = List.of(new Node(0, 6, -5), new Node(5, 6, 0), new Node(0, 6, 5), new Node(-5, 6, 0));
        Stream.concat(Stream.of(low, top), around.stream()).forEach(node -> lesson.put(node.x(), node.y(), node.z(), block));
        for (int i = 0; i < around.size(); i++) {
            Node node = around.get(i);
            Stream.of(low, top, around.get((i + 1) % around.size())).flatMap(end -> Node.between(node, end).stream()).forEach(bar -> lesson.put(bar.x(), bar.y(), bar.z(), "mathmod:chalk_bar"));
        }
    }

    private static Lesson matter() {
        LessonBuilder lesson = new LessonBuilder("matter", Group.NETWORK)
                .step(Tool.BLOCKS).put(-4, 0, -3, "minecraft:chest[facing=south]").put(4, 0, -3, "mathmod:accumulator[fill=4]")
                .step(Tool.COMPASS).figure(new Shape(6, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(6, 3.0D, 0), Sign.MATTER, 0, "minecraft:stone").mark(corner(6, 3.0D, 2), Sign.HERE, 0).mark(corner(6, 3.0D, 3), Sign.SPARK, 0)
                .step(Tool.BLOCKS);
        eightFaces(lesson, "minecraft:diamond_block");
        return lesson.step(Tool.HAND).turn(4, 0, -3, "mathmod:accumulator[fill=2]").trip("minecraft:stone", new Place(0.0D, 1.0D, 0.0D), STORE).build();
    }

    private static Lesson oven() {
        LessonBuilder lesson = new LessonBuilder("oven", Group.NETWORK).step(Tool.BLOCKS);
        for (int x : new int[]{-3, 3}) {
            lesson.put(x, 0, 0, "minecraft:furnace[facing=" + (x < 0 ? "east" : "west") + "]");
        }
        return lesson.step(Tool.COMPASS).circle(Spot.CENTER, north(4.0D))
                .step(Tool.COMPASS).figure(new Shape(4, 1), Spot.CENTER, north(2.0D), false)
                .step(Tool.CHALK).mark(corner(4, 2.0D, 0), Sign.HEAT, 0).mark(corner(4, 2.0D, 1), Sign.HERE, 0)
                .step(Tool.HAND).turn(-3, 0, 0, "minecraft:furnace[facing=east,lit=true]").turn(3, 0, 0, "minecraft:furnace[facing=west,lit=true]")
                .build();
    }

    private static Lesson orderSquare() {
        return new LessonBuilder("order_square", Group.NETWORK)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(4.0D))
                .step(Tool.COMPASS).figure(new Shape(4, 1), Spot.CENTER, north(2.0D), false)
                .step(Tool.CHALK).mark(corner(4, 2.0D, 0), Sign.ORDER, 0).mark(corner(4, 2.0D, 1), Sign.HERE, 0)
                .step(Tool.CHALK).mark(corner(4, 2.0D, 2), Sign.AMOUNT, 2)
                .step(Tool.HAND).area(4.0D)
                .build();
    }

    private static Lesson beam() {
        return new LessonBuilder("beam", Group.NETWORK)
                .step(Tool.RULER).lines(north(2.0D), north(-2.0D))
                .step(Tool.CHALK).mark(north(-2.0D), Sign.SPARK, 0).mark(north(2.0D), Sign.GAZE, 4)
                .step(Tool.BLOCKS).put(0, 0, -5, "minecraft:amethyst_block").put(5, 0, -5, "minecraft:furnace[facing=west]")
                .step(Tool.HAND).turn(5, 0, -5, "minecraft:furnace[facing=west,lit=true]")
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .build();
    }

    /** Half of it is entropy, so both rays are one line. */
    private static Lesson disc() {
        Place middle = new Place(0.0D, 1.0D, 0.0D);
        LessonBuilder lesson = new LessonBuilder("disc", Group.NETWORK)
                .step(Tool.BLOCKS).put(-4, 0, -3, "minecraft:chest[facing=south]").put(4, 0, -3, "mathmod:remainder_cistern")
                .step(Tool.COMPASS).circle(Spot.CENTER, north(3.0D))
                .step(Tool.RULER).lines(north(3.0D), north(-3.0D))
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.SPLIT, 0)
                .step(Tool.CHALK).mark(north(3.0D), Sign.MATTER, 0, "minecraft:raw_iron").mark(north(-3.0D), Sign.ENTROPY, 0)
                .step(Tool.HAND);
        for (int i = 0; i < 2; i++) {
            lesson.trip("minecraft:raw_iron", STORE, middle);
        }
        for (int i = 0; i < 4; i++) {
            lesson.tripBack("minecraft:iron_ingot", middle, STORE);
        }
        return lesson.tripBack("mathmod:dregs", middle, STORE).build();
    }

    /** Iron and amethyst in equal parts, in an order that half a turn does not change. */
    private static Lesson alloy() {
        return new LessonBuilder("alloy", Group.NETWORK)
                .step(Tool.COMPASS).circle(Spot.CENTER, north(3.0D))
                .step(Tool.RULER).lines(north(3.0D), north(-3.0D)).lines(east(3.0D), east(-3.0D))
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.JOIN, 0)
                .step(Tool.CHALK).mark(north(3.0D), Sign.MATTER, 0, "minecraft:iron_ingot").mark(east(3.0D), Sign.MATTER, 0, "minecraft:amethyst_shard")
                .step(Tool.CHALK).mark(north(-3.0D), Sign.MATTER, 0, "minecraft:iron_ingot").mark(east(-3.0D), Sign.MATTER, 0, "minecraft:amethyst_shard")
                .step(Tool.HAND)
                .build();
    }

    private static Lesson judgement() {
        Spot wheat = north(4.0D);
        return new LessonBuilder("judgement", Group.NETWORK)
                .step(Tool.COMPASS).circle(wheat, north(2.0D))
                .step(Tool.CHALK).mark(wheat, Sign.MATTER, 8, "minecraft:wheat")
                .step(Tool.COMPASS).circle(Spot.CENTER, east(3.0D))
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.BLOCKS).put(1, 0, 0, "minecraft:redstone_lamp")
                .step(Tool.HAND).turn(1, 0, 0, "minecraft:redstone_lamp[lit=true]").dial(wheat, 25, "2").dial(Spot.CENTER, 75, "6")
                .build();
    }

    /** A triangle that changes what touches the Anchor, and a pentagon on its north corner that says how much. */
    private static LessonBuilder ruled(LessonBuilder lesson, boolean together) {
        lesson.step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(4.0D), false);
        if (!together) {
            lesson.step(Tool.COMPASS);
        }
        return lesson.figure(new Shape(5, 1), north(4.0D), north(2.0D), false)
                .step(Tool.CHALK).mark(corner(3, 4.0D, 1), Sign.WORKING, 0).mark(corner(3, 4.0D, 2), Sign.HERE, 0);
    }

    private static Lesson night() {
        return ruled(new LessonBuilder("night", Group.NETWORK)
                .step(Tool.BLOCKS).put(1, 0, 0, "minecraft:copper_bulb"), false)
                .step(Tool.CHALK).mark(north(2.0D), Sign.NIGHT, 0)
                .step(Tool.HAND).turn(1, 0, 0, "minecraft:copper_bulb[lit=true]").dial(north(2.0D), 25, "2")
                .build();
    }

    /** The Roll, and another Anchor whose bell tells them that somebody came. */
    private static Lesson call() {
        return new LessonBuilder("call", Group.NETWORK)
                .step(Tool.COMPASS).circle(Spot.CENTER, east(3.0D))
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.ROLL, 0)
                .step(Tool.HAND).stands(Body.PLAYER, north(-2.0D), Sign.ROLL)
                .step(Tool.BLOCKS).leaves(10, 0)
                .step(Tool.COMPASS).figure(new Shape(5, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(corner(5, 3.0D, 0), Sign.ROLL, 0).mark(corner(5, 3.0D, 2), Sign.HERE, 0)
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.CALL, 0)
                .step(Tool.HAND).stands(Body.PLAYER, new Spot(-1.0D, 1.0D), Sign.ROLL).dial(corner(5, 3.0D, 0), 100, "8").dial(Spot.CENTER, 100, "8")
                .build();
    }

    private static Lesson door() {
        String half = "minecraft:iron_door[facing=west,half=";
        return ruled(new LessonBuilder("door", Group.NETWORK)
                .step(Tool.COMPASS).circle(Spot.CENTER, east(3.0D))
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.ROLL, 0)
                .step(Tool.HAND).stands(Body.PLAYER, north(-2.0D), Sign.ROLL)
                .step(Tool.BLOCKS).leaves(10, 0).put(1, 0, 0, half + "lower]").put(1, 1, 0, half + "upper]"), true)
                // From the corner nearest to the Anchor: who, which measure, and where.
                .step(Tool.CHALK).mark(north(2.0D), Sign.ROLL, 0).mark(new Spot(0.0D, -4.0D).at(2.0D, Math.PI + Math.PI * 4.0D / 5), Sign.HERE, 0)
                .step(Tool.HAND).turn(1, 0, 0, half + "lower,open=true]").turn(1, 1, 0, half + "upper,open=true]")
                .stands(Body.PLAYER, new Spot(-2.0D, 1.0D), Sign.ROLL).dial(north(2.0D), 100, "8")
                .build();
    }

    private static Lesson gather() {
        String wheat = "minecraft:wheat";
        return new LessonBuilder("gather", Group.NETWORK)
                .step(Tool.COMPASS).circle(Spot.CENTER, east(5.0D))
                .step(Tool.COMPASS).figure(new Shape(3, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(north(3.0D), Sign.ANYTHING, 0)
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.HERE, 0)
                .step(Tool.BLOCKS).put(-4, 0, -3, "minecraft:chest[facing=south]").trip(wheat, new Place(3.0D, 0.2D, 2.0D), STORE).trip(COAL, new Place(-1.0D, 0.2D, 3.0D), STORE)
                .step(Tool.HAND).stands(Body.PLAYER, new Spot(3.0D, 1.0D), Sign.ROLL).trip(wheat, new Place(2.0D, 0.2D, 2.0D), STORE)
                .build();
    }

    /** Takes the ores of a small wall to a chest, and the second line puts stone in their place. */
    private static Lesson haul() {
        Spot what = north(3.0D);
        Spot stone = east(-3.0D);
        Spot filled = north(-3.0D);
        String[] ores = {"minecraft:iron_ore", "minecraft:coal_ore", "minecraft:iron_ore"};
        String[] gifts = {"minecraft:raw_iron", COAL, "minecraft:raw_iron"};
        Place chest = new Place(1.0D, 0.5D, 0.0D);
        LessonBuilder lesson = new LessonBuilder("haul", Group.NETWORK)
                .step(Tool.BLOCKS);
        for (int i = 0; i < 9; i++) {
            lesson.put(i % 3 - 1, i / 3, -6, i / 3 == 1 ? ores[i % 3] : "minecraft:stone");
        }
        lesson.step(Tool.COMPASS).circle(Spot.CENTER, east(4.0D))
                .step(Tool.RULER).lines(what, east(3.0D))
                .step(Tool.CHALK).mark(what, Sign.BLOCK, 0, "#c:ores").mark(east(3.0D), Sign.HERE, 0)
                .step(Tool.BLOCKS).put(1, 0, 0, "minecraft:chest[facing=south]")
                .step(Tool.RULER).lines(stone, filled)
                .step(Tool.CHALK).mark(stone, Sign.MATTER, 0, "minecraft:cobblestone").mark(filled, Sign.BLOCK, 0, "#c:ores")
                .step(Tool.HAND);
        for (int i = 0; i < 3; i++) {
            Place ore = new Place(i - 1.0D, 1.5D, -6.0D);
            lesson.turn(i - 1, 1, -6, "minecraft:cobblestone").trip(gifts[i], ore, chest).tripBack("minecraft:cobblestone", chest, ore);
        }
        return lesson.build();
    }

    /** A wall that becomes another one where it stands, by the recipe of the bench beside the Anchor. */
    private static Lesson turn() {
        Spot made = corner(6, 3.0D, 0);
        Spot from = corner(6, 3.0D, 3);
        LessonBuilder lesson = new LessonBuilder("turn", Group.NETWORK)
                .step(Tool.BLOCKS);
        for (int i = 0; i < 9; i++) {
            lesson.put(i % 3 - 1, i / 3, -6, "minecraft:stone");
        }
        lesson.step(Tool.BLOCKS).put(1, 0, 0, "minecraft:stonecutter[facing=south]")
                .step(Tool.COMPASS).circle(Spot.CENTER, east(4.0D))
                .step(Tool.COMPASS).figure(new Shape(6, 1), Spot.CENTER, north(3.0D), false)
                .step(Tool.CHALK).mark(made, Sign.MATTER, 0, "minecraft:stone_bricks")
                .step(Tool.CHALK).mark(from, Sign.BLOCK, 0, "minecraft:stone")
                .step(Tool.HAND);
        for (int i = 0; i < 9; i++) {
            lesson.turn(i % 3 - 1, i / 3, -6, "minecraft:stone_bricks");
        }
        return lesson.build();
    }

    private static Lesson list() {
        Spot metals = north(7.0D);
        Spot each = new Spot(2.0D, -5.0D);
        Spot most = new Spot(-2.0D, -3.0D);
        return dust(new LessonBuilder("list", Group.NETWORK)
                .step(Tool.RULER).lines(Spot.CENTER, metals)
                .step(Tool.CHALK).mark(metals, Sign.MATTER, 0, "#c:raw_materials")
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.SET_SQUARE).square(DOWN, north(5.0D)).square(ACROSS, east(2.0D))
                .step(Tool.COMPASS).circle(each, north(5.0D))
                .step(Tool.CHALK).mark(each, Sign.MISSING, 0).mark(new Spot(2.0D, -7.0D), Sign.AMOUNT, 8).mark(new Spot(4.0D, -5.0D), Sign.GAP, 0)
                .step(Tool.SET_SQUARE).square(DOWN, north(3.0D)).square(ACROSS, east(-2.0D))
                .step(Tool.COMPASS).circle(most, north(3.0D))
                .step(Tool.CHALK).mark(most, Sign.GREATEST, 0).mark(new Spot(-2.0D, -1.0D), Sign.COIL, 0).mark(new Spot(-4.0D, -3.0D), Sign.GAP, 0).clearGuides()
                .step(Tool.BLOCKS), 11).dial(metals, 100, "8 5 2").dial(each, 100, "0 3 6").dial(Spot.CENTER, 75, "6")
                .build();
    }

    /** First the Roll, and then the line that makes a list of it, around another Anchor. */
    private static Lesson people() {
        Spot people = north(6.0D);
        Spot least = new Spot(2.0D, -3.0D);
        return dust(new LessonBuilder("people", Group.NETWORK)
                .step(Tool.COMPASS).circle(Spot.CENTER, east(3.0D))
                .step(Tool.CHALK).mark(Spot.CENTER, Sign.ROLL, 0)
                .step(Tool.HAND).stands(Body.PLAYER, north(-2.0D), Sign.ROLL)
                .step(Tool.BLOCKS).leaves(10, 0)
                .step(Tool.RULER).lines(Spot.CENTER, people)
                .step(Tool.CHALK).mark(people, Sign.ROLL, 0).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.SET_SQUARE).square(DOWN, north(3.0D)).square(ACROSS, east(2.0D))
                .step(Tool.COMPASS).circle(least, north(3.0D))
                .step(Tool.CHALK).mark(least, Sign.LEAST, 0).mark(new Spot(2.0D, -5.0D), Sign.COIL, 0).mark(new Spot(4.0D, -3.0D), Sign.GAP, 0).clearGuides()
                .step(Tool.BLOCKS), 8).stands(Body.PLAYER, new Spot(-3.0D, 1.0D)).dial(people, 50, "4").dial(Spot.CENTER, 50, "4")
                .build();
    }

    /** The list of people, with an answer for an empty house. */
    private static Lesson maybe() {
        Spot people = north(6.0D);
        Spot least = new Spot(2.0D, -3.0D);
        LessonBuilder lesson = dust(new LessonBuilder("maybe", Group.NETWORK)
                .step(Tool.RULER).lines(Spot.CENTER, people)
                .step(Tool.CHALK).mark(people, Sign.ROLL, 0).mark(Spot.CENTER, Sign.SIGNAL, 0)
                .step(Tool.COMPASS).square(DOWN, north(3.0D)).square(ACROSS, east(2.0D)).circle(least, north(3.0D))
                .step(Tool.CHALK).mark(least, Sign.LEAST, 0).mark(new Spot(2.0D, -5.0D), Sign.COIL, 0).mark(new Spot(4.0D, -3.0D), Sign.GAP, 0).clearGuides()
                .step(Tool.BLOCKS), 15).dial(people, 0, "0").dial(Spot.CENTER, 100, "8")
                .step(Tool.CHALK).mark(north(2.0D), Sign.MAYBE, 0);
        return turned(turned(lesson, 0).dial(people, 0, "0").dial(Spot.CENTER, 0, "\u2013")
                .step(Tool.HAND).stands(Body.PLAYER, new Spot(-3.0D, 1.0D), Sign.ROLL), 8).dial(people, 50, "4").dial(Spot.CENTER, 50, "4")
                .step(Tool.CHALK).mark(north(2.0D), Sign.MAYBE, 2)
                .build();
    }

    /** The dust of {@link #dust} with another strength. */
    private static LessonBuilder turned(LessonBuilder lesson, int power) {
        for (int i = 0; i < 4; i++) {
            lesson.turn(0, 0, i + 1, "minecraft:redstone_wire[north=side,south=side,power=" + Math.max(0, power - i) + "]");
        }
        return lesson;
    }

    /** Redstone dust from the Anchor to the south, each block one weaker than the one before. A lamp would not tell how strong it is. */
    private static LessonBuilder dust(LessonBuilder lesson, int power) {
        for (int i = 0; i < 4; i++) {
            lesson.put(0, 0, i + 1, "minecraft:redstone_wire[north=side,south=side,power=" + (power - i) + "]");
        }
        return lesson;
    }

    private static Lesson union() {
        Spot from = new Spot(6.0D, -2.0D);
        Spot to = new Spot(6.0D, 2.0D);
        return store(new LessonBuilder("union", Group.NETWORK))
                .step(Tool.SET_SQUARE).square(ACROSS, east(6.0D)).square(DOWN, north(2.0D)).square(DOWN, north(-2.0D))
                .step(Tool.RULER).lines(from, to).clearGuides()
                .step(Tool.CHALK).mark(from, Sign.ANYTHING, 0).mark(to, Sign.GAZE, 4)
                .step(Tool.BLOCKS).structure("rituals/network_center").witnesses("minecraft:quartz")
                .step(Tool.HAND).lit().beam(Spot.CENTER.at(8.0D, Math.toRadians(-20.0D))).beam(Spot.CENTER.at(8.0D, Math.toRadians(-80.0D)))
                .build();
    }
}
