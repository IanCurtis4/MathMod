package com.mathmod.program;

import com.mathmod.kubejs.KubeJsRuneRegistrationApi;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.tables.Prices;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** MR-05: what stronger proofs cost, and that a proof cannot be rewritten to cost less. */
class MagnitudeCostsTest {
    /** docs/E2_BALANCE.md: theorem | requirements | recommended materials | units consumed. */
    private static final String FINAL_TABLE = """
            hop | energy=1 | feather=1 | 1
            dash | energy=2 | amethyst=1 | 1
            arc_leap | energy=2 | amethyst=1 | 1
            recoil | energy=1 | feather=1 | 1
            right_angle | energy=1 | feather=1 | 1
            planar_dash | energy=2 | amethyst=1 | 1
            oblique_leap | energy=1 | feather=1 | 1
            harmonic_step | energy=2 information=2 | amethyst=1 quartz=1 | 1
            orthogonal_step | energy=1 space=1 | feather=1 prismarine=1 | 1
            quarter_turn | energy=1 space=3 | feather=1 prismarine=1 | 1
            quadrature_leap | energy=1 information=3 precision=2 | amethyst=1 noctilucent_lens=1 | 1
            blink | precision=1 space=3 | amethyst=1 ender_pearl=1 | 2
            ray_marker | precision=1 | amethyst=1 | 1
            ore_centroid | information=2 | quartz=1 | 0
            life_centroid | information=2 | quartz=1 | 0
            lift | energy=3 information=2 | amethyst=1 iron=1 quartz=1 | 2
            hostile_lift | energy=3 information=2 | amethyst=1 iron=1 quartz=1 | 2
            vector_wave | energy=4 information=2 | amethyst=2 quartz=1 | 2
            horizon_ward | energy=2 information=2 | amethyst=1 quartz=1 | 1
            restoration_equation | vitality=3 | vital_salt=1 | 1
            cleansing_proposition | vitality=2 | vital_salt=1 | 1
            resistance_lemma | duration=2 stability=2 vitality=3 | copper=1 homuncular_matrix=1 vital_salt=1 | 2
            absorption_mantle | duration=2 stability=2 vitality=4 | copper=1 homuncular_matrix=1 vital_salt=1 | 2
            factored_leap | energy=2 | amethyst=1 | 1
            mercurial_step | duration=2 energy=2 | copper=1 mercurial_draught=1 | 2
            umbral_veil | duration=1 vitality=2 | redstone=1 umbral_powder=1 | 2
            noctilucent_sight | duration=2 information=2 | copper=1 noctilucent_lens=1 | 1
            withering_corollary | duration=2 information=2 vitality=4 | homuncular_matrix=1 redstone=2 | 2
            soul_constraint | duration=2 information=2 stability=2 vitality=1 | binding_resin=1 redstone=2 | 3
            vital_infusion | duration=1 vitality=4 | homuncular_matrix=1 redstone=1 | 1
            alchemical_mantle | duration=4 energy=2 information=2 stability=1 | amethyst=1 binding_resin=1 copper=2 noctilucent_lens=1 | 4
            axiom_of_parsimony | duration=4 stability=8 | copper=2 recursive_seal=1 | 2
            conservation_lemma | duration=4 stability=8 | copper=2 recursive_seal=1 | 2
            cavalieri_projectile | energy=6 precision=3 space=8 | amethyst=1 diamond=1 mercurial_draught=1 prismarine=3 | 3
            euclidean_bore | inertia=6 precision=2 space=5 stability=2 | binding_resin=1 diamond=1 iron=6 prismarine=2 | 8
            seal | precision=1 space=2 stability=4 | amethyst=1 binding_resin=1 lapis=1 | 2
            """;

    private final RuneRegistry runes = runes();
    private final List<RuneMaterialDefinition> materials = List.copyOf(new KubeJsRuneRegistrationApi(runes).materials());

    @Test
    void everyTheoremMatchesThePublishedTable() {
        StringBuilder actual = new StringBuilder();
        for (TalismanPreset preset : ProgramPresets.talismanPresets()) {
            List<ResourceSelection> recommended = ProgramResources.recommendedFor(preset.graph(), runes, materials);
            ProgramCostPlan plan = ProgramCosts.structuralPlanFor(preset.graph(), recommended, runes, materials);
            Map<String, Integer> units = new TreeMap<>();
            ProgramCosts.requirementsFor(preset.graph(), runes).forEach((selector, amount) ->
                    units.merge(materials.stream().filter(m -> m.itemOrTag().equals(selector)).findFirst().orElseThrow().id(), amount, Integer::sum));
            recommended.forEach(selection -> units.merge(selection.materialId(), selection.quantity(), Integer::sum));
            int consumed = plan.lines().stream().filter(ProgramCostLine::consumed).mapToInt(ProgramCostLine::quantity).sum();
            actual.append(preset.id().replace("mathmod:", "")).append(" | ").append(text(cost(preset.graph()))).append(" | ")
                    .append(text(units)).append(" | ").append(consumed).append('\n');
        }
        assertEquals(FINAL_TABLE, actual.toString());
    }

    @Test
    void impulseGrowsWithSpeedAndStopsAtTheEnvelope() {
        int previous = 0;
        for (double speed = 0.0D; speed <= 4.0D; speed += 0.05D) {
            int energy = cost(selfPush(number("v", speed))).get("energy");
            assertTrue(energy >= previous, "energy must not fall at speed " + speed);
            previous = energy;
        }
        assertEquals(5, previous);
        assertEquals(1, cost(selfPush(number("v", 0.35D))).get("energy"));
    }

    @Test
    void durationHealingAndDamageGrowAndStopAtTheirCaps() {
        int duration = 0;
        int damage = 0;
        for (int seconds = 1; seconds <= 400; seconds += 7) {
            for (int level = 1; level <= 6; level++) {
                int now = cost(effect("parsimony_plan", 8, seconds, level)).get("duration");
                assertTrue(now <= 3 * Prices.MOST_DURATION.count());
                if (level == 1) {
                    assertTrue(now >= duration, "duration must not fall at " + seconds);
                    duration = now;
                }
            }
            int wither = cost(effect("wither_entities_plan", 8, seconds, 4)).get("vitality");
            assertTrue(wither >= damage && wither <= Prices.MOST_DAMAGE_VITALITY.count());
            damage = wither;
        }
        assertEquals(3 * 6, duration);
        assertEquals(Prices.MOST_DAMAGE_VITALITY.count(), damage);
        int healing = 0;
        for (double life = 0.5D; life <= 20.0D; life += 0.5D) {
            int now = cost(heal(life)).get("vitality");
            assertTrue(now >= healing);
            healing = now;
        }
        assertEquals(Prices.MOST_HEALING_VITALITY.count(), healing);
    }

    @Test
    void moreTargetsNeverCostLess() {
        int energy = 0;
        int information = 0;
        for (int targets = 1; targets <= 12; targets++) {
            Map<String, Integer> cost = cost(entityPush(targets, 1.0D, 1));
            assertTrue(cost.get("energy") >= energy && cost.get("energy") <= Prices.MOST_ENERGY.count());
            assertTrue(cost.get("information") >= information && cost.get("information") <= 2);
            energy = cost.get("energy");
            information = cost.get("information");
        }
        assertEquals(Prices.MOST_ENERGY.count(), energy);
    }

    @Test
    void rewritingAConstantAsACalculationNeverCostsLess() {
        int direct = cost(selfPush(number("v", 1.2D))).get("energy");
        List<Part> rewrites = List.of(
                part("v", "number_add", Map.of("a", number("a", 0.6D), "b", number("b", 0.6D))),
                part("v", "number_divide", Map.of("a", number("a", 2.4D), "b", number("b", 2.0D))),
                part("v", "number_sqrt", Map.of("value", number("a", 1.44D))),
                part("v", "number_exp", Map.of("value", number("a", Math.log(1.2D) + 1.0E-9D))),
                part("v", "number_clamp", Map.of("value", number("a", 9.0D), "min", number("b", 0.0D), "max", number("c", 1.2D))),
                part("v", "number_abs", Map.of("value", number("a", -1.2D))),
                part("v", "number_lerp", Map.of("a", number("a", 0.0D), "b", number("b", 2.4D), "t", number("c", 0.5D))),
                part("v", "number_multiply", Map.of("a", number("a", 1.2D),
                        "b", part("one", "number_cos", Map.of("angle", number("b", 0.0D))))),
                part("v", "vector_length", Map.of("vector", vector("w", number("a", 1.2D), number("b", 0.0D))))
        );
        for (Part rewrite : rewrites) {
            assertTrue(cost(selfPush(rewrite)).get("energy") >= direct, rewrite.rune());
        }
    }

    @Test
    void valuesOnlyKnownInTheWorldCostTheEnvelopeMaximum() {
        Part motion = part("v", "sum_numbers", Map.of("values", part("l", "vector_lengths", Map.of("vectors",
                part("ev", "entity_velocities", Map.of("entities", query(1)))))));
        assertEquals(5, cost(selfPush(motion)).get("energy"));
    }

    @Test
    void splittingAPushIntoSeveralRunesDoesNotSaveEnergy() {
        int whole = cost(entityPush(1, 1.0D, 1)).get("energy");
        for (int parts = 2; parts <= 8; parts++) {
            assertTrue(cost(entityPush(1, 1.0D / parts, parts)).get("energy") >= whole, parts + " parts");
        }
    }

    /** The same plan combined with itself runs twice without a second push rune. */
    @Test
    void repeatingOnePlanIsPaidEachTime() {
        Part push = push(1, 0.5D, "");
        Part twice = part("c", "combine_effect_plans", Map.of("first", push, "second", push));
        assertTrue(cost(graph(part("out", "execute_effect_plan", Map.of("plan", twice)))).get("energy")
                >= cost(entityPush(1, 1.0D, 1)).get("energy"));
        Part heal = part("h", "heal_entities_plan", Map.of("entities", query(4), "amount", number("n", 8.0D)));
        Part healTwice = part("c", "combine_effect_plans", Map.of("first", heal, "second", heal));
        assertEquals(2 * 2 * 4, cost(graph(part("out", "execute_effect_plan", Map.of("plan", healTwice)))).get("vitality"));
    }

    private static final List<String> LIST_EFFECTS = List.of(
            "heal_entities_plan", "cleanse_entities_plan", "resistance_entities_plan", "absorption_entities_plan",
            "speed_entities_plan", "invisibility_entities_plan", "night_vision_entities_plan", "vital_infusion_plan",
            "parsimony_plan", "conservation_plan", "soul_bind_entities_plan", "wither_entities_plan");

    @Test
    void groupEffectsGrowWithTheirTargets() {
        for (String rune : LIST_EFFECTS) {
            String quantity = rune.startsWith("heal") || rune.startsWith("cleanse") || rune.startsWith("wither")
                    ? "vitality" : "duration";
            int previous = 0;
            for (int targets = 1; targets <= 12; targets++) {
                int now = on(rune, query(targets)).get(quantity);
                assertTrue(now >= previous, rune + " at " + targets);
                previous = now;
            }
            int one = on(rune, query(1)).get(quantity);
            int four = on(rune, query(4)).get(quantity);
            int eight = on(rune, query(8)).get(quantity);
            // Total damage reaches its cap at four targets here.
            assertTrue(one < four && (four < eight || rune.startsWith("wither")), rune + ": " + one + ", " + four + ", " + eight);
        }
    }

    @Test
    void anEffectOnTheCasterKeepsItsCost() {
        Part self = part("list", "player_as_entity_list", Map.of("player", part("me", "self_player", Map.of())));
        assertEquals(Map.of("vitality", 3), on("heal_entities_plan", self));
        assertEquals(Map.of("vitality", 2), on("cleanse_entities_plan", self));
        assertEquals(Map.of("duration", 2, "energy", 2), on("speed_entities_plan", self));
    }

    @Test
    void chainedListsKeepTheirSmallestLimitAndUnknownListsCountAsEight() {
        Part chained = new Part("f", "farthest_entities", Map.of("limit", "8"), Map.of(
                "entities", part("filter", "filter_entities", Map.of("entities",
                        new Part("near", "nearest_entities", Map.of("limit", "4"), Map.of("entities", query(8), "origin", position())))),
                "origin", position()));
        Part unlimited = part("near", "nearest_entities", Map.of("entities", query(8), "origin", position()));
        Part unknown = part("u", "not_a_known_list", Map.of());
        for (String rune : LIST_EFFECTS) {
            assertEquals(targets(rune, query(4)), targets(rune, chained), rune);
            assertEquals(8, targets(rune, unlimited), rune);
            assertEquals(8, targets(rune, unknown), rune);
        }
    }

    @Test
    void splittingAGroupOverSeveralPlansNeverPaysLess() {
        for (int a = 1; a <= 7; a++) {
            for (int b = 1; a + b <= 8; b++) {
                assertTrue(MagnitudeCosts.targetFactor(a) + MagnitudeCosts.targetFactor(b) >= MagnitudeCosts.targetFactor(a + b));
            }
        }
        Part near = new Part("near", "nearest_entities", Map.of("limit", "4"), Map.of("entities", query(8), "origin", position()));
        Part far = new Part("f", "farthest_entities", Map.of("limit", "4"), Map.of("entities", query(8), "origin", position()));
        Part both = part("c", "combine_effect_plans", Map.of(
                "first", part("h1", "heal_entities_plan", Map.of("entities", near, "amount", number("x", 8.0D))),
                "second", part("h2", "heal_entities_plan", Map.of("entities", far, "amount", number("x", 8.0D)))));
        assertTrue(cost(graph(part("out", "execute_effect_plan", Map.of("plan", both)))).get("vitality")
                >= cost(graph(part("out", "execute_effect_plan", Map.of("plan",
                part("h", "heal_entities_plan", Map.of("entities", query(8), "amount", number("x", 8.0D))))))).get("vitality"));
    }

    private Map<String, Integer> on(String rune, Part list) {
        return cost(listEffect(rune, list));
    }

    private int targets(String rune, Part list) {
        return CostLedger.of(listEffect(rune, list), runes).lines().stream().mapToInt(CostLedgerLine::targets).max().orElse(0);
    }

    private static ProgramGraph listEffect(String rune, Part list) {
        Map<String, Part> inputs = new TreeMap<>(Map.of("entities", list));
        if (rune.startsWith("heal")) {
            inputs.put("amount", number("n", 6.0D));
        } else if (!rune.startsWith("cleanse")) {
            inputs.put("duration", number("d", 20.0D));
            inputs.put("level", number("l", 2.0D));
        }
        return graph(part("out", "execute_effect_plan", Map.of("plan", part("p", rune, inputs))));
    }

    private static Part position() {
        return part("pos", "player_position", Map.of("player", part("me", "self_player", Map.of())));
    }

    @Test
    void theLedgerNamesTheStepAndTheReason() {
        CostLedger ledger = CostLedger.of(ProgramPresets.presetForId("lift").orElseThrow().graph(), runes);
        CostLedgerLine impulse = ledger.lines().stream()
                .filter(line -> line.origin().equals(CostLedgerLine.IMPULSE)).findFirst().orElseThrow();
        assertEquals("mathmod:push_entities_plan", impulse.runeId());
        assertEquals("energy", impulse.source());
        assertEquals(4, impulse.targets());
        assertTrue(ledger.lines().stream().anyMatch(line -> line.origin().equals(CostLedgerLine.QUERY)));
    }

    @Test
    void takingBlocksAwayCostsMoreForMoreVolumeAndHarderBlocksUpToTheLimit() {
        int space = 0;
        for (double radius = 0.5D; radius <= 8.0D; radius += 0.25D) {
            int now = cost(undoing(radius, "1.5")).get("space");
            assertTrue(now >= space && now <= 8, radius + ": " + now);
            space = now;
        }
        assertEquals(8, space);
        int inertia = 0;
        for (double hardest = 0.0D; hardest <= 9.0D; hardest += 0.5D) {
            int now = cost(undoing(8.0D, Double.toString(hardest))).get("inertia");
            assertTrue(now >= inertia, hardest + ": " + now);
            inertia = now;
        }
        assertEquals(8 * 4, inertia);
        // What is not known before the cast is paid as the most that one work can change, and so is what cannot be read.
        assertEquals(8, cost(graph(part("out", "disintegrate_region", Map.of("region", part("u", "not_a_region", Map.of()))))).get("space"));
        assertEquals(8 * 4, cost(undoing(8.0D, "hard")).get("inertia"));
    }

    @Test
    void joinedSolidsPayForBothAndCutSolidsForTheSmaller() {
        Part small = part("s", "sphere_region", Map.of("center", position(), "radius", number("r1", 2.0D)));
        Part large = part("l", "sphere_region", Map.of("center", position(), "radius", number("r2", 2.5D)));
        assertEquals(3, cost(undoing(small)).get("space"));
        assertEquals(5, cost(undoing(large)).get("space"));
        assertEquals(7, cost(undoing(part("u", "region_union", Map.of("first", small, "second", large)))).get("space"));
        assertEquals(3, cost(undoing(part("u", "region_intersection", Map.of("first", large, "second", small)))).get("space"));
        assertEquals(5, cost(undoing(part("u", "region_difference", Map.of("first", large, "second", small)))).get("space"));
    }

    private static ProgramGraph undoing(Part region) {
        return graph(part("out", "disintegrate_region", Map.of("region", region)));
    }

    private static ProgramGraph undoing(double radius, String hardest) {
        return graph(new Part("out", "disintegrate_region", Map.of("hardest", hardest), Map.of(
                "region", part("s", "sphere_region", Map.of("center", position(), "radius", number("r", radius))))));
    }

    private Map<String, Integer> cost(ProgramGraph graph) {
        Map<String, Integer> cost = new TreeMap<>(ProgramCosts.attributeRequirementsFor(graph, runes));
        assertEquals(cost, new TreeMap<>(CostLedger.of(graph, runes).attributeTotals()));
        return cost;
    }

    private static String text(Map<String, Integer> amounts) {
        return String.join(" ", new TreeMap<>(amounts).entrySet().stream().map(Object::toString).toList());
    }

    private static ProgramGraph selfPush(Part speed) {
        return graph(part("out", "push_self", Map.of(
                "player", part("me", "self_player", Map.of()), "vector", vector("vec", speed, number("zero", 0.0D)))));
    }

    private static ProgramGraph effect(String rune, int limit, double seconds, double level) {
        return graph(part("out", "execute_effect_plan", Map.of("plan", part("p", rune, Map.of(
                "entities", query(limit), "duration", number("d", seconds), "level", number("l", level))))));
    }

    private static ProgramGraph heal(double life) {
        return graph(part("out", "execute_effect_plan", Map.of("plan", part("p", "heal_entities_plan", Map.of(
                "entities", query(1), "amount", number("n", life))))));
    }

    private static ProgramGraph entityPush(int limit, double speed, int parts) {
        Part plan = push(limit, speed, "0");
        for (int i = 1; i < parts; i++) {
            plan = part("c" + i, "combine_effect_plans", Map.of("first", plan, "second", push(limit, speed, "" + i)));
        }
        return graph(part("out", "execute_effect_plan", Map.of("plan", plan)));
    }

    private static Part push(int limit, double speed, String suffix) {
        return part("push" + suffix, "push_entities_plan", Map.of("entities", query(limit),
                "vector", vector("vec", number("v", speed), number("zero", 0.0D))));
    }

    private static Part query(int limit) {
        return new Part("q", "nearby_entities", Map.of("limit", "" + limit), Map.of("center",
                part("pos", "player_position", Map.of("player", part("me", "self_player", Map.of())))));
    }

    private static Part vector(String id, Part y, Part zero) {
        return part(id, "vector_from_numbers", Map.of("x", zero, "y", y, "z", zero));
    }

    private static Part number(String id, double value) {
        return new Part(id, "constant_number", Map.of("value", Double.toString(value)), Map.of());
    }

    private static Part part(String id, String rune, Map<String, Part> inputs) {
        return new Part(id, rune, Map.of(), inputs);
    }

    private static ProgramGraph graph(Part output) {
        Map<String, ProgramNode> nodes = new TreeMap<>();
        List<ProgramEdge> edges = new ArrayList<>();
        collect(output, nodes, edges);
        return new ProgramGraph(List.copyOf(nodes.values()), edges, output.id(), 64);
    }

    private static void collect(Part part, Map<String, ProgramNode> nodes, List<ProgramEdge> edges) {
        if (nodes.putIfAbsent(part.id(), new ProgramNode(part.id(), "mathmod:" + part.rune(), part.constants())) != null) {
            return;
        }
        part.inputs().forEach((name, source) -> {
            edges.add(new ProgramEdge(source.id(), part.id(), name));
            collect(source, nodes, edges);
        });
    }

    private record Part(String id, String rune, Map<String, String> constants, Map<String, Part> inputs) {
    }

    private static RuneRegistry runes() {
        RuneRegistry registry = new RuneRegistry();
        BuiltInRunes.registerAll(registry);
        return registry;
    }
}
