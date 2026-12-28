package com.mathmod.client.formula;

import com.mathmod.client.formula.FormulaBox.Beam;
import com.mathmod.client.formula.FormulaBox.Caption;
import com.mathmod.client.formula.FormulaBox.Cost;
import com.mathmod.client.formula.FormulaBox.Glyph;
import com.mathmod.client.formula.FormulaBox.Icon;
import com.mathmod.client.formula.FormulaBox.Pillars;
import com.mathmod.client.formula.FormulaBox.Row;
import com.mathmod.client.formula.FormulaBox.Term;
import com.mathmod.client.formula.FormulaBox.Text;
import com.mathmod.program.CostAxis;
import com.mathmod.program.CostLedger;
import com.mathmod.program.CostLedgerLine;
import com.mathmod.program.ProofFormula;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneInput;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Draws a proof as one horizontal equality: effect and target on the left, value on the right.
 *
 * <p>Known shapes get their own drawing and every other rune falls back to its icon followed by
 * its inputs, so any graph can be shown. Each cost of the ledger is placed on exactly one term;
 * a cost whose step is not drawn goes to the effect, so the drawn total is always the real one.
 */
public final class FormulaComposer {
    public static final String EFFECT = "effect";
    public static final String TARGET = "target";
    public static final String ARGUMENT = "argument";
    public static final String AMOUNT = "amount";
    public static final String LIMIT = "limit";
    public static final String RADIUS = "radius";
    private static final String KEY = "screen.mathmod.proof_desk.";
    private static final int MAX_DEPTH = 16;
    private static final int MAX_DRAWN = 80;

    /** Whole-number scales for ordinary glyphs and for the big ones that carry limits. */
    public enum Density {
        ROOMY(2, 3), NORMAL(1, 2), TIGHT(1, 1);

        private final int small;
        private final int big;

        Density(int small, int big) {
            this.small = small;
            this.big = big;
        }
    }

    private final Map<String, ProgramNode> nodes = new HashMap<>();
    private final Map<String, Map<String, String>> inputs = new HashMap<>();
    private final Map<String, List<Cost>> costs = new LinkedHashMap<>();
    private final RuneRegistry registry;
    private final Density density;
    private final ProofFormula formula;
    private int drawn;

    private FormulaComposer(ProgramGraph graph, RuneRegistry registry, Density density, ProofFormula formula) {
        this.registry = registry;
        this.density = density;
        this.formula = formula;
        for (ProgramNode node : graph.nodes()) {
            nodes.put(node.id(), node);
        }
        for (ProgramEdge edge : graph.edges()) {
            inputs.computeIfAbsent(edge.toNodeId(), ignored -> new HashMap<>()).put(edge.inputName(), edge.fromNodeId());
        }
        for (CostLedgerLine line : CostLedger.of(graph, registry).lines()) {
            if (line.axis() != CostAxis.COMPLEXITY) {
                costs.computeIfAbsent(line.nodeId(), ignored -> new ArrayList<>()).add(new Cost(line.source(), line.amount()));
            }
        }
    }

    /** @param formula the editable form of the graph, or {@code null} when it can only be read */
    public static FormulaBox compose(ProgramGraph graph, RuneRegistry registry, Density density, ProofFormula formula) {
        FormulaComposer composer = new FormulaComposer(graph, registry, density, formula);
        List<FormulaBox> parts = new ArrayList<>(composer.effect(graph.outputNodeId(), 0));
        List<Cost> leftover = composer.costs.values().stream().flatMap(List::stream).toList();
        if (!leftover.isEmpty()) {
            parts.set(0, composer.withCosts(parts.get(0), leftover));
        }
        return new Row(parts, 6);
    }

    /** A formula still being written: chosen parts are drawn and the next ones are empty slots. */
    public static FormulaBox draft(ProofFormula.Effect effect, ProofFormula.Target target, Density density) {
        if (effect == null) {
            return captioned(empty(EFFECT), KEY + "slot.effect");
        }
        List<FormulaBox> parts = new ArrayList<>();
        parts.add(captioned(new Term(EFFECT, effectBody(effect, density), List.of(), false), effectKey(effect)));
        if (effect != ProofFormula.Effect.MARK) {
            parts.add(target == null
                    ? captioned(empty(TARGET), KEY + "slot.target")
                    : captioned(new Term(TARGET, targetBody(target, density), List.of(), false), targetKey(target)));
        }
        parts.add(new Glyph(FormulaGlyph.BECOMES, density.small));
        parts.add(captioned(empty(ARGUMENT), KEY + "slot.argument"));
        return new Row(parts, 6);
    }

    public static String effectKey(ProofFormula.Effect effect) {
        return KEY + "effect." + lower(effect);
    }

    public static String targetKey(ProofFormula.Target target) {
        return KEY + "target." + lower(target);
    }

    public static String argumentKey(ProofFormula.Argument argument) {
        return KEY + "argument." + lower(argument);
    }

    public static String sprite(String name) {
        return "textures/gui/formula/icon_" + name + ".png";
    }

    public static String quantity(String id) {
        return "textures/gui/quantities/" + id + ".png";
    }

    // ---- left side

    private List<FormulaBox> effect(String nodeId, int depth) {
        ProgramNode node = nodes.get(nodeId);
        if (node == null || depth > MAX_DEPTH) {
            return List.of(captioned(empty(EFFECT), KEY + "slot.effect"));
        }
        String rune = rune(node);
        return switch (rune) {
            case "execute_effect_plan" -> {
                List<Cost> own = take(nodeId);
                List<FormulaBox> parts = new ArrayList<>(effect(input(nodeId, "plan"), depth + 1));
                if (!own.isEmpty()) {
                    parts.set(0, withCosts(parts.get(0), own));
                }
                yield parts;
            }
            case "combine_effect_plans" -> {
                List<FormulaBox> parts = new ArrayList<>(effect(input(nodeId, "first"), depth + 1));
                parts.add(glyph(FormulaGlyph.JOIN));
                parts.addAll(effect(input(nodeId, "second"), depth + 1));
                yield parts;
            }
            case "push_self" -> equality(effectBody(ProofFormula.Effect.PUSH, density),
                    effectKey(ProofFormula.Effect.PUSH), take(nodeId), target(input(nodeId, "player")),
                    argument(input(nodeId, "vector")));
            case "push_entities_plan" -> equality(effectBody(ProofFormula.Effect.PUSH, density),
                    effectKey(ProofFormula.Effect.PUSH), take(nodeId), target(input(nodeId, "entities")),
                    argument(input(nodeId, "vector")));
            case "push_entities_from_plan" -> equality(effectBody(ProofFormula.Effect.PUSH, density),
                    effectKey(ProofFormula.Effect.PUSH), take(nodeId), target(input(nodeId, "entities")),
                    argument(input(nodeId, "outward")));
            case "push_entities_along_plan" -> equality(effectBody(ProofFormula.Effect.PUSH, density),
                    effectKey(ProofFormula.Effect.PUSH), take(nodeId), target(input(nodeId, "entities")),
                    argument(input(nodeId, "along")));
            case "blink_self_to_hit" -> equality(effectBody(ProofFormula.Effect.BLINK, density),
                    effectKey(ProofFormula.Effect.BLINK), take(nodeId), target(input(nodeId, "player")),
                    argument(input(nodeId, "hit")));
            case "seal_blocks" -> equality(runeIcon(node), runeKey(node), take(nodeId), null, argument(input(nodeId, "center")));
            case "carry_sun" -> equality(runeIcon(node), runeKey(node), take(nodeId), null, argument(input(nodeId, "hour")));
            case "carry_sealed" -> equality(runeIcon(node), runeKey(node), take(nodeId), null, argument(input(nodeId, "hit")));
            case "debug_marker" -> equality(effectBody(ProofFormula.Effect.MARK, density),
                    effectKey(ProofFormula.Effect.MARK), take(nodeId), null, argument(input(nodeId, "position")));
            case "heal_entities_plan" -> equality(effectBody(ProofFormula.Effect.HEAL, density),
                    effectKey(ProofFormula.Effect.HEAL), take(nodeId), target(input(nodeId, "entities")),
                    argument(input(nodeId, "amount")));
            case "write_property_plan" -> PropertyTable.find(node.constants().getOrDefault("property", "")).filter(property -> !property.lasts()).isPresent()
                    ? equality(runeIcon(node), runeKey(node), take(nodeId), target(input(nodeId, "entities")), argument(input(nodeId, "level"))) : status(nodeId);
            default -> inputs(nodeId).containsKey("entities")
                    ? status(nodeId)
                    : equality(runeIcon(node), runeKey(node), take(nodeId), null, arguments(nodeId, depth + 1));
        };
    }

    /** Status plans: which effect, on whom, for how long and how strong. */
    private List<FormulaBox> status(String nodeId) {
        List<FormulaBox> value = new ArrayList<>();
        String duration = input(nodeId, "duration");
        if (duration != null) {
            Optional<Double> seconds = constant(duration);
            value.add(framed(duration, FormulaBox.row(3, new Icon(quantity("duration")), seconds
                    .<FormulaBox>map(number -> new Text(number(number) + "s", false))
                    .orElseGet(() -> value(duration, 1))), take(duration)));
        }
        String level = input(nodeId, "level");
        if (level != null) {
            value.add(framed(level, constant(level).<FormulaBox>map(number -> new Text(roman(number), false))
                    .orElseGet(() -> value(level, 1)), take(level)));
        }
        ProgramNode node = nodes.get(nodeId);
        return equality(runeIcon(node), runeKey(node), take(nodeId), target(input(nodeId, "entities")),
                value.isEmpty() ? null : new Row(value, 5));
    }

    private List<FormulaBox> equality(
            FormulaBox body, String caption, List<Cost> own, FormulaBox target, FormulaBox argument) {
        List<FormulaBox> parts = new ArrayList<>();
        parts.add(captioned(new Term(EFFECT, body, merge(own), false), caption));
        if (target != null) {
            parts.add(target);
        }
        if (argument != null) {
            parts.add(glyph(FormulaGlyph.BECOMES));
            parts.add(argument);
        }
        return parts;
    }

    private static FormulaBox effectBody(ProofFormula.Effect effect, Density density) {
        return switch (effect) {
            case PUSH -> FormulaBox.row(3, new Icon(sprite("push")),
                    new Glyph(FormulaGlyph.CHANGE, density.small), new Glyph(FormulaGlyph.IMPULSE, density.small));
            case BLINK -> FormulaBox.row(3, new Icon(sprite("blink")), new Glyph(FormulaGlyph.PLACE, density.small));
            case MARK -> FormulaBox.row(3, new Icon(sprite("mark")), new Glyph(FormulaGlyph.PLACE, density.small));
            case HEAL -> FormulaBox.row(3, new Glyph(FormulaGlyph.CHANGE, density.small), new Icon(quantity("vitality")));
        };
    }

    private static FormulaBox targetBody(ProofFormula.Target target, Density density) {
        return target == ProofFormula.Target.NEARBY
                ? FormulaBox.row(3, new Icon(sprite("group")), new Glyph(FormulaGlyph.UP_TO, density.small), new Text("4", false))
                : new Icon(sprite("self"));
    }

    private FormulaBox target(String nodeId) {
        List<Cost> chain = new ArrayList<>();
        String limit = null;
        String caption = targetKey(ProofFormula.Target.SELF);
        String cursor = nodeId;
        for (int step = 0; cursor != null && step < MAX_DEPTH; step++) {
            ProgramNode node = nodes.get(cursor);
            String rune = rune(node);
            chain.addAll(take(cursor));
            if (rune.equals("self_player") || rune.equals("player_as_entity_list")) {
                return captioned(new Term(TARGET, new Icon(sprite("self")), merge(chain), false), caption);
            }
            if (limit == null) {
                limit = node.constants().get("limit");
                caption = KEY + (rune.equals("farthest_entities") ? "target.farthest" : "target.nearby");
            }
            cursor = input(cursor, "entities");
        }
        FormulaBox group = new Icon(sprite("group"));
        FormulaBox body = limit == null ? group
                : FormulaBox.row(3, group, glyph(FormulaGlyph.UP_TO), new Text(limit, false));
        return captioned(new Term(TARGET, body, merge(chain), false), caption);
    }

    // ---- right side

    private FormulaBox argument(String nodeId) {
        FormulaBox box = value(nodeId, 0);
        if (formula == null) {
            return box;
        }
        Caption caption = new Caption(argumentKey(formula.argument()));
        return FormulaBox.column(1, box, formula.effect().arguments().size() > 1
                ? new Term(ARGUMENT, caption, List.of(), false)
                : caption);
    }

    private FormulaBox value(String nodeId, int depth) {
        ProgramNode node = nodes.get(nodeId);
        if (node == null) {
            return empty("missing");
        }
        if (depth > MAX_DEPTH || ++drawn > MAX_DRAWN) {
            return runeIcon(node);
        }
        return switch (rune(node)) {
            case "constant_number" -> framed(nodeId, new Text(number(constant(nodeId).orElse(0.0D)), false), take(nodeId));
            case "vector_from_numbers" -> vector(nodeId, depth);
            case "look_vector" -> framed(nodeId, new Icon(sprite("gaze")), take(nodeId));
            case "player_position" -> framed(nodeId,
                    FormulaBox.row(2, glyph(FormulaGlyph.PLACE), new Icon(sprite("self"))), take(nodeId));
            case "scale_vector" -> framed(nodeId,
                    FormulaBox.row(5, value(input(nodeId, "factor"), depth + 1), value(input(nodeId, "vector"), depth + 1)), take(nodeId));
            case "vector_add", "number_add" -> between(nodeId, FormulaGlyph.JOIN, depth);
            case "vector_subtract", "number_subtract" -> between(nodeId, FormulaGlyph.REMOVE, depth);
            case "number_divide" -> framed(nodeId, FormulaBox.column(2, value(input(nodeId, "a"), depth + 1),
                    glyph(FormulaGlyph.SPLIT), value(input(nodeId, "b"), depth + 1)), take(nodeId));
            case "number_multiply" -> constant(input(nodeId, "b")).filter(factor -> factor == 0.5D).isPresent()
                    ? framed(nodeId, FormulaBox.row(4, split(new Text("2", false)), value(input(nodeId, "a"), depth + 1)), take(nodeId))
                    : arguments(nodeId, depth);
            case "number_sin" -> framed(nodeId,
                    FormulaBox.row(3, glyph(FormulaGlyph.WAVE), angle(input(nodeId, "angle"), depth + 1)), take(nodeId));
            case "number_cos" -> framed(nodeId,
                    FormulaBox.row(3, runeIcon(node), angle(input(nodeId, "angle"), depth + 1)), take(nodeId));
            case "simpson_integral" -> accumulated(nodeId, depth);
            case "ray_hit_position" -> framed(nodeId, value(input(nodeId, "hit"), depth + 1), take(nodeId));
            case "raycast_block" -> sight(nodeId);
            case "average_position" -> average(nodeId, depth);
            default -> arguments(nodeId, depth);
        };
    }

    private FormulaBox vector(String nodeId, int depth) {
        List<FormulaBox> axes = new ArrayList<>();
        for (String axis : List.of("x", "y", "z")) {
            String source = input(nodeId, axis);
            boolean zero = constant(source).filter(number -> number == 0.0D).isPresent();
            axes.add(zero ? new Text("0", true) : value(source, depth + 1));
        }
        return framed(nodeId, new Pillars(density == Density.TIGHT
                ? new Row(axes, 5)
                : new FormulaBox.Column(axes, 2)), take(nodeId));
    }

    private FormulaBox between(String nodeId, FormulaGlyph glyph, int depth) {
        return framed(nodeId, FormulaBox.row(5, value(input(nodeId, "a"), depth + 1), glyph(glyph),
                value(input(nodeId, "b"), depth + 1)), take(nodeId));
    }

    private FormulaBox split(FormulaBox by) {
        return FormulaBox.column(2, glyph(FormulaGlyph.SPLIT), by);
    }

    /** The integral of a wave keeps its limits on the big glyph: start below, end above. */
    private FormulaBox accumulated(String nodeId, int depth) {
        String end = input(nodeId, "width");
        List<Cost> own = take(nodeId);
        boolean wave = true;
        for (String sample : List.of("start", "midpoint", "end")) {
            ProgramNode node = nodes.get(input(nodeId, sample));
            wave &= node != null && rune(node).equals("number_sin");
        }
        boolean fromZero = wave && constant(input(input(nodeId, "start"), "angle")).filter(value -> value == 0.0D).isPresent()
                && end.equals(input(input(nodeId, "end"), "angle"));
        FormulaBox limits = FormulaBox.column(1,
                framed(end, fromZero ? dial(end, depth + 1) : value(end, depth + 1), take(end)),
                new Glyph(FormulaGlyph.ACCUMULATE, density.big),
                fromZero ? new Glyph(FormulaGlyph.TURN_0, 1) : new Text("0", true));
        FormulaBox body;
        if (fromZero) {
            for (String sample : List.of("start", "midpoint", "end")) {
                own.addAll(take(input(nodeId, sample)));
            }
            body = FormulaBox.row(3, glyph(FormulaGlyph.WAVE), glyph(FormulaGlyph.STEP));
        } else {
            List<FormulaBox> samples = new ArrayList<>();
            for (String sample : List.of("start", "midpoint", "end")) {
                samples.add(value(input(nodeId, sample), depth + 1));
            }
            samples.add(glyph(FormulaGlyph.STEP));
            body = new Row(samples, 4);
        }
        return FormulaBox.row(4, limits, framed(nodeId, body, own));
    }

    private FormulaBox sight(String nodeId) {
        String range = input(nodeId, "range");
        List<Cost> own = take(nodeId);
        own.addAll(take(range));
        FormulaBox reach = constant(range).<FormulaBox>map(number -> new Text(number(number), false))
                .orElseGet(() -> value(range, 1));
        return FormulaBox.row(4, new Icon(sprite("gaze")),
                FormulaBox.column(3, framed(range, FormulaBox.row(3, glyph(FormulaGlyph.UP_TO), reach), own), new Beam(44)),
                new Icon(sprite("block")));
    }

    /** A mean is a sum over a list, split by how many there are; the list's bounds are the limits. */
    private FormulaBox average(String nodeId, int depth) {
        List<Cost> own = take(nodeId);
        String cursor = input(nodeId, "positions");
        String source = null;
        String limit = null;
        String radius = null;
        boolean blocks = false;
        for (int step = 0; cursor != null && step < MAX_DEPTH; step++) {
            ProgramNode node = nodes.get(cursor);
            own.addAll(take(cursor));
            blocks |= rune(node).equals("nearby_blocks");
            limit = limit == null ? node.constants().get("limit") : limit;
            radius = radius == null ? node.constants().get("radius") : radius;
            source = cursor;
            String next = input(cursor, "blocks");
            cursor = next == null ? input(cursor, "entities") : next;
        }
        if (source == null || limit == null || radius == null) {
            costs.put(nodeId, own);
            return arguments(nodeId, depth);
        }
        boolean editable = formula != null && formula.argument() == ProofFormula.Argument.ORE_MEAN;
        FormulaBox above = FormulaBox.row(2, glyph(FormulaGlyph.COUNT), glyph(FormulaGlyph.UP_TO), new Text(limit, false));
        FormulaBox below = FormulaBox.row(2, new Icon(sprite(blocks ? "ore" : "group")), glyph(FormulaGlyph.UP_TO), new Text(radius, false));
        return FormulaBox.row(5, split(glyph(FormulaGlyph.COUNT)),
                FormulaBox.column(1,
                        editable || !own.isEmpty() ? new Term(editable ? LIMIT : source, above, merge(own), false) : above,
                        new Glyph(FormulaGlyph.GATHER, density.big),
                        editable ? new Term(RADIUS, below, List.of(), false) : below),
                new Glyph(FormulaGlyph.EACH, density.big));
    }

    private FormulaBox angle(String nodeId, int depth) {
        return framed(nodeId, dial(nodeId, depth), take(nodeId));
    }

    /** An angle up to half a turn on the eighths grid is a dial; any other is a number. */
    private FormulaBox dial(String nodeId, int depth) {
        Optional<Double> constant = constant(nodeId);
        if (constant.isEmpty()) {
            return value(nodeId, depth);
        }
        double eighths = constant.get() / (Math.PI / 4.0D);
        return eighths >= 0.0D && eighths <= 4.0D && Math.abs(eighths - Math.rint(eighths)) < 1.0E-6D
                ? new Glyph(FormulaGlyph.turn((int) Math.rint(eighths)), 1)
                : new Text(number(constant.get()), false);
    }

    /** Fallback: the rune's own icon, then each input except the caster. */
    private FormulaBox arguments(String nodeId, int depth) {
        ProgramNode node = nodes.get(nodeId);
        List<FormulaBox> parts = new ArrayList<>();
        parts.add(runeIcon(node));
        Map<String, String> sources = inputs(nodeId);
        List<String> order = registry.find(node.runeId())
                .map(definition -> definition.inputs().stream().map(RuneInput::name).toList())
                .orElseGet(() -> sources.keySet().stream().sorted().toList());
        for (String name : order) {
            String source = sources.get(name);
            if (source != null && !rune(nodes.get(source)).equals("self_player")) {
                parts.add(value(source, depth + 1));
            }
        }
        return framed(nodeId, new Row(parts, 4), take(nodeId));
    }

    // ---- helpers

    private FormulaBox framed(String nodeId, FormulaBox box, List<Cost> own) {
        boolean editable = formula != null && ProofFormula.amountNode(formula.argument()).equals(nodeId);
        if (editable) {
            return new Term(AMOUNT, box, merge(own), false);
        }
        return own.isEmpty() ? box : new Term(nodeId, box, merge(own), false);
    }

    private static FormulaBox captioned(FormulaBox box, String key) {
        return FormulaBox.column(2, box, new Caption(key));
    }

    private static Term empty(String key) {
        return new Term(key, new Text("?", false), List.of(), true);
    }

    /** Adds costs to the first term of a captioned box. */
    private FormulaBox withCosts(FormulaBox box, List<Cost> extra) {
        if (box instanceof Term term) {
            List<Cost> merged = new ArrayList<>(term.costs());
            merged.addAll(extra);
            return new Term(term.key(), term.child(), merge(merged), term.empty());
        }
        if (box instanceof FormulaBox.Column column) {
            List<FormulaBox> children = new ArrayList<>(column.children());
            children.set(0, withCosts(children.get(0), extra));
            return new FormulaBox.Column(children, column.gap());
        }
        return box;
    }

    /** Each step's costs can be taken once, so a shared step is never charged twice on screen. */
    private List<Cost> take(String nodeId) {
        List<Cost> own = costs.remove(nodeId);
        return own == null ? new ArrayList<>() : own;
    }

    static List<Cost> merge(List<Cost> costs) {
        Map<String, Integer> merged = new LinkedHashMap<>();
        costs.forEach(cost -> merged.merge(cost.source(), cost.amount(), Integer::sum));
        return merged.entrySet().stream().map(entry -> new Cost(entry.getKey(), entry.getValue())).toList();
    }

    private FormulaBox glyph(FormulaGlyph glyph) {
        return new Glyph(glyph, density.small);
    }

    private Map<String, String> inputs(String nodeId) {
        return inputs.getOrDefault(nodeId, Map.of());
    }

    private String input(String nodeId, String name) {
        return nodeId == null ? null : inputs(nodeId).get(name);
    }

    private Optional<Double> constant(String nodeId) {
        ProgramNode node = nodeId == null ? null : nodes.get(nodeId);
        if (node == null || !rune(node).equals("constant_number")) {
            return Optional.empty();
        }
        try {
            return Optional.of(Double.parseDouble(node.constants().getOrDefault("value", "")));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private static String rune(ProgramNode node) {
        return node == null ? "" : node.runeId().startsWith("mathmod:") ? node.runeId().substring(8) : node.runeId();
    }

    private static FormulaBox runeIcon(ProgramNode node) {
        return new Icon("textures/gui/runes/" + node.runeId().substring(node.runeId().indexOf(':') + 1) + ".png");
    }

    private static String runeKey(ProgramNode node) {
        Optional<Property> property = PropertyTable.find(node.constants().getOrDefault("property", ""));
        return property.isPresent() ? property.get().name() : "rune." + node.runeId().replace(':', '.');
    }

    /** At most two decimals, without trailing zeros. */
    public static String number(double value) {
        String text = java.math.BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString();
        return text.equals("-0") ? "0" : text;
    }

    private static String roman(double value) {
        String[] numerals = {"I", "II", "III", "IV", "V"};
        int level = (int) value;
        return level == value && level >= 1 && level <= numerals.length ? numerals[level - 1] : number(value);
    }

    private static String lower(Enum<?> value) {
        return value.name().toLowerCase(java.util.Locale.ROOT);
    }

    static List<FormulaBox> children(FormulaBox box) {
        return switch (box) {
            case Row row -> row.children();
            case FormulaBox.Column column -> column.children();
            case Pillars pillars -> List.of(pillars.child());
            case Term term -> List.of(term.child());
            default -> List.of();
        };
    }
}
