package com.mathmod.tables;

import com.mathmod.drawing.Curve;

/**
 * How far and how strong magic goes at most. The numbers are in {@code data/mathmod/mathmod/ranges.json}, and a pack changes them
 * there. Here is only how far. Nothing that keeps a server fast may go over what the mod ships: a pack can only lower it.
 */
public enum Ranges implements Knob {
    /** The game tells players of no speed above 3.9. */
    PUSH_SELF("push.self", 0.05D, 3.75D, false),
    PUSH_CREATURES("push.creatures", 0.05D, 3.75D, false),
    /** With a Harmonic Choir. */
    PUSH_SUNG("push.sung", 0.05D, 3.75D, false),

    RAYCAST("sight.raycast", 1.0D, 64.0D, false),
    BLINK("sight.blink", 1.0D, 32.0D, false),

    CREATURE_SEARCH("creatures.search_radius", 1.0D, 16.0D, false),
    CREATURE_LIST("creatures.list", 1, 8, true),
    PULSE_RADIUS("creatures.pulse_radius", 0.5D, 12.0D, false),
    PULSE_STRENGTH("creatures.pulse_strength", 0.05D, 3.75D, false),

    /** A piece that slows things: how far from its Anchor, how many of them, and how slow at the very least. */
    SHOAL_REACH("shoal.reach", 1.0D, 16.0D, false),
    SHOAL_THINGS("shoal.things", 1, 64, true),
    SHOAL_MACHINES("shoal.machines", 1, 64, true),
    SHOAL_SLOWEST("shoal.slowest_pace", 0.25D, 1.0D, false),
    /** And how fast at the most, for one that gets the time of others, and ticks more than usual for all of them in one tick. */
    SHOAL_FASTEST("shoal.fastest_pace", 1.0D, 16.0D, false),
    SHOAL_EXTRA("shoal.extra_ticks", 0, 1024, true),

    /** What each doubling of the voices of a piece adds to all of them, and how many times stronger they get at the most. */
    SOLID_CHOIR_DOUBLED("solid_choir.for_each_doubling", 0.0D, 4.0D, false),
    SOLID_CHOIR_MOST("solid_choir.most_times", 1.0D, 8.0D, false),

    /** Worlds that one player can make, and blocks from the middle of one to its end. */
    WORLDS_EACH("world.for_each_player", 0, 64, true),
    WORLD_RADIUS("world.radius", 64, 4096, true),
    /** Blocks from one wall of a room to the other. An even number gets one more, so that a door has a middle. */
    WORLD_ROOM("world.room", 7, 63, true),

    /** Blocks of line over which half of the force of a path is lost, the blocks of one stretch and the nodes of one Anchor. */
    PATH_HALF("path.blocks_until_half", 1.0D, 32.0D, false),
    PATH_STRETCH("path.stretch_blocks", 1, 128, true),
    /** How far ahead on the line a chord aims. With less, a fast creature leaves a curve. */
    PATH_AHEAD("path.blocks_ahead", 1.0D, 8.0D, false),
    PATH_NODES("path.nodes", 0, 128, true),
    /** Blocks until half of the force is lost, for each unit of the magic of what is in the chalk. */
    POWDER_HALF("path.mineral_blocks_per_magic", 0.0D, 32.0D, false),
    POWDER_MOST("path.mineral_blocks_most", 1.0D, 128.0D, false),

    BLOCK_SEARCH("blocks.search_radius", 2.0D, 5.0D, false),
    /** The Proof Desk asks for 16 at least. */
    BLOCK_LIST("blocks.list", 16, 64, true),
    CARVED_BLOCKS("blocks.changed_at_once", 1, 128, true),
    CARVED_HARDNESS("blocks.hardest", 0.5D, 50.0D, false),
    /** The longest side of a structure that a piece in the air takes, and the most blocks in it. */
    STRUCTURE_SIDE("blocks.structure_side", 1, 32, true),
    STRUCTURE_BLOCKS("blocks.structure_at_once", 1, 32768, true),
    /** How far a drawing takes blocks from, whatever its circle says. */
    HAUL_REACH("blocks.haul_reach", 1, 16, true),
    HAUL_PACE("blocks.hauled_per_second", 1, 16, true),
    /** How far a drawing turns blocks into others. */
    TURN_REACH("blocks.turn_reach", 1, 16, true),
    TURN_PACE("blocks.turned_per_second", 1, 16, true),
    /** Sealed blocks that one line takes at once. */
    SEALS_CARRIED("blocks.sealed_carried_at_once", 1, 64, true),
    /** Blocks that one touch of a circle seals. */
    SEALED_AT_ONCE("blocks.sealed_at_once", 1, 64, true),

    REGION_RADIUS("regions.radius", 1.0D, 8.0D, false),
    REGION_BOX("regions.box", 1.0D, 16.0D, false),
    REGION_SAMPLES("regions.sample_points", 1, 96, true),
    REGION_STEP_LEAST("regions.least_sample_step", 0.5D, 4.0D, false),
    REGION_STEP_MOST("regions.most_sample_step", 0.5D, 4.0D, false),

    HEALING("effects.healing", 1.0D, 40.0D, false),
    BENEFICIAL_SECONDS("effects.beneficial_seconds", 1.0D, 3600.0D, false),
    HARMFUL_SECONDS("effects.harmful_seconds", 1.0D, 120.0D, false),
    METAMAGIC_SECONDS("effects.metamagic_seconds", 1.0D, 3600.0D, false),
    DEFENSIVE_SECONDS("effects.defensive_seconds", 1.0D, 600.0D, false),
    EFFECT_LEVEL("effects.level", 1, 5, true),
    DEFENSIVE_LEVEL("effects.defensive_level", 1, 4, true),

    OFFERING_RADIUS("offerings.radius", 0.25D, 16.0D, false),
    OFFERING_ITEMS("offerings.items", 1, 16, true),

    SIGNAL_SECONDS("signals.most_seconds", 1.0D, 600.0D, false),
    CIRCLE_SIGNAL_SECONDS("signals.circle_seconds", 1.0D, 600.0D, false),

    /** Only asked while somebody draws. A figure that stands already stays. */
    FIGURE_LEAST("great_figures.least_radius", 12, 24, true),
    FIGURE_MOST("great_figures.most_radius", 12, 24, true),
    /** The same for the arc of blocks. */
    ARC_LEAST("great_figures.least_arc_radius", 3, 8, true),
    ARC_MOST("great_figures.most_arc_radius", 3, 8, true),
    /** Of a Ward and a Nexus, in blocks. */
    GREAT_REACH("great_figures.reach", 16, 128, true),
    /** How many creatures a Cipher reaches at once inside of a great figure. */
    SPREAD_CREATURES("great_figures.spread_creatures", 1, 128, true),
    WARD_PATIENCE("great_figures.ward_patience_seconds", 5, 3600, true),

    LATHE_PACE("lathe.blocks_per_second", 1, 64, true),
    PLOTTER_PACE("plotter.blocks_per_second", 1, 64, true),
    /** Bars of one row that count. */
    PLOTTER_REACH("plotter.longest_row", 3, 64, true),
    /** Of a Builder's hand: how fast it puts blocks, how far from the eyes, and how many blocks of an arc one use takes. */
    BUILDER_PACE("builders_hand.blocks_per_second", 1, 64, true),
    BUILDER_REACH("builders_hand.reach", 4, 64, true),
    BUILDER_ARC("builders_hand.arc_blocks", 1, 64, true),
    /** Pieces of one row of a Tracer that count, and blocks from its crank to the Anchor. */
    TRACER_ROW("tracer.longest_row", 1, 8, true),
    TRACER_REACH("tracer.crank_to_anchor", 4, 32, true),
    /** A curve takes no more of them. */
    CONTOUR_WHEELS("contour.most_wheels", 1, Curve.Wheels.MOST_TURNS, true),

    /** How far a folded altar gives its states. */
    FOLDED_ALTAR("folded.altar_reach", 1.0D, 16.0D, false),
    /** Blocks of a folded solid, which go up in one tick. */
    FOLDED_BLOCKS("folded.solid_blocks", 1, 128, true),

    /** How long the sun takes for an eighth of a turn. With more it would hardly be faster than by itself. */
    SUN_SECONDS("sun.seconds_per_eighth", 1, 60, true),

    /** The largest slice of entropy that works. The rest of the disc is matter. */
    DISC_ORDER("disc.most_entropy", 1, 7, true),
    /** What each eighth of it adds to the 8 that a furnace would make. */
    DISC_MORE("disc.more_per_eighth", 1, 8, true),
    /** How far the bond of an alloy draws a quality towards the best part, and how many times as far in a crystal. */
    ALLOY_BOND("alloy.bond", 0.0D, 1.0D, false),
    ALLOY_CRYSTAL("alloy.crystal_times", 1.0D, 2.0D, false),
    /** Strength for each catalyst of the usual kind that an ingot is worth on a pedestal, and how hard its block is. */
    ALLOY_LIFE("alloy.strength_per_life", 0.1D, 64.0D, false),
    ALLOY_HARD("alloy.hardness_per_strength", 0.0D, 10.0D, false),
    /** Uses of a tool, for the square of its strength. */
    TOOL_USES("alloy_tools.uses", 0.01D, 100.0D, false),
    TOOL_FASTEST("alloy_tools.fastest", 1.0D, 64.0D, false),
    TOOL_SLOWER("alloy_tools.slower_per_density", 0.0D, 10.0D, false),
    TOOL_DAMAGE("alloy_tools.damage_per_strength", 0.0D, 10.0D, false),
    TOOL_ENCHANTING("alloy_tools.enchanting_per_magic", 0.0D, 64.0D, false),
    /** From which strength a tool digs what one of stone, iron and diamond does, and from which heat lava leaves it alone. */
    TOOL_STONE("alloy_tools.stone_from", 0.0D, 65.0D, false),
    TOOL_IRON("alloy_tools.iron_from", 0.0D, 65.0D, false),
    TOOL_DIAMOND("alloy_tools.diamond_from", 0.0D, 65.0D, false),
    TOOL_FIREPROOF("alloy_tools.fireproof_from", 0.0D, 65.0D, false),
    DISC_SECONDS("disc.seconds_per_batch", 1, 600, true),

    /** Blocks in the solid of a crucible for each ingot that it melts at once. */
    MELT_BLOCKS("melt.blocks_per_ingot", 0.125D, 512.0D, false),
    MELT_SECONDS("melt.seconds_per_eight", 1, 600, true),
    /** How long it stays hot without heat or order. */
    MELT_WAIT("melt.seconds_until_cold", 1, 3600, true),
    /** Ingots for each dot on the corner that says until when. */
    MELT_GOAL("melt.ingots_per_dot", 1, 4096, true),

    /** The most energy that an engine gives in one second. */
    ENGINE_PACE("engine.energy_per_second", 1, 10_000_000, true),
    /** How hot a fuel burns that has no entry in the data map. */
    ENGINE_HEAT("engine.usual_heat", 1, 64, true),
    /** How cold it is without anything cold beside the engine. */
    ENGINE_AIR("engine.air_cold", 0, 64, true),
    /** The same where water boils away. */
    ENGINE_HOT_AIR("engine.nether_air_cold", 0, 64, true),
    /** The same where it snows, and in lands as hot as a desert. */
    ENGINE_SNOW_AIR("engine.snow_air_cold", 0, 64, true),
    ENGINE_DESERT_AIR("engine.desert_air_cold", 0, 64, true),
    /** The order of a place without resonance, and what a full one adds to it. */
    ORDER_USUAL("order.usual", 0, 8, true),
    ORDER_SPREAD("order.per_resonance", 0, 8, true),
    /** What an old structure adds, a construction around a place, and a square without dots. */
    ORDER_OLD("order.structure", 0, 8, true),
    ORDER_BUILT("order.construction", 0, 8, true),
    ORDER_KEPT("order.kept", 1, 8, true),
    /** From how much of a fall on, in percent, a circle gets one dot more, and two. */
    FALL_ONE("fall.one_dot_percent", 1, 101, true),
    FALL_TWO("fall.two_dots_percent", 1, 101, true),
    /** How far from its chalk the end of a line reads, in blocks. */
    FALL_REACH("fall.reach", 1, 4, true),
    /** How far below its Anchor the other end of an engine of height may be. */
    ENGINE_FALL("engine.fall_blocks", 1, 384, true),
    /** The warmest place that an oven with a line of heat counts, of the 8 that a fire has. */
    HEAT_WARMEST("heat.warmest_place", 0, 7, true),
    /** The most energy that one drawing turns into heat in a second. */
    HEAT_PACE("heat.energy_per_second", 1, 10_000_000, true),
    BEAM_BLOCKS("beam.blocks_per_dot", 1, 8, true),
    /** The most hearts that a beam takes in one second. */
    BEAM_HEARTS("beam.hearts_per_second", 1, 20, true),
    BEAM_TURNS("beam.turns", 0, 8, true),
    ACCUMULATOR("accumulator.capacity", 1000, 1_000_000_000, true),

    DRILL_PACE("drills.blocks_per_second", 1, 16, true),
    SHEETS("drills.sheets", 1, 6, true),
    /** Less would look at more blocks in one second. A bet keeps the terms with which it began. */
    SHEET_SECONDS("drills.seconds_per_sheet", 64, 3600, true),
    DECIDE_SECONDS("drills.decide_seconds", 5, 3600, true),
    GRACE_SECONDS("drills.grace_seconds", 5, 3600, true),

    ERRANDS("network.errands", 1, 64, true),
    LOGIC("network.counts_and_judgements", 1, 64, true),
    PLACES("network.inventories", 1, 128, true),
    SHARED("network.shared_inventories", 1, 512, true),
    CHAMBERS("network.chambers", 1, 8, true),
    /** From one call of an Anchor to its next. */
    CALL_PAUSE("network.call_pause_seconds", 1, 3600, true),
    /** How many times one call makes a drawing of a network work that waits for it. */
    CALL_TIMES("network.times_per_call", 1, 60, true),

    /** How long a cord is, how far a lens shows and how close its arrows are, in blocks. */
    CORD("instruments.cord", 1, 128, true),
    LENS("instruments.lens", 4, 16, true),
    LENS_STEP("instruments.lens_step", 3, 16, true),
    /** How many blocks a ruler shows between two nodes. */
    ROW_GUIDE("instruments.row_guide", 1, 128, true),
    /** How many times as large as its work a sheet may show a form. */
    BLUEPRINT_TIMES("instruments.blueprint_times", 1, 8, true),
    /** The chalk of one kind that a case holds. */
    CASE("instruments.case_of_each", 64, 65_536, true);

    private final String path;
    private final double least;
    private final double most;
    private final boolean whole;

    Ranges(String path, double least, double most, boolean whole) {
        this.path = path;
        this.least = least;
        this.most = most;
        this.whole = whole;
    }

    /** What it is here, now. */
    public double now() {
        return Balance.now().range(this);
    }

    /** The same, for a number that is always whole. */
    public int count() {
        return (int) now();
    }

    /** For a number in seconds. */
    public int ticks() {
        return (int) Math.round(now() * 20.0D);
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public double least() {
        return least;
    }

    @Override
    public double most() {
        return most;
    }

    @Override
    public boolean whole() {
        return whole;
    }
}
