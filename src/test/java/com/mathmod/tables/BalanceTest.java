package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.program.CastCooldown;
import com.mathmod.program.CastModifiers;
import com.mathmod.program.CatalystWear;
import com.mathmod.program.ProofFormula;
import com.mathmod.program.ResultMagnitudeCosts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The numbers of prices.json and ranges.json: what they were, how far a pack may go, and what it hears when it goes too far. */
class BalanceTest {
    /** What the code of 5ce12d8 had as constants. A change on purpose has to change it here too. */
    private static final String PRICES_BEFORE = """
            plotter.blocks_per_payment 64
            plotter.points_per_payment 4
            effect_strength.speed_squared_per_energy 0.55
            effect_strength.most_energy 12
            effect_strength.construct_mass 2
            effect_strength.seconds_per_duration 30
            effect_strength.most_duration 8
            effect_strength.healing_per_vitality 2
            effect_strength.most_healing_vitality 4
            effect_strength.damage_per_vitality 8
            effect_strength.most_damage_vitality 8
            effect_strength.creatures_per_information 4
            effect_strength.blocks_per_information 32
            effect_strength.blink_blocks_per_space 4
            effect_strength.most_blink_space 4
            effect_strength.cleansing_vitality 2
            effect_strength.carved_blocks_per_space 16
            effect_strength.hardness_per_inertia 1.5
            effect_strength.times_for_two_targets 2
            effect_strength.times_for_five_targets 3
            effect_strength.result_growth_per_precision 2
            effect_strength.most_result_precision 8
            seal.space_per_block 2
            seal.stability_per_block 4
            seal.space_per_carried_block 1
            talisman_cooldown.base_ticks 10
            talisman_cooldown.ticks_per_complexity 2
            catalysts.uses_per_unit 64
            metamagic.parsimony_percent_per_level 25
            metamagic.parsimony_from 3
            metamagic.conservation_chance_per_level 0.15
            metamagic.most_conservation_chance 0.45
            chalk.blocks_per_chalk 256
            chalk.blocks_per_symbol 8
            chalk.blocks_per_sigil 8
            chalk.blocks_per_wheel 2
            rituals.altar_lasts_times 20
            rituals.moved_seconds 30
            path.blocks_per_circle 16
            chalk.mineral_blocks_per_strength 8
            rituals.folded_times 2
            rituals.witness_press_ticks 20
            rebound.times_per_payment 16
            rebound.points_per_payment 4
            doorway.remainder_to_open 16
            doorway.passages_per_remainder 8
            doorway.passages_for_another_dimension 4
            structure.blocks_per_remainder 32
            structure.times_outside 2
            shoal.remainder_per_thing 3.66
            world.remainder_to_make 32
            world.remainder_for_ore 32
            sun.duration_per_eighth 4
            order.remainder_per_square 1
            disc.remainder_per_square 1
            disc.fuel_per_batch 1
            disc.energy_per_batch 64000
            melt.fuel_per_eight 1
            melt.energy_per_eight 64000
            melt.remainder_for_glass 1
            melt.remainder_for_crystal 8
            engine.energy_per_burn_tick 40
            engine.energy_per_remainder 64000
            engine.energy_per_weight_and_block 20
            matter.energy_per_weight 233000
            circle.energy_per_point 64000
            heat.energy_per_burn_tick 40
            beam.energy_per_heart 8000
            lathe.blocks_per_payment 64
            lathe.points_per_payment 4
            archimedes_drill.blocks_per_payment 64
            archimedes_drill.points_per_payment 1
            block_haul.blocks_per_payment 64
            block_haul.points_per_payment 1
            block_haul.points_per_payment_with_filling 5
            block_turn.blocks_per_payment 64
            block_turn.points_per_payment 4
            riemann_drill.points_per_payment 4
            riemann_drill.seconds_between_payments 8
            riemann_drill.times_per_sheet 2
            network.haste_times 2
            network.sheet_times 2
            network.liquid_per_item 125
            network.energy_per_item 1000
            """;
    private static final String RANGES_BEFORE = """
            plotter.blocks_per_second 16
            plotter.longest_row 64
            builders_hand.blocks_per_second 16
            builders_hand.reach 32
            builders_hand.arc_blocks 16
            tracer.longest_row 4
            tracer.crank_to_anchor 16
            contour.most_wheels 16
            push.self 1.5
            push.creatures 1
            push.sung 3.75
            sight.raycast 32
            sight.blink 16
            creatures.search_radius 8
            creatures.list 8
            creatures.pulse_radius 6
            creatures.pulse_strength 1.25
            alloy.bond 0.5
            alloy.crystal_times 1.5
            alloy.strength_per_life 2
            alloy.hardness_per_strength 0.6
            alloy_tools.uses 5
            alloy_tools.fastest 9
            alloy_tools.slower_per_density 0.4
            alloy_tools.damage_per_strength 0.25
            alloy_tools.enchanting_per_magic 4
            alloy_tools.stone_from 4
            alloy_tools.iron_from 7
            alloy_tools.diamond_from 14
            alloy_tools.fireproof_from 10
            shoal.reach 8
            shoal.things 8
            shoal.machines 8
            shoal.slowest_pace 0.25
            shoal.fastest_pace 4
            shoal.extra_ticks 64
            path.blocks_until_half 4
            path.stretch_blocks 128
            path.blocks_ahead 3
            path.nodes 128
            path.mineral_blocks_per_magic 4
            path.mineral_blocks_most 32
            solid_choir.for_each_doubling 0.5
            solid_choir.most_times 4
            world.for_each_player 2
            world.radius 512
            world.room 15
            blocks.search_radius 5
            blocks.list 64
            blocks.changed_at_once 128
            blocks.hardest 5
            blocks.structure_side 32
            blocks.structure_at_once 4096
            blocks.haul_reach 16
            blocks.hauled_per_second 16
            blocks.turn_reach 16
            blocks.turned_per_second 16
            blocks.sealed_carried_at_once 16
            blocks.sealed_at_once 8
            regions.radius 8
            regions.box 16
            regions.sample_points 96
            regions.least_sample_step 0.5
            regions.most_sample_step 4
            effects.healing 8
            effects.beneficial_seconds 60
            effects.harmful_seconds 15
            effects.metamagic_seconds 180
            effects.defensive_seconds 30
            effects.level 3
            effects.defensive_level 2
            offerings.radius 6
            offerings.items 16
            signals.most_seconds 30
            signals.circle_seconds 10
            great_figures.least_radius 12
            great_figures.most_radius 24
            great_figures.least_arc_radius 3
            great_figures.most_arc_radius 8
            great_figures.reach 128
            great_figures.spread_creatures 32
            great_figures.ward_patience_seconds 30
            lathe.blocks_per_second 64
            folded.altar_reach 8
            folded.solid_blocks 128
            sun.seconds_per_eighth 10
            disc.most_entropy 4
            disc.more_per_eighth 2
            disc.seconds_per_batch 10
            melt.blocks_per_ingot 8
            melt.seconds_per_eight 5
            melt.seconds_until_cold 30
            melt.ingots_per_dot 64
            engine.energy_per_second 64000
            engine.usual_heat 5
            engine.air_cold 4
            engine.nether_air_cold 6
            engine.snow_air_cold 3
            engine.desert_air_cold 5
            order.usual 4
            order.per_resonance 3
            order.structure 2
            order.construction 2
            order.kept 2
            fall.one_dot_percent 50
            fall.two_dots_percent 75
            fall.reach 2
            engine.fall_blocks 64
            heat.warmest_place 6
            heat.energy_per_second 64000
            beam.blocks_per_dot 4
            beam.hearts_per_second 4
            beam.turns 4
            accumulator.capacity 512000
            drills.blocks_per_second 16
            drills.sheets 6
            drills.seconds_per_sheet 64
            drills.decide_seconds 30
            drills.grace_seconds 30
            network.errands 64
            network.counts_and_judgements 64
            network.inventories 128
            network.shared_inventories 512
            network.chambers 8
            network.call_pause_seconds 10
            network.times_per_call 1
            instruments.cord 64
            instruments.lens 16
            instruments.lens_step 4
            instruments.row_guide 128
            instruments.blueprint_times 4
            instruments.case_of_each 1024
            """;
    /** What each beat, search or list costs the server. A pack may lower it and never raise it. */
    private static final List<Ranges> ONLY_LOWER = List.of(Ranges.CREATURE_LIST, Ranges.BLOCK_SEARCH, Ranges.BLOCK_LIST, Ranges.CARVED_BLOCKS, Ranges.REGION_RADIUS,
            Ranges.REGION_BOX, Ranges.REGION_SAMPLES, Ranges.REGION_STEP_MOST, Ranges.OFFERING_ITEMS, Ranges.FIGURE_MOST, Ranges.ARC_MOST, Ranges.GREAT_REACH, Ranges.LATHE_PACE, Ranges.PLOTTER_REACH,
            Ranges.DRILL_PACE, Ranges.HAUL_REACH, Ranges.HAUL_PACE, Ranges.TURN_REACH, Ranges.TURN_PACE, Ranges.SHEETS, Ranges.ERRANDS, Ranges.LOGIC, Ranges.PLACES, Ranges.SHARED, Ranges.CHAMBERS, Ranges.LENS, Ranges.PATH_STRETCH, Ranges.PATH_NODES);

    @AfterEach
    void backToTheMod() {
        Balance.reset();
    }

    @Test
    void withoutAPackEveryNumberIsWhatItWas() {
        assertEquals(before(PRICES_BEFORE), now(Prices.values(), Prices::now));
        assertEquals(before(RANGES_BEFORE), now(Ranges.values(), Ranges::now));
        assertEquals(List.of(), Balance.changed());
    }

    private static Map<String, Double> before(String lines) {
        return new TreeMap<>(lines.lines().map(line -> line.split(" ")).collect(Collectors.toMap(line -> line[0], line -> Double.valueOf(line[1]))));
    }

    private static <T extends Knob> Map<String, Double> now(T[] knobs, Function<T, Double> now) {
        return new TreeMap<>(Arrays.stream(knobs).collect(Collectors.toMap(Knob::path, now)));
    }

    @Test
    void theFilesOfTheModSayEveryNumberAndNothingElse() throws IOException {
        for (String name : List.of(Balance.PRICES, Balance.RANGES)) {
            JsonElement file = JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/mathmod/mathmod/" + name + ".json")));
            double[] read = name.equals(Balance.PRICES) ? Balance.parsePrices(file) : Balance.parseRanges(file);
            assertEquals(Arrays.toString(name.equals(Balance.PRICES) ? Balance.prices() : Balance.ranges()), Arrays.toString(read));
        }
    }

    @Test
    void whatKeepsTheServerFastCanOnlyGetLower() {
        for (Ranges range : ONLY_LOWER) {
            assertEquals(range.now(), range.most(), range.path());
        }
        // Fewer blocks between two samples, and fewer seconds for a sheet, are more work.
        assertEquals(Ranges.REGION_STEP_LEAST.now(), Ranges.REGION_STEP_LEAST.least());
        assertEquals(Ranges.SHEET_SECONDS.now(), Ranges.SHEET_SECONDS.least());
        assertEquals(Prices.RIEMANN_TIMES.now(), Prices.RIEMANN_TIMES.most());
    }

    @Test
    void everyNumberIsRefusedPastItsLimitsWithItsName() {
        everyNumber(Prices.values(), Balance::parsePrices);
        everyNumber(Ranges.values(), Balance::parseRanges);
    }

    private static void everyNumber(Knob[] knobs, Function<JsonElement, double[]> parse) {
        for (Knob knob : knobs) {
            for (double bad : new double[]{knob.least() - 1.0D, knob.most() + 1.0D}) {
                assertEquals(knob.path() + " must be between " + Fields.plain(knob.least()) + " and " + Fields.plain(knob.most()) + ", got " + bad, refusal(knob, Double.toString(bad), parse));
            }
            assertEquals(knob.path() + (knob.whole() ? " must be a whole number" : " must be a number"), refusal(knob, "'much'", parse));
            if (knob.whole()) {
                assertEquals(knob.path() + " must be a whole number", refusal(knob, "1.5", parse));
            }
        }
    }

    private static String refusal(Knob knob, String value, Function<JsonElement, double[]> parse) {
        JsonElement file = JsonParser.parseString("{'schema_version':1,'" + knob.group() + "':{'" + knob.field() + "':" + value + "}}");
        return assertThrows(IllegalArgumentException.class, () -> parse.apply(file), knob.path()).getMessage();
    }

    @Test
    void slipsAreNamed() {
        assertEquals("unknown field lathe.points", refused("{'schema_version':1,'lathe':{'points':4}}", Balance::parsePrices));
        assertEquals("unknown field drills", refused("{'schema_version':1,'drills':{}}", Balance::parsePrices));
        assertEquals("schema_version must be 1", refused("{'lathe':{}}", Balance::parsePrices));
        assertEquals("lathe must be a JSON object", refused("{'schema_version':1,'lathe':4}", Balance::parsePrices));
        assertEquals("effect_strength.times_for_two_targets must not be more than effect_strength.times_for_five_targets, got 5 and 3",
                refused("{'schema_version':1,'effect_strength':{'times_for_two_targets':5}}", Balance::parsePrices));
        assertEquals("signals.circle_seconds must not be more than signals.most_seconds, got 10 and 5", refused("{'schema_version':1,'signals':{'most_seconds':5}}", Balance::parseRanges));
    }

    private static String refused(String file, Function<JsonElement, double[]> parse) {
        return assertThrows(IllegalArgumentException.class, () -> parse.apply(JsonParser.parseString(file))).getMessage();
    }

    @Test
    void whatIsLeftOutStaysAndARefusedFileChangesNothing() {
        publish("{'schema_version':1,'catalysts':{'uses_per_unit':16}}", null);
        assertEquals(16, Prices.CATALYST_USES.count());
        assertEquals(4, Prices.LATHE_POINTS.count());
        assertEquals(List.of("catalysts.uses_per_unit=16 (64)"), Balance.changed());
        Balance.publish(null, null);
        assertEquals(16, Prices.CATALYST_USES.count());
        publish("{'schema_version':1}", null);
        assertEquals(64, Prices.CATALYST_USES.count());
    }

    private static void publish(String prices, String ranges) {
        Balance.publish(prices == null ? null : Balance.parsePrices(JsonParser.parseString(prices)), ranges == null ? null : Balance.parseRanges(JsonParser.parseString(ranges)));
    }

    @Test
    void pricesAreChargedAsTheyAreNow() {
        publish("""
                {'schema_version':1,'talisman_cooldown':{'base_ticks':40,'ticks_per_complexity':0},'metamagic':{'parsimony_percent_per_level':45,'parsimony_from':2},
                'effect_strength':{'result_growth_per_precision':10,'most_result_precision':3}}""", null);
        assertEquals(40, CastCooldown.ticks(50));
        assertEquals(Map.of("energy", 1), new CastModifiers(2, 0.0D).applyAttributeDiscount(Map.of("energy", 2)), "never free");
        assertEquals(8, new Stroke.Line(new Spot(0.0D, 0.0D), new Spot(8.0D, 0.0D), false).chalk());
        assertEquals(2, ResultMagnitudeCosts.precisionSurcharge(100.0D));
        assertEquals(3, ResultMagnitudeCosts.precisionSurcharge(1.0E6D));
    }

    /** What was worn while a unit lasted longer spends one unit, and no more. */
    @Test
    void wearFromALongerUnitSpendsOnlyOne() {
        CatalystWear worn = new CatalystWear(Map.of("diamond", 60));
        assertEquals(60, worn.uses().get("diamond"));
        publish("{'schema_version':1,'catalysts':{'uses_per_unit':16}}", null);
        assertEquals(1, worn.castsUntilSpent("diamond", 1));
        CatalystWear.Charge charge = worn.charge("diamond", 1);
        assertEquals(1, charge.unitsSpent());
        assertEquals(16, charge.wear().castsUntilSpent("diamond", 1));
    }

    @Test
    void theDeskOffersOnlyWhatIsAllowedNow() {
        publish(null, "{'schema_version':1,'sight':{'blink':8},'blocks':{'list':20,'search_radius':2}}");
        for (ProofFormula.Effect effect : ProofFormula.Effect.values()) {
            for (ProofFormula.Target target : effect.targets()) {
                for (ProofFormula.Argument argument : effect.arguments()) {
                    assertTrue(ProofFormula.defaults(effect, target, argument).valid(), effect + " " + target + " " + argument);
                }
            }
        }
        assertEquals(8.0D, ProofFormula.defaults(ProofFormula.Effect.BLINK, ProofFormula.Target.SELF, ProofFormula.Argument.SIGHT).amount());
        assertEquals(16, ProofFormula.maxLimit());
    }
}
