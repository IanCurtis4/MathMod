package com.mathmod.program;

import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.RangeEnvelope;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.TerrainWork;
import com.mathmod.runes.ValidationIssue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * MR-02: warns before inscription when a statically known value will be cut by a server envelope.
 *
 * <p>Only values known without touching the world are checked: node constants and inputs that a
 * small constant folder of this class reduces to a number or vector. The folder is its own, works
 * only on doubles and uses no Minecraft classes, so it runs in plain unit tests; it covers constant
 * numbers, vectors built from numbers, vector scaling and basic number/vector arithmetic. Values that depend on observation are
 * reported after the cast through {@link ProgramExecutionResult#saturations()}. The bounds mirror
 * the ones the executor applies; both read {@link Ranges}.
 */
public final class ProgramSaturationAnalyzer {
    public static final String MESSAGE_KEY = "validation.mathmod.saturation";

    /** Read anew each time, because a pack may change the ranges. */
    private static Map<String, List<Envelope>> envelopes() {
        return Map.ofEntries(
                Map.entry("consume_nearby_item", List.of(
                        Envelope.constant("count", 1.0D, 64.0D),
                        Envelope.constant("radius", 0.25D, Ranges.OFFERING_RADIUS.now()))),
                Map.entry("spawn_item", List.of(
                        Envelope.constant("count", 1.0D, Ranges.OFFERING_ITEMS.count()))),
                Map.entry("pulse_nearby_entities", List.of(
                        Envelope.range("radius", Source.CONSTANT, 0.5D, RangeEnvelope.ENTITY_PULSE),
                        Envelope.constant("strength", 0.0D, Ranges.PULSE_STRENGTH.now()))),
                Map.entry("nearby_entities", targetQuery()),
                Map.entry("sense_nearby_entities", targetQuery()),
                Map.entry("nearest_entities", List.of(
                        Envelope.constant("limit", 1.0D, Ranges.CREATURE_LIST.count()))),
                Map.entry("farthest_entities", List.of(
                        Envelope.constant("limit", 1.0D, Ranges.CREATURE_LIST.count()))),
                Map.entry("nearby_blocks", List.of(
                        Envelope.range("radius", Source.CONSTANT, 0.0D, RangeEnvelope.BLOCK_QUERY),
                        Envelope.constant("limit", 1.0D, Ranges.BLOCK_LIST.count()))),
                Map.entry("sample_region", List.of(
                        Envelope.constant("step", Ranges.REGION_STEP_LEAST.now(), Ranges.REGION_STEP_MOST.now()),
                        Envelope.constant("limit", 1.0D, Ranges.REGION_SAMPLES.count()))),
                Map.entry("sphere_region", List.of(
                        Envelope.range("radius", Source.NUMBER, 0.0D, RangeEnvelope.REGION_RADIUS))),
                Map.entry("curve_region", List.of(
                        Envelope.range("radius", Source.NUMBER, 0.0D, RangeEnvelope.REGION_RADIUS))),
                Map.entry("disintegrate_region", List.of(
                        Envelope.constant("hardest", 0.0D, Ranges.CARVED_HARDNESS.now()))),
                Map.entry("raycast_block", List.of(
                        Envelope.range("range", Source.NUMBER, 0.0D, RangeEnvelope.RAYCAST))),
                Map.entry("emit_anchor_redstone", List.of(
                        Envelope.number("power", 0.0D, 15.0D),
                        Envelope.number("duration", 0.05D, Ranges.SIGNAL_SECONDS.now()))),
                Map.entry("push_self", List.of(
                        Envelope.vectorLength("vector", Ranges.PUSH_SELF.now()))),
                Map.entry("push_entities_plan", List.of(
                        Envelope.vectorLength("vector", Ranges.PUSH_CREATURES.now()))),
                Map.entry("push_entities_along_plan", List.of(
                        Envelope.number("along", 0.0D, Ranges.PUSH_CREATURES.now()),
                        Envelope.number("outward", 0.0D, Ranges.PUSH_CREATURES.now()),
                        Envelope.vectorLength("vector", Ranges.PUSH_CREATURES.now()))),
                Map.entry("push_entities_from_plan", List.of(
                        Envelope.number("outward", 0.0D, Ranges.PUSH_CREATURES.now()),
                        Envelope.vectorLength("vector", Ranges.PUSH_CREATURES.now()))),
                Map.entry("heal_entities_plan", List.of(
                        Envelope.number("amount", 0.0D, Ranges.HEALING.now()))),
                Map.entry("resistance_entities_plan", defensive()),
                Map.entry("absorption_entities_plan", defensive()),
                Map.entry("speed_entities_plan", status(Ranges.BENEFICIAL_SECONDS)),
                Map.entry("invisibility_entities_plan", status(Ranges.BENEFICIAL_SECONDS)),
                Map.entry("night_vision_entities_plan", status(Ranges.BENEFICIAL_SECONDS)),
                Map.entry("vital_infusion_plan", status(Ranges.BENEFICIAL_SECONDS)),
                Map.entry("wither_entities_plan", status(Ranges.HARMFUL_SECONDS)),
                Map.entry("parsimony_plan", status(Ranges.METAMAGIC_SECONDS)),
                Map.entry("conservation_plan", status(Ranges.METAMAGIC_SECONDS)),
                Map.entry("soul_bind_entities_plan", List.of(
                        Envelope.number("duration", 0.05D, Ranges.HARMFUL_SECONDS.now())))
        );
    }

    private ProgramSaturationAnalyzer() {
    }

    /** Static saturation predictions, one per node parameter. Never blocks execution. */
    public static List<ProgramSaturation> predict(ProgramGraph graph, RuneRegistry registry) {
        return predict(graph, registry, DimensionConstants.neutral(DimensionConstants.OVERWORLD));
    }

    public static List<ProgramSaturation> predict(ProgramGraph graph, RuneRegistry registry, DimensionConstants constants) {
        Map<String, Map<String, String>> inputs = inputsByNode(graph);
        Map<String, ProgramNode> nodesById = nodesById(graph);
        Map<String, List<Envelope>> known = envelopes();
        List<ProgramSaturation> saturations = new ArrayList<>();
        for (ProgramNode node : graph.nodes()) {
            Optional<RuneDefinition> definition = registry.find(node.runeId());
            if (definition.isEmpty()) {
                continue;
            }
            List<Envelope> envelopes = known.getOrDefault(definition.get().executorKey(), List.of());
            for (Envelope envelope : envelopes) {
                Optional<Double> requested = written(node, envelope, nodesById, inputs, registry);
                requested.map(value -> envelope.asked(constants, value)).ifPresent(value -> {
                    double applied = Math.max(envelope.min(), Math.min(envelope.max(constants), value));
                    if (Double.compare(applied, value) != 0) {
                        String parameter = envelope.source() == Source.VECTOR_LENGTH ? "vector_length" : envelope.parameter();
                        saturations.add(new ProgramSaturation(node.id(), node.runeId(), parameter, value, applied));
                    }
                });
            }
        }
        return List.copyOf(saturations);
    }

    /** Every statically known reach that the dimension multiplies, with its value here. */
    static List<LocalReach> reaches(ProgramGraph graph, RuneRegistry registry, DimensionConstants constants) {
        Map<String, Map<String, String>> inputs = inputsByNode(graph);
        Map<String, ProgramNode> nodesById = nodesById(graph);
        Map<String, List<Envelope>> known = envelopes();
        List<LocalReach> reaches = new ArrayList<>();
        for (ProgramNode node : graph.nodes()) {
            String executorKey = registry.find(node.runeId()).map(RuneDefinition::executorKey).orElse("");
            for (Envelope envelope : known.getOrDefault(executorKey, List.of())) {
                if (envelope.scaled() == null || !envelope.scaled().scalesWritten()) {
                    continue;
                }
                written(node, envelope, nodesById, inputs, registry).ifPresent(value -> reaches.add(new LocalReach(
                        node.id(), node.runeId(), envelope.scaled(), value,
                        Math.max(envelope.min(), Math.min(envelope.max(constants), envelope.asked(constants, value))))));
            }
        }
        return List.copyOf(reaches);
    }

    private static Map<String, Map<String, String>> inputsByNode(ProgramGraph graph) {
        Map<String, Map<String, String>> inputs = new HashMap<>();
        for (ProgramEdge edge : graph.edges()) {
            inputs.computeIfAbsent(edge.toNodeId(), ignored -> new HashMap<>()).put(edge.inputName(), edge.fromNodeId());
        }
        return inputs;
    }

    private static Map<String, ProgramNode> nodesById(ProgramGraph graph) {
        Map<String, ProgramNode> nodes = new HashMap<>();
        for (ProgramNode node : graph.nodes()) {
            nodes.put(node.id(), node);
        }
        return nodes;
    }

    private static Optional<Double> written(
            ProgramNode node,
            Envelope envelope,
            Map<String, ProgramNode> nodesById,
            Map<String, Map<String, String>> inputs,
            RuneRegistry registry
    ) {
        if (envelope.source() == Source.CONSTANT) {
            return constant(node, envelope.parameter());
        }
        String sourceId = inputs.getOrDefault(node.id(), Map.of()).get(envelope.parameter());
        return sourceId == null
                ? Optional.empty()
                : folded(fold(sourceId, nodesById, inputs, registry, new HashSet<>()), envelope.source());
    }

    /** {@link #predict} as validation warnings for the inscription and inspection surfaces. */
    public static List<ValidationIssue> staticIssues(ProgramGraph graph, RuneRegistry registry, DimensionConstants constants) {
        return predict(graph, registry, constants).stream()
                .map(saturation -> ValidationIssue.localizedWarning(
                        saturation.nodeId(),
                        "Value " + format(saturation.requested()) + " for '" + saturation.parameter()
                                + "' exceeds the server limit; " + format(saturation.applied()) + " will be used.",
                        MESSAGE_KEY,
                        saturation.parameter(),
                        format(saturation.requested()),
                        format(saturation.applied())
                ))
                .toList();
    }

    public static String format(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1.0E9D) {
            return Long.toString((long) value);
        }
        String text = String.format(Locale.ROOT, "%.2f", value);
        if (text.indexOf('.') >= 0) {
            text = text.replaceAll("0+$", "");
            if (text.endsWith(".")) {
                text = text.substring(0, text.length() - 1);
            }
        }
        return text;
    }

    private static Optional<Double> constant(ProgramNode node, String name) {
        String raw = node.constants().get(name);
        if (raw == null) {
            return Optional.empty();
        }
        try {
            double value = Double.parseDouble(raw.trim());
            return Double.isFinite(value) ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private static Optional<Double> folded(Optional<double[]> value, Source source) {
        if (value.isEmpty()) {
            return Optional.empty();
        }
        double[] v = value.get();
        if (source == Source.NUMBER && v.length == 1) {
            return Optional.of(v[0]);
        }
        if (source == Source.VECTOR_LENGTH && v.length == 3) {
            double length = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
            return Double.isFinite(length) ? Optional.of(length) : Optional.empty();
        }
        return Optional.empty();
    }

    /**
     * Folds a node to a constant: a 1-element array for a number, a 3-element array for a vector.
     * Empty for anything unsupported, cyclic, missing or not finite.
     */
    private static Optional<double[]> fold(
            String nodeId,
            Map<String, ProgramNode> nodes,
            Map<String, Map<String, String>> inputs,
            RuneRegistry registry,
            Set<String> visiting
    ) {
        ProgramNode node = nodes.get(nodeId);
        if (node == null || !visiting.add(nodeId)) {
            return Optional.empty();
        }
        try {
            Optional<RuneDefinition> definition = registry.find(node.runeId());
            if (definition.isEmpty()) {
                return Optional.empty();
            }
            Map<String, String> sources = inputs.getOrDefault(nodeId, Map.of());
            double[] result = switch (definition.get().executorKey()) {
                case "constant_number" -> {
                    String raw = node.constants().get("value");
                    if (raw == null) {
                        yield new double[] {0.0D};
                    }
                    Optional<Double> parsed = constant(node, "value");
                    yield parsed.map(value -> new double[] {value}).orElse(null);
                }
                case "vector_from_numbers" -> {
                    double[] x = input(sources, "x", 1, nodes, inputs, registry, visiting);
                    double[] y = input(sources, "y", 1, nodes, inputs, registry, visiting);
                    double[] z = input(sources, "z", 1, nodes, inputs, registry, visiting);
                    yield x == null || y == null || z == null ? null : new double[] {x[0], y[0], z[0]};
                }
                case "scale_vector" -> {
                    double[] vector = input(sources, "vector", 3, nodes, inputs, registry, visiting);
                    double[] factor = input(sources, "factor", 1, nodes, inputs, registry, visiting);
                    yield vector == null || factor == null
                            ? null
                            : new double[] {vector[0] * factor[0], vector[1] * factor[0], vector[2] * factor[0]};
                }
                case "number_add", "number_subtract", "number_multiply", "number_divide" -> {
                    double[] a = input(sources, "a", 1, nodes, inputs, registry, visiting);
                    double[] b = input(sources, "b", 1, nodes, inputs, registry, visiting);
                    if (a == null || b == null) {
                        yield null;
                    }
                    yield switch (definition.get().executorKey()) {
                        case "number_add" -> new double[] {a[0] + b[0]};
                        case "number_subtract" -> new double[] {a[0] - b[0]};
                        case "number_multiply" -> new double[] {a[0] * b[0]};
                        default -> Math.abs(b[0]) < 1.0E-9D ? null : new double[] {a[0] / b[0]};
                    };
                }
                case "vector_add", "vector_subtract" -> {
                    double[] a = input(sources, "a", 3, nodes, inputs, registry, visiting);
                    double[] b = input(sources, "b", 3, nodes, inputs, registry, visiting);
                    if (a == null || b == null) {
                        yield null;
                    }
                    double sign = definition.get().executorKey().equals("vector_add") ? 1.0D : -1.0D;
                    yield new double[] {a[0] + sign * b[0], a[1] + sign * b[1], a[2] + sign * b[2]};
                }
                default -> null;
            };
            if (result == null) {
                return Optional.empty();
            }
            for (double component : result) {
                if (!Double.isFinite(component)) {
                    return Optional.empty();
                }
            }
            return Optional.of(result);
        } finally {
            visiting.remove(nodeId);
        }
    }

    private static double[] input(
            Map<String, String> sources,
            String name,
            int size,
            Map<String, ProgramNode> nodes,
            Map<String, Map<String, String>> inputs,
            RuneRegistry registry,
            Set<String> visiting
    ) {
        String sourceId = sources.get(name);
        if (sourceId == null) {
            return null;
        }
        return fold(sourceId, nodes, inputs, registry, visiting)
                .filter(value -> value.length == size)
                .orElse(null);
    }

    private static List<Envelope> targetQuery() {
        return List.of(
                Envelope.range("radius", Source.CONSTANT, 0.25D, RangeEnvelope.TARGET_QUERY),
                Envelope.constant("limit", 1.0D, Ranges.CREATURE_LIST.count())
        );
    }

    private static List<Envelope> status(Ranges seconds) {
        return List.of(
                Envelope.number("duration", 0.05D, seconds.now()),
                Envelope.number("level", 1.0D, Ranges.EFFECT_LEVEL.now())
        );
    }

    private static List<Envelope> defensive() {
        return List.of(
                Envelope.number("duration", 0.05D, Ranges.DEFENSIVE_SECONDS.now()),
                Envelope.number("level", 1.0D, Ranges.DEFENSIVE_LEVEL.now())
        );
    }

    private enum Source {
        CONSTANT,
        NUMBER,
        VECTOR_LENGTH
    }

    private record Envelope(String parameter, Source source, double min, double max, RangeEnvelope scaled) {
        Envelope(String parameter, Source source, double min, double max) {
            this(parameter, source, min, max, null);
        }

        static Envelope range(String parameter, Source source, double min, RangeEnvelope scaled) {
            return new Envelope(parameter, source, min, scaled.base(), scaled);
        }

        double asked(DimensionConstants constants, double written) {
            return scaled == null ? written : constants.asked(scaled, written);
        }

        double max(DimensionConstants constants) {
            return scaled == null ? max : constants.limit(scaled);
        }

        static Envelope constant(String parameter, double min, double max) {
            return new Envelope(parameter, Source.CONSTANT, min, max);
        }

        static Envelope number(String parameter, double min, double max) {
            return new Envelope(parameter, Source.NUMBER, min, max);
        }

        static Envelope vectorLength(String parameter, double max) {
            return new Envelope(parameter, Source.VECTOR_LENGTH, 0.0D, max);
        }
    }
}
