package com.mathmod.program;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;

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
    public static final double GAZE_REACH = ProgramExecutionPolicy.MAX_BLINK_RANGE;
    public static final double SIGNAL_SECONDS = 10.0D;
    private static final double EIGHTH_TURN = Math.PI / 4.0D;
    private static final int TICKS = 20;

    /** Stands for the way to a point where nobody asks which one, as for a price. */
    private static final Way SOMEWHERE = new Way(0.0D, 0.0D, 1.0D);

    /** A direction, one block long. */
    public record Way(double x, double y, double z) {
    }

    private final CircleReading reading;
    private final Function<String, Way> points;
    private final Map<String, ProgramNode> nodes = new LinkedHashMap<>();
    private final Map<String, String> known = new HashMap<>();
    private final List<ProgramEdge> edges = new ArrayList<>();

    private CircleProgram(CircleReading reading, Function<String, Way> points) {
        this.reading = reading;
        this.points = points;
    }

    /** @param reading one that was {@linkplain CircleReading#found() found} */
    public static ProgramGraph of(CircleReading reading) {
        return of(reading, name -> SOMEWHERE);
    }

    /** @param points the way from the Anchor to a point that its place knows by this name */
    public static ProgramGraph of(CircleReading reading, Function<String, Way> points) {
        CircleProgram program = new CircleProgram(reading, points);
        String output = switch (reading.phrases().getFirst().kind()) {
            case CARRY -> program.carry(reading.phrases().getFirst());
            case PUSH, KEEP -> program.act();
            case MEASURE -> program.measure();
        };
        return new ProgramGraph(List.copyOf(program.nodes.values()), program.edges, output, BUDGET);
    }

    // ---- line

    private String carry(Phrase phrase) {
        String range = number(eighths(phrase, Question.HOW_FAR, GAZE_REACH));
        String hit = node("raycast_block", Map.of(), "player", self(), "range", range);
        return phrase.who() == Sign.SELF
                ? node("blink_self_to_hit", Map.of(), "player", self(), "hit", hit)
                : node("debug_marker", Map.of(), "position", node("ray_hit_position", Map.of(), "hit", hit));
    }

    // ---- triangles and squares

    private String act() {
        Map<Sign, String> pushes = new LinkedHashMap<>();
        for (Phrase phrase : reading.phrases()) {
            if (phrase.kind() == Phrase.Kind.PUSH) {
                pushes.merge(phrase.who(), push(phrase), (one, other) -> node("vector_add", Map.of(), "a", one, "b", other));
            }
        }
        List<Phrase> states = reading.phrases().stream().filter(phrase -> phrase.kind() == Phrase.Kind.KEEP).toList();
        if (states.isEmpty() && pushes.keySet().equals(java.util.Set.of(Sign.SELF))) {
            return node("push_self", Map.of(), "player", self(), "vector", pushes.get(Sign.SELF));
        }
        List<String> plans = new ArrayList<>();
        pushes.forEach((who, vector) -> plans.add(node("push_entities_plan", Map.of(), "entities", targets(who), "vector", vector)));
        states.forEach(phrase -> plans.add(state(phrase)));
        String plan = plans.stream().reduce((one, other) -> node("combine_effect_plans", Map.of(), "first", one, "second", other)).orElseThrow();
        return node("execute_effect_plan", Map.of(), "plan", plan);
    }

    private String push(Phrase phrase) {
        double most = phrase.who() == Sign.SELF ? ProgramExecutionPolicy.MAX_PUSH_LENGTH : ProgramExecutionPolicy.MAX_ENTITY_LIST_PUSH_LENGTH;
        Sign where = phrase.where();
        String to = switch (where) {
            case GAZE -> node("look_vector", Map.of(), "player", self());
            case AHEAD -> node("transform_local_vector", Map.of(), "frame", node("player_frame", Map.of(), "player", self()), "vector", vector(0, 0, 1));
            case STEP -> vector(0, 0, -1);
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
        String entities = targets(phrase.who());
        return switch (phrase.state()) {
            case HEAL -> node("heal_entities_plan", Map.of(), "entities", entities,
                    "amount", number(eighths(phrase, Question.LEVEL, ProgramExecutionPolicy.MAX_HEAL_AMOUNT)));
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
        return phrase.dots(Question.LEVEL, USUAL_DOTS) > DOTS / 2 ? 2 : 1;
    }

    public static double seconds(Phrase phrase) {
        int most = switch (phrase.state()) {
            case RESISTANCE, ABSORPTION -> ProgramExecutionPolicy.MAX_DEFENSIVE_EFFECT_DURATION_TICKS;
            case WITHERING, SOUL_BIND -> ProgramExecutionPolicy.MAX_HARMFUL_EFFECT_DURATION_TICKS;
            case PARSIMONY, CONSERVATION -> ProgramExecutionPolicy.MAX_METAMAGIC_EFFECT_DURATION_TICKS;
            default -> ProgramExecutionPolicy.MAX_BENEFICIAL_EFFECT_DURATION_TICKS;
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
        return node("emit_anchor_redstone", Map.of(), "power", limited, "duration", number(SIGNAL_SECONDS));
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
        return creatures(phrase.who(), phrase.dots(Question.HOW_MANY, DOTS) * ProgramExecutionPolicy.MAX_TARGET_LIST_SIZE / DOTS);
    }

    private String ores(Phrase phrase) {
        String blocks = node("nearby_blocks", Map.of("selector", "#c:ores",
                "radius", Double.toString(until(ProgramExecutionPolicy.MAX_BLOCK_QUERY_RADIUS)),
                "limit", Integer.toString(phrase.dots(Question.HOW_MANY, DOTS) * ProgramExecutionPolicy.MAX_BLOCK_LIST_SIZE / DOTS)), "center", here());
        return reading.from() > 0.0D
                ? node("filter_blocks_in_region", Map.of(), "blocks", blocks, "region", ring(until(ProgramExecutionPolicy.MAX_BLOCK_QUERY_RADIUS)))
                : blocks;
    }

    // ---- who and where

    private String targets(Sign who) {
        return who == Sign.SELF
                ? node("player_as_entity_list", Map.of(), "player", self())
                : creatures(who, ProgramExecutionPolicy.MAX_TARGET_LIST_SIZE);
    }

    private String creatures(Sign who, int limit) {
        double until = until(ProgramExecutionPolicy.MAX_TARGET_QUERY_RADIUS);
        // The nearest ones may stand inside the inner circle, so they are only left out after the ring is known.
        boolean late = reading.from() > 0.0D && limit < ProgramExecutionPolicy.MAX_TARGET_LIST_SIZE;
        String entities = node("sense_nearby_entities", Map.of(
                "predicate", who == Sign.FOES ? "hostile" : "non_player_living",
                "radius", Double.toString(until),
                "limit", Integer.toString(late ? ProgramExecutionPolicy.MAX_TARGET_LIST_SIZE : limit)), "center", here());
        if (reading.until() > 0.0D) {
            entities = node("filter_entities_in_region", Map.of(), "entities", entities, "region", ring(until));
        }
        return late ? node("nearest_entities", Map.of("limit", Integer.toString(limit)), "entities", entities, "origin", here()) : entities;
    }

    /** How far the outer circle reaches. Without one, as far as the server allows. */
    private double until(double most) {
        return reading.until() > 0.0D ? Math.min(reading.until(), most) : most;
    }

    private String ring(double until) {
        String outer = node("sphere_region", Map.of(), "center", here(), "radius", number(until));
        return reading.from() > 0.0D
                ? node("region_difference", Map.of(), "first", outer,
                        "second", node("sphere_region", Map.of(), "center", here(), "radius", number(reading.from())))
                : outer;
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
}
