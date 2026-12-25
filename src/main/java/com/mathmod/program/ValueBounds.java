package com.mathmod.program;

import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Upper bounds of proof values without touching the world. Constants give exact values, a player's
 * look gives a unit vector, and anything unknown is unbounded, so the caller's envelope decides.
 * Rewriting a constant as a calculation can therefore never lower a bound.
 */
final class ValueBounds {
    private static final Range UNKNOWN = new Range(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
    private static final Range UNIT = new Range(-1.0D, 1.0D);
    private static final Vector UNKNOWN_VECTOR = new Vector(UNKNOWN, UNKNOWN, UNKNOWN, Double.POSITIVE_INFINITY);

    private final Map<String, ProgramNode> nodes = new HashMap<>();
    private final Map<String, String> executorKeys = new HashMap<>();
    private final Map<String, Map<String, String>> inputs = new HashMap<>();
    private final Map<String, Range> ranges = new HashMap<>();
    private final Map<String, Vector> vectors = new HashMap<>();
    private final Set<String> visiting = new HashSet<>();

    ValueBounds(ProgramGraph graph, RuneRegistry registry) {
        for (ProgramNode node : graph.nodes()) {
            nodes.put(node.id(), node);
            executorKeys.put(node.id(), registry.find(node.runeId()).map(RuneDefinition::executorKey).orElse(""));
        }
        for (ProgramEdge edge : graph.edges()) {
            inputs.computeIfAbsent(edge.toNodeId(), ignored -> new HashMap<>()).put(edge.inputName(), edge.fromNodeId());
        }
    }

    String executorKey(String nodeId) {
        return executorKeys.getOrDefault(nodeId, "");
    }

    String source(String nodeId, String input) {
        return inputs.getOrDefault(nodeId, Map.of()).get(input);
    }

    /** Largest value the input can have, already inside the envelope. */
    double upper(String nodeId, String input, double min, double max) {
        return Math.max(min, Math.min(max, range(source(nodeId, input)).hi()));
    }

    double length(String nodeId, String input) {
        return vector(source(nodeId, input)).length();
    }

    /** Most entities the input list can hold. */
    int targets(String nodeId, String input) {
        return listLimit(source(nodeId, input), 0);
    }

    /** Most blocks that the input solid can hold, by its written measures. Infinite when they are only known in the world. */
    double volume(String nodeId, String input) {
        return volume(source(nodeId, input), 0);
    }

    private double volume(String region, int depth) {
        ProgramNode node = nodes.get(region);
        if (node == null || depth > nodes.size()) {
            return Double.POSITIVE_INFINITY;
        }
        return switch (executorKey(region)) {
            case "sphere_region" -> {
                double radius = upper(region, "radius", 0.0D, ProgramExecutionPolicy.MAX_REGION_RADIUS);
                yield 4.0D / 3.0D * Math.PI * radius * radius * radius;
            }
            case "solid_of_revolution" -> {
                double inner = measure(node, "inner", 0.0D);
                double outer = measure(node, "outer", 1.0D);
                yield Math.PI * Math.max(0.0D, outer * outer - inner * inner) * Math.max(0.0D, measure(node, "upper", 1.0D) - measure(node, "lower", -1.0D));
            }
            case "region_union" -> volume(source(region, "first"), depth + 1) + volume(source(region, "second"), depth + 1);
            case "region_intersection" -> Math.min(volume(source(region, "first"), depth + 1), volume(source(region, "second"), depth + 1));
            case "region_difference" -> volume(source(region, "first"), depth + 1);
            default -> Double.POSITIVE_INFINITY;
        };
    }

    private static double measure(ProgramNode node, String name, double fallback) {
        return constant(node, name, fallback, -ProgramExecutionPolicy.MAX_REGION_RADIUS, ProgramExecutionPolicy.MAX_REGION_RADIUS);
    }

    double rayRange(String nodeId, String input) {
        String ray = source(nodeId, input);
        return executorKey(ray).equals("raycast_block")
                ? upper(ray, "range", 0.0D, ProgramExecutionPolicy.MAX_RAYCAST_RANGE)
                : ProgramExecutionPolicy.MAX_RAYCAST_RANGE;
    }

    static double constant(ProgramNode node, String name, double fallback, double min, double max) {
        String raw = node.constants().get(name);
        double value = fallback;
        if (raw != null) {
            try {
                value = Double.parseDouble(raw.trim());
            } catch (NumberFormatException exception) {
                value = max;
            }
        }
        return Double.isNaN(value) ? max : Math.max(min, Math.min(max, value));
    }

    private int listLimit(String nodeId, int depth) {
        int max = ProgramExecutionPolicy.MAX_TARGET_LIST_SIZE;
        ProgramNode node = nodes.get(nodeId);
        if (node == null || depth > nodes.size()) {
            return max;
        }
        return switch (executorKey(nodeId)) {
            case "player_as_entity_list" -> 1;
            case "nearby_entities", "sense_nearby_entities" -> (int) constant(node, "limit", 4.0D, 1.0D, max);
            case "nearest_entities", "farthest_entities" -> Math.min(
                    (int) constant(node, "limit", max, 1.0D, max),
                    listLimit(source(nodeId, "entities"), depth + 1));
            case "filter_entities", "filter_entities_in_region" -> listLimit(source(nodeId, "entities"), depth + 1);
            default -> max;
        };
    }

    private Range range(String nodeId) {
        Range known = ranges.get(nodeId);
        if (known != null) {
            return known;
        }
        ProgramNode node = nodes.get(nodeId);
        if (node == null || !visiting.add(nodeId)) {
            return UNKNOWN;
        }
        try {
            Range result = computeRange(nodeId, node);
            if (Double.isNaN(result.lo()) || Double.isNaN(result.hi())) {
                result = UNKNOWN;
            }
            ranges.put(nodeId, result);
            return result;
        } finally {
            visiting.remove(nodeId);
        }
    }

    private Range computeRange(String id, ProgramNode node) {
        return switch (executorKey(id)) {
            case "constant_number" -> {
                double value = constant(node, "value", 0.0D, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
                yield new Range(value, value);
            }
            case "number_add" -> in(id, "a").plus(in(id, "b"));
            case "number_subtract" -> in(id, "a").plus(in(id, "b").times(exact(-1.0D)));
            case "number_multiply" -> in(id, "a").times(in(id, "b"));
            case "number_divide" -> in(id, "a").dividedBy(in(id, "b"));
            case "number_clamp" -> {
                Range value = in(id, "value");
                Range min = in(id, "min");
                Range max = in(id, "max");
                yield new Range(
                        Math.max(min.lo(), Math.min(max.lo(), value.lo())),
                        Math.max(min.hi(), Math.min(max.hi(), value.hi())));
            }
            case "number_round" -> {
                Range value = in(id, "value");
                yield new Range(Math.floor(value.lo() + 0.5D), Math.floor(value.hi() + 0.5D));
            }
            case "number_abs" -> {
                Range value = in(id, "value");
                double low = value.lo() <= 0.0D && value.hi() >= 0.0D
                        ? 0.0D : Math.min(Math.abs(value.lo()), Math.abs(value.hi()));
                yield new Range(low, value.magnitude());
            }
            case "number_min" -> new Range(
                    Math.min(in(id, "a").lo(), in(id, "b").lo()), Math.min(in(id, "a").hi(), in(id, "b").hi()));
            case "number_max" -> new Range(
                    Math.max(in(id, "a").lo(), in(id, "b").lo()), Math.max(in(id, "a").hi(), in(id, "b").hi()));
            case "number_sqrt" -> new Range(
                    Math.sqrt(Math.max(0.0D, in(id, "value").lo())), Math.sqrt(Math.max(0.0D, in(id, "value").hi())));
            case "number_exp" -> new Range(Math.exp(in(id, "value").lo()), Math.exp(in(id, "value").hi()));
            case "number_power" -> scalar("number_power", UNKNOWN, in(id, "base"), in(id, "exponent"));
            case "number_log" -> scalar("number_log", UNKNOWN, in(id, "value"), in(id, "base"));
            case "number_atan2" -> scalar("number_atan2", new Range(-Math.PI, Math.PI), in(id, "y"), in(id, "x"));
            case "number_lerp" -> scalar("number_lerp", in(id, "a").hull(in(id, "b")), in(id, "a"), in(id, "b"), in(id, "t"));
            case "number_sin" -> in(id, "angle").isExact() ? exact(Math.sin(in(id, "angle").lo())) : UNIT;
            case "number_cos" -> in(id, "angle").isExact() ? exact(Math.cos(in(id, "angle").lo())) : UNIT;
            case "number_select" -> {
                String condition = source(id, "condition");
                if (executorKey(condition).equals("number_at_least")) {
                    Range value = in(condition, "value");
                    Range threshold = in(condition, "threshold");
                    if (value.lo() >= threshold.hi()) {
                        yield in(id, "when_true");
                    }
                    if (value.hi() < threshold.lo()) {
                        yield in(id, "when_false");
                    }
                }
                yield in(id, "when_true").hull(in(id, "when_false"));
            }
            case "finite_difference" ->
                    in(id, "end").plus(in(id, "start").times(exact(-1.0D))).dividedBy(in(id, "step"));
            case "simpson_integral" -> in(id, "start").plus(in(id, "midpoint").times(exact(4.0D))).plus(in(id, "end"))
                    .times(in(id, "width")).dividedBy(exact(6.0D));
            case "vector_length" -> new Range(0.0D, length(id, "vector"));
            case "vector_dot" -> {
                double limit = length(id, "a") * length(id, "b");
                yield new Range(-limit, limit);
            }
            case "vector_distance" -> new Range(0.0D, length(id, "a") + length(id, "b"));
            default -> UNKNOWN;
        };
    }

    private Vector vector(String nodeId) {
        Vector known = vectors.get(nodeId);
        if (known != null) {
            return known;
        }
        if (!nodes.containsKey(nodeId) || !visiting.add(nodeId)) {
            return UNKNOWN_VECTOR;
        }
        try {
            Vector result = computeVector(nodeId);
            vectors.put(nodeId, result);
            return result;
        } finally {
            visiting.remove(nodeId);
        }
    }

    private Vector computeVector(String id) {
        return switch (executorKey(id)) {
            case "vector_from_numbers" -> new Vector(in(id, "x"), in(id, "y"), in(id, "z"), Double.POSITIVE_INFINITY);
            case "look_vector" -> ofLength(1.0D);
            case "vector_normalize" -> {
                Vector value = vector(source(id, "vector"));
                double length = value.length();
                yield value.isExact() && length > 0.0D ? value.times(exact(1.0D / length)) : ofLength(1.0D);
            }
            case "scale_vector" -> vector(source(id, "vector")).times(in(id, "factor"));
            case "vector_add" -> vector(source(id, "a")).plus(vector(source(id, "b")));
            case "vector_subtract" -> vector(source(id, "a")).plus(vector(source(id, "b")).times(exact(-1.0D)));
            case "vector_cross" -> ofLength(length(id, "a") * length(id, "b"));
            // None of these can lengthen the vector they transform.
            case "vector_project", "vector_reflect", "transform_local_vector", "cyclic_rotate_y" -> ofLength(length(id, "vector"));
            default -> UNKNOWN_VECTOR;
        };
    }

    private Range in(String nodeId, String input) {
        return range(source(nodeId, input));
    }

    private static Range scalar(String key, Range otherwise, Range... values) {
        double[] exact = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            if (!values[i].isExact()) {
                return otherwise;
            }
            exact[i] = values[i].lo();
        }
        try {
            return exact(ScalarOperations.number(key, exact));
        } catch (IllegalArgumentException exception) {
            return otherwise;
        }
    }

    private static Range exact(double value) {
        return new Range(value, value);
    }

    private static Vector ofLength(double length) {
        double limit = Double.isNaN(length) ? Double.POSITIVE_INFINITY : length;
        Range component = new Range(-limit, limit);
        return new Vector(component, component, component, limit);
    }

    private record Range(double lo, double hi) {
        boolean isExact() {
            return lo == hi && Double.isFinite(lo);
        }

        double magnitude() {
            return Math.max(Math.abs(lo), Math.abs(hi));
        }

        Range plus(Range other) {
            return checked(lo + other.lo, hi + other.hi);
        }

        Range times(Range other) {
            double a = lo * other.lo;
            double b = lo * other.hi;
            double c = hi * other.lo;
            double d = hi * other.hi;
            return checked(Math.min(Math.min(a, b), Math.min(c, d)), Math.max(Math.max(a, b), Math.max(c, d)));
        }

        Range dividedBy(Range other) {
            return other.lo <= 0.0D && other.hi >= 0.0D ? UNKNOWN : times(new Range(1.0D / other.hi, 1.0D / other.lo));
        }

        Range hull(Range other) {
            return checked(Math.min(lo, other.lo), Math.max(hi, other.hi));
        }

        private static Range checked(double lo, double hi) {
            return Double.isNaN(lo) || Double.isNaN(hi) ? UNKNOWN : new Range(lo, hi);
        }
    }

    /** {@code limit} is a length bound known independently of the components. */
    private record Vector(Range x, Range y, Range z, double limit) {
        boolean isExact() {
            return x.isExact() && y.isExact() && z.isExact();
        }

        double length() {
            double byComponents = Math.sqrt(square(x) + square(y) + square(z));
            return Double.isNaN(byComponents) ? limit : Math.min(limit, byComponents);
        }

        Vector plus(Vector other) {
            return new Vector(x.plus(other.x), y.plus(other.y), z.plus(other.z), length() + other.length());
        }

        Vector times(Range factor) {
            double scaled = length() * factor.magnitude();
            return new Vector(x.times(factor), y.times(factor), z.times(factor),
                    Double.isNaN(scaled) ? Double.POSITIVE_INFINITY : scaled);
        }

        private static double square(Range component) {
            return component.magnitude() * component.magnitude();
        }
    }
}
