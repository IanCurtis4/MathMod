package com.mathmod.program;

import com.mathmod.drawing.Chord;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Outline;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.tables.Property;
import com.mathmod.tables.Ranges;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Writes what a chalk circle says as a proof, so that a circle runs, is checked and costs like any other one. Dots
 * are eighths of the most that the server allows, and a corner without dots means half of it.
 */
public final class CircleProgram {
    /** A place holds a longer proof than a talisman. */
    public static final int BUDGET = 128;
    public static final int DOTS = 8;
    public static final int USUAL_DOTS = 4;
    /** Blocks that eight dots on a gaze reach. */
    private static final double EIGHTH_TURN = Math.PI / 4.0D;
    private static final int TICKS = 20;

    /** Stands for the way to a point where nobody asks which one, as for a price. */
    private static final Way SOMEWHERE = new Way(0.0D, 0.0D, 1.0D);

    /** A direction, one block long. */
    public record Way(double x, double y, double z) {
    }

    /** The node of the creature that a circle acts on when it stands beside a list. Whoever runs the proof says which one. */
    static final String EACH = "each_one";

    private final CircleReading reading;
    /** For one creature of a list, whoever the figures name. */
    private final boolean each;
    /** Whoever runs the proof looks for creatures along a line, and not in the circle. */
    private final boolean along;
    private final Function<String, Way> points;
    private final Map<String, ProgramNode> nodes = new LinkedHashMap<>();
    private final Map<String, String> known = new HashMap<>();
    private final List<ProgramEdge> edges = new ArrayList<>();

    private CircleProgram(CircleReading reading, Function<String, Way> points, boolean each, boolean along) {
        this.reading = reading;
        this.each = each;
        this.along = along;
        this.points = points;
    }

    /** @param reading one that was {@linkplain CircleReading#found() found} */
    public static ProgramGraph of(CircleReading reading) {
        return of(reading, name -> SOMEWHERE);
    }

    /** @param points the way from the Anchor to a point that its place knows by this name */
    public static ProgramGraph of(CircleReading reading, Function<String, Way> points) {
        return write(new CircleProgram(reading, points, false, false));
    }

    /** A circle that counts along a line out of it. */
    static ProgramGraph along(CircleReading reading) {
        return write(new CircleProgram(reading, name -> SOMEWHERE, false, true));
    }

    /** The same for one creature of a list, which gets all of it. @param reading one of pushes and states */
    static ProgramGraph onEach(CircleReading reading) {
        return onEach(reading, name -> SOMEWHERE);
    }

    static ProgramGraph onEach(CircleReading reading, Function<String, Way> points) {
        return write(new CircleProgram(reading, points, true, false));
    }

    private static ProgramGraph write(CircleProgram program) {
        CircleReading reading = program.reading;
        String output = switch (reading.phrases().getFirst().kind()) {
            case CARRY -> program.carry(reading.phrases().getFirst());
            case PUSH, KEEP -> program.act();
            case MEASURE -> program.measure();
        };
        return new ProgramGraph(List.copyOf(program.nodes.values()), program.edges, output, BUDGET);
    }

    // ---- line

    private String carry(Phrase phrase) {
        if (phrase.carriesSun()) {
            return node("carry_sun", Map.of(), "player", self(), "hour", number(phrase.hour()));
        }
        String range = number(eighths(phrase, Question.HOW_FAR, Ranges.BLINK.now()));
        String hit = node("raycast_block", Map.of(), "player", self(), "range", range);
        if (phrase.carriesSealed()) {
            return node("carry_sealed", reading.outline().constants(), "player", self(), "hit", hit, "until", number(blocksUntil()), "from", number(reading.from()));
        }
        return phrase.who() == Sign.SELF
                ? node("blink_self_to_hit", Map.of(), "player", self(), "hit", hit)
                : node("debug_marker", Map.of(), "position", node("ray_hit_position", Map.of(), "hit", hit));
    }

    /** How far a circle looks for blocks. */
    private double blocksUntil() {
        return reading.until() > 0.0D ? reading.until() : BlockPlaces.USUAL_REACH;
    }

    // ---- triangles and squares

    private String act() {
        Map<Sign, String> pushes = new LinkedHashMap<>();
        // Each one its own way, so these are only a number until the proof runs.
        Map<Sign, String> outward = new LinkedHashMap<>();
        Map<Sign, Map<Chord, String>> along = new LinkedHashMap<>();
        for (Phrase phrase : reading.phrases()) {
            Chord chord = phrase.chord().filter(Chord::each).orElse(null);
            if (chord != null) {
                along.computeIfAbsent(who(phrase), any -> new LinkedHashMap<>())
                        .merge(chord, howMuch(phrase, Ranges.PUSH_CREATURES.now()), (one, other) -> node("number_add", Map.of(), "a", one, "b", other));
                continue;
            }
            if (phrase.kind() == Phrase.Kind.PUSH && phrase.where() == Sign.AWAY) {
                outward.merge(who(phrase), howMuch(phrase, Ranges.PUSH_CREATURES.now()), (one, other) -> node("number_add", Map.of(), "a", one, "b", other));
            } else if (phrase.kind() == Phrase.Kind.PUSH) {
                pushes.merge(who(phrase), push(phrase), (one, other) -> node("vector_add", Map.of(), "a", one, "b", other));
            }
        }
        List<Phrase> states = reading.phrases().stream().filter(phrase -> phrase.kind() == Phrase.Kind.KEEP).toList();
        if (reading.phrases().getFirst().sealsBlocks()) {
            Map<String, String> constants = new LinkedHashMap<>(reading.outline().constants());
            constants.put("selector", reading.phrases().getFirst().whoMark().matter());
            return node("seal_blocks", Map.copyOf(constants), "player", self(), "center", here(),
                    "until", number(blocksUntil()), "from", number(reading.from()));
        }
        if (states.isEmpty() && outward.isEmpty() && along.isEmpty() && pushes.keySet().equals(java.util.Set.of(Sign.SELF))) {
            return node("push_self", Map.of(), "player", self(), "vector", pushes.get(Sign.SELF));
        }
        List<String> plans = new ArrayList<>();
        // All that moves the same ones is one push, with one limit.
        along.forEach((who, chords) -> chords.forEach((chord, much) -> plans.add(node("push_entities_along_plan", chord(chord), "entities", targets(who), "center", here(), "along", much,
                "outward", outward.containsKey(who) ? outward.remove(who) : number(0), "turn", number(turn()), "vector", pushes.containsKey(who) ? pushes.remove(who) : vector(0, 0, 0)))));
        outward.forEach((who, much) -> plans.add(node("push_entities_from_plan", Map.of(), "entities", targets(who), "center", here(), "outward", much,
                "turn", number(turn()), "vector", pushes.containsKey(who) ? pushes.remove(who) : vector(0, 0, 0))));
        pushes.forEach((who, vector) -> plans.add(node("push_entities_plan", Map.of(), "entities", targets(who), "vector", vector)));
        states.forEach(phrase -> plans.add(state(phrase)));
        String plan = plans.stream().reduce((one, other) -> node("combine_effect_plans", Map.of(), "first", one, "second", other)).orElseThrow();
        return node("execute_effect_plan", Map.of(), "plan", plan);
    }

    private static Map<String, String> chord(Chord chord) {
        // On a line of blocks it costs what it costs around the circle. The path itself does the pushing.
        return chord.isLine() ? chord(Chord.toward(0.0D)) : chord.curve() != null ? Map.of("curve", chord.curve().text(), "step", Double.toString(chord.step()), "refined", Boolean.toString(chord.refined())) : Map.of("corners", Integer.toString(chord.corners()), "first", Double.toString(chord.first()), "step", Double.toString(chord.step()), "refined", Boolean.toString(chord.refined()));
    }

    private Sign who(Phrase phrase) {
        return each ? Sign.CREATURES : phrase.who();
    }

    /** How far the figures around it turn a way, as an angle. */
    private double turn() {
        return reading.frames().stream().mapToDouble(frame -> Math.PI * 2.0D * frame.step() / frame.corners()).sum();
    }

    private String push(Phrase phrase) {
        double most = who(phrase) == Sign.SELF ? Ranges.PUSH_SELF.now() : Ranges.PUSH_CREATURES.now();
        Sign where = phrase.where();
        String to = switch (where) {
            case GAZE -> node("look_vector", Map.of(), "player", self());
            case AHEAD -> node("transform_local_vector", Map.of(), "frame", node("player_frame", Map.of(), "player", self()), "vector", vector(0, 0, 1));
            case STEP -> vector(0, 0, -1);
            case CHORD -> {
                // The reader of the drawing gives no circle whose chord has no direction.
                double angle = phrase.chord().flatMap(Chord::direction).orElse(0.0D);
                yield vector(Math.sin(angle), 0, -Math.cos(angle));
            }
            case TOWARD -> {
                Way way = points.apply(phrase.toward());
                yield vector(way.x(), way.y(), way.z());
            }
            default -> vector(0, 1, 0);
        };
        if (where != Sign.UP) {
            for (CircleReading.Frame frame : reading.frames()) {
                String turn = node("cyclic_element", Map.of(), "order", number(frame.corners()), "value", number(frame.step()));
                to = node("cyclic_rotate_y", Map.of(), "vector", to, "element", turn);
            }
        }
        return node("scale_vector", Map.of(), "vector", to, "factor", howMuch(phrase, most));
    }

    private String howMuch(Phrase phrase, double most) {
        return switch (phrase.answer(Question.HOW_MUCH)) {
            case Answer.Gathered wave -> gathered(wave);
            case Answer.Inner inner -> {
                Phrase measure = inner.phrase();
                // Each thing counted is worth one dot. A speed is already a speed.
                double times = measure.dots(Question.TIMES, 1) * (measure.measure() == Sign.COUNT ? most / DOTS : 1.0D);
                yield node("number_clamp", Map.of(), "value", times(measured(measure), times), "min", number(0), "max", number(most));
            }
            default -> number(eighths(phrase, Question.HOW_MUCH, most));
        };
    }

    /** What a wave adds up to between two turns. Eight dots are the whole wave. */
    private String gathered(Answer.Gathered wave) {
        String start = number(wave.from() * EIGHTH_TURN);
        String middle = number((wave.from() + wave.to()) * EIGHTH_TURN / 2.0D);
        String end = number(wave.to() * EIGHTH_TURN);
        String area = node("simpson_integral", Map.of(),
                "start", node("number_sin", Map.of(), "angle", start),
                "midpoint", node("number_sin", Map.of(), "angle", middle),
                "end", node("number_sin", Map.of(), "angle", end),
                "width", number((wave.to() - wave.from()) * EIGHTH_TURN));
        return times(area, (wave.dots() == 0 ? USUAL_DOTS : wave.dots()) / (double) DOTS);
    }

    private String state(Phrase phrase) {
        String entities = targets(who(phrase));
        if (phrase.state() == Sign.PROPERTY) {
            Property property = phrase.given().file().orElse(null);
            return node("write_property_plan", Map.of("property", phrase.given().property()), "entities", entities,
                    "level", number(property == null ? 0.0D : property.level(phrase.dots(Question.LEVEL, USUAL_DOTS))), "duration", number(seconds(phrase)));
        }
        return switch (phrase.state()) {
            case HEAL -> node("heal_entities_plan", Map.of(), "entities", entities,
                    "amount", number(eighths(phrase, Question.LEVEL, Ranges.HEALING.now())));
            case CLEANSE -> node("cleanse_entities_plan", Map.of(), "entities", entities);
            case SOUL_BIND -> node("soul_bind_entities_plan", Map.of(), "entities", entities, "anchor", here(), "duration", number(seconds(phrase)));
            default -> node(rune(phrase.state()), Map.of(), "entities", entities, "duration", number(seconds(phrase)), "level", number(level(phrase)));
        };
    }

    private static String rune(Sign state) {
        return switch (state) {
            case RESISTANCE -> "resistance_entities_plan";
            case ABSORPTION -> "absorption_entities_plan";
            case SWIFTNESS -> "speed_entities_plan";
            case INVISIBILITY -> "invisibility_entities_plan";
            case NIGHT_SIGHT -> "night_vision_entities_plan";
            case WITHERING -> "wither_entities_plan";
            case INFUSION -> "vital_infusion_plan";
            case PARSIMONY -> "parsimony_plan";
            case CONSERVATION -> "conservation_plan";
            default -> throw new IllegalArgumentException("Not a lasting state: " + state);
        };
    }

    /** More than half of the dots is the second level. */
    public static int level(Phrase phrase) {
        if (phrase.state() == Sign.PROPERTY) {
            return phrase.given().file().map(property -> (int) property.level(phrase.dots(Question.LEVEL, USUAL_DOTS))).orElse(1);
        }
        return phrase.dots(Question.LEVEL, USUAL_DOTS) > DOTS / 2 ? 2 : 1;
    }

    public static double seconds(Phrase phrase) {
        if (phrase.state() == Sign.PROPERTY) {
            return phrase.given().file().filter(Property::lasts).map(property -> property.seconds(phrase.dots(Question.HOW_LONG, USUAL_DOTS))).orElse(0.0D);
        }
        int most = switch (phrase.state()) {
            case RESISTANCE, ABSORPTION -> Ranges.DEFENSIVE_SECONDS.ticks();
            case WITHERING, SOUL_BIND -> Ranges.HARMFUL_SECONDS.ticks();
            case PARSIMONY, CONSERVATION -> Ranges.METAMAGIC_SECONDS.ticks();
            default -> Ranges.BENEFICIAL_SECONDS.ticks();
        };
        return eighths(phrase, Question.HOW_LONG, (double) most / TICKS);
    }

    // ---- pentagons

    private String measure() {
        Phrase first = reading.phrases().getFirst();
        if (first.becomes() == Sign.FLAG) {
            return node("debug_marker", Map.of(), "position", place(first));
        }
        String power = reading.phrases().stream().map(this::signal)
                .reduce((one, other) -> node("number_add", Map.of(), "a", one, "b", other)).orElseThrow();
        String limited = node("number_clamp", Map.of(), "value", power, "min", number(0), "max", number(15));
        return node("emit_anchor_redstone", Map.of(), "power", limited, "duration", number(Ranges.CIRCLE_SIGNAL_SECONDS.now()));
    }

    /** One for each thing, for each block between the Anchor and the place, or for each block a second. */
    private String signal(Phrase phrase) {
        double times = phrase.dots(Question.TIMES, 1);
        return phrase.measure() == Sign.PLACE
                ? times(node("vector_distance", Map.of(), "a", place(phrase), "b", here()), times)
                : times(measured(phrase), phrase.measure() == Sign.SPEED ? times * TICKS : times);
    }

    private String place(Phrase phrase) {
        String positions = phrase.who() == Sign.ORE
                ? node("block_positions", Map.of(), "blocks", ores(phrase))
                : node("entity_positions", Map.of(), "entities", counted(phrase));
        return node("average_position", Map.of(), "positions", positions);
    }

    /** A count, or a speed in blocks a tick. */
    private String measured(Phrase phrase) {
        if (phrase.measure() == Sign.COUNT) {
            return phrase.who() == Sign.ORE
                    ? node("count_blocks", Map.of(), "blocks", ores(phrase))
                    : node("count_entities", Map.of(), "entities", counted(phrase));
        }
        String speeds = node("vector_lengths", Map.of(), "vectors", node("entity_velocities", Map.of(), "entities", counted(phrase)));
        return node(phrase.together() == Sign.JOIN ? "sum_numbers" : "mean_number", Map.of(), "values", speeds);
    }

    private String counted(Phrase phrase) {
        return creatures(phrase.who(), part(phrase.dots(Question.HOW_MANY, DOTS), Ranges.CREATURE_LIST));
    }

    private String ores(Phrase phrase) {
        String blocks = node("nearby_blocks", Map.of("selector", "#c:ores",
                "radius", Double.toString(until(Ranges.BLOCK_SEARCH.now())),
                "limit", Integer.toString(part(phrase.dots(Question.HOW_MANY, DOTS), Ranges.BLOCK_LIST))), "center", here());
        return reading.from() > 0.0D || !reading.outline().isEmpty()
                ? node("filter_blocks_in_region", Map.of(), "blocks", blocks, "region", ring(until(Ranges.BLOCK_SEARCH.now())))
                : blocks;
    }

    // ---- who and where

    private String targets(Sign who) {
        if (each) {
            // Not shared with a figure that counts creatures by the same words.
            if (nodes.putIfAbsent(EACH, new ProgramNode(EACH, "mathmod:sense_nearby_entities", Map.of("predicate", "non_player_living", "radius", "1", "limit", "1"))) == null) {
                edges.add(new ProgramEdge(here(), EACH, "center"));
            }
            return EACH;
        }
        return who == Sign.SELF
                ? node("player_as_entity_list", Map.of(), "player", self())
                : creatures(who, reading.few() == null ? Ranges.CREATURE_LIST.count() : Math.min(reading.few().most(), Ranges.CREATURE_LIST.count()));
    }

    private String creatures(Sign who, int limit) {
        double until = until(Ranges.CREATURE_SEARCH.now());
        // The nearest ones may stand inside the inner circle or beside a curve, so they are only left out after the ring is known.
        boolean late = (reading.from() > 0.0D || !reading.outline().isEmpty()) && limit < Ranges.CREATURE_LIST.count();
        String entities = node("sense_nearby_entities", Map.of(
                "predicate", who == Sign.FOES ? "hostile" : "non_player_living",
                "radius", Double.toString(until),
                "limit", Integer.toString(late ? Ranges.CREATURE_LIST.count() : limit)), "center", here());
        if (reading.until() > 0.0D && !along) {
            entities = node("filter_entities_in_region", Map.of(), "entities", entities, "region", ring(until));
        }
        return late ? node("nearest_entities", Map.of("limit", Integer.toString(limit)), "entities", entities, "origin", here()) : entities;
    }

    /** How far the outer circle reaches. Without one, as far as the server allows. */
    private double until(double most) {
        return reading.until() > 0.0D ? Math.min(reading.until(), most) : most;
    }

    private String ring(double until) {
        Outline outline = reading.outline();
        String outer = region(outline.outer(), until, outline.past());
        return reading.from() > 0.0D
                ? node("region_difference", Map.of(), "first", outer,
                        "second", region(outline.inner(), outline.inner() == null ? reading.from() : outline.inner().trace().farthest() * outline.scale(), -outline.before()))
                : outer;
    }

    /** @param curve {@code null} for a ball */
    private String region(Curve curve, double radius, double past) {
        return curve == null ? node("sphere_region", Map.of(), "center", here(), "radius", number(radius))
                : node("curve_region", Map.of("curve", curve.text(), "past", Double.toString(past), "scale", Double.toString(reading.outline().scale())), "center", here(), "radius", number(radius));
    }

    private String self() {
        return node("self_player", Map.of());
    }

    private String here() {
        return node("anchor_origin", Map.of());
    }

    // ---- writing

    private static double eighths(Phrase phrase, Question question, double most) {
        return phrase.dots(question, USUAL_DOTS) * most / DOTS;
    }

    private String times(String value, double factor) {
        return factor == 1.0D ? value : node("number_multiply", Map.of(), "a", value, "b", number(factor));
    }

    private String vector(double x, double y, double z) {
        return node("vector_from_numbers", Map.of(), "x", number(x), "y", number(y), "z", number(z));
    }

    private String number(double value) {
        return node("constant_number", Map.of("value", Double.toString(value)));
    }

    /**
     * The same rune with the same inputs is written once, so two figures that ask the same thing ask it once.
     *
     * @param inputs the name of each input and the node it comes from
     */
    private String node(String rune, Map<String, String> constants, String... inputs) {
        String key = rune + new java.util.TreeMap<>(constants) + List.of(inputs);
        String same = known.get(key);
        if (same != null) {
            return same;
        }
        String id = rune + "_" + (nodes.size() + 1);
        nodes.put(id, new ProgramNode(id, "mathmod:" + rune, constants));
        for (int i = 0; i < inputs.length; i += 2) {
            edges.add(new ProgramEdge(inputs[i + 1], id, inputs[i]));
        }
        known.put(key, id);
        return id;
    }

    /** What so many dots say of a list. Never nothing, however short a pack made the list. */
    public static int part(int dots, Ranges list) {
        return Math.max(1, dots * list.count() / DOTS);
    }
}
