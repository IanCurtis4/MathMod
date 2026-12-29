package com.mathmod.alloy;

import com.mathmod.tables.Ranges;

/**
 * What a tool of a material does. Every number is a quality of its {@link Sheet} times one that a pack may change, so the Anchor
 * can say it before anything melts.
 *
 * @param uses       strength wears slowly, and what is brittle chips
 * @param speed      a light one is fast. Iron of the game has 6
 * @param damage     more than bare wood does
 * @param enchanting how well it takes a spell of the enchanting table
 * @param digs       the hardest rock that gives something under it
 * @param fireproof  true for one that lava does not burn
 */
public record ToolFigures(int uses, double speed, double damage, int enchanting, Digs digs, boolean fireproof) {
    private static final double SLOWEST = 1.0D;

    public enum Digs { WOOD, STONE, IRON, DIAMOND }

    public static ToolFigures of(Sheet sheet) {
        double strength = sheet.strength();
        Digs digs = strength >= Ranges.TOOL_DIAMOND.now() ? Digs.DIAMOND : strength >= Ranges.TOOL_IRON.now() ? Digs.IRON : strength >= Ranges.TOOL_STONE.now() ? Digs.STONE : Digs.WOOD;
        return new ToolFigures(Math.max(1, (int) Math.round(Ranges.TOOL_USES.now() * strength * strength * (1.0D - sheet.brittleness()))),
                Math.max(SLOWEST, tenth(Ranges.TOOL_FASTEST.now() - Ranges.TOOL_SLOWER.now() * sheet.density())), tenth(Ranges.TOOL_DAMAGE.now() * strength),
                Math.max(1, (int) Math.round(Ranges.TOOL_ENCHANTING.now() * sheet.magic())), digs, sheet.heat() >= Ranges.TOOL_FIREPROOF.now());
    }

    /** How many catalysts of the usual kind one ingot is worth on a pedestal. */
    public static int lives(Sheet sheet) {
        return Math.max(1, (int) (sheet.strength() / Ranges.ALLOY_LIFE.now()));
    }

    /** As the tooltip shows it, so that nobody finds another number on the tool. */
    private static double tenth(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }
}
