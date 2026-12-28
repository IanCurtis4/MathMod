package com.mathmod.program;

import com.mathmod.runes.AttributeRequirement;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.TerrainWork;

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
 *
 * <p>Every effect on a list counts the list's targets once. Impulse and damage add up over targets
 * and never pay less than {@link #targetFactor}; other effects pay their cost for one target times
 * that factor, applied after the cap. Impulse and damage keep their cap on the total.
 */
final class MagnitudeCosts {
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
                    lines.add(line(node, requirement.attribute(), requirement.amount(), CostLedgerLine.RUNE_ATTRIBUTE, 0));
                }
            }
            double times = Math.max(1.0D, executions.getOrDefault(node.id(), 1.0D));
            List<Demand> demands = new ArrayList<>(demands(node, definition.executorKey(), bounds, times));
            boolean along = definition.executorKey().equals("push_entities_along_plan");
            boolean from = along || definition.executorKey().equals("push_entities_from_plan");
            if (from || definition.executorKey().equals("push_entities_plan")) {
                // Pushes add up on the same target, so energy follows the square of the summed speed.
                int targets = bounds.targets(node.id(), "entities");
                double speed = Math.min(Ranges.PUSH_CREATURES.now(), bounds.length(node.id(), "vector") + (from ? bounds.upper(node.id(), "outward", 0.0D, Ranges.PUSH_CREATURES.now()) : 0.0D)
                        + (along ? bounds.upper(node.id(), "along", 0.0D, Ranges.PUSH_CREATURES.now()) : 0.0D));
                double own = Math.sqrt(targets) * speed * times;
                double total = pushSoFar + own;
                double energy = Math.max(impulse(own * own), impulse(total * total) - impulse(pushSoFar * pushSoFar));
                energy = Math.max(energy, times * targetFactor(targets) * impulse(speed * speed));
                pushSoFar = total;
                demands.add(new Demand(ProgramQuantities.ENERGY, Math.min(Prices.MOST_ENERGY.count() * times, energy), CostLedgerLine.IMPULSE, targets));
            }
            for (Demand demand : demands) {
                int amount = (int) Math.min(MAX_LINE, demand.amount());
                int extra = amount - floor.getOrDefault(demand.quantity(), 0);
                if (extra > 0) {
                    lines.add(line(node, demand.quantity(), extra, demand.reason(), demand.targets()));
                }
            }
            int surcharge = surcharges.getOrDefault(node.id(), 0);
            if (surcharge > 0) {
                lines.add(line(node, ProgramQuantities.PRECISION, surcharge, CostLedgerLine.PRECISION_SURCHARGE, 0));
            }
        }
        return lines;
    }

    private static List<Demand> demands(ProgramNode node, String executorKey, ValueBounds bounds, double times) {
        String id = node.id();
        int targets = bounds.targets(id, "entities");
        return switch (executorKey) {
            case "push_self" -> {
                double speed = Math.min(Ranges.PUSH_SELF.now(), bounds.length(id, "vector"));
                yield List.of(new Demand(ProgramQuantities.ENERGY, Math.min(Prices.MOST_ENERGY.count(), impulse(speed * speed)), CostLedgerLine.IMPULSE));
            }
            case "launch_construct" -> {
                double speed = Math.min(ConstructPreviewModel.MAX_LAUNCH_SPEED, bounds.length(id, "velocity"));
                yield List.of(new Demand(ProgramQuantities.ENERGY,
                        Math.min(Prices.MOST_ENERGY.count(), impulse(Prices.CONSTRUCT_MASS.now() * speed * speed)), CostLedgerLine.IMPULSE));
            }
            case "pulse_nearby_entities" -> {
                double strength = ValueBounds.constant(node, "strength", 0.8D, 0.0D, Ranges.PULSE_STRENGTH.now());
                double energy = Ranges.CREATURE_LIST.count() * (strength * strength + PULSE_LIFT * PULSE_LIFT);
                yield List.of(new Demand(ProgramQuantities.ENERGY, Math.min(Prices.MOST_ENERGY.count(), impulse(energy)), CostLedgerLine.IMPULSE,
                        Ranges.CREATURE_LIST.count()));
            }
            case "nearby_entities", "sense_nearby_entities" -> List.of(new Demand(ProgramQuantities.INFORMATION,
                    ceil(ValueBounds.constant(node, "limit", 4.0D, 1.0D, Ranges.CREATURE_LIST.count()) / Prices.CREATURES_PER_INFORMATION.now()),
                    CostLedgerLine.QUERY));
            case "nearby_blocks" -> List.of(new Demand(ProgramQuantities.INFORMATION,
                    ceil(ValueBounds.constant(node, "limit", 16.0D, 1.0D, Ranges.BLOCK_LIST.count()) / Prices.BLOCKS_PER_INFORMATION.now()),
                    CostLedgerLine.QUERY));
            case "blink_self_to_hit", "carry_sealed" -> List.of(new Demand(ProgramQuantities.SPACE,
                    Math.min(Prices.MOST_BLINK_SPACE.count(), ceil(Math.min(Ranges.BLINK.now(), bounds.rayRange(id, "hit")) / Prices.BLINK_BLOCKS_PER_SPACE.now())),
                    CostLedgerLine.DISTANCE));
            // For an eighth of a turn. How many there are is up to where the sun stands.
            case "carry_sun" -> List.of(new Demand(ProgramQuantities.DURATION, Prices.SUN_DURATION.count(), CostLedgerLine.SUN));
            case "disintegrate_region" -> {
                // The written solid says the price, not what happens to stand there, so it is known before the cast.
                double sixteenths = Math.max(1.0D, ceil(Math.min(Ranges.CARVED_BLOCKS.count(), bounds.volume(id, "region")) / Prices.CARVED_BLOCKS_PER_SPACE.now()));
                double band = Math.max(1.0D, ceil(ValueBounds.constant(node, "hardest", TerrainWork.STONE_HARDNESS, 0.0D, Ranges.CARVED_HARDNESS.now()) / Prices.HARDNESS_PER_INERTIA.now()));
                yield List.of(new Demand(ProgramQuantities.SPACE, sixteenths, CostLedgerLine.VOLUME),
                        new Demand(ProgramQuantities.INERTIA, sixteenths * band, CostLedgerLine.HARDNESS));
            }
            // Whatever is in the block, so that the price does not tell. A circle pays this for each one.
            case "seal_block", "seal_blocks" -> List.of(new Demand(ProgramQuantities.SPACE, Prices.SEAL_SPACE.count(), CostLedgerLine.SEAL),
                    new Demand(ProgramQuantities.STABILITY, Prices.SEAL_STABILITY.count(), CostLedgerLine.SEAL));
            case "heal_entities_plan" -> List.of(new Demand(ProgramQuantities.VITALITY,
                    times * targetFactor(targets) * Math.min(Prices.MOST_HEALING_VITALITY.count(), ceil(bounds.upper(id, "amount", 0.0D, Ranges.HEALING.now()) / Prices.HEALING_PER_VITALITY.now())),
                    CostLedgerLine.HEALING, targets));
            case "cleanse_entities_plan" -> List.of(new Demand(ProgramQuantities.VITALITY,
                    Prices.CLEANSING_VITALITY.count() * targetFactor(targets), CostLedgerLine.TARGETS, targets));
            case "resistance_entities_plan", "absorption_entities_plan" -> List.of(duration(bounds, id,
                    Ranges.DEFENSIVE_SECONDS.ticks(),
                    level(bounds, id, Ranges.DEFENSIVE_LEVEL.count() - 1), targets));
            case "speed_entities_plan", "invisibility_entities_plan", "night_vision_entities_plan", "vital_infusion_plan" ->
                    List.of(duration(bounds, id, Ranges.BENEFICIAL_SECONDS.ticks(),
                            level(bounds, id, Ranges.EFFECT_LEVEL.count() - 1), targets));
            case "parsimony_plan", "conservation_plan" ->
                    List.of(duration(bounds, id, Ranges.METAMAGIC_SECONDS.ticks(),
                            level(bounds, id, Ranges.EFFECT_LEVEL.count() - 1), targets));
            case "soul_bind_entities_plan" ->
                    List.of(duration(bounds, id, Ranges.HARMFUL_SECONDS.ticks(), 1, targets));
            case "wither_entities_plan" -> {
                int level = level(bounds, id, Ranges.EFFECT_LEVEL.count() - 1);
                int ticks = ticks(bounds, id, Ranges.HARMFUL_SECONDS.ticks());
                // Vanilla Wither hurts for 1 every 40 ticks, twice as often per extra level.
                double each = (double) ticks / (40 >> (level - 1));
                double perVitality = Prices.DAMAGE_PER_VITALITY.now();
                double vitality = Math.max(ceil(each * targets / perVitality), targetFactor(targets) * ceil(each / perVitality));
                yield List.of(
                        // Its damage already counts the targets, so its duration does not count them again.
                        duration(bounds, id, Ranges.HARMFUL_SECONDS.ticks(), level, 0),
                        new Demand(ProgramQuantities.VITALITY, Math.min(Prices.MOST_DAMAGE_VITALITY.count(), vitality), CostLedgerLine.DAMAGE, targets));
            }
            case "write_property_plan" -> {
                Property property = PropertyTable.find(node.constants().getOrDefault("property", "")).orElse(null);
                if (property == null || !property.writes() || property.ofBlocks()) {
                    yield List.of();
                }
                double points = property.points(bounds.upper(id, "level", 0.0D, property.lasts() ? property.mostLevel() : property.most()), bounds.upper(id, "duration", 0.0D, property.most()));
                yield List.of(new Demand(property.quantity(), points * times * targetFactor(targets),
                        property.lasts() ? CostLedgerLine.DURATION : property.way() == Property.Way.WOUND ? CostLedgerLine.DAMAGE : CostLedgerLine.PROPERTY, targets));
            }
            default -> List.of();
        };
    }

    private static Demand duration(ValueBounds bounds, String nodeId, int maxTicks, int level, int targets) {
        double periods = ceil((double) ticks(bounds, nodeId, maxTicks) / (Prices.SECONDS_PER_DURATION.now() * 20.0D));
        return new Demand(ProgramQuantities.DURATION, Math.min(Prices.MOST_DURATION.count(), periods * level) * targetFactor(targets),
                CostLedgerLine.DURATION, targets);
    }

    private static int ticks(ValueBounds bounds, String nodeId, int maxTicks) {
        return Math.max(1, (int) Math.round(bounds.upper(nodeId, "duration", 0.05D, maxTicks / 20.0D) * 20.0D));
    }

    private static int level(ValueBounds bounds, String nodeId, int maxAmplifier) {
        return (int) Math.round(bounds.upper(nodeId, "level", 1.0D, maxAmplifier + 1.0D));
    }

    /** 1 for one target, and more up to four and for all above. Splitting a group over several runes never pays less. */
    static int targetFactor(int targets) {
        return targets <= 1 ? 1 : targets <= 4 ? Prices.TIMES_FOR_TWO_TARGETS.count() : Prices.TIMES_FOR_FIVE_TARGETS.count();
    }

    private static double impulse(double massTimesSpeedSquared) {
        return ceil(massTimesSpeedSquared / Prices.SPEED_SQUARED_PER_ENERGY.now());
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

    private static CostLedgerLine line(ProgramNode node, String attribute, int amount, String origin, int targets) {
        return new CostLedgerLine(CostAxis.forAttribute(attribute), node.id(), node.runeId(), attribute, amount, origin, targets);
    }

    private record Demand(String quantity, double amount, String reason, int targets) {
        Demand(String quantity, double amount, String reason) {
            this(quantity, amount, reason, 0);
        }
    }
}
