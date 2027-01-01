package com.mathmod.tables;

/**
 * What magic costs, beyond the materials and the runes. The numbers are in {@code data/mathmod/mathmod/prices.json}, and a pack
 * changes them there. Here is only how far: nothing may become free.
 */
public enum Prices implements Knob {
    /** A push asks for energy by the square of its speed. */
    SPEED_SQUARED_PER_ENERGY("effect_strength.speed_squared_per_energy", 0.05D, 1000.0D, false),
    MOST_ENERGY("effect_strength.most_energy", 1, 1000, true),
    /** No rune reads mass yet: every creature counts as 1 and every construct as this. */
    CONSTRUCT_MASS("effect_strength.construct_mass", 0.1D, 1000.0D, false),
    SECONDS_PER_DURATION("effect_strength.seconds_per_duration", 1.0D, 3600.0D, false),
    MOST_DURATION("effect_strength.most_duration", 1, 1000, true),
    HEALING_PER_VITALITY("effect_strength.healing_per_vitality", 0.5D, 1000.0D, false),
    MOST_HEALING_VITALITY("effect_strength.most_healing_vitality", 1, 1000, true),
    DAMAGE_PER_VITALITY("effect_strength.damage_per_vitality", 0.5D, 1000.0D, false),
    MOST_DAMAGE_VITALITY("effect_strength.most_damage_vitality", 1, 1000, true),
    CREATURES_PER_INFORMATION("effect_strength.creatures_per_information", 1.0D, 1000.0D, false),
    BLOCKS_PER_INFORMATION("effect_strength.blocks_per_information", 1.0D, 1000.0D, false),
    BLINK_BLOCKS_PER_SPACE("effect_strength.blink_blocks_per_space", 0.5D, 1000.0D, false),
    MOST_BLINK_SPACE("effect_strength.most_blink_space", 1, 1000, true),
    /** Taking away poison, Wither or Weakness has no strength to measure: this is for one target. */
    CLEANSING_VITALITY("effect_strength.cleansing_vitality", 1, 1000, true),
    /** Blocks of the written solid that one unit of space pays for. */
    CARVED_BLOCKS_PER_SPACE("effect_strength.carved_blocks_per_space", 0.5D, 1000.0D, false),
    /** Stone has 1.5, deepslate and ores have 3. */
    HARDNESS_PER_INERTIA("effect_strength.hardness_per_inertia", 0.1D, 1000.0D, false),
    /** One block that is sealed with all that is in it. */
    SEAL_SPACE("seal.space_per_block", 1, 1000, true),
    SEAL_STABILITY("seal.stability_per_block", 1, 1000, true),
    /** For each block that a line takes, over the price of the line. */
    SEAL_CARRIED("seal.space_per_carried_block", 1, 1000, true),
    /** How many times the price for one target is paid for two to four of them. */
    TIMES_FOR_TWO_TARGETS("effect_strength.times_for_two_targets", 1, 100, true),
    /** The same for five and more. Never less than for two, or splitting a group would pay more. */
    TIMES_FOR_FIVE_TARGETS("effect_strength.times_for_five_targets", 1, 100, true),
    /** A result that is so many times larger asks for one more precision. */
    RESULT_GROWTH_PER_PRECISION("effect_strength.result_growth_per_precision", 1.1D, 1000.0D, false),
    MOST_RESULT_PRECISION("effect_strength.most_result_precision", 1, 1000, true),

    COOLDOWN_TICKS("talisman_cooldown.base_ticks", 5, 12000, true),
    COOLDOWN_TICKS_PER_COMPLEXITY("talisman_cooldown.ticks_per_complexity", 0, 1000, true),

    CATALYST_USES("catalysts.uses_per_unit", 1, 10000, true),

    /** Two levels at most, so something is always left to pay. */
    PARSIMONY_PERCENT("metamagic.parsimony_percent_per_level", 0, 45, true),
    /** Requirements below this are left alone, so cheap proofs never become free. */
    PARSIMONY_FROM("metamagic.parsimony_from", 2, 1000, true),
    CONSERVATION_CHANCE("metamagic.conservation_chance_per_level", 0.0D, 0.9D, false),
    MOST_CONSERVATION_CHANCE("metamagic.most_conservation_chance", 0.0D, 0.9D, false),

    /** Blocks of line that one chalk draws before it is gone. A line of any length takes at least one block of it. */
    BLOCKS_PER_CHALK("chalk.blocks_per_chalk", 1, 65_536, true),
    /** In the same blocks of line, as everything that chalk pays for. */
    BLOCKS_PER_SYMBOL("chalk.blocks_per_symbol", 1, 4096, true),
    /** The sigil that keeps a coordinate. */
    BLOCKS_PER_SIGIL("chalk.blocks_per_sigil", 1, 4096, true),
    /** For each wheel on a line that a hand drew, over the chalk of the curve. */
    BLOCKS_PER_WHEEL("chalk.blocks_per_wheel", 1, 4096, true),

    /** One payment on an altar lasts so many times what the same proof does on a talisman. */
    ALTAR_TIMES("rituals.altar_lasts_times", 1, 1000, true),
    /** Seconds that one price keeps a circle going that a piece in the air moves, while the circle is as large as it is written. */
    MOVED_SECONDS("rituals.moved_seconds", 1, 3600, true),
    /** Blocks of line with the whole force that cost as much as the circle whose magic goes along them. */
    PATH_BLOCKS("path.blocks_per_circle", 1.0D, 128.0D, false),
    /** Blocks of line that a mineral chalk draws, for each unit of the strength of what is in it. */
    POWDER_BLOCKS("chalk.mineral_blocks_per_strength", 0.1D, 1024.0D, false),
    /** So many times the price of the ritual, for a sheet that does it once somewhere else. */
    FOLDED_TIMES("rituals.folded_times", 1, 64, true),
    PRESS_TICKS("rituals.witness_press_ticks", 5, 12000, true),

    /** Times that something is turned by a stroke, for one payment. */
    REBOUND_TIMES("rebound.times_per_payment", 1, 4096, true),
    REBOUND_POINTS("rebound.points_per_payment", 1, 1000, true),

    /** Remainder that opens one side of a doorway. It stays open. */
    DOORWAY_OPENS("doorway.remainder_to_open", 1, 1024, true),
    /** What one Remainder is for, on the side where they go in. */
    DOORWAY_PASSAGES("doorway.passages_per_remainder", 1, 4096, true),
    /** One that ends in another dimension counts as so many. */
    DOORWAY_FAR("doorway.passages_for_another_dimension", 1, 64, true),

    /** Blocks of a structure that one Remainder takes somewhere, however far. */
    STRUCTURE_BLOCKS("structure.blocks_per_remainder", 0.25D, 4096.0D, false),
    /** How many times that for a turn through the fourth axis. */
    STRUCTURE_OUTSIDE("structure.times_outside", 1, 64, true),

    /** Remainder that keeps one thing going along the fourth axis for 20 minutes, for each rest that its energy is. */
    SHOAL_THING("shoal.remainder_per_thing", 0.0D, 1024.0D, false),

    /** Remainder for a new world, and as much more for one with ores. */
    WORLD_MADE("world.remainder_to_make", 0.0D, 1024.0D, true),
    WORLD_ORE("world.remainder_for_ore", 0.0D, 1024.0D, true),

    /** For each eighth of a turn that the sun is taken. */
    SUN_DURATION("sun.duration_per_eighth", 1, 64, true),

    /** Remainder for a minute of a square that keeps order is this, times the square of its dots. */
    ORDER_KEPT("order.remainder_per_square", 1, 64, true),
    /** Remainder for a batch of a disc is this, times the square of its slice of entropy. */
    DISC_REMAINDER("disc.remainder_per_square", 1, 64, true),
    /** Fuel for a batch. */
    DISC_FUEL("disc.fuel_per_batch", 1, 64, true),
    /** Energy in place of the fuel. */
    DISC_ENERGY("disc.energy_per_batch", 1, 1_000_000, true),

    /** Heat for eight ingots of an alloy, as fuel or as energy. */
    MELT_FUEL("melt.fuel_per_eight", 1, 64, true),
    MELT_ENERGY("melt.energy_per_eight", 1, 1_000_000, true),
    /** Remainder for eight ingots. The order of a crystal is worth more. */
    MELT_GLASS("melt.remainder_for_glass", 0, 1024, true),
    MELT_CRYSTAL("melt.remainder_for_crystal", 0, 1024, true),

    /** Energy in the fuel for each tick that a furnace would burn on it. Coal burns for 1600. */
    ENGINE_PER_TICK("engine.energy_per_burn_tick", 1, 1000, true),
    /** Energy in one Remainder. It is order already, so an engine loses nothing of it. */
    ENGINE_REMAINDER("engine.energy_per_remainder", 1, 10_000_000, true),

    /** Energy for each block that a weight of 1 falls. A stone that is cooked again in the Nether has to cost more than its fall gives. */
    ENGINE_HEIGHT("engine.energy_per_weight_and_block", 1, 10_000, true),

    /** Energy that a weight of 1 is, from the price of a push and from the light of this mod, which goes one block in a tick. */
    MATTER_ENERGY("matter.energy_per_weight", 1, 100_000_000, true),

    /** Energy for one point of a figure in the chalk of Energy. Less than an engine gets from one Remainder would let an engine pay twice. */
    SPARK_POINT("circle.energy_per_point", 1, 10_000_000, true),

    /** Energy that keeps a furnace hot for one tick, as much as an engine finds in the fuel for it. */
    HEAT_PER_TICK("heat.energy_per_burn_tick", 1, 1000, true),
    /** Energy of a beam for one heart. */
    BEAM_HEART("beam.energy_per_heart", 1, 1_000_000, true),

    LATHE_BLOCKS("lathe.blocks_per_payment", 1, 4096, true),
    LATHE_POINTS("lathe.points_per_payment", 1, 1000, true),

    PLOTTER_BLOCKS("plotter.blocks_per_payment", 1, 4096, true),
    PLOTTER_POINTS("plotter.points_per_payment", 1, 1000, true),

    ARCHIMEDES_BLOCKS("archimedes_drill.blocks_per_payment", 1, 4096, true),
    ARCHIMEDES_POINTS("archimedes_drill.points_per_payment", 1, 1000, true),

    HAUL_BLOCKS("block_haul.blocks_per_payment", 1, 4096, true),
    HAUL_POINTS("block_haul.points_per_payment", 1, 1000, true),
    /** Instead of the other, when a second line puts something where the blocks stood. */
    HAUL_FILLING_POINTS("block_haul.points_per_payment_with_filling", 1, 1000, true),

    TURN_BLOCKS("block_turn.blocks_per_payment", 1, 4096, true),
    TURN_POINTS("block_turn.points_per_payment", 1, 1000, true),

    /** On the first sheet. A bet keeps the terms with which it began. */
    RIEMANN_POINTS("riemann_drill.points_per_payment", 1, 1000, true),
    RIEMANN_SECONDS("riemann_drill.seconds_between_payments", 1, 64, true),
    /** How many payments of the sheet before each next one takes. More would be too many looks for Remainder in one second. */
    RIEMANN_TIMES("riemann_drill.times_per_sheet", 1, 2, true),

    HASTE_TIMES("network.haste_times", 1, 64, true),
    /** What an item costs on a sheet, when on the floor it costs one. */
    SHEET_TIMES("network.sheet_times", 1, 64, true),
    /** In thousandths of a bucket: how much liquid costs as much as one item. */
    LIQUID_PER_ITEM("network.liquid_per_item", 1, 8000, true),
    /** The same for the energy of other mods. */
    ENERGY_PER_ITEM("network.energy_per_item", 1, 64000, true);

    private final String path;
    private final double least;
    private final double most;
    private final boolean whole;

    Prices(String path, double least, double most, boolean whole) {
        this.path = path;
        this.least = least;
        this.most = most;
        this.whole = whole;
    }

    /** What it is here, now. */
    public double now() {
        return Balance.now().price(this);
    }

    /** The same, for a number that is always whole. */
    public int count() {
        return (int) now();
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
