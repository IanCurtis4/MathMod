package com.mathmod.program;

import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.tables.Ranges;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A spell written on the Proof Desk as one equality: what changes, in whom, and the value it takes.
 *
 * <p>The client only sends these few bounded choices. The server builds the {@link ProgramGraph}
 * itself, so the graph stays the only executable authority and a packet can never carry one.
 * Node ids match the catalog theorems of the same shape, which is how {@link #recover} reads an
 * inscribed talisman back into an editable formula.
 *
 * @param amount main number: speed for {@code UP} and {@code LOOK}, eighths of a turn for
 *               {@code UP_AREA}, blocks for {@code SIGHT}, health points for {@code HEALTH}
 * @param limit  most blocks read by {@code ORE_MEAN}
 * @param radius search radius of {@code ORE_MEAN}
 */
public record ProofFormula(Effect effect, Target target, Argument argument, double amount, int limit, int radius) {
    public static final int MIN_LIMIT = 16;
    public static final int LIMIT_STEP = 16;
    public static final int MIN_RADIUS = 2;
    private static final String NUMBER = "mathmod:constant_number";

    /** The most blocks here, on the step grid. */
    public static int maxLimit() {
        return Ranges.BLOCK_LIST.count() / LIMIT_STEP * LIMIT_STEP;
    }

    public static int maxRadius() {
        return (int) Ranges.BLOCK_SEARCH.now();
    }

    public enum Effect {
        PUSH, BLINK, MARK, HEAL;

        public List<Target> targets() {
            return switch (this) {
                case PUSH, HEAL -> List.of(Target.SELF, Target.NEARBY);
                case BLINK -> List.of(Target.SELF);
                case MARK -> List.of(Target.PLACE);
            };
        }

        /** False while no target is chosen yet. */
        public boolean accepts(Target target) {
            return target != null && targets().contains(target);
        }

        public List<Argument> arguments() {
            return switch (this) {
                case PUSH -> List.of(Argument.UP, Argument.LOOK, Argument.UP_AREA);
                case BLINK -> List.of(Argument.SIGHT);
                case MARK -> List.of(Argument.SIGHT, Argument.ORE_MEAN);
                case HEAL -> List.of(Argument.HEALTH);
            };
        }
    }

    /** {@code PLACE} is a mark, which has no creature as its target. */
    public enum Target { SELF, NEARBY, PLACE }

    public enum Argument { UP, UP_AREA, LOOK, SIGHT, ORE_MEAN, HEALTH }

    /** Bounds of one adjustable number. Values are kept on the step grid. */
    public record Range(double min, double max, double step) {
        public double clamp(double value) {
            double bounded = Math.max(min, Math.min(max, value));
            double steps = Math.round((bounded - min) / step);
            return Math.min(max, Math.round((min + steps * step) * 100.0D) / 100.0D);
        }
    }

    public static Range amountRange(Effect effect, Target target, Argument argument) {
        double maxPush = target == Target.NEARBY
                ? Ranges.PUSH_CREATURES.now()
                : Ranges.PUSH_SELF.now();
        return switch (argument) {
            case UP -> new Range(0.05D, maxPush, 0.05D);
            case LOOK -> new Range(0.05D, maxPush, 0.05D);
            case UP_AREA -> new Range(1.0D, 4.0D, 1.0D);
            case SIGHT -> new Range(1.0D, effect == Effect.BLINK
                    ? Ranges.BLINK.now() : Ranges.RAYCAST.now(), 1.0D);
            case HEALTH -> new Range(1.0D, Ranges.HEALING.now(), 1.0D);
            case ORE_MEAN -> new Range(0.0D, 0.0D, 1.0D);
        };
    }

    public static ProofFormula defaults(Effect effect, Target target, Argument argument) {
        double amount = switch (argument) {
            case UP -> target == Target.NEARBY ? 0.55D : 0.35D;
            case LOOK -> 0.8D;
            case UP_AREA -> 2.0D;
            case SIGHT -> 12.0D;
            case HEALTH -> 6.0D;
            case ORE_MEAN -> 0.0D;
        };
        return new ProofFormula(effect, target, argument, amountRange(effect, target, argument).clamp(amount), maxLimit(), maxRadius());
    }

    /** False for a combination or number the desk never offers; the server refuses those. */
    public boolean valid() {
        if (effect == null || target == null || argument == null || !Double.isFinite(amount)
                || !effect.targets().contains(target) || !effect.arguments().contains(argument)) {
            return false;
        }
        return amountRange(effect, target, argument).clamp(amount) == amount
                && limit >= MIN_LIMIT && limit <= maxLimit() && limit % LIMIT_STEP == 0
                && radius >= MIN_RADIUS && radius <= maxRadius();
    }

    public ProofFormula withAmount(double value) {
        return new ProofFormula(effect, target, argument,
                amountRange(effect, target, argument).clamp(value), limit, radius);
    }

    public ProofFormula withLimit(int value) {
        return new ProofFormula(effect, target, argument, amount, Math.max(MIN_LIMIT, Math.min(maxLimit(), value)), radius);
    }

    public ProofFormula withRadius(int value) {
        return new ProofFormula(effect, target, argument, amount, limit, Math.max(MIN_RADIUS, Math.min(maxRadius(), value)));
    }

    /** The upward speed this formula writes, or 0 when it does not push upward. */
    public double height() {
        if (argument == Argument.UP) {
            return amount;
        }
        if (argument != Argument.UP_AREA) {
            return 0.0D;
        }
        double width = amount * Math.PI / 4.0D;
        return 0.5D * width * (4.0D * Math.sin(width / 2.0D) + Math.sin(width)) / 6.0D;
    }

    /**
     * The executable graph. A formula equal to a catalog theorem returns that theorem's own graph,
     * so its name and budget are the published ones.
     */
    public ProgramGraph toGraph() {
        ProgramGraph written = write();
        return ProgramPresets.talismanPresets().stream()
                .map(TalismanPreset::graph)
                .filter(theorem -> sameProof(theorem, written))
                .findFirst()
                .orElse(written);
    }

    /** Reads a graph back when it is exactly one the desk can write; its budget may differ. */
    public static Optional<ProofFormula> recover(ProgramGraph graph) {
        if (graph == null) {
            return Optional.empty();
        }
        Map<String, ProgramNode> nodes = new LinkedHashMap<>();
        graph.nodes().forEach(node -> nodes.put(node.id(), node));
        for (Effect effect : Effect.values()) {
            for (Target target : effect.targets()) {
                for (Argument argument : effect.arguments()) {
                    ProofFormula candidate = read(defaults(effect, target, argument), nodes);
                    if (candidate != null && candidate.valid() && sameProof(candidate.write(), graph)) {
                        return Optional.of(candidate);
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** The node whose number the desk edits, or empty for a formula with none. */
    public static String amountNode(Argument argument) {
        return switch (argument) {
            case UP -> "y";
            case UP_AREA -> "t2";
            case LOOK -> "factor";
            case SIGHT -> "range";
            case HEALTH -> "amount";
            case ORE_MEAN -> "";
        };
    }

    private static ProofFormula read(ProofFormula base, Map<String, ProgramNode> nodes) {
        try {
            if (base.argument == Argument.ORE_MEAN) {
                ProgramNode ores = nodes.get("ores");
                return ores == null ? null : new ProofFormula(base.effect, base.target, base.argument, base.amount,
                        Integer.parseInt(ores.constants().getOrDefault("limit", "0")),
                        Integer.parseInt(ores.constants().getOrDefault("radius", "0")));
            }
            ProgramNode number = nodes.get(amountNode(base.argument));
            if (number == null) {
                return null;
            }
            double value = Double.parseDouble(number.constants().getOrDefault("value", ""));
            if (base.argument == Argument.UP_AREA) {
                value = Math.round(value / (Math.PI / 4.0D));
            }
            return new ProofFormula(base.effect, base.target, base.argument, value, base.limit, base.radius);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static boolean sameProof(ProgramGraph first, ProgramGraph second) {
        return first.outputNodeId().equals(second.outputNodeId())
                && first.nodes().size() == second.nodes().size()
                && first.edges().size() == second.edges().size()
                && first.nodes().containsAll(second.nodes())
                && first.edges().containsAll(second.edges());
    }

    private ProgramGraph write() {
        Writer writer = new Writer();
        writer.node("self", "self_player");
        if (target == Target.NEARBY) {
            writer.node("center", "player_position").edge("self", "center", "player");
            writer.node("nearby", "nearby_entities", Map.of("predicate", "any_living", "radius", "5", "limit", "8"))
                    .edge("center", "nearby", "center");
            writer.node("filtered", "filter_entities", Map.of("predicate", "non_player_living"))
                    .edge("nearby", "filtered", "entities");
            writer.node("nearest", "nearest_entities", Map.of("limit", "4"))
                    .edge("filtered", "nearest", "entities").edge("center", "nearest", "origin");
        }
        String value = writeArgument(writer);
        return switch (effect) {
            case PUSH -> target == Target.NEARBY
                    ? writer.node("plan", "push_entities_plan").edge("nearest", "plan", "entities")
                            .edge(value, "plan", "vector").execute()
                    : writer.node("push", "push_self").edge("self", "push", "player")
                            .edge(value, "push", "vector").graph("push");
            case BLINK -> writer.node("blink", "blink_self_to_hit").edge("self", "blink", "player")
                    .edge(value, "blink", "hit").graph("blink");
            case MARK -> writer.node("marker", "debug_marker").edge(value, "marker", "position").graph("marker");
            case HEAL -> {
                String targets = "nearest";
                if (target == Target.SELF) {
                    targets = "targets";
                    writer.node("targets", "player_as_entity_list").edge("self", "targets", "player");
                }
                yield writer.node("plan", "heal_entities_plan").edge(targets, "plan", "entities")
                        .edge(value, "plan", "amount").execute();
            }
        };
    }

    private String writeArgument(Writer writer) {
        switch (argument) {
            case UP -> {
                writer.number("x", 0.0D).number("y", amount).number("z", 0.0D);
                writer.node("vector", "vector_from_numbers")
                        .edge("x", "vector", "x").edge("y", "vector", "y").edge("z", "vector", "z");
                return "vector";
            }
            case LOOK -> {
                writer.node("look", "look_vector").edge("self", "look", "player");
                writer.number("factor", amount);
                writer.node("vector", "scale_vector").edge("look", "vector", "vector").edge("factor", "vector", "factor");
                return "vector";
            }
            case UP_AREA -> {
                double end = amount * Math.PI / 4.0D;
                writer.number("t0", 0.0D).number("t1", end / 2.0D).number("t2", end);
                for (int index = 0; index < 3; index++) {
                    writer.node("f" + index, "number_sin").edge("t" + index, "f" + index, "angle");
                }
                writer.node("area", "simpson_integral")
                        .edge("f0", "area", "start").edge("f1", "area", "midpoint")
                        .edge("f2", "area", "end").edge("t2", "area", "width");
                writer.number("half", 0.5D);
                writer.node("height", "number_multiply").edge("area", "height", "a").edge("half", "height", "b");
                writer.node("movement", "vector_from_numbers")
                        .edge("t0", "movement", "x").edge("height", "movement", "y").edge("t0", "movement", "z");
                return "movement";
            }
            case SIGHT -> {
                writer.number("range", amount);
                writer.node("hit", "raycast_block").edge("self", "hit", "player").edge("range", "hit", "range");
                if (effect == Effect.BLINK) {
                    return "hit";
                }
                writer.node("position", "ray_hit_position").edge("hit", "position", "hit");
                return "position";
            }
            case ORE_MEAN -> {
                writer.node("center", "player_position").edge("self", "center", "player");
                writer.node("ores", "nearby_blocks", Map.of("selector", "#c:ores",
                        "radius", Integer.toString(radius), "limit", Integer.toString(limit))).edge("center", "ores", "center");
                writer.node("positions", "block_positions").edge("ores", "positions", "blocks");
                writer.node("centroid", "average_position").edge("positions", "centroid", "positions");
                return "centroid";
            }
            case HEALTH -> {
                writer.number("amount", amount);
                return "amount";
            }
        }
        throw new IllegalStateException("Unknown argument " + argument);
    }

    private static String text(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    private static final class Writer {
        private final List<ProgramNode> nodes = new ArrayList<>();
        private final List<ProgramEdge> edges = new ArrayList<>();

        private Writer node(String id, String rune) {
            return node(id, rune, Map.of());
        }

        private Writer node(String id, String rune, Map<String, String> constants) {
            nodes.add(new ProgramNode(id, "mathmod:" + rune, constants));
            return this;
        }

        private Writer number(String id, double value) {
            nodes.add(new ProgramNode(id, NUMBER, Map.of("value", text(value))));
            return this;
        }

        private Writer edge(String from, String to, String input) {
            edges.add(new ProgramEdge(from, to, input));
            return this;
        }

        private ProgramGraph execute() {
            return node("execute", "execute_effect_plan").edge("plan", "execute", "plan").graph("execute");
        }

        private ProgramGraph graph(String output) {
            return new ProgramGraph(nodes, edges, output, CustomSpellWorkspace.CUSTOM_BUDGET);
        }
    }
}
