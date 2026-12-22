package com.mathmod.program;

import com.mathmod.runes.AttributeRequirement;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * MR-05: the only place that turns a proof into attribute demands. {@link ProgramCosts} sums these
 * lines and {@link CostLedger} shows them, so inscription, screen and cast cannot disagree.
 *
 * <p>The amount a rune declares is a floor. When the magnitude of its effect asks for more, the
 * difference becomes a second line with its own reason. Magnitude comes from {@link ValueBounds}:
 * known values are used after the server envelope, and values that only exist in the world are
 * charged at the envelope maximum.
 */
final class MagnitudeCosts {
    static final int IMPULSE_CAP = 12;
    static final int DURATION_CAP = 8;
    static final int HEALING_CAP = 4;
    static final int DAMAGE_CAP = 8;
    static final int BLINK_CAP = 4;
    /** Hop (speed 0.35) stays at 1 energy, which is one feather. */
    static final double IMPULSE_UNIT = 0.55D;
    static final int DURATION_PERIOD_TICKS = 600;
    /** No rune reads mass yet: every creature counts as 1 and every construct as 2. */
    static final double CONSTRUCT_MASS = 2.0D;
    private static final double PULSE_LIFT = 0.25D;
    private static final int MAX_LINE = 1_000_000;

    private MagnitudeCosts() {
    }

    /** Every attribute demand of the proof, in graph order: rune floor, magnitude, precision surcharge. */
    static List<CostLedgerLine> attributeLines(ProgramGraph graph, RuneRegistry registry) {
        ValueBounds bounds = new ValueBounds(graph, registry);
        Map<String, Double> executions = planExecutions(graph, bounds);
        Map<String, Integer> surcharges = ResultMagnitudeCosts.precisionSurchargesByNode(graph);
        List<CostLedgerLine> lines = new ArrayList<>();
        double pushSoFar = 0.0D;
        for (ProgramNode node : graph.nodes()) {
            Optional<RuneDefinition> found = registry.find(node.runeId());
            if (found.isEmpty()) {
                continue;
            }
            RuneDefinition definition = found.get();
            Map<String, Integer> floor = new HashMap<>();
            for (AttributeRequirement requirement : definition.attributeRequirements()) {
                if (requirement.amount() > 0) {
                    floor.merge(requirement.attribute(), requirement.amount(), Integer::sum);
                    lines.add(line(node, requirement.attribute(), requirement.amount(), CostLedgerLine.RUNE_ATTRIBUTE));
                }
            }
            double times = Math.max(1.0D, executions.getOrDefault(node.id(), 1.0D));
            List<Demand> demands = new ArrayList<>(demands(node, definition.executorKey(), bounds, times));
            if (definition.executorKey().equals("push_entities_plan")) {
                // Pushes add up on the same target, so energy follows the square of the summed speed.
                double targets = bounds.targets(node.id(), "entities");
                double speed = Math.min(ProgramExecutionPolicy.MAX_ENTITY_LIST_PUSH_LENGTH, bounds.length(node.id(), "vector"));
                double own = Math.sqrt(targets) * speed * times;
                double total = pushSoFar + own;
                double energy = Math.max(impulse(own * own), impulse(total * total) - impulse(pushSoFar * pushSoFar));
                pushSoFar = total;
                demands.add(new Demand(ProgramQuantities.ENERGY, Math.min(IMPULSE_CAP * times, energy), CostLedgerLine.IMPULSE));
            }
            for (Demand demand : demands) {
                int amount = (int) Math.min(MAX_LINE, demand.amount());
                int extra = amount - floor.getOrDefault(demand.quantity(), 0);
                if (extra > 0) {
                    lines.add(line(node, demand.quantity(), extra, demand.reason()));
                }
            }
            int surcharge = surcharges.getOrDefault(node.id(), 0);
            if (surcharge > 0) {
                lines.add(line(node, ProgramQuantities.PRECISION, surcharge, CostLedgerLine.PRECISION_SURCHARGE));
            }
        }
        return lines;
    }

    private static List<Demand> demands(ProgramNode node, String executorKey, ValueBounds bounds, double times) {
        String id = node.id();
        return switch (executorKey) {
            case "push_self" -> {
                double speed = Math.min(ProgramExecutionPolicy.MAX_PUSH_LENGTH, bounds.length(id, "vector"));
                yield List.of(new Demand(ProgramQuantities.ENERGY, Math.min(IMPULSE_CAP, impulse(speed * speed)), CostLedgerLine.IMPULSE));
            }
            case "launch_construct" -> {
                double speed = Math.min(ConstructPreviewModel.MAX_LAUNCH_SPEED, bounds.length(id, "velocity"));
                yield List.of(new Demand(ProgramQuantities.ENERGY,
                        Math.min(IMPULSE_CAP, impulse(CONSTRUCT_MASS * speed * speed)), CostLedgerLine.IMPULSE));
            }
            case "pulse_nearby_entities" -> {
                double strength = ValueBounds.constant(node, "strength", 0.8D, 0.0D, ProgramExecutionPolicy.MAX_ENTITY_PULSE_STRENGTH);
                double energy = ProgramExecutionPolicy.MAX_TARGET_LIST_SIZE * (strength * strength + PULSE_LIFT * PULSE_LIFT);
                yield List.of(new Demand(ProgramQuantities.ENERGY, Math.min(IMPULSE_CAP, impulse(energy)), CostLedgerLine.IMPULSE));
            }
            case "nearby_entities", "sense_nearby_entities" -> List.of(new Demand(ProgramQuantities.INFORMATION,
                    ceil(ValueBounds.constant(node, "limit", 4.0D, 1.0D, ProgramExecutionPolicy.MAX_TARGET_LIST_SIZE) / 4.0D),
                    CostLedgerLine.QUERY));
            case "nearby_blocks" -> List.of(new Demand(ProgramQuantities.INFORMATION,
                    ceil(ValueBounds.constant(node, "limit", 16.0D, 1.0D, ProgramExecutionPolicy.MAX_BLOCK_LIST_SIZE) / 32.0D),
                    CostLedgerLine.QUERY));
            case "blink_self_to_hit" -> List.of(new Demand(ProgramQuantities.SPACE,
                    Math.min(BLINK_CAP, ceil(Math.min(ProgramExecutionPolicy.MAX_BLINK_RANGE, bounds.rayRange(id, "hit")) / 4.0D)),
                    CostLedgerLine.DISTANCE));
            case "heal_entities_plan" -> List.of(new Demand(ProgramQuantities.VITALITY,
                    times * Math.min(HEALING_CAP, ceil(bounds.upper(id, "amount", 0.0D, ProgramExecutionPolicy.MAX_HEAL_AMOUNT) / 2.0D)),
                    CostLedgerLine.HEALING));
            case "resistance_entities_plan", "absorption_entities_plan" -> List.of(duration(bounds, id,
                    ProgramExecutionPolicy.MAX_DEFENSIVE_EFFECT_DURATION_TICKS,
                    level(bounds, id, ProgramExecutionPolicy.MAX_DEFENSIVE_EFFECT_AMPLIFIER)));
            case "speed_entities_plan", "invisibility_entities_plan", "night_vision_entities_plan", "vital_infusion_plan" ->
                    List.of(duration(bounds, id, ProgramExecutionPolicy.MAX_BENEFICIAL_EFFECT_DURATION_TICKS,
                            level(bounds, id, ProgramExecutionPolicy.MAX_EFFECT_AMPLIFIER)));
            case "parsimony_plan", "conservation_plan" ->
                    List.of(duration(bounds, id, ProgramExecutionPolicy.MAX_METAMAGIC_EFFECT_DURATION_TICKS,
                            level(bounds, id, ProgramExecutionPolicy.MAX_EFFECT_AMPLIFIER)));
            case "soul_bind_entities_plan" ->
                    List.of(duration(bounds, id, ProgramExecutionPolicy.MAX_HARMFUL_EFFECT_DURATION_TICKS, 1));
            case "wither_entities_plan" -> {
                int level = level(bounds, id, ProgramExecutionPolicy.MAX_EFFECT_AMPLIFIER);
                int ticks = ticks(bounds, id, ProgramExecutionPolicy.MAX_HARMFUL_EFFECT_DURATION_TICKS);
                // Vanilla Wither hurts for 1 every 40 ticks, twice as often per extra level.
                double damage = (double) ticks / (40 >> (level - 1)) * bounds.targets(id, "entities");
                yield List.of(
                        duration(bounds, id, ProgramExecutionPolicy.MAX_HARMFUL_EFFECT_DURATION_TICKS, level),
                        new Demand(ProgramQuantities.VITALITY, Math.min(DAMAGE_CAP, ceil(damage / 8.0D)), CostLedgerLine.DAMAGE));
            }
            default -> List.of();
        };
    }

    private static Demand duration(ValueBounds bounds, String nodeId, int maxTicks, int level) {
        double periods = ceil((double) ticks(bounds, nodeId, maxTicks) / DURATION_PERIOD_TICKS);
        return new Demand(ProgramQuantities.DURATION, Math.min(DURATION_CAP, periods * level), CostLedgerLine.DURATION);
    }

    private static int ticks(ValueBounds bounds, String nodeId, int maxTicks) {
        return Math.max(1, (int) Math.round(bounds.upper(nodeId, "duration", 0.05D, maxTicks / 20.0D) * 20.0D));
    }

    private static int level(ValueBounds bounds, String nodeId, int maxAmplifier) {
        return (int) Math.round(bounds.upper(nodeId, "level", 1.0D, maxAmplifier + 1.0D));
    }

    private static double impulse(double massTimesSpeedSquared) {
        return ceil(massTimesSpeedSquared / IMPULSE_UNIT);
    }

    /** Ignores rounding noise, so a value that lands on a band edge stays in the lower band. */
    private static double ceil(double value) {
        return Math.ceil(value - 1.0E-9D);
    }

    /**
     * How often each plan runs in one cast. Combining a plan with itself doubles it without adding
     * a node, so repeats have to be counted.
     */
    private static Map<String, Double> planExecutions(ProgramGraph graph, ValueBounds bounds) {
        Map<String, Double> executions = new HashMap<>();
        for (ProgramNode node : graph.nodes()) {
            if (bounds.executorKey(node.id()).equals("execute_effect_plan")) {
                countPlan(bounds.source(node.id(), "plan"), bounds, executions, new HashMap<>());
            }
        }
        return executions;
    }

    private static void countPlan(
            String root,
            ValueBounds bounds,
            Map<String, Double> executions,
            Map<String, Map<String, Double>> cache
    ) {
        leaves(root, bounds, cache).forEach((plan, times) -> executions.merge(plan, times, Double::sum));
    }

    private static Map<String, Double> leaves(String nodeId, ValueBounds bounds, Map<String, Map<String, Double>> cache) {
        if (nodeId == null) {
            return Map.of();
        }
        if (!bounds.executorKey(nodeId).equals("combine_effect_plans")) {
            return Map.of(nodeId, 1.0D);
        }
        Map<String, Double> known = cache.get(nodeId);
        if (known != null) {
            return known;
        }
        Map<String, Double> result = new HashMap<>();
        cache.put(nodeId, result); // An invalid cyclic graph reads this partial result instead of recursing forever.
        for (String input : List.of("first", "second")) {
            Map<String, Double> part = Map.copyOf(leaves(bounds.source(nodeId, input), bounds, cache));
            part.forEach((plan, times) -> result.merge(plan, times, Double::sum));
        }
        return result;
    }

    private static CostLedgerLine line(ProgramNode node, String attribute, int amount, String origin) {
        return new CostLedgerLine(CostAxis.forAttribute(attribute), node.id(), node.runeId(), attribute, amount, origin);
    }

    private record Demand(String quantity, double amount, String reason) {
    }
}
